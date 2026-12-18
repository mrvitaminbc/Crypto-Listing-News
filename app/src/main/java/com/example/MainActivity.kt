package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ThemeMode
import com.example.ui.navigation.ListingRadarApp
import com.example.ui.theme.ListingRadarTheme
import com.example.ui.viewmodel.ListingRadarViewModel
import com.example.worker.AlertNotifier

class MainActivity : ComponentActivity() {

  private val viewModel: ListingRadarViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val initialNewsId = intent?.getStringExtra(AlertNotifier.EXTRA_NEWS_ID)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val themeMode = uiState.preferences.themeMode
      val useDark =
        when (themeMode) {
          ThemeMode.SYSTEM -> isSystemInDarkTheme()
          ThemeMode.LIGHT -> false
          ThemeMode.DARK -> true
        }

      LaunchedEffect(useDark) {
        enableEdgeToEdge(
          statusBarStyle =
            if (useDark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x55, 0x00, 0x00, 0x00)),
          navigationBarStyle =
            if (useDark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x55, 0x00, 0x00, 0x00)),
        )
      }

      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ListingRadarTheme(themeMode = themeMode) {
          ListingRadarApp(viewModel = viewModel, initialNewsId = initialNewsId)
        }
      }
    }
  }
}
