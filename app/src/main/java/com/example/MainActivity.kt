package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SpeedMeterViewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveMeterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpeedTestScreen
import com.example.ui.theme.SpeedMeterTheme
import kotlinx.serialization.Serializable

@Serializable
data object LiveRoute

@Serializable
data object TestRoute

@Serializable
data object HistoryRoute

@Serializable
data object SettingsRoute

private data class NavTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SpeedMeterViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            val app = application as SpeedMeterApp

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            app.container.speedMonitorRepository.onUiStarted()
                            viewModel.startServiceIfPermitted()
                        }
                        Lifecycle.Event.ON_STOP -> {
                            app.container.speedMonitorRepository.onUiStopped()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(preferences.liveNotificationEnabled) {
                if (preferences.liveNotificationEnabled) {
                    viewModel.startServiceIfPermitted()
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpeedMeterTheme(themeMode = preferences.themeMode) {
                    SpeedMeterRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun SpeedMeterRoot(viewModel: SpeedMeterViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val speedTestState by viewModel.speedTestState.collectAsStateWithLifecycle()
    val dailyUsageList by viewModel.dailyUsageList.collectAsStateWithLifecycle()
    val monthlySummaryList by viewModel.monthlySummaryList.collectAsStateWithLifecycle()
    val recentSpeedTests by viewModel.recentSpeedTests.collectAsStateWithLifecycle()

    val tabs = remember {
        listOf(
            NavTab(
                route = LiveRoute,
                labelRes = R.string.nav_live,
                selectedIcon = Icons.Filled.Speed,
                unselectedIcon = Icons.Outlined.Speed,
                testTag = "nav_tab_live",
            ),
            NavTab(
                route = TestRoute,
                labelRes = R.string.nav_test,
                selectedIcon = Icons.Filled.NetworkCheck,
                unselectedIcon = Icons.Outlined.NetworkCheck,
                testTag = "nav_tab_test",
            ),
            NavTab(
                route = HistoryRoute,
                labelRes = R.string.nav_history,
                selectedIcon = Icons.Filled.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                testTag = "nav_tab_history",
            ),
            NavTab(
                route = SettingsRoute,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_tab_settings",
            ),
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (Any) -> Unit = { targetRoute ->
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = LiveRoute,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable<LiveRoute> {
                        LiveMeterScreen(
                            liveState = liveState,
                            preferences = preferences,
                            onToggleNotification = viewModel::setLiveNotificationEnabled,
                            onUpdateDataLimit = viewModel::updateDataLimitConfig,
                            onPermissionGranted = viewModel::startServiceIfPermitted,
                        )
                    }
                    composable<TestRoute> {
                        SpeedTestScreen(
                            testState = speedTestState,
                            speedUnit = preferences.speedUnit,
                            recentTests = recentSpeedTests,
                            onStartTest = viewModel::startSpeedTest,
                            onStopTest = viewModel::stopSpeedTest,
                            onClearTests = viewModel::clearSpeedTests,
                        )
                    }
                    composable<HistoryRoute> {
                        HistoryScreen(
                            liveState = liveState,
                            preferences = preferences,
                            dailyUsageList = dailyUsageList,
                            monthlySummaryList = monthlySummaryList,
                            onUpdateDataLimit = viewModel::updateDataLimitConfig,
                            onClearHistory = viewModel::clearUsageHistory,
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            preferences = preferences,
                            quotaStatus = liveState.quotaStatus,
                            snackbarHostState = snackbarHostState,
                            onSetSpeedUnit = viewModel::setSpeedUnit,
                            onSetLiveNotification = viewModel::setLiveNotificationEnabled,
                            onSetShowUsageInNotif = viewModel::setShowUsageInNotification,
                            onSetQuietWhenOffline = viewModel::setQuietWhenOffline,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDataLimitEnabled = viewModel::setDataLimitEnabled,
                            onUpdateDataLimitConfig = viewModel::updateDataLimitConfig,
                            onResetAlertCycle = viewModel::resetAlertCycle,
                            onResetSessionPeaks = viewModel::resetSessionPeaks,
                        )
                    }
                }
            }
        }
    }
}
