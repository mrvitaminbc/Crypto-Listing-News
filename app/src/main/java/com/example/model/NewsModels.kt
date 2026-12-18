package com.example.model

import androidx.compose.runtime.Immutable

enum class ExchangeTier(
  val labelFa: String,
  val shortLabelFa: String,
  val priorityWeight: Int,
) {
  TIER_1_MAJOR("صرافی بزرگ جهانی", "صرافی بزرگ", 40),
  TIER_2_MID("صرافی متوسط جهانی", "صرافی متوسط", 26),
  REGIONAL("صرافی منطقه‌ای", "منطقه‌ای", 22),
  CREDIBLE_MEDIA("منبع معتبر خبری", "رسانه معتبر", 16),
  SOCIAL("شبکه اجتماعی", "شبکه اجتماعی", 12),
}

enum class ListingStage(val labelFa: String) {
  PRE_LISTING("هشدار پیش از لیست شدن"),
  NEW_LISTING("لیست شدن جدید"),
  MARKET_CATALYST("خبر محرک قیمت و پامپ"),
  GENERAL_MARKET("اخبار بازار و صرافی"),
}

enum class PumpImpactLevel(val labelFa: String, val minScore: Int) {
  CRITICAL("پامپ بسیار محتمل (فوری)", 75),
  HIGH("تاثیرگذاری بالا", 58),
  MEDIUM("تاثیرگذاری متوسط", 40),
  LOW("خبر عادی", 0),
}

enum class SourceProtocol {
  BINANCE_CMS,
  BYBIT_V5,
  OKX_V5,
  KUCOIN_CMS,
  UPBIT_API,
  HTX_API,
  CRYPTOCOMPARE_NEWS,
  RSS_OR_ATOM,
  REDDIT_JSON,
}

@Immutable
data class NewsSourceConfig(
  val id: String,
  val name: String,
  val nameFa: String,
  val tier: ExchangeTier,
  val protocol: SourceProtocol,
  val url: String,
  val descriptionFa: String,
  val defaultEnabled: Boolean = true,
  val isCustom: Boolean = false,
)

data class RawNewsItem(
  val externalId: String,
  val sourceId: String,
  val sourceName: String,
  val sourceNameFa: String,
  val tier: ExchangeTier,
  val title: String,
  val summary: String,
  val url: String,
  val imageUrl: String? = null,
  val publishedAtMillis: Long,
)

@Immutable
data class ListingNewsItem(
  val id: String,
  val sourceId: String,
  val sourceName: String,
  val sourceNameFa: String,
  val tier: ExchangeTier,
  val title: String,
  val persianHeadline: String,
  val summary: String,
  val url: String,
  val imageUrl: String? = null,
  val publishedAtMillis: Long,
  val fetchedAtMillis: Long,
  val stage: ListingStage,
  val impactLevel: PumpImpactLevel,
  val pumpScore: Int,
  val signalReasonFa: String,
  val listingTimeHint: String? = null,
  val corroborationCount: Int = 1,
  val tickers: List<String>,
  val isPreListingAlert: Boolean,
  val isBookmarked: Boolean = false,
  val isNotified: Boolean = false,
)

@Immutable
data class TokenMarketQuote(
  val symbol: String,
  val priceUsd: Double,
  val change24hPercent: Double,
)

@Immutable
data class SourceSyncStatus(
  val sourceId: String,
  val sourceNameFa: String,
  val tier: ExchangeTier,
  val isSuccess: Boolean,
  val itemCount: Int,
  val latencyMs: Long,
  val lastSyncMillis: Long,
  val errorMessage: String? = null,
)

enum class FeedFilter(val labelFa: String) {
  ALL("همه"),
  PRE_LISTING("پیش‌عرضه"),
  PUMP_SIGNAL("محرک پامپ"),
  TIER_1("صرافی بزرگ"),
  TIER_2("صرافی متوسط"),
  REGIONAL("منطقه‌ای"),
  SOCIAL("اجتماعی"),
  BOOKMARKS("نشان‌شده"),
}

enum class TimeWindowFilter(val labelFa: String, val hours: Long?) {
  ALL_TIME("همه زمان‌ها", null),
  LAST_1H("۱ ساعت اخیر", 1L),
  LAST_24H("۲۴ ساعت اخیر", 24L),
}

enum class SortOrder(val labelFa: String) {
  LATEST("جدیدترین"),
  HIGHEST_PUMP("بیشترین پامپ"),
}

enum class ThemeMode(val labelFa: String) {
  SYSTEM("هماهنگ با سیستم"),
  LIGHT("پوسته روشن"),
  DARK("پوسته تیره"),
}

@Immutable
data class UserPreferences(
  val disabledSourceIds: Set<String> = emptySet(),
  val backgroundMonitoringEnabled: Boolean = true,
  val preListingAlertsEnabled: Boolean = true,
  val pumpAlertsEnabled: Boolean = true,
  val tier1OnlyAlerts: Boolean = false,
  val minPumpAlertScore: Int = 60,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val compactMode: Boolean = false,
  val sortOrder: SortOrder = SortOrder.LATEST,
  val showOnboardingTip: Boolean = true,
  val lastSyncMillis: Long = 0L,
)
