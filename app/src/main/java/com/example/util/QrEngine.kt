package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.PrintOrder
import com.example.model.Shop
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrEngine {

    /**
     * Generates a crisp QR bitmap with ErrorCorrectionLevel.H and a safe center monogram badge.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 720, badgeText: String = "QRX"): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val fgColor = Color.parseColor("#0A1128")
        val bgColor = Color.WHITE

        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) fgColor else bgColor)
            }
        }

        // Safe center badge (<= 16% width, well inside H-level 30% error recovery)
        val canvas = Canvas(bitmap)
        val badgeSize = sizePx * 0.16f
        val left = (sizePx - badgeSize) / 2f
        val top = (sizePx - badgeSize) / 2f
        val rect = RectF(left, top, left + badgeSize, top + badgeSize)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(
            RectF(left - 8f, top - 8f, rect.right + 8f, rect.bottom + 8f),
            20f, 20f, borderPaint
        )

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
        }
        canvas.drawRoundRect(rect, 16f, 16f, badgePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = badgeSize * 0.34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(badgeText.take(3).uppercase(), rect.centerX(), textY, textPaint)
        return bitmap
    }

    /**
     * Decodes a QR code directly from a CameraX YUV luminance byte array.
     */
    fun decodeFromYuv(
        data: ByteArray,
        width: Int,
        height: Int
    ): String? {
        return try {
            val source = PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(bitmap).text
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts the shop slug from a scanned QR URL or raw slug input.
     */
    fun extractSlugOrId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val shopPrefix = "/shop/"
        return when {
            trimmed.contains(shopPrefix) -> {
                trimmed.substringAfter(shopPrefix).substringBefore("?").substringBefore("/").trim()
            }
            trimmed.startsWith("qrxerox://shop/") -> {
                trimmed.removePrefix("qrxerox://shop/").substringBefore("?").substringBefore("/").trim()
            }
            else -> trimmed.substringBefore("?").trim()
        }.ifEmpty { null }
    }

    fun exportQrPng(context: Context, shop: Shop): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "${shop.slug}_qr.png")
        val badge = shop.shopName.split(" ").take(2).joinToString("") { it.take(1) }.ifEmpty { "QX" }
        val qrBitmap = generateQrBitmap(shop.publicUrl, 1024, badge)
        FileOutputStream(file).use { out ->
            qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    /**
     * Generates a clean, print-ready A4 QR Poster PDF for displaying at the Xerox counter.
     */
    fun exportQrPosterPdf(context: Context, shop: Shop): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "${shop.slug}_poster.pdf")
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        // Background
        canvas.drawColor(Color.parseColor("#0A1128"))

        // White inner card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(42f, 48f, 553f, 794f), 28f, 28f, cardPaint)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
        }
        canvas.drawRoundRect(RectF(42f, 48f, 553f, 168f), 28f, 28f, accentPaint)
        canvas.drawRect(RectF(42f, 136f, 553f, 168f), accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SCAN TO PRINT", 297.5f, 102f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textAlign = Paint.Align.CENTER
            textSize = 14f
        }
        canvas.drawText("QR XEROX • ZERO-QUEUE DIGITAL PRINTING", 297.5f, 136f, subPaint)

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1226")
            textAlign = Paint.Align.CENTER
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(shop.shopName.take(36), 297.5f, 224f, shopPaint)

        val addrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textAlign = Paint.Align.CENTER
            textSize = 13f
        }
        canvas.drawText("${shop.address}, ${shop.city} - ${shop.pinCode}".take(64), 297.5f, 250f, addrPaint)

        // QR image
        val badge = shop.shopName.split(" ").take(2).joinToString("") { it.take(1) }.ifEmpty { "QX" }
        val qrBitmap = generateQrBitmap(shop.publicUrl, 700, badge)
        canvas.drawBitmap(qrBitmap, null, RectF(132.5f, 282f, 462.5f, 612f), null)

        val ratePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A8A")
            textAlign = Paint.Align.CENTER
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "B&W ₹${shop.bwSingleRate.toInt()}/pg  •  Colour ₹${shop.colorSingleRate.toInt()}/pg  •  Pay at Counter",
            297.5f, 654f, ratePaint
        )

        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textAlign = Paint.Align.CENTER
            textSize = 11f
        }
        canvas.drawText(shop.publicUrl.take(72), 297.5f, 688f, urlPaint)

        val stepsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1226")
            textAlign = Paint.Align.CENTER
            textSize = 13f
        }
        canvas.drawText("1. Scan QR  •  2. Upload PDF/Docs  •  3. Pay & Collect at Counter", 297.5f, 738f, stepsPaint)

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun exportOrdersCsv(context: Context, shopName: String, orders: List<PrintOrder>): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = shopName.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val file = File(exportsDir, "${safeName}_orders_report.csv")
        val sb = StringBuilder()
        sb.appendLine("OrderCode,Status,Customer,Pages,PrintablePages,Sheets,ColorMode,Sides,PaperSize,EstimatedINR,FinalINR,PaymentStatus")
        orders.forEach { o ->
            sb.appendLine(
                listOf(
                    o.orderCode,
                    o.status,
                    "\"${o.customerName.replace("\"", "'")}\"",
                    o.totalPages,
                    o.totalPrintablePages,
                    o.totalPhysicalSheets,
                    o.colorMode,
                    o.printSides,
                    o.paperSize,
                    o.estimatedAmount,
                    o.finalAmount,
                    o.paymentStatus
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
