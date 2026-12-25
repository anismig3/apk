package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthDao {
    @Query("SELECT * FROM roles ORDER BY id ASC")
    fun observeRoles(): Flow<List<RoleEntity>>

    @Query("SELECT * FROM roles ORDER BY id ASC")
    suspend fun getRolesOnce(): List<RoleEntity>

    @Query("SELECT * FROM roles WHERE code = :code LIMIT 1")
    suspend fun getRoleByCode(code: String): RoleEntity?

    @Query("SELECT * FROM roles WHERE id = :id LIMIT 1")
    suspend fun getRoleById(id: Long): RoleEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRole(role: RoleEntity): Long

    @Query("SELECT * FROM permissions ORDER BY id ASC")
    fun observePermissions(): Flow<List<PermissionEntity>>

    @Query("SELECT * FROM permissions WHERE code = :code LIMIT 1")
    suspend fun getPermissionByCode(code: String): PermissionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPermission(permission: PermissionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRolePermission(ref: RolePermissionCrossRef)

    @Query(
        """
        SELECT p.code FROM permissions p
        INNER JOIN role_permissions rp ON rp.permissionId = p.id
        WHERE rp.roleId = :roleId
        """
    )
    suspend fun getPermissionCodesForRole(roleId: Long): List<String>

    @Query("SELECT * FROM role_permissions")
    fun observeRolePermissionRefs(): Flow<List<RolePermissionCrossRef>>

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY id ASC")
    suspend fun getUsersOnce(): List<UserEntity>

    @Query("SELECT * FROM users WHERE username = :username COLLATE NOCASE LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET lastLoginAt = :time WHERE id = :id")
    suspend fun updateLastLogin(id: Long, time: Long)

    @Query("SELECT COUNT(*) FROM roles")
    suspend fun countRoles(): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: Long)

    @Query("DELETE FROM users WHERE roleId NOT IN (SELECT id FROM roles WHERE code = 'OWNER')")
    suspend fun deleteNonOwnerUsers()
}

@Dao
interface DeviceDao {
    @Query("SELECT * FROM zones ORDER BY id ASC")
    fun observeZones(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones ORDER BY id ASC")
    suspend fun getZonesOnce(): List<ZoneEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertZone(zone: ZoneEntity): Long

    @Update
    suspend fun updateZone(zone: ZoneEntity)

    @Query("SELECT * FROM devices ORDER BY code ASC")
    fun observeDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices ORDER BY code ASC")
    suspend fun getDevicesOnce(): List<DeviceEntity>

    @Query("SELECT * FROM devices WHERE id = :id LIMIT 1")
    suspend fun getDeviceById(id: Long): DeviceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDevice(device: DeviceEntity): Long

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Query("UPDATE devices SET status = :status WHERE id = :id")
    suspend fun updateDeviceStatus(id: Long, status: String)

    @Query("SELECT * FROM zones WHERE name = :name LIMIT 1")
    suspend fun getZoneByName(name: String): ZoneEntity?

    @Query("SELECT * FROM devices WHERE code = :code LIMIT 1")
    suspend fun getDeviceByCode(code: String): DeviceEntity?
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY fullName ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY fullName ASC")
    suspend fun getCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query(
        """
        UPDATE customers
        SET totalSpendingDzd = totalSpendingDzd + :amountDelta,
            totalSessions = totalSessions + :sessionsDelta,
            loyaltyPoints = loyaltyPoints + :pointsDelta
        WHERE id = :customerId
        """
    )
    suspend fun addStats(customerId: Long, amountDelta: Double, sessionsDelta: Int, pointsDelta: Int)

    @Query(
        """
        UPDATE customers
        SET debtBalanceDzd = MAX(0.0, debtBalanceDzd + :debtDelta)
        WHERE id = :customerId
        """
    )
    suspend fun updateDebtBalance(customerId: Long, debtDelta: Double)

    @Query("SELECT * FROM customer_debts ORDER BY createdAt DESC")
    fun observeAllDebts(): Flow<List<CustomerDebtEntity>>

    @Query("SELECT * FROM customer_debts ORDER BY createdAt ASC")
    suspend fun getDebtsOnce(): List<CustomerDebtEntity>

    @Insert
    suspend fun insertDebt(entry: CustomerDebtEntity): Long
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY startedAtMs DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY startedAtMs DESC")
    suspend fun getSessionsOnce(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE status IN ('ACTIVE', 'PAUSED') ORDER BY startedAtMs ASC")
    fun observeOpenSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE status IN ('ACTIVE', 'PAUSED') AND deviceId = :deviceId LIMIT 1")
    suspend fun getOpenSessionForDevice(deviceId: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): SessionEntity?

    @Query("SELECT * FROM sessions WHERE operationToken = :token LIMIT 1")
    suspend fun findByOperationToken(token: String): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: SessionEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT * FROM session_events ORDER BY createdAt DESC LIMIT 200")
    fun observeSessionEvents(): Flow<List<SessionEventEntity>>

    @Query("SELECT * FROM session_events ORDER BY createdAt ASC")
    suspend fun getAllSessionEventsOnce(): List<SessionEventEntity>

    @Query("SELECT * FROM session_events WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getEventsForSession(sessionId: Long): List<SessionEventEntity>

    @Insert
    suspend fun insertSessionEvent(event: SessionEventEntity): Long

    @Query("SELECT * FROM session_orders ORDER BY createdAt DESC")
    fun observeAllSessionOrders(): Flow<List<SessionOrderEntity>>

    @Query("SELECT * FROM session_orders ORDER BY createdAt ASC")
    suspend fun getAllOrdersOnce(): List<SessionOrderEntity>

    @Query("SELECT * FROM session_orders WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getOrdersForSession(sessionId: Long): List<SessionOrderEntity>

    @Query("SELECT * FROM session_orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): SessionOrderEntity?

    @Insert
    suspend fun insertSessionOrder(order: SessionOrderEntity): Long

    @Query("DELETE FROM session_orders WHERE id = :id")
    suspend fun deleteSessionOrderById(id: Long)
}

@Dao
interface ReservationDao {
    @Query("SELECT * FROM reservations ORDER BY startAtMs ASC")
    fun observeReservations(): Flow<List<ReservationEntity>>

    @Query("SELECT * FROM reservations ORDER BY startAtMs ASC")
    suspend fun getReservationsOnce(): List<ReservationEntity>

    @Query("SELECT * FROM reservations WHERE id = :id LIMIT 1")
    suspend fun getReservationById(id: Long): ReservationEntity?

    @Query(
        """
        SELECT COUNT(*) FROM reservations
        WHERE deviceId = :deviceId
          AND status IN ('PENDING', 'CONFIRMED')
          AND id != :excludeId
          AND startAtMs < :endAtMs
          AND endAtMs > :startAtMs
        """
    )
    suspend fun countOverlapping(deviceId: Long, startAtMs: Long, endAtMs: Long, excludeId: Long = -1L): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReservation(reservation: ReservationEntity): Long

    @Update
    suspend fun updateReservation(reservation: ReservationEntity)
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    suspend fun getSuppliersOnce(): List<SupplierEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode COLLATE NOCASE AND active = 1 LIMIT 1")
    suspend fun findProductByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("SELECT * FROM inventory_movements ORDER BY createdAt DESC LIMIT 200")
    fun observeMovements(): Flow<List<InventoryMovementEntity>>

    @Query("SELECT * FROM inventory_movements ORDER BY createdAt ASC")
    suspend fun getAllMovementsOnce(): List<InventoryMovementEntity>

    @Insert
    suspend fun insertMovement(movement: InventoryMovementEntity): Long
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    suspend fun getTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE receiptNumber = :receipt LIMIT 1")
    suspend fun findByReceipt(receipt: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE operationToken = :token AND operationToken != '' LIMIT 1")
    suspend fun findByOperationToken(token: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Query("SELECT * FROM transaction_items ORDER BY id DESC")
    fun observeTransactionItems(): Flow<List<TransactionItemEntity>>

    @Query("SELECT * FROM transaction_items ORDER BY id ASC")
    suspend fun getAllTransactionItemsOnce(): List<TransactionItemEntity>

    @Query("SELECT * FROM cash_registers ORDER BY openedAt DESC")
    suspend fun getCashRegistersOnce(): List<CashRegisterEntity>

    @Query("SELECT * FROM cash_movements ORDER BY createdAt ASC")
    suspend fun getCashMovementsOnce(): List<CashMovementEntity>

    @Query("SELECT * FROM transaction_items WHERE transactionId = :txId")
    suspend fun getItemsForTransaction(txId: Long): List<TransactionItemEntity>

    @Insert
    suspend fun insertTransactionItem(item: TransactionItemEntity): Long

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("SELECT * FROM cash_registers ORDER BY openedAt DESC")
    fun observeCashRegisters(): Flow<List<CashRegisterEntity>>

    @Query("SELECT * FROM cash_registers WHERE status = 'OPEN' ORDER BY openedAt DESC LIMIT 1")
    suspend fun getOpenRegister(): CashRegisterEntity?

    @Query("SELECT * FROM cash_registers WHERE id = :id LIMIT 1")
    suspend fun getRegisterById(id: Long): CashRegisterEntity?

    @Insert
    suspend fun insertCashRegister(register: CashRegisterEntity): Long

    @Update
    suspend fun updateCashRegister(register: CashRegisterEntity)

    @Query("SELECT * FROM cash_movements ORDER BY createdAt DESC")
    fun observeCashMovements(): Flow<List<CashMovementEntity>>

    @Query("SELECT COALESCE(SUM(amountDzd), 0.0) FROM cash_movements WHERE registerId = :registerId")
    suspend fun sumMovementsForRegister(registerId: Long): Double

    @Insert
    suspend fun insertCashMovement(movement: CashMovementEntity): Long
}

@Dao
interface OpsDao {
    @Query("SELECT * FROM maintenance_records ORDER BY createdAt DESC")
    fun observeMaintenanceRecords(): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records ORDER BY createdAt ASC")
    suspend fun getMaintenanceOnce(): List<MaintenanceRecordEntity>

    @Query("SELECT * FROM maintenance_records WHERE id = :id LIMIT 1")
    suspend fun getMaintenanceById(id: Long): MaintenanceRecordEntity?

    @Insert
    suspend fun insertMaintenance(record: MaintenanceRecordEntity): Long

    @Update
    suspend fun updateMaintenance(record: MaintenanceRecordEntity)

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 150")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY createdAt ASC")
    suspend fun getNotificationsOnce(): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadNotificationCount(): Flow<Int>

    @Insert
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("SELECT * FROM settings")
    fun observeSettings(): Flow<List<SettingEntity>>

    @Query("SELECT * FROM settings WHERE key = :key LIMIT 1")
    suspend fun getSetting(key: String): SettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: SettingEntity)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 300")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity): Long
}
