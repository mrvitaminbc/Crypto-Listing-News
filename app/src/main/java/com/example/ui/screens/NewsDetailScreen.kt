package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.JalaliDateFormatter
import com.example.domain.PersianCryptoTranslator
import com.example.model.ListingNewsItem
import com.example.model.PumpImpactLevel
import com.example.model.TokenMarketQuote
import com.example.ui.components.ExchangeMonogram
import com.example.ui.components.PumpGaugeRing
import com.example.ui.components.formatPercentCompact
import com.example.ui.components.formatPriceCompact
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareNewsItem
import com.example.ui.theme.LocalRadarColors
import com.example.ui.theme.VazirmatnFamily
import java.util.Locale

@Composable
fun NewsDetailScreen(
  item: ListingNewsItem?,
  marketQuotes: Map<String, TokenMarketQuote>,
  onToggleBookmark: (ListingNewsItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (item == null) {
    Column(
      modifier = modifier.fillMaxSize().padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text("خبر مورد نظر یافت نشد.", style = MaterialTheme.typography.titleMedium)
    }
    return
  }

  NewsDetailContent(
    item = item,
    marketQuotes = marketQuotes,
    onToggleBookmark = onToggleBookmark,
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .padding(bottom = 16.dp),
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsDetailContent(
  item: ListingNewsItem,
  marketQuotes: Map<String, TokenMarketQuote>,
  onToggleBookmark: (ListingNewsItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val radarColors = LocalRadarColors.current
  val accentColor =
    when {
      item.isPreListingAlert -> radarColors.preListingAmber
      item.impactLevel == PumpImpactLevel.CRITICAL -> radarColors.pumpCriticalRed
      item.impactLevel == PumpImpactLevel.HIGH -> radarColors.listingEmerald
      else -> radarColors.mediaCyan
    }

  val matchedQuotes =
    item.tickers.mapNotNull { ticker -> marketQuotes[ticker.uppercase(Locale.US)] }

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (!item.imageUrl.isNullOrBlank()) {
      AsyncImage(
        model = item.imageUrl,
        contentDescription = item.title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      )
    }

    // Source Header + Inline Bookmark action
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ExchangeMonogram(
          sourceId = item.sourceId,
          sourceName = item.sourceName,
          accentColor = accentColor,
          size = 34.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = item.sourceNameFa,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.corroborationCount >= 2) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "تایید چندمنبعی",
                tint = radarColors.listingEmerald,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Text(
            text = "${item.tier.labelFa}  •  ${item.stage.labelFa}",
            style = MaterialTheme.typography.bodySmall,
            color = accentColor,
          )
        }
      }

      IconButton(
        onClick = { onToggleBookmark(item) },
        modifier = Modifier.testTag("detail_inline_bookmark_button"),
      ) {
        Icon(
          imageVector =
            if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = if (item.isBookmarked) "حذف نشان" else "نشان کردن",
          tint =
            if (item.isBookmarked) radarColors.preListingAmber
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (item.persianHeadline.isNotBlank() && !PersianCryptoTranslator.isPersianText(item.title)) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.1f),
        border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.35f)),
      ) {
        Text(
          text = item.persianHeadline,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = accentColor,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }

    Text(
      text = item.title,
      style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Content),
      color = MaterialTheme.colorScheme.onSurface,
    )

    if (matchedQuotes.isNotEmpty()) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        matchedQuotes.forEach { quote ->
          val isUp = quote.change24hPercent >= 0
          val qColor = if (isUp) radarColors.listingEmerald else radarColors.pumpCriticalRed
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = qColor.copy(alpha = 0.1f),
            border = BorderStroke(0.5.dp, qColor.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "$${quote.symbol}",
                style =
                  MaterialTheme.typography.labelLarge.copy(
                    fontFamily = VazirmatnFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = formatPriceCompact(quote.priceUsd),
                style =
                  MaterialTheme.typography.labelLarge.copy(
                    fontFamily = VazirmatnFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold,
                  ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = formatPercentCompact(quote.change24hPercent),
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontFamily = VazirmatnFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                  ),
                color = qColor,
              )
            }
          }
        }
      }
    }

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.CalendarMonth,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = JalaliDateFormatter.formatJalaliDateTime(item.publishedAtMillis),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "${JalaliDateFormatter.formatRelativeFa(item.publishedAtMillis)}  •  ${JalaliDateFormatter.formatUtcGregorian(item.publishedAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (item.listingTimeHint != null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = radarColors.preListingAmber,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = item.listingTimeHint,
            style = MaterialTheme.typography.labelLarge,
            color = radarColors.preListingAmber,
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = accentColor.copy(alpha = 0.08f),
      border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.35f)),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        PumpGaugeRing(score = item.pumpScore, accentColor = accentColor, size = 64.dp)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = item.impactLevel.labelFa,
            style = MaterialTheme.typography.titleSmall,
            color = accentColor,
          )
          Text(
            text = item.signalReasonFa,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = "متن و خلاصه خبر",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = item.summary,
        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    if (item.tickers.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "نمادهای شناسایی‌شده در خبر",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item.tickers.forEach { ticker ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Text(
                text = "$$ticker",
                style =
                  MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VazirmatnFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(2.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = { openExternalUrl(context, item.url) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).testTag("detail_open_source_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Text("  مشاهده در منبع اصلی")
      }

      OutlinedButton(
        onClick = { shareNewsItem(context, item) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("detail_share_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Text("  اشتراک‌گذاری")
      }
    }
  }
}
