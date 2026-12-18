package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.JalaliDateFormatter
import com.example.model.ExchangeTier
import com.example.model.NewsSourceConfig
import com.example.model.SourceSyncStatus
import com.example.ui.components.ExchangeMonogram
import com.example.ui.theme.LocalRadarColors
import com.example.ui.theme.VazirmatnFamily
import com.example.ui.viewmodel.ListingRadarUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourcesScreen(
  uiState: ListingRadarUiState,
  onToggleSource: (String, Boolean) -> Unit,
  onAddCustomSource: (String, String, ExchangeTier) -> Unit,
  onDeleteCustomSource: (String) -> Unit,
  onClearCustomSourceFeedback: () -> Unit,
  onRefreshNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val radarColors = LocalRadarColors.current
  val haptics = LocalHapticFeedback.current
  val grouped = uiState.sourceConfigs.groupBy { it.tier }

  val totalSourcesCount = uiState.sourceConfigs.size + uiState.customSources.size
  val enabledCount =
    uiState.sourceConfigs.count { it.id !in uiState.preferences.disabledSourceIds } +
      uiState.customSources.count { it.defaultEnabled }
  val healthyCount = uiState.sourceStatuses.values.count { it.isSuccess }

  var customUrlInput by remember { mutableStateOf("") }
  var customNameInput by remember { mutableStateOf("") }
  var selectedCustomTier by remember { mutableStateOf(ExchangeTier.CREDIBLE_MEDIA) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item(key = "sources_summary_header") {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Icon(
              imageVector = Icons.Outlined.Hub,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "شبکه منابع و صرافی‌ها",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text =
                "${JalaliDateFormatter.toPersianDigits(enabledCount)} از ${JalaliDateFormatter.toPersianDigits(totalSourcesCount)} فعال",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Text(
          text =
            if (uiState.sourceStatuses.isNotEmpty()) {
              "در آخرین پایش، ${JalaliDateFormatter.toPersianDigits(healthyCount)} منبع با موفقیت پاسخ دادند."
            } else {
              "پوشش جریانی صرافی‌های بزرگ، متوسط، منطقه‌ای، رسانه‌های معتبر و منابع سفارشی."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
          onClick = onRefreshNow,
          enabled = !uiState.isRefreshing,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("sources_sync_button"),
        ) {
          if (uiState.isRefreshing) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            if (uiState.isRefreshing) "  در حال پایش منابع..."
            else "  تست و بروزرسانی همه منابع"
          )
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Custom Source Form Section
    item(key = "add_custom_source_section") {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AddLink,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "افزودن منبع جدید با لینک سفارشی",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Text(
          text =
            "لینک RSS/Atom، نشانی وبلاگ یا صفحه اخبار صرافی و لینک ردیت (reddit.com/r/...) را وارد کنید تا در پایش اخبار قرار گیرد.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          TextField(
            value = customUrlInput,
            onValueChange = {
              customUrlInput = it
              if (uiState.customSourceFeedback != null) onClearCustomSourceFeedback()
            },
            placeholder = {
              Text(
                text = "https://example.com/feed",
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
            colors =
              TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
              ),
            modifier = Modifier.fillMaxWidth().testTag("custom_source_url_input"),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          TextField(
            value = customNameInput,
            onValueChange = { customNameInput = it },
            placeholder = {
              Text(
                text = "نام نمایشی منبع (اختیاری، مثلاً مکسی یا کوین‌بیس)",
                style = MaterialTheme.typography.bodyMedium,
              )
            },
            singleLine = true,
            colors =
              TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
              ),
            modifier = Modifier.fillMaxWidth().testTag("custom_source_name_input"),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "دسته‌بندی منبع:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ExchangeTier.entries.forEach { tier ->
              val selected = selectedCustomTier == tier
              Surface(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedCustomTier = tier
                },
                shape = RoundedCornerShape(10.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                border =
                  BorderStroke(
                    width = 0.6.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                  ),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text(
                  text = tier.shortLabelFa,
                  style =
                    MaterialTheme.typography.labelMedium.copy(
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
              }
            }
          }
        }

        AnimatedVisibility(visible = uiState.customSourceFeedback != null) {
          val fb = uiState.customSourceFeedback.orEmpty()
          val accent =
            if (uiState.isCustomSourceError) radarColors.pumpCriticalRed
            else radarColors.listingEmerald
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.1f),
            border = BorderStroke(0.5.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = fb,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = onClearCustomSourceFeedback) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "بستن پیام",
                  tint = accent,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val urlToSubmit = customUrlInput
            val nameToSubmit = customNameInput
            onAddCustomSource(nameToSubmit, urlToSubmit, selectedCustomTier)
            if (urlToSubmit.trim().contains('.')) {
              customUrlInput = ""
              customNameInput = ""
            }
          },
          enabled = customUrlInput.trim().isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("add_custom_source_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.AddLink,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Text("  افزودن و فعال‌سازی لینک")
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    // User Custom Sources List (if any)
    if (uiState.customSources.isNotEmpty()) {
      item(key = "custom_sources_header") {
        Column(
          modifier =
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "منابع سفارشی شما",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${JalaliDateFormatter.toPersianDigits(uiState.customSources.size)} منبع",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
      }

      items(uiState.customSources, key = { it.id }) { source ->
        val isEnabled = source.defaultEnabled
        val status = uiState.sourceStatuses[source.id]
        val accent =
          when (source.tier) {
            ExchangeTier.TIER_1_MAJOR -> radarColors.listingEmerald
            ExchangeTier.TIER_2_MID -> radarColors.mediaCyan
            ExchangeTier.REGIONAL -> radarColors.preListingAmber
            ExchangeTier.CREDIBLE_MEDIA -> radarColors.mediaCyan
            ExchangeTier.SOCIAL -> radarColors.socialViolet
          }

        CustomSourceRow(
          source = source,
          isEnabled = isEnabled,
          status = status,
          accentColor = accent,
          successColor = radarColors.listingEmerald,
          errorColor = radarColors.pumpCriticalRed,
          onToggle = { enabled -> onToggleSource(source.id, enabled) },
          onDelete = { onDeleteCustomSource(source.id) },
        )
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
      }
    }

    // Built-in Exchange Tiers
    ExchangeTier.entries.forEach { tier ->
      val sourcesInTier = grouped[tier].orEmpty()
      if (sourcesInTier.isNotEmpty()) {
        val accent =
          when (tier) {
            ExchangeTier.TIER_1_MAJOR -> radarColors.listingEmerald
            ExchangeTier.TIER_2_MID -> radarColors.mediaCyan
            ExchangeTier.REGIONAL -> radarColors.preListingAmber
            ExchangeTier.CREDIBLE_MEDIA -> radarColors.mediaCyan
            ExchangeTier.SOCIAL -> radarColors.socialViolet
          }

        item(key = "tier_header_${tier.name}") {
          Column(
            modifier =
              Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = tier.labelFa,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
              )
              Text(
                text = "${JalaliDateFormatter.toPersianDigits(sourcesInTier.size)} منبع",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
          }
        }

        sourcesInTier.forEach { source ->
          item(key = "source_${source.id}") {
            val isEnabled = source.id !in uiState.preferences.disabledSourceIds
            val status = uiState.sourceStatuses[source.id]
            SourceRow(
              source = source,
              isEnabled = isEnabled,
              status = status,
              accentColor = accent,
              successColor = radarColors.listingEmerald,
              errorColor = radarColors.pumpCriticalRed,
              onToggle = { enabled -> onToggleSource(source.id, enabled) },
            )
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outlineVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CustomSourceRow(
  source: NewsSourceConfig,
  isEnabled: Boolean,
  status: SourceSyncStatus?,
  accentColor: Color,
  successColor: Color,
  errorColor: Color,
  onToggle: (Boolean) -> Unit,
  onDelete: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ExchangeMonogram(
        sourceId = source.id,
        sourceName = source.name,
        accentColor = accentColor,
        size = 32.dp,
      )

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = source.nameFa,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = accentColor.copy(alpha = 0.14f),
          ) {
            Text(
              text = source.tier.shortLabelFa,
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = source.url,
          style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (status != null && isEnabled) {
          SourceStatusLine(status = status, successColor = successColor, errorColor = errorColor)
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_custom_source_${source.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "حذف منبع سفارشی",
          tint = errorColor,
        )
      }
      Switch(
        checked = isEnabled,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("source_switch_${source.id}"),
      )
    }
  }
}

@Composable
private fun SourceRow(
  source: NewsSourceConfig,
  isEnabled: Boolean,
  status: SourceSyncStatus?,
  accentColor: Color,
  successColor: Color,
  errorColor: Color,
  onToggle: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ExchangeMonogram(
        sourceId = source.id,
        sourceName = source.name,
        accentColor = accentColor,
        size = 32.dp,
      )

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = source.nameFa,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = source.descriptionFa,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (status != null && isEnabled) {
          SourceStatusLine(status = status, successColor = successColor, errorColor = errorColor)
        }
      }
    }

    Switch(
      checked = isEnabled,
      onCheckedChange = onToggle,
      modifier = Modifier.testTag("source_switch_${source.id}"),
    )
  }
}

@Composable
private fun SourceStatusLine(
  status: SourceSyncStatus,
  successColor: Color,
  errorColor: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = if (status.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
      contentDescription = null,
      tint = if (status.isSuccess) successColor else errorColor,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text =
        if (status.isSuccess) {
          "${JalaliDateFormatter.toPersianDigits(status.itemCount)} خبر • ${JalaliDateFormatter.toPersianDigits(status.latencyMs.toInt())} میلی‌ثانیه"
        } else {
          "خطا در اتصال (${status.errorMessage ?: "نامشخص"})"
        },
      style =
        MaterialTheme.typography.labelSmall.copy(
          fontFamily = VazirmatnFamily,
          fontFeatureSettings = "tnum",
        ),
      color = if (status.isSuccess) successColor else errorColor,
    )
  }
}
