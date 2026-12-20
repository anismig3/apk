package com.example

import com.example.core.barcode.BarcodeGenerator
import com.example.core.billing.SessionBillingEngine
import com.example.core.localization.ArenaFormatters
import com.example.core.localization.LocalizationProvider
import com.example.core.model.*
import com.example.core.security.PasswordHasher
import com.example.core.security.PermissionDeniedException
import com.example.core.security.PermissionGuard
import org.junit.Assert.*
import org.junit.Test

class CyberArenaUnitTests {

    @Test
    fun openSessionBilling_calculatesFromTimestampsWithRoundingAndPause() {
        val start = 1_700_000_000_000L
        val now = start + 62 * 60_000L // 62 minutes elapsed
        val paused = 12 * 60_000L      // 12 minutes paused => 50 active minutes

        val snap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.OPEN,
            status = SessionStatus.ACTIVE,
            startedAtMs = start,
            endedAtMs = null,
            pausedAtMs = null,
            totalPausedMs = paused,
            plannedDurationMinutes = null,
            prepaidAmountDzd = 0.0,
            hourlyRateDzd = 300.0,
            rounding = BillingRounding.FIVE_MINUTES,
            minimumChargeDzd = 50.0,
            nowMs = now
        )
        assertEquals(50L * 60_000L, snap.elapsedMillis)
        assertEquals(50L, snap.billableMinutes)
        assertEquals(250.0, snap.currentCostDzd, 0.001)
    }

    @Test
    fun prepaidSession_detectsExpiringSoonAndExpired() {
        val start = 1_700_000_000_000L
        val expiringSnap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.PREPAID,
            status = SessionStatus.ACTIVE,
            startedAtMs = start,
            endedAtMs = null,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = 60,
            prepaidAmountDzd = 200.0,
            hourlyRateDzd = 200.0,
            nowMs = start + 57 * 60_000L
        )
        assertTrue(expiringSnap.isExpiringSoon)
        assertFalse(expiringSnap.isExpired)
        assertEquals(3 * 60_000L, expiringSnap.remainingMillis)

        val expiredSnap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.PREPAID,
            status = SessionStatus.ACTIVE,
            startedAtMs = start,
            endedAtMs = null,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = 60,
            prepaidAmountDzd = 200.0,
            hourlyRateDzd = 200.0,
            nowMs = start + 65 * 60_000L
        )
        assertTrue(expiredSnap.isExpired)
        assertEquals(0L, expiredSnap.remainingMillis)
    }

    @Test
    fun passwordHasher_verifiesCorrectAndRejectsWrongSecret() {
        val hash = PasswordHasher.hashSecret("admin123")
        assertTrue(PasswordHasher.verifySecret("admin123", hash))
        assertFalse(PasswordHasher.verifySecret("wrong", hash))
        assertNotEquals("admin123", hash)
    }

    @Test(expected = PermissionDeniedException::class)
    fun rbacGuard_blocksCashierFromBackupRestore() {
        val cashierPerms = PermissionGuard.defaultPermissionsForRole(RoleCode.CASHIER)
        PermissionGuard.requirePermission(cashierPerms, RoleCode.CASHIER.name, PermissionCode.BACKUP_RESTORE)
    }

    @Test
    fun rbacGuard_allowsOwnerAllPermissions() {
        val ownerPerms = PermissionGuard.defaultPermissionsForRole(RoleCode.OWNER)
        PermissionCode.entries.forEach { perm ->
            assertTrue(PermissionGuard.hasPermission(ownerPerms, perm))
        }
    }

    @Test
    fun localization_supportsArabicRtlAndFrenchLtrAndDzd() {
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.FR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertEquals("دج", LocalizationProvider.get(AppLanguage.AR).currencySuffix)
        assertEquals("DZD", LocalizationProvider.get(AppLanguage.FR).currencySuffix)
        val formatted = ArenaFormatters.formatDzd(12500.0, "DZD")
        assertTrue(formatted.contains("12") && formatted.contains("500") && formatted.endsWith("DZD"))
    }

    @Test
    fun barcodeGenerator_createsValidEan13AndEncodesBothFormats() {
        val internal = BarcodeGenerator.generateInternalEan13(42L)
        assertTrue(internal.startsWith("200"))
        assertTrue(BarcodeGenerator.isValidEan13(internal))

        // Verify seeded product barcodes are valid EAN-13 codes
        val seeded = listOf(
            "6130001000014", "6130001000021", "6130001000038", "6130001000045",
            "6130002000013", "6130002000020", "6130002000037", "6130003000012"
        )
        seeded.forEach { code ->
            assertTrue("Expected valid EAN-13: $code", BarcodeGenerator.isValidEan13(code))
            assertEquals(95, BarcodeGenerator.encodeModules(code).size)
        }

        // Code 128 fallback & HID normalization
        assertEquals("ITEM-42", BarcodeGenerator.normalizeScan(" ITEM-42\r\n\t "))
        assertTrue(BarcodeGenerator.encodeModules("CA-P-12345").isNotEmpty())
    }

    @Test
    fun billiardDeviceType_isLocalizedInAllLanguages() {
        assertEquals("Billiard", LocalizationProvider.get(AppLanguage.EN).deviceTypeLabel(DeviceType.BILLIARD.name))
        assertEquals("Billard", LocalizationProvider.get(AppLanguage.FR).deviceTypeLabel(DeviceType.BILLIARD.name))
        assertEquals("بلياردو", LocalizationProvider.get(AppLanguage.AR).deviceTypeLabel(DeviceType.BILLIARD.name))
    }
}
