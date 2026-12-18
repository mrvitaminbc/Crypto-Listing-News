package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ListingRadarApplication
import com.example.data.network.NewsSourceCatalog
import com.example.data.repository.NewsRepository
import com.example.data.repository.RefreshSummary
import com.example.model.ExchangeTier
import com.example.model.FeedFilter
import com.example.model.ListingNewsItem
import com.example.model.NewsSourceConfig
import com.example.model.SortOrder
import com.example.model.SourceSyncStatus
import com.example.model.ThemeMode
import com.example.model.TimeWindowFilter
import com.example.model.TokenMarketQuote
import com.example.model.UserPreferences
import com.example.worker.ListingMonitorWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ListingRadarUiState(
  val allNews: List<ListingNewsItem> = emptyList(),
  val filteredNews: List<ListingNewsItem> = emptyList(),
  val preListingAlerts: List<ListingNewsItem> = emptyList(),
  val highPumpSignals: List<ListingNewsItem> = emptyList(),
  val watchlistTokens: List<String> = emptyList(),
  val watchlistMatches: List<ListingNewsItem> = emptyList(),
  val marketQuotes: Map<String, TokenMarketQuote> = emptyMap(),
  val trendingTokens: List<Pair<String, Int>> = emptyList(),
  val sourceConfigs: List<NewsSourceConfig> = NewsSourceCatalog.allSources,
  val customSources: List<NewsSourceConfig> = emptyList(),
  val sourceStatuses: Map<String, SourceSyncStatus> = emptyMap(),
  val preferences: UserPreferences = UserPreferences(),
  val selectedFilter: FeedFilter = FeedFilter.ALL,
  val selectedTimeWindow: TimeWindowFilter = TimeWindowFilter.ALL_TIME,
  val searchQuery: String = "",
  val isRefreshing: Boolean = false,
  val lastRefreshSummary: RefreshSummary? = null,
  val errorMessage: String? = null,
  val customSourceFeedback: String? = null,
  val isCustomSourceError: Boolean = false,
)

class ListingRadarViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: NewsRepository =
    (application as ListingRadarApplication).repository

  private val selectedFilter = MutableStateFlow(FeedFilter.ALL)
  private val selectedTimeWindow = MutableStateFlow(TimeWindowFilter.ALL_TIME)
  private val searchQuery = MutableStateFlow("")
  private val isRefreshing = MutableStateFlow(false)
  private val lastRefreshSummary = MutableStateFlow<RefreshSummary?>(null)
  private val errorMessage = MutableStateFlow<String?>(null)
  private val customSourceFeedback = MutableStateFlow<Pair<String, Boolean>?>(null)

  val uiState: StateFlow<ListingRadarUiState> =
    combine(
        repository.newsFlow,
        repository.watchlistFlow,
        repository.sourceStatusesFlow,
        repository.preferencesFlow,
        repository.marketQuotesFlow,
        repository.customSourcesFlow,
        selectedFilter,
        selectedTimeWindow,
        searchQuery,
        isRefreshing,
        lastRefreshSummary,
        errorMessage,
        customSourceFeedback,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val news = values[0] as List<ListingNewsItem>
        @Suppress("UNCHECKED_CAST")
        val watchlist = values[1] as List<String>
        @Suppress("UNCHECKED_CAST")
        val statuses = values[2] as List<SourceSyncStatus>
        val prefs = values[3] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val quotes = values[4] as Map<String, TokenMarketQuote>
        @Suppress("UNCHECKED_CAST")
        val customSources = values[5] as List<NewsSourceConfig>
        val filter = values[6] as FeedFilter
        val timeWindow = values[7] as TimeWindowFilter
        val query = values[8] as String
        val refreshing = values[9] as Boolean
        val summary = values[10] as RefreshSummary?
        val error = values[11] as String?
        @Suppress("UNCHECKED_CAST")
        val customFeedback = values[12] as Pair<String, Boolean>?

        val now = System.currentTimeMillis()
        val windowCutoff = timeWindow.hours?.let { now - it * 3_600_000L }

        val filtered =
          news.filter { item ->
            val matchesTime = windowCutoff == null || item.publishedAtMillis >= windowCutoff

            val matchesFilter =
              when (filter) {
                FeedFilter.ALL -> true
                FeedFilter.PRE_LISTING -> item.isPreListingAlert
                FeedFilter.PUMP_SIGNAL -> item.pumpScore >= prefs.minPumpAlertScore
                FeedFilter.TIER_1 -> item.tier == ExchangeTier.TIER_1_MAJOR
                FeedFilter.TIER_2 -> item.tier == ExchangeTier.TIER_2_MID
                FeedFilter.REGIONAL -> item.tier == ExchangeTier.REGIONAL
                FeedFilter.SOCIAL ->
                  item.tier == ExchangeTier.SOCIAL || item.tier == ExchangeTier.CREDIBLE_MEDIA
                FeedFilter.BOOKMARKS -> item.isBookmarked
              }

            val q = query.trim()
            val matchesQuery =
              q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.persianHeadline.contains(q, ignoreCase = true) ||
                item.summary.contains(q, ignoreCase = true) ||
                item.sourceNameFa.contains(q, ignoreCase = true) ||
                item.sourceName.contains(q, ignoreCase = true) ||
                item.tickers.any { it.contains(q, ignoreCase = true) }

            matchesTime && matchesFilter && matchesQuery
          }

        val sortedFiltered =
          when (prefs.sortOrder) {
            SortOrder.LATEST ->
              filtered.sortedWith(
                compareByDescending<ListingNewsItem> { it.publishedAtMillis }
                  .thenByDescending { it.pumpScore }
              )
            SortOrder.HIGHEST_PUMP ->
              filtered.sortedWith(
                compareByDescending<ListingNewsItem> { it.pumpScore }
                  .thenByDescending { it.publishedAtMillis }
              )
          }

        val preListings = news.filter { it.isPreListingAlert }
        val highPump =
          news
            .filter { it.pumpScore >= prefs.minPumpAlertScore }
            .sortedWith(
              compareByDescending<ListingNewsItem> { it.pumpScore }
                .thenByDescending { it.publishedAtMillis }
            )

        val watchlistSet = watchlist.map { it.uppercase() }.toSet()
        val watchlistHits =
          if (watchlistSet.isEmpty()) emptyList()
          else
            news.filter { item ->
              item.tickers.any { it.uppercase() in watchlistSet } ||
                watchlistSet.any { token ->
                  Regex("""\b${Regex.escape(token)}\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(item.title)
                }
            }

        val cutoff24h = now - 24 * 3_600_000L
        val tokenCounts = HashMap<String, MutableSet<String>>()
        for (item in news) {
          if (item.publishedAtMillis >= cutoff24h) {
            for (ticker in item.tickers) {
              tokenCounts.getOrPut(ticker) { mutableSetOf() }.add(item.sourceId)
            }
          }
        }
        val trending =
          tokenCounts
            .map { (sym, sources) -> sym to sources.size }
            .filter { it.second >= 2 }
            .sortedByDescending { it.second }
            .take(8)

        ListingRadarUiState(
          allNews = news,
          filteredNews = sortedFiltered,
          preListingAlerts = preListings,
          highPumpSignals = highPump,
          watchlistTokens = watchlist,
          watchlistMatches = watchlistHits,
          marketQuotes = quotes,
          trendingTokens = trending,
          sourceConfigs = NewsSourceCatalog.allSources,
          customSources = customSources,
          sourceStatuses = statuses.associateBy { it.sourceId },
          preferences = prefs,
          selectedFilter = filter,
          selectedTimeWindow = timeWindow,
          searchQuery = query,
          isRefreshing = refreshing,
          lastRefreshSummary = summary,
          errorMessage = error,
          customSourceFeedback = customFeedback?.first,
          isCustomSourceError = customFeedback?.second ?: false,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ListingRadarUiState(),
      )

  init {
    viewModelScope.launch {
      val cached = repository.newsFlow.first()
      val prefs = repository.preferencesFlow.first()
      val stale = System.currentTimeMillis() - prefs.lastSyncMillis > 3 * 60_000L
      if (cached.isEmpty() || stale) {
        refreshNow(triggerNotifications = cached.isNotEmpty(), forceIgnoreBreaker = false)
      }
    }
  }

  fun refreshNow(
    triggerNotifications: Boolean = true,
    forceIgnoreBreaker: Boolean = false,
  ) {
    if (isRefreshing.value) return
    viewModelScope.launch {
      isRefreshing.value = true
      errorMessage.value = null
      try {
        val summary =
          repository.refreshNews(
            triggerNotifications = triggerNotifications,
            forceIgnoreBreaker = forceIgnoreBreaker,
          )
        lastRefreshSummary.value = summary
        if (summary.succeededSources == 0 && summary.totalSources > 0) {
          errorMessage.value = "اتصال به منابع خبری برقرار نشد. وضعیت اینترنت خود را بررسی کنید."
        }
      } catch (e: Exception) {
        errorMessage.value = "خطا در بروزرسانی اخبار: ${e.message ?: "خطای ناشناخته"}"
      } finally {
        isRefreshing.value = false
      }
    }
  }

  fun addCustomSource(name: String, url: String, tier: ExchangeTier) {
    viewModelScope.launch {
      val result = repository.addCustomSource(name, url, tier)
      result
        .onSuccess { added ->
          customSourceFeedback.value = "منبع «${added.nameFa}» با موفقیت اضافه و فعال شد." to false
          refreshNow(triggerNotifications = false, forceIgnoreBreaker = true)
        }
        .onFailure { err ->
          customSourceFeedback.value = (err.message ?: "خطا در افزودن لینک") to true
        }
    }
  }

  fun deleteCustomSource(sourceId: String) {
    viewModelScope.launch {
      repository.deleteCustomSource(sourceId)
      customSourceFeedback.value = null
    }
  }

  fun clearCustomSourceFeedback() {
    customSourceFeedback.value = null
  }

  fun selectFilter(filter: FeedFilter) {
    selectedFilter.value = filter
  }

  fun selectTimeWindow(window: TimeWindowFilter) {
    selectedTimeWindow.value = window
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun toggleBookmark(item: ListingNewsItem) {
    viewModelScope.launch { repository.toggleBookmark(item.id, item.isBookmarked) }
  }

  fun addWatchlistToken(symbol: String) {
    viewModelScope.launch { repository.addWatchlistToken(symbol) }
  }

  fun removeWatchlistToken(symbol: String) {
    viewModelScope.launch { repository.removeWatchlistToken(symbol) }
  }

  fun toggleSource(sourceId: String, enabled: Boolean) {
    viewModelScope.launch { repository.toggleSource(sourceId, enabled) }
  }

  fun setBackgroundMonitoring(enabled: Boolean) {
    viewModelScope.launch {
      repository.setBackgroundMonitoring(enabled)
      val context = getApplication<Application>()
      if (enabled) ListingMonitorWorker.schedule(context)
      else ListingMonitorWorker.cancel(context)
    }
  }

  fun setPreListingAlerts(enabled: Boolean) {
    viewModelScope.launch { repository.setPreListingAlerts(enabled) }
  }

  fun setPumpAlerts(enabled: Boolean) {
    viewModelScope.launch { repository.setPumpAlerts(enabled) }
  }

  fun setTier1OnlyAlerts(enabled: Boolean) {
    viewModelScope.launch { repository.setTier1OnlyAlerts(enabled) }
  }

  fun setMinPumpAlertScore(score: Int) {
    viewModelScope.launch { repository.setMinPumpAlertScore(score) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun setCompactMode(compact: Boolean) {
    viewModelScope.launch { repository.setCompactMode(compact) }
  }

  fun setSortOrder(order: SortOrder) {
    viewModelScope.launch { repository.setSortOrder(order) }
  }

  fun dismissOnboardingTip() {
    viewModelScope.launch { repository.dismissOnboardingTip() }
  }

  fun clearError() {
    errorMessage.value = null
  }

  fun observeNewsById(id: String) = repository.observeNewsById(id)
}
