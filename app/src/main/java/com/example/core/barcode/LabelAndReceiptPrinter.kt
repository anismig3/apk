package com.example.core.barcode

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.core.database.ProductEntity
import com.example.core.database.TransactionEntity
import com.example.core.database.TransactionItemEntity
import com.example.core.localization.ArenaFormatters
import com.example.core.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object LabelAndReceiptPrinter {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun generateBarcodeLabelPdf(
        context: Context,
        businessName: String,
        product: ProductEntity,
        currency: String,
        copies: Int = 6
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "label_${product.barcode}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }

        val barcodeBitmap = BarcodeGenerator.renderBitmap(product.barcode, widthPx = 460, heightPx = 120, includeText = true)
        val cols = 2
        val labelW = 250f
        val labelH = 140f
        val gapX = 24f
        val gapY = 18f
        val startX = 36f
        val startY = 40f

        val count = copies.coerceIn(1, 10)
        for (i in 0 until count) {
            val col = i % cols
            val row = i / cols
            val left = startX + col * (labelW + gapX)
            val top = startY + row * (labelH + gapY)
            canvas.drawRect(left, top, left + labelW, top + labelH, borderPaint)

            val cx = left + labelW / 2f
            canvas.drawText(businessName.take(28), cx, top + 16f, brandPaint)
            canvas.drawText(product.name.take(26), cx, top + 32f, titlePaint)
            canvas.drawBitmap(
                barcodeBitmap,
                null,
                Rect((left + 16f).toInt(), (top + 38f).toInt(), (left + labelW - 16f).toInt(), (top + 114f).toInt()),
                null
            )
            canvas.drawText(ArenaFormatters.formatDzd(product.sellingPriceDzd, currency), cx, top + 131f, pricePaint)
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        barcodeBitmap.recycle()
        file
    }

    suspend fun generatePosReceiptPdf(
        context: Context,
        businessName: String,
        currency: String,
        language: AppLanguage,
        tx: TransactionEntity,
        items: List<TransactionItemEntity>
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "receipt_${tx.receiptNumber}.pdf")
        val height = (280 + items.size * 28).coerceAtLeast(360)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(300, height, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 14f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 9f; textAlign = Paint.Align.CENTER }
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f; textAlign = Paint.Align.RIGHT }
        val boldLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 11f; isFakeBoldText = true }
        val boldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 11f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }
        val linePaint = Paint().apply { color = Color.GRAY; strokeWidth = 1f }

        var y = 26f
        canvas.drawText(businessName, 150f, y, headPaint); y += 14f
        canvas.drawText("RECEIPT: ${tx.receiptNumber}", 150f, y, centerPaint); y += 12f
        canvas.drawText(ArenaFormatters.formatDateTime24(tx.createdAt, language), 150f, y, centerPaint); y += 10f
        if (tx.status == "CANCELLED") {
            val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.RED; textSize = 11f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
            y += 6f; canvas.drawText("CANCELLED: ${tx.cancelReason}", 150f, y, warnPaint); y += 6f
        }
        canvas.drawLine(14f, y, 286f, y, linePaint); y += 14f

        items.forEach { item ->
            canvas.drawText(item.itemName.take(26), 14f, y, leftPaint)
            canvas.drawText(ArenaFormatters.formatDzd(item.totalDzd, currency), 286f, y, rightPaint)
            y += 12f
            canvas.drawText("${item.quantity} x ${ArenaFormatters.formatDzd(item.unitPriceDzd, currency)}", 18f, y, leftPaint)
            y += 14f
        }

        canvas.drawLine(14f, y, 286f, y, linePaint); y += 14f
        canvas.drawText("Subtotal", 14f, y, leftPaint)
        canvas.drawText(ArenaFormatters.formatDzd(tx.subtotalDzd, currency), 286f, y, rightPaint); y += 13f
        if (tx.discountDzd > 0.0) {
            canvas.drawText("Discount", 14f, y, leftPaint)
            canvas.drawText("-${ArenaFormatters.formatDzd(tx.discountDzd, currency)}", 286f, y, rightPaint); y += 13f
        }
        canvas.drawText("TOTAL", 14f, y, boldLeft)
        canvas.drawText(ArenaFormatters.formatDzd(tx.totalDzd, currency), 286f, y, boldRight); y += 16f
        canvas.drawText("Method: ${tx.paymentMethod}", 14f, y, leftPaint); y += 12f
        if (tx.paymentMethod == "CASH") {
            canvas.drawText("Cash Received", 14f, y, leftPaint)
            canvas.drawText(ArenaFormatters.formatDzd(tx.cashReceivedDzd, currency), 286f, y, rightPaint); y += 12f
            canvas.drawText("Change Due", 14f, y, leftPaint)
            canvas.drawText(ArenaFormatters.formatDzd(tx.changeDueDzd, currency), 286f, y, rightPaint); y += 14f
        }

        val receiptBmp = BarcodeGenerator.renderBitmap(tx.receiptNumber, 360, 74, includeText = false)
        canvas.drawBitmap(receiptBmp, null, Rect(45, y.toInt(), 255, (y + 38f).toInt()), null)
        receiptBmp.recycle()

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    fun printPdfFile(context: Context, jobName: String, pdfFile: File) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
