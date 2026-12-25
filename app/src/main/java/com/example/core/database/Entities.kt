package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "roles",
    indices = [Index(value = ["code"], unique = true)]
)
data class RoleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val description: String
)

@Entity(
    tableName = "permissions",
    indices = [Index(value = ["code"], unique = true)]
)
data class PermissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val description: String
)

@Entity(
    tableName = "role_permissions",
    primaryKeys = ["roleId", "permissionId"],
    foreignKeys = [
        ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["roleId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PermissionEntity::class, parentColumns = ["id"], childColumns = ["permissionId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("permissionId")]
)
data class RolePermissionCrossRef(
    val roleId: Long,
    val permissionId: Long
)

@Entity(
    tableName = "users",
    foreignKeys = [
        ForeignKey(entity = RoleEntity::class, parentColumns = ["id"], childColumns = ["roleId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["username"], unique = true),
        Index("roleId")
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val fullName: String,
    val passwordHash: String,
    val pinHash: String,
    val roleId: Long,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long? = null
)

@Entity(
    tableName = "zones",
    indices = [Index(value = ["name"], unique = true)]
)
data class ZoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val defaultHourlyRateDzd: Double = 200.0
)

@Entity(
    tableName = "devices",
    foreignKeys = [
        ForeignKey(entity = ZoneEntity::class, parentColumns = ["id"], childColumns = ["zoneId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["code"], unique = true),
        Index("zoneId"),
        Index("status")
    ]
)
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val type: String, // DeviceType name
    val status: String, // DeviceStatus name
    val zoneId: Long,
    val hourlyRateDzd: Double,
    val specs: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["customerCode"], unique = true),
        Index("phone")
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerCode: String,
    val fullName: String,
    val phone: String = "",
    val notes: String = "",
    val totalSpendingDzd: Double = 0.0,
    val totalSessions: Int = 0,
    val loyaltyPoints: Int = 0,
    val debtBalanceDzd: Double = 0.0,
    val registeredAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customer_debts",
    foreignKeys = [
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index("customerId"),
        Index("createdAt")
    ]
)
data class CustomerDebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerNameSnapshot: String,
    val entryType: String, // "DEBT" or "PAYMENT"
    val amountDzd: Double,
    val paymentMethod: String = "", // "", "CASH", "CARD_ELECTRONIC"
    val note: String = "",
    val createdByUserId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(entity = DeviceEntity::class, parentColumns = ["id"], childColumns = ["deviceId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["startedByUserId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index("deviceId"),
        Index("customerId"),
        Index("startedByUserId"),
        Index("status"),
        Index("startedAtMs")
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val customerId: Long?,
    val customerNameSnapshot: String,
    val sessionType: String, // OPEN / PREPAID / FIXED
    val status: String, // ACTIVE / PAUSED / COMPLETED / CANCELLED
    val hourlyRateDzd: Double,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val pausedAtMs: Long? = null,
    val totalPausedMs: Long = 0L,
    val plannedDurationMinutes: Int? = null,
    val prepaidAmountDzd: Double = 0.0,
    val billedAmountDzd: Double = 0.0,
    val isPaid: Boolean = false,
    val startedByUserId: Long,
    val closedByUserId: Long? = null,
    val operationToken: String,
    val carriedCostDzd: Double = 0.0,
    val carriedMinutes: Long = 0L,
    val transferCount: Int = 0
)

@Entity(
    tableName = "session_events",
    foreignKeys = [
        ForeignKey(entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("sessionId"), Index("userId")]
)
data class SessionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val eventType: String, // START, PAUSE, RESUME, EXTEND, END, CANCEL, RECOVER
    val details: String,
    val amountDeltaDzd: Double = 0.0,
    val userId: Long?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "session_orders",
    foreignKeys = [
        ForeignKey(entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("sessionId"), Index("productId")]
)
data class SessionOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val productId: Long?,
    val itemName: String,
    val quantity: Int,
    val unitPriceDzd: Double,
    val totalDzd: Double,
    val addedByUserId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reservations",
    foreignKeys = [
        ForeignKey(entity = DeviceEntity::class, parentColumns = ["id"], childColumns = ["deviceId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("deviceId"), Index("customerId"), Index("createdByUserId"), Index("startAtMs")]
)
data class ReservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val customerId: Long?,
    val customerNameSnapshot: String,
    val phone: String = "",
    val startAtMs: Long,
    val durationMinutes: Int,
    val endAtMs: Long,
    val status: String, // ReservationStatus
    val notes: String = "",
    val createdByUserId: Long?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["receiptNumber"], unique = true),
        Index("customerId"),
        Index("sessionId"),
        Index("userId"),
        Index("createdAt")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String,
    val transactionType: String, // POS_SALE, SESSION_PAYMENT, REFUND
    val paymentMethod: String, // CASH, CARD_ELECTRONIC, SESSION_TAB
    val customerId: Long?,
    val sessionId: Long?,
    val userId: Long,
    val subtotalDzd: Double,
    val discountDzd: Double = 0.0,
    val totalDzd: Double,
    val cashReceivedDzd: Double = 0.0,
    val changeDueDzd: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val operationToken: String = "",
    val status: String = "COMPLETED", // COMPLETED, CANCELLED
    val cancelReason: String = ""
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("transactionId")]
)
data class TransactionItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val productId: Long?,
    val itemName: String,
    val quantity: Int,
    val unitPriceDzd: Double,
    val totalDzd: Double
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "category"
)

@Entity(
    tableName = "suppliers",
    indices = [Index(value = ["name"], unique = true)]
)
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = SupplierEntity::class, parentColumns = ["id"], childColumns = ["supplierId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["barcode"], unique = true),
        Index("categoryId"),
        Index("supplierId")
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String,
    val categoryId: Long,
    val supplierId: Long? = null,
    val purchasePriceDzd: Double,
    val sellingPriceDzd: Double,
    val quantity: Int,
    val minStock: Int = 5,
    val active: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val imageUri: String = ""
)

@Entity(
    tableName = "inventory_movements",
    foreignKeys = [
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("productId"), Index("userId"), Index("createdAt")]
)
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val movementType: String, // PURCHASE, SALE, ADJUSTMENT, RETURN
    val quantityDelta: Int,
    val unitCostDzd: Double,
    val resultingQuantity: Int,
    val note: String = "",
    val userId: Long?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["createdByUserId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("createdByUserId"), Index("createdAt")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val description: String,
    val amountDzd: Double,
    val paymentMethod: String = "CASH",
    val createdByUserId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cash_registers",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["openedByUserId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["closedByUserId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("openedByUserId"), Index("closedByUserId"), Index("openedAt")]
)
data class CashRegisterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val openingBalanceDzd: Double,
    val expectedClosingDzd: Double = 0.0,
    val countedClosingDzd: Double? = null,
    val discrepancyDzd: Double? = null,
    val status: String, // OPEN, CLOSED
    val openedByUserId: Long,
    val closedByUserId: Long? = null,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "cash_movements",
    foreignKeys = [
        ForeignKey(entity = CashRegisterEntity::class, parentColumns = ["id"], childColumns = ["registerId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("registerId"), Index("userId"), Index("createdAt")]
)
data class CashMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val registerId: Long,
    val movementType: String, // CashMovementType
    val amountDzd: Double, // positive = inflow, negative = outflow
    val description: String,
    val referenceId: Long? = null,
    val userId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(entity = DeviceEntity::class, parentColumns = ["id"], childColumns = ["deviceId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["reportedByUserId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("deviceId"), Index("reportedByUserId"), Index("createdAt")]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val title: String,
    val description: String = "",
    val costDzd: Double = 0.0,
    val status: String, // OPEN, IN_PROGRESS, RESOLVED
    val reportedByUserId: Long?,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

@Entity(
    tableName = "notifications",
    indices = [Index("isRead"), Index("createdAt")]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // NotificationKind
    val title: String,
    val message: String,
    val relatedEntityId: Long? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "settings",
    indices = [Index(value = ["key"], unique = true)]
)
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("userId"), Index("entityType"), Index("createdAt")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long?,
    val usernameSnapshot: String,
    val action: String,
    val entityType: String,
    val entityId: Long? = null,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)
