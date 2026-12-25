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
        assertEquals("\u206612 500 DZD\u2069", formatted)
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

    @Test
    fun arabicNumbers_areLtrIsolatedWithWesternDigits() {
        val dzdNeg = ArenaFormatters.formatSignedDzd(-1250.0, "دج")
        assertTrue(dzdNeg.contains("\u2066-1 250\u2069"))
        assertTrue(dzdNeg.endsWith("دج"))
        val timer = SessionBillingEngine.formatDurationHms(3_723_000L)
        assertEquals("\u206601:02:03\u2069", timer)
        val pct = ArenaFormatters.formatPercent(42.5)
        assertEquals("\u206642.5%\u2069", pct)
        // Confirm Arabic wipe confirmation warns employees are deleted except Owner
        val arWipe = LocalizationProvider.get(AppLanguage.AR).deleteAllConfirmDesc
        assertTrue(arWipe.contains("الموظفين") && arWipe.contains("المالك"))
    }

    @Test
    fun customerDebtsAndNotifications_areLocalizedInAllLanguages() {
        val en = LocalizationProvider.get(AppLanguage.EN)
        val fr = LocalizationProvider.get(AppLanguage.FR)
        val ar = LocalizationProvider.get(AppLanguage.AR)
        assertEquals("Debts", en.debts)
        assertEquals("Dettes", fr.debts)
        assertEquals("الديون", ar.debts)
        assertTrue(ar.testNotification.isNotBlank() && ar.addDebt.isNotBlank() && ar.payDebt.isNotBlank())
        assertTrue(CashMovementType.entries.contains(CashMovementType.DEBT_PAYMENT))
        assertTrue(NotificationKind.entries.contains(NotificationKind.CUSTOMER_DEBT))
    }

    @Test
    fun v4Features_ordersTransferPrinterBackupLockStringsLocalized() {
        val en = LocalizationProvider.get(AppLanguage.EN)
        val fr = LocalizationProvider.get(AppLanguage.FR)
        val ar = LocalizationProvider.get(AppLanguage.AR)
        listOf(en, fr, ar).forEach { s ->
            assertTrue(s.ordersLabel.isNotBlank())
            assertTrue(s.transferDevice.isNotBlank())
            assertTrue(s.thermalPrinter.isNotBlank())
            assertTrue(s.autoBackupDaily.isNotBlank())
            assertTrue(s.appLockTitle.isNotBlank())
            assertTrue(s.payAndPrint.isNotBlank())
            assertTrue(s.attachToSession.isNotBlank())
        }
        assertEquals("الطلبات", ar.ordersLabel)
        assertEquals("نقل الجهاز", ar.transferDevice)
    }

    @Test
    fun transferredSession_combinesCarriedCostCurrentSegmentAndOrders() {
        val start = 1_700_000_000_000L
        // First device: 30 min @ 200 DZD/h = 100 DZD locked into carriedCostDzd
        val firstSnap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.OPEN,
            status = SessionStatus.COMPLETED,
            startedAtMs = start,
            endedAtMs = start + 30 * 60_000L,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = null,
            prepaidAmountDzd = 0.0,
            hourlyRateDzd = 200.0,
            rounding = BillingRounding.EXACT_MINUTE,
            minimumChargeDzd = 50.0,
            nowMs = start + 30 * 60_000L
        )
        // Second device: 60 min @ 400 DZD/h = 400 DZD
        val secondSnap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.OPEN,
            status = SessionStatus.COMPLETED,
            startedAtMs = start + 30 * 60_000L,
            endedAtMs = start + 90 * 60_000L,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = null,
            prepaidAmountDzd = 0.0,
            hourlyRateDzd = 400.0,
            rounding = BillingRounding.EXACT_MINUTE,
            minimumChargeDzd = 50.0,
            nowMs = start + 90 * 60_000L
        )
        val ordersTotal = 250.0
        val grandTotal = firstSnap.currentCostDzd + secondSnap.currentCostDzd + ordersTotal
        assertEquals(100.0, firstSnap.currentCostDzd, 0.01)
        assertEquals(400.0, secondSnap.currentCostDzd, 0.01)
        assertEquals(750.0, grandTotal, 0.01)
    }

    @Test
    fun exactSecondBilling_calculatesCostPerSecondAndCashDebtLocalized() {
        val start = 1_700_000_000_000L
        // 360 DZD/h = 0.10 DZD per second
        val oneSec = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.OPEN,
            status = SessionStatus.ACTIVE,
            startedAtMs = start,
            endedAtMs = null,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = null,
            prepaidAmountDzd = 0.0,
            hourlyRateDzd = 360.0,
            rounding = BillingRounding.EXACT_SECOND,
            minimumChargeDzd = 0.0,
            nowMs = start + 1_000L
        )
        assertEquals(1L, oneSec.billableSeconds)
        assertEquals(0.10, oneSec.currentCostDzd, 0.001)

        // 15 seconds = 1.50 DZD; 97 seconds = 9.70 DZD
        val ninetySevenSec = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.OPEN,
            status = SessionStatus.ACTIVE,
            startedAtMs = start,
            endedAtMs = null,
            pausedAtMs = null,
            totalPausedMs = 0L,
            plannedDurationMinutes = null,
            prepaidAmountDzd = 0.0,
            hourlyRateDzd = 360.0,
            rounding = BillingRounding.EXACT_SECOND,
            minimumChargeDzd = 0.0,
            nowMs = start + 97_000L
        )
        assertEquals(97L, ninetySevenSec.billableSeconds)
        assertEquals(9.70, ninetySevenSec.currentCostDzd, 0.001)
        assertEquals("\u20669.70\u2069 دج", ArenaFormatters.formatExactDzd(9.70, "دج"))
        assertEquals("دين", LocalizationProvider.get(AppLanguage.AR).paymentDebt)
        assertEquals("Debt", LocalizationProvider.get(AppLanguage.EN).paymentDebt)
        assertEquals("Dette", LocalizationProvider.get(AppLanguage.FR).paymentDebt)
        assertTrue(PaymentMethod.entries.contains(PaymentMethod.DEBT))
    }
}
