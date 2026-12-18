package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.JalaliDateFormatter
import com.example.domain.PersianCryptoTranslator
import com.example.model.ExchangeTier
import com.example.model.ListingNewsItem
import com.example.model.PumpImpactLevel
import com.example.model.TokenMarketQuote
import com.example.ui.theme.LocalRadarColors
import com.example.ui.theme.VazirmatnFamily
import java.util.Locale

@Composable
fun EditorialTelemetryHeader(
  totalNewsCount: Int,
  preListingCount: Int,
  highPumpCount: Int,
  lastSyncMillis: Long,
  activeSourcesCount: Int,
  isRefreshing: Boolean,
  onFilterPreListing: () -> Unit,
  onFilterPump: () -> Unit,
  onFilterAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val radarColors = LocalRadarColors.current
  val haptics = LocalHapticFeedback.current
  val infiniteTransition = rememberInfiniteTransition(label = "radar_pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
      label = "pulse_scale",
    )

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .drawBehind {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    radarColors.listingEmerald.copy(alpha = 0.08f),
                    Color.Transparent,
                  )
              )
          )
          val center = Offset(size.width * 0.12f, size.height * 0.25f)
          drawCircle(
            color = radarColors.listingEmerald.copy(alpha = 0.05f * pulseScale),
            radius = size.height * 0.85f,
            center = center,
          )
        }
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(7.dp)
              .clip(CircleShape)
              .background(radarColors.listingEmerald.copy(alpha = pulseScale))
        )
        Text(
          text =
            if (isRefreshing) "در حال دریافت جریانی از صرافی‌ها..."
            else "پایش زنده ${JalaliDateFormatter.toPersianDigits(activeSourcesCount)} منبع",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text =
          if (lastSyncMillis > 0L) "بروزرسانی: ${JalaliDateFormatter.formatRelativeFa(lastSyncMillis)}"
          else "آماده پایش",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TelemetryKpiCell(
        value = JalaliDateFormatter.toPersianDigits(preListingCount),
        label = "پیش از لیست",
        accentColor = radarColors.preListingAmber,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onFilterPreListing()
        },
        modifier = Modifier.weight(1f),
      )

      VerticalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(vertical = 8.dp),
      )

      TelemetryKpiCell(
        value = JalaliDateFormatter.toPersianDigits(highPumpCount),
        label = "محرک پامپ",
        accentColor = radarColors.pumpCriticalRed,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onFilterPump()
        },
        modifier = Modifier.weight(1f),
      )

      VerticalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(vertical = 8.dp),
      )

      TelemetryKpiCell(
        value = JalaliDateFormatter.toPersianDigits(totalNewsCount),
        label = "کل اخبار",
        accentColor = radarColors.listingEmerald,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onFilterAll()
        },
        modifier = Modifier.weight(1f),
      )
    }

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
  }
}

@Composable
private fun TelemetryKpiCell(
  value: String,
  label: String,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      style =
        MaterialTheme.typography.headlineMedium.copy(
          fontFamily = VazirmatnFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold,
        ),
      color = accentColor,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun OnboardingTipBanner(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val radarColors = LocalRadarColors.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(radarColors.listingEmerald.copy(alpha = 0.08f))
        .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = Icons.Outlined.Lightbulb,
      contentDescription = null,
      tint = radarColors.listingEmerald,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = "برای جزئیات کامل، قیمت لحظه‌ای و لینک منبع روی هر خبر ضربه بزنید.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    IconButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_onboarding_button")) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "بستن راهنما",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun BreakingTickerTape(
  items: List<ListingNewsItem>,
  marketQuotes: Map<String, TokenMarketQuote>,
  onItemClick: (ListingNewsItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  val radarColors = LocalRadarColors.current

  Column(
    modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "سیگنال‌های فوری لحظه",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "پامپ و پیش‌عرضه",
        style = MaterialTheme.typography.labelSmall,
        color = radarColors.preListingAmber,
      )
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
      items(items.take(8), key = { "tape_${it.id}" }) { item ->
        val accent =
          if (item.isPreListingAlert) radarColors.preListingAmber
          else radarColors.pumpCriticalRed
        val ticker = item.tickers.firstOrNull()
        val quote = ticker?.let { marketQuotes[it.uppercase(Locale.US)] }

        Surface(
          onClick = { onItemClick(item) },
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(0.6.dp, accent.copy(alpha = 0.42f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
            Text(
              text = ticker?.let { "$$it" } ?: item.sourceName.take(6).uppercase(),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = VazirmatnFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold,
                ),
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (quote != null) {
              val isUp = quote.change24hPercent >= 0
              val changeColor =
                if (isUp) radarColors.listingEmerald else radarColors.pumpCriticalRed
              Text(
                text = formatPercentCompact(quote.change24hPercent),
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VazirmatnFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                  ),
                color = changeColor,
              )
            } else {
              Text(
                text = JalaliDateFormatter.toPersianDigits(item.pumpScore),
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VazirmatnFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                  ),
                color = accent,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun TrendingTokensStrip(
  trendingTokens: List<Pair<String, Int>>,
  marketQuotes: Map<String, TokenMarketQuote>,
  onTokenClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (trendingTokens.isEmpty()) return
  val radarColors = LocalRadarColors.current

  LazyRow(
    modifier = modifier.fillMaxWidth().padding(bottom = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(horizontal = 16.dp),
  ) {
    items(trendingTokens, key = { "trend_${it.first}" }) { (symbol, sourceCount) ->
      val quote = marketQuotes[symbol.uppercase(Locale.US)]
      Surface(
        onClick = { onTokenClick(symbol) },
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "#$symbol",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFamily = VazirmatnFamily,
                fontWeight = FontWeight.Bold,
              ),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${JalaliDateFormatter.toPersianDigits(sourceCount)} منبع",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (quote != null) {
            val isUp = quote.change24hPercent >= 0
            Text(
              text = formatPriceCompact(quote.priceUsd),
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = VazirmatnFamily,
                  fontFeatureSettings = "tnum",
                ),
              color = if (isUp) radarColors.listingEmerald else radarColors.pumpCriticalRed,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ShimmerNewsSkeletonList(count: Int = 5, modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "shimmer_loading")
  val shift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1000f,
      animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
      label = "shimmer_shift",
    )

  val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val highlightColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val brush =
    Brush.linearGradient(
      colors = listOf(baseColor, highlightColor, baseColor),
      start = Offset(shift - 300f, 0f),
      end = Offset(shift, 200f),
    )

  Column(modifier = modifier.fillMaxWidth()) {
    repeat(count) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)).background(brush))
            Box(modifier = Modifier.width(110.dp).height(11.dp).clip(RoundedCornerShape(5.dp)).background(brush))
          }
          Box(modifier = Modifier.width(34.dp).height(20.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        }
        Box(modifier = Modifier.fillMaxWidth().height(15.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        Box(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
fun PumpGaugeRing(
  score: Int,
  accentColor: Color,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 3.5.dp.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawArc(
        color = accentColor,
        startAngle = -90f,
        sweepAngle = (score.coerceIn(0, 100) / 100f) * 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    Text(
      text = JalaliDateFormatter.toPersianDigits(score),
      style =
        MaterialTheme.typography.labelMedium.copy(
          fontFamily = VazirmatnFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold,
        ),
      color = accentColor,
    )
  }
}

@Composable
fun ExchangeMonogram(
  sourceId: String,
  sourceName: String,
  accentColor: Color,
  size: Dp = 28.dp,
  modifier: Modifier = Modifier,
) {
  val code =
    when {
      sourceId.contains("binance") -> "BN"
      sourceId.contains("okx") -> "OK"
      sourceId.contains("bybit") -> "BY"
      sourceId.contains("upbit") -> "UP"
      sourceId.contains("kraken") -> "KR"
      sourceId.contains("kucoin") -> "KC"
      sourceId.contains("htx") -> "HT"
      sourceId.contains("bitfinex") -> "BF"
      sourceId.contains("nobitex") -> "NB"
      sourceId.contains("wallex") -> "WL"
      sourceId.contains("bitpin") -> "BP"
      sourceId.contains("ramzinex") -> "RM"
      sourceId.contains("tabdeal") -> "TB"
      sourceId.contains("reddit") -> "RD"
      sourceId.contains("coindesk") -> "CD"
      sourceId.contains("cointelegraph") -> "CT"
      sourceId.contains("decrypt") -> "DC"
      sourceId.contains("theblock") -> "TB"
      sourceId.contains("utoday") -> "UT"
      else -> sourceName.take(2).uppercase().ifBlank { "CR" }
    }

  Surface(
    modifier = modifier.size(size),
    shape = RoundedCornerShape(8.dp),
    color = accentColor.copy(alpha = 0.13f),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = code,
        style =
          MaterialTheme.typography.labelSmall.copy(
            fontFamily = VazirmatnFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (size < 32.dp) 10.sp else 12.sp,
          ),
        color = accentColor,
      )
    }
  }
}

/**
 * Borderless Editorial Fintech Row: replaces boxy cards with clean full-width rows,
 * hairline dividers, live market price context, and crisp typographic hierarchy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorialNewsRow(
  item: ListingNewsItem,
  watchlistTokens: List<String>,
  marketQuotes: Map<String, TokenMarketQuote>,
  compactMode: Boolean,
  onClick: () -> Unit,
  onToggleBookmark: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val radarColors = LocalRadarColors.current
  val haptics = LocalHapticFeedback.current
  val matchesWatchlist =
    item.tickers.any { ticker -> watchlistTokens.any { it.equals(ticker, ignoreCase = true) } }

  val accentColor =
    when {
      item.isPreListingAlert -> radarColors.preListingAmber
      item.impactLevel == PumpImpactLevel.CRITICAL -> radarColors.pumpCriticalRed
      item.impactLevel == PumpImpactLevel.HIGH -> radarColors.listingEmerald
      item.tier == ExchangeTier.SOCIAL -> radarColors.socialViolet
      else -> radarColors.mediaCyan
    }

  val hasPriorityStripe =
    item.isPreListingAlert || item.impactLevel == PumpImpactLevel.CRITICAL || matchesWatchlist
  val showPersianDigest =
    item.persianHeadline.isNotBlank() && !PersianCryptoTranslator.isPersianText(item.title)

  val primaryQuote =
    item.tickers.firstNotNullOfOrNull { marketQuotes[it.uppercase(Locale.US)] }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("news_item_card")
        .background(
          if (hasPriorityStripe) accentColor.copy(alpha = 0.045f)
          else Color.Transparent
        )
        .clickable(onClick = onClick)
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
      if (hasPriorityStripe) {
        Box(modifier = Modifier.width(3.dp).fillMaxHeight().background(accentColor))
      }

      Column(
        modifier =
          Modifier.weight(1f)
            .padding(
              horizontal = 16.dp,
              vertical = if (compactMode) 11.dp else 15.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 9.dp),
      ) {
        // Layer 1: Exchange meta + Live Price + Pump Score badge
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ExchangeMonogram(
              sourceId = item.sourceId,
              sourceName = item.sourceName,
              accentColor = accentColor,
              size = 26.dp,
            )

            Text(
              text = item.sourceNameFa.substringBefore(" ("),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            if (item.corroborationCount >= 2) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "تایید چندمنبعی",
                tint = radarColors.listingEmerald,
                modifier = Modifier.size(14.dp),
              )
            }

            Text(
              text = "• ${JalaliDateFormatter.formatRelativeFa(item.publishedAtMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (primaryQuote != null) {
              val isUp = primaryQuote.change24hPercent >= 0
              val qColor = if (isUp) radarColors.listingEmerald else radarColors.pumpCriticalRed
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = qColor.copy(alpha = 0.12f),
              ) {
                Text(
                  text =
                    "${primaryQuote.symbol} ${formatPriceCompact(primaryQuote.priceUsd)} (${formatPercentCompact(primaryQuote.change24hPercent)})",
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontFamily = VazirmatnFamily,
                      fontFeatureSettings = "tnum",
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = qColor,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
              }
            }

            // Minimal numeric score badge
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = accentColor.copy(alpha = 0.14f),
            ) {
              Text(
                text = JalaliDateFormatter.toPersianDigits(item.pumpScore),
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontFamily = VazirmatnFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                  ),
                color = accentColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }

        // Layer 2: Bold Headline + Muted Original + Optional Thumbnail
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (item.isPreListingAlert || item.impactLevel == PumpImpactLevel.CRITICAL || matchesWatchlist) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector =
                    when {
                      item.isPreListingAlert -> Icons.Filled.NotificationsActive
                      matchesWatchlist -> Icons.Filled.Star
                      else -> Icons.Filled.Bolt
                    },
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text =
                    when {
                      item.isPreListingAlert -> "پیش از لیست شدن"
                      matchesWatchlist -> "واچ‌لیست"
                      else -> "محرک پامپ فوری"
                    },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = accentColor,
                )
                if (item.listingTimeHint != null) {
                  Text(
                    text = "• ${item.listingTimeHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = radarColors.preListingAmber,
                  )
                }
              }
            }

            Text(
              text = if (showPersianDigest) item.persianHeadline else item.title,
              style =
                (if (compactMode) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.titleMedium)
                  .copy(
                    fontWeight = FontWeight.SemiBold,
                    textDirection = TextDirection.Content,
                    lineHeight = 23.sp,
                  ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = if (compactMode) 2 else 3,
              overflow = TextOverflow.Ellipsis,
            )

            if (showPersianDigest) {
              Text(
                text = item.title,
                style =
                  MaterialTheme.typography.bodySmall.copy(
                    textDirection = TextDirection.Ltr,
                    lineHeight = 18.sp,
                  ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (compactMode) 1 else 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (!compactMode && !item.imageUrl.isNullOrBlank()) {
            AsyncImage(
              model = item.imageUrl,
              contentDescription = item.title,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(64.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
          }
        }

        // Layer 3: Quiet micro-footer (date + tickers + single bookmark button)
        if (!compactMode) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = JalaliDateFormatter.formatJalaliCompact(item.publishedAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (item.tickers.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  item.tickers.take(3).forEach { ticker ->
                    val isWatched = watchlistTokens.any { it.equals(ticker, ignoreCase = true) }
                    Text(
                      text = "$$ticker",
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontFamily = VazirmatnFamily,
                          fontWeight = FontWeight.Bold,
                        ),
                      color =
                        if (isWatched) radarColors.preListingAmber
                        else MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }

            IconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleBookmark()
              },
              modifier = Modifier.testTag("bookmark_button"),
            ) {
              Icon(
                imageVector =
                  if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (item.isBookmarked) "حذف نشان" else "نشان کردن خبر",
                tint =
                  if (item.isBookmarked) radarColors.preListingAmber
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }
    }

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
  }
}

fun formatPriceCompact(price: Double): String {
  return when {
    price >= 1000.0 -> String.format(Locale.US, "$%.0f", price)
    price >= 1.0 -> String.format(Locale.US, "$%.2f", price)
    price >= 0.01 -> String.format(Locale.US, "$%.4f", price)
    else -> String.format(Locale.US, "$%.6f", price)
  }
}

fun formatPercentCompact(percent: Double): String {
  val sign = if (percent >= 0) "+" else ""
  return String.format(Locale.US, "%s%.1f%%", sign, percent)
}

fun openExternalUrl(context: Context, url: String) {
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
  }
}

fun shareNewsItem(context: Context, item: ListingNewsItem) {
  runCatching {
    val text = buildString {
      appendLine("📢 ${item.sourceNameFa}")
      if (item.persianHeadline.isNotBlank() && item.persianHeadline != item.title) {
        appendLine("🔹 ${item.persianHeadline}")
      }
      appendLine(item.title)
      appendLine("📅 ${JalaliDateFormatter.formatJalaliDateTime(item.publishedAtMillis)}")
      appendLine("⚡ شاخص تاثیر: ${item.pumpScore}/100")
      append(item.url)
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
    context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری خبر"))
  }
}
