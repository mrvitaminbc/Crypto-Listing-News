package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.JalaliDateFormatter
import com.example.model.ThemeMode
import com.example.ui.theme.VazirmatnFamily
import com.example.ui.viewmodel.ListingRadarUiState
import com.example.worker.AlertNotifier
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: ListingRadarUiState,
  onToggleBackgroundMonitoring: (Boolean) -> Unit,
  onTogglePreListingAlerts: (Boolean) -> Unit,
  onTogglePumpAlerts: (Boolean) -> Unit,
  onToggleTier1OnlyAlerts: (Boolean) -> Unit,
  onChangeMinPumpScore: (Int) -> Unit,
  onChangeThemeMode: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val prefs = uiState.preferences
  var hasPermission by remember { mutableStateOf(AlertNotifier.hasNotificationPermission(context)) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    // Group 1: Appearance (Light / Dark / System)
    item(key = "appearance_header") {
      SettingsGroupHeader(title = "ظاهر و پوسته برنامه")
    }

    item(key = "appearance_body") {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "انتخاب تم نمایش",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "پوسته روشن برای محیط‌های پرنور یا تم تیره ترمینال برای رصد شبانه",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
              selected = prefs.themeMode == mode,
              onClick = { onChangeThemeMode(mode) },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
              modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
            ) {
              Text(
                text =
                  when (mode) {
                    ThemeMode.SYSTEM -> "سیستم"
                    ThemeMode.LIGHT -> "روشن"
                    ThemeMode.DARK -> "تیره"
                  },
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Group 2: Notifications & Monitoring
    item(key = "monitoring_header") {
      SettingsGroupHeader(title = "هشدارها و پایش هوشمند")
    }

    item(key = "monitoring_body") {
      Column(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Notifications,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "وضعیت اعلان‌های سیستم",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  if (hasPermission) "اعلان‌های فوری برای اخبار لیستینگ و پامپ فعال است."
                  else "مجوز اعلان صادر نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("settings_permission_button"),
            ) {
              Text("صدور مجوز اعلان")
            }
          }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "پایش خودکار در پس‌زمینه",
          subtitle = "بررسی خودکار صرافی‌ها و منابع هر ۱۵ دقیقه یک‌بار",
          icon = Icons.Outlined.Schedule,
          checked = prefs.backgroundMonitoringEnabled,
          onCheckedChange = onToggleBackgroundMonitoring,
          tag = "switch_background_monitor",
        )

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "هشدار ویژه پیش از لیست شدن",
          subtitle = "اطلاع‌رسانی فوری پیش از باز شدن معاملات رمزارز جدید",
          icon = Icons.Outlined.NotificationsActive,
          checked = prefs.preListingAlertsEnabled,
          onCheckedChange = onTogglePreListingAlerts,
          tag = "switch_pre_listing",
        )

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "هشدار اخبار محرک پامپ",
          subtitle = "اعلان سریع اخبار اثرگذار روی رشد و نوسان قیمت",
          icon = Icons.Outlined.Bolt,
          checked = prefs.pumpAlertsEnabled,
          onCheckedChange = onTogglePumpAlerts,
          tag = "switch_pump_alerts",
        )

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        SettingSwitchRow(
          title = "هشدار فقط برای صرافی‌های بزرگ (Tier 1)",
          subtitle = "فیلتر اعلان‌های پوش برای تمرکز روی بایننس، اوکی‌ایکس، بای‌بیت، آپ‌بیت، کراکن و واچ‌لیست",
          icon = Icons.Outlined.VerifiedUser,
          checked = prefs.tier1OnlyAlerts,
          onCheckedChange = onToggleTier1OnlyAlerts,
          tag = "switch_tier1_only_alerts",
        )

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
      }
    }

    // Group 3: Threshold Slider
    item(key = "pump_threshold_header") {
      SettingsGroupHeader(title = "حساسیت امتیاز پامپ")
    }

    item(key = "pump_threshold") {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "آستانه حساسیت شاخص پامپ",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "حداقل ${JalaliDateFormatter.toPersianDigits(prefs.minPumpAlertScore)}",
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = VazirmatnFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold,
                ),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Slider(
          value = prefs.minPumpAlertScore.toFloat(),
          onValueChange = { onChangeMinPumpScore(it.roundToInt()) },
          valueRange = 45f..85f,
          steps = 7,
          modifier = Modifier.testTag("pump_threshold_slider"),
        )
        Text(
          text = "امتیاز پایین‌تر = هشدارهای بیشتر • امتیاز بالاتر (۷۵+) = فقط اخبار بسیار بحرانی",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
private fun SettingsGroupHeader(title: String) {
  Column(
    modifier =
      Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag),
    )
  }
}
