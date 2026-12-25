package com.example.core.localization

import com.example.core.model.AppLanguage
import com.example.core.model.DeviceStatus
import com.example.core.model.RoleCode
import com.example.core.model.SessionStatus
import com.example.core.model.SessionType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppStrings(
    val language: AppLanguage,
    // Brand & Global
    val appTitle: String,
    val standaloneBadge: String,
    val ok: String,
    val cancel: String,
    val save: String,
    val delete: String,
    val edit: String,
    val add: String,
    val close: String,
    val confirm: String,
    val search: String,
    val all: String,
    val guest: String,
    val noData: String,
    val permissionDenied: String,
    val currencySuffix: String,
    // Navigation
    val navHome: String,
    val navDevices: String,
    val navSessions: String,
    val navCashier: String,
    val navMore: String,
    // Auth
    val loginTitle: String,
    val loginSubtitle: String,
    val username: String,
    val password: String,
    val rememberLogin: String,
    val signIn: String,
    val pinTab: String,
    val passwordTab: String,
    val enterPin: String,
    val invalidCredentials: String,
    val demoAccountsHint: String,
    val logout: String,
    // Dashboard
    val todayRevenue: String,
    val activeSessions: String,
    val availableDevices: String,
    val occupiedDevices: String,
    val todayExpenses: String,
    val netProfit: String,
    val revenueLast7Days: String,
    val hourlyActivity: String,
    val topDevices: String,
    val quickActions: String,
    val startSession: String,
    val addCustomer: String,
    val newSale: String,
    val addExpense: String,
    val viewDevices: String,
    val recentActivity: String,
    // Devices
    val devicesTitle: String,
    val addDevice: String,
    val editDevice: String,
    val deviceCode: String,
    val deviceName: String,
    val hourlyRate: String,
    val zone: String,
    val deviceType: String,
    val specs: String,
    val setMaintenance: String,
    val setAvailable: String,
    val statusAvailable: String,
    val statusOccupied: String,
    val statusReserved: String,
    val statusMaintenance: String,
    val statusDisabled: String,
    // Sessions
    val sessionsTitle: String,
    val liveTab: String,
    val historyTab: String,
    val sessionTypeOpen: String,
    val sessionTypePrepaid: String,
    val sessionTypeFixed: String,
    val pause: String,
    val resume: String,
    val extend: String,
    val endSession: String,
    val elapsed: String,
    val remaining: String,
    val currentCost: String,
    val durationMinutes: String,
    val prepaidAmount: String,
    val expiredAlert: String,
    val expiringSoon: String,
    // Cashier / POS
    val cashierTitle: String,
    val cart: String,
    val subtotal: String,
    val discount: String,
    val total: String,
    val cashReceived: String,
    val changeDue: String,
    val checkout: String,
    val receiptTitle: String,
    val paymentCash: String,
    val paymentCard: String,
    val emptyCart: String,
    val transactionsTab: String,
    val productsTab: String,
    // More & Sub-modules
    val moreTitle: String,
    val customers: String,
    val inventory: String,
    val finance: String,
    val reservations: String,
    val employees: String,
    val maintenance: String,
    val reports: String,
    val settings: String,
    val notifications: String,
    val auditLogs: String,
    // Customers
    val fullName: String,
    val phone: String,
    val notes: String,
    val loyaltyPoints: String,
    val totalSpent: String,
    val totalSessionsLabel: String,
    // Inventory
    val addProduct: String,
    val barcode: String,
    val purchasePrice: String,
    val sellingPrice: String,
    val quantity: String,
    val minStock: String,
    val lowStockAlert: String,
    val restock: String,
    val negativeStockBlocked: String,
    // Finance
    val cashRegister: String,
    val registerOpen: String,
    val registerClosed: String,
    val openRegister: String,
    val closeRegister: String,
    val openingBalance: String,
    val expectedBalance: String,
    val countedCash: String,
    val deposit: String,
    val withdrawal: String,
    val refund: String,
    val periodToday: String,
    val periodWeek: String,
    val periodMonth: String,
    val periodAll: String,
    // Reservations
    val newReservation: String,
    val startTime: String,
    val confirmAction: String,
    val cancelAction: String,
    val overlapBlocked: String,
    // Employees / Maintenance
    val roleLabel: String,
    val activeLabel: String,
    val addEmployee: String,
    val reportIssue: String,
    val resolveIssue: String,
    // Reports / Settings
    val exportCsv: String,
    val exportPdf: String,
    val backupJson: String,
    val restoreJson: String,
    val businessName: String,
    val languageLabel: String,
    val billingRounding: String,
    val minCharge: String,
    val desktopSyncTitle: String,
    val desktopSyncDesc: String,
    val markAllRead: String,
    // Reset & Restore
    val deleteAllData: String,
    val deleteAllConfirmTitle: String,
    val deleteAllConfirmDesc: String,
    val restoreSuccess: String,
    val backupListTitle: String,
    val noBackupsFound: String,
    val wipeDone: String,
    // Employee Delete
    val deleteEmployee: String,
    val deleteEmployeeConfirmTitle: String,
    val deleteEmployeeConfirmDesc: String,
    val employeeDeleted: String,
    // Pro Reports
    val days7: String,
    val days14: String,
    val days30: String,
    val revenueMix: String,
    val profitMargin: String,
    val avgTicket: String,
    val sessionsCountLabel: String,
    val salesCountLabel: String,
    val tapBarHint: String,
    val selectedDayDetails: String,
    val dailyOverview: String,
    val deviceRevenueTitle: String,
    val paymentMethodsTitle: String,
    val employeePerformance: String,
    // Customer Debts
    val debts: String,
    val debtBalance: String,
    val totalDebts: String,
    val debtorsCount: String,
    val debtorsTab: String,
    val debtHistoryTab: String,
    val addDebt: String,
    val payDebt: String,
    val payFull: String,
    val debtReason: String,
    val debtRecorded: String,
    val debtPaymentRecorded: String,
    val noDebt: String,
    val debtAmountInvalid: String,
    val debtOverpaymentBlocked: String,
    // Heads-up Notifications
    val notificationsPopupDesc: String,
    val testNotification: String,
    val testNotificationTitle: String,
    val testNotificationBody: String,
    val testNotificationSent: String,
    val notificationPermissionDenied: String,
    // Session Orders & Transfer
    val ordersLabel: String,
    val addOrder: String,
    val attachToSession: String,
    val orderAddedToSession: String,
    val orderRemoved: String,
    val transferDevice: String,
    val selectTargetDevice: String,
    val sessionTransferred: String,
    val transferredBadge: String,
    val previousPlayCost: String,
    val playCostLabel: String,
    val noAvailableDevices: String,
    // Thermal Bluetooth Printer
    val thermalPrinter: String,
    val paperWidth: String,
    val pairedPrinters: String,
    val noPairedPrinters: String,
    val printThermal: String,
    val payAndPrint: String,
    val testPrint: String,
    val printerConnected: String,
    val printerNotSelected: String,
    val printerPermissionNeeded: String,
    val printSuccess: String,
    val printFailed: String,
    val bluetoothOff: String,
    val refreshDevices: String,
    // Auto Backup & App Lock
    val securityAndBackup: String,
    val autoBackupDaily: String,
    val autoBackupDesc: String,
    val lastAutoBackupLabel: String,
    val appLockTitle: String,
    val appLockDesc: String,
    val lockImmediate: String,
    val lock1Min: String,
    val lock5Min: String,
    val appLockedSubtitle: String,
    // Cash / Debt payment methods
    val paymentDebt: String,
    val selectCustomerForDebt: String
) {
    fun billingRoundingLabel(rounding: com.example.core.model.BillingRounding): String = when (rounding) {
        com.example.core.model.BillingRounding.EXACT_SECOND ->
            if (language == AppLanguage.AR) "بالثانية (دقيق)" else if (language == AppLanguage.FR) "À la seconde" else "1 sec (Exact)"
        com.example.core.model.BillingRounding.EXACT_MINUTE ->
            if (language == AppLanguage.AR) "1 دقيقة" else "1 min"
        com.example.core.model.BillingRounding.FIVE_MINUTES ->
            if (language == AppLanguage.AR) "5 دقائق" else "5 min"
        com.example.core.model.BillingRounding.FIFTEEN_MINUTES ->
            if (language == AppLanguage.AR) "15 دقيقة" else "15 min"
        com.example.core.model.BillingRounding.THIRTY_MINUTES ->
            if (language == AppLanguage.AR) "30 دقيقة" else "30 min"
    }

    fun paymentMethodLabel(method: String): String = when (method) {
        "CASH" -> paymentCash
        "DEBT" -> paymentDebt
        else -> paymentCash
    }
    fun deviceTypeLabel(type: String): String = when (type) {
        "BILLIARD" -> if (language == AppLanguage.AR) "بلياردو" else if (language == AppLanguage.FR) "Billard" else "Billiard"
        "PC" -> "PC"
        "PS5" -> "PS5"
        "PS4" -> "PS4"
        "XBOX" -> "Xbox"
        else -> type
    }

    fun deviceStatusLabel(status: String): String = when (status) {
        DeviceStatus.AVAILABLE.name -> statusAvailable
        DeviceStatus.OCCUPIED.name -> statusOccupied
        DeviceStatus.RESERVED.name -> statusReserved
        DeviceStatus.MAINTENANCE.name -> statusMaintenance
        DeviceStatus.DISABLED.name -> statusDisabled
        else -> status
    }

    fun sessionTypeLabel(type: String): String = when (type) {
        SessionType.OPEN.name -> sessionTypeOpen
        SessionType.PREPAID.name -> sessionTypePrepaid
        SessionType.FIXED.name -> sessionTypeFixed
        else -> type
    }

    fun sessionStatusLabel(status: String): String = when (status) {
        SessionStatus.ACTIVE.name -> if (language == AppLanguage.AR) "نشط" else if (language == AppLanguage.FR) "Active" else "Active"
        SessionStatus.PAUSED.name -> if (language == AppLanguage.AR) "متوقف" else if (language == AppLanguage.FR) "En pause" else "Paused"
        SessionStatus.COMPLETED.name -> if (language == AppLanguage.AR) "مكتمل" else if (language == AppLanguage.FR) "Terminée" else "Completed"
        SessionStatus.CANCELLED.name -> if (language == AppLanguage.AR) "ملغى" else if (language == AppLanguage.FR) "Annulée" else "Cancelled"
        else -> status
    }

    fun roleDisplay(roleCode: String): String = when (RoleCode.fromCode(roleCode)) {
        RoleCode.OWNER -> if (language == AppLanguage.AR) "المالك" else if (language == AppLanguage.FR) "Propriétaire" else "Owner"
        RoleCode.ADMIN -> if (language == AppLanguage.AR) "مدير النظام" else if (language == AppLanguage.FR) "Administrateur" else "Admin"
        RoleCode.MANAGER -> if (language == AppLanguage.AR) "مسير" else if (language == AppLanguage.FR) "Gérant" else "Manager"
        RoleCode.CASHIER -> if (language == AppLanguage.AR) "أمين الصندوق" else if (language == AppLanguage.FR) "Caissier" else "Cashier"
        RoleCode.TECHNICIAN -> if (language == AppLanguage.AR) "تقني" else if (language == AppLanguage.FR) "Technicien" else "Technician"
    }
}

object LocalizationProvider {
    fun get(language: AppLanguage): AppStrings = when (language) {
        AppLanguage.EN -> englishStrings
        AppLanguage.FR -> frenchStrings
        AppLanguage.AR -> arabicStrings
    }

    private val englishStrings = AppStrings(
        language = AppLanguage.EN,
        appTitle = "CYBER ARENA",
        standaloneBadge = "Standalone Mode",
        ok = "OK", cancel = "Cancel", save = "Save", delete = "Delete", edit = "Edit", add = "Add",
        close = "Close", confirm = "Confirm", search = "Search...", all = "All", guest = "Guest",
        noData = "No records yet", permissionDenied = "Access denied for your role", currencySuffix = "DZD",
        navHome = "Home", navDevices = "Devices", navSessions = "Sessions", navCashier = "Cashier", navMore = "More",
        loginTitle = "CYBER ARENA MOBILE",
        loginSubtitle = "Offline Gaming Center Command",
        username = "Username", password = "Password", rememberLogin = "Remember username",
        signIn = "Sign In", pinTab = "Quick PIN", passwordTab = "Password",
        enterPin = "Enter 4-digit PIN", invalidCredentials = "Incorrect PIN or inactive account",
        demoAccountsHint = "Staff defaults: owner / admin123 (PIN 1111) · cashier / cash123 (PIN 2222) · tech / tech123 (PIN 3333)",
        logout = "Sign Out",
        todayRevenue = "Today Revenue", activeSessions = "Active Sessions", availableDevices = "Available",
        occupiedDevices = "Occupied", todayExpenses = "Expenses", netProfit = "Net Profit",
        revenueLast7Days = "Revenue · Last 7 Days", hourlyActivity = "Hourly Activity (24h)", topDevices = "Most Used Devices",
        quickActions = "Quick Actions", startSession = "Start Session", addCustomer = "Add Customer",
        newSale = "New Sale", addExpense = "Add Expense", viewDevices = "View Devices", recentActivity = "Recent Activity",
        devicesTitle = "Devices", addDevice = "Add Device", editDevice = "Edit Device",
        deviceCode = "Device ID", deviceName = "Device Name", hourlyRate = "Hourly Rate",
        zone = "Zone", deviceType = "Type", specs = "Specs",
        setMaintenance = "Maintenance", setAvailable = "Set Available",
        statusAvailable = "Available", statusOccupied = "Occupied", statusReserved = "Reserved",
        statusMaintenance = "Maintenance", statusDisabled = "Disabled",
        sessionsTitle = "Sessions", liveTab = "Live", historyTab = "History",
        sessionTypeOpen = "Open", sessionTypePrepaid = "Prepaid", sessionTypeFixed = "Fixed",
        pause = "Pause", resume = "Resume", extend = "Extend", endSession = "End & Pay",
        elapsed = "Elapsed", remaining = "Remaining", currentCost = "Current Cost",
        durationMinutes = "Duration (min)", prepaidAmount = "Prepaid Amount (DZD)",
        expiredAlert = "TIME EXPIRED", expiringSoon = "EXPIRING SOON",
        cashierTitle = "Cashier / POS", cart = "Cart", subtotal = "Subtotal", discount = "Discount",
        total = "Total", cashReceived = "Cash Received", changeDue = "Change Due",
        checkout = "Record Payment", receiptTitle = "Receipt", paymentCash = "Cash",
        paymentCard = "Electronic", emptyCart = "Cart is empty. Tap products to add.",
        transactionsTab = "Sales", productsTab = "Catalog",
        moreTitle = "Management", customers = "Customers", inventory = "Inventory",
        finance = "Finance", reservations = "Reservations", employees = "Employees",
        maintenance = "Maintenance", reports = "Reports", settings = "Settings",
        notifications = "Notifications", auditLogs = "Audit Trail",
        fullName = "Full Name", phone = "Phone Number", notes = "Notes",
        loyaltyPoints = "Loyalty Points", totalSpent = "Total Spent", totalSessionsLabel = "Sessions",
        addProduct = "Add Product", barcode = "Barcode", purchasePrice = "Purchase Price",
        sellingPrice = "Selling Price", quantity = "Stock Qty", minStock = "Min Stock",
        lowStockAlert = "Low stock", restock = "Restock", negativeStockBlocked = "Insufficient stock",
        cashRegister = "Cash Register", registerOpen = "OPEN", registerClosed = "CLOSED",
        openRegister = "Open Register", closeRegister = "Close Register", openingBalance = "Opening Cash",
        expectedBalance = "Expected Cash", countedCash = "Counted Cash", deposit = "Deposit",
        withdrawal = "Withdrawal", refund = "Refund", periodToday = "Today", periodWeek = "Week",
        periodMonth = "Month", periodAll = "All",
        newReservation = "New Reservation", startTime = "Start Time (24h)",
        confirmAction = "Confirm", cancelAction = "Cancel",
        overlapBlocked = "Device already reserved in this time slot",
        roleLabel = "Role", activeLabel = "Active", addEmployee = "Add Employee",
        reportIssue = "Log Maintenance", resolveIssue = "Mark Resolved",
        exportCsv = "Export CSV", exportPdf = "Export PDF", backupJson = "Backup JSON", restoreJson = "Restore Latest",
        businessName = "Business Name", languageLabel = "Language", billingRounding = "Billing Rounding",
        minCharge = "Minimum Charge (DZD)", desktopSyncTitle = "Desktop Sync (Windows Edition)",
        desktopSyncDesc = "Operating in standalone offline mode. Local SQLite database is ready for future LAN sync.",
        markAllRead = "Mark all read",
        deleteAllData = "Delete All Data",
        deleteAllConfirmTitle = "Erase All App Data?",
        deleteAllConfirmDesc = "This permanently deletes all devices, sessions, sales, products, customers, expenses, reservations, logs, and employees. Only the Owner account (PIN) stays intact.",
        restoreSuccess = "Backup restored successfully",
        backupListTitle = "Saved Backups",
        noBackupsFound = "No backup files yet",
        wipeDone = "All data and non-owner employees cleared",
        deleteEmployee = "Delete Employee",
        deleteEmployeeConfirmTitle = "Remove Employee?",
        deleteEmployeeConfirmDesc = "This permanently removes this staff account. Historical sales and sessions remain intact under the Owner account.",
        employeeDeleted = "Employee deleted",
        days7 = "7D",
        days14 = "14D",
        days30 = "30D",
        revenueMix = "Revenue Mix",
        profitMargin = "Profit Margin",
        avgTicket = "Avg Ticket",
        sessionsCountLabel = "Sessions",
        salesCountLabel = "Sales",
        tapBarHint = "Tap any day bar to inspect exact figures",
        selectedDayDetails = "Selected Day",
        dailyOverview = "Daily Revenue vs Expenses",
        deviceRevenueTitle = "Top Devices Breakdown",
        paymentMethodsTitle = "Payment Methods",
        employeePerformance = "Staff Performance",
        debts = "Debts",
        debtBalance = "Debt Balance",
        totalDebts = "Total Debts",
        debtorsCount = "Debtors",
        debtorsTab = "With Debt",
        debtHistoryTab = "Debt Ledger",
        addDebt = "Add Debt",
        payDebt = "Pay Debt",
        payFull = "Pay Full",
        debtReason = "Reason / Note",
        debtRecorded = "Debt recorded",
        debtPaymentRecorded = "Debt payment recorded",
        noDebt = "No Debt",
        debtAmountInvalid = "Enter a valid positive amount",
        debtOverpaymentBlocked = "Amount exceeds remaining debt",
        notificationsPopupDesc = "Show floating phone pop-up banner with sound & vibration",
        testNotification = "Test Pop-Up",
        testNotificationTitle = "Cyber Arena Alert",
        testNotificationBody = "Pop-up notifications are working properly on this phone.",
        testNotificationSent = "Test pop-up notification sent",
        notificationPermissionDenied = "Enable notification permission in Android settings",
        ordersLabel = "Orders",
        addOrder = "Add Order",
        attachToSession = "Attach to Session",
        orderAddedToSession = "Order added to session bill",
        orderRemoved = "Order removed & stock restored",
        transferDevice = "Transfer",
        selectTargetDevice = "Select New Device",
        sessionTransferred = "Player transferred to new device",
        transferredBadge = "Moved",
        previousPlayCost = "Previous Station",
        playCostLabel = "Play Time",
        noAvailableDevices = "No available stations right now",
        thermalPrinter = "Thermal Printer (BT)",
        paperWidth = "Paper Width",
        pairedPrinters = "Paired Printers",
        noPairedPrinters = "No paired Bluetooth devices found",
        printThermal = "Thermal Print",
        payAndPrint = "Pay & Print",
        testPrint = "Test Print",
        printerConnected = "Saved",
        printerNotSelected = "No printer selected",
        printerPermissionNeeded = "Allow Bluetooth permission to list printers",
        printSuccess = "Receipt sent to thermal printer",
        printFailed = "Printer error — check power & connection",
        bluetoothOff = "Turn on Bluetooth first",
        refreshDevices = "Refresh",
        securityAndBackup = "Auto-Backup & App Lock",
        autoBackupDaily = "Daily Auto-Backup",
        autoBackupDesc = "Automatically saves a snapshot once a day (keeps last 7)",
        lastAutoBackupLabel = "Last auto-backup",
        appLockTitle = "Optional PIN Lock",
        appLockDesc = "Require 4-digit PIN when returning to the app",
        lockImmediate = "Now",
        lock1Min = "1 min",
        lock5Min = "5 min",
        appLockedSubtitle = "Enter your 4-digit PIN to resume",
        paymentDebt = "Debt",
        selectCustomerForDebt = "Select a customer to record debt"
    )

    private val frenchStrings = AppStrings(
        language = AppLanguage.FR,
        appTitle = "CYBER ARENA",
        standaloneBadge = "Mode Autonome",
        ok = "OK", cancel = "Annuler", save = "Enregistrer", delete = "Supprimer", edit = "Modifier", add = "Ajouter",
        close = "Fermer", confirm = "Confirmer", search = "Rechercher...", all = "Tous", guest = "Anonyme",
        noData = "Aucun enregistrement", permissionDenied = "Accès refusé pour votre rôle", currencySuffix = "DZD",
        navHome = "Accueil", navDevices = "Postes", navSessions = "Sessions", navCashier = "Caisse", navMore = "Plus",
        loginTitle = "CYBER ARENA MOBILE",
        loginSubtitle = "Gestion de Salle Gaming Hors-Ligne",
        username = "Nom d'utilisateur", password = "Mot de passe", rememberLogin = "Mémoriser le compte",
        signIn = "Connexion", pinTab = "Code PIN", passwordTab = "Mot de passe",
        enterPin = "Entrez le code PIN à 4 chiffres", invalidCredentials = "Code PIN incorrect ou compte inactif",
        demoAccountsHint = "Accès démo : owner / admin123 (PIN 1111) · cashier / cash123 (PIN 2222) · tech / tech123 (PIN 3333)",
        logout = "Déconnexion",
        todayRevenue = "Revenus du jour", activeSessions = "Sessions actives", availableDevices = "Disponibles",
        occupiedDevices = "Occupés", todayExpenses = "Dépenses", netProfit = "Bénéfice net",
        revenueLast7Days = "Revenus · 7 derniers jours", hourlyActivity = "Activité horaire (24h)", topDevices = "Postes les plus utilisés",
        quickActions = "Actions rapides", startSession = "Démarrer", addCustomer = "Client",
        newSale = "Vente POS", addExpense = "Dépense", viewDevices = "Voir postes", recentActivity = "Activité récente",
        devicesTitle = "Postes Gaming", addDevice = "Ajouter un poste", editDevice = "Modifier le poste",
        deviceCode = "ID Poste", deviceName = "Nom du poste", hourlyRate = "Tarif horaire",
        zone = "Zone", deviceType = "Type", specs = "Configuration",
        setMaintenance = "Maintenance", setAvailable = "Disponible",
        statusAvailable = "Disponible", statusOccupied = "Occupé", statusReserved = "Réservé",
        statusMaintenance = "Maintenance", statusDisabled = "Désactivé",
        sessionsTitle = "Sessions", liveTab = "En cours", historyTab = "Historique",
        sessionTypeOpen = "Ouverte", sessionTypePrepaid = "Prépayée", sessionTypeFixed = "Fixe",
        pause = "Pause", resume = "Reprendre", extend = "Prolonger", endSession = "Terminer",
        elapsed = "Écoulé", remaining = "Restant", currentCost = "Coût actuel",
        durationMinutes = "Durée (min)", prepaidAmount = "Montant prépayé (DZD)",
        expiredAlert = "TEMPS EXPIRÉ", expiringSoon = "FIN IMMINENTE",
        cashierTitle = "Caisse / POS", cart = "Panier", subtotal = "Sous-total", discount = "Remise",
        total = "Total", cashReceived = "Reçu", changeDue = "Monnaie à rendre",
        checkout = "Encaisser", receiptTitle = "Reçu", paymentCash = "Espèces",
        paymentCard = "Électronique", emptyCart = "Panier vide. Touchez un produit.",
        transactionsTab = "Ventes", productsTab = "Produits",
        moreTitle = "Gestion", customers = "Clients", inventory = "Inventaire",
        finance = "Finances", reservations = "Réservations", employees = "Employés",
        maintenance = "Maintenance", reports = "Rapports", settings = "Paramètres",
        notifications = "Notifications", auditLogs = "Journal d'audit",
        fullName = "Nom complet", phone = "Téléphone", notes = "Notes",
        loyaltyPoints = "Points fidélité", totalSpent = "Total dépensé", totalSessionsLabel = "Sessions",
        addProduct = "Ajouter produit", barcode = "Code-barres", purchasePrice = "Prix d'achat",
        sellingPrice = "Prix de vente", quantity = "Quantité", minStock = "Stock min",
        lowStockAlert = "Stock faible", restock = "Réapprovisionner", negativeStockBlocked = "Stock insuffisant",
        cashRegister = "Caisse", registerOpen = "OUVERTE", registerClosed = "FERMÉE",
        openRegister = "Ouvrir la caisse", closeRegister = "Clôturer", openingBalance = "Fond de caisse",
        expectedBalance = "Solde théorique", countedCash = "Espèces comptées", deposit = "Dépôt",
        withdrawal = "Retrait", refund = "Remboursement", periodToday = "Aujourd'hui", periodWeek = "Semaine",
        periodMonth = "Mois", periodAll = "Tout",
        newReservation = "Réserver", startTime = "Heure début (24h)",
        confirmAction = "Confirmer", cancelAction = "Annuler",
        overlapBlocked = "Ce poste est déjà réservé sur ce créneau",
        roleLabel = "Rôle", activeLabel = "Actif", addEmployee = "Ajouter employé",
        reportIssue = "Signaler panne", resolveIssue = "Résolu",
        exportCsv = "Export CSV", exportPdf = "Export PDF", backupJson = "Sauvegarde JSON", restoreJson = "Restaurer",
        businessName = "Nom de la salle", languageLabel = "Langue", billingRounding = "Arrondi facturation",
        minCharge = "Tarif minimum (DZD)", desktopSyncTitle = "Synchro Windows Edition",
        desktopSyncDesc = "Fonctionne en mode autonome hors-ligne. Base SQLite prête pour une future synchronisation LAN.",
        markAllRead = "Tout marquer lu",
        deleteAllData = "Tout supprimer",
        deleteAllConfirmTitle = "Effacer toutes les données ?",
        deleteAllConfirmDesc = "Supprime définitivement tous les postes, sessions, ventes, produits, clients, dépenses, réservations, journaux et employés. Seul le compte Propriétaire (PIN) est conservé.",
        restoreSuccess = "Sauvegarde restaurée avec succès",
        backupListTitle = "Sauvegardes enregistrées",
        noBackupsFound = "Aucune sauvegarde trouvée",
        wipeDone = "Toutes les données et employés supprimés",
        deleteEmployee = "Supprimer l'employé",
        deleteEmployeeConfirmTitle = "Supprimer cet employé ?",
        deleteEmployeeConfirmDesc = "Ce compte sera supprimé définitivement. L'historique des ventes et sessions reste conservé sous le compte Propriétaire.",
        employeeDeleted = "Employé supprimé",
        days7 = "7J",
        days14 = "14J",
        days30 = "30J",
        revenueMix = "Répartition des revenus",
        profitMargin = "Marge nette",
        avgTicket = "Panier moyen",
        sessionsCountLabel = "Sessions",
        salesCountLabel = "Ventes",
        tapBarHint = "Touchez une colonne pour afficher les chiffres exacts",
        selectedDayDetails = "Jour sélectionné",
        dailyOverview = "Revenus vs Dépenses par jour",
        deviceRevenueTitle = "Performance par poste",
        paymentMethodsTitle = "Modes de paiement",
        employeePerformance = "Performance équipe",
        debts = "Dettes",
        debtBalance = "Solde dette",
        totalDebts = "Total des dettes",
        debtorsCount = "Débiteurs",
        debtorsTab = "Avec dette",
        debtHistoryTab = "Historique dettes",
        addDebt = "Ajouter dette",
        payDebt = "Encaisser",
        payFull = "Tout payer",
        debtReason = "Motif / Note",
        debtRecorded = "Dette enregistrée",
        debtPaymentRecorded = "Paiement de dette enregistré",
        noDebt = "Sans dette",
        debtAmountInvalid = "Entrez un montant positif valide",
        debtOverpaymentBlocked = "Le montant dépasse la dette restante",
        notificationsPopupDesc = "Afficher une bannière flottante avec son et vibration",
        testNotification = "Tester l'alerte",
        testNotificationTitle = "Alerte Cyber Arena",
        testNotificationBody = "Les notifications flottantes fonctionnent sur ce téléphone.",
        testNotificationSent = "Notification de test envoyée",
        notificationPermissionDenied = "Activez la permission de notification dans les paramètres",
        ordersLabel = "Commandes",
        addOrder = "Commander",
        attachToSession = "Lier à une session",
        orderAddedToSession = "Commande ajoutée à la session",
        orderRemoved = "Commande retirée et stock restitué",
        transferDevice = "Transférer",
        selectTargetDevice = "Nouveau poste",
        sessionTransferred = "Joueur transféré avec succès",
        transferredBadge = "Transféré",
        previousPlayCost = "Poste précédent",
        playCostLabel = "Temps de jeu",
        noAvailableDevices = "Aucun poste disponible actuellement",
        thermalPrinter = "Imprimante Thermique (BT)",
        paperWidth = "Largeur papier",
        pairedPrinters = "Imprimantes appairées",
        noPairedPrinters = "Aucun appareil Bluetooth appairé",
        printThermal = "Imprimer ticket",
        payAndPrint = "Payer & Imprimer",
        testPrint = "Impression test",
        printerConnected = "Enregistrée",
        printerNotSelected = "Aucune imprimante sélectionnée",
        printerPermissionNeeded = "Autorisez le Bluetooth pour voir les imprimantes",
        printSuccess = "Ticket envoyé à l'imprimante",
        printFailed = "Échec d'impression — vérifiez l'imprimante",
        bluetoothOff = "Activez d'abord le Bluetooth",
        refreshDevices = "Actualiser",
        securityAndBackup = "Sauvegarde Auto & Verrouillage",
        autoBackupDaily = "Sauvegarde quotidienne auto",
        autoBackupDesc = "Enregistre automatiquement 1 copie/jour (garde les 7 dernières)",
        lastAutoBackupLabel = "Dernière copie auto",
        appLockTitle = "Verrouillage PIN optionnel",
        appLockDesc = "Demander le code PIN au retour dans l'application",
        lockImmediate = "Immédiat",
        lock1Min = "1 min",
        lock5Min = "5 min",
        appLockedSubtitle = "Entrez votre code PIN pour reprendre",
        paymentDebt = "Dette",
        selectCustomerForDebt = "Choisissez un client pour la dette"
    )

    private val arabicStrings = AppStrings(
        language = AppLanguage.AR,
        appTitle = "سايبر أرينا",
        standaloneBadge = "وضع مستقل",
        ok = "موافق", cancel = "إلغاء", save = "حفظ", delete = "حذف", edit = "تعديل", add = "إضافة",
        close = "إغلاق", confirm = "تأكيد", search = "بحث...", all = "الكل", guest = "ضيف",
        noData = "لا توجد بيانات", permissionDenied = "ليس لديك صلاحية لهذا الإجراء", currencySuffix = "دج",
        navHome = "الرئيسية", navDevices = "الأجهزة", navSessions = "الجلسات", navCashier = "الصندوق", navMore = "المزيد",
        loginTitle = "سايبر أرينا موبايل",
        loginSubtitle = "نظام إدارة قاعات الألعاب دون إنترنت",
        username = "اسم المستخدم", password = "كلمة المرور", rememberLogin = "تذكر اسم المستخدم",
        signIn = "تسجيل الدخول", pinTab = "رمز PIN", passwordTab = "كلمة المرور",
        enterPin = "أدخل رمز PIN من 4 أرقام", invalidCredentials = "رمز PIN غير صحيح أو الحساب معطل",
        demoAccountsHint = "حسابات تجريبية: owner / admin123 (PIN 1111) · cashier / cash123 (PIN 2222) · tech / tech123 (PIN 3333)",
        logout = "تسجيل الخروج",
        todayRevenue = "مداخيل اليوم", activeSessions = "الجلسات النشطة", availableDevices = "متاح",
        occupiedDevices = "مشغول", todayExpenses = "المصاريف", netProfit = "صافي الربح",
        revenueLast7Days = "المداخيل · آخر 7 أيام", hourlyActivity = "النشاط بالساعة (24سا)", topDevices = "الأجهزة الأكثر استخداماً",
        quickActions = "إجراءات سريعة", startSession = "بدء جلسة", addCustomer = "إضافة زبون",
        newSale = "عملية بيع", addExpense = "إضافة مصروف", viewDevices = "عرض الأجهزة", recentActivity = "النشاط الأخير",
        devicesTitle = "الأجهزة", addDevice = "إضافة جهاز", editDevice = "تعديل الجهاز",
        deviceCode = "رمز الجهاز", deviceName = "اسم الجهاز", hourlyRate = "السعر بالساعة",
        zone = "المنطقة", deviceType = "النوع", specs = "المواصفات",
        setMaintenance = "صيانة", setAvailable = "تعيين متاح",
        statusAvailable = "متاح", statusOccupied = "مشغول", statusReserved = "محجوز",
        statusMaintenance = "صيانة", statusDisabled = "معطل",
        sessionsTitle = "الجلسات", liveTab = "النشطة", historyTab = "السجل",
        sessionTypeOpen = "مفتوحة", sessionTypePrepaid = "مسبقة الدفع", sessionTypeFixed = "ثابتة",
        pause = "إيقاف مؤقت", resume = "استئناف", extend = "تمديد", endSession = "إنهاء ودفع",
        elapsed = "الوقت المنقضي", remaining = "المتبقي", currentCost = "التكلفة الحالية",
        durationMinutes = "المدة (دقيقة)", prepaidAmount = "المبلغ المسبق (دج)",
        expiredAlert = "انتهى الوقت", expiringSoon = "ينتهي قريباً",
        cashierTitle = "نقطة البيع", cart = "السلة", subtotal = "المجموع الفرعي", discount = "الخصم",
        total = "الإجمالي", cashReceived = "المبلغ المدفوع", changeDue = "الباقي للزبون",
        checkout = "تأكيد الدفع", receiptTitle = "وصل الدفع", paymentCash = "نقداً",
        paymentCard = "إلكتروني", emptyCart = "السلة فارغة. اضغط على منتج للإضافة.",
        transactionsTab = "المبيعات", productsTab = "المنتجات",
        moreTitle = "الإدارة", customers = "الزبائن", inventory = "المخزون",
        finance = "المالية", reservations = "الحجوزات", employees = "الموظفون",
        maintenance = "الصيانة", reports = "التقارير", settings = "الإعدادات",
        notifications = "الإشعارات", auditLogs = "سجل التدقيق",
        fullName = "الاسم الكامل", phone = "رقم الهاتف", notes = "ملاحظات",
        loyaltyPoints = "نقاط الولاء", totalSpent = "إجمالي الإنفاق", totalSessionsLabel = "الجلسات",
        addProduct = "إضافة منتج", barcode = "الباركود", purchasePrice = "سعر الشراء",
        sellingPrice = "سعر البيع", quantity = "الكمية", minStock = "الحد الأدنى",
        lowStockAlert = "مخزون منخفض", restock = "تزويد المخزون", negativeStockBlocked = "المخزون غير كافٍ",
        cashRegister = "الصندوق", registerOpen = "مفتوح", registerClosed = "مغلق",
        openRegister = "فتح الصندوق", closeRegister = "إغلاق الصندوق", openingBalance = "الرصيد الافتتاحي",
        expectedBalance = "الرصيد المتوقع", countedCash = "النقد المحسوب", deposit = "إيداع",
        withdrawal = "سحب", refund = "استرجاع", periodToday = "اليوم", periodWeek = "الأسبوع",
        periodMonth = "الشهر", periodAll = "الكل",
        newReservation = "حجز جديد", startTime = "وقت البدء (24سا)",
        confirmAction = "تأكيد", cancelAction = "إلغاء",
        overlapBlocked = "هذا الجهاز محجوز بالفعل في نفس التوقيت",
        roleLabel = "الدور", activeLabel = "نشط", addEmployee = "إضافة موظف",
        reportIssue = "تسجيل عطل", resolveIssue = "تم الحل",
        exportCsv = "تصدير CSV", exportPdf = "تصدير PDF", backupJson = "نسخ احتياطي", restoreJson = "استعادة النسخة",
        businessName = "اسم القاعة", languageLabel = "اللغة", billingRounding = "تقريب الفوترة",
        minCharge = "الحد الأدنى (دج)", desktopSyncTitle = "مزامنة نسخة ويندوز",
        desktopSyncDesc = "التطبيق يعمل في وضع مستقل دون إنترنت. قاعدة بيانات SQLite جاهزة للمزامنة المحلية مستقبلاً.",
        markAllRead = "تحديد الكل كمقروء",
        deleteAllData = "حذف كل المعلومات",
        deleteAllConfirmTitle = "حذف جميع بيانات التطبيق؟",
        deleteAllConfirmDesc = "سيتم حذف كل الأجهزة، الجلسات، المبيعات، المنتجات، الزبائن، المصاريف، الحجوزات، السجلات وجميع الموظفين نهائياً. يبقى فقط حساب المالك (رمز PIN).",
        restoreSuccess = "تمت استعادة النسخة الاحتياطية بنجاح",
        backupListTitle = "النسخ الاحتياطية المحفوظة",
        noBackupsFound = "لا توجد نسخ احتياطية بعد",
        wipeDone = "تم حذف كل البيانات والموظفين (ما عدا المالك)",
        deleteEmployee = "حذف الموظف",
        deleteEmployeeConfirmTitle = "حذف هذا الموظف؟",
        deleteEmployeeConfirmDesc = "سيتم حذف حساب الموظف نهائياً، مع الاحتفاظ بسجل المبيعات والجلسات السابقة تحت حساب المالك.",
        employeeDeleted = "تم حذف الموظف",
        days7 = "7 أيام",
        days14 = "14 يوم",
        days30 = "30 يوم",
        revenueMix = "توزيع المداخيل",
        profitMargin = "هامش الربح",
        avgTicket = "متوسط العملية",
        sessionsCountLabel = "الجلسات",
        salesCountLabel = "المبيعات",
        tapBarHint = "اضغط على أي عمود يومي لعرض أرقامه التفصيلية",
        selectedDayDetails = "اليوم المحدد",
        dailyOverview = "المداخيل والمصاريف اليومية",
        deviceRevenueTitle = "أداء الأجهزة والطاولات",
        paymentMethodsTitle = "طرق الدفع",
        employeePerformance = "أداء الموظفين",
        debts = "الديون",
        debtBalance = "مبلغ الدين",
        totalDebts = "إجمالي الديون",
        debtorsCount = "عدد المدينين",
        debtorsTab = "عليهم دين",
        debtHistoryTab = "سجل الديون",
        addDebt = "إضافة دين",
        payDebt = "تسديد",
        payFull = "تسديد الكل",
        debtReason = "السبب / ملاحظة",
        debtRecorded = "تم تسجيل الدين بنجاح",
        debtPaymentRecorded = "تم تسجيل تسديد الدين بنجاح",
        noDebt = "بلا دين",
        debtAmountInvalid = "أدخل مبلغاً صحيحاً أكبر من الصفر",
        debtOverpaymentBlocked = "المبلغ أكبر من الدين المتبقي",
        notificationsPopupDesc = "إظهار نافذة منبثقة من الهاتف مع صوت واهتزاز",
        testNotification = "تجربة الإشعار",
        testNotificationTitle = "تنبيه سايبر أرينا",
        testNotificationBody = "الإشعارات المنبثقة تعمل بنجاح على هاتفك.",
        testNotificationSent = "تم إرسال إشعار تجريبي",
        notificationPermissionDenied = "يرجى تفعيل صلاحية الإشعارات من إعدادات الهاتف",
        ordersLabel = "الطلبات",
        addOrder = "إضافة طلب",
        attachToSession = "ربط بجلسة نشطة",
        orderAddedToSession = "تمت إضافة الطلب لحساب الجلسة",
        orderRemoved = "تم حذف الطلب واسترجاع الكمية للمخزون",
        transferDevice = "نقل الجهاز",
        selectTargetDevice = "اختر الجهاز الجديد",
        sessionTransferred = "تم نقل اللاعب إلى الجهاز الجديد",
        transferredBadge = "تم النقل",
        previousPlayCost = "الأجهزة السابقة",
        playCostLabel = "وقت اللعب",
        noAvailableDevices = "لا توجد أجهزة متاحة حالياً",
        thermalPrinter = "طابعة حرارية (بلوتوث)",
        paperWidth = "عرض الورق",
        pairedPrinters = "الطابعات المقترنة",
        noPairedPrinters = "لا توجد أجهزة بلوتوث مقترنة",
        printThermal = "طباعة حرارية",
        payAndPrint = "دفع وطباعة",
        testPrint = "طباعة تجريبية",
        printerConnected = "محفوظة",
        printerNotSelected = "لم يتم اختيار طابعة",
        printerPermissionNeeded = "يرجى تفعيل صلاحية البلوتوث لعرض الطابعات",
        printSuccess = "تم إرسال الوصل إلى الطابعة الحرارية",
        printFailed = "تعذرت الطباعة — تأكد من تشغيل الطابعة والاتصال",
        bluetoothOff = "يرجى تشغيل البلوتوث أولاً",
        refreshDevices = "تحديث",
        securityAndBackup = "النسخ التلقائي وقفل التطبيق",
        autoBackupDaily = "نسخة احتياطية يومية تلقائية",
        autoBackupDesc = "تحفظ نسخة تلقائياً يومياً (تحتفظ بآخر 7 نسخ)",
        lastAutoBackupLabel = "آخر نسخة تلقائية",
        appLockTitle = "قفل اختياري برمز PIN",
        appLockDesc = "طلب رمز PIN عند العودة للتطبيق بعد الخروج",
        lockImmediate = "فوراً",
        lock1Min = "1 دقيقة",
        lock5Min = "5 دقائق",
        appLockedSubtitle = "أدخل رمز PIN المكون من 4 أرقام للمتابعة",
        paymentDebt = "دين",
        selectCustomerForDebt = "اختر زبوناً لتسجيل الدين"
    )
}

object ArenaFormatters {
    private val dzSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ' '
        decimalSeparator = '.'
        zeroDigit = '0'
        minusSign = '-'
    }
    private val amountFormatter = DecimalFormat("#,##0", dzSymbols)
    private val exactAmountFormatter = DecimalFormat("#,##0.00", dzSymbols)
    private val decimalFormatter = DecimalFormat("#,##0.0", dzSymbols)

    /**
     * Wraps numeric/code tokens with Unicode Left-to-Right Isolate (\u2066...\u2069)
     * so signs, thousands separators, colons, slashes, and dates never mirror in Arabic RTL.
     */
    fun ltr(text: String): String = "\u2066$text\u2069"

    fun formatNumber(value: Number): String = ltr(amountFormatter.format(value))

    fun formatDzd(amount: Double, currencySuffix: String = "DZD"): String {
        val num = amountFormatter.format(amount)
        return if (currencySuffix == "دج") {
            "${ltr(num)} $currencySuffix"
        } else {
            ltr("$num $currencySuffix")
        }
    }

    /**
     * Formats exact amounts with 2 decimal places (e.g., 12.50 دج) so live per-second
     * session billing updates accurately every second.
     */
    fun formatExactDzd(amount: Double, currencySuffix: String = "DZD"): String {
        val num = exactAmountFormatter.format(amount)
        return if (currencySuffix == "دج") {
            "${ltr(num)} $currencySuffix"
        } else {
            ltr("$num $currencySuffix")
        }
    }

    fun formatSignedDzd(amount: Double, currencySuffix: String = "DZD"): String {
        val prefix = when {
            amount > 0 -> "+"
            amount < 0 -> "-"
            else -> ""
        }
        val num = amountFormatter.format(kotlin.math.abs(amount))
        return if (currencySuffix == "دج") {
            "${ltr("$prefix$num")} $currencySuffix"
        } else {
            ltr("$prefix$num $currencySuffix")
        }
    }

    fun formatCompact(value: Double): String {
        val abs = kotlin.math.abs(value)
        val sign = if (value < 0) "-" else ""
        return ltr(
            when {
                abs >= 1_000_000 -> "${decimalFormatter.format(abs / 1_000_000.0)}M"
                abs >= 1_000 -> "${decimalFormatter.format(abs / 1_000.0)}K"
                else -> amountFormatter.format(value)
            }.let { if (abs >= 1_000 && sign.isNotEmpty()) "$sign$it" else it }
        )
    }

    fun formatPercent(percent: Double): String = ltr("${decimalFormatter.format(percent)}%")

    fun formatTime24(epochMs: Long): String {
        return ltr(SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMs)))
    }

    fun formatDayMonth(epochMs: Long): String {
        return ltr(SimpleDateFormat("dd/MM", Locale.US).format(Date(epochMs)))
    }

    fun formatDateLocal(epochMs: Long, language: AppLanguage): String {
        val pattern = when (language) {
            AppLanguage.AR -> "dd/MM/yyyy"
            AppLanguage.FR -> "dd/MM/yyyy"
            AppLanguage.EN -> "dd MMM yyyy"
        }
        val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.US
        return ltr(SimpleDateFormat(pattern, locale).format(Date(epochMs)))
    }

    fun formatDateTime24(epochMs: Long, language: AppLanguage): String {
        return ltr("${SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(epochMs))} · ${SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMs))}")
    }
}
