package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ExchangeTier
import com.example.model.ListingNewsItem
import com.example.model.ListingStage
import com.example.model.PumpImpactLevel
import com.example.model.SourceSyncStatus

@Entity(
  tableName = "listing_news",
  indices = [
    Index(value = ["publishedAtMillis"]),
    Index(value = ["pumpScore"]),
    Index(value = ["isPreListingAlert"]),
  ],
)
data class NewsEntity(
  @PrimaryKey val id: String,
  val sourceId: String,
  val sourceName: String,
  val sourceNameFa: String,
  val tierName: String,
  val title: String,
  val persianHeadline: String,
  val summary: String,
  val url: String,
  val imageUrl: String?,
  val publishedAtMillis: Long,
  val fetchedAtMillis: Long,
  val stageName: String,
  val impactLevelName: String,
  val pumpScore: Int,
  val signalReasonFa: String,
  val listingTimeHint: String?,
  val corroborationCount: Int,
  val tickersCsv: String,
  val isPreListingAlert: Boolean,
  val isBookmarked: Boolean,
  val isNotified: Boolean,
) {
  fun toDomain(): ListingNewsItem =
    ListingNewsItem(
      id = id,
      sourceId = sourceId,
      sourceName = sourceName,
      sourceNameFa = sourceNameFa,
      tier = runCatching { ExchangeTier.valueOf(tierName) }.getOrDefault(ExchangeTier.CREDIBLE_MEDIA),
      title = title,
      persianHeadline = persianHeadline,
      summary = summary,
      url = url,
      imageUrl = imageUrl,
      publishedAtMillis = publishedAtMillis,
      fetchedAtMillis = fetchedAtMillis,
      stage = runCatching { ListingStage.valueOf(stageName) }.getOrDefault(ListingStage.GENERAL_MARKET),
      impactLevel =
        runCatching { PumpImpactLevel.valueOf(impactLevelName) }.getOrDefault(PumpImpactLevel.LOW),
      pumpScore = pumpScore,
      signalReasonFa = signalReasonFa,
      listingTimeHint = listingTimeHint,
      corroborationCount = corroborationCount,
      tickers = tickersCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
      isPreListingAlert = isPreListingAlert,
      isBookmarked = isBookmarked,
      isNotified = isNotified,
    )

  companion object {
    fun fromDomain(item: ListingNewsItem, isBookmarked: Boolean, isNotified: Boolean): NewsEntity =
      NewsEntity(
        id = item.id,
        sourceId = item.sourceId,
        sourceName = item.sourceName,
        sourceNameFa = item.sourceNameFa,
        tierName = item.tier.name,
        title = item.title,
        persianHeadline = item.persianHeadline,
        summary = item.summary,
        url = item.url,
        imageUrl = item.imageUrl,
        publishedAtMillis = item.publishedAtMillis,
        fetchedAtMillis = item.fetchedAtMillis,
        stageName = item.stage.name,
        impactLevelName = item.impactLevel.name,
        pumpScore = item.pumpScore,
        signalReasonFa = item.signalReasonFa,
        listingTimeHint = item.listingTimeHint,
        corroborationCount = item.corroborationCount,
        tickersCsv = item.tickers.joinToString(","),
        isPreListingAlert = item.isPreListingAlert,
        isBookmarked = isBookmarked,
        isNotified = isNotified,
      )
  }
}

@Entity(tableName = "watchlist_tokens")
data class WatchlistEntity(
  @PrimaryKey val symbol: String,
  val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "source_statuses")
data class SourceStatusEntity(
  @PrimaryKey val sourceId: String,
  val sourceNameFa: String,
  val tierName: String,
  val isSuccess: Boolean,
  val itemCount: Int,
  val latencyMs: Long,
  val lastSyncMillis: Long,
  val errorMessage: String?,
) {
  fun toDomain(): SourceSyncStatus =
    SourceSyncStatus(
      sourceId = sourceId,
      sourceNameFa = sourceNameFa,
      tier = runCatching { ExchangeTier.valueOf(tierName) }.getOrDefault(ExchangeTier.CREDIBLE_MEDIA),
      isSuccess = isSuccess,
      itemCount = itemCount,
      latencyMs = latencyMs,
      lastSyncMillis = lastSyncMillis,
      errorMessage = errorMessage,
    )

  companion object {
    fun fromDomain(status: SourceSyncStatus): SourceStatusEntity =
      SourceStatusEntity(
        sourceId = status.sourceId,
        sourceNameFa = status.sourceNameFa,
        tierName = status.tier.name,
        isSuccess = status.isSuccess,
        itemCount = status.itemCount,
        latencyMs = status.latencyMs,
        lastSyncMillis = status.lastSyncMillis,
        errorMessage = status.errorMessage,
      )
  }
}

@Entity(tableName = "custom_sources")
data class CustomSourceEntity(
  @PrimaryKey val id: String,
  val nameFa: String,
  val url: String,
  val tierName: String,
  val protocolName: String,
  val isEnabled: Boolean = true,
  val addedAtMillis: Long = System.currentTimeMillis(),
) {
  fun toConfig(): com.example.model.NewsSourceConfig {
    val tier =
      runCatching { ExchangeTier.valueOf(tierName) }.getOrDefault(ExchangeTier.CREDIBLE_MEDIA)
    val protocol =
      runCatching { com.example.model.SourceProtocol.valueOf(protocolName) }
        .getOrDefault(com.example.model.SourceProtocol.RSS_OR_ATOM)
    return com.example.model.NewsSourceConfig(
      id = id,
      name = nameFa,
      nameFa = nameFa,
      tier = tier,
      protocol = protocol,
      url = url,
      descriptionFa = url,
      defaultEnabled = isEnabled,
      isCustom = true,
    )
  }
}
