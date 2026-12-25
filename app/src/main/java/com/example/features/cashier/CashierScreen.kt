package com.example.features.cashier

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.barcode.BarcodeGenerator
import com.example.core.barcode.LabelAndReceiptPrinter
import com.example.core.database.ProductEntity
import com.example.core.database.TransactionEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.PaymentMethod
import com.example.core.repository.CartLine
import com.example.features.barcode.BarcodeScannerDialog
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState
import com.example.viewmodel.ScanFeedbackState

@Composable
fun CashierScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    cart: List<CartLine>,
    lastReceipt: TransactionEntity?,
    scanFeedback: ScanFeedbackState?,
    scanBeepEnabled: Boolean,
    checkoutInFlight: Boolean,
    canApplyDiscount: Boolean,
    onToggleBeep: (Boolean) -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onUpdateCartQty: (Long, Int) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onCancelSaleWithReason: (String) -> Unit,
    onCheckout: (Double, PaymentMethod, Double, Long?) -> Unit,
    onDismissReceipt: () -> Unit,
    onPrintReceipt: (TransactionEntity, (java.io.File) -> Unit) -> Unit,
    onAttachCartToSession: (Long) -> Unit,
    onPrintThermalReceipt: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) } // 0=Cart/Checkout, 1=Catalog, 2=Sales
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Long?>(null) }
    var barcodeBuffer by remember { mutableStateOf("") }
    var showCameraScanner by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val scanFocusRequester = remember { FocusRequester() }
    val categoriesById = remember(data.categories) { data.categories.associateBy { it.id } }

    // Keep USB/Bluetooth HID scanner field focused automatically on POS tab
    LaunchedEffect(tab, showCameraScanner, showCheckoutDialog, showCancelDialog, lastReceipt) {
        if (tab == 0 && !showCameraScanner && !showCheckoutDialog && !showCancelDialog && lastReceipt == null) {
            runCatching { scanFocusRequester.requestFocus() }
        }
    }

    val filteredProducts = remember(data.products, search, selectedCategory) {
        data.products.filter { p ->
            p.active &&
                (selectedCategory == null || p.categoryId == selectedCategory) &&
                (search.isBlank() || p.name.contains(search, true) || p.barcode.contains(search, true))
        }
    }

    val cartCount = cart.sumOf { it.quantity }
    val cartTotal = cart.sumOf { it.product.sellingPriceDzd * it.quantity }

    fun submitBarcodeBuffer() {
        val clean = BarcodeGenerator.normalizeScan(barcodeBuffer)
        barcodeBuffer = ""
        if (clean.isNotEmpty()) {
            onBarcodeScanned(clean)
        }
        runCatching { scanFocusRequester.requestFocus() }
    }

    Scaffold(
        containerColor = BgPrimary,
        bottomBar = {
            if (tab == 0 && cart.isNotEmpty()) {
                Surface(
                    color = CardSurfaceElevated,
                    shadowElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentViolet.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$cartCount item(s)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                ArenaFormatters.formatDzd(cartTotal, currency),
                                style = MonoTextStyle.copy(fontSize = 18.sp, color = StatusSuccess)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StatusDanger.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(0.42f).height(48.dp).testTag("pos_cancel_sale_btn")
                            ) {
                                Text(strings.cancel, color = StatusDanger, maxLines = 1)
                            }
                            Button(
                                onClick = { showCheckoutDialog = true },
                                enabled = !checkoutInFlight,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                modifier = Modifier.weight(0.58f).height(48.dp).testTag("pos_open_cart_btn")
                            ) {
                                Icon(Icons.Default.ShoppingCartCheckout, null, tint = BgPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.checkout, color = BgPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            } else if (tab == 1 && cart.isNotEmpty()) {
                Surface(
                    color = CardSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("$cartCount ${strings.cart}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(ArenaFormatters.formatDzd(cartTotal, currency), style = MonoTextStyle.copy(fontSize = 16.sp, color = StatusSuccess))
                        }
                        Button(
                            onClick = { tab = 0 },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                            modifier = Modifier.height(48.dp)
                        ) { Text(strings.cart) }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.cashierTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleBeep(!scanBeepEnabled) },
                        modifier = Modifier.testTag("pos_beep_toggle")
                    ) {
                        Icon(
                            if (scanBeepEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Scan beep",
                            tint = if (scanBeepEnabled) AccentCyanBright else TextMuted
                        )
                    }
                    IconButton(
                        onClick = { showCameraScanner = true },
                        modifier = Modifier
                            .background(AccentViolet, RoundedCornerShape(12.dp))
                            .testTag("pos_open_camera_scanner_btn")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan barcode", tint = TextPrimary)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Always-ready USB/Bluetooth/Manual barcode input field
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = barcodeBuffer,
                    onValueChange = { incoming ->
                        // Auto-detect Enter / newline / Tab sent by external USB or Bluetooth HID barcode scanners
                        if (incoming.contains('\n') || incoming.contains('\r') || incoming.contains('\t')) {
                            barcodeBuffer = incoming
                            submitBarcodeBuffer()
                        } else {
                            barcodeBuffer = incoming
                        }
                    },
                    placeholder = { Text("Scan barcode (USB/BT) or type...", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, tint = AccentCyanBright) },
                    trailingIcon = {
                        if (barcodeBuffer.isNotEmpty()) {
                            IconButton(onClick = { submitBarcodeBuffer() }) {
                                Icon(Icons.Default.AddShoppingCart, contentDescription = "Add scanned", tint = StatusSuccess)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitBarcodeBuffer() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(scanFocusRequester)
                        .testTag("pos_barcode_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentCyanBright,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = BgSecondary,
                        unfocusedContainerColor = BgSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            // Live Scan Feedback Banner
            scanFeedback?.let { fb ->
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = if (fb.isError) StatusDangerSoft else StatusSuccessSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, if (fb.isError) StatusDanger else StatusSuccess
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = fb.message,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (fb.isError) StatusDanger else StatusSuccess,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            TabRow(selectedTabIndex = tab, containerColor = BgSecondary, contentColor = AccentCyanBright) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("${strings.cart} ($cartCount)") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(strings.productsTab) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("${strings.transactionsTab} (${data.transactions.size})") })
            }
            Spacer(Modifier.height(10.dp))

            when (tab) {
                0 -> {
                    if (cart.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, null, tint = AccentCyanBright, modifier = Modifier.size(54.dp))
                            Text(strings.emptyCart, color = TextSecondary)
                            Button(
                                onClick = { showCameraScanner = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Camera Scanner")
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 132.dp)
                        ) {
                            items(cart, key = { it.product.id }) { line ->
                                val lineSubtotal = line.product.sellingPriceDzd * line.quantity
                                ArenaCard(borderColor = AccentViolet.copy(alpha = 0.35f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ProductThumb(imageUri = line.product.imageUri, name = line.product.name)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                line.product.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                line.product.barcode,
                                                style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted)
                                            )
                                            Text(
                                                "${ArenaFormatters.formatDzd(line.product.sellingPriceDzd, currency)} each",
                                                style = MonoTextStyle.copy(fontSize = 11.sp, color = AccentCyanBright)
                                            )
                                        }
                                        IconButton(onClick = { onRemoveFromCart(line.product.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = StatusDanger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onUpdateCartQty(line.product.id, -1) }) {
                                                Icon(Icons.Default.RemoveCircleOutline, null, tint = StatusWarning, modifier = Modifier.size(22.dp))
                                            }
                                            Text(
                                                line.quantity.toString(),
                                                style = MonoTextStyle.copy(fontSize = 15.sp, color = TextPrimary),
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                            IconButton(onClick = { onUpdateCartQty(line.product.id, 1) }) {
                                                Icon(Icons.Default.AddCircleOutline, null, tint = StatusSuccess, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                        Text(
                                            ArenaFormatters.formatDzd(lineSubtotal, currency),
                                            style = MonoTextStyle.copy(fontSize = 15.sp, color = StatusSuccess)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    ArenaTextField(search, { search = it }, strings.search, leadingIcon = Icons.Default.Search)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text(strings.all) }) }
                        items(data.categories, key = { it.id }) { cat ->
                            FilterChip(selected = selectedCategory == cat.id, onClick = { selectedCategory = cat.id }, label = { Text(cat.name) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
                        items(filteredProducts, key = { it.id }) { product ->
                            val inCart = cart.firstOrNull { it.product.id == product.id }?.quantity ?: 0
                            val lowStock = product.quantity <= product.minStock
                            ArenaCard(
                                onClick = { onAddToCart(product) },
                                borderColor = if (inCart > 0) AccentCyan else if (lowStock) StatusWarning.copy(alpha = 0.45f) else BorderSubtle
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ProductThumb(imageUri = product.imageUri, name = product.name)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(product.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(product.barcode, style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
                                        Text(
                                            "${categoriesById[product.categoryId]?.name ?: ""} · ${strings.quantity}: ${product.quantity}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (lowStock) StatusWarning else TextSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            ArenaFormatters.formatDzd(product.sellingPriceDzd, currency),
                                            style = MonoTextStyle.copy(fontSize = 13.sp, color = AccentCyanBright)
                                        )
                                        if (inCart > 0) StatusPill("x$inCart", AccentVioletBright, dot = false)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (data.transactions.isEmpty()) {
                        EmptyStateView(Icons.Default.ReceiptLong, strings.noData)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(data.transactions, key = { it.id }) { tx ->
                                val cancelled = tx.status == "CANCELLED"
                                ArenaCard(borderColor = if (cancelled) StatusDanger.copy(alpha = 0.45f) else BorderSubtle) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(tx.receiptNumber, style = MonoTextStyle.copy(fontSize = 13.sp, color = TextPrimary))
                                                if (cancelled) StatusPill("CANCELLED", StatusDanger, dot = false)
                                            }
                                            Text(
                                                "${tx.transactionType} · ${tx.paymentMethod} · ${ArenaFormatters.formatDateTime24(tx.createdAt, strings.language)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                            if (cancelled && tx.cancelReason.isNotBlank()) {
                                                Text("Reason: ${tx.cancelReason}", style = MaterialTheme.typography.bodySmall, color = StatusDanger)
                                            } else if (tx.notes.isNotBlank()) {
                                                Text(tx.notes, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                ArenaFormatters.formatDzd(tx.totalDzd, currency),
                                                style = MonoTextStyle.copy(fontSize = 13.sp, color = if (cancelled) StatusDanger else StatusSuccess)
                                            )
                                            IconButton(
                                                onClick = { onPrintThermalReceipt(tx) },
                                                modifier = Modifier.testTag("tx_thermal_print_${tx.id}")
                                            ) {
                                                Icon(Icons.Default.Receipt, contentDescription = strings.printThermal, tint = AccentVioletBright)
                                            }
                                            IconButton(onClick = {
                                                onPrintReceipt(tx) { pdf ->
                                                    LabelAndReceiptPrinter.printPdfFile(context, tx.receiptNumber, pdf)
                                                }
                                            }) {
                                                Icon(Icons.Default.Print, contentDescription = "Print receipt", tint = AccentCyanBright)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCameraScanner) {
        BarcodeScannerDialog(
            title = "POS Barcode Scanner",
            continuousMode = true,
            lastFeedback = scanFeedback?.message,
            isFeedbackError = scanFeedback?.isError == true,
            onDismiss = { showCameraScanner = false },
            onBarcodeDetected = { onBarcodeScanned(it) }
        )
    }

    if (showCheckoutDialog && cart.isNotEmpty()) {
        PosPaymentConfirmDialog(
            strings = strings,
            currency = currency,
            cart = cart,
            customers = data.customers,
            openSessions = data.openSessions,
            devicesById = remember(data.devices) { data.devices.associateBy { it.id } },
            canApplyDiscount = canApplyDiscount,
            checkoutInFlight = checkoutInFlight,
            onDismiss = { showCheckoutDialog = false },
            onAttachToSession = { sessionId ->
                onAttachCartToSession(sessionId)
                showCheckoutDialog = false
            },
            onCheckout = { discount, method, received, custId ->
                onCheckout(discount, method, received, custId)
                showCheckoutDialog = false
            }
        )
    }

    if (showCancelDialog) {
        var reason by remember { mutableStateOf("Customer changed mind") }
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = CardSurface,
            title = { Text("Cancel Sale", color = StatusDanger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Provide a reason for cancelling this sale (logged in audit trail).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    ArenaTextField(reason, { reason = it }, "Reason")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelSaleWithReason(reason)
                        showCancelDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) { Text("Confirm Cancel", color = TextPrimary) }
            },
            dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text(strings.close, color = TextSecondary) } }
        )
    }

    lastReceipt?.let { tx ->
        AlertDialog(
            onDismissRequest = onDismissReceipt,
            containerColor = CardSurface,
            title = { Text(strings.receiptTitle, color = StatusSuccess, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tx.receiptNumber, style = MonoTextStyle.copy(fontSize = 15.sp, color = TextPrimary))
                    Text("${strings.subtotal}: ${ArenaFormatters.formatDzd(tx.subtotalDzd, currency)}", color = TextSecondary)
                    if (tx.discountDzd > 0.0) {
                        Text("${strings.discount}: -${ArenaFormatters.formatDzd(tx.discountDzd, currency)}", color = StatusWarning)
                    }
                    Text("${strings.total}: ${ArenaFormatters.formatDzd(tx.totalDzd, currency)}", style = MonoTextStyle.copy(fontSize = 16.sp, color = StatusSuccess))
                    StatusPill(
                        text = strings.paymentMethodLabel(tx.paymentMethod),
                        color = if (tx.paymentMethod == PaymentMethod.DEBT.name) StatusWarning else StatusSuccess,
                        dot = true
                    )
                    if (tx.paymentMethod == PaymentMethod.CASH.name) {
                        Text("${strings.cashReceived}: ${ArenaFormatters.formatDzd(tx.cashReceivedDzd, currency)}", color = TextSecondary)
                        Text("${strings.changeDue}: ${ArenaFormatters.formatDzd(tx.changeDueDzd, currency)}", color = AccentCyanBright)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onPrintThermalReceipt(tx) },
                        border = androidx.compose.foundation.BorderStroke(1.dp, AccentVioletBright),
                        modifier = Modifier.height(48.dp).testTag("receipt_thermal_print_btn")
                    ) {
                        Icon(Icons.Default.Receipt, null, tint = AccentVioletBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.printThermal, color = AccentVioletBright, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onPrintReceipt(tx) { pdf ->
                                LabelAndReceiptPrinter.printPdfFile(context, tx.receiptNumber, pdf)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Print, null, tint = BgPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", color = BgPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReceipt) { Text(strings.ok, color = TextPrimary) }
            }
        )
    }
}

@Composable
fun ProductThumb(
    imageUri: String,
    name: String,
    modifier: Modifier = Modifier.size(46.dp)
) {
    val shape = RoundedCornerShape(10.dp)
    if (imageUri.isNotBlank()) {
        AsyncImage(
            model = Uri.parse(imageUri),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape).border(1.dp, BorderSubtle, shape)
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(CardSurfaceElevated)
                .border(1.dp, BorderSubtle, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Inventory2, contentDescription = name, tint = AccentCyanBright, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun PosPaymentConfirmDialog(
    strings: AppStrings,
    currency: String,
    cart: List<CartLine>,
    customers: List<com.example.core.database.CustomerEntity>,
    openSessions: List<com.example.core.database.SessionEntity>,
    devicesById: Map<Long, com.example.core.database.DeviceEntity>,
    canApplyDiscount: Boolean,
    checkoutInFlight: Boolean,
    onDismiss: () -> Unit,
    onAttachToSession: (Long) -> Unit,
    onCheckout: (Double, PaymentMethod, Double, Long?) -> Unit
) {
    val subtotal = cart.sumOf { it.product.sellingPriceDzd * it.quantity }
    var discountText by remember { mutableStateOf("0") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    val discount = if (canApplyDiscount) (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal) else 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)
    var cashReceivedText by remember(total) { mutableStateOf(total.toInt().toString()) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }

    val received = cashReceivedText.toDoubleOrNull() ?: 0.0
    val changeDue = (received - total).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.checkout, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${cart.sumOf { it.quantity }} item(s) · ${strings.subtotal}: ${ArenaFormatters.formatDzd(subtotal, currency)}", color = TextSecondary)
                if (openSessions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BgSecondary,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AccentViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Link, null, tint = AccentVioletBright, modifier = Modifier.size(16.dp))
                                Text(strings.attachToSession, style = MaterialTheme.typography.labelMedium, color = AccentVioletBright)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(openSessions, key = { it.id }) { s ->
                                    val code = devicesById[s.deviceId]?.code ?: "#${s.deviceId}"
                                    AssistChip(
                                        onClick = { onAttachToSession(s.id) },
                                        label = { Text("$code · ${s.customerNameSnapshot}", maxLines = 1) },
                                        modifier = Modifier.testTag("attach_cart_session_${s.id}")
                                    )
                                }
                            }
                        }
                    }
                }
                if (canApplyDiscount) {
                    ArenaTextField(discountText, { discountText = it.filter(Char::isDigit) }, "${strings.discount} ($currency)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = method == PaymentMethod.CASH,
                        onClick = { method = PaymentMethod.CASH },
                        label = { Text(strings.paymentCash) },
                        modifier = Modifier.testTag("pos_pay_cash_chip")
                    )
                    FilterChip(
                        selected = method == PaymentMethod.DEBT,
                        onClick = { method = PaymentMethod.DEBT },
                        label = { Text(strings.paymentDebt) },
                        modifier = Modifier.testTag("pos_pay_debt_chip")
                    )
                }
                if (method == PaymentMethod.DEBT && selectedCustomerId == null) {
                    Text(
                        strings.selectCustomerForDebt,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (method != PaymentMethod.DEBT) {
                        item { FilterChip(selected = selectedCustomerId == null, onClick = { selectedCustomerId = null }, label = { Text(strings.guest) }) }
                    }
                    items(customers) { c ->
                        FilterChip(selected = selectedCustomerId == c.id, onClick = { selectedCustomerId = c.id }, label = { Text(c.fullName, maxLines = 1) })
                    }
                }
                if (method == PaymentMethod.CASH) {
                    ArenaTextField(cashReceivedText, { cashReceivedText = it.filter(Char::isDigit) }, strings.cashReceived)
                    Text("${strings.changeDue}: ${ArenaFormatters.formatDzd(changeDue, currency)}", style = MonoTextStyle.copy(fontSize = 13.sp, color = AccentCyanBright))
                }
                Text("${strings.total}: ${ArenaFormatters.formatDzd(total, currency)}", style = MonoTextStyle.copy(fontSize = 18.sp, color = if (method == PaymentMethod.DEBT) StatusWarning else StatusSuccess))
            }
        },
        confirmButton = {
            val canConfirm = !checkoutInFlight && if (method == PaymentMethod.CASH) received >= total else selectedCustomerId != null
            Button(
                enabled = canConfirm,
                onClick = { onCheckout(discount, method, if (method == PaymentMethod.CASH) received else 0.0, selectedCustomerId) },
                colors = ButtonDefaults.buttonColors(containerColor = if (method == PaymentMethod.DEBT) StatusWarning else StatusSuccess)
            ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) } }
    )
}
