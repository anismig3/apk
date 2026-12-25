package com.example.core.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import com.example.core.database.TransactionEntity
import com.example.core.database.TransactionItemEntity
import com.example.core.localization.ArenaFormatters
import com.example.core.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String
)

data class ThermalReceiptLine(
    val label: String,
    val value: String,
    val isBold: Boolean = false
)

data class ThermalReceiptData(
    val businessName: String,
    val title: String,
    val receiptNumber: String,
    val dateTimeText: String,
    val metaLines: List<String> = emptyList(),
    val lines: List<ThermalReceiptLine>,
    val totalLabel: String,
    val totalValue: String,
    val footer: String = "CYBER ARENA"
)

sealed class PrintResult {
    data object Success : PrintResult()
    data class Error(val reasonKey: String, val detail: String = "") : PrintResult()
}

/**
 * Pure-Android Bluetooth SPP ESC/POS thermal printer engine (58mm & 80mm).
 * Uses native Android Canvas + StaticLayout rasterized to ESC/POS GS v 0 bitmaps so
 * Arabic RTL text prints connected, crisp, and accurately aligned on all printers.
 */
object ThermalPrinterManager {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B3B17")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): Pair<String?, List<PairedPrinter>> {
        if (!hasBluetoothPermission(context)) return "PERMISSION" to emptyList()
        val adapter = getAdapter(context) ?: return "UNAVAILABLE" to emptyList()
        if (!adapter.isEnabled) return "BT_OFF" to emptyList()
        val bonded = runCatching {
            adapter.bondedDevices
                ?.map { PairedPrinter(name = it.name ?: it.address, address = it.address) }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        }.getOrDefault(emptyList())
        return null to bonded
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        macAddress: String,
        paperWidthMm: Int,
        receipt: ThermalReceiptData,
        language: AppLanguage
    ): PrintResult = withContext(Dispatchers.IO) {
        if (macAddress.isBlank()) return@withContext PrintResult.Error("NO_PRINTER")
        if (!hasBluetoothPermission(context)) return@withContext PrintResult.Error("PERMISSION")
        val adapter = getAdapter(context) ?: return@withContext PrintResult.Error("FAILED", "No Bluetooth adapter")
        if (!adapter.isEnabled) return@withContext PrintResult.Error("BT_OFF")

        val widthPx = if (paperWidthMm >= 80) 576 else 384
        val bitmap = renderReceiptBitmap(receipt, widthPx, language)
        val payload = encodeEscPosRaster(bitmap)
        bitmap.recycle()

        var socket: android.bluetooth.BluetoothSocket? = null
        return@withContext try {
            val device = adapter.getRemoteDevice(macAddress)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            runCatching { adapter.cancelDiscovery() }
            socket.connect()
            socket.outputStream.use { out ->
                // Send in safe chunks for small printer buffers
                val chunkSize = 4096
                var offset = 0
                while (offset < payload.size) {
                    val end = (offset + chunkSize).coerceAtMost(payload.size)
                    out.write(payload, offset, end - offset)
                    out.flush()
                    offset = end
                }
            }
            PrintResult.Success
        } catch (e: Exception) {
            PrintResult.Error("FAILED", e.message ?: "Connection error")
        } finally {
            runCatching { socket?.close() }
        }
    }

    fun buildPosReceipt(
        businessName: String,
        currency: String,
        language: AppLanguage,
        tx: TransactionEntity,
        items: List<TransactionItemEntity>
    ): ThermalReceiptData {
        fun fmt(amt: Double) = if (amt % 1.0 != 0.0) ArenaFormatters.formatExactDzd(amt, currency)
            else ArenaFormatters.formatDzd(amt, currency)
        val lines = mutableListOf<ThermalReceiptLine>()
        items.forEach { item ->
            lines.add(
                ThermalReceiptLine(
                    label = "${item.quantity}x ${item.itemName}",
                    value = fmt(item.totalDzd)
                )
            )
        }
        if (tx.discountDzd > 0.0) {
            lines.add(
                ThermalReceiptLine(
                    label = if (language == AppLanguage.AR) "الخصم" else if (language == AppLanguage.FR) "Remise" else "Discount",
                    value = "-${fmt(tx.discountDzd)}"
                )
            )
        }
        val title = when {
            tx.transactionType == "DEBT_PAYMENT" ->
                if (language == AppLanguage.AR) "وصل تسديد دين" else if (language == AppLanguage.FR) "Reçu Dette" else "Debt Receipt"
            tx.transactionType == "SESSION_PAYMENT" ->
                if (language == AppLanguage.AR) "فاتورة جلسة" else if (language == AppLanguage.FR) "Ticket Session" else "Session Bill"
            else ->
                if (language == AppLanguage.AR) "وصل بيع" else if (language == AppLanguage.FR) "Ticket de vente" else "Sales Receipt"
        }
        val paymentLabel = when (tx.paymentMethod) {
            "DEBT" -> if (language == AppLanguage.AR) "طريقة الدفع: دين" else if (language == AppLanguage.FR) "Paiement: Dette" else "Payment: Debt"
            else -> if (language == AppLanguage.AR) "طريقة الدفع: نقداً" else if (language == AppLanguage.FR) "Paiement: Espèces" else "Payment: Cash"
        }
        val totalLabel = if (language == AppLanguage.AR) "الإجمالي" else "TOTAL"
        val footer = when (language) {
            AppLanguage.AR -> "شكراً لزيارتكم · $businessName"
            AppLanguage.FR -> "Merci pour votre visite · $businessName"
            AppLanguage.EN -> "Thank you for visiting · $businessName"
        }
        return ThermalReceiptData(
            businessName = businessName,
            title = title,
            receiptNumber = tx.receiptNumber,
            dateTimeText = ArenaFormatters.formatDateTime24(tx.createdAt, language),
            metaLines = listOf(paymentLabel),
            lines = lines,
            totalLabel = totalLabel,
            totalValue = fmt(tx.totalDzd),
            footer = footer
        )
    }

    fun buildTestReceipt(
        businessName: String,
        paperWidthMm: Int,
        language: AppLanguage
    ): ThermalReceiptData {
        val now = System.currentTimeMillis()
        return ThermalReceiptData(
            businessName = businessName,
            title = when (language) {
                AppLanguage.AR -> "اختبار الطابعة الحرارية"
                AppLanguage.FR -> "Test Imprimante Thermique"
                AppLanguage.EN -> "Thermal Printer Test"
            },
            receiptNumber = "TEST-${paperWidthMm}MM",
            dateTimeText = ArenaFormatters.formatDateTime24(now, language),
            lines = listOf(
                ThermalReceiptLine(
                    label = if (language == AppLanguage.AR) "عرض الورق" else "Paper",
                    value = "${paperWidthMm} mm"
                ),
                ThermalReceiptLine(
                    label = if (language == AppLanguage.AR) "الحالة" else "Status",
                    value = if (language == AppLanguage.AR) "جاهز للطباعة" else "OK"
                ),
                ThermalReceiptLine(
                    label = "PC-01 · 1h",
                    value = "200 DZD"
                )
            ),
            totalLabel = if (language == AppLanguage.AR) "الإجمالي" else "TOTAL",
            totalValue = "200 DZD",
            footer = "CYBER ARENA · ESC/POS OK"
        )
    }

    /**
     * Renders receipt data onto a crisp white monochrome bitmap suitable for ESC/POS rasterization.
     */
    internal fun renderReceiptBitmap(
        receipt: ThermalReceiptData,
        widthPx: Int,
        language: AppLanguage
    ): Bitmap {
        val isWide = widthPx >= 500
        val pad = if (isWide) 18 else 10
        val contentWidth = widthPx - pad * 2
        val headerSize = if (isWide) 32f else 25f
        val titleSize = if (isWide) 24f else 19f
        val bodySize = if (isWide) 21f else 17f
        val totalSize = if (isWide) 28f else 22f

        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = headerSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = bodySize
            typeface = Typeface.DEFAULT
        }
        val totalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = totalSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2f
        }

        // Measure dynamic total height first
        fun measureLayout(text: String, paint: TextPaint, w: Int, align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, w.coerceAtLeast(20))
                .setAlignment(align)
                .setLineSpacing(2f, 1.0f)
                .build()
        }

        val brandLayout = measureLayout(receipt.businessName, boldPaint, contentWidth)
        val titleLayout = measureLayout(receipt.title, titlePaint, contentWidth)
        val metaText = (listOf(receipt.receiptNumber, receipt.dateTimeText) + receipt.metaLines).joinToString("\n")
        val metaLayout = measureLayout(metaText, bodyPaint, contentWidth)
        val footerLayout = measureLayout(receipt.footer, bodyPaint, contentWidth)

        var yEstimate = pad + brandLayout.height + 6 + titleLayout.height + 6 + metaLayout.height + 24
        val rowLayouts = receipt.lines.map { line ->
            val p = if (line.isBold) titlePaint else bodyPaint
            val valW = (contentWidth * 0.36f).toInt()
            val lblW = contentWidth - valW - 10
            val lLayout = measureLayout(
                line.label, p, lblW,
                if (language == AppLanguage.AR) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_NORMAL
            )
            val vLayout = measureLayout(line.value, p, valW, Layout.Alignment.ALIGN_OPPOSITE)
            val rowH = maxOf(lLayout.height, vLayout.height)
            yEstimate += rowH + 8
            Triple(lLayout, vLayout, rowH)
        }
        val totalLineH = totalSize.toInt() + 18
        val totalHeight = yEstimate + 18 + totalLineH + 22 + footerLayout.height + pad + 24

        val bmp = Bitmap.createBitmap(widthPx, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        var y = pad.toFloat()
        fun drawAt(layout: StaticLayout, x: Float) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height
        }

        drawAt(brandLayout, pad.toFloat()); y += 4f
        drawAt(titleLayout, pad.toFloat()); y += 4f
        drawAt(metaLayout, pad.toFloat()); y += 10f
        canvas.drawLine(pad.toFloat(), y, (widthPx - pad).toFloat(), y, linePaint); y += 12f

        rowLayouts.forEach { (lLayout, vLayout, rowH) ->
            canvas.save()
            canvas.translate(pad.toFloat(), y)
            lLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate((widthPx - pad - vLayout.width).toFloat(), y)
            vLayout.draw(canvas)
            canvas.restore()
            y += rowH + 8f
        }

        y += 4f
        canvas.drawLine(pad.toFloat(), y, (widthPx - pad).toFloat(), y, linePaint); y += 10f

        val totLabelW = (contentWidth * 0.45f).toInt()
        val totValW = contentWidth - totLabelW - 8
        val tLbl = measureLayout(receipt.totalLabel, totalPaint, totLabelW, Layout.Alignment.ALIGN_NORMAL)
        val tVal = measureLayout(receipt.totalValue, totalPaint, totValW, Layout.Alignment.ALIGN_OPPOSITE)
        canvas.save(); canvas.translate(pad.toFloat(), y); tLbl.draw(canvas); canvas.restore()
        canvas.save(); canvas.translate((widthPx - pad - tVal.width).toFloat(), y); tVal.draw(canvas); canvas.restore()
        y += maxOf(tLbl.height, tVal.height) + 12f

        canvas.drawLine(pad.toFloat(), y, (widthPx - pad).toFloat(), y, linePaint); y += 10f
        drawAt(footerLayout, pad.toFloat())
        return bmp
    }

    /**
     * Encodes an ARGB Bitmap into ESC/POS GS v 0 raster graphics command bytes.
     */
    internal fun encodeEscPosRaster(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val bytesPerRow = (width + 7) / 8
        val out = ByteArrayOutputStream()

        // Initialize printer (ESC @)
        out.write(byteArrayOf(0x1B, 0x40))
        // Center alignment
        out.write(byteArrayOf(0x1B, 0x61, 0x01))

        // Print in horizontal strips of 255 rows max for compatibility
        val stripMaxRows = 200
        var startY = 0
        while (startY < height) {
            val stripH = (height - startY).coerceAtMost(stripMaxRows)
            out.write(
                byteArrayOf(
                    0x1D, 0x76, 0x30, 0x00,
                    (bytesPerRow and 0xFF).toByte(),
                    ((bytesPerRow shr 8) and 0xFF).toByte(),
                    (stripH and 0xFF).toByte(),
                    ((stripH shr 8) and 0xFF).toByte()
                )
            )
            for (y in startY until startY + stripH) {
                for (bx in 0 until bytesPerRow) {
                    var b = 0
                    for (bit in 0..7) {
                        val px = bx * 8 + bit
                        if (px < width) {
                            val c = bitmap.getPixel(px, y)
                            val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                            if (lum < 170) b = b or (1 shl (7 - bit))
                        }
                    }
                    out.write(b)
                }
            }
            startY += stripH
        }

        // Feed lines & partial cut (GS V B 3)
        out.write(byteArrayOf(0x1B, 0x64, 0x04))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x03))
        return out.toByteArray()
    }
}
