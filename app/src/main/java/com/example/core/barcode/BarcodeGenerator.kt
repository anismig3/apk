package com.example.core.barcode

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/**
 * Spec-accurate offline barcode generator & encoder supporting:
 * - Internal EAN-13 generation (prefix 200 reserved for in-store retail)
 * - EAN-13 modulo-10 check digit calculation & verification
 * - Real EAN-13 bit pattern encoding (L/G/R parity tables)
 * - Code 128 (Set B) fallback encoding for arbitrary alphanumeric barcodes
 */
object BarcodeGenerator {

    private val EAN_L = arrayOf(
        "0001101", "0011001", "0010011", "0111101", "0100011",
        "0110001", "0101111", "0111011", "0110111", "0001011"
    )
    private val EAN_G = arrayOf(
        "0100111", "0110011", "0011011", "0100001", "0011101",
        "0111001", "0000101", "0010001", "0001001", "0010111"
    )
    private val EAN_R = arrayOf(
        "1110010", "1100110", "1101100", "1000010", "1011100",
        "1001110", "1010000", "1000100", "1001000", "1110100"
    )
    private val EAN_PARITY = arrayOf(
        "LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
        "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL"
    )

    // Standard Code 128 bar/space widths (indices 0..106)
    private val CODE128_PATTERNS = arrayOf(
        "212222","222122","222221","121223","121322","131222","122213","122312","132212","221213",
        "221312","231212","112232","122132","122231","113222","123122","123221","223211","221132",
        "221231","213212","223112","312131","311222","321122","321221","312212","322112","322211",
        "212123","212321","232121","111323","131123","131321","112313","132113","132311","211313",
        "231113","231311","112133","112331","132131","113123","113321","133121","313121","211331",
        "231131","213113","213311","213131","311123","311321","331121","312113","312311","332111",
        "314111","221411","431111","111224","111422","121124","121421","141122","141221","112214",
        "112412","122114","122411","142112","142211","241211","221114","413111","241112","134111",
        "111242","121142","121241","114212","124112","124211","411212","421112","421211","212141",
        "214121","412121","111143","111341","131141","114113","114311","411113","411311","113141",
        "114131","311141","411131","211412","211214","211232","2331112"
    )

    fun calculateEan13CheckDigit(first12Digits: String): Int {
        require(first12Digits.length == 12 && first12Digits.all(Char::isDigit)) {
            "EAN-13 payload must be exactly 12 digits"
        }
        val sum = first12Digits.mapIndexed { idx, c ->
            val d = c.digitToInt()
            if (idx % 2 == 0) d else d * 3
        }.sum()
        return (10 - (sum % 10)) % 10
    }

    fun isValidEan13(code: String): Boolean {
        if (code.length != 13 || !code.all(Char::isDigit)) return false
        return calculateEan13CheckDigit(code.substring(0, 12)) == code[12].digitToInt()
    }

    /**
     * Generates a valid internal in-store EAN-13 barcode using GS1 prefix 200.
     */
    fun generateInternalEan13(seedNumber: Long = System.currentTimeMillis()): String {
        val body9 = (seedNumber % 1_000_000_000L).toString().padStart(9, '0')
        val payload12 = "200$body9"
        val check = calculateEan13CheckDigit(payload12)
        return "$payload12$check"
    }

    /**
     * Normalizes raw scanner input (strips CR/LF/tabs/spaces).
     */
    fun normalizeScan(raw: String): String =
        raw.replace("\r", "").replace("\n", "").replace("\t", "").trim()

    fun encodeModules(code: String): BooleanArray {
        val clean = normalizeScan(code)
        return if (isValidEan13(clean)) {
            encodeEan13(clean)
        } else {
            encodeCode128B(clean.ifEmpty { "000000" })
        }
    }

    private fun encodeEan13(ean: String): BooleanArray {
        val parity = EAN_PARITY[ean[0].digitToInt()]
        val sb = StringBuilder()
        sb.append("101") // start guard
        for (i in 1..6) {
            val d = ean[i].digitToInt()
            sb.append(if (parity[i - 1] == 'L') EAN_L[d] else EAN_G[d])
        }
        sb.append("01010") // center guard
        for (i in 7..12) {
            sb.append(EAN_R[ean[i].digitToInt()])
        }
        sb.append("101") // end guard
        return BooleanArray(sb.length) { sb[it] == '1' }
    }

    private fun encodeCode128B(text: String): BooleanArray {
        val values = mutableListOf(104) // Start Code B
        text.forEach { ch ->
            val v = (ch.code - 32).coerceIn(0, 94)
            values.add(v)
        }
        var checksum = values[0]
        for (i in 1 until values.size) {
            checksum += values[i] * i
        }
        values.add(checksum % 103)
        values.add(106) // Stop

        val bits = mutableListOf<Boolean>()
        values.forEach { v ->
            val pat = CODE128_PATTERNS[v]
            pat.forEachIndexed { idx, wChar ->
                val isBar = idx % 2 == 0
                repeat(wChar.digitToInt()) { bits.add(isBar) }
            }
        }
        return bits.toBooleanArray()
    }

    fun renderBitmap(
        code: String,
        widthPx: Int = 640,
        heightPx: Int = 180,
        includeText: Boolean = true
    ): Bitmap {
        val modules = encodeModules(code)
        val quiet = 10
        val totalModules = modules.size + quiet * 2
        val moduleWidth = (widthPx.toFloat() / totalModules).coerceAtLeast(1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val barPaint = Paint().apply { color = Color.BLACK }
        val barBottom = if (includeText) heightPx - 36f else heightPx - 8f

        modules.forEachIndexed { i, isBar ->
            if (isBar) {
                val left = (i + quiet) * moduleWidth
                canvas.drawRect(left, 10f, left + moduleWidth + 0.35f, barBottom, barPaint)
            }
        }

        if (includeText) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 26f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(normalizeScan(code), widthPx / 2f, heightPx - 8f, textPaint)
        }
        return bitmap
    }
}
