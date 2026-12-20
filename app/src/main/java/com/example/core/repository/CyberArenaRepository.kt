package com.example.core.repository

import androidx.room.withTransaction
import com.example.core.billing.SessionBillingEngine
import com.example.core.database.*
import com.example.core.model.*
import com.example.core.security.PasswordHasher
import com.example.core.security.PermissionGuard
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class AuthSession(
    val user: UserEntity,
    val role: RoleEntity,
    val permissions: Set<PermissionCode>
)

data class CartLine(
    val product: ProductEntity,
    val quantity: Int
)

class CyberArenaRepository(private val db: CyberArenaDatabase) {
    private val authDao = db.authDao()
    private val deviceDao = db.deviceDao()
    private val customerDao = db.customerDao()
    private val sessionDao = db.sessionDao()
    private val reservationDao = db.reservationDao()
    private val inventoryDao = db.inventoryDao()
    private val financeDao = db.financeDao()
    private val opsDao = db.opsDao()

    // Reactive Flows
    val rolesFlow: Flow<List<RoleEntity>> = authDao.observeRoles()
    val permissionsFlow: Flow<List<PermissionEntity>> = authDao.observePermissions()
    val rolePermRefsFlow: Flow<List<RolePermissionCrossRef>> = authDao.observeRolePermissionRefs()
    val usersFlow: Flow<List<UserEntity>> = authDao.observeUsers()
    val zonesFlow: Flow<List<ZoneEntity>> = deviceDao.observeZones()
    val devicesFlow: Flow<List<DeviceEntity>> = deviceDao.observeDevices()
    val customersFlow: Flow<List<CustomerEntity>> = customerDao.observeCustomers()
    val sessionsFlow: Flow<List<SessionEntity>> = sessionDao.observeSessions()
    val openSessionsFlow: Flow<List<SessionEntity>> = sessionDao.observeOpenSessions()
    val sessionEventsFlow: Flow<List<SessionEventEntity>> = sessionDao.observeSessionEvents()
    val reservationsFlow: Flow<List<ReservationEntity>> = reservationDao.observeReservations()
    val categoriesFlow: Flow<List<CategoryEntity>> = inventoryDao.observeCategories()
    val suppliersFlow: Flow<List<SupplierEntity>> = inventoryDao.observeSuppliers()
    val productsFlow: Flow<List<ProductEntity>> = inventoryDao.observeProducts()
    val inventoryMovementsFlow: Flow<List<InventoryMovementEntity>> = inventoryDao.observeMovements()
    val transactionsFlow: Flow<List<TransactionEntity>> = financeDao.observeTransactions()
    val transactionItemsFlow: Flow<List<TransactionItemEntity>> = financeDao.observeTransactionItems()
    val expensesFlow: Flow<List<ExpenseEntity>> = financeDao.observeExpenses()
    val cashRegistersFlow: Flow<List<CashRegisterEntity>> = financeDao.observeCashRegisters()
    val cashMovementsFlow: Flow<List<CashMovementEntity>> = financeDao.observeCashMovements()
    val maintenanceFlow: Flow<List<MaintenanceRecordEntity>> = opsDao.observeMaintenanceRecords()
    val notificationsFlow: Flow<List<NotificationEntity>> = opsDao.observeNotifications()
    val unreadNotificationsFlow: Flow<Int> = opsDao.observeUnreadNotificationCount()
    val settingsFlow: Flow<List<SettingEntity>> = opsDao.observeSettings()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = opsDao.observeAuditLogs()

    suspend fun initialize() {
        DatabaseSeeder.ensureSeeded(db)
    }

    // --- Authentication ---
    suspend fun loginWithPassword(username: String, password: String): AuthSession? {
        val user = authDao.findByUsername(username.trim()) ?: return null
        if (!user.active) return null
        if (!PasswordHasher.verifySecret(password, user.passwordHash)) return null
        return buildAuthSession(user, "LOGIN_PASSWORD")
    }

    suspend fun loginWithPin(pin: String): AuthSession? {
        if (pin.length < 4) return null
        val matched = authDao.getUsersOnce().firstOrNull {
            it.active && PasswordHasher.verifySecret(pin, it.pinHash)
        } ?: return null
        return buildAuthSession(matched, "LOGIN_PIN")
    }

    private suspend fun buildAuthSession(user: UserEntity, action: String): AuthSession? {
        val role = authDao.getRoleById(user.roleId) ?: return null
        val permCodes = authDao.getPermissionCodesForRole(role.id)
            .mapNotNull { runCatching { PermissionCode.valueOf(it) }.getOrNull() }
            .toSet()
        authDao.updateLastLogin(user.id, System.currentTimeMillis())
        logAudit(user, action, "USER", user.id, "Signed in as ${role.code}")
        return AuthSession(user, role, permCodes)
    }

    // --- Devices & Zones ---
    suspend fun saveDevice(
        actor: AuthSession,
        existingId: Long?,
        code: String,
        name: String,
        type: DeviceType,
        zoneId: Long,
        hourlyRateDzd: Double,
        specs: String,
        status: DeviceStatus = DeviceStatus.AVAILABLE
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_DEVICES)
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        require(cleanCode.isNotEmpty() && cleanName.isNotEmpty()) { "Device ID and name are required" }
        require(hourlyRateDzd >= 0.0) { "Hourly rate must be non-negative" }
        db.withTransaction {
            val resolvedZoneId = if (zoneId > 0L) {
                zoneId
            } else {
                val targetName = if (type == DeviceType.BILLIARD) "Billiards Hall" else "Main Zone"
                deviceDao.getZoneByName(targetName)?.id
                    ?: deviceDao.getZonesOnce().firstOrNull()?.id
                    ?: deviceDao.insertZone(
                        ZoneEntity(
                            name = targetName,
                            description = if (type == DeviceType.BILLIARD) "Billiard tables" else "Primary zone",
                            defaultHourlyRateDzd = hourlyRateDzd
                        )
                    )
            }
            if (existingId == null) {
                val id = deviceDao.insertDevice(
                    DeviceEntity(
                        code = cleanCode,
                        name = cleanName,
                        type = type.name,
                        status = status.name,
                        zoneId = resolvedZoneId,
                        hourlyRateDzd = hourlyRateDzd,
                        specs = specs.trim()
                    )
                )
                logAudit(actor.user, "DEVICE_CREATE", "DEVICE", id, "$cleanCode ($cleanName) @ $hourlyRateDzd DZD/h")
            } else {
                val current = deviceDao.getDeviceById(existingId) ?: return@withTransaction
                deviceDao.updateDevice(
                    current.copy(
                        code = cleanCode,
                        name = cleanName,
                        type = type.name,
                        zoneId = resolvedZoneId,
                        hourlyRateDzd = hourlyRateDzd,
                        specs = specs.trim(),
                        status = if (current.status == DeviceStatus.OCCUPIED.name) current.status else status.name
                    )
                )
                logAudit(actor.user, "DEVICE_UPDATE", "DEVICE", existingId, "Updated $cleanCode @ $hourlyRateDzd DZD/h")
            }
        }
    }

    suspend fun changeDeviceStatus(actor: AuthSession, deviceId: Long, newStatus: DeviceStatus) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_DEVICES)
        val open = sessionDao.getOpenSessionForDevice(deviceId)
        check(open == null || newStatus == DeviceStatus.OCCUPIED) { "Cannot change status while session is active" }
        deviceDao.updateDeviceStatus(deviceId, newStatus.name)
        logAudit(actor.user, "DEVICE_STATUS", "DEVICE", deviceId, "Status -> ${newStatus.name}")
    }

    // --- Sessions (timestamp-based, transactional, duplicate-safe) ---
    suspend fun startSession(
        actor: AuthSession,
        deviceId: Long,
        customerId: Long?,
        sessionType: SessionType,
        plannedDurationMinutes: Int? = null,
        prepaidAmountDzd: Double = 0.0,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        operationToken: String = UUID.randomUUID().toString()
    ): Long {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_SESSIONS)
        return db.withTransaction {
            // Prevent duplicate tap execution
            val duplicate = sessionDao.findByOperationToken(operationToken)
            if (duplicate != null) return@withTransaction duplicate.id

            val device = deviceDao.getDeviceById(deviceId) ?: error("Device not found")
            check(device.status != DeviceStatus.MAINTENANCE.name && device.status != DeviceStatus.DISABLED.name) {
                "Device is unavailable (${device.status})"
            }
            check(sessionDao.getOpenSessionForDevice(deviceId) == null) {
                "Device already has an active session"
            }

            val customer = customerId?.let { customerDao.getCustomerById(it) }
            val now = System.currentTimeMillis()
            val resolvedDuration = when (sessionType) {
                SessionType.OPEN -> null
                SessionType.PREPAID -> plannedDurationMinutes ?: SessionBillingEngine.calculateDurationForAmount(prepaidAmountDzd, device.hourlyRateDzd)
                SessionType.FIXED -> plannedDurationMinutes ?: 60
            }
            val resolvedPrepaid = when (sessionType) {
                SessionType.OPEN -> 0.0
                SessionType.PREPAID -> if (prepaidAmountDzd > 0.0) prepaidAmountDzd else SessionBillingEngine.calculatePriceForDuration(resolvedDuration ?: 0, device.hourlyRateDzd)
                SessionType.FIXED -> SessionBillingEngine.calculatePriceForDuration(resolvedDuration ?: 60, device.hourlyRateDzd)
            }

            val sessionId = sessionDao.insertSession(
                SessionEntity(
                    deviceId = deviceId,
                    customerId = customer?.id,
                    customerNameSnapshot = customer?.fullName ?: "Guest",
                    sessionType = sessionType.name,
                    status = SessionStatus.ACTIVE.name,
                    hourlyRateDzd = device.hourlyRateDzd,
                    startedAtMs = now,
                    plannedDurationMinutes = resolvedDuration,
                    prepaidAmountDzd = resolvedPrepaid,
                    isPaid = sessionType == SessionType.PREPAID && resolvedPrepaid > 0.0,
                    startedByUserId = actor.user.id,
                    operationToken = operationToken
                )
            )
            deviceDao.updateDeviceStatus(deviceId, DeviceStatus.OCCUPIED.name)
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "START",
                    details = "${sessionType.name} on ${device.code} (${customer?.fullName ?: "Guest"})",
                    amountDeltaDzd = resolvedPrepaid,
                    userId = actor.user.id,
                    createdAt = now
                )
            )

            // If prepaid, immediately record payment transaction & cash movement
            if (sessionType == SessionType.PREPAID && resolvedPrepaid > 0.0) {
                recordSessionTransaction(actor, sessionId, customer?.id, resolvedPrepaid, paymentMethod, "Prepaid ${device.code} (${resolvedDuration}m)")
            }

            logAudit(actor.user, "SESSION_START", "SESSION", sessionId, "${device.code} ${sessionType.name}")
            sessionId
        }
    }

    suspend fun togglePauseSession(actor: AuthSession, sessionId: Long) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.PAUSE_SESSION)
        db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            if (s.status == SessionStatus.ACTIVE.name) {
                sessionDao.updateSession(s.copy(status = SessionStatus.PAUSED.name, pausedAtMs = now))
                sessionDao.insertSessionEvent(SessionEventEntity(sessionId = sessionId, eventType = "PAUSE", details = "Paused", userId = actor.user.id, createdAt = now))
                logAudit(actor.user, "SESSION_PAUSE", "SESSION", sessionId, "Paused at $now")
            } else if (s.status == SessionStatus.PAUSED.name) {
                val extraPause = s.pausedAtMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
                sessionDao.updateSession(s.copy(status = SessionStatus.ACTIVE.name, pausedAtMs = null, totalPausedMs = s.totalPausedMs + extraPause))
                sessionDao.insertSessionEvent(SessionEventEntity(sessionId = sessionId, eventType = "RESUME", details = "Resumed (+${extraPause / 1000}s paused)", userId = actor.user.id, createdAt = now))
                logAudit(actor.user, "SESSION_RESUME", "SESSION", sessionId, "Resumed")
            }
        }
    }

    suspend fun extendSession(actor: AuthSession, sessionId: Long, extraMinutes: Int, paymentMethod: PaymentMethod = PaymentMethod.CASH) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.EXTEND_SESSION)
        require(extraMinutes > 0) { "Extension must be positive" }
        db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: return@withTransaction
            check(s.status == SessionStatus.ACTIVE.name || s.status == SessionStatus.PAUSED.name)
            val addedPrice = SessionBillingEngine.calculatePriceForDuration(extraMinutes, s.hourlyRateDzd)
            val newPlanned = (s.plannedDurationMinutes ?: 0) + extraMinutes
            val newPrepaid = s.prepaidAmountDzd + if (s.sessionType != SessionType.OPEN.name) addedPrice else 0.0
            sessionDao.updateSession(
                s.copy(
                    plannedDurationMinutes = if (s.sessionType == SessionType.OPEN.name) s.plannedDurationMinutes else newPlanned,
                    prepaidAmountDzd = newPrepaid
                )
            )
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "EXTEND",
                    details = "Extended +$extraMinutes min (+$addedPrice DZD)",
                    amountDeltaDzd = addedPrice,
                    userId = actor.user.id
                )
            )
            if (s.sessionType == SessionType.PREPAID.name && addedPrice > 0.0) {
                recordSessionTransaction(actor, sessionId, s.customerId, addedPrice, paymentMethod, "Extension +${extraMinutes}m")
            }
            logAudit(actor.user, "SESSION_EXTEND", "SESSION", sessionId, "+${extraMinutes}m ($addedPrice DZD)")
        }
    }

    suspend fun endAndPaySession(
        actor: AuthSession,
        sessionId: Long,
        rounding: BillingRounding,
        minChargeDzd: Double,
        discountDzd: Double = 0.0,
        paymentMethod: PaymentMethod = PaymentMethod.CASH
    ): Double {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_SESSIONS)
        if (discountDzd > 0.0) {
            PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.APPLY_DISCOUNT)
        }
        return db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: error("Session not found")
            if (s.status == SessionStatus.COMPLETED.name) return@withTransaction s.billedAmountDzd

            val now = System.currentTimeMillis()
            val extraPause = if (s.status == SessionStatus.PAUSED.name) {
                s.pausedAtMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            } else 0L

            val snap = SessionBillingEngine.calculateSnapshot(
                sessionType = SessionType.valueOf(s.sessionType),
                status = SessionStatus.COMPLETED,
                startedAtMs = s.startedAtMs,
                endedAtMs = now,
                pausedAtMs = null,
                totalPausedMs = s.totalPausedMs + extraPause,
                plannedDurationMinutes = s.plannedDurationMinutes,
                prepaidAmountDzd = s.prepaidAmountDzd,
                hourlyRateDzd = s.hourlyRateDzd,
                rounding = rounding,
                minimumChargeDzd = minChargeDzd,
                nowMs = now
            )

            val totalDue = (snap.currentCostDzd - discountDzd).coerceAtLeast(0.0)
            val unpaidBalance = if (s.isPaid) 0.0 else totalDue

            sessionDao.updateSession(
                s.copy(
                    status = SessionStatus.COMPLETED.name,
                    endedAtMs = now,
                    pausedAtMs = null,
                    totalPausedMs = s.totalPausedMs + extraPause,
                    billedAmountDzd = totalDue,
                    isPaid = true,
                    closedByUserId = actor.user.id
                )
            )
            deviceDao.updateDeviceStatus(s.deviceId, DeviceStatus.AVAILABLE.name)
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "END",
                    details = "Completed · ${snap.billableMinutes} min · Total $totalDue DZD",
                    amountDeltaDzd = unpaidBalance,
                    userId = actor.user.id,
                    createdAt = now
                )
            )

            if (unpaidBalance > 0.0) {
                recordSessionTransaction(actor, sessionId, s.customerId, unpaidBalance, paymentMethod, "Session checkout #${sessionId}")
            }

            s.customerId?.let { cid ->
                val points = (totalDue / 100.0).toInt()
                customerDao.addStats(cid, amountDelta = if (s.isPaid) 0.0 else totalDue, sessionsDelta = 1, pointsDelta = points)
            }

            logAudit(actor.user, "SESSION_END", "SESSION", sessionId, "Total=$totalDue DZD (unpaid collected=$unpaidBalance)")
            totalDue
        }
    }

    private suspend fun recordSessionTransaction(
        actor: AuthSession,
        sessionId: Long,
        customerId: Long?,
        amountDzd: Double,
        paymentMethod: PaymentMethod,
        note: String
    ) {
        val receipt = "CA-S-${System.currentTimeMillis().toString().takeLast(7)}"
        val txId = financeDao.insertTransaction(
            TransactionEntity(
                receiptNumber = receipt,
                transactionType = "SESSION_PAYMENT",
                paymentMethod = paymentMethod.name,
                customerId = customerId,
                sessionId = sessionId,
                userId = actor.user.id,
                subtotalDzd = amountDzd,
                totalDzd = amountDzd,
                cashReceivedDzd = amountDzd,
                notes = note
            )
        )
        financeDao.insertTransactionItem(
            TransactionItemEntity(
                transactionId = txId,
                productId = null,
                itemName = note,
                quantity = 1,
                unitPriceDzd = amountDzd,
                totalDzd = amountDzd
            )
        )
        if (paymentMethod == PaymentMethod.CASH) {
            financeDao.getOpenRegister()?.let { reg ->
                financeDao.insertCashMovement(
                    CashMovementEntity(
                        registerId = reg.id,
                        movementType = CashMovementType.SESSION_PAYMENT.name,
                        amountDzd = amountDzd,
                        description = "$receipt · $note",
                        referenceId = txId,
                        userId = actor.user.id
                    )
                )
            }
        }
    }

    // --- POS Cashier ---
    suspend fun findProductByBarcode(barcode: String): ProductEntity? {
        val clean = com.example.core.barcode.BarcodeGenerator.normalizeScan(barcode)
        if (clean.isEmpty()) return null
        return inventoryDao.findProductByBarcode(clean)
    }

    suspend fun completePosSale(
        actor: AuthSession,
        cart: List<CartLine>,
        discountDzd: Double,
        paymentMethod: PaymentMethod,
        cashReceivedDzd: Double,
        customerId: Long? = null,
        operationToken: String = UUID.randomUUID().toString()
    ): TransactionEntity {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.POS_SALE)
        if (discountDzd > 0.0) {
            PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.APPLY_DISCOUNT)
        }
        require(cart.isNotEmpty()) { "Cart is empty" }

        return db.withTransaction {
            // Strictly prevent duplicate transaction processing (e.g. double-tap or retry)
            val existing = financeDao.findByOperationToken(operationToken)
            if (existing != null) return@withTransaction existing

            // Verify ALL prices and stock quantities directly against the authoritative database
            val verifiedLines = cart.map { line ->
                val fresh = inventoryDao.getProductById(line.product.id) ?: error("Product not found")
                check(fresh.active) { "${fresh.name} is inactive" }
                check(fresh.quantity >= line.quantity) { "Insufficient stock for ${fresh.name} (${fresh.quantity} left)" }
                fresh to line.quantity
            }

            val subtotal = verifiedLines.sumOf { (fresh, qty) -> fresh.sellingPriceDzd * qty }
            val safeDiscount = discountDzd.coerceIn(0.0, subtotal)
            val total = subtotal - safeDiscount
            val totalProfit = verifiedLines.sumOf { (fresh, qty) -> (fresh.sellingPriceDzd - fresh.purchasePriceDzd) * qty } - safeDiscount
            if (paymentMethod == PaymentMethod.CASH) {
                require(cashReceivedDzd >= total) { "Cash received is less than total" }
            }

            val receipt = "CA-P-${System.currentTimeMillis().toString().takeLast(7)}"
            val changeDue = if (paymentMethod == PaymentMethod.CASH) (cashReceivedDzd - total).coerceAtLeast(0.0) else 0.0
            val tx = TransactionEntity(
                receiptNumber = receipt,
                transactionType = "POS_SALE",
                paymentMethod = paymentMethod.name,
                customerId = customerId,
                sessionId = null,
                userId = actor.user.id,
                subtotalDzd = subtotal,
                discountDzd = safeDiscount,
                totalDzd = total,
                cashReceivedDzd = if (paymentMethod == PaymentMethod.CASH) cashReceivedDzd else total,
                changeDueDzd = changeDue,
                notes = "${verifiedLines.sumOf { it.second }} item(s) · profit ${totalProfit.toInt()} DZD",
                operationToken = operationToken,
                status = "COMPLETED"
            )
            val txId = financeDao.insertTransaction(tx)

            verifiedLines.forEach { (fresh, qty) ->
                val newQty = fresh.quantity - qty
                inventoryDao.updateProduct(fresh.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
                inventoryDao.insertMovement(
                    InventoryMovementEntity(
                        productId = fresh.id,
                        movementType = InventoryMovementType.SALE.name,
                        quantityDelta = -qty,
                        unitCostDzd = fresh.purchasePriceDzd,
                        resultingQuantity = newQty,
                        note = receipt,
                        userId = actor.user.id
                    )
                )
                financeDao.insertTransactionItem(
                    TransactionItemEntity(
                        transactionId = txId,
                        productId = fresh.id,
                        itemName = "${fresh.name} [${fresh.barcode}]",
                        quantity = qty,
                        unitPriceDzd = fresh.sellingPriceDzd,
                        totalDzd = fresh.sellingPriceDzd * qty
                    )
                )
                if (newQty <= fresh.minStock) {
                    opsDao.insertNotification(
                        NotificationEntity(
                            kind = NotificationKind.LOW_STOCK.name,
                            title = "Low stock: ${fresh.name}",
                            message = "Only $newQty remaining (min ${fresh.minStock}).",
                            relatedEntityId = fresh.id
                        )
                    )
                }
            }

            if (paymentMethod == PaymentMethod.CASH) {
                financeDao.getOpenRegister()?.let { reg ->
                    financeDao.insertCashMovement(
                        CashMovementEntity(
                            registerId = reg.id,
                            movementType = CashMovementType.SALE.name,
                            amountDzd = total,
                            description = "POS $receipt",
                            referenceId = txId,
                            userId = actor.user.id
                        )
                    )
                }
            }

            customerId?.let { cid ->
                customerDao.addStats(cid, amountDelta = total, sessionsDelta = 0, pointsDelta = (total / 100.0).toInt())
            }

            logAudit(actor.user, "POS_SALE", "TRANSACTION", txId, "$receipt Total=$total DZD Profit=$totalProfit DZD")
            tx.copy(id = txId)
        }
    }

    suspend fun recordCancelledSale(actor: AuthSession, cart: List<CartLine>, reason: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.POS_SALE)
        val cleanReason = reason.trim().ifEmpty { "Cancelled by cashier" }
        val subtotal = cart.sumOf { it.product.sellingPriceDzd * it.quantity }
        db.withTransaction {
            val receipt = "CA-X-${System.currentTimeMillis().toString().takeLast(7)}"
            val txId = financeDao.insertTransaction(
                TransactionEntity(
                    receiptNumber = receipt,
                    transactionType = "POS_SALE",
                    paymentMethod = PaymentMethod.CASH.name,
                    customerId = null,
                    sessionId = null,
                    userId = actor.user.id,
                    subtotalDzd = subtotal,
                    totalDzd = 0.0,
                    notes = "Cancelled (${cart.sumOf { it.quantity }} item(s))",
                    operationToken = UUID.randomUUID().toString(),
                    status = "CANCELLED",
                    cancelReason = cleanReason
                )
            )
            logAudit(actor.user, "POS_CANCEL", "TRANSACTION", txId, "$receipt Reason: $cleanReason")
        }
    }

    // --- Customers ---
    suspend fun saveCustomer(actor: AuthSession, existingId: Long?, fullName: String, phone: String, notes: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_CUSTOMERS)
        require(fullName.isNotBlank()) { "Customer name is required" }
        if (existingId == null) {
            val code = "CUS-${(1000 + (System.currentTimeMillis() % 8999))}"
            val id = customerDao.insertCustomer(CustomerEntity(customerCode = code, fullName = fullName.trim(), phone = phone.trim(), notes = notes.trim()))
            logAudit(actor.user, "CUSTOMER_CREATE", "CUSTOMER", id, fullName.trim())
        } else {
            val existing = customerDao.getCustomerById(existingId) ?: return
            customerDao.updateCustomer(existing.copy(fullName = fullName.trim(), phone = phone.trim(), notes = notes.trim()))
            logAudit(actor.user, "CUSTOMER_UPDATE", "CUSTOMER", existingId, fullName.trim())
        }
    }

    // --- Inventory ---
    suspend fun saveProduct(
        actor: AuthSession,
        existingId: Long?,
        name: String,
        barcode: String,
        categoryId: Long,
        supplierId: Long?,
        purchasePriceDzd: Double,
        sellingPriceDzd: Double,
        quantity: Int,
        minStock: Int,
        imageUri: String = ""
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_INVENTORY)
        require(name.isNotBlank()) { "Product name required" }
        require(quantity >= 0) { "Stock cannot be negative" }
        db.withTransaction {
            val resolvedCatId = if (categoryId > 0L) {
                categoryId
            } else {
                inventoryDao.getCategoriesOnce().firstOrNull()?.id
                    ?: inventoryDao.insertCategory(CategoryEntity(name = "General", iconKey = "category"))
            }
            val code = com.example.core.barcode.BarcodeGenerator.normalizeScan(barcode)
                .ifEmpty { com.example.core.barcode.BarcodeGenerator.generateInternalEan13() }
            if (existingId == null) {
                val id = inventoryDao.insertProduct(
                    ProductEntity(
                        name = name.trim(), barcode = code, categoryId = resolvedCatId, supplierId = supplierId,
                        purchasePriceDzd = purchasePriceDzd, sellingPriceDzd = sellingPriceDzd,
                        quantity = quantity, minStock = minStock, imageUri = imageUri
                    )
                )
                inventoryDao.insertMovement(
                    InventoryMovementEntity(
                        productId = id, movementType = InventoryMovementType.PURCHASE.name,
                        quantityDelta = quantity, unitCostDzd = purchasePriceDzd,
                        resultingQuantity = quantity, note = "Initial stock", userId = actor.user.id
                    )
                )
                logAudit(actor.user, "PRODUCT_CREATE", "PRODUCT", id, "${name.trim()} [$code]")
            } else {
                val current = inventoryDao.getProductById(existingId) ?: return@withTransaction
                inventoryDao.updateProduct(
                    current.copy(
                        name = name.trim(), barcode = code, categoryId = resolvedCatId, supplierId = supplierId,
                        purchasePriceDzd = purchasePriceDzd, sellingPriceDzd = sellingPriceDzd,
                        quantity = quantity, minStock = minStock, updatedAt = System.currentTimeMillis(),
                        imageUri = imageUri
                    )
                )
                logAudit(actor.user, "PRODUCT_UPDATE", "PRODUCT", existingId, "${name.trim()} [$code]")
            }
        }
    }

    suspend fun restockProduct(actor: AuthSession, productId: Long, addQty: Int, unitCostDzd: Double, note: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_INVENTORY)
        require(addQty > 0) { "Restock quantity must be positive" }
        db.withTransaction {
            val product = inventoryDao.getProductById(productId) ?: return@withTransaction
            val newQty = product.quantity + addQty
            inventoryDao.updateProduct(product.copy(quantity = newQty, purchasePriceDzd = unitCostDzd, updatedAt = System.currentTimeMillis()))
            inventoryDao.insertMovement(
                InventoryMovementEntity(
                    productId = productId, movementType = InventoryMovementType.PURCHASE.name,
                    quantityDelta = addQty, unitCostDzd = unitCostDzd,
                    resultingQuantity = newQty, note = note.ifBlank { "Purchase" }, userId = actor.user.id
                )
            )
            logAudit(actor.user, "PRODUCT_RESTOCK", "PRODUCT", productId, "+$addQty -> $newQty")
        }
    }

    // --- Finance & Cash Register ---
    suspend fun addExpense(actor: AuthSession, category: String, description: String, amountDzd: Double) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_FINANCE)
        require(amountDzd > 0.0) { "Expense must be positive" }
        db.withTransaction {
            val id = financeDao.insertExpense(
                ExpenseEntity(
                    category = category.trim().ifEmpty { "General" },
                    description = description.trim(),
                    amountDzd = amountDzd,
                    createdByUserId = actor.user.id
                )
            )
            financeDao.getOpenRegister()?.let { reg ->
                financeDao.insertCashMovement(
                    CashMovementEntity(
                        registerId = reg.id,
                        movementType = CashMovementType.EXPENSE.name,
                        amountDzd = -amountDzd,
                        description = "$category: $description",
                        referenceId = id,
                        userId = actor.user.id
                    )
                )
            }
            logAudit(actor.user, "EXPENSE_ADD", "EXPENSE", id, "$category $amountDzd DZD")
        }
    }

    suspend fun openCashRegister(actor: AuthSession, openingCashDzd: Double, notes: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.CLOSE_CASH_REGISTER)
        db.withTransaction {
            check(financeDao.getOpenRegister() == null) { "A register is already open" }
            val id = financeDao.insertCashRegister(
                CashRegisterEntity(
                    openingBalanceDzd = openingCashDzd,
                    expectedClosingDzd = openingCashDzd,
                    status = "OPEN",
                    openedByUserId = actor.user.id,
                    notes = notes.trim()
                )
            )
            financeDao.insertCashMovement(
                CashMovementEntity(
                    registerId = id,
                    movementType = CashMovementType.OPENING.name,
                    amountDzd = openingCashDzd,
                    description = "Opening balance",
                    userId = actor.user.id
                )
            )
            logAudit(actor.user, "REGISTER_OPEN", "CASH_REGISTER", id, "Opening $openingCashDzd DZD")
        }
    }

    suspend fun recordCashMovement(actor: AuthSession, type: CashMovementType, amountDzd: Double, description: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_FINANCE)
        require(amountDzd > 0.0) { "Amount must be positive" }
        db.withTransaction {
            val reg = financeDao.getOpenRegister() ?: error("No open cash register")
            val signed = when (type) {
                CashMovementType.DEPOSIT, CashMovementType.OPENING, CashMovementType.SALE, CashMovementType.SESSION_PAYMENT -> amountDzd
                CashMovementType.WITHDRAWAL, CashMovementType.EXPENSE, CashMovementType.REFUND, CashMovementType.CLOSING -> -amountDzd
            }
            financeDao.insertCashMovement(
                CashMovementEntity(
                    registerId = reg.id,
                    movementType = type.name,
                    amountDzd = signed,
                    description = description.trim().ifEmpty { type.name },
                    userId = actor.user.id
                )
            )
            logAudit(actor.user, "CASH_${type.name}", "CASH_REGISTER", reg.id, "$signed DZD")
        }
    }

    suspend fun closeCashRegister(actor: AuthSession, countedClosingDzd: Double, notes: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.CLOSE_CASH_REGISTER)
        db.withTransaction {
            val reg = financeDao.getOpenRegister() ?: error("No open cash register")
            val expected = financeDao.sumMovementsForRegister(reg.id)
            val discrepancy = countedClosingDzd - expected
            financeDao.updateCashRegister(
                reg.copy(
                    expectedClosingDzd = expected,
                    countedClosingDzd = countedClosingDzd,
                    discrepancyDzd = discrepancy,
                    status = "CLOSED",
                    closedByUserId = actor.user.id,
                    closedAt = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            )
            logAudit(actor.user, "REGISTER_CLOSE", "CASH_REGISTER", reg.id, "Expected=$expected Counted=$countedClosingDzd Diff=$discrepancy")
        }
    }

    // --- Reservations (overlap prevented!) ---
    suspend fun createReservation(
        actor: AuthSession,
        deviceId: Long,
        customerId: Long?,
        customerName: String,
        phone: String,
        startAtMs: Long,
        durationMinutes: Int,
        notes: String
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_RESERVATIONS)
        val endAtMs = startAtMs + durationMinutes * 60_000L
        db.withTransaction {
            val overlaps = reservationDao.countOverlapping(deviceId, startAtMs, endAtMs)
            check(overlaps == 0) { "OVERLAP" }
            val id = reservationDao.insertReservation(
                ReservationEntity(
                    deviceId = deviceId,
                    customerId = customerId,
                    customerNameSnapshot = customerName.trim().ifEmpty { "Guest" },
                    phone = phone.trim(),
                    startAtMs = startAtMs,
                    durationMinutes = durationMinutes,
                    endAtMs = endAtMs,
                    status = ReservationStatus.CONFIRMED.name,
                    notes = notes.trim(),
                    createdByUserId = actor.user.id
                )
            )
            val device = deviceDao.getDeviceById(deviceId)
            if (device != null && device.status == DeviceStatus.AVAILABLE.name) {
                deviceDao.updateDeviceStatus(deviceId, DeviceStatus.RESERVED.name)
            }
            logAudit(actor.user, "RESERVATION_CREATE", "RESERVATION", id, "$customerName (${durationMinutes}m)")
        }
    }

    suspend fun updateReservationStatus(actor: AuthSession, reservationId: Long, status: ReservationStatus) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_RESERVATIONS)
        db.withTransaction {
            val res = reservationDao.getReservationById(reservationId) ?: return@withTransaction
            reservationDao.updateReservation(res.copy(status = status.name))
            if (status == ReservationStatus.CANCELLED || status == ReservationStatus.COMPLETED) {
                val dev = deviceDao.getDeviceById(res.deviceId)
                if (dev != null && dev.status == DeviceStatus.RESERVED.name) {
                    deviceDao.updateDeviceStatus(res.deviceId, DeviceStatus.AVAILABLE.name)
                }
            }
            logAudit(actor.user, "RESERVATION_${status.name}", "RESERVATION", reservationId, res.customerNameSnapshot)
        }
    }

    // --- Employees (PIN-only authentication) ---
    suspend fun addEmployee(actor: AuthSession, fullName: String, pin: String, roleId: Long) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_EMPLOYEES)
        val cleanName = fullName.trim()
        require(cleanName.isNotBlank() && pin.length == 4 && pin.all(Char::isDigit)) {
            "Enter full name and a 4-digit numeric PIN"
        }
        val pinTaken = authDao.getUsersOnce().any { PasswordHasher.verifySecret(pin, it.pinHash) }
        check(!pinTaken) { "This PIN is already assigned to another employee" }

        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifEmpty { "staff" }
        val uniqueUsername = "${slug}_${(System.currentTimeMillis() % 900) + 100}"
        val randomSecret = UUID.randomUUID().toString()
        val id = authDao.insertUser(
            UserEntity(
                username = uniqueUsername,
                fullName = cleanName,
                passwordHash = PasswordHasher.hashSecret(randomSecret),
                pinHash = PasswordHasher.hashSecret(pin),
                roleId = roleId
            )
        )
        logAudit(actor.user, "EMPLOYEE_CREATE", "USER", id, "$cleanName (PIN assigned)")
    }

    suspend fun updateEmployeePin(actor: AuthSession, userId: Long, newPin: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_EMPLOYEES)
        require(newPin.length == 4 && newPin.all(Char::isDigit)) { "PIN must be exactly 4 digits" }
        val users = authDao.getUsersOnce()
        val pinTakenByOther = users.any { it.id != userId && PasswordHasher.verifySecret(newPin, it.pinHash) }
        check(!pinTakenByOther) { "This PIN is already assigned to another employee" }
        val user = users.firstOrNull { it.id == userId } ?: return
        authDao.updateUser(user.copy(pinHash = PasswordHasher.hashSecret(newPin)))
        logAudit(actor.user, "EMPLOYEE_PIN_RESET", "USER", userId, "${user.fullName} PIN updated")
    }

    suspend fun toggleEmployeeActive(actor: AuthSession, userId: Long, active: Boolean) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_EMPLOYEES)
        val user = authDao.getUserById(userId) ?: return
        authDao.updateUser(user.copy(active = active))
        logAudit(actor.user, "EMPLOYEE_STATUS", "USER", userId, "${user.username} active=$active")
    }

    // --- Maintenance ---
    suspend fun logMaintenance(actor: AuthSession, deviceId: Long, title: String, description: String, costDzd: Double) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_MAINTENANCE)
        db.withTransaction {
            val id = opsDao.insertMaintenance(
                MaintenanceRecordEntity(
                    deviceId = deviceId,
                    title = title.trim(),
                    description = description.trim(),
                    costDzd = costDzd,
                    status = "IN_PROGRESS",
                    reportedByUserId = actor.user.id
                )
            )
            if (sessionDao.getOpenSessionForDevice(deviceId) == null) {
                deviceDao.updateDeviceStatus(deviceId, DeviceStatus.MAINTENANCE.name)
            }
            opsDao.insertNotification(
                NotificationEntity(
                    kind = NotificationKind.MAINTENANCE.name,
                    title = "Maintenance logged",
                    message = title.trim(),
                    relatedEntityId = deviceId
                )
            )
            logAudit(actor.user, "MAINTENANCE_LOG", "MAINTENANCE", id, title.trim())
        }
    }

    suspend fun resolveMaintenance(actor: AuthSession, recordId: Long) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_MAINTENANCE)
        db.withTransaction {
            val rec = opsDao.getMaintenanceById(recordId) ?: return@withTransaction
            opsDao.updateMaintenance(rec.copy(status = "RESOLVED", resolvedAt = System.currentTimeMillis()))
            val dev = deviceDao.getDeviceById(rec.deviceId)
            if (dev != null && dev.status == DeviceStatus.MAINTENANCE.name) {
                deviceDao.updateDeviceStatus(rec.deviceId, DeviceStatus.AVAILABLE.name)
            }
            logAudit(actor.user, "MAINTENANCE_RESOLVE", "MAINTENANCE", recordId, rec.title)
        }
    }

    // --- Notifications & Audit ---
    suspend fun markNotificationRead(id: Long) = opsDao.markNotificationRead(id)
    suspend fun markAllNotificationsRead() = opsDao.markAllNotificationsRead()

    suspend fun insertSystemNotification(kind: NotificationKind, title: String, message: String, relatedId: Long? = null) {
        opsDao.insertNotification(
            NotificationEntity(kind = kind.name, title = title, message = message, relatedEntityId = relatedId)
        )
    }

    // --- Full Factory Reset (preserves roles, permissions & staff PIN accounts) ---
    suspend fun wipeAllData(actor: AuthSession) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.BACKUP_RESTORE)
        db.withTransaction {
            val sqlDb = db.openHelper.writableDatabase
            listOf(
                "transaction_items", "transactions", "session_events", "sessions",
                "reservations", "inventory_movements", "products", "suppliers",
                "categories", "cash_movements", "cash_registers", "expenses",
                "maintenance_records", "notifications", "audit_logs",
                "devices", "zones", "customers"
            ).forEach { table -> sqlDb.execSQL("DELETE FROM $table") }
            opsDao.upsertSetting(SettingEntity("initialized_once", "true"))
        }
    }

    suspend fun logAudit(user: UserEntity?, action: String, entityType: String, entityId: Long?, details: String) {
        opsDao.insertAuditLog(
            AuditLogEntity(
                userId = user?.id,
                usernameSnapshot = user?.username ?: "system",
                action = action,
                entityType = entityType,
                entityId = entityId,
                details = details
            )
        )
    }
}
