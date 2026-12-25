package com.example.core.model

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    EN("en", "English", false),
    FR("fr", "Français", false),
    AR("ar", "العربية", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FR
    }
}

enum class RoleCode(val displayKey: String) {
    OWNER("OWNER"),
    ADMIN("ADMIN"),
    MANAGER("MANAGER"),
    CASHIER("CASHIER"),
    TECHNICIAN("TECHNICIAN");

    companion object {
        fun fromCode(code: String): RoleCode =
            entries.firstOrNull { it.name.equals(code, ignoreCase = true) } ?: CASHIER
    }
}

enum class PermissionCode {
    VIEW_DASHBOARD,
    MANAGE_DEVICES,
    MANAGE_SESSIONS,
    EXTEND_SESSION,
    PAUSE_SESSION,
    POS_SALE,
    APPLY_DISCOUNT,
    MANAGE_CUSTOMERS,
    MANAGE_INVENTORY,
    MANAGE_FINANCE,
    CLOSE_CASH_REGISTER,
    MANAGE_RESERVATIONS,
    MANAGE_EMPLOYEES,
    MANAGE_MAINTENANCE,
    VIEW_REPORTS,
    EXPORT_DATA,
    MANAGE_SETTINGS,
    BACKUP_RESTORE,
    VIEW_AUDIT_LOGS
}

enum class DeviceType {
    PC,
    PS5,
    PS4,
    XBOX,
    BILLIARD
}

enum class DeviceStatus {
    AVAILABLE,
    OCCUPIED,
    RESERVED,
    MAINTENANCE,
    DISABLED
}

enum class SessionType {
    OPEN,
    PREPAID,
    FIXED
}

enum class SessionStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    CANCELLED
}

enum class PaymentMethod {
    CASH,
    DEBT,
    CARD_ELECTRONIC,
    SESSION_TAB
}

enum class CashMovementType {
    OPENING,
    SALE,
    SESSION_PAYMENT,
    DEPOSIT,
    WITHDRAWAL,
    EXPENSE,
    REFUND,
    DEBT_PAYMENT,
    CLOSING
}

enum class ReservationStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    COMPLETED
}

enum class InventoryMovementType {
    PURCHASE,
    SALE,
    ADJUSTMENT,
    RETURN
}

enum class NotificationKind {
    SESSION_EXPIRING,
    SESSION_EXPIRED,
    RESERVATION_UPCOMING,
    LOW_STOCK,
    MAINTENANCE,
    CUSTOMER_DEBT,
    DAILY_CLOSING
}

enum class BillingRounding(val minutesStep: Int, val label: String) {
    EXACT_SECOND(0, "1 sec"),
    EXACT_MINUTE(1, "1 min"),
    FIVE_MINUTES(5, "5 min"),
    FIFTEEN_MINUTES(15, "15 min"),
    THIRTY_MINUTES(30, "30 min");

    companion object {
        fun fromStep(step: Int): BillingRounding =
            entries.firstOrNull { it.minutesStep == step } ?: EXACT_SECOND
    }
}
