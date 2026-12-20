package com.example.core.security

import com.example.core.model.PermissionCode
import com.example.core.model.RoleCode

class PermissionDeniedException(
    val permission: PermissionCode,
    val roleCode: String
) : SecurityException("Role '$roleCode' lacks permission '${permission.name}'")

object PermissionGuard {
    fun defaultPermissionsForRole(role: RoleCode): Set<PermissionCode> = when (role) {
        RoleCode.OWNER -> PermissionCode.entries.toSet()
        RoleCode.ADMIN -> PermissionCode.entries.toSet() - setOf(PermissionCode.BACKUP_RESTORE)
        RoleCode.MANAGER -> setOf(
            PermissionCode.VIEW_DASHBOARD,
            PermissionCode.MANAGE_DEVICES,
            PermissionCode.MANAGE_SESSIONS,
            PermissionCode.EXTEND_SESSION,
            PermissionCode.PAUSE_SESSION,
            PermissionCode.POS_SALE,
            PermissionCode.APPLY_DISCOUNT,
            PermissionCode.MANAGE_CUSTOMERS,
            PermissionCode.MANAGE_INVENTORY,
            PermissionCode.MANAGE_FINANCE,
            PermissionCode.CLOSE_CASH_REGISTER,
            PermissionCode.MANAGE_RESERVATIONS,
            PermissionCode.MANAGE_MAINTENANCE,
            PermissionCode.VIEW_REPORTS,
            PermissionCode.EXPORT_DATA,
            PermissionCode.VIEW_AUDIT_LOGS
        )
        RoleCode.CASHIER -> setOf(
            PermissionCode.VIEW_DASHBOARD,
            PermissionCode.MANAGE_SESSIONS,
            PermissionCode.EXTEND_SESSION,
            PermissionCode.PAUSE_SESSION,
            PermissionCode.POS_SALE,
            PermissionCode.MANAGE_CUSTOMERS,
            PermissionCode.MANAGE_RESERVATIONS,
            PermissionCode.CLOSE_CASH_REGISTER
        )
        RoleCode.TECHNICIAN -> setOf(
            PermissionCode.VIEW_DASHBOARD,
            PermissionCode.MANAGE_DEVICES,
            PermissionCode.MANAGE_MAINTENANCE
        )
    }

    fun requirePermission(
        grantedPermissions: Set<PermissionCode>,
        roleCode: String,
        required: PermissionCode
    ) {
        if (required !in grantedPermissions) {
            throw PermissionDeniedException(required, roleCode)
        }
    }

    fun hasPermission(
        grantedPermissions: Set<PermissionCode>,
        required: PermissionCode
    ): Boolean = required in grantedPermissions
}
