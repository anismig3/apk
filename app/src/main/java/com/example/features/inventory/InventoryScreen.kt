package com.example.features.inventory

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.barcode.BarcodeGenerator
import com.example.core.barcode.LabelAndReceiptPrinter
import com.example.core.database.ProductEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.features.barcode.BarcodeScannerDialog
import com.example.features.cashier.ProductThumb
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun InventoryScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onSaveProduct: (Long?, String, String, Long, Long?, Double, Double, Int, Int, String) -> Unit,
    onRestock: (Long, Int, Double, String) -> Unit,
    onPrintBarcodeLabel: (ProductEntity, Int, (java.io.File) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var restockTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var labelTarget by remember { mutableStateOf<ProductEntity?>(null) }
    var showSearchScanner by remember { mutableStateOf(false) }

    val lowStock = remember(data.products) { data.products.filter { it.quantity <= it.minStock } }
    val productsById = remember(data.products) { data.products.associateBy { it.id } }
    val filteredProducts = remember(data.products, search) {
        data.products.filter {
            search.isBlank() || it.name.contains(search, true) || it.barcode.contains(search, true)
        }
    }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showProductDialog = true },
                containerColor = AccentViolet,
                contentColor = TextPrimary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addProduct)
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(
                title = strings.inventory,
                onBack = onBack,
                subtitle = "${data.products.size} products",
                trailing = {
                    IconButton(onClick = { showSearchScanner = true }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan barcode", tint = AccentCyanBright)
                    }
                }
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (lowStock.isNotEmpty()) {
                    ArenaCard(borderColor = StatusWarning, containerColor = StatusWarningSoft) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Warning, null, tint = StatusWarning)
                            Text("${strings.lowStockAlert}: ${lowStock.joinToString { "${it.name} (${it.quantity})" }}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                ArenaTextField(search, { search = it }, strings.search, leadingIcon = Icons.Default.Search)
                Spacer(Modifier.height(8.dp))

                TabRow(selectedTabIndex = tab, containerColor = BgSecondary, contentColor = AccentCyanBright) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.productsTab) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(strings.historyTab) })
                }
                Spacer(Modifier.height(10.dp))

                if (tab == 0) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
                        items(filteredProducts, key = { it.id }) { p ->
                            val margin = p.sellingPriceDzd - p.purchasePriceDzd
                            val isLow = p.quantity <= p.minStock
                            ArenaCard(borderColor = if (isLow) StatusWarning.copy(alpha = 0.6f) else BorderSubtle) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductThumb(imageUri = p.imageUri, name = p.name)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("${p.barcode} · +${ArenaFormatters.formatDzd(margin, currency)} profit", style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary))
                                    }
                                    StatusPill("${p.quantity} / ${p.minStock}", if (isLow) StatusWarning else StatusSuccess)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${ArenaFormatters.formatDzd(p.purchasePriceDzd, currency)} → ${ArenaFormatters.formatDzd(p.sellingPriceDzd, currency)}",
                                        style = MonoTextStyle.copy(fontSize = 12.sp, color = AccentCyanBright)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { labelTarget = p }) {
                                            Icon(Icons.Default.Print, contentDescription = "Print barcode label", tint = AccentCyanBright)
                                        }
                                        OutlinedButton(
                                            onClick = { restockTarget = p },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) { Text(strings.restock, fontSize = 12.sp) }
                                        IconButton(onClick = { editing = p; showProductDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
                        items(data.inventoryMovements, key = { it.id }) { m ->
                            ArenaCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(productsById[m.productId]?.name ?: "#${m.productId}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("${m.movementType} · ${m.note} · ${ArenaFormatters.formatDateTime24(m.createdAt, strings.language)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text(
                                        "${if (m.quantityDelta >= 0) "+" else ""}${m.quantityDelta} (→ ${m.resultingQuantity})",
                                        style = MonoTextStyle.copy(fontSize = 12.sp, color = if (m.quantityDelta >= 0) StatusSuccess else StatusDanger)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchScanner) {
        BarcodeScannerDialog(
            title = "Find Product by Barcode",
            continuousMode = false,
            onDismiss = { showSearchScanner = false },
            onBarcodeDetected = { code ->
                val hit = data.products.firstOrNull { it.barcode.equals(code, ignoreCase = true) }
                if (hit != null) {
                    editing = hit
                    showProductDialog = true
                } else {
                    search = code
                }
            }
        )
    }

    if (showProductDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var barcode by remember { mutableStateOf(editing?.barcode ?: BarcodeGenerator.generateInternalEan13()) }
        var buy by remember { mutableStateOf(editing?.purchasePriceDzd?.toInt()?.toString() ?: "") }
        var sell by remember { mutableStateOf(editing?.sellingPriceDzd?.toInt()?.toString() ?: "") }
        var qty by remember { mutableStateOf(editing?.quantity?.toString() ?: "0") }
        var min by remember { mutableStateOf(editing?.minStock?.toString() ?: "5") }
        var catId by remember { mutableStateOf(editing?.categoryId ?: data.categories.firstOrNull()?.id ?: 0L) }
        var imageUri by remember { mutableStateOf(editing?.imageUri ?: "") }
        var showFieldScanner by remember { mutableStateOf(false) }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                imageUri = uri.toString()
            }
        }

        val previewBitmap = remember(barcode) {
            if (barcode.isNotBlank()) BarcodeGenerator.renderBitmap(barcode, 420, 100, includeText = true).asImageBitmap()
            else null
        }

        AlertDialog(
            onDismissRequest = { showProductDialog = false },
            containerColor = CardSurface,
            title = { Text(if (editing == null) strings.addProduct else strings.edit, color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProductThumb(imageUri = imageUri, name = name, modifier = Modifier.size(56.dp))
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Product Photo", fontSize = 12.sp)
                        }
                    }

                    ArenaTextField(name, { name = it }, strings.fullName)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ArenaTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = strings.barcode,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showFieldScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan barcode", tint = AccentCyanBright)
                        }
                        IconButton(onClick = { barcode = BarcodeGenerator.generateInternalEan13() }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Generate internal EAN-13", tint = AccentVioletBright)
                        }
                    }

                    if (previewBitmap != null) {
                        Surface(shape = RoundedCornerShape(8.dp), color = androidx.compose.ui.graphics.Color.White) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Barcode preview",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArenaTextField(buy, { buy = it.filter(Char::isDigit) }, strings.purchasePrice, modifier = Modifier.weight(1f))
                        ArenaTextField(sell, { sell = it.filter(Char::isDigit) }, strings.sellingPrice, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArenaTextField(qty, { qty = it.filter(Char::isDigit) }, strings.quantity, modifier = Modifier.weight(1f))
                        ArenaTextField(min, { min = it.filter(Char::isDigit) }, strings.minStock, modifier = Modifier.weight(1f))
                    }
                    if (data.categories.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(data.categories) { c ->
                                FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.name) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveProduct(
                                editing?.id, name, barcode, catId, data.suppliers.firstOrNull()?.id,
                                buy.toDoubleOrNull() ?: 0.0, sell.toDoubleOrNull() ?: 0.0,
                                (qty.toIntOrNull() ?: 0).coerceAtLeast(0), (min.toIntOrNull() ?: 5).coerceAtLeast(0),
                                imageUri
                            )
                            showProductDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showProductDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )

        if (showFieldScanner) {
            BarcodeScannerDialog(
                title = "Assign Product Barcode",
                continuousMode = false,
                onDismiss = { showFieldScanner = false },
                onBarcodeDetected = { barcode = it }
            )
        }
    }

    labelTarget?.let { p ->
        var copies by remember { mutableStateOf(6) }
        val bmp = remember(p.barcode) { BarcodeGenerator.renderBitmap(p.barcode, 480, 130, includeText = true).asImageBitmap() }
        AlertDialog(
            onDismissRequest = { labelTarget = null },
            containerColor = CardSurface,
            title = { Text("Print Barcode Label", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(10.dp), color = androidx.compose.ui.graphics.Color.White) {
                        Image(bitmap = bmp, contentDescription = p.barcode, modifier = Modifier.fillMaxWidth().height(84.dp).padding(8.dp))
                    }
                    Text(ArenaFormatters.formatDzd(p.sellingPriceDzd, currency), style = MonoTextStyle.copy(fontSize = 15.sp, color = StatusSuccess))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 6, 8, 10).forEach { c ->
                            FilterChip(selected = copies == c, onClick = { copies = c }, label = { Text("${c}x") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPrintBarcodeLabel(p, copies) { pdf ->
                            LabelAndReceiptPrinter.printPdfFile(context, "Label_${p.barcode}", pdf)
                        }
                        labelTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) {
                    Icon(Icons.Default.Print, null, tint = BgPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print Sheet", color = BgPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { labelTarget = null }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }

    restockTarget?.let { p ->
        var addQty by remember { mutableStateOf("10") }
        var cost by remember { mutableStateOf(p.purchasePriceDzd.toInt().toString()) }
        var note by remember { mutableStateOf("Supplier delivery") }
        AlertDialog(
            onDismissRequest = { restockTarget = null },
            containerColor = CardSurface,
            title = { Text("${strings.restock}: ${p.name}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArenaTextField(addQty, { addQty = it.filter(Char::isDigit) }, strings.quantity)
                    ArenaTextField(cost, { cost = it.filter(Char::isDigit) }, strings.purchasePrice)
                    ArenaTextField(note, { note = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val q = addQty.toIntOrNull() ?: 0
                        if (q > 0) {
                            onRestock(p.id, q, cost.toDoubleOrNull() ?: p.purchasePriceDzd, note)
                            restockTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
                ) { Text(strings.confirm, color = BgPrimary) }
            },
            dismissButton = { TextButton(onClick = { restockTarget = null }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}
