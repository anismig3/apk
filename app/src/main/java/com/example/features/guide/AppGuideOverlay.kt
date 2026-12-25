package com.example.features.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.core.model.AppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class GuideSlide(
    val title: String,
    val subtitle: String,
    val accent: Color,
    val badge: String,
    val highlights: List<Pair<ImageVector, String>>,
    val demo: @Composable (currency: String) -> Unit
)

@Composable
fun AppGuideOverlay(
    language: AppLanguage,
    currency: String,
    onFinish: () -> Unit
) {
    BackHandler(onBack = onFinish)

    val slides = remember(language) { buildSlides(language) }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    val isLast = pagerState.currentPage == slides.lastIndex
    val skipText = when (language) {
        AppLanguage.AR -> "تخطي"
        AppLanguage.FR -> "Passer"
        AppLanguage.EN -> "Skip"
    }
    val nextText = when (language) {
        AppLanguage.AR -> "التالي"
        AppLanguage.FR -> "Suivant"
        AppLanguage.EN -> "Next"
    }
    val startText = when (language) {
        AppLanguage.AR -> "ابدأ الآن"
        AppLanguage.FR -> "Commencer"
        AppLanguage.EN -> "Start Now"
    }
    val headerLabel = when (language) {
        AppLanguage.AR -> "جولة تفاعلية داخل التطبيق"
        AppLanguage.FR -> "Guide interactif"
        AppLanguage.EN -> "Interactive App Tour"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgPrimary, BgSecondary, BgPrimary)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Tour pill + Skip button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AccentViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentCyanBright, modifier = Modifier.size(16.dp))
                        Text(headerLabel, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("guide_skip_button")
                ) {
                    Text(skipText, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }

            // Swipeable animated pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) { page ->
                val slide = slides[page]
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val scale = lerp(0.88f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                val alpha = lerp(0.45f, 1f, 1f - pageOffset.coerceIn(0f, 1f))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Animated custom visual demo stage
                    slide.demo(currency)

                    Spacer(Modifier.height(22.dp))

                    // Step badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = slide.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = slide.badge,
                            style = MonoTextStyle.copy(fontSize = 11.sp, color = slide.accent, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(Modifier.height(18.dp))

                    // Visual icon-pill highlights
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slide.highlights.forEach { (icon, label) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(slide.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = slide.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Animated capsule progress dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                repeat(slides.size) { i ->
                    val active = i == pagerState.currentPage
                    val w by animateDpAsState(if (active) 26.dp else 8.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dot_w")
                    val c by animateColorAsState(if (active) slides[pagerState.currentPage].accent else BorderSubtle, label = "dot_c")
                    Box(modifier = Modifier.height(8.dp).width(w).clip(CircleShape).background(c))
                }
            }

            Spacer(Modifier.height(6.dp))

            // Bottom Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedIconButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        modifier = Modifier.size(52.dp).testTag("guide_prev_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous", tint = TextPrimary)
                    }
                }
                Button(
                    onClick = {
                        if (isLast) onFinish()
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("guide_next_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) StatusSuccess else AccentViolet
                    )
                ) {
                    Text(
                        text = if (isLast) startText else nextText,
                        color = if (isLast) BgPrimary else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Default.RocketLaunch else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (isLast) BgPrimary else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun buildSlides(lang: AppLanguage): List<GuideSlide> = when (lang) {
    AppLanguage.AR -> listOf(
        GuideSlide(
            title = "لوحة التحكم الرئيسية",
            subtitle = "ملخص حي ومباشر لصالة الألعاب لحظة بلحظة",
            accent = AccentViolet,
            badge = "01 / 08",
            highlights = listOf(
                Icons.Default.TrendingUp to "المداخيل، المصاريف، وصافي الربح اليومي مباشرة",
                Icons.Default.Bolt to "إجراءات سريعة لبدء جلسة أو بيع منتج أو تسجيل مصروف",
                Icons.Default.NotificationsActive to "تنبيهات فورية عند انتهاء الوقت أو نقص المخزون"
            ),
            demo = { DashboardGuideDemo(it) }
        ),
        GuideSlide(
            title = "الأجهزة والطاولات (PC · PS · بلياردو)",
            subtitle = "تحكم كامل بحالة كل جهاز وطاولة مع مؤشرات لونية واضحة",
            accent = StatusSuccess,
            badge = "02 / 08",
            highlights = listOf(
                Icons.Default.Computer to "كمبيوترات، بلايستيشن 4/5، وطاولات بلياردو مخصصة",
                Icons.Default.PlayArrow to "ابدأ جلسة مباشرة أو غيّر حالة الجهاز للصيانة بلمسة",
                Icons.Default.EventAvailable to "إضافة وتعديل الأجهزة والأسعار بالساعة في أي وقت"
            ),
            demo = { DevicesGuideDemo() }
        ),
        GuideSlide(
            title = "الجلسات والمؤقتات الدقيقة",
            subtitle = "حساب تلقائي وموثوق بالاعتماد على الوقت الحقيقي دون خطأ",
            accent = AccentCyanBright,
            badge = "03 / 08",
            highlights = listOf(
                Icons.Default.Timer to "أنواع متعددة: جلسة مفتوحة، مسبقة الدفع، أو بمدة ثابتة",
                Icons.Default.Pause to "إيقاف مؤقت، استئناف، وتمديد الوقت مع تحديث الفاتورة",
                Icons.Default.Paid to "إنهاء ودفع سريع مع دعم الخصومات وحساب الباقي"
            ),
            demo = { SessionsGuideDemo() }
        ),
        GuideSlide(
            title = "الصندوق وماسح الباركود POS",
            subtitle = "نقطة بيع سريعة بالكاميرا أو قارئ USB/Bluetooth",
            accent = AccentVioletBright,
            badge = "04 / 08",
            highlights = listOf(
                Icons.Default.QrCodeScanner to "مسح متتابع يضيف المنتج ويزيد الكمية تلقائياً",
                Icons.Default.Print to "طباعة وصولات البيع وملصقات باركود EAN-13 جاهزة",
                Icons.Default.VerifiedUser to "خصم فوري من المخزون ومنع تكرار الفواتير أو البيع بالسالب"
            ),
            demo = { CashierGuideDemo() }
        ),
        GuideSlide(
            title = "المخزون والزبائن ونقاط الولاء",
            subtitle = "راقب الكميات والأرباح واحتفظ بولاء زبائنك بسهولة",
            accent = StatusWarning,
            badge = "05 / 08",
            highlights = listOf(
                Icons.Default.Inventory2 to "توليد باركود داخلي، صور للمنتجات، وتنبيهات النفاد",
                Icons.Default.History to "سجل كامل لكل حركة شراء وتزويد ومبيع",
                Icons.Default.Star to "ملف لكل زبون مع إجمالي الإنفاق والجلسات ونقاط الولاء"
            ),
            demo = { InventoryCustomersGuideDemo() }
        ),
        GuideSlide(
            title = "المالية وصندوق الكاشير",
            subtitle = "إدارة يومية دقيقة للنقد والمداخيل والمصاريف",
            accent = StatusSuccess,
            badge = "06 / 08",
            highlights = listOf(
                Icons.Default.PointOfSale to "فتح وإغلاق الصندوق اليومي مع حساب الفروقات آلياً",
                Icons.Default.ReceiptLong to "تسجيل المصاريف والإيداعات والسحوبات باللحظة",
                Icons.Default.Lock to "ربط تلقائي بكل جلسة أو عملية بيع نقدية"
            ),
            demo = { FinanceGuideDemo() }
        ),
        GuideSlide(
            title = "التقارير التفاعلية الاحترافية",
            subtitle = "اضغط على أي عمود يومي لمشاهدة أرقامه التفصيلية فوراً",
            accent = AccentCyanBright,
            badge = "07 / 08",
            highlights = listOf(
                Icons.Default.BarChart to "أعمدة بيانية تفاعلية للمداخيل والمصاريف (7 / 14 / 30 يوم)",
                Icons.Default.PieChart to "مخطط دائري يوضح نسبة الجلسات من مبيعات الصندوق",
                Icons.Default.PictureAsPdf to "تصدير التقارير بصيغتي PDF و CSV جاهزتين للمشاركة"
            ),
            demo = { ReportsGuideDemo(it) }
        ),
        GuideSlide(
            title = "الموظفون، النسخ الاحتياطي، والإعدادات",
            subtitle = "أمان كامل برمز PIN لكل موظف وحماية بياناتك بدون إنترنت",
            accent = AccentVioletBright,
            badge = "08 / 08",
            highlights = listOf(
                Icons.Default.Badge to "إضافة/حذف الموظفين وتغيير رمز PIN وصلاحيات كل دور",
                Icons.Default.Backup to "نسخ احتياطي واستعادة فعلية كاملة بصيغة JSON",
                Icons.Default.DeleteForever to "خيار تفريغ كامل للتطبيق والموظفين (مع بقاء المالك فقط)"
            ),
            demo = { SettingsSecurityGuideDemo() }
        )
    )

    AppLanguage.FR -> listOf(
        GuideSlide(
            title = "Tableau de bord en direct",
            subtitle = "Pilotez toute votre salle gaming en un coup d'œil",
            accent = AccentViolet, badge = "01 / 08",
            highlights = listOf(
                Icons.Default.TrendingUp to "Revenus, dépenses et bénéfice net en temps réel",
                Icons.Default.Bolt to "Actions rapides : session, vente POS ou dépense",
                Icons.Default.NotificationsActive to "Alertes automatiques de fin de session et stock bas"
            ),
            demo = { DashboardGuideDemo(it) }
        ),
        GuideSlide(
            title = "Postes Gaming & Billard",
            subtitle = "Suivez chaque PC, PlayStation et table de billard",
            accent = StatusSuccess, badge = "02 / 08",
            highlights = listOf(
                Icons.Default.Computer to "PC, PS4/PS5 et tables de billard configurables",
                Icons.Default.PlayArrow to "Démarrage rapide et mise en maintenance en 1 clic",
                Icons.Default.EventAvailable to "Tarifs horaires et zones personnalisables"
            ),
            demo = { DevicesGuideDemo() }
        ),
        GuideSlide(
            title = "Sessions & Chronomètres",
            subtitle = "Facturation précise basée sur l'horodatage réel",
            accent = AccentCyanBright, badge = "03 / 08",
            highlights = listOf(
                Icons.Default.Timer to "Modes Ouverte, Prépayée et Durée fixe",
                Icons.Default.Pause to "Pause, reprise et prolongation avec recalcul instantané",
                Icons.Default.Paid to "Encaissement rapide avec remises et rendu monnaie"
            ),
            demo = { SessionsGuideDemo() }
        ),
        GuideSlide(
            title = "Caisse & Scanner Code-barres",
            subtitle = "Encaissement ultra-rapide par caméra ou lecteur USB/BT",
            accent = AccentVioletBright, badge = "04 / 08",
            highlights = listOf(
                Icons.Default.QrCodeScanner to "Scan continu avec incrément automatique de quantité",
                Icons.Default.Print to "Tickets de caisse PDF et étiquettes EAN-13 imprimables",
                Icons.Default.VerifiedUser to "Déstockage instantané et protection anti-doublon"
            ),
            demo = { CashierGuideDemo() }
        ),
        GuideSlide(
            title = "Inventaire & Fidélité Clients",
            subtitle = "Maîtrisez vos marges et fidélisez vos joueurs",
            accent = StatusWarning, badge = "05 / 08",
            highlights = listOf(
                Icons.Default.Inventory2 to "Générateur EAN-13, photos produits et seuils d'alerte",
                Icons.Default.History to "Historique complet des entrées et sorties de stock",
                Icons.Default.Star to "Points de fidélité et total dépensé par client"
            ),
            demo = { InventoryCustomersGuideDemo() }
        ),
        GuideSlide(
            title = "Finances & Caisse journalière",
            subtitle = "Suivez chaque dinar entré et sorti en toute transparence",
            accent = StatusSuccess, badge = "06 / 08",
            highlights = listOf(
                Icons.Default.PointOfSale to "Ouverture/clôture de caisse avec écart automatique",
                Icons.Default.ReceiptLong to "Suivi des dépenses, dépôts et retraits",
                Icons.Default.Lock to "Enregistrement automatique des paiements en espèces"
            ),
            demo = { FinanceGuideDemo() }
        ),
        GuideSlide(
            title = "Rapports & Graphiques interactifs",
            subtitle = "Touchez une colonne pour afficher les chiffres exacts du jour",
            accent = AccentCyanBright, badge = "07 / 08",
            highlights = listOf(
                Icons.Default.BarChart to "Histogramme interactif Revenus vs Dépenses (7/14/30J)",
                Icons.Default.PieChart to "Graphique circulaire Sessions vs Ventes POS",
                Icons.Default.PictureAsPdf to "Export instantané en PDF et CSV"
            ),
            demo = { ReportsGuideDemo(it) }
        ),
        GuideSlide(
            title = "Équipe, Sauvegardes & Sécurité",
            subtitle = "Accès PIN par rôle et base SQLite 100% hors-ligne",
            accent = AccentVioletBright, badge = "08 / 08",
            highlights = listOf(
                Icons.Default.Badge to "Ajout/suppression d'employés et gestion des codes PIN",
                Icons.Default.Backup to "Sauvegarde et restauration JSON complètes",
                Icons.Default.DeleteForever to "Réinitialisation complète (compte Propriétaire conservé)"
            ),
            demo = { SettingsSecurityGuideDemo() }
        )
    )

    AppLanguage.EN -> listOf(
        GuideSlide(
            title = "Live Command Dashboard",
            subtitle = "Track your entire gaming arena in real time",
            accent = AccentViolet, badge = "01 / 08",
            highlights = listOf(
                Icons.Default.TrendingUp to "Instant revenue, expenses, and net profit tiles",
                Icons.Default.Bolt to "Quick actions for sessions, POS sales, and expenses",
                Icons.Default.NotificationsActive to "Automatic expiry and low-stock alert notifications"
            ),
            demo = { DashboardGuideDemo(it) }
        ),
        GuideSlide(
            title = "Devices & Billiard Tables",
            subtitle = "Visual status control across PCs, consoles, and billiards",
            accent = StatusSuccess, badge = "02 / 08",
            highlights = listOf(
                Icons.Default.Computer to "Support for PC, PS4/PS5, Xbox, and Billiard tables",
                Icons.Default.PlayArrow to "Start sessions or toggle maintenance in one tap",
                Icons.Default.EventAvailable to "Custom hourly rates and zone organization"
            ),
            demo = { DevicesGuideDemo() }
        ),
        GuideSlide(
            title = "Timestamp Session Timers",
            subtitle = "Zero-drift billing engine powered by real timestamps",
            accent = AccentCyanBright, badge = "03 / 08",
            highlights = listOf(
                Icons.Default.Timer to "Open, Prepaid, and Fixed-duration modes",
                Icons.Default.Pause to "Pause, resume, and extend time seamlessly",
                Icons.Default.Paid to "Fast checkout with discounts and change calculation"
            ),
            demo = { SessionsGuideDemo() }
        ),
        GuideSlide(
            title = "Barcode Scanner POS",
            subtitle = "Lightning-fast camera or USB/Bluetooth checkout",
            accent = AccentVioletBright, badge = "04 / 08",
            highlights = listOf(
                Icons.Default.QrCodeScanner to "Continuous scan auto-adds and increments quantity",
                Icons.Default.Print to "Printable PDF receipts and EAN-13 barcode labels",
                Icons.Default.VerifiedUser to "Live stock deduction and duplicate-sale protection"
            ),
            demo = { CashierGuideDemo() }
        ),
        GuideSlide(
            title = "Inventory & Customer Loyalty",
            subtitle = "Monitor profit margins and reward repeat players",
            accent = StatusWarning, badge = "05 / 08",
            highlights = listOf(
                Icons.Default.Inventory2 to "Internal barcode generator, photos, and low-stock alerts",
                Icons.Default.History to "Complete movement history for every restock and sale",
                Icons.Default.Star to "Customer spending totals and loyalty points"
            ),
            demo = { InventoryCustomersGuideDemo() }
        ),
        GuideSlide(
            title = "Finance & Cash Register",
            subtitle = "Daily drawer accountability with automatic balancing",
            accent = StatusSuccess, badge = "06 / 08",
            highlights = listOf(
                Icons.Default.PointOfSale to "Open and close register shifts with discrepancy tracking",
                Icons.Default.ReceiptLong to "Record expenses, deposits, and withdrawals easily",
                Icons.Default.Lock to "Cash sales and sessions sync into the open drawer"
            ),
            demo = { FinanceGuideDemo() }
        ),
        GuideSlide(
            title = "Interactive Pro Reports",
            subtitle = "Tap any daily bar to reveal exact figures instantly",
            accent = AccentCyanBright, badge = "07 / 08",
            highlights = listOf(
                Icons.Default.BarChart to "Interactive Revenue vs Expense bars (7 / 14 / 30 days)",
                Icons.Default.PieChart to "Donut chart splitting Sessions and POS sales",
                Icons.Default.PictureAsPdf to "One-tap PDF and CSV report exports"
            ),
            demo = { ReportsGuideDemo(it) }
        ),
        GuideSlide(
            title = "Staff, Backups & Safe Reset",
            subtitle = "Role-based PIN security and 100% offline SQLite storage",
            accent = AccentVioletBright, badge = "08 / 08",
            highlights = listOf(
                Icons.Default.Badge to "Add/delete employees and reset 4-digit PINs safely",
                Icons.Default.Backup to "Full JSON backup & atomic restore anytime",
                Icons.Default.DeleteForever to "Full wipe clears data & staff (keeps Owner only)"
            ),
            demo = { SettingsSecurityGuideDemo() }
        )
    )
}
