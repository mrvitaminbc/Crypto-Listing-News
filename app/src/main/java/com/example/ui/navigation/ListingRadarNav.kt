package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.JalaliDateFormatter
import com.example.model.ThemeMode
import com.example.ui.screens.AlertsRadarScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.NewsDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.theme.LocalRadarColors
import com.example.ui.viewmodel.ListingRadarViewModel
import kotlinx.serialization.Serializable

@Serializable object FeedRoute

@Serializable object AlertsRoute

@Serializable object SourcesRoute

@Serializable object SettingsRoute

@Serializable data class NewsDetailRoute(val newsId: String)

private data class TopDestination(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val route: Any,
  val tag: String,
)

private val topDestinations =
  listOf(
    TopDestination(
      label = "نبض اخبار",
      selectedIcon = Icons.Filled.Newspaper,
      unselectedIcon = Icons.Outlined.Newspaper,
      route = FeedRoute,
      tag = "nav_feed",
    ),
    TopDestination(
      label = "هشدارها",
      selectedIcon = Icons.Filled.Bolt,
      unselectedIcon = Icons.Outlined.Bolt,
      route = AlertsRoute,
      tag = "nav_alerts",
    ),
    TopDestination(
      label = "منابع",
      selectedIcon = Icons.Filled.Hub,
      unselectedIcon = Icons.Outlined.Hub,
      route = SourcesRoute,
      tag = "nav_sources",
    ),
    TopDestination(
      label = "تنظیمات",
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      route = SettingsRoute,
      tag = "nav_settings",
    ),
  )

@Composable
fun ListingRadarApp(
  viewModel: ListingRadarViewModel,
  initialNewsId: String? = null,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  val isFeedScreen = currentDestination?.hasRoute<FeedRoute>() == true || currentDestination == null
  val isDetailScreen = currentDestination?.hasRoute<NewsDetailRoute>() == true
  val alertBadgeCount = uiState.preListingAlerts.size

  var isSearchExpanded by rememberSaveable { mutableStateOf(false) }

  val isCurrentlyDark =
    when (uiState.preferences.themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  LaunchedEffect(initialNewsId) {
    if (!initialNewsId.isNullOrBlank()) {
      navController.navigate(NewsDetailRoute(initialNewsId))
    }
  }

  val screenTitle =
    when {
      currentDestination?.hasRoute<AlertsRoute>() == true -> "رادار هشدارها"
      currentDestination?.hasRoute<SourcesRoute>() == true -> "صرافی‌ها و منابع"
      currentDestination?.hasRoute<SettingsRoute>() == true -> "تنظیمات پایش"
      else -> "لیست‌یاب"
    }

  val screenSubtitle =
    when {
      currentDestination?.hasRoute<AlertsRoute>() == true -> "پیش از لیست شدن و پامپ"
      currentDestination?.hasRoute<SourcesRoute>() == true -> "شبکه رصد و لینک‌های سفارشی"
      currentDestination?.hasRoute<SettingsRoute>() == true -> "هوشمندسازی اعلان‌ها"
      else -> "رادار لحظه‌ای لیستینگ"
    }

  fun navigateToTab(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val detailNewsId =
    if (isDetailScreen) runCatching { backStackEntry?.toRoute<NewsDetailRoute>()?.newsId }.getOrNull()
    else null
  val detailItem =
    detailNewsId?.let { id -> uiState.allNews.firstOrNull { it.id == id } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        if (isDetailScreen) {
          NewsDetailTopBar(
            isBookmarked = detailItem?.isBookmarked == true,
            canBookmark = detailItem != null,
            onBack = { navController.popBackStack() },
            onToggleBookmark = { detailItem?.let(viewModel::toggleBookmark) },
          )
        } else {
          ProBrandHeaderBar(
            title = screenTitle,
            subtitle = screenSubtitle,
            showSearchToggle = isFeedScreen,
            isSearchExpanded = isSearchExpanded || uiState.searchQuery.isNotEmpty(),
            isDark = isCurrentlyDark,
            isRefreshing = uiState.isRefreshing,
            onToggleSearch = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (isSearchExpanded && uiState.searchQuery.isNotEmpty()) {
                viewModel.updateSearchQuery("")
              }
              isSearchExpanded = !isSearchExpanded
            },
            onToggleTheme = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.setThemeMode(if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
            },
            onRefresh = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.refreshNow(triggerNotifications = true, forceIgnoreBreaker = true)
            },
          )
        }
      },
      bottomBar = {
        if (!useNavigationRail) {
          // Persistent Bottom Navigation Dock visible on ALL screens and safely padded above system navigation buttons
          Surface(color = MaterialTheme.colorScheme.background) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                      WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                  )
                  .padding(horizontal = 16.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              FloatingNavigationDock(
                destinations = topDestinations,
                currentDestination = currentDestination,
                alertBadgeCount = alertBadgeCount,
                onNavigate = { route ->
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  navigateToTab(route)
                },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .let { mod ->
              if (useNavigationRail) {
                mod.windowInsetsPadding(
                  WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                  )
                )
              } else {
                mod
              }
            }
      ) {
        if (useNavigationRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            topDestinations.forEach { dest ->
              val selected =
                when (dest.route) {
                  is FeedRoute -> currentDestination?.hasRoute<FeedRoute>() == true
                  is AlertsRoute -> currentDestination?.hasRoute<AlertsRoute>() == true
                  is SourcesRoute -> currentDestination?.hasRoute<SourcesRoute>() == true
                  is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                  else -> false
                }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(dest.route) },
                modifier = Modifier.testTag(dest.tag),
                icon = {
                  if (dest.route is AlertsRoute && alertBadgeCount > 0) {
                    BadgedBox(
                      badge = {
                        Badge {
                          Text(
                            JalaliDateFormatter.toPersianDigits(alertBadgeCount.coerceAtMost(99))
                          )
                        }
                      }
                    ) {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                      )
                    }
                  } else {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                    )
                  }
                },
                label = { Text(dest.label) },
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = FeedRoute,
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
          ) {
            composable<FeedRoute> {
              FeedScreen(
                uiState = uiState,
                isSearchExpanded = isSearchExpanded,
                onRefresh = {
                  viewModel.refreshNow(triggerNotifications = true, forceIgnoreBreaker = true)
                },
                onSelectFilter = viewModel::selectFilter,
                onSelectTimeWindow = viewModel::selectTimeWindow,
                onSearchChange = viewModel::updateSearchQuery,
                onChangeSortOrder = viewModel::setSortOrder,
                onToggleCompactMode = viewModel::setCompactMode,
                onDismissOnboarding = viewModel::dismissOnboardingTip,
                onOpenDetail = { item -> navController.navigate(NewsDetailRoute(item.id)) },
                onToggleBookmark = viewModel::toggleBookmark,
                onClearError = viewModel::clearError,
              )
            }

            composable<AlertsRoute> {
              AlertsRadarScreen(
                uiState = uiState,
                onAddWatchlistToken = viewModel::addWatchlistToken,
                onRemoveWatchlistToken = viewModel::removeWatchlistToken,
                onOpenDetail = { item -> navController.navigate(NewsDetailRoute(item.id)) },
                onToggleBookmark = viewModel::toggleBookmark,
              )
            }

            composable<SourcesRoute> {
              SourcesScreen(
                uiState = uiState,
                onToggleSource = viewModel::toggleSource,
                onAddCustomSource = viewModel::addCustomSource,
                onDeleteCustomSource = viewModel::deleteCustomSource,
                onClearCustomSourceFeedback = viewModel::clearCustomSourceFeedback,
                onRefreshNow = {
                  viewModel.refreshNow(triggerNotifications = true, forceIgnoreBreaker = true)
                },
              )
            }

            composable<SettingsRoute> {
              SettingsScreen(
                uiState = uiState,
                onToggleBackgroundMonitoring = viewModel::setBackgroundMonitoring,
                onTogglePreListingAlerts = viewModel::setPreListingAlerts,
                onTogglePumpAlerts = viewModel::setPumpAlerts,
                onToggleTier1OnlyAlerts = viewModel::setTier1OnlyAlerts,
                onChangeMinPumpScore = viewModel::setMinPumpAlertScore,
                onChangeThemeMode = viewModel::setThemeMode,
              )
            }

            composable<NewsDetailRoute> { entry ->
              val route = entry.toRoute<NewsDetailRoute>()
              val item by
                viewModel.observeNewsById(route.newsId).collectAsStateWithLifecycle(initialValue = null)
              NewsDetailScreen(
                item = item,
                marketQuotes = uiState.marketQuotes,
                onToggleBookmark = viewModel::toggleBookmark,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FloatingNavigationDock(
  destinations: List<TopDestination>,
  currentDestination: androidx.navigation.NavDestination?,
  alertBadgeCount: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.widthIn(max = 520.dp).fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shadowElevation = 6.dp,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      destinations.forEach { dest ->
        val selected =
          when (dest.route) {
            is FeedRoute -> currentDestination?.hasRoute<FeedRoute>() == true || currentDestination == null
            is AlertsRoute -> currentDestination?.hasRoute<AlertsRoute>() == true
            is SourcesRoute -> currentDestination?.hasRoute<SourcesRoute>() == true
            is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
            else -> false
          }

        Column(
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                else Color.Transparent
              )
              .clickable { onNavigate(dest.route) }
              .padding(vertical = 6.dp, horizontal = 4.dp)
              .testTag(dest.tag),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          val iconTint =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant

          if (dest.route is AlertsRoute && alertBadgeCount > 0) {
            BadgedBox(
              badge = {
                Badge {
                  Text(JalaliDateFormatter.toPersianDigits(alertBadgeCount.coerceAtMost(99)))
                }
              }
            ) {
              Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = dest.label,
                tint = iconTint,
                modifier = Modifier.size(21.dp),
              )
            }
          } else {
            Icon(
              imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = dest.label,
              tint = iconTint,
              modifier = Modifier.size(21.dp),
            )
          }

          Text(
            text = dest.label,
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              ),
            color = iconTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun NewsDetailTopBar(
  isBookmarked: Boolean,
  canBookmark: Boolean,
  onBack: () -> Unit,
  onToggleBookmark: () -> Unit,
) {
  val radarColors = LocalRadarColors.current
  Surface(color = MaterialTheme.colorScheme.background) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
          )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "بازگشت",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "تحلیل خبر و سیگنال",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
        }

        if (canBookmark) {
          IconButton(
            onClick = onToggleBookmark,
            modifier = Modifier.testTag("detail_bookmark_button"),
          ) {
            Icon(
              imageVector =
                if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
              contentDescription = if (isBookmarked) "حذف نشان" else "نشان کردن",
              tint =
                if (isBookmarked) radarColors.preListingAmber
                else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
private fun ProBrandHeaderBar(
  title: String,
  subtitle: String,
  showSearchToggle: Boolean,
  isSearchExpanded: Boolean,
  isDark: Boolean,
  isRefreshing: Boolean,
  onToggleSearch: () -> Unit,
  onToggleTheme: () -> Unit,
  onRefresh: () -> Unit,
) {
  Surface(color = MaterialTheme.colorScheme.background) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
          )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.Radar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Column {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (showSearchToggle) {
            IconButton(
              onClick = onToggleSearch,
              modifier = Modifier.testTag("header_search_button"),
            ) {
              Icon(
                imageVector = if (isSearchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                contentDescription = if (isSearchExpanded) "بستن جستجو" else "جستجو",
                tint =
                  if (isSearchExpanded) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("quick_theme_toggle_button"),
          ) {
            Icon(
              imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
              contentDescription = if (isDark) "تغییر به تم روشن" else "تغییر به تم تیره",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.testTag("refresh_button"),
          ) {
            if (isRefreshing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "بروزرسانی اخبار",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
      HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}
