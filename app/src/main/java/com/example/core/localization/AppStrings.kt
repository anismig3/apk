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
    val wipeDone: String
) {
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
        deleteAllConfirmDesc = "This permanently deletes all devices, sessions, sales, products, customers, expenses, reservations, and logs. Staff roles and your Owner PIN stay intact.",
        restoreSuccess = "Backup restored successfully",
        backupListTitle = "Saved Backups",
        noBackupsFound = "No backup files yet",
        wipeDone = "All data cleared — app is now empty"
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
        deleteAllConfirmDesc = "Supprime définitivement tous les postes, sessions, ventes, produits, clients, dépenses, réservations et journaux. Votre compte Propriétaire (PIN) est conservé.",
        restoreSuccess = "Sauvegarde restaurée avec succès",
        backupListTitle = "Sauvegardes enregistrées",
        noBackupsFound = "Aucune sauvegarde trouvée",
        wipeDone = "Toutes les données ont été supprimées"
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
        deleteAllConfirmDesc = "سيتم حذف كل الأجهزة، الجلسات، المبيعات، المنتجات، الزبائن، المصاريف، الحجوزات والسجلات نهائياً ليعود التطبيق فارغاً تماماً (مع إبقاء رمز PIN الخاص بالمالك).",
        restoreSuccess = "تمت استعادة النسخة الاحتياطية بنجاح",
        backupListTitle = "النسخ الاحتياطية المحفوظة",
        noBackupsFound = "لا توجد نسخ احتياطية بعد",
        wipeDone = "تم حذف كل البيانات — التطبيق فارغ الآن"
    )
}

object ArenaFormatters {
    private val dzSymbols = DecimalFormatSymbols(Locale.FRANCE).apply {
        groupingSeparator = ' '
        decimalSeparator = '.'
    }
    private val amountFormatter = DecimalFormat("#,##0", dzSymbols)

    fun formatDzd(amount: Double, currencySuffix: String = "DZD"): String {
        return "${amountFormatter.format(amount)} $currencySuffix"
    }

    fun formatTime24(epochMs: Long): String {
        return SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(epochMs))
    }

    fun formatDateLocal(epochMs: Long, language: AppLanguage): String {
        val pattern = when (language) {
            AppLanguage.AR -> "yyyy/MM/dd"
            AppLanguage.FR -> "dd/MM/yyyy"
            AppLanguage.EN -> "dd MMM yyyy"
        }
        val locale = when (language) {
            AppLanguage.AR -> Locale("ar", "DZ")
            AppLanguage.FR -> Locale("fr", "DZ")
            AppLanguage.EN -> Locale.ENGLISH
        }
        return SimpleDateFormat(pattern, locale).format(Date(epochMs))
    }

    fun formatDateTime24(epochMs: Long, language: AppLanguage): String {
        return "${formatDateLocal(epochMs, language)} · ${formatTime24(epochMs)}"
    }
}
