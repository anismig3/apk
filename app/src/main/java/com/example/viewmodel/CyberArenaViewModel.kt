package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.billing.SessionBillingEngine
import com.example.core.barcode.BarcodeGenerator
import com.example.core.barcode.LabelAndReceiptPrinter
import com.example.core.barcode.ScanFeedbackHelper
import com.example.core.database.*
import com.example.core.export.ExportManager
import com.example.core.export.ExportResult
import com.example.core.localization.LocalizationProvider
import com.example.core.model.*
import com.example.core.notifications.ArenaNotificationHelper
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.ArenaUserPrefs
import com.example.core.repository.AuthSession
import com.example.core.repository.CartLine
import com.example.core.repository.CyberArenaRepository
import com.example.core.security.PermissionDeniedException
import com.example.core.security.PermissionGuard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class ScanFeedbackState(
    val message: String,
    val isError: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class AppRoute {
    HOME,
    DEVICES,
    SESSIONS,
    CASHIER,
    MORE,
    CUSTOMERS,
    INVENTORY,
    FINANCE,
    RESERVATIONS,
    EMPLOYEES,
    MAINTENANCE,
    REPORTS,
    SETTINGS,
    NOTIFICATIONS,
    AUDIT_LOGS
}

data class CyberArenaDataState(
    val roles: List<RoleEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val zones: List<ZoneEntity> = emptyList(),
    val devices: List<DeviceEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val sessions: List<SessionEntity> = emptyList(),
    val openSessions: List<SessionEntity> = emptyList(),
    val sessionEvents: List<SessionEventEntity> = emptyList(),
    val reservations: List<ReservationEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val inventoryMovements: List<InventoryMovementEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val transactionItems: List<TransactionItemEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val cashRegisters: List<CashRegisterEntity> = emptyList(),
    val cashMovements: List<CashMovementEntity> = emptyList(),
    val maintenanceRecords: List<MaintenanceRecordEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val unreadNotifications: Int = 0,
    val auditLogs: List<AuditLogEntity> = emptyList()
)

class CyberArenaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = CyberArenaDatabase.getInstance(application)
    val repository = CyberArenaRepository(db)
    private val prefsStore = AppPreferences(application)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _authSession = MutableStateFlow<AuthSession?>(null)
    val authSession: StateFlow<AuthSession?> = _authSession.asStateFlow()

    private val _pinErrorTrigger = MutableStateFlow(0)
    val pinErrorTrigger: StateFlow<Int> = _pinErrorTrigger.asStateFlow()

    private val _currentRoute = MutableStateFlow(AppRoute.HOME)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastReceipt = MutableStateFlow<TransactionEntity?>(null)
    val lastReceipt: StateFlow<TransactionEntity?> = _lastReceipt.asStateFlow()

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    val cart: StateFlow<List<CartLine>> = _cart.asStateFlow()

    private val _scanFeedback = MutableStateFlow<ScanFeedbackState?>(null)
    val scanFeedback: StateFlow<ScanFeedbackState?> = _scanFeedback.asStateFlow()

    private val _checkoutInFlight = MutableStateFlow(false)
    val checkoutInFlight: StateFlow<Boolean> = _checkoutInFlight.asStateFlow()

    private var activeCartOperationToken: String = UUID.randomUUID().toString()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _preselectedDeviceForSession = MutableStateFlow<Long?>(null)
    val preselectedDeviceForSession: StateFlow<Long?> = _preselectedDeviceForSession.asStateFlow()

    private val _backupFiles = MutableStateFlow<List<File>>(emptyList())
    val backupFiles: StateFlow<List<File>> = _backupFiles.asStateFlow()

    val prefs: StateFlow<ArenaUserPrefs> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArenaUserPrefs())

    private val alertedExpiring = mutableSetOf<Long>()
    private val alertedExpired = mutableSetOf<Long>()

    private val baseDataA = combine(
        repository.rolesFlow,
        repository.usersFlow,
        repository.zonesFlow,
        repository.devicesFlow,
        repository.customersFlow
    ) { roles, users, zones, devices, customers ->
        listOf(roles, users, zones, devices, customers)
    }

    private val baseDataB = combine(
        repository.sessionsFlow,
        repository.openSessionsFlow,
        repository.sessionEventsFlow,
        repository.reservationsFlow,
        repository.categoriesFlow
    ) { sessions, openSessions, events, res, cats ->
        listOf(sessions, openSessions, events, res, cats)
    }

    private val baseDataC = combine(
        repository.suppliersFlow,
        repository.productsFlow,
        repository.inventoryMovementsFlow,
        repository.transactionsFlow,
        repository.transactionItemsFlow
    ) { sups, prods, moves, txs, txItems ->
        listOf(sups, prods, moves, txs, txItems)
    }

    private val baseDataD = combine(
        repository.expensesFlow,
        repository.cashRegistersFlow,
        repository.cashMovementsFlow,
        repository.maintenanceFlow,
        repository.notificationsFlow
    ) { exps, regs, cashMoves, maint, notifs ->
        listOf(exps, regs, cashMoves, maint, notifs)
    }

    private val baseDataE = combine(
        repository.unreadNotificationsFlow,
        repository.auditLogsFlow
    ) { unread, audits -> unread to audits }

    @Suppress("UNCHECKED_CAST")
    val dataState: StateFlow<CyberArenaDataState> = combine(
        baseDataA, baseDataB, baseDataC, baseDataD, baseDataE
    ) { a, b, c, d, e ->
        CyberArenaDataState(
            roles = a[0] as List<RoleEntity>,
            users = a[1] as List<UserEntity>,
            zones = a[2] as List<ZoneEntity>,
            devices = a[3] as List<DeviceEntity>,
            customers = a[4] as List<CustomerEntity>,
            sessions = b[0] as List<SessionEntity>,
            openSessions = b[1] as List<SessionEntity>,
            sessionEvents = b[2] as List<SessionEventEntity>,
            reservations = b[3] as List<ReservationEntity>,
            categories = b[4] as List<CategoryEntity>,
            suppliers = c[0] as List<SupplierEntity>,
            products = c[1] as List<ProductEntity>,
            inventoryMovements = c[2] as List<InventoryMovementEntity>,
            transactions = c[3] as List<TransactionEntity>,
            transactionItems = c[4] as List<TransactionItemEntity>,
            expenses = d[0] as List<ExpenseEntity>,
            cashRegisters = d[1] as List<CashRegisterEntity>,
            cashMovements = d[2] as List<CashMovementEntity>,
            maintenanceRecords = d[3] as List<MaintenanceRecordEntity>,
            notifications = d[4] as List<NotificationEntity>,
            unreadNotifications = e.first,
            auditLogs = e.second
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CyberArenaDataState())

    init {
        viewModelScope.launch {
            repository.initialize()
            refreshBackups()
            _isInitialized.value = true
        }
        // Lightweight wall-clock heartbeat to refresh timestamp-derived timers & fire expiry alerts
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                checkSessionExpiryAlerts(now)
                delay(1000L)
            }
        }
    }

    private suspend fun checkSessionExpiryAlerts(now: Long) {
        if (!prefs.value.notificationsEnabled || !prefs.value.sessionExpiryAlerts) return
        val devicesById = dataState.value.devices.associateBy { it.id }
        dataState.value.openSessions.forEach { s ->
            if (s.status != SessionStatus.ACTIVE.name || s.plannedDurationMinutes == null) return@forEach
            val snap = SessionBillingEngine.calculateSnapshot(
                sessionType = SessionType.valueOf(s.sessionType),
                status = SessionStatus.ACTIVE,
                startedAtMs = s.startedAtMs,
                endedAtMs = null,
                pausedAtMs = null,
                totalPausedMs = s.totalPausedMs,
                plannedDurationMinutes = s.plannedDurationMinutes,
                prepaidAmountDzd = s.prepaidAmountDzd,
                hourlyRateDzd = s.hourlyRateDzd,
                rounding = prefs.value.rounding,
                minimumChargeDzd = prefs.value.minimumChargeDzd,
                nowMs = now
            )
            val deviceCode = devicesById[s.deviceId]?.code ?: "#${s.deviceId}"
            if (snap.isExpired && alertedExpired.add(s.id)) {
                val title = "Session expired: $deviceCode"
                val msg = "${s.customerNameSnapshot} time has ended."
                repository.insertSystemNotification(NotificationKind.SESSION_EXPIRED, title, msg, s.id)
                ArenaNotificationHelper.showAlert(getApplication(), s.id.toInt() + 1000, title, msg)
            } else if (snap.isExpiringSoon && alertedExpiring.add(s.id)) {
                val mins = ((snap.remainingMillis ?: 0L) / 60_000L) + 1
                val title = "Low time: $deviceCode"
                val msg = "${s.customerNameSnapshot} has ~$mins min remaining."
                repository.insertSystemNotification(NotificationKind.SESSION_EXPIRING, title, msg, s.id)
                ArenaNotificationHelper.showAlert(getApplication(), s.id.toInt() + 2000, title, msg)
            }
        }
    }

    fun navigateTo(route: AppRoute) {
        _currentRoute.value = route
    }

    fun navigateBack() {
        val r = _currentRoute.value
        _currentRoute.value = when (r) {
            AppRoute.CUSTOMERS, AppRoute.INVENTORY, AppRoute.FINANCE, AppRoute.RESERVATIONS,
            AppRoute.EMPLOYEES, AppRoute.MAINTENANCE, AppRoute.REPORTS, AppRoute.SETTINGS,
            AppRoute.NOTIFICATIONS, AppRoute.AUDIT_LOGS -> AppRoute.MORE
            AppRoute.DEVICES, AppRoute.SESSIONS, AppRoute.CASHIER, AppRoute.MORE -> AppRoute.HOME
            AppRoute.HOME -> AppRoute.HOME
        }
    }

    fun openStartSessionForDevice(deviceId: Long) {
        _preselectedDeviceForSession.value = deviceId
        _currentRoute.value = AppRoute.SESSIONS
    }

    fun clearPreselectedDevice() {
        _preselectedDeviceForSession.value = null
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun clearReceipt() { _lastReceipt.value = null }

    fun canDo(permission: PermissionCode): Boolean =
        _authSession.value?.permissions?.contains(permission) == true

    private fun strings() = LocalizationProvider.get(prefs.value.language)

    private fun runProtected(block: suspend (AuthSession) -> Unit) {
        val session = _authSession.value ?: run {
            _snackbarMessage.value = strings().invalidCredentials
            return
        }
        viewModelScope.launch {
            try {
                block(session)
            } catch (_: PermissionDeniedException) {
                _snackbarMessage.value = strings().permissionDenied
            } catch (e: Exception) {
                _snackbarMessage.value = when (e.message) {
                    "OVERLAP" -> strings().overlapBlocked
                    else -> e.message ?: "Operation failed"
                }
            }
        }
    }

    // --- Auth (PIN-only) ---
    fun loginPin(pin: String) {
        viewModelScope.launch {
            val session = repository.loginWithPin(pin)
            if (session == null) {
                _pinErrorTrigger.value = _pinErrorTrigger.value + 1
                _snackbarMessage.value = strings().invalidCredentials
            } else {
                _authSession.value = session
                _currentRoute.value = AppRoute.HOME
            }
        }
    }

    fun logout() {
        _authSession.value = null
        _cart.value = emptyList()
        _currentRoute.value = AppRoute.HOME
    }

    // --- Language & Settings ---
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsStore.setLanguage(language) }
    }

    fun saveSettings(
        businessName: String,
        currency: String,
        rounding: BillingRounding,
        minCharge: Double,
        notificationsEnabled: Boolean
    ) = runProtected {
        prefsStore.updateBusinessSettings(businessName, currency, rounding, minCharge, notificationsEnabled)
        _snackbarMessage.value = strings().save
    }

    // --- Devices ---
    fun saveDevice(
        existingId: Long?,
        code: String,
        name: String,
        type: DeviceType,
        zoneId: Long,
        hourlyRateDzd: Double,
        specs: String,
        status: DeviceStatus = DeviceStatus.AVAILABLE
    ) = runProtected { actor ->
        repository.saveDevice(actor, existingId, code, name, type, zoneId, hourlyRateDzd, specs, status)
        _snackbarMessage.value = strings().save
    }

    fun changeDeviceStatus(deviceId: Long, status: DeviceStatus) = runProtected { actor ->
        repository.changeDeviceStatus(actor, deviceId, status)
    }

    // --- Sessions ---
    fun startSession(
        deviceId: Long,
        customerId: Long?,
        sessionType: SessionType,
        plannedDurationMinutes: Int?,
        prepaidAmountDzd: Double,
        paymentMethod: PaymentMethod
    ) = runProtected { actor ->
        repository.startSession(actor, deviceId, customerId, sessionType, plannedDurationMinutes, prepaidAmountDzd, paymentMethod)
        _preselectedDeviceForSession.value = null
        _snackbarMessage.value = strings().startSession
    }

    fun togglePauseSession(sessionId: Long) = runProtected { actor ->
        repository.togglePauseSession(actor, sessionId)
    }

    fun extendSession(sessionId: Long, extraMinutes: Int, paymentMethod: PaymentMethod = PaymentMethod.CASH) = runProtected { actor ->
        repository.extendSession(actor, sessionId, extraMinutes, paymentMethod)
        alertedExpired.remove(sessionId)
        alertedExpiring.remove(sessionId)
        _snackbarMessage.value = "+${extraMinutes} min"
    }

    fun endAndPaySession(sessionId: Long, discountDzd: Double, paymentMethod: PaymentMethod) = runProtected { actor ->
        val total = repository.endAndPaySession(
            actor = actor,
            sessionId = sessionId,
            rounding = prefs.value.rounding,
            minChargeDzd = prefs.value.minimumChargeDzd,
            discountDzd = discountDzd,
            paymentMethod = paymentMethod
        )
        _snackbarMessage.value = "${strings().checkout}: ${total.toInt()} ${prefs.value.currency}"
    }

    // --- POS Cart & Barcode Scanning ---
    fun setScanBeepEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setScanBeepEnabled(enabled) }
    }

    fun clearScanFeedback() { _scanFeedback.value = null }

    fun processBarcodeScan(rawBarcode: String) {
        val code = BarcodeGenerator.normalizeScan(rawBarcode)
        if (code.isEmpty()) return
        viewModelScope.launch {
            val product = repository.findProductByBarcode(code)
            val beepOn = prefs.value.scanBeepEnabled
            if (product == null) {
                ScanFeedbackHelper.playErrorBeep(getApplication(), beepOn)
                val msg = "Unknown barcode: $code"
                _scanFeedback.value = ScanFeedbackState(msg, isError = true)
                _snackbarMessage.value = msg
                return@launch
            }
            val current = _cart.value.toMutableList()
            val idx = current.indexOfFirst { it.product.id == product.id }
            val nextQty = if (idx >= 0) current[idx].quantity + 1 else 1
            if (nextQty > product.quantity) {
                ScanFeedbackHelper.playErrorBeep(getApplication(), beepOn)
                val msg = "${strings().negativeStockBlocked}: ${product.name} (${product.quantity} left)"
                _scanFeedback.value = ScanFeedbackState(msg, isError = true)
                _snackbarMessage.value = msg
                return@launch
            }
            if (idx >= 0) {
                current[idx] = CartLine(product, nextQty)
            } else {
                current.add(CartLine(product, 1))
            }
            _cart.value = current
            ScanFeedbackHelper.playSuccessBeep(getApplication(), beepOn)
            _scanFeedback.value = ScanFeedbackState(
                message = "✓ ${product.name} (x$nextQty) · ${product.sellingPriceDzd.toInt()} ${prefs.value.currency}",
                isError = false
            )
        }
    }

    fun addToCart(product: ProductEntity) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val line = current[idx]
            if (line.quantity >= product.quantity) {
                _snackbarMessage.value = strings().negativeStockBlocked
                return
            }
            current[idx] = line.copy(quantity = line.quantity + 1)
        } else {
            if (product.quantity <= 0) {
                _snackbarMessage.value = strings().negativeStockBlocked
                return
            }
            current.add(CartLine(product, 1))
        }
        _cart.value = current
    }

    fun updateCartQty(productId: Long, delta: Int) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx < 0) return
        val line = current[idx]
        val next = line.quantity + delta
        if (next <= 0) {
            current.removeAt(idx)
        } else if (next > line.product.quantity) {
            _snackbarMessage.value = strings().negativeStockBlocked
            return
        } else {
            current[idx] = line.copy(quantity = next)
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
        activeCartOperationToken = UUID.randomUUID().toString()
    }

    fun cancelSaleWithReason(reason: String) = runProtected { actor ->
        if (_cart.value.isNotEmpty()) {
            repository.recordCancelledSale(actor, _cart.value, reason)
        }
        _cart.value = emptyList()
        activeCartOperationToken = UUID.randomUUID().toString()
        _snackbarMessage.value = "Sale cancelled: ${reason.ifBlank { "No reason" }}"
    }

    fun checkoutCart(discountDzd: Double, paymentMethod: PaymentMethod, cashReceivedDzd: Double, customerId: Long?) {
        val actor = _authSession.value ?: run {
            _snackbarMessage.value = strings().invalidCredentials
            return
        }
        if (_checkoutInFlight.value) return
        if (_cart.value.isEmpty()) return
        _checkoutInFlight.value = true
        val opToken = activeCartOperationToken
        viewModelScope.launch {
            try {
                val tx = repository.completePosSale(
                    actor = actor,
                    cart = _cart.value,
                    discountDzd = discountDzd,
                    paymentMethod = paymentMethod,
                    cashReceivedDzd = cashReceivedDzd,
                    customerId = customerId,
                    operationToken = opToken
                )
                _cart.value = emptyList()
                activeCartOperationToken = UUID.randomUUID().toString()
                _lastReceipt.value = tx
            } catch (_: PermissionDeniedException) {
                _snackbarMessage.value = strings().permissionDenied
            } catch (e: Exception) {
                _snackbarMessage.value = e.message ?: "Checkout failed"
            } finally {
                _checkoutInFlight.value = false
            }
        }
    }

    fun printReceiptPdf(tx: TransactionEntity, onPdfReady: (java.io.File) -> Unit) {
        viewModelScope.launch {
            val items = dataState.value.transactionItems.filter { it.transactionId == tx.id }
            val file = LabelAndReceiptPrinter.generatePosReceiptPdf(
                context = getApplication(),
                businessName = prefs.value.businessName,
                currency = prefs.value.currency,
                language = prefs.value.language,
                tx = tx,
                items = items
            )
            onPdfReady(file)
        }
    }

    fun printBarcodeLabelPdf(product: ProductEntity, copies: Int = 6, onPdfReady: (java.io.File) -> Unit) {
        viewModelScope.launch {
            val file = LabelAndReceiptPrinter.generateBarcodeLabelPdf(
                context = getApplication(),
                businessName = prefs.value.businessName,
                product = product,
                currency = prefs.value.currency,
                copies = copies
            )
            onPdfReady(file)
        }
    }

    // --- Customers ---
    fun saveCustomer(existingId: Long?, fullName: String, phone: String, notes: String) = runProtected { actor ->
        repository.saveCustomer(actor, existingId, fullName, phone, notes)
        _snackbarMessage.value = strings().save
    }

    // --- Inventory ---
    fun saveProduct(
        existingId: Long?, name: String, barcode: String, categoryId: Long,
        supplierId: Long?, purchasePrice: Double, sellingPrice: Double, qty: Int, minStock: Int,
        imageUri: String = ""
    ) = runProtected { actor ->
        repository.saveProduct(actor, existingId, name, barcode, categoryId, supplierId, purchasePrice, sellingPrice, qty, minStock, imageUri)
        _snackbarMessage.value = strings().save
    }

    fun restockProduct(productId: Long, addQty: Int, unitCost: Double, note: String) = runProtected { actor ->
        repository.restockProduct(actor, productId, addQty, unitCost, note)
        _snackbarMessage.value = "+$addQty"
    }

    // --- Finance ---
    fun addExpense(category: String, description: String, amountDzd: Double) = runProtected { actor ->
        repository.addExpense(actor, category, description, amountDzd)
        _snackbarMessage.value = strings().save
    }

    fun openCashRegister(openingBalance: Double, notes: String) = runProtected { actor ->
        repository.openCashRegister(actor, openingBalance, notes)
        _snackbarMessage.value = strings().registerOpen
    }

    fun closeCashRegister(countedCash: Double, notes: String) = runProtected { actor ->
        repository.closeCashRegister(actor, countedCash, notes)
        _snackbarMessage.value = strings().registerClosed
    }

    fun recordCashMovement(type: CashMovementType, amountDzd: Double, description: String) = runProtected { actor ->
        repository.recordCashMovement(actor, type, amountDzd, description)
        _snackbarMessage.value = strings().save
    }

    // --- Reservations ---
    fun createReservation(deviceId: Long, customerId: Long?, name: String, phone: String, startAtMs: Long, durationMinutes: Int, notes: String) =
        runProtected { actor ->
            repository.createReservation(actor, deviceId, customerId, name, phone, startAtMs, durationMinutes, notes)
            _snackbarMessage.value = strings().save
        }

    fun updateReservationStatus(id: Long, status: ReservationStatus) = runProtected { actor ->
        repository.updateReservationStatus(actor, id, status)
    }

    // --- Employees (PIN-only) ---
    fun addEmployee(fullName: String, pin: String, roleId: Long) = runProtected { actor ->
        repository.addEmployee(actor, fullName, pin, roleId)
        _snackbarMessage.value = strings().save
    }

    fun updateEmployeePin(userId: Long, newPin: String) = runProtected { actor ->
        repository.updateEmployeePin(actor, userId, newPin)
        _snackbarMessage.value = strings().save
    }

    fun toggleEmployeeActive(userId: Long, active: Boolean) = runProtected { actor ->
        repository.toggleEmployeeActive(actor, userId, active)
    }

    // --- Maintenance ---
    fun logMaintenance(deviceId: Long, title: String, description: String, costDzd: Double) = runProtected { actor ->
        repository.logMaintenance(actor, deviceId, title, description, costDzd)
        _snackbarMessage.value = strings().save
    }

    fun resolveMaintenance(id: Long) = runProtected { actor ->
        repository.resolveMaintenance(actor, id)
    }

    // --- Notifications ---
    fun markNotificationRead(id: Long) = viewModelScope.launch { repository.markNotificationRead(id) }
    fun markAllNotificationsRead() = viewModelScope.launch { repository.markAllNotificationsRead() }

    // --- Exports & Backups ---
    fun exportCsv(onReady: (ExportResult) -> Unit) = runProtected {
        val state = dataState.value
        val result = ExportManager.exportFinancialCsv(getApplication(), state.transactions, state.expenses, prefs.value.currency)
        _snackbarMessage.value = result.summary
        onReady(result)
    }

    fun exportPdf(onReady: (ExportResult) -> Unit) = runProtected {
        val state = dataState.value
        val rev = state.transactions.sumOf { it.totalDzd }
        val exp = state.expenses.sumOf { it.amountDzd }
        val result = ExportManager.exportFinancialPdf(
            getApplication(), prefs.value.businessName, prefs.value.currency, rev, exp, state.transactions, state.sessions
        )
        _snackbarMessage.value = result.summary
        onReady(result)
    }

    fun refreshBackups() {
        _backupFiles.value = ExportManager.listBackupFiles(getApplication())
    }

    fun createBackup(onReady: (ExportResult) -> Unit) = runProtected { actor ->
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.BACKUP_RESTORE)
        val result = ExportManager.createJsonBackup(getApplication(), db)
        refreshBackups()
        _snackbarMessage.value = result.summary
        onReady(result)
    }

    fun restoreFromBackup(file: File? = null) = runProtected { actor ->
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.BACKUP_RESTORE)
        val target = file ?: ExportManager.getLatestBackupFile(getApplication())
        if (target == null || !target.exists()) {
            _snackbarMessage.value = strings().noBackupsFound
            return@runProtected
        }
        val summary = ExportManager.restoreFromJsonBackup(db, target, actor.user.id)
        _cart.value = emptyList()
        _lastReceipt.value = null
        activeCartOperationToken = UUID.randomUUID().toString()
        _preselectedDeviceForSession.value = null
        alertedExpired.clear()
        alertedExpiring.clear()
        _snackbarMessage.value = "${strings().restoreSuccess} (${summary.devices}D / ${summary.products}P / ${summary.customers}C)"
    }

    fun wipeAllData() = runProtected { actor ->
        repository.wipeAllData(actor)
        _cart.value = emptyList()
        _lastReceipt.value = null
        activeCartOperationToken = UUID.randomUUID().toString()
        _preselectedDeviceForSession.value = null
        alertedExpired.clear()
        alertedExpiring.clear()
        _snackbarMessage.value = strings().wipeDone
    }
}
