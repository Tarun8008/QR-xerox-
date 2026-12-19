package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.model.PdfPageItem
import com.example.model.UploadedDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipFile
import kotlin.math.ceil

object PdfToolsEngine {

    val SUPPORTED_EXTENSIONS = setOf("pdf", "jpg", "jpeg", "png", "webp", "doc", "docx", "txt")
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    private fun docsDir(context: Context): File =
        File(context.filesDir, "qrxerox_docs").apply { mkdirs() }

    /**
     * Copies a picked document into private app storage, validates extension/size,
     * and computes actual page count (for PDFs & images) or estimated count (DOC/DOCX/TXT).
     */
    suspend fun importDocument(
        context: Context,
        uri: Uri,
        maxSizeMb: Long = 50L
    ): Result<UploadedDocument> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "document_${System.currentTimeMillis()}"
            var reportedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                }
            }

            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val ext = displayName.substringAfterLast('.', "").lowercase().ifEmpty {
                when {
                    mimeType.contains("pdf") -> "pdf"
                    mimeType.contains("jpeg") -> "jpg"
                    mimeType.contains("png") -> "png"
                    mimeType.contains("webp") -> "webp"
                    mimeType.contains("plain") -> "txt"
                    mimeType.contains("wordprocessingml") -> "docx"
                    mimeType.contains("msword") -> "doc"
                    else -> ""
                }
            }

            if (ext !in SUPPORTED_EXTENSIONS) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported file type '.$ext'. Supported: PDF, JPG, PNG, WEBP, DOC, DOCX, TXT.")
                )
            }

            val maxBytes = maxSizeMb.coerceAtLeast(1L) * 1024L * 1024L
            if (reportedSize > maxBytes) {
                return@withContext Result.failure(
                    IllegalArgumentException("File exceeds ${maxSizeMb}MB shop upload limit.")
                )
            }

            val localId = UUID.randomUUID().toString().replace("-", "").take(12)
            val safeFile = File(docsDir(context), "${localId}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(safeFile).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            output.close()
                            safeFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("File exceeds ${maxSizeMb}MB shop upload limit.")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected file."))

            if (!displayName.contains('.')) {
                displayName = "$displayName.$ext"
            }

            val (pageCount, isEstimated) = countDocumentPages(safeFile, ext)
            if (ext == "pdf" && pageCount <= 0) {
                safeFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Invalid or corrupted PDF file."))
            }

            Result.success(
                UploadedDocument(
                    localId = localId,
                    fileName = displayName,
                    mimeType = mimeType,
                    extension = ext,
                    sizeBytes = safeFile.length(),
                    localPath = safeFile.absolutePath,
                    totalPageCount = pageCount.coerceAtLeast(1),
                    isEstimatedPageCount = isEstimated
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exact PDF page counting via PdfRenderer, 1 page for images, and estimated pagination for TXT/DOC/DOCX.
     */
    fun countDocumentPages(file: File, extension: String): Pair<Int, Boolean> {
        return when (extension.lowercase()) {
            "pdf" -> {
                try {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            renderer.pageCount to false
                        }
                    }
                } catch (_: Exception) {
                    0 to false
                }
            }
            "jpg", "jpeg", "png", "webp" -> 1 to false
            "txt" -> {
                val text = try { file.readText() } catch (_: Exception) { "" }
                val lines = text.lines().sumOf { line ->
                    if (line.isEmpty()) 1 else ceil(line.length / 82.0).toInt()
                }
                ceil(lines / 48.0).toInt().coerceAtLeast(1) to true
            }
            "docx" -> {
                try {
                    ZipFile(file).use { zip ->
                        val entry = zip.getEntry("word/document.xml")
                        if (entry != null) {
                            val xml = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                            val explicitBreaks = Regex("<w:br[^>]*w:type=\"page\"").findAll(xml).count()
                            val plainText = xml.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                            val wordEstimate = ceil(plainText.split(" ").size / 340.0).toInt().coerceAtLeast(1)
                            maxOf(explicitBreaks + 1, wordEstimate) to true
                        } else {
                            ceil(file.length() / 24_000.0).toInt().coerceAtLeast(1) to true
                        }
                    }
                } catch (_: Exception) {
                    ceil(file.length() / 24_000.0).toInt().coerceAtLeast(1) to true
                }
            }
            "doc" -> {
                ceil(file.length() / 28_000.0).toInt().coerceAtLeast(1) to true
            }
            else -> 1 to true
        }
    }

    /**
     * Renders a single PDF page thumbnail bitmap safely.
     */
    suspend fun renderPdfPageThumbnail(
        filePath: String,
        pageIndex: Int,
        maxWidthPx: Int = 360
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = maxWidthPx.toFloat() / page.width.coerceAtLeast(1)
                        val w = maxWidthPx
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Saves edited pages (reordered, rotated, filtered/deleted) into a NEW processed PDF.
     * Preserves the original file intact!
     */
    suspend fun saveEditedPdf(
        context: Context,
        source: UploadedDocument,
        pageItems: List<PdfPageItem>,
        outputLabel: String = "edited",
        compressQuality: Int = 85
    ): Result<UploadedDocument> = withContext(Dispatchers.IO) {
        val activePages = pageItems.filter { !it.deleted }
        if (activePages.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("At least one page must remain in the PDF."))
        }
        try {
            val outId = UUID.randomUUID().toString().replace("-", "").take(12)
            val baseName = source.fileName.substringBeforeLast('.')
            val outFile = File(docsDir(context), "${outId}.pdf")
            val pdfDoc = PdfDocument()

            ParcelFileDescriptor.open(File(source.localPath), ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val renderScale = if (compressQuality < 65) 1.15f else 1.75f
                    activePages.forEachIndexed { outIndex, item ->
                        if (item.originalIndex in 0 until renderer.pageCount) {
                            renderer.openPage(item.originalIndex).use { page ->
                                val rawW = (page.width * renderScale).toInt().coerceIn(300, 1400)
                                val rawH = (page.height * renderScale).toInt().coerceIn(300, 1980)
                                val rawBmp = Bitmap.createBitmap(rawW, rawH, Bitmap.Config.ARGB_8888)
                                Canvas(rawBmp).drawColor(Color.WHITE)
                                page.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                val rotated = rotateBitmap(rawBmp, item.rotationDegrees)
                                if (rotated !== rawBmp) rawBmp.recycle()

                                val finalBmp = if (compressQuality < 90) {
                                    recompressBitmap(rotated, compressQuality)
                                } else rotated

                                val isLandscape = finalBmp.width > finalBmp.height
                                val pageW = if (isLandscape) A4_HEIGHT_PT else A4_WIDTH_PT
                                val pageH = if (isLandscape) A4_WIDTH_PT else A4_HEIGHT_PT
                                val info = PdfDocument.PageInfo.Builder(pageW, pageH, outIndex + 1).create()
                                val outPage = pdfDoc.startPage(info)
                                outPage.canvas.drawColor(Color.WHITE)
                                drawFitCenter(outPage.canvas, finalBmp, pageW, pageH)
                                pdfDoc.finishPage(outPage)
                                finalBmp.recycle()
                            }
                        }
                    }
                }
            }

            FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
            pdfDoc.close()

            val (actualPages, _) = countDocumentPages(outFile, "pdf")
            if (actualPages <= 0) {
                outFile.delete()
                return@withContext Result.failure(IllegalStateException("Generated PDF failed validation."))
            }

            Result.success(
                UploadedDocument(
                    localId = outId,
                    fileName = "${baseName}_${outputLabel}.pdf",
                    mimeType = "application/pdf",
                    extension = "pdf",
                    sizeBytes = outFile.length(),
                    localPath = outFile.absolutePath,
                    totalPageCount = actualPages,
                    isEstimatedPageCount = false,
                    isProcessedVariant = true,
                    parentOriginalName = source.fileName
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Merges multiple PDF files into one new processed PDF.
     */
    suspend fun mergePdfs(
        context: Context,
        sources: List<UploadedDocument>
    ): Result<UploadedDocument> = withContext(Dispatchers.IO) {
        val pdfSources = sources.filter { it.isPdf }
        if (pdfSources.size < 2) {
            return@withContext Result.failure(IllegalArgumentException("Select at least 2 PDF files to merge."))
        }
        try {
            val outId = UUID.randomUUID().toString().replace("-", "").take(12)
            val outFile = File(docsDir(context), "${outId}.pdf")
            val pdfDoc = PdfDocument()
            var pageNum = 1

            for (source in pdfSources) {
                ParcelFileDescriptor.open(File(source.localPath), ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val w = (page.width * 1.6f).toInt().coerceIn(400, 1240)
                                val h = (page.height * 1.6f).toInt().coerceIn(400, 1754)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                val info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum++).create()
                                val outPage = pdfDoc.startPage(info)
                                outPage.canvas.drawColor(Color.WHITE)
                                drawFitCenter(outPage.canvas, bmp, A4_WIDTH_PT, A4_HEIGHT_PT)
                                pdfDoc.finishPage(outPage)
                                bmp.recycle()
                            }
                        }
                    }
                }
            }

            FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
            pdfDoc.close()

            val (actualPages, _) = countDocumentPages(outFile, "pdf")
            Result.success(
                UploadedDocument(
                    localId = outId,
                    fileName = "Merged_${pdfSources.size}_PDFs.pdf",
                    mimeType = "application/pdf",
                    extension = "pdf",
                    sizeBytes = outFile.length(),
                    localPath = outFile.absolutePath,
                    totalPageCount = actualPages,
                    isEstimatedPageCount = false,
                    isProcessedVariant = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Converts one or more uploaded images into a single A4 PDF.
     */
    suspend fun convertImagesToPdf(
        context: Context,
        images: List<UploadedDocument>
    ): Result<UploadedDocument> = withContext(Dispatchers.IO) {
        val imgDocs = images.filter { it.isImage }
        if (imgDocs.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Upload at least one image (JPG/PNG/WEBP) to convert."))
        }
        try {
            val outId = UUID.randomUUID().toString().replace("-", "").take(12)
            val outFile = File(docsDir(context), "${outId}.pdf")
            val pdfDoc = PdfDocument()

            imgDocs.forEachIndexed { idx, img ->
                val bmp = BitmapFactory.decodeFile(img.localPath) ?: return@forEachIndexed
                val isLandscape = bmp.width > bmp.height
                val w = if (isLandscape) A4_HEIGHT_PT else A4_WIDTH_PT
                val h = if (isLandscape) A4_WIDTH_PT else A4_HEIGHT_PT
                val pageInfo = PdfDocument.PageInfo.Builder(w, h, idx + 1).create()
                val page = pdfDoc.startPage(pageInfo)
                page.canvas.drawColor(Color.WHITE)
                drawFitCenter(page.canvas, bmp, w, h, padding = 20f)
                pdfDoc.finishPage(page)
                bmp.recycle()
            }

            FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
            pdfDoc.close()

            val (actualPages, _) = countDocumentPages(outFile, "pdf")
            Result.success(
                UploadedDocument(
                    localId = outId,
                    fileName = "Images_to_PDF_${actualPages}pg.pdf",
                    mimeType = "application/pdf",
                    extension = "pdf",
                    sizeBytes = outFile.length(),
                    localPath = outFile.absolutePath,
                    totalPageCount = actualPages,
                    isEstimatedPageCount = false,
                    isProcessedVariant = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Physically deletes local cached document files older than [retentionHours].
     */
    fun purgeExpiredLocalFiles(context: Context, retentionHours: Long): Int {
        val cutoff = System.currentTimeMillis() - (retentionHours.coerceAtLeast(24L) * 3600_000L)
        var deletedCount = 0
        docsDir(context).listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff && file.delete()) {
                deletedCount++
            }
        }
        return deletedCount
    }

    fun deleteLocalFile(path: String): Boolean {
        return try {
            File(path).delete()
        } catch (_: Exception) {
            false
        }
    }

    private fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return src
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun recompressBitmap(src: Bitmap, quality: Int): Bitmap {
        val stream = ByteArrayOutputStream()
        src.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(30, 95), stream)
        val bytes = stream.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: src
    }

    private fun drawFitCenter(canvas: Canvas, bmp: Bitmap, pageW: Int, pageH: Int, padding: Float = 8f) {
        val availW = pageW - padding * 2
        val availH = pageH - padding * 2
        val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = (pageW - drawW) / 2f
        val top = (pageH - drawH) / 2f
        canvas.drawBitmap(bmp, null, android.graphics.RectF(left, top, left + drawW, top + drawH), null)
    }
}
