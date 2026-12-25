package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.model.CashMovementType
import com.example.core.model.DeviceStatus
import com.example.core.model.DeviceType
import com.example.core.model.NotificationKind
import com.example.core.model.PaymentMethod
import com.example.core.model.PermissionCode
import com.example.core.model.RoleCode
import com.example.core.model.SessionStatus
import com.example.core.model.SessionType
import com.example.core.security.PasswordHasher
import com.example.core.security.PermissionGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        RoleEntity::class,
        PermissionEntity::class,
        RolePermissionCrossRef::class,
        UserEntity::class,
        ZoneEntity::class,
        DeviceEntity::class,
        CustomerEntity::class,
        CustomerDebtEntity::class,
        SessionEntity::class,
        SessionEventEntity::class,
        SessionOrderEntity::class,
        ReservationEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        CategoryEntity::class,
        SupplierEntity::class,
        ProductEntity::class,
        InventoryMovementEntity::class,
        ExpenseEntity::class,
        CashRegisterEntity::class,
        CashMovementEntity::class,
        MaintenanceRecordEntity::class,
        NotificationEntity::class,
        SettingEntity::class,
        AuditLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class CyberArenaDatabase : RoomDatabase() {
    abstract fun authDao(): AuthDao
    abstract fun deviceDao(): DeviceDao
    abstract fun customerDao(): CustomerDao
    abstract fun sessionDao(): SessionDao
    abstract fun reservationDao(): ReservationDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun financeDao(): FinanceDao
    abstract fun opsDao(): OpsDao

    companion object {
        const val DB_NAME = "cyber_arena_mobile.db"

        @Volatile
        private var INSTANCE: CyberArenaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN operationToken TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN status TEXT NOT NULL DEFAULT 'COMPLETED'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN cancelReason TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN debtBalanceDzd REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS customer_debts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        customerId INTEGER NOT NULL,
                        customerNameSnapshot TEXT NOT NULL,
                        entryType TEXT NOT NULL,
                        amountDzd REAL NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdByUserId INTEGER,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(customerId) REFERENCES customers(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_customer_debts_customerId ON customer_debts(customerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_customer_debts_createdAt ON customer_debts(createdAt)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sessions ADD COLUMN carriedCostDzd REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE sessions ADD COLUMN carriedMinutes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sessions ADD COLUMN transferCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS session_orders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        productId INTEGER,
                        itemName TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPriceDzd REAL NOT NULL,
                        totalDzd REAL NOT NULL,
                        addedByUserId INTEGER,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES sessions(id) ON DELETE CASCADE,
                        FOREIGN KEY(productId) REFERENCES products(id) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_session_orders_sessionId ON session_orders(sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_session_orders_productId ON session_orders(productId)")
            }
        }

        fun getInstance(context: Context): CyberArenaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CyberArenaDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun buildInMemory(context: Context): CyberArenaDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                CyberArenaDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}

/**
 * Idempotent database initializer ensuring RBAC roles, permissions, default accounts,
 * zones, starter stations, inventory items, and an open register exist on first launch.
 */
object DatabaseSeeder {
    suspend fun ensureSeeded(db: CyberArenaDatabase) = withContext(Dispatchers.IO) {
        val authDao = db.authDao()
        if (authDao.countRoles() > 0 && authDao.countUsers() > 0) return@withContext

        // 1. Permissions
        val permIds = mutableMapOf<PermissionCode, Long>()
        PermissionCode.entries.forEach { perm ->
            val existing = authDao.getPermissionByCode(perm.name)
            val id = existing?.id ?: authDao.insertPermission(
                PermissionEntity(code = perm.name, description = perm.name.replace('_', ' '))
            )
            permIds[perm] = id
        }

        // 2. Roles + RolePermissions
        val roleIds = mutableMapOf<RoleCode, Long>()
        RoleCode.entries.forEach { role ->
            val existing = authDao.getRoleByCode(role.name)
            val roleId = existing?.id ?: authDao.insertRole(
                RoleEntity(
                    code = role.name,
                    name = role.name.lowercase().replaceFirstChar { it.uppercase() },
                    description = "${role.name} access level"
                )
            )
            roleIds[role] = roleId
            PermissionGuard.defaultPermissionsForRole(role).forEach { perm ->
                permIds[perm]?.let { permId ->
                    authDao.insertRolePermission(RolePermissionCrossRef(roleId, permId))
                }
            }
        }

        // 3. Default Users (salted hashed passwords & PINs)
        val ownerId = authDao.findByUsername("owner")?.id ?: authDao.insertUser(
            UserEntity(
                username = "owner",
                fullName = "Karim Benali",
                passwordHash = PasswordHasher.hashSecret("admin123"),
                pinHash = PasswordHasher.hashSecret("1111"),
                roleId = roleIds.getValue(RoleCode.OWNER)
            )
        )
        val managerId = authDao.findByUsername("manager")?.id ?: authDao.insertUser(
            UserEntity(
                username = "manager",
                fullName = "Amine Meziane",
                passwordHash = PasswordHasher.hashSecret("mgr123"),
                pinHash = PasswordHasher.hashSecret("4444"),
                roleId = roleIds.getValue(RoleCode.MANAGER)
            )
        )
        val cashierId = authDao.findByUsername("cashier")?.id ?: authDao.insertUser(
            UserEntity(
                username = "cashier",
                fullName = "Yacine Haddad",
                passwordHash = PasswordHasher.hashSecret("cash123"),
                pinHash = PasswordHasher.hashSecret("2222"),
                roleId = roleIds.getValue(RoleCode.CASHIER)
            )
        )
        authDao.findByUsername("tech")?.id ?: authDao.insertUser(
            UserEntity(
                username = "tech",
                fullName = "Sofiane Kaci",
                passwordHash = PasswordHasher.hashSecret("tech123"),
                pinHash = PasswordHasher.hashSecret("3333"),
                roleId = roleIds.getValue(RoleCode.TECHNICIAN)
            )
        )

        val opsDaoPre = db.opsDao()
        val wasInitializedOnce = opsDaoPre.getSetting("initialized_once")?.value == "true"
        val deviceDao = db.deviceDao()

        if (wasInitializedOnce) {
            return@withContext
        }

        if (deviceDao.getZonesOnce().isNotEmpty()) {
            // Existing populated DB created before Billiards update: add Billiards hall & tables once
            val blZone = deviceDao.getZoneByName("Billiards Hall")?.id ?: deviceDao.insertZone(
                ZoneEntity(name = "Billiards Hall", description = "Pool & Snooker Tables", defaultHourlyRateDzd = 500.0)
            )
            if (deviceDao.getDeviceByCode("BL-01") == null) {
                deviceDao.insertDevice(DeviceEntity(code = "BL-01", name = "Billiard Table 01", type = DeviceType.BILLIARD.name, status = DeviceStatus.AVAILABLE.name, zoneId = blZone, hourlyRateDzd = 500.0, specs = "8-ft Tournament Table · Aramith Balls"))
            }
            if (deviceDao.getDeviceByCode("BL-02") == null) {
                deviceDao.insertDevice(DeviceEntity(code = "BL-02", name = "Billiard Table 02", type = DeviceType.BILLIARD.name, status = DeviceStatus.AVAILABLE.name, zoneId = blZone, hourlyRateDzd = 500.0, specs = "9-ft Pro Table · Simonis Cloth"))
            }
            opsDaoPre.upsertSetting(SettingEntity("initialized_once", "true"))
            return@withContext
        }

        // 4. Zones
        val zoneStd = deviceDao.insertZone(
            ZoneEntity(name = "Standard PC", description = "RTX 4060 · 165Hz", defaultHourlyRateDzd = 200.0)
        )
        val zoneVip = deviceDao.insertZone(
            ZoneEntity(name = "VIP Esports", description = "RTX 4080 · 240Hz", defaultHourlyRateDzd = 350.0)
        )
        val zonePs = deviceDao.insertZone(
            ZoneEntity(name = "PlayStation Lounge", description = "PS5 · 4K 120Hz", defaultHourlyRateDzd = 400.0)
        )
        val zoneBl = deviceDao.insertZone(
            ZoneEntity(name = "Billiards Hall", description = "Pool & Snooker Tables", defaultHourlyRateDzd = 500.0)
        )

        // 5. Devices
        val pc01 = deviceDao.insertDevice(DeviceEntity(code = "PC-01", name = "Arena PC 01", type = DeviceType.PC.name, status = DeviceStatus.OCCUPIED.name, zoneId = zoneStd, hourlyRateDzd = 200.0, specs = "i5-13600K · RTX 4060 · 16GB"))
        deviceDao.insertDevice(DeviceEntity(code = "PC-02", name = "Arena PC 02", type = DeviceType.PC.name, status = DeviceStatus.AVAILABLE.name, zoneId = zoneStd, hourlyRateDzd = 200.0, specs = "i5-13600K · RTX 4060 · 16GB"))
        deviceDao.insertDevice(DeviceEntity(code = "PC-03", name = "Arena PC 03", type = DeviceType.PC.name, status = DeviceStatus.AVAILABLE.name, zoneId = zoneStd, hourlyRateDzd = 200.0, specs = "i5-13600K · RTX 4060 · 16GB"))
        val pc04 = deviceDao.insertDevice(DeviceEntity(code = "PC-04", name = "Arena PC 04", type = DeviceType.PC.name, status = DeviceStatus.OCCUPIED.name, zoneId = zoneStd, hourlyRateDzd = 200.0, specs = "i5-13600K · RTX 4060 · 16GB"))
        val pc05 = deviceDao.insertDevice(DeviceEntity(code = "PC-05", name = "Arena PC 05", type = DeviceType.PC.name, status = DeviceStatus.MAINTENANCE.name, zoneId = zoneStd, hourlyRateDzd = 200.0, specs = "i5-13600K · RTX 4060 · 16GB"))
        val vip01 = deviceDao.insertDevice(DeviceEntity(code = "VIP-01", name = "Pro Rig 01", type = DeviceType.PC.name, status = DeviceStatus.OCCUPIED.name, zoneId = zoneVip, hourlyRateDzd = 350.0, specs = "i7-14700K · RTX 4080 · 32GB"))
        val vip02 = deviceDao.insertDevice(DeviceEntity(code = "VIP-02", name = "Pro Rig 02", type = DeviceType.PC.name, status = DeviceStatus.RESERVED.name, zoneId = zoneVip, hourlyRateDzd = 350.0, specs = "i7-14700K · RTX 4080 · 32GB"))
        val ps01 = deviceDao.insertDevice(DeviceEntity(code = "PS5-01", name = "PS5 Suite 01", type = DeviceType.PS5.name, status = DeviceStatus.OCCUPIED.name, zoneId = zonePs, hourlyRateDzd = 400.0, specs = "PS5 Slim · DualSense x2 · OLED 55\""))
        deviceDao.insertDevice(DeviceEntity(code = "PS5-02", name = "PS5 Suite 02", type = DeviceType.PS5.name, status = DeviceStatus.AVAILABLE.name, zoneId = zonePs, hourlyRateDzd = 400.0, specs = "PS5 Slim · DualSense x4 · 4K 65\""))
        deviceDao.insertDevice(DeviceEntity(code = "PS4-01", name = "PS4 Booth 01", type = DeviceType.PS4.name, status = DeviceStatus.AVAILABLE.name, zoneId = zonePs, hourlyRateDzd = 250.0, specs = "PS4 Pro · DualShock x2"))
        deviceDao.insertDevice(DeviceEntity(code = "BL-01", name = "Billiard Table 01", type = DeviceType.BILLIARD.name, status = DeviceStatus.AVAILABLE.name, zoneId = zoneBl, hourlyRateDzd = 500.0, specs = "8-ft Tournament Table · Aramith Balls"))
        deviceDao.insertDevice(DeviceEntity(code = "BL-02", name = "Billiard Table 02", type = DeviceType.BILLIARD.name, status = DeviceStatus.AVAILABLE.name, zoneId = zoneBl, hourlyRateDzd = 500.0, specs = "9-ft Pro Table · Simonis Cloth"))

        // 6. Customers
        val customerDao = db.customerDao()
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 24 * hour

        val c1 = customerDao.insertCustomer(CustomerEntity(customerCode = "CUS-1001", fullName = "Mehdi Rahmani", phone = "0550 12 34 56", totalSpendingDzd = 6400.0, totalSessions = 14, loyaltyPoints = 640, registeredAt = now - 40 * day))
        val c2 = customerDao.insertCustomer(CustomerEntity(customerCode = "CUS-1002", fullName = "Lina Boudiaf", phone = "0661 88 92 10", totalSpendingDzd = 4850.0, totalSessions = 9, loyaltyPoints = 485, registeredAt = now - 28 * day))
        val c3 = customerDao.insertCustomer(CustomerEntity(customerCode = "CUS-1003", fullName = "Walid Chergui", phone = "0770 45 21 09", totalSpendingDzd = 9100.0, totalSessions = 22, loyaltyPoints = 910, registeredAt = now - 60 * day))
        val c4 = customerDao.insertCustomer(CustomerEntity(customerCode = "CUS-1004", fullName = "Nadir Mansouri", phone = "0558 30 77 41", totalSpendingDzd = 2300.0, totalSessions = 5, loyaltyPoints = 230, registeredAt = now - 12 * day))

        // 7. Categories, Suppliers & Products
        val invDao = db.inventoryDao()
        val catDrinks = invDao.insertCategory(CategoryEntity(name = "Drinks", iconKey = "local_cafe"))
        val catSnacks = invDao.insertCategory(CategoryEntity(name = "Snacks", iconKey = "fastfood"))
        val catGear = invDao.insertCategory(CategoryEntity(name = "Accessories", iconKey = "headset_mic"))

        val sup1 = invDao.insertSupplier(SupplierEntity(name = "Algiers Beverage Co.", phone = "021 65 40 12", notes = "Weekly delivery"))
        val sup2 = invDao.insertSupplier(SupplierEntity(name = "DZ Gaming Gear", phone = "0552 99 10 20", notes = "Peripherals & cables"))

        val pRedbull = invDao.insertProduct(ProductEntity(name = "Energy Drink 250ml", barcode = "6130001000014", categoryId = catDrinks, supplierId = sup1, purchasePriceDzd = 180.0, sellingPriceDzd = 300.0, quantity = 24, minStock = 8))
        val pCola = invDao.insertProduct(ProductEntity(name = "Cola Can 330ml", barcode = "6130001000021", categoryId = catDrinks, supplierId = sup1, purchasePriceDzd = 60.0, sellingPriceDzd = 120.0, quantity = 40, minStock = 10))
        val pWater = invDao.insertProduct(ProductEntity(name = "Mineral Water 0.5L", barcode = "6130001000038", categoryId = catDrinks, supplierId = sup1, purchasePriceDzd = 25.0, sellingPriceDzd = 60.0, quantity = 4, minStock = 12))
        val pCoffee = invDao.insertProduct(ProductEntity(name = "Espresso Shot", barcode = "6130001000045", categoryId = catDrinks, supplierId = sup1, purchasePriceDzd = 35.0, sellingPriceDzd = 100.0, quantity = 50, minStock = 10))
        val pChips = invDao.insertProduct(ProductEntity(name = "Potato Chips 90g", barcode = "6130002000013", categoryId = catSnacks, supplierId = sup1, purchasePriceDzd = 90.0, sellingPriceDzd = 180.0, quantity = 18, minStock = 6))
        val pSandwich = invDao.insertProduct(ProductEntity(name = "Club Sandwich", barcode = "6130002000020", categoryId = catSnacks, supplierId = sup1, purchasePriceDzd = 180.0, sellingPriceDzd = 350.0, quantity = 12, minStock = 5))
        invDao.insertProduct(ProductEntity(name = "Chocolate Bar", barcode = "6130002000037", categoryId = catSnacks, supplierId = sup1, purchasePriceDzd = 70.0, sellingPriceDzd = 150.0, quantity = 3, minStock = 8))
        invDao.insertProduct(ProductEntity(name = "Grip Tape Pack", barcode = "6130003000012", categoryId = catGear, supplierId = sup2, purchasePriceDzd = 250.0, sellingPriceDzd = 500.0, quantity = 9, minStock = 3))

        invDao.insertMovement(InventoryMovementEntity(productId = pRedbull, movementType = "PURCHASE", quantityDelta = 24, unitCostDzd = 180.0, resultingQuantity = 24, note = "Initial stock", userId = ownerId, createdAt = now - 5 * day))
        invDao.insertMovement(InventoryMovementEntity(productId = pWater, movementType = "PURCHASE", quantityDelta = 24, unitCostDzd = 25.0, resultingQuantity = 24, note = "Initial stock", userId = ownerId, createdAt = now - 5 * day))

        // 8. Cash Register (OPEN today)
        val financeDao = db.financeDao()
        val registerId = financeDao.insertCashRegister(
            CashRegisterEntity(
                openingBalanceDzd = 15_000.0,
                expectedClosingDzd = 15_000.0,
                status = "OPEN",
                openedByUserId = ownerId,
                openedAt = now - 6 * hour,
                notes = "Morning shift"
            )
        )
        financeDao.insertCashMovement(
            CashMovementEntity(
                registerId = registerId,
                movementType = CashMovementType.OPENING.name,
                amountDzd = 15_000.0,
                description = "Opening cash drawer",
                userId = ownerId,
                createdAt = now - 6 * hour
            )
        )

        // 9. Active Sessions (persisted timestamps!)
        val sessionDao = db.sessionDao()
        val s1 = sessionDao.insertSession(
            SessionEntity(
                deviceId = pc01,
                customerId = c1,
                customerNameSnapshot = "Mehdi Rahmani",
                sessionType = SessionType.OPEN.name,
                status = SessionStatus.ACTIVE.name,
                hourlyRateDzd = 200.0,
                startedAtMs = now - 48 * 60_000L,
                startedByUserId = cashierId,
                operationToken = "seed-s1"
            )
        )
        sessionDao.insertSessionEvent(SessionEventEntity(sessionId = s1, eventType = "START", details = "Open session on PC-01", userId = cashierId, createdAt = now - 48 * 60_000L))

        val s2 = sessionDao.insertSession(
            SessionEntity(
                deviceId = pc04,
                customerId = null,
                customerNameSnapshot = "Guest",
                sessionType = SessionType.PREPAID.name,
                status = SessionStatus.ACTIVE.name,
                hourlyRateDzd = 200.0,
                startedAtMs = now - 56 * 60_000L,
                plannedDurationMinutes = 60,
                prepaidAmountDzd = 200.0,
                isPaid = true,
                startedByUserId = cashierId,
                operationToken = "seed-s2"
            )
        )
        sessionDao.insertSessionEvent(SessionEventEntity(sessionId = s2, eventType = "START", details = "Prepaid 60 min (200 DZD)", amountDeltaDzd = 200.0, userId = cashierId, createdAt = now - 56 * 60_000L))

        val s3 = sessionDao.insertSession(
            SessionEntity(
                deviceId = vip01,
                customerId = c3,
                customerNameSnapshot = "Walid Chergui",
                sessionType = SessionType.FIXED.name,
                status = SessionStatus.ACTIVE.name,
                hourlyRateDzd = 350.0,
                startedAtMs = now - 35 * 60_000L,
                plannedDurationMinutes = 120,
                prepaidAmountDzd = 700.0,
                isPaid = true,
                startedByUserId = cashierId,
                operationToken = "seed-s3"
            )
        )
        sessionDao.insertSessionEvent(SessionEventEntity(sessionId = s3, eventType = "START", details = "Fixed 120 min (700 DZD)", amountDeltaDzd = 700.0, userId = cashierId, createdAt = now - 35 * 60_000L))

        val s4 = sessionDao.insertSession(
            SessionEntity(
                deviceId = ps01,
                customerId = c2,
                customerNameSnapshot = "Lina Boudiaf",
                sessionType = SessionType.OPEN.name,
                status = SessionStatus.ACTIVE.name,
                hourlyRateDzd = 400.0,
                startedAtMs = now - 22 * 60_000L,
                startedByUserId = cashierId,
                operationToken = "seed-s4"
            )
        )
        sessionDao.insertSessionEvent(SessionEventEntity(sessionId = s4, eventType = "START", details = "Open PS5 session", userId = cashierId, createdAt = now - 22 * 60_000L))

        // Historical completed sessions & transactions across the last 7 days for real analytics
        val historyOffsets = listOf(6 to 11200.0, 5 to 9400.0, 4 to 13800.0, 3 to 15600.0, 2 to 18200.0, 1 to 16400.0, 0 to 8900.0)
        historyOffsets.forEachIndexed { idx, (daysAgo, dayTotal) ->
            val ts = now - daysAgo * day - (2 + (idx % 3)) * hour
            val sessionAmt = (dayTotal * 0.65).toInt().toDouble()
            val posAmt = dayTotal - sessionAmt
            val histSession = sessionDao.insertSession(
                SessionEntity(
                    deviceId = if (idx % 2 == 0) vip01 else ps01,
                    customerId = listOf(c1, c2, c3, c4)[idx % 4],
                    customerNameSnapshot = listOf("Mehdi Rahmani", "Lina Boudiaf", "Walid Chergui", "Nadir Mansouri")[idx % 4],
                    sessionType = SessionType.OPEN.name,
                    status = SessionStatus.COMPLETED.name,
                    hourlyRateDzd = if (idx % 2 == 0) 350.0 else 400.0,
                    startedAtMs = ts - 2 * hour,
                    endedAtMs = ts,
                    billedAmountDzd = sessionAmt,
                    isPaid = true,
                    startedByUserId = cashierId,
                    closedByUserId = cashierId,
                    operationToken = "seed-hist-$idx"
                )
            )
            val txS = financeDao.insertTransaction(
                TransactionEntity(
                    receiptNumber = "CA-S-${1000 + idx}",
                    transactionType = "SESSION_PAYMENT",
                    paymentMethod = PaymentMethod.CASH.name,
                    customerId = listOf(c1, c2, c3, c4)[idx % 4],
                    sessionId = histSession,
                    userId = cashierId,
                    subtotalDzd = sessionAmt,
                    totalDzd = sessionAmt,
                    cashReceivedDzd = sessionAmt,
                    createdAt = ts
                )
            )
            financeDao.insertTransactionItem(TransactionItemEntity(transactionId = txS, productId = null, itemName = "Gaming Session", quantity = 1, unitPriceDzd = sessionAmt, totalDzd = sessionAmt))

            val txP = financeDao.insertTransaction(
                TransactionEntity(
                    receiptNumber = "CA-P-${2000 + idx}",
                    transactionType = "POS_SALE",
                    paymentMethod = if (idx % 3 == 0) PaymentMethod.CARD_ELECTRONIC.name else PaymentMethod.CASH.name,
                    customerId = null,
                    sessionId = null,
                    userId = cashierId,
                    subtotalDzd = posAmt,
                    totalDzd = posAmt,
                    cashReceivedDzd = posAmt,
                    createdAt = ts + 15 * 60_000L
                )
            )
            financeDao.insertTransactionItem(TransactionItemEntity(transactionId = txP, productId = pRedbull, itemName = "Snacks & Drinks Bundle", quantity = 1, unitPriceDzd = posAmt, totalDzd = posAmt))

            if (daysAgo == 0) {
                financeDao.insertCashMovement(CashMovementEntity(registerId = registerId, movementType = CashMovementType.SESSION_PAYMENT.name, amountDzd = sessionAmt, description = "Receipt CA-S-${1000 + idx}", referenceId = txS, userId = cashierId, createdAt = ts))
                financeDao.insertCashMovement(CashMovementEntity(registerId = registerId, movementType = CashMovementType.SALE.name, amountDzd = posAmt, description = "Receipt CA-P-${2000 + idx}", referenceId = txP, userId = cashierId, createdAt = ts + 15 * 60_000L))
            }
        }

        // Expenses
        financeDao.insertExpense(ExpenseEntity(category = "Utilities", description = "Fiber internet bill", amountDzd = 2400.0, createdByUserId = ownerId, createdAt = now - 2 * hour))
        financeDao.insertExpense(ExpenseEntity(category = "Supplies", description = "Cleaning & wipes", amountDzd = 850.0, createdByUserId = managerId, createdAt = now - 2 * day))
        financeDao.insertCashMovement(CashMovementEntity(registerId = registerId, movementType = CashMovementType.EXPENSE.name, amountDzd = -2400.0, description = "Fiber internet bill", userId = ownerId, createdAt = now - 2 * hour))

        // 10. Upcoming Reservation
        db.reservationDao().insertReservation(
            ReservationEntity(
                deviceId = vip02,
                customerId = c4,
                customerNameSnapshot = "Nadir Mansouri",
                phone = "0558 30 77 41",
                startAtMs = now + 45 * 60_000L,
                durationMinutes = 120,
                endAtMs = now + 165 * 60_000L,
                status = "CONFIRMED",
                notes = "Valorant ranked lobby",
                createdByUserId = cashierId
            )
        )

        // 11. Maintenance Record
        val opsDao = db.opsDao()
        opsDao.insertMaintenance(
            MaintenanceRecordEntity(
                deviceId = pc05,
                title = "GPU thermal paste replacement",
                description = "Temps hit 88°C under load; repaste and clean dust filters.",
                costDzd = 1500.0,
                status = "IN_PROGRESS",
                reportedByUserId = cashierId
            )
        )

        // 12. Notifications
        opsDao.insertNotification(NotificationEntity(kind = NotificationKind.SESSION_EXPIRING.name, title = "Prepaid ending soon", message = "PC-04 prepaid session has under 5 minutes remaining.", relatedEntityId = s2))
        opsDao.insertNotification(NotificationEntity(kind = NotificationKind.LOW_STOCK.name, title = "Low inventory alert", message = "Mineral Water 0.5L (4 left) and Chocolate Bar (3 left) are below minimum.", relatedEntityId = pWater))
        opsDao.insertNotification(NotificationEntity(kind = NotificationKind.RESERVATION_UPCOMING.name, title = "Upcoming reservation", message = "VIP-02 reserved for Nadir Mansouri in 45 min."))

        // 13. Settings
        opsDao.upsertSetting(SettingEntity("business_name", "CYBER ARENA ALGIERS"))
        opsDao.upsertSetting(SettingEntity("currency", "DZD"))
        opsDao.upsertSetting(SettingEntity("billing_rounding_min", "5"))
        opsDao.upsertSetting(SettingEntity("minimum_charge_dzd", "50"))
        opsDao.upsertSetting(SettingEntity("desktop_mode", "STANDALONE"))
        opsDao.upsertSetting(SettingEntity("language", "fr"))
        opsDao.upsertSetting(SettingEntity("initialized_once", "true"))

        // 14. Initial Audit Log
        opsDao.insertAuditLog(
            AuditLogEntity(
                userId = ownerId,
                usernameSnapshot = "owner",
                action = "DB_INIT",
                entityType = "SYSTEM",
                details = "Cyber Arena Mobile standalone SQLite database initialized."
            )
        )
    }
}
