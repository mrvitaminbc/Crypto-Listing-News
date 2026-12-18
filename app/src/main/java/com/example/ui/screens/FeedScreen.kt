package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.FeedFilter
import com.example.model.ListingNewsItem
import com.example.model.SortOrder
import com.example.model.TimeWindowFilter
import com.example.ui.components.BreakingTickerTape
import com.example.ui.components.EditorialNewsRow
import com.example.ui.components.EditorialTelemetryHeader
import com.example.ui.components.OnboardingTipBanner
import com.example.ui.components.ShimmerNewsSkeletonList
import com.example.ui.components.TrendingTokensStrip
import com.example.ui.viewmodel.ListingRadarUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
  uiState: ListingRadarUiState,
  isSearchExpanded: Boolean,
  onRefresh: () -> Unit,
  onSelectFilter: (FeedFilter) -> Unit,
  onSelectTimeWindow: (TimeWindowFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onChangeSortOrder: (SortOrder) -> Unit,
  onToggleCompactMode: (Boolean) -> Unit,
  onDismissOnboarding: () -> Unit,
  onOpenDetail: (ListingNewsItem) -> Unit,
  onToggleBookmark: (ListingNewsItem) -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val activeSourcesCount =
    remember(uiState.sourceConfigs, uiState.customSources, uiState.preferences.disabledSourceIds) {
      uiState.sourceConfigs.count { it.id !in uiState.preferences.disabledSourceIds } +
        uiState.customSources.count { it.defaultEnabled }
    }
  val urgentSignals =
    remember(uiState.preListingAlerts, uiState.highPumpSignals) {
      (uiState.preListingAlerts + uiState.highPumpSignals).distinctBy { it.id }
    }

  PullToRefreshBox(
    isRefreshing = uiState.isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item(key = "telemetry_header") {
        EditorialTelemetryHeader(
          totalNewsCount = uiState.allNews.size,
          preListingCount = uiState.preListingAlerts.size,
          highPumpCount = uiState.highPumpSignals.size,
          lastSyncMillis = uiState.preferences.lastSyncMillis,
          activeSourcesCount = activeSourcesCount,
          isRefreshing = uiState.isRefreshing,
          onFilterPreListing = { onSelectFilter(FeedFilter.PRE_LISTING) },
          onFilterPump = { onSelectFilter(FeedFilter.PUMP_SIGNAL) },
          onFilterAll = { onSelectFilter(FeedFilter.ALL) },
        )
      }

      if (uiState.preferences.showOnboardingTip) {
        item(key = "onboarding_tip") {
          OnboardingTipBanner(onDismiss = onDismissOnboarding)
        }
      }

      // Expandable Search Bar (toggled from header icon)
      item(key = "expandable_search") {
        AnimatedVisibility(visible = isSearchExpanded || uiState.searchQuery.isNotEmpty()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
              value = uiState.searchQuery,
              onValueChange = onSearchChange,
              modifier = Modifier.fillMaxWidth().testTag("search_input"),
              placeholder = {
                Text(
                  text = "جستجوی نماد، صرافی یا خبر (SUI، بایننس، نوبیتکس)...",
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                  IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "پاک کردن جستجو",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              },
              singleLine = true,
              colors =
                TextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                ),
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
          }
        }
      }

      if (urgentSignals.isNotEmpty()) {
        item(key = "breaking_tape") {
          BreakingTickerTape(
            items = urgentSignals,
            marketQuotes = uiState.marketQuotes,
            onItemClick = onOpenDetail,
          )
        }
      }

      if (uiState.trendingTokens.isNotEmpty()) {
        item(key = "trending_tokens") {
          TrendingTokensStrip(
            trendingTokens = uiState.trendingTokens,
            marketQuotes = uiState.marketQuotes,
            onTokenClick = { symbol -> onSearchChange(symbol) },
          )
        }
      }

      item(key = "error_banner") {
        AnimatedVisibility(visible = uiState.errorMessage != null) {
          if (uiState.errorMessage != null) {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = uiState.errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClearError) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "بستن پیام خطا",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }
          }
        }
      }

      // Clean Underline Tab Strip for Filters (no chunky pills!)
      item(key = "filter_tabs") {
        val selectedIndex = FeedFilter.entries.indexOf(uiState.selectedFilter).coerceAtLeast(0)
        SecondaryScrollableTabRow(
          selectedTabIndex = selectedIndex,
          containerColor = MaterialTheme.colorScheme.background,
          edgePadding = 12.dp,
          divider = {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
          },
        ) {
          FeedFilter.entries.forEach { filter ->
            val selected = uiState.selectedFilter == filter
            Tab(
              selected = selected,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectFilter(filter)
              },
              modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
              text = {
                Text(
                  text = filter.labelFa,
                  style =
                    MaterialTheme.typography.labelLarge.copy(
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
            )
          }
        }
      }

      // Compact Time Window + Sort + View Density Toolbar
      item(key = "micro_toolbar") {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              TimeWindowFilter.entries.forEach { window ->
                val active = uiState.selectedTimeWindow == window
                Surface(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTimeWindow(window)
                  },
                  shape = RoundedCornerShape(8.dp),
                  color =
                    if (active) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent,
                  border =
                    if (active) null
                    else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Text(
                    text = window.labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (active) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                  )
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              val nextSort =
                if (uiState.preferences.sortOrder == SortOrder.LATEST) SortOrder.HIGHEST_PUMP
                else SortOrder.LATEST
              Surface(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onChangeSortOrder(nextSort)
                },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.testTag("toggle_sort_order_button"),
              ) {
                Text(
                  text = uiState.preferences.sortOrder.labelFa,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                )
              }

              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onToggleCompactMode(!uiState.preferences.compactMode)
                },
                modifier = Modifier.testTag("toggle_compact_mode_button"),
              ) {
                Icon(
                  imageVector =
                    if (uiState.preferences.compactMode) Icons.Filled.ViewAgenda
                    else Icons.AutoMirrored.Filled.ViewList,
                  contentDescription =
                    if (uiState.preferences.compactMode) "نمایش کامل" else "نمایش فشرده",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
          HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
      }

      if (uiState.filteredNews.isEmpty()) {
        item(key = "empty_or_shimmer") {
          if (uiState.isRefreshing) {
            ShimmerNewsSkeletonList(count = 5)
          } else {
            Box(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Radar,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(48.dp),
                )
                Text(
                  text = "خبری مطابق این فیلتر یافت نشد",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "بازه زمانی یا دسته‌بندی را تغییر دهید یا مجددا پایش کنید.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                  onClick = {
                    onSelectFilter(FeedFilter.ALL)
                    onSelectTimeWindow(TimeWindowFilter.ALL_TIME)
                    onSearchChange("")
                    onRefresh()
                  },
                  modifier = Modifier.testTag("empty_refresh_button"),
                ) {
                  Text("نمایش همه و بروزرسانی")
                }
              }
            }
          }
        }
      } else {
        items(uiState.filteredNews, key = { it.id }) { item ->
          EditorialNewsRow(
            item = item,
            watchlistTokens = uiState.watchlistTokens,
            marketQuotes = uiState.marketQuotes,
            compactMode = uiState.preferences.compactMode,
            onClick = { onOpenDetail(item) },
            onToggleBookmark = { onToggleBookmark(item) },
          )
        }
      }
    }
  }
}
