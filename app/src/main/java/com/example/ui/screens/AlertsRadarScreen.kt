package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.JalaliDateFormatter
import com.example.model.ListingNewsItem
import com.example.ui.components.EditorialNewsRow
import com.example.ui.theme.LocalRadarColors
import com.example.ui.theme.VazirmatnFamily
import com.example.ui.viewmodel.ListingRadarUiState
import com.example.worker.AlertNotifier

private val suggestedWatchlistTokens = listOf("BTC", "ETH", "SOL", "TON", "SUI", "PEPE", "NOT", "XRP")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsRadarScreen(
  uiState: ListingRadarUiState,
  onAddWatchlistToken: (String) -> Unit,
  onRemoveWatchlistToken: (String) -> Unit,
  onOpenDetail: (ListingNewsItem) -> Unit,
  onToggleBookmark: (ListingNewsItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val radarColors = LocalRadarColors.current
  var tokenInput by remember { mutableStateOf("") }
  var hasNotifPermission by remember {
    mutableStateOf(AlertNotifier.hasNotificationPermission(context))
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      item(key = "notif_permission_banner") {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(radarColors.preListingAmber.copy(alpha = 0.08f))
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = radarColors.preListingAmber,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "مجوز اعلان فوری فعال نیست",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text =
              "برای دریافت هشدار لحظه‌ای اخبار پیش از لیست شدن و سیگنال‌های پامپ، دسترسی اعلان را فعال کنید.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            colors = ButtonDefaults.buttonColors(containerColor = radarColors.preListingAmber),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("grant_notification_button"),
          ) {
            Text("فعال‌سازی اعلان فوری", color = MaterialTheme.colorScheme.onSecondary)
          }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
      }
    }

    // Watchlist section (borderless editorial block)
    item(key = "watchlist_manager") {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = radarColors.preListingAmber,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "واچ‌لیست اختصاصی ارزها",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = "نماد ارزهای مدنظر خود را اضافه کنید تا اخبار و لیستینگ‌های مرتبط با اولویت نمایش داده شوند.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f),
          ) {
            TextField(
              value = tokenInput,
              onValueChange = { tokenInput = it.uppercase().take(10) },
              placeholder = { Text("مثلاً SUI یا PEPE", style = MaterialTheme.typography.bodyMedium) },
              singleLine = true,
              colors =
                TextFieldDefaults.colors(
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                ),
              modifier = Modifier.fillMaxWidth().testTag("watchlist_input"),
            )
          }
          Button(
            onClick = {
              if (tokenInput.isNotBlank()) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddWatchlistToken(tokenInput)
                tokenInput = ""
              }
            },
            enabled = tokenInput.trim().length >= 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("add_watchlist_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text("افزودن")
          }
        }

        val unselectedPresets =
          suggestedWatchlistTokens.filter { preset ->
            uiState.watchlistTokens.none { it.equals(preset, ignoreCase = true) }
          }
        if (unselectedPresets.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "افزودن سریع رمزارزهای محبوب:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              unselectedPresets.forEach { preset ->
                Surface(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAddWatchlistToken(preset)
                  },
                  shape = RoundedCornerShape(999.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Text(
                    text = "+ $$preset",
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontFamily = VazirmatnFamily,
                        fontWeight = FontWeight.SemiBold,
                      ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        if (uiState.watchlistTokens.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            uiState.watchlistTokens.forEach { symbol ->
              InputChip(
                selected = true,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onRemoveWatchlistToken(symbol)
                },
                label = {
                  Text(
                    text = "$$symbol",
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        fontFamily = VazirmatnFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                  )
                },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "حذف $symbol از واچ‌لیست",
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            }
          }
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Section 1: Watchlist Matches (if any)
    if (uiState.watchlistMatches.isNotEmpty()) {
      item(key = "watchlist_matches_header") {
        EditorialSectionHeader(
          title = "تطابق با واچ‌لیست شما",
          countText = JalaliDateFormatter.toPersianDigits(uiState.watchlistMatches.size),
          icon = Icons.Filled.Star,
          accentColor = radarColors.preListingAmber,
        )
      }
      items(uiState.watchlistMatches.take(10), key = { "watch_${it.id}" }) { item ->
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

    // Section 2: Pre-Listing Alerts
    item(key = "pre_listing_header") {
      EditorialSectionHeader(
        title = "هشدارهای پیش از لیست شدن",
        countText = JalaliDateFormatter.toPersianDigits(uiState.preListingAlerts.size),
        icon = Icons.Filled.NotificationsActive,
        accentColor = radarColors.preListingAmber,
      )
    }

    if (uiState.preListingAlerts.isEmpty()) {
      item(key = "no_pre_listings") {
        EmptySectionNote("در این لحظه اطلاعیه جدید پیش از لیست شدن ثبت نشده است. پایش خودکار ادامه دارد.")
      }
    } else {
      items(uiState.preListingAlerts.take(15), key = { "pre_${it.id}" }) { item ->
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

    // Section 3: High-Impact Pump Catalysts
    item(key = "pump_header") {
      EditorialSectionHeader(
        title = "اخبار با پتانسیل بالای پامپ قیمتی",
        countText = JalaliDateFormatter.toPersianDigits(uiState.highPumpSignals.size),
        icon = Icons.Filled.Bolt,
        accentColor = radarColors.pumpCriticalRed,
      )
    }

    if (uiState.highPumpSignals.isEmpty()) {
      item(key = "no_pump_signals") {
        EmptySectionNote("موردی بالاتر از آستانه حساسیت فعلی یافت نشد. می‌توانید آستانه امتیاز را در تنظیمات کاهش دهید.")
      }
    } else {
      items(uiState.highPumpSignals.take(20), key = { "pump_${it.id}" }) { item ->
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

@Composable
private fun EditorialSectionHeader(
  title: String,
  countText: String,
  icon: ImageVector,
  accentColor: Color,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = 0.14f),
      ) {
        Text(
          text = "$countText مورد",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = accentColor,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
      }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
  }
}

@Composable
private fun EmptySectionNote(message: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
    )
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
  }
}
