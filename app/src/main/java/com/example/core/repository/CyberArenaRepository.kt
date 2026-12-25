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
    val customerDebtsFlow: Flow<List<CustomerDebtEntity>> = customerDao.observeAllDebts()
    val sessionsFlow: Flow<List<SessionEntity>> = sessionDao.observeSessions()
    val openSessionsFlow: Flow<List<SessionEntity>> = sessionDao.observeOpenSessions()
    val sessionEventsFlow: Flow<List<SessionEventEntity>> = sessionDao.observeSessionEvents()
    val sessionOrdersFlow: Flow<List<SessionOrderEntity>> = sessionDao.observeAllSessionOrders()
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

            // If prepaid, immediately record payment transaction (Cash or Debt)
            if (sessionType == SessionType.PREPAID && resolvedPrepaid > 0.0) {
                if (paymentMethod == PaymentMethod.DEBT) {
                    val debtCust = customer ?: error("DEBT_NEEDS_CUSTOMER")
                    val note = "Prepaid ${device.code} (${resolvedDuration}m)"
                    recordSessionTransaction(actor, sessionId, debtCust.id, resolvedPrepaid, paymentMethod, note)
                    customerDao.insertDebt(
                        CustomerDebtEntity(
                            customerId = debtCust.id,
                            customerNameSnapshot = debtCust.fullName,
                            entryType = "DEBT",
                            amountDzd = resolvedPrepaid,
                            paymentMethod = PaymentMethod.DEBT.name,
                            note = note,
                            createdByUserId = actor.user.id
                        )
                    )
                    customerDao.updateDebtBalance(debtCust.id, resolvedPrepaid)
                    opsDao.insertNotification(
                        NotificationEntity(
                            kind = NotificationKind.CUSTOMER_DEBT.name,
                            title = "Debt: ${debtCust.fullName}",
                            message = "+${SessionBillingEngine.roundTo2Decimals(resolvedPrepaid)} DZD ($note)",
                            relatedEntityId = debtCust.id
                        )
                    )
                } else {
                    recordSessionTransaction(actor, sessionId, customer?.id, resolvedPrepaid, paymentMethod, "Prepaid ${device.code} (${resolvedDuration}m)")
                }
            }

            logAudit(actor.user, "SESSION_START", "SESSION", sessionId, "${device.code} ${sessionType.name} (${paymentMethod.name})")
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

    suspend fun addOrderToSession(
        actor: AuthSession,
        sessionId: Long,
        productId: Long,
        quantity: Int
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.POS_SALE)
        require(quantity > 0) { "Quantity must be positive" }
        db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: error("Session not found")
            check(s.status == SessionStatus.ACTIVE.name || s.status == SessionStatus.PAUSED.name) { "Session is closed" }
            val fresh = inventoryDao.getProductById(productId) ?: error("Product not found")
            check(fresh.active) { "${fresh.name} is inactive" }
            check(fresh.quantity >= quantity) { "Insufficient stock for ${fresh.name} (${fresh.quantity} left)" }

            val newQty = fresh.quantity - quantity
            inventoryDao.updateProduct(fresh.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
            inventoryDao.insertMovement(
                InventoryMovementEntity(
                    productId = fresh.id,
                    movementType = InventoryMovementType.SALE.name,
                    quantityDelta = -quantity,
                    unitCostDzd = fresh.purchasePriceDzd,
                    resultingQuantity = newQty,
                    note = "Session #$sessionId order",
                    userId = actor.user.id
                )
            )
            val lineTotal = fresh.sellingPriceDzd * quantity
            sessionDao.insertSessionOrder(
                SessionOrderEntity(
                    sessionId = sessionId,
                    productId = fresh.id,
                    itemName = fresh.name,
                    quantity = quantity,
                    unitPriceDzd = fresh.sellingPriceDzd,
                    totalDzd = lineTotal,
                    addedByUserId = actor.user.id
                )
            )
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "ORDER",
                    details = "+${quantity}x ${fresh.name} (+${lineTotal.toInt()} DZD)",
                    amountDeltaDzd = lineTotal,
                    userId = actor.user.id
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
            logAudit(actor.user, "SESSION_ORDER_ADD", "SESSION", sessionId, "${quantity}x ${fresh.name} ($lineTotal DZD)")
        }
    }

    suspend fun attachCartToSession(actor: AuthSession, sessionId: Long, cart: List<CartLine>) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.POS_SALE)
        require(cart.isNotEmpty()) { "Cart is empty" }
        db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: error("Session not found")
            check(s.status == SessionStatus.ACTIVE.name || s.status == SessionStatus.PAUSED.name) { "Session is closed" }
            cart.forEach { line ->
                val fresh = inventoryDao.getProductById(line.product.id) ?: error("Product not found")
                check(fresh.active) { "${fresh.name} is inactive" }
                check(fresh.quantity >= line.quantity) { "Insufficient stock for ${fresh.name} (${fresh.quantity} left)" }
                val newQty = fresh.quantity - line.quantity
                inventoryDao.updateProduct(fresh.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
                inventoryDao.insertMovement(
                    InventoryMovementEntity(
                        productId = fresh.id,
                        movementType = InventoryMovementType.SALE.name,
                        quantityDelta = -line.quantity,
                        unitCostDzd = fresh.purchasePriceDzd,
                        resultingQuantity = newQty,
                        note = "Session #$sessionId POS attach",
                        userId = actor.user.id
                    )
                )
                val lineTotal = fresh.sellingPriceDzd * line.quantity
                sessionDao.insertSessionOrder(
                    SessionOrderEntity(
                        sessionId = sessionId,
                        productId = fresh.id,
                        itemName = fresh.name,
                        quantity = line.quantity,
                        unitPriceDzd = fresh.sellingPriceDzd,
                        totalDzd = lineTotal,
                        addedByUserId = actor.user.id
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
            val addedTotal = cart.sumOf { it.product.sellingPriceDzd * it.quantity }
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "ORDER",
                    details = "Attached ${cart.sumOf { it.quantity }} POS item(s) (+${addedTotal.toInt()} DZD)",
                    amountDeltaDzd = addedTotal,
                    userId = actor.user.id
                )
            )
            logAudit(actor.user, "SESSION_CART_ATTACH", "SESSION", sessionId, "${cart.size} line(s) +$addedTotal DZD")
        }
    }

    suspend fun removeSessionOrder(actor: AuthSession, orderId: Long) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.POS_SALE)
        db.withTransaction {
            val order = sessionDao.getOrderById(orderId) ?: return@withTransaction
            val s = sessionDao.getSessionById(order.sessionId) ?: return@withTransaction
            check(s.status == SessionStatus.ACTIVE.name || s.status == SessionStatus.PAUSED.name) { "Session is closed" }
            order.productId?.let { pid ->
                inventoryDao.getProductById(pid)?.let { prod ->
                    val restored = prod.quantity + order.quantity
                    inventoryDao.updateProduct(prod.copy(quantity = restored, updatedAt = System.currentTimeMillis()))
                    inventoryDao.insertMovement(
                        InventoryMovementEntity(
                            productId = prod.id,
                            movementType = InventoryMovementType.RETURN.name,
                            quantityDelta = order.quantity,
                            unitCostDzd = prod.purchasePriceDzd,
                            resultingQuantity = restored,
                            note = "Removed from session #${order.sessionId}",
                            userId = actor.user.id
                        )
                    )
                }
            }
            sessionDao.deleteSessionOrderById(orderId)
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = order.sessionId,
                    eventType = "ORDER_REMOVE",
                    details = "Removed ${order.quantity}x ${order.itemName} (-${order.totalDzd.toInt()} DZD)",
                    amountDeltaDzd = -order.totalDzd,
                    userId = actor.user.id
                )
            )
            logAudit(actor.user, "SESSION_ORDER_REMOVE", "SESSION", order.sessionId, "-${order.quantity}x ${order.itemName}")
        }
    }

    suspend fun transferSessionDevice(
        actor: AuthSession,
        sessionId: Long,
        targetDeviceId: Long,
        rounding: BillingRounding,
        minChargeDzd: Double
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_SESSIONS)
        db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: error("Session not found")
            check(s.status == SessionStatus.ACTIVE.name || s.status == SessionStatus.PAUSED.name) { "Session is not active" }
            check(s.deviceId != targetDeviceId) { "Select a different device" }
            val oldDev = deviceDao.getDeviceById(s.deviceId) ?: error("Current device not found")
            val newDev = deviceDao.getDeviceById(targetDeviceId) ?: error("Target device not found")
            check(newDev.status == DeviceStatus.AVAILABLE.name || newDev.status == DeviceStatus.RESERVED.name) {
                "Target device is unavailable"
            }
            check(sessionDao.getOpenSessionForDevice(targetDeviceId) == null) {
                "Target device already has an active session"
            }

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

            val lockedCost = if (s.sessionType == SessionType.OPEN.name) {
                SessionBillingEngine.roundTo2Decimals(s.carriedCostDzd + snap.currentCostDzd)
            } else {
                SessionBillingEngine.roundTo2Decimals(s.carriedCostDzd)
            }
            val remainingPlanned = s.plannedDurationMinutes?.let {
                (it - snap.billableMinutes.toInt()).coerceAtLeast(1)
            }

            sessionDao.updateSession(
                s.copy(
                    deviceId = targetDeviceId,
                    hourlyRateDzd = newDev.hourlyRateDzd,
                    startedAtMs = now,
                    pausedAtMs = if (s.status == SessionStatus.PAUSED.name) now else null,
                    totalPausedMs = 0L,
                    plannedDurationMinutes = if (s.sessionType == SessionType.OPEN.name) null else remainingPlanned,
                    carriedCostDzd = lockedCost,
                    carriedMinutes = s.carriedMinutes + snap.billableMinutes,
                    transferCount = s.transferCount + 1
                )
            )
            deviceDao.updateDeviceStatus(oldDev.id, DeviceStatus.AVAILABLE.name)
            deviceDao.updateDeviceStatus(newDev.id, DeviceStatus.OCCUPIED.name)
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "TRANSFER",
                    details = "${oldDev.code} → ${newDev.code} (${snap.billableMinutes}m locked · ${newDev.hourlyRateDzd.toInt()} DZD/h)",
                    amountDeltaDzd = if (s.sessionType == SessionType.OPEN.name) snap.currentCostDzd else 0.0,
                    userId = actor.user.id,
                    createdAt = now
                )
            )
            logAudit(actor.user, "SESSION_TRANSFER", "SESSION", sessionId, "${oldDev.code} -> ${newDev.code}")
        }
    }

    suspend fun endAndPaySession(
        actor: AuthSession,
        sessionId: Long,
        rounding: BillingRounding,
        minChargeDzd: Double,
        discountDzd: Double = 0.0,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        debtCustomerId: Long? = null
    ): TransactionEntity? {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_SESSIONS)
        if (discountDzd > 0.0) {
            PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.APPLY_DISCOUNT)
        }
        return db.withTransaction {
            val s = sessionDao.getSessionById(sessionId) ?: error("Session not found")
            if (s.status == SessionStatus.COMPLETED.name) return@withTransaction null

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

            val orders = sessionDao.getOrdersForSession(sessionId)
            val ordersTotal = SessionBillingEngine.roundTo2Decimals(orders.sumOf { it.totalDzd })
            val currentPlayCost = SessionBillingEngine.roundTo2Decimals(s.carriedCostDzd + snap.currentCostDzd)
            val unpaidPlay = if (s.isPaid) 0.0 else currentPlayCost
            val grossDue = SessionBillingEngine.roundTo2Decimals(unpaidPlay + ordersTotal)
            val safeDiscount = SessionBillingEngine.roundTo2Decimals(discountDzd.coerceIn(0.0, grossDue))
            val totalCollected = SessionBillingEngine.roundTo2Decimals((grossDue - safeDiscount).coerceAtLeast(0.0))
            val totalBilled = SessionBillingEngine.roundTo2Decimals((currentPlayCost + ordersTotal - safeDiscount).coerceAtLeast(0.0))

            // Validate customer if closing session as DEBT
            val effectiveCustomerId = if (paymentMethod == PaymentMethod.DEBT && totalCollected > 0.0) {
                debtCustomerId ?: s.customerId ?: error("DEBT_NEEDS_CUSTOMER")
            } else {
                debtCustomerId ?: s.customerId
            }
            val effectiveCustomer = effectiveCustomerId?.let { customerDao.getCustomerById(it) }
            if (paymentMethod == PaymentMethod.DEBT && totalCollected > 0.0 && effectiveCustomer == null) {
                error("DEBT_NEEDS_CUSTOMER")
            }
            val customerNameSnap = effectiveCustomer?.fullName ?: s.customerNameSnapshot

            sessionDao.updateSession(
                s.copy(
                    customerId = effectiveCustomer?.id ?: s.customerId,
                    customerNameSnapshot = customerNameSnap,
                    status = SessionStatus.COMPLETED.name,
                    endedAtMs = now,
                    pausedAtMs = null,
                    totalPausedMs = s.totalPausedMs + extraPause,
                    billedAmountDzd = totalBilled,
                    isPaid = true,
                    closedByUserId = actor.user.id
                )
            )
            deviceDao.updateDeviceStatus(s.deviceId, DeviceStatus.AVAILABLE.name)
            val totalSeconds = s.carriedMinutes * 60L + snap.billableSeconds
            val durationLabel = SessionBillingEngine.formatDurationHms(totalSeconds * 1000L)
            sessionDao.insertSessionEvent(
                SessionEventEntity(
                    sessionId = sessionId,
                    eventType = "END",
                    details = "Completed · $durationLabel · Play $currentPlayCost + Orders $ordersTotal = $totalBilled DZD (${paymentMethod.name})",
                    amountDeltaDzd = totalCollected,
                    userId = actor.user.id,
                    createdAt = now
                )
            )

            var createdTx: TransactionEntity? = null
            if (totalCollected > 0.0) {
                val receipt = "CA-S-${System.currentTimeMillis().toString().takeLast(7)}"
                val txObj = TransactionEntity(
                    receiptNumber = receipt,
                    transactionType = "SESSION_PAYMENT",
                    paymentMethod = paymentMethod.name,
                    customerId = effectiveCustomer?.id,
                    sessionId = sessionId,
                    userId = actor.user.id,
                    subtotalDzd = grossDue,
                    discountDzd = safeDiscount,
                    totalDzd = totalCollected,
                    cashReceivedDzd = if (paymentMethod == PaymentMethod.CASH) totalCollected else 0.0,
                    notes = "Session #$sessionId · $customerNameSnap ($durationLabel)"
                )
                val txId = financeDao.insertTransaction(txObj)
                if (unpaidPlay > 0.0) {
                    financeDao.insertTransactionItem(
                        TransactionItemEntity(
                            transactionId = txId,
                            productId = null,
                            itemName = "Play time ($durationLabel)" + if (s.transferCount > 0) " [${s.transferCount} move]" else "",
                            quantity = 1,
                            unitPriceDzd = unpaidPlay,
                            totalDzd = unpaidPlay
                        )
                    )
                }
                orders.forEach { order ->
                    financeDao.insertTransactionItem(
                        TransactionItemEntity(
                            transactionId = txId,
                            productId = order.productId,
                            itemName = order.itemName,
                            quantity = order.quantity,
                            unitPriceDzd = order.unitPriceDzd,
                            totalDzd = order.totalDzd
                        )
                    )
                }
                if (paymentMethod == PaymentMethod.CASH) {
                    financeDao.getOpenRegister()?.let { reg ->
                        financeDao.insertCashMovement(
                            CashMovementEntity(
                                registerId = reg.id,
                                movementType = CashMovementType.SESSION_PAYMENT.name,
                                amountDzd = totalCollected,
                                description = "$receipt · Session #$sessionId",
                                referenceId = txId,
                                userId = actor.user.id
                            )
                        )
                    }
                } else if (paymentMethod == PaymentMethod.DEBT && effectiveCustomer != null) {
                    customerDao.insertDebt(
                        CustomerDebtEntity(
                            customerId = effectiveCustomer.id,
                            customerNameSnapshot = effectiveCustomer.fullName,
                            entryType = "DEBT",
                            amountDzd = totalCollected,
                            paymentMethod = PaymentMethod.DEBT.name,
                            note = "$receipt · Session #$sessionId ($durationLabel)",
                            createdByUserId = actor.user.id
                        )
                    )
                    customerDao.updateDebtBalance(effectiveCustomer.id, totalCollected)
                    val newBalance = SessionBillingEngine.roundTo2Decimals(effectiveCustomer.debtBalanceDzd + totalCollected)
                    opsDao.insertNotification(
                        NotificationEntity(
                            kind = NotificationKind.CUSTOMER_DEBT.name,
                            title = "Debt: ${effectiveCustomer.fullName}",
                            message = "+$totalCollected DZD ($receipt) · Balance: $newBalance DZD",
                            relatedEntityId = effectiveCustomer.id
                        )
                    )
                }
                createdTx = txObj.copy(id = txId)
            }

            effectiveCustomer?.let { c ->
                val points = (totalBilled / 100.0).toInt()
                customerDao.addStats(c.id, amountDelta = if (paymentMethod == PaymentMethod.CASH) totalCollected else 0.0, sessionsDelta = 1, pointsDelta = points)
            }

            logAudit(actor.user, "SESSION_END", "SESSION", sessionId, "Total=$totalBilled DZD (${paymentMethod.name}, orders=$ordersTotal)")
            createdTx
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

            val subtotal = SessionBillingEngine.roundTo2Decimals(verifiedLines.sumOf { (fresh, qty) -> fresh.sellingPriceDzd * qty })
            val safeDiscount = SessionBillingEngine.roundTo2Decimals(discountDzd.coerceIn(0.0, subtotal))
            val total = SessionBillingEngine.roundTo2Decimals(subtotal - safeDiscount)
            val totalProfit = verifiedLines.sumOf { (fresh, qty) -> (fresh.sellingPriceDzd - fresh.purchasePriceDzd) * qty } - safeDiscount
            val debtCustomer = if (paymentMethod == PaymentMethod.DEBT) {
                val cid = customerId ?: error("DEBT_NEEDS_CUSTOMER")
                customerDao.getCustomerById(cid) ?: error("DEBT_NEEDS_CUSTOMER")
            } else null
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
                cashReceivedDzd = if (paymentMethod == PaymentMethod.CASH) cashReceivedDzd else 0.0,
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
            } else if (paymentMethod == PaymentMethod.DEBT && debtCustomer != null) {
                customerDao.insertDebt(
                    CustomerDebtEntity(
                        customerId = debtCustomer.id,
                        customerNameSnapshot = debtCustomer.fullName,
                        entryType = "DEBT",
                        amountDzd = total,
                        paymentMethod = PaymentMethod.DEBT.name,
                        note = "POS $receipt",
                        createdByUserId = actor.user.id
                    )
                )
                customerDao.updateDebtBalance(debtCustomer.id, total)
                val newBalance = SessionBillingEngine.roundTo2Decimals(debtCustomer.debtBalanceDzd + total)
                opsDao.insertNotification(
                    NotificationEntity(
                        kind = NotificationKind.CUSTOMER_DEBT.name,
                        title = "Debt: ${debtCustomer.fullName}",
                        message = "+$total DZD (POS $receipt) · Balance: $newBalance DZD",
                        relatedEntityId = debtCustomer.id
                    )
                )
            }

            customerId?.let { cid ->
                customerDao.addStats(
                    cid,
                    amountDelta = if (paymentMethod == PaymentMethod.CASH) total else 0.0,
                    sessionsDelta = 0,
                    pointsDelta = (total / 100.0).toInt()
                )
            }

            logAudit(actor.user, "POS_SALE", "TRANSACTION", txId, "$receipt Total=$total DZD (${paymentMethod.name})")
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

    // --- Customer Debts ---
    suspend fun recordCustomerDebt(actor: AuthSession, customerId: Long, amountDzd: Double, note: String) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_CUSTOMERS)
        require(amountDzd > 0.0) { "Amount must be positive" }
        db.withTransaction {
            val customer = customerDao.getCustomerById(customerId) ?: error("Customer not found")
            val cleanNote = note.trim()
            customerDao.insertDebt(
                CustomerDebtEntity(
                    customerId = customerId,
                    customerNameSnapshot = customer.fullName,
                    entryType = "DEBT",
                    amountDzd = amountDzd,
                    paymentMethod = "",
                    note = cleanNote,
                    createdByUserId = actor.user.id
                )
            )
            customerDao.updateDebtBalance(customerId, amountDzd)
            val newBalance = customer.debtBalanceDzd + amountDzd
            opsDao.insertNotification(
                NotificationEntity(
                    kind = NotificationKind.CUSTOMER_DEBT.name,
                    title = "Debt: ${customer.fullName}",
                    message = "+${amountDzd.toInt()} DZD${if (cleanNote.isNotEmpty()) " ($cleanNote)" else ""} · Balance: ${newBalance.toInt()} DZD",
                    relatedEntityId = customerId
                )
            )
            logAudit(actor.user, "DEBT_ADD", "CUSTOMER", customerId, "${customer.fullName} +$amountDzd DZD ($cleanNote)")
        }
    }

    suspend fun recordCustomerDebtPayment(
        actor: AuthSession,
        customerId: Long,
        amountDzd: Double,
        paymentMethod: PaymentMethod,
        note: String
    ) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_CUSTOMERS)
        require(amountDzd > 0.0) { "Amount must be positive" }
        db.withTransaction {
            val customer = customerDao.getCustomerById(customerId) ?: error("Customer not found")
            check(amountDzd <= customer.debtBalanceDzd + 0.01) { "OVERPAY" }
            val applied = amountDzd.coerceAtMost(customer.debtBalanceDzd)
            val cleanNote = note.trim().ifEmpty { "Debt repayment" }

            customerDao.insertDebt(
                CustomerDebtEntity(
                    customerId = customerId,
                    customerNameSnapshot = customer.fullName,
                    entryType = "PAYMENT",
                    amountDzd = applied,
                    paymentMethod = paymentMethod.name,
                    note = cleanNote,
                    createdByUserId = actor.user.id
                )
            )
            customerDao.updateDebtBalance(customerId, -applied)

            val receipt = "CA-D-${System.currentTimeMillis().toString().takeLast(7)}"
            val txId = financeDao.insertTransaction(
                TransactionEntity(
                    receiptNumber = receipt,
                    transactionType = "DEBT_PAYMENT",
                    paymentMethod = paymentMethod.name,
                    customerId = customerId,
                    sessionId = null,
                    userId = actor.user.id,
                    subtotalDzd = applied,
                    totalDzd = applied,
                    cashReceivedDzd = applied,
                    notes = "${customer.fullName} · $cleanNote"
                )
            )
            financeDao.insertTransactionItem(
                TransactionItemEntity(
                    transactionId = txId,
                    productId = null,
                    itemName = "Debt repayment (${customer.fullName})",
                    quantity = 1,
                    unitPriceDzd = applied,
                    totalDzd = applied
                )
            )
            if (paymentMethod == PaymentMethod.CASH) {
                financeDao.getOpenRegister()?.let { reg ->
                    financeDao.insertCashMovement(
                        CashMovementEntity(
                            registerId = reg.id,
                            movementType = CashMovementType.DEBT_PAYMENT.name,
                            amountDzd = applied,
                            description = "$receipt · ${customer.fullName}",
                            referenceId = txId,
                            userId = actor.user.id
                        )
                    )
                }
            }
            val remaining = (customer.debtBalanceDzd - applied).coerceAtLeast(0.0)
            opsDao.insertNotification(
                NotificationEntity(
                    kind = NotificationKind.CUSTOMER_DEBT.name,
                    title = "Debt paid: ${customer.fullName}",
                    message = "-${applied.toInt()} DZD · Remaining: ${remaining.toInt()} DZD",
                    relatedEntityId = customerId
                )
            )
            logAudit(actor.user, "DEBT_PAYMENT", "CUSTOMER", customerId, "${customer.fullName} -$applied DZD (${paymentMethod.name})")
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
                CashMovementType.DEPOSIT, CashMovementType.OPENING, CashMovementType.SALE, CashMovementType.SESSION_PAYMENT, CashMovementType.DEBT_PAYMENT -> amountDzd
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

    suspend fun deleteEmployee(actor: AuthSession, userId: Long) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.MANAGE_EMPLOYEES)
        db.withTransaction {
            val target = authDao.getUserById(userId) ?: return@withTransaction
            val targetRole = authDao.getRoleById(target.roleId)
            check(targetRole?.code != RoleCode.OWNER.name) { "Cannot delete Owner account" }
            check(target.id != actor.user.id) { "Cannot delete active signed-in account" }

            // Reassign RESTRICT foreign keys to an Owner account so sales & session history stay intact
            val ownerRole = authDao.getRoleByCode(RoleCode.OWNER.name)
            val fallbackOwnerId = authDao.getUsersOnce()
                .firstOrNull { it.roleId == ownerRole?.id && it.id != userId }?.id
                ?: actor.user.id

            val sqlDb = db.openHelper.writableDatabase
            sqlDb.execSQL("UPDATE sessions SET startedByUserId = ? WHERE startedByUserId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE sessions SET closedByUserId = ? WHERE closedByUserId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE transactions SET userId = ? WHERE userId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE expenses SET createdByUserId = ? WHERE createdByUserId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE cash_registers SET openedByUserId = ? WHERE openedByUserId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE cash_registers SET closedByUserId = NULL WHERE closedByUserId = ?", arrayOf(userId))
            sqlDb.execSQL("UPDATE cash_movements SET userId = ? WHERE userId = ?", arrayOf(fallbackOwnerId, userId))
            sqlDb.execSQL("UPDATE session_events SET userId = NULL WHERE userId = ?", arrayOf(userId))
            sqlDb.execSQL("UPDATE reservations SET createdByUserId = NULL WHERE createdByUserId = ?", arrayOf(userId))
            sqlDb.execSQL("UPDATE inventory_movements SET userId = NULL WHERE userId = ?", arrayOf(userId))
            sqlDb.execSQL("UPDATE maintenance_records SET reportedByUserId = NULL WHERE reportedByUserId = ?", arrayOf(userId))

            authDao.deleteUserById(userId)
            logAudit(actor.user, "EMPLOYEE_DELETE", "USER", userId, "Deleted employee ${target.fullName}")
        }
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

    // --- Full Factory Reset (preserves roles, permissions & Owner account only) ---
    suspend fun wipeAllData(actor: AuthSession) {
        PermissionGuard.requirePermission(actor.permissions, actor.role.code, PermissionCode.BACKUP_RESTORE)
        db.withTransaction {
            val sqlDb = db.openHelper.writableDatabase
            listOf(
                "transaction_items", "transactions", "session_orders", "session_events", "sessions",
                "reservations", "inventory_movements", "products", "suppliers",
                "categories", "cash_movements", "cash_registers", "expenses",
                "maintenance_records", "notifications", "audit_logs",
                "customer_debts", "devices", "zones", "customers"
            ).forEach { table -> sqlDb.execSQL("DELETE FROM $table") }
            // Delete all employees except Owner account(s)
            authDao.deleteNonOwnerUsers()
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
