package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.signal.DiagnosisActionTarget
import com.example.signal.PhoneInfoLauncher
import com.example.ui.screens.CauseScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlacesScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = AppTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    NavDestination(
        tab = AppTab.PLACES,
        labelRes = R.string.nav_places,
        selectedIcon = Icons.Rounded.LocationOn,
        unselectedIcon = Icons.Outlined.LocationOn,
    ),
    NavDestination(
        tab = AppTab.CAUSE,
        labelRes = R.string.nav_cause,
        selectedIcon = Icons.Rounded.Insights,
        unselectedIcon = Icons.Outlined.Insights,
    ),
    NavDestination(
        tab = AppTab.GUIDE,
        labelRes = R.string.nav_guide,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
    ),
)

@Composable
fun ShabakatiApp(
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Toast/snackbar event collector
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Lifecycle-aware foreground signal monitoring
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissionsAndSims()
                    viewModel.startForegroundMonitoring()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.stopForegroundMonitoring()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopForegroundMonitoring()
        }
    }

    // Back handler returns secondary tabs to Home
    if (uiState.currentTab != AppTab.HOME) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    // Just-in-time permission launchers (requested ONLY when user taps a relevant action)
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndSims()
    }

    val phonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndSims()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.scheduleOneHourReminder()
        } else {
            viewModel.notifyMessage("يلزم إذن الإشعارات لإرسال تذكير الرجوع بعد ساعة")
        }
    }

    val requestLocation: () -> Unit = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    val requestPhone: () -> Unit = {
        phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
    }

    val requestReminderWithPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.scheduleOneHourReminder()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.scheduleOneHourReminder()
        }
    }

    val tryOpenHiddenPhoneInfo: () -> Unit = {
        val opened = PhoneInfoLauncher.openHiddenPhoneInfo(context)
        if (!opened) {
            viewModel.setShowRadioInfoFallbackDialog(true)
        }
    }

    val handleCopyDialCode: () -> Unit = {
        PhoneInfoLauncher.copyDialCode(context)
        viewModel.notifyMessage(context.getString(R.string.guide_code_copied))
    }

    val handleOpenDialer: () -> Unit = {
        val ok = PhoneInfoLauncher.openDialerWithCode(context)
        if (ok) {
            viewModel.notifyMessage("تم فتح لوحة الاتصال ونسخ *#*#4636#*#*")
        } else {
            viewModel.notifyMessage("تعذّر فتح لوحة الاتصال تلقائياً — انسخ الرمز يدوياً")
        }
    }

    if (uiState.showRadioInfoFallbackDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowRadioInfoFallbackDialog(false) },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("الفتح المباشر غير متاح على هذا الهاتف") },
            text = { Text(stringResource(R.string.guide_direct_failed)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setShowRadioInfoFallbackDialog(false)
                        handleOpenDialer()
                    },
                    modifier = Modifier.testTag("fallback_open_dialer_button"),
                ) {
                    Text(stringResource(R.string.guide_open_dialer))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setShowRadioInfoFallbackDialog(false)
                        handleCopyDialCode()
                    },
                ) {
                    Text(stringResource(R.string.guide_copy_code))
                }
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.route}"),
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(Modifier.height(16.dp))
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_${dest.tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.currentTab) {
                        AppTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onSelectSim = viewModel::selectSim,
                            onLock4GClick = tryOpenHiddenPhoneInfo,
                            onToggleFinder = {
                                if (!uiState.hasLocationPermission) {
                                    requestLocation()
                                }
                                viewModel.toggleFinder()
                            },
                            onScheduleReminder = requestReminderWithPermission,
                            onCancelReminder = viewModel::cancelOneHourReminder,
                            onRequestLocationPermission = requestLocation,
                            onRequestPhonePermission = requestPhone,
                        )
                        AppTab.PLACES -> PlacesScreen(
                            uiState = uiState,
                            onStartMeasure = viewModel::startRoomMeasurement,
                            onUpdateRoomName = viewModel::updateRoomName,
                            onSaveMeasure = viewModel::saveMeasuredRoom,
                            onCancelMeasure = viewModel::cancelRoomMeasurement,
                            onDeleteRoom = viewModel::deleteRoom,
                            onRequestLocationPermission = requestLocation,
                        )
                        AppTab.CAUSE -> CauseScreen(
                            uiState = uiState,
                            onSelectHistoryRange = viewModel::selectHistoryRange,
                            onRecordNow = viewModel::recordCurrentSampleNow,
                            onClearHistory = viewModel::clearHistory,
                            onDiagnosisAction = { target ->
                                when (target) {
                                    DiagnosisActionTarget.LOCK_4G -> tryOpenHiddenPhoneInfo()
                                    DiagnosisActionTarget.FIND_SIGNAL -> {
                                        viewModel.selectTab(AppTab.HOME)
                                        if (!uiState.finder.isActive) viewModel.toggleFinder()
                                    }
                                    DiagnosisActionTarget.OPEN_PLACES -> viewModel.selectTab(AppTab.PLACES)
                                    DiagnosisActionTarget.GRANT_PERMISSION -> requestLocation()
                                    DiagnosisActionTarget.OPEN_GUIDE -> viewModel.selectTab(AppTab.GUIDE)
                                    DiagnosisActionTarget.NONE -> Unit
                                }
                            },
                        )
                        AppTab.GUIDE -> GuideScreen(
                            onOpenPhoneInfoDirect = tryOpenHiddenPhoneInfo,
                            onCopyDialCode = handleCopyDialCode,
                            onOpenDialer = handleOpenDialer,
                        )
                    }
                }
            }
        }
    }
}
