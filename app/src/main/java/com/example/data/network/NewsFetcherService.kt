package com.example.data.network

import android.content.Context
import com.example.domain.NewsAnalyzer
import com.example.model.ExchangeTier
import com.example.model.ListingNewsItem
import com.example.model.NewsSourceConfig
import com.example.model.RawNewsItem
import com.example.model.SourceProtocol
import com.example.model.SourceSyncStatus
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class FetchBatchResult(
  val items: List<ListingNewsItem>,
  val statuses: List<SourceSyncStatus>,
)

data class ProgressiveFetchEvent(
  val batchItems: List<ListingNewsItem>,
  val status: SourceSyncStatus?,
  val isFinal: Boolean,
  val finalItems: List<ListingNewsItem> = emptyList(),
  val allStatuses: List<SourceSyncStatus> = emptyList(),
)

private data class BreakerState(
  val consecutiveFailures: Int = 0,
  val cooldownUntilMillis: Long = 0L,
)

class NewsFetcherService(
  val client: OkHttpClient = defaultOkHttpClient(null),
) {
  private val breakerMap = ConcurrentHashMap<String, BreakerState>()
  private val etagMap = ConcurrentHashMap<String, String>()
  private val lastModifiedMap = ConcurrentHashMap<String, String>()

  companion object {
    private const val BREAKER_THRESHOLD = 2
    private const val BREAKER_COOLDOWN_MS = 3 * 60_000L

    fun createForContext(context: Context): NewsFetcherService {
      val cacheDir = File(context.cacheDir, "http_news_cache")
      return NewsFetcherService(defaultOkHttpClient(cacheDir))
    }

    fun defaultOkHttpClient(cacheDir: File?): OkHttpClient {
      val builder =
        OkHttpClient.Builder()
          .connectTimeout(5, TimeUnit.SECONDS)
          .readTimeout(8, TimeUnit.SECONDS)
          .callTimeout(10, TimeUnit.SECONDS)
          .connectionPool(ConnectionPool(12, 3, TimeUnit.MINUTES))
          .followRedirects(true)

      if (cacheDir != null) {
        builder.cache(Cache(cacheDir, 12L * 1024L * 1024L))
      }
      return builder.build()
    }
  }

  fun resetCircuitBreaker() {
    breakerMap.clear()
  }

  /**
   * Streams partial results progressively as each source finishes, prioritizing Tier-1 & Tier-2
   * exchanges in the fast-lane so breaking listings appear in under 1 second.
   */
  fun streamFetchAll(
    enabledSources: List<NewsSourceConfig>,
    watchlistTokens: Set<String> = emptySet(),
    forceIgnoreBreaker: Boolean = false,
  ): Flow<ProgressiveFetchEvent> = channelFlow {
    val now = System.currentTimeMillis()
    val fastLaneGate = Semaphore(permits = 6)
    val secondaryGate = Semaphore(permits = 6)

    val (fastLane, secondaryLane) =
      enabledSources.partition {
        it.tier == ExchangeTier.TIER_1_MAJOR || it.tier == ExchangeTier.TIER_2_MID
      }

    val accumulatedItems = mutableListOf<ListingNewsItem>()
    val accumulatedStatuses = mutableListOf<SourceSyncStatus>()
    val resultChannel = Channel<Pair<List<ListingNewsItem>, SourceSyncStatus>>(Channel.UNLIMITED)

    val collectorJob = launch(Dispatchers.Default) {
      var remaining = enabledSources.size
      for ((items, status) in resultChannel) {
        accumulatedStatuses.add(status)
        if (items.isNotEmpty()) {
          accumulatedItems.addAll(items)
          send(
            ProgressiveFetchEvent(
              batchItems = items,
              status = status,
              isFinal = false,
            )
          )
        } else {
          send(
            ProgressiveFetchEvent(
              batchItems = emptyList(),
              status = status,
              isFinal = false,
            )
          )
        }
        remaining--
        if (remaining <= 0) break
      }

      val refined = NewsAnalyzer.applyCorroborationAndDeduplicate(accumulatedItems)
      send(
        ProgressiveFetchEvent(
          batchItems = emptyList(),
          status = null,
          isFinal = true,
          finalItems = refined,
          allStatuses = accumulatedStatuses.toList(),
        )
      )
    }

    withContext<Unit>(Dispatchers.IO) {
      supervisorScope {
        fastLane.forEach { source ->
          launch {
            val res =
              fastLaneGate.withPermit {
                fetchSingleSource(source, watchlistTokens, now, forceIgnoreBreaker)
              }
            resultChannel.send(res)
          }
        }
        secondaryLane.forEach { source ->
          launch {
            val res =
              secondaryGate.withPermit {
                fetchSingleSource(source, watchlistTokens, now, forceIgnoreBreaker)
              }
            resultChannel.send(res)
          }
        }
      }
      resultChannel.close()
    }
    collectorJob.join()
  }

  suspend fun fetchAll(
    enabledSources: List<NewsSourceConfig>,
    watchlistTokens: Set<String> = emptySet(),
  ): FetchBatchResult = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val gate = Semaphore(permits = 10)
    val deferred = supervisorScope {
      enabledSources.map { source ->
        async {
          gate.withPermit { fetchSingleSource(source, watchlistTokens, now, forceIgnoreBreaker = false) }
        }
      }
    }
    val allItems = mutableListOf<ListingNewsItem>()
    val statuses = mutableListOf<SourceSyncStatus>()
    for (d in deferred) {
      val (items, status) = d.await()
      allItems.addAll(items)
      statuses.add(status)
    }
    FetchBatchResult(
      items = NewsAnalyzer.applyCorroborationAndDeduplicate(allItems),
      statuses = statuses,
    )
  }

  private fun fetchSingleSource(
    source: NewsSourceConfig,
    watchlistTokens: Set<String>,
    nowMillis: Long,
    forceIgnoreBreaker: Boolean,
  ): Pair<List<ListingNewsItem>, SourceSyncStatus> {
    val startMs = System.currentTimeMillis()
    val breaker = breakerMap[source.id]
    if (!forceIgnoreBreaker && breaker != null && nowMillis < breaker.cooldownUntilMillis) {
      return emptyList<ListingNewsItem>() to
        SourceSyncStatus(
          sourceId = source.id,
          sourceNameFa = source.nameFa,
          tier = source.tier,
          isSuccess = false,
          itemCount = 0,
          latencyMs = 0L,
          lastSyncMillis = nowMillis,
          errorMessage = "وقفه موقت برای حفظ سرعت",
        )
    }

    return try {
      val userAgent =
        if (source.protocol == SourceProtocol.REDDIT_JSON) {
          "android:com.aistudio.listingradar:v1.0 (by /u/listingradar_app)"
        } else {
          "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
        }

      val reqBuilder =
        Request.Builder()
          .url(source.url)
          .header("User-Agent", userAgent)
          .header("Accept", "application/json, application/rss+xml, application/xml, text/xml, */*")

      etagMap[source.id]?.let { reqBuilder.header("If-None-Match", it) }
      lastModifiedMap[source.id]?.let { reqBuilder.header("If-Modified-Since", it) }

      var notModified = false
      val bodyText =
        client.newCall(reqBuilder.build()).execute().use { response ->
          if (response.code == 304) {
            notModified = true
            ""
          } else if (!response.isSuccessful) {
            throw IllegalStateException("HTTP ${response.code}")
          } else {
            response.header("ETag")?.let { etagMap[source.id] = it }
            response.header("Last-Modified")?.let { lastModifiedMap[source.id] = it }
            response.body?.string().orEmpty()
          }
        }

      breakerMap.remove(source.id)

      if (notModified) {
        val latency = System.currentTimeMillis() - startMs
        return emptyList<ListingNewsItem>() to
          SourceSyncStatus(
            sourceId = source.id,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            isSuccess = true,
            itemCount = 0,
            latencyMs = latency,
            lastSyncMillis = nowMillis,
          )
      }

      val rawItems =
        when (source.protocol) {
          SourceProtocol.BINANCE_CMS -> parseBinanceCms(bodyText, source)
          SourceProtocol.BYBIT_V5 -> parseBybitV5(bodyText, source)
          SourceProtocol.OKX_V5 -> parseOkxV5(bodyText, source)
          SourceProtocol.KUCOIN_CMS -> parseKucoinCms(bodyText, source)
          SourceProtocol.UPBIT_API -> parseUpbitNotices(bodyText, source)
          SourceProtocol.HTX_API -> parseHtxNotices(bodyText, source)
          SourceProtocol.CRYPTOCOMPARE_NEWS -> parseCryptoCompareNews(bodyText, source)
          SourceProtocol.REDDIT_JSON -> parseRedditJson(bodyText, source)
          SourceProtocol.RSS_OR_ATOM -> {
            val direct = RssAtomParser.parse(bodyText, source)
            if (direct.isNotEmpty()) {
              direct
            } else {
              discoverAndParseAlternateFeed(bodyText, source)
            }
          }
        }

      val analyzed =
        rawItems
          .filter { NewsAnalyzer.shouldKeepItem(it, watchlistTokens) }
          .map { NewsAnalyzer.analyze(it, nowMillis) }

      val latency = System.currentTimeMillis() - startMs
      analyzed to
        SourceSyncStatus(
          sourceId = source.id,
          sourceNameFa = source.nameFa,
          tier = source.tier,
          isSuccess = true,
          itemCount = analyzed.size,
          latencyMs = latency,
          lastSyncMillis = nowMillis,
        )
    } catch (e: Exception) {
      val prev = breakerMap[source.id] ?: BreakerState()
      val fails = prev.consecutiveFailures + 1
      val cooldown =
        if (fails >= BREAKER_THRESHOLD) nowMillis + BREAKER_COOLDOWN_MS else 0L
      breakerMap[source.id] = BreakerState(fails, cooldown)

      val latency = System.currentTimeMillis() - startMs
      emptyList<ListingNewsItem>() to
        SourceSyncStatus(
          sourceId = source.id,
          sourceNameFa = source.nameFa,
          tier = source.tier,
          isSuccess = false,
          itemCount = 0,
          latencyMs = latency,
          lastSyncMillis = nowMillis,
          errorMessage = e.message ?: "خطای شبکه",
        )
    }
  }

  private fun parseBinanceCms(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val catalogs = root.optJSONObject("data")?.optJSONArray("catalogs") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (c in 0 until catalogs.length()) {
      val articles = catalogs.optJSONObject(c)?.optJSONArray("articles") ?: continue
      for (i in 0 until articles.length()) {
        val obj = articles.optJSONObject(i) ?: continue
        val title = obj.optString("title").trim()
        val code = obj.optString("code").trim()
        val id = obj.optLong("id", title.hashCode().toLong())
        val releaseDate = obj.optLong("releaseDate", System.currentTimeMillis())
        if (title.isNotBlank() && code.isNotBlank()) {
          results.add(
            RawNewsItem(
              externalId = "${source.id}_$id",
              sourceId = source.id,
              sourceName = source.name,
              sourceNameFa = source.nameFa,
              tier = source.tier,
              title = title,
              summary = "اطلاعیه رسمی در صرافی بایننس",
              url = "https://www.binance.com/en/support/announcement/$code",
              publishedAtMillis = normalizeEpochMillis(releaseDate),
            )
          )
        }
      }
    }
    return results
  }

  private fun parseOkxV5(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val dataArr = root.optJSONArray("data") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (d in 0 until dataArr.length()) {
      val details = dataArr.optJSONObject(d)?.optJSONArray("details") ?: continue
      for (i in 0 until details.length()) {
        val obj = details.optJSONObject(i) ?: continue
        val title = obj.optString("title").trim()
        val url = obj.optString("url").trim()
        val pTime = obj.optString("pTime").toLongOrNull() ?: System.currentTimeMillis()
        val annType = obj.optString("annType").trim()
        if (title.isNotBlank() && url.isNotBlank()) {
          results.add(
            RawNewsItem(
              externalId = "${source.id}_${url.hashCode()}",
              sourceId = source.id,
              sourceName = source.name,
              sourceNameFa = source.nameFa,
              tier = source.tier,
              title = title,
              summary =
                if (annType.isNotBlank()) "اطلاعیه رسمی OKX ($annType)"
                else "اطلاعیه لیستینگ صرافی OKX",
              url = url,
              publishedAtMillis = normalizeEpochMillis(pTime),
            )
          )
        }
      }
    }
    return results
  }

  private fun parseBybitV5(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val list = root.optJSONObject("result")?.optJSONArray("list") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until list.length()) {
      val obj = list.optJSONObject(i) ?: continue
      val title = obj.optString("title").trim()
      val description = obj.optString("description").trim()
      val url = obj.optString("url").trim()
      val dateTs =
        obj.optLong("dateTimestamp", 0L).takeIf { it > 0L }
          ?: obj.optLong("publishTime", System.currentTimeMillis())
      val typeTitle = obj.optJSONObject("type")?.optString("title").orEmpty()
      val summaryText =
        listOf(typeTitle, description).filter { it.isNotBlank() }.joinToString(" — ").take(320)
      if (title.isNotBlank() && url.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_${url.hashCode()}",
            sourceId = source.id,
            sourceName = source.name,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            title = title,
            summary = summaryText,
            url = url,
            publishedAtMillis = normalizeEpochMillis(dateTs),
          )
        )
      }
    }
    return results
  }

  private fun parseKucoinCms(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val items = root.optJSONArray("items") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until items.length()) {
      val obj = items.optJSONObject(i) ?: continue
      val title = obj.optString("title").trim()
      val summary = RssAtomParser.cleanHtml(obj.optString("summary")).take(320)
      val path = obj.optString("path").trim()
      val id = obj.optLong("id", title.hashCode().toLong())
      val publishAt = obj.optLong("first_publish_at", System.currentTimeMillis() / 1000L)
      val fullUrl =
        when {
          path.startsWith("http") -> path
          path.startsWith("/") -> "https://www.kucoin.com/announcement$path"
          else -> "https://www.kucoin.com/announcement"
        }
      if (title.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_$id",
            sourceId = source.id,
            sourceName = source.name,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            title = title,
            summary = summary,
            url = fullUrl,
            publishedAtMillis = normalizeEpochMillis(publishAt),
          )
        )
      }
    }
    return results
  }

  private fun parseUpbitNotices(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val notices = root.optJSONObject("data")?.optJSONArray("notices") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until notices.length()) {
      val obj = notices.optJSONObject(i) ?: continue
      val id = obj.optLong("id", i.toLong())
      val title = obj.optString("title").trim()
      val category = obj.optString("category").trim()
      val listedAt = obj.optString("listed_at").ifBlank { obj.optString("first_listed_at") }
      if (title.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_$id",
            sourceId = source.id,
            sourceName = source.name,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            title = title,
            summary = if (category.isNotBlank()) "دسته‌بندی آپ‌بیت: $category" else "اطلاعیه صرافی آپ‌بیت",
            url = "https://upbit.com/service_center/notice?id=$id",
            publishedAtMillis = RssAtomParser.parseDateMillis(listedAt),
          )
        )
      }
    }
    return results
  }

  private fun parseHtxNotices(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val items = root.optJSONObject("data")?.optJSONArray("items") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until items.length()) {
      val obj = items.optJSONObject(i) ?: continue
      val id = obj.optLong("id", i.toLong())
      val title = obj.optString("title").trim()
      val showTime = obj.optLong("showTime", System.currentTimeMillis())
      if (title.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_$id",
            sourceId = source.id,
            sourceName = source.name,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            title = title,
            summary = "اطلاعیه لیستینگ صرافی HTX",
            url = "https://www.htx.com/support/en-us/detail/$id",
            publishedAtMillis = normalizeEpochMillis(showTime),
          )
        )
      }
    }
    return results
  }

  private fun parseCryptoCompareNews(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val data = root.optJSONArray("Data") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until data.length()) {
      val obj = data.optJSONObject(i) ?: continue
      val id = obj.optString("id").ifBlank { i.toString() }
      val title = obj.optString("title").trim()
      val body = RssAtomParser.cleanHtml(obj.optString("body")).take(340)
      val url = obj.optString("url").trim()
      val imageUrl = obj.optString("imageurl").takeIf { it.startsWith("http") }
      val publishedOn = obj.optLong("published_on", System.currentTimeMillis() / 1000L)
      val originalSource = obj.optJSONObject("source_info")?.optString("name").orEmpty()
      if (title.isNotBlank() && url.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_$id",
            sourceId = source.id,
            sourceName = originalSource.ifBlank { source.name },
            sourceNameFa = if (originalSource.isNotBlank()) originalSource else source.nameFa,
            tier = source.tier,
            title = title,
            summary = body,
            url = url,
            imageUrl = imageUrl,
            publishedAtMillis = normalizeEpochMillis(publishedOn),
          )
        )
      }
    }
    return results
  }

  private fun parseRedditJson(json: String, source: NewsSourceConfig): List<RawNewsItem> {
    val root = JSONObject(json)
    val children = root.optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
    val results = mutableListOf<RawNewsItem>()
    for (i in 0 until children.length()) {
      val post = children.optJSONObject(i)?.optJSONObject("data") ?: continue
      val id = post.optString("id").trim()
      val title = RssAtomParser.cleanHtml(post.optString("title")).trim()
      val selftext = RssAtomParser.cleanHtml(post.optString("selftext")).take(300)
      val permalink = post.optString("permalink").trim()
      val createdUtc = post.optDouble("created_utc", (System.currentTimeMillis() / 1000.0)).toLong()
      val postUrl =
        if (permalink.isNotBlank()) "https://www.reddit.com$permalink" else post.optString("url")
      if (title.isNotBlank() && postUrl.isNotBlank()) {
        results.add(
          RawNewsItem(
            externalId = "${source.id}_$id",
            sourceId = source.id,
            sourceName = source.name,
            sourceNameFa = source.nameFa,
            tier = source.tier,
            title = title,
            summary = selftext.ifBlank { "پست جدید در شبکه اجتماعی ردیت (${source.name})" },
            url = postUrl,
            publishedAtMillis = normalizeEpochMillis(createdUtc),
          )
        )
      }
    }
    return results
  }

  private fun discoverAndParseAlternateFeed(
    htmlBody: String,
    source: NewsSourceConfig,
  ): List<RawNewsItem> {
    if (!htmlBody.contains("<link", ignoreCase = true)) return emptyList()
    val linkRegex = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
    val typeRegex = Regex("""type\s*=\s*["'](application/(?:rss|atom)\+xml)["']""", RegexOption.IGNORE_CASE)
    val hrefRegex = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

    val discoveredHref =
      linkRegex
        .findAll(htmlBody)
        .firstNotNullOfOrNull { tagMatch ->
          val tag = tagMatch.value
          if (typeRegex.containsMatchIn(tag)) hrefRegex.find(tag)?.groupValues?.getOrNull(1)
          else null
        } ?: return emptyList()

    val resolvedUrl = source.url.toHttpUrlOrNull()?.resolve(discoveredHref)?.toString() ?: return emptyList()
    val req =
      Request.Builder()
        .url(resolvedUrl)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
        .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
        .build()

    return client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) emptyList()
      else RssAtomParser.parse(resp.body?.string().orEmpty(), source)
    }
  }

  private fun normalizeEpochMillis(value: Long): Long {
    return if (value in 1L..9_999_999_999L) value * 1000L else value
  }
}
