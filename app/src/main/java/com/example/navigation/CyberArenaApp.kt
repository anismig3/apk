package com.example.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.export.ExportManager
import com.example.core.localization.LocalizationProvider
import com.example.core.model.PermissionCode
import com.example.core.notifications.ArenaNotificationHelper
import com.example.core.printer.ThermalPrinterManager
import com.example.features.audit.AuditLogsScreen
import com.example.features.audit.NotificationsScreen
import com.example.features.auth.AppLockOverlay
import com.example.features.auth.LoginScreen
import com.example.features.cashier.CashierScreen
import com.example.features.customers.CustomersScreen
import com.example.features.dashboard.DashboardScreen
import com.example.features.devices.DevicesScreen
import com.example.features.employees.EmployeesScreen
import com.example.features.finance.FinanceScreen
import com.example.features.guide.AppGuideOverlay
import com.example.features.inventory.InventoryScreen
import com.example.features.maintenance.MaintenanceScreen
import com.example.features.more.MoreMenuScreen
import com.example.features.reports.ReportsScreen
import com.example.features.reservations.ReservationsScreen
import com.example.features.sessions.SessionsScreen
import com.example.features.settings.SettingsScreen
import com.example.ui.components.ArenaHeadsUpBanner
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.CyberArenaViewModel

private data class NavTab(val route: AppRoute, val label: String, val icon: ImageVector, val tag: String)

@Composable
fun CyberArenaApp(viewModel: CyberArenaViewModel) {
    val context = LocalContext.current
    val isInitialized by viewModel.isInitialized.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val auth by viewModel.authSession.collectAsStateWithLifecycle()
    val pinErrorTrigger by viewModel.pinErrorTrigger.collectAsStateWithLifecycle()
    val route by viewModel.currentRoute.collectAsStateWithLifecycle()
    val data by viewModel.dataState.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceipt.collectAsStateWithLifecycle()
    val scanFeedback by viewModel.scanFeedback.collectAsStateWithLifecycle()
    val checkoutInFlight by viewModel.checkoutInFlight.collectAsStateWithLifecycle()
    val preselectedDevice by viewModel.preselectedDeviceForSession.collectAsStateWithLifecycle()
    val backupFiles by viewModel.backupFiles.collectAsStateWithLifecycle()
    val showGuide by viewModel.showGuide.collectAsStateWithLifecycle()
    val activeBanner by viewModel.activeBanner.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pairedPrinters by viewModel.pairedPrinters.collectAsStateWithLifecycle()
    val printerLoading by viewModel.printerLoading.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val lockErrorTrigger by viewModel.lockErrorTrigger.collectAsStateWithLifecycle()

    var openCustomersOnDebtors by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(route) {
        if (route == AppRoute.SETTINGS) {
            viewModel.refreshBackups()
            if (ThermalPrinterManager.hasBluetoothPermission(context)) {
                viewModel.refreshPairedPrinters()
            }
        }
    }

    val strings = remember(prefs.language) { LocalizationProvider.get(prefs.language) }
    val layoutDirection = if (prefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.sendTestPopupNotification()
    }

    val initialNotifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshPairedPrinters()
    }

    LaunchedEffect(auth) {
        if (auth != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!ArenaNotificationHelper.hasNotificationPermission(context)) {
                initialNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        CyberArenaTheme(isArabic = prefs.language.isRtl) {
            if (!isInitialized) {
                Box(
                    modifier = Modifier.fillMaxSize().background(BgPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AccentViolet)
                }
                return@CyberArenaTheme
            }

            Box(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
                val activeAuth = auth
                if (activeAuth == null) {
                    LoginScreen(
                        strings = strings,
                        currentLanguage = prefs.language,
                        pinErrorTrigger = pinErrorTrigger,
                        onLanguageChange = viewModel::setLanguage,
                        onLoginPin = viewModel::loginPin
                    )
                } else {
                    val primaryTabs = listOf(
                        NavTab(AppRoute.HOME, strings.navHome, Icons.Default.Home, "nav_home"),
                        NavTab(AppRoute.DEVICES, strings.navDevices, Icons.Default.Computer, "nav_devices"),
                        NavTab(AppRoute.SESSIONS, strings.navSessions, Icons.Default.Timer, "nav_sessions"),
                        NavTab(AppRoute.CASHIER, strings.navCashier, Icons.Default.PointOfSale, "nav_cashier"),
                        NavTab(AppRoute.MORE, strings.navMore, Icons.Default.Menu, "nav_more")
                    )

                    val isPrimaryRoute = primaryTabs.any { it.route == route }
                    if (route != AppRoute.HOME) {
                        BackHandler { viewModel.navigateBack() }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail && isPrimaryRoute) {
                                NavigationRail(
                                    containerColor = BgSecondary,
                                    contentColor = TextPrimary,
                                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                                ) {
                                    primaryTabs.forEach { t ->
                                        NavigationRailItem(
                                            selected = route == t.route,
                                            onClick = { viewModel.navigateTo(t.route) },
                                            icon = { Icon(t.icon, contentDescription = t.label) },
                                            label = { Text(t.label, maxLines = 1) },
                                            modifier = Modifier.testTag(t.tag),
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = AccentCyanBright,
                                                selectedTextColor = AccentCyanBright,
                                                indicatorColor = AccentVioletSoft,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            Scaffold(
                                containerColor = BgPrimary,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    if (!useRail && isPrimaryRoute) {
                                        NavigationBar(
                                            containerColor = BgSecondary,
                                            tonalElevation = 0.dp
                                        ) {
                                            primaryTabs.forEach { t ->
                                                val selected = route == t.route
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { viewModel.navigateTo(t.route) },
                                                    icon = { Icon(t.icon, contentDescription = t.label) },
                                                    label = { Text(t.label, maxLines = 1) },
                                                    modifier = Modifier.testTag(t.tag),
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = AccentCyanBright,
                                                        selectedTextColor = AccentCyanBright,
                                                        indicatorColor = AccentVioletSoft,
                                                        unselectedIconColor = TextSecondary,
                                                        unselectedTextColor = TextSecondary
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .statusBarsPadding()
                                ) {
                                    when (route) {
                                        AppRoute.HOME -> DashboardScreen(
                                            strings = strings,
                                            businessName = prefs.businessName,
                                            currency = prefs.currency,
                                            auth = activeAuth,
                                            data = data,
                                            nowMs = nowMs,
                                            onNavigate = viewModel::navigateTo,
                                            onLogout = viewModel::logout
                                        )
                                        AppRoute.DEVICES -> DevicesScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            rounding = prefs.rounding,
                                            minChargeDzd = prefs.minimumChargeDzd,
                                            data = data,
                                            nowMs = nowMs,
                                            canManageDevices = viewModel.canDo(PermissionCode.MANAGE_DEVICES),
                                            canStartSession = viewModel.canDo(PermissionCode.MANAGE_SESSIONS),
                                            onSaveDevice = viewModel::saveDevice,
                                            onChangeStatus = viewModel::changeDeviceStatus,
                                            onOpenSessionForDevice = viewModel::openStartSessionForDevice
                                        )
                                        AppRoute.SESSIONS -> SessionsScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            rounding = prefs.rounding,
                                            minChargeDzd = prefs.minimumChargeDzd,
                                            data = data,
                                            nowMs = nowMs,
                                            preselectedDeviceId = preselectedDevice,
                                            canApplyDiscount = viewModel.canDo(PermissionCode.APPLY_DISCOUNT),
                                            onClearPreselected = viewModel::clearPreselectedDevice,
                                            onStartSession = viewModel::startSession,
                                            onTogglePause = viewModel::togglePauseSession,
                                            onExtendSession = viewModel::extendSession,
                                            onEndAndPay = viewModel::endAndPaySession,
                                            onAddOrder = viewModel::addOrderToSession,
                                            onRemoveOrder = viewModel::removeSessionOrder,
                                            onTransferDevice = viewModel::transferSessionDevice
                                        )
                                        AppRoute.CASHIER -> CashierScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            cart = cart,
                                            lastReceipt = lastReceipt,
                                            scanFeedback = scanFeedback,
                                            scanBeepEnabled = prefs.scanBeepEnabled,
                                            checkoutInFlight = checkoutInFlight,
                                            canApplyDiscount = viewModel.canDo(PermissionCode.APPLY_DISCOUNT),
                                            onToggleBeep = viewModel::setScanBeepEnabled,
                                            onBarcodeScanned = viewModel::processBarcodeScan,
                                            onAddToCart = viewModel::addToCart,
                                            onUpdateCartQty = viewModel::updateCartQty,
                                            onRemoveFromCart = { pid ->
                                                val qty = cart.firstOrNull { it.product.id == pid }?.quantity ?: 1
                                                viewModel.updateCartQty(pid, -qty)
                                            },
                                            onCancelSaleWithReason = viewModel::cancelSaleWithReason,
                                            onCheckout = viewModel::checkoutCart,
                                            onDismissReceipt = viewModel::clearReceipt,
                                            onPrintReceipt = viewModel::printReceiptPdf,
                                            onAttachCartToSession = viewModel::attachCartToSession,
                                            onPrintThermalReceipt = viewModel::printThermalTransaction
                                        )
                                        AppRoute.MORE -> MoreMenuScreen(
                                            strings = strings,
                                            auth = activeAuth,
                                            unreadAlerts = data.unreadNotifications,
                                            lowStockCount = data.products.count { it.quantity <= it.minStock },
                                            debtorsCount = data.customers.count { it.debtBalanceDzd > 0.01 },
                                            onNavigate = { target ->
                                                if (target == AppRoute.CUSTOMERS) openCustomersOnDebtors = false
                                                viewModel.navigateTo(target)
                                            },
                                            onOpenDebts = {
                                                openCustomersOnDebtors = true
                                                viewModel.navigateTo(AppRoute.CUSTOMERS)
                                            },
                                            onLogout = viewModel::logout
                                        )
                                        AppRoute.CUSTOMERS -> CustomersScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            initialFilterDebtors = openCustomersOnDebtors,
                                            onBack = viewModel::navigateBack,
                                            onSaveCustomer = viewModel::saveCustomer,
                                            onAddDebt = viewModel::recordCustomerDebt,
                                            onPayDebt = viewModel::recordCustomerDebtPayment
                                        )
                                        AppRoute.INVENTORY -> InventoryScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            onBack = viewModel::navigateBack,
                                            onSaveProduct = viewModel::saveProduct,
                                            onRestock = viewModel::restockProduct,
                                            onPrintBarcodeLabel = viewModel::printBarcodeLabelPdf
                                        )
                                        AppRoute.FINANCE -> FinanceScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            nowMs = nowMs,
                                            onBack = viewModel::navigateBack,
                                            onAddExpense = viewModel::addExpense,
                                            onOpenRegister = viewModel::openCashRegister,
                                            onCloseRegister = viewModel::closeCashRegister,
                                            onCashMovement = viewModel::recordCashMovement
                                        )
                                        AppRoute.RESERVATIONS -> ReservationsScreen(
                                            strings = strings,
                                            data = data,
                                            onBack = viewModel::navigateBack,
                                            onCreate = viewModel::createReservation,
                                            onUpdateStatus = viewModel::updateReservationStatus
                                        )
                                        AppRoute.EMPLOYEES -> EmployeesScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            currentUserId = activeAuth.user.id,
                                            canManage = viewModel.canDo(PermissionCode.MANAGE_EMPLOYEES),
                                            onBack = viewModel::navigateBack,
                                            onAddEmployee = viewModel::addEmployee,
                                            onUpdatePin = viewModel::updateEmployeePin,
                                            onToggleActive = viewModel::toggleEmployeeActive,
                                            onDeleteEmployee = viewModel::deleteEmployee
                                        )
                                        AppRoute.MAINTENANCE -> MaintenanceScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            onBack = viewModel::navigateBack,
                                            onLogIssue = viewModel::logMaintenance,
                                            onResolve = viewModel::resolveMaintenance
                                        )
                                        AppRoute.REPORTS -> ReportsScreen(
                                            strings = strings,
                                            currency = prefs.currency,
                                            data = data,
                                            nowMs = nowMs,
                                            onBack = viewModel::navigateBack,
                                            onExportCsv = { viewModel.exportCsv { ExportManager.shareFile(context, it) } },
                                            onExportPdf = { viewModel.exportPdf { ExportManager.shareFile(context, it) } }
                                        )
                                        AppRoute.SETTINGS -> SettingsScreen(
                                            strings = strings,
                                            prefs = prefs,
                                            canManageData = viewModel.canDo(PermissionCode.BACKUP_RESTORE),
                                            backupFiles = backupFiles,
                                            pairedPrinters = pairedPrinters,
                                            printerLoading = printerLoading,
                                            onBack = viewModel::navigateBack,
                                            onLanguageChange = viewModel::setLanguage,
                                            onSaveSettings = viewModel::saveSettings,
                                            onBackup = { viewModel.createBackup { ExportManager.shareFile(context, it) } },
                                            onRestoreBackup = viewModel::restoreFromBackup,
                                            onWipeAllData = viewModel::wipeAllData,
                                            onOpenGuide = viewModel::openGuide,
                                            onTestNotification = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    !ArenaNotificationHelper.hasNotificationPermission(context)
                                                ) {
                                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    viewModel.sendTestPopupNotification()
                                                }
                                            },
                                            onRefreshPrinters = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                                    !ThermalPrinterManager.hasBluetoothPermission(context)
                                                ) {
                                                    btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                                } else {
                                                    viewModel.refreshPairedPrinters()
                                                }
                                            },
                                            onSelectPrinter = viewModel::selectPrinter,
                                            onPaperWidthChange = viewModel::setPrinterPaperWidth,
                                            onTestThermalPrint = viewModel::testThermalPrint,
                                            onAutoBackupToggle = viewModel::setAutoBackupEnabled,
                                            onAppLockChange = viewModel::setAppLockSettings
                                        )
                                        AppRoute.NOTIFICATIONS -> NotificationsScreen(
                                            strings = strings,
                                            data = data,
                                            onBack = viewModel::navigateBack,
                                            onMarkRead = viewModel::markNotificationRead,
                                            onMarkAllRead = viewModel::markAllNotificationsRead
                                        )
                                        AppRoute.AUDIT_LOGS -> AuditLogsScreen(
                                            strings = strings,
                                            data = data,
                                            onBack = viewModel::navigateBack
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Ensure snackbar also displays on LoginScreen
                if (activeAuth == null) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)
                    )
                }

                // Animated interactive app walkthrough overlay shown after login (and replayable in Settings)
                AnimatedVisibility(
                    visible = activeAuth != null && showGuide,
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    exit = fadeOut()
                ) {
                    AppGuideOverlay(
                        language = prefs.language,
                        currency = prefs.currency,
                        onFinish = viewModel::dismissGuide
                    )
                }

                // Branded floating animated heads-up notification banner
                ArenaHeadsUpBanner(
                    alert = activeBanner,
                    language = prefs.language,
                    onOpenRoute = { target ->
                        if (activeAuth != null) {
                            viewModel.navigateTo(target)
                        }
                    },
                    onDismiss = viewModel::dismissBanner,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Optional PIN App Lock overlay shown on resume when enabled in Settings
                AnimatedVisibility(
                    visible = activeAuth != null && isAppLocked,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    AppLockOverlay(
                        strings = strings,
                        businessName = prefs.businessName,
                        errorTrigger = lockErrorTrigger,
                        onUnlockPin = viewModel::unlockAppWithPin
                    )
                }
            }
        }
    }
}
