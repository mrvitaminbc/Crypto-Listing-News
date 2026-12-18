package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CustomSourceEntity
import com.example.data.local.NewsEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SourceStatusEntity
import com.example.data.local.WatchlistEntity
import com.example.data.network.MarketPriceService
import com.example.data.network.NewsFetcherService
import com.example.data.network.NewsSourceCatalog
import com.example.model.ExchangeTier
import com.example.model.ListingNewsItem
import com.example.model.NewsSourceConfig
import com.example.model.SortOrder
import com.example.model.SourceProtocol
import com.example.model.SourceSyncStatus
import com.example.model.ThemeMode
import com.example.model.TokenMarketQuote
import com.example.model.UserPreferences
import com.example.worker.AlertNotifier
import java.util.Locale
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class RefreshSummary(
  val totalItems: Int,
  val succeededSources: Int,
  val totalSources: Int,
  val newlyAlertedCount: Int,
)

class NewsRepository(
  private val context: Context,
  private val database: AppDatabase,
  private val preferencesManager: PreferencesManager,
  private val fetcherService: NewsFetcherService = NewsFetcherService.createForContext(context),
  private val priceService: MarketPriceService = MarketPriceService(fetcherService.client),
) {

  private val newsDao = database.newsDao()
  private val watchlistDao = database.watchlistDao()
  private val sourceStatusDao = database.sourceStatusDao()
  private val customSourceDao = database.customSourceDao()

  private val _marketQuotesFlow = MutableStateFlow<Map<String, TokenMarketQuote>>(emptyMap())
  val marketQuotesFlow: StateFlow<Map<String, TokenMarketQuote>> = _marketQuotesFlow.asStateFlow()

  val newsFlow: Flow<List<ListingNewsItem>> =
    newsDao.observeAllNews().map { list -> list.map { it.toDomain() } }

  val watchlistFlow: Flow<List<String>> =
    watchlistDao.observeWatchlist().map { list -> list.map { it.symbol } }

  val sourceStatusesFlow: Flow<List<SourceSyncStatus>> =
    sourceStatusDao.observeStatuses().map { list -> list.map { it.toDomain() } }

  val customSourcesFlow: Flow<List<NewsSourceConfig>> =
    customSourceDao.observeCustomSources().map { list -> list.map { it.toConfig() } }

  val preferencesFlow: Flow<UserPreferences> = preferencesManager.preferencesFlow

  fun observeNewsById(id: String): Flow<ListingNewsItem?> =
    newsDao.observeNewsById(id).map { it?.toDomain() }

  suspend fun refreshNews(
    triggerNotifications: Boolean,
    forceIgnoreBreaker: Boolean = false,
  ): RefreshSummary = coroutineScope {
    val prefs = preferencesManager.preferencesFlow.first()
    val enabledBuiltIn =
      NewsSourceCatalog.allSources.filter { it.id !in prefs.disabledSourceIds }
    val enabledCustom =
      customSourceDao.getAllCustomSources().filter { it.isEnabled }.map { it.toConfig() }
    val enabledSources = enabledBuiltIn + enabledCustom

    val watchlist = watchlistDao.getAllSymbols().toSet()
    val bookmarkedIds = newsDao.getBookmarkedIds().toSet()
    val previouslyNotifiedIds = newsDao.getNotifiedIds().toSet()

    if (forceIgnoreBreaker) {
      fetcherService.resetCircuitBreaker()
    }

    // Fetch live market quotes in parallel without blocking news streaming
    launch {
      val quotes = priceService.fetchMarketQuotes()
      if (quotes.isNotEmpty()) {
        _marketQuotesFlow.value = quotes
      }
    }

    var finalItems: List<ListingNewsItem> = emptyList()
    var finalStatuses: List<SourceSyncStatus> = emptyList()

    fetcherService
      .streamFetchAll(
        enabledSources = enabledSources,
        watchlistTokens = watchlist,
        forceIgnoreBreaker = forceIgnoreBreaker,
      )
      .collect { event ->
        if (!event.isFinal) {
          if (event.batchItems.isNotEmpty()) {
            val partialEntities =
              event.batchItems.map { item ->
                NewsEntity.fromDomain(
                  item = item,
                  isBookmarked = item.id in bookmarkedIds,
                  isNotified = item.id in previouslyNotifiedIds,
                )
              }
            newsDao.upsertAll(partialEntities)
          }
          event.status?.let { status ->
            sourceStatusDao.upsertAll(listOf(SourceStatusEntity.fromDomain(status)))
          }
        } else {
          finalItems = event.finalItems
          finalStatuses = event.allStatuses
        }
      }

    val now = System.currentTimeMillis()
    val twelveHoursAgo = now - 12 * 3_600_000L

    val alertCandidates =
      if (triggerNotifications) {
        finalItems.filter { item ->
          val isFresh = item.publishedAtMillis >= twelveHoursAgo
          val notYetNotified = item.id !in previouslyNotifiedIds
          val matchesWatchlist =
            item.tickers.any { ticker -> watchlist.any { it.equals(ticker, ignoreCase = true) } }
          val passesTierRule =
            !prefs.tier1OnlyAlerts ||
              item.tier == ExchangeTier.TIER_1_MAJOR ||
              matchesWatchlist
          val matchesPreListing = prefs.preListingAlertsEnabled && item.isPreListingAlert
          val matchesPump = prefs.pumpAlertsEnabled && item.pumpScore >= prefs.minPumpAlertScore

          isFresh &&
            notYetNotified &&
            passesTierRule &&
            (matchesPreListing || matchesPump || matchesWatchlist)
        }
      } else {
        emptyList()
      }

    val notifiedNowIds = alertCandidates.take(3).map { it.id }.toSet()

    if (finalItems.isNotEmpty()) {
      val entities =
        finalItems.map { item ->
          NewsEntity.fromDomain(
            item = item,
            isBookmarked = item.id in bookmarkedIds,
            isNotified = (item.id in previouslyNotifiedIds) || (item.id in notifiedNowIds),
          )
        }
      newsDao.upsertAll(entities)
    }

    if (finalStatuses.isNotEmpty()) {
      sourceStatusDao.upsertAll(finalStatuses.map { SourceStatusEntity.fromDomain(it) })
    }

    newsDao.pruneOldNews(now - 7L * 24 * 3_600_000L)
    preferencesManager.updateLastSync(now)

    if (alertCandidates.isNotEmpty()) {
      AlertNotifier.notifyNewsItems(context, alertCandidates, watchlist)
    }

    RefreshSummary(
      totalItems = finalItems.size,
      succeededSources = finalStatuses.count { it.isSuccess },
      totalSources = finalStatuses.size,
      newlyAlertedCount = notifiedNowIds.size,
    )
  }

  suspend fun addCustomSource(
    nameInput: String,
    urlInput: String,
    tier: ExchangeTier,
  ): Result<NewsSourceConfig> {
    val trimmed = urlInput.trim()
    if (trimmed.isBlank()) {
      return Result.failure(IllegalArgumentException("لطفاً لینک منبع یا فید خبری را وارد کنید."))
    }

    val withScheme =
      if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
      ) {
        trimmed
      } else {
        "https://$trimmed"
      }

    val parsedUrl = withScheme.toHttpUrlOrNull()
    if (parsedUrl == null || !parsedUrl.host.contains('.')) {
      return Result.failure(
        IllegalArgumentException("نشانی وارد شده معتبر نیست (مثال: https://example.com/feed).")
      )
    }

    var finalUrl = parsedUrl.toString()
    var protocol = SourceProtocol.RSS_OR_ATOM

    if (parsedUrl.host.contains("reddit.com", ignoreCase = true)) {
      val subMatch = Regex("""/r/([A-Za-z0-9_]+)""").find(parsedUrl.encodedPath)
      if (subMatch != null) {
        val sub = subMatch.groupValues[1]
        finalUrl = "https://www.reddit.com/r/$sub/new.json?limit=20"
        protocol = SourceProtocol.REDDIT_JSON
      }
    }

    val existingUrls =
      (NewsSourceCatalog.allSources.map { it.url } +
          customSourceDao.getAllCustomSources().map { it.url })
        .map { it.trimEnd('/').lowercase(Locale.US) }
        .toSet()

    if (finalUrl.trimEnd('/').lowercase(Locale.US) in existingUrls) {
      return Result.failure(IllegalArgumentException("این لینک قبلاً به لیست منابع اضافه شده است."))
    }

    val displayName =
      nameInput.trim().ifBlank {
        parsedUrl.host.removePrefix("www.").substringBefore('.').replaceFirstChar {
          it.uppercase()
        }
      }

    val id = "custom_${finalUrl.lowercase(Locale.US).hashCode().toUInt()}"
    val entity =
      CustomSourceEntity(
        id = id,
        nameFa = displayName,
        url = finalUrl,
        tierName = tier.name,
        protocolName = protocol.name,
        isEnabled = true,
        addedAtMillis = System.currentTimeMillis(),
      )
    customSourceDao.upsert(entity)
    return Result.success(entity.toConfig())
  }

  suspend fun toggleCustomSource(sourceId: String, enabled: Boolean) {
    customSourceDao.setEnabled(sourceId, enabled)
  }

  suspend fun deleteCustomSource(sourceId: String) {
    customSourceDao.deleteById(sourceId)
  }

  suspend fun toggleBookmark(id: String, currentBookmarked: Boolean) {
    newsDao.setBookmarked(id, !currentBookmarked)
  }

  suspend fun addWatchlistToken(symbol: String) {
    val clean = symbol.trim().uppercase().replace("$", "")
    if (clean.length in 2..12) {
      watchlistDao.addToken(WatchlistEntity(symbol = clean))
    }
  }

  suspend fun removeWatchlistToken(symbol: String) {
    watchlistDao.removeToken(symbol)
  }

  suspend fun toggleSource(sourceId: String, enabled: Boolean) {
    if (sourceId.startsWith("custom_")) {
      customSourceDao.setEnabled(sourceId, enabled)
    } else {
      preferencesManager.toggleSource(sourceId, enabled)
    }
  }

  suspend fun setBackgroundMonitoring(enabled: Boolean) {
    preferencesManager.setBackgroundMonitoring(enabled)
  }

  suspend fun setPreListingAlerts(enabled: Boolean) {
    preferencesManager.setPreListingAlerts(enabled)
  }

  suspend fun setPumpAlerts(enabled: Boolean) {
    preferencesManager.setPumpAlerts(enabled)
  }

  suspend fun setTier1OnlyAlerts(enabled: Boolean) {
    preferencesManager.setTier1OnlyAlerts(enabled)
  }

  suspend fun setMinPumpAlertScore(score: Int) {
    preferencesManager.setMinPumpAlertScore(score)
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    preferencesManager.setThemeMode(mode)
  }

  suspend fun setCompactMode(compact: Boolean) {
    preferencesManager.setCompactMode(compact)
  }

  suspend fun setSortOrder(order: SortOrder) {
    preferencesManager.setSortOrder(order)
  }

  suspend fun dismissOnboardingTip() {
    preferencesManager.dismissOnboardingTip()
  }
}
