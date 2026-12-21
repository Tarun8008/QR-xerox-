package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PdfPageItem
import com.example.model.PricingEngine
import com.example.model.UploadedDocument
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperViolet
import com.example.ui.theme.LocalGlassTokens
import com.example.util.PdfToolsEngine
import com.example.util.QrEngine
import java.io.File

@Composable
fun PdfToolsScreen(
    documents: List<UploadedDocument>,
    isBusy: Boolean,
    onImportFiles: (List<Uri>) -> Unit,
    onSaveProcessedPdf: (UploadedDocument, List<PdfPageItem>, String, Int, (UploadedDocument) -> Unit) -> Unit,
    onReplaceWithProcessed: (String, UploadedDocument) -> Unit,
    onMergePdfs: (List<UploadedDocument>) -> Unit,
    onConvertImagesToPdf: (List<UploadedDocument>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    val pdfDocs = remember(documents) { documents.filter { it.isPdf } }
    val imageDocs = remember(documents) { documents.filter { it.isImage } }

    var activePdfId by remember(pdfDocs) { mutableStateOf(pdfDocs.firstOrNull()?.localId) }
    val activePdf = pdfDocs.firstOrNull { it.localId == activePdfId } ?: pdfDocs.firstOrNull()

    val pageItems = remember(activePdf?.localId) {
        mutableStateListOf<PdfPageItem>().apply {
            activePdf?.let { doc ->
                repeat(doc.totalPageCount.coerceAtMost(40)) { idx ->
                    add(PdfPageItem(originalIndex = idx))
                }
            }
        }
    }

    var compressQuality by remember { mutableFloatStateOf(78f) }
    var splitRange by remember { mutableStateOf("1-1") }
    var pendingReplacement by remember { mutableStateOf<Pair<String, UploadedDocument>?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImportFiles(uris) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pdf_tools_banner_1797670163000),
                    contentDescription = "PDF Tools Studio",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xD91C1917), Color(0x55423611))))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill("On-Device • Originals Preserved", Color(0xFFFDE047))
                    Column {
                        Text("PDF Studio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            "Merge, split, rotate, reorder, delete, compress & convert images to PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFEF9C3)
                        )
                    }
                }
            }
        }

        // Upload actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPrimaryButton(
                    text = "Add PDFs",
                    icon = Icons.Rounded.PictureAsPdf,
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_add_pdf_button")
                )
                GlassSecondaryButton(
                    text = "Add Images",
                    icon = Icons.Rounded.Image,
                    onClick = { picker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_add_images_button")
                )
            }
        }

        // Multi-file tools: Merge PDFs & Images -> PDF
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Batch Tools", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassSecondaryButton(
                        text = "Merge (${pdfDocs.size})",
                        icon = Icons.AutoMirrored.Rounded.MergeType,
                        enabled = pdfDocs.size >= 2 && !isBusy,
                        onClick = { onMergePdfs(pdfDocs) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("merge_pdfs_button")
                    )
                    GlassSecondaryButton(
                        text = "Img→PDF (${imageDocs.size})",
                        icon = Icons.Rounded.Image,
                        enabled = imageDocs.isNotEmpty() && !isBusy,
                        onClick = { onConvertImagesToPdf(imageDocs) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("images_to_pdf_button")
                    )
                }
            }
        }

        // Active PDF selector
        if (pdfDocs.isNotEmpty()) {
            item {
                SectionHeader(title = "Select PDF to Edit", subtitle = "${pdfDocs.size} PDF(s) available")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pdfDocs, key = { it.localId }) { doc ->
                        FilterChip(
                            selected = doc.localId == activePdf?.localId,
                            onClick = { activePdfId = doc.localId },
                            label = {
                                Text(
                                    text = "${doc.fileName.take(18)} (${doc.totalPageCount}p)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        // Visual Page Editor
        if (activePdf != null) {
            item {
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activePdf.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${activePdf.totalPageCount} pages • ${PricingEngine.formatFileSize(activePdf.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted
                            )
                        }
                        IconButton(onClick = {
                            QrEngine.shareFile(context, File(activePdf.localPath), "application/pdf", "Share PDF")
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = CyanGlow)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pageItems.indices.toList(), key = { idx -> "${activePdf.localId}_${pageItems[idx].originalIndex}_$idx" }) { idx ->
                            val pageItem = pageItems[idx]
                            PdfPageThumbCard(
                                filePath = activePdf.localPath,
                                item = pageItem,
                                displayOrder = idx + 1,
                                canMoveLeft = idx > 0,
                                canMoveRight = idx < pageItems.lastIndex,
                                onRotate = {
                                    pageItems[idx] = pageItem.copy(rotationDegrees = (pageItem.rotationDegrees + 90) % 360)
                                },
                                onToggleDelete = {
                                    pageItems[idx] = pageItem.copy(deleted = !pageItem.deleted)
                                },
                                onMoveLeft = {
                                    val tmp = pageItems[idx - 1]
                                    pageItems[idx - 1] = pageItems[idx]
                                    pageItems[idx] = tmp
                                },
                                onMoveRight = {
                                    val tmp = pageItems[idx + 1]
                                    pageItems[idx + 1] = pageItems[idx]
                                    pageItems[idx] = tmp
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Compression Quality: ${compressQuality.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textMuted
                    )
                    Slider(
                        value = compressQuality,
                        onValueChange = { compressQuality = it },
                        valueRange = 35f..95f
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPrimaryButton(
                            text = "Save Edited PDF",
                            icon = Icons.Rounded.UploadFile,
                            loading = isBusy,
                            onClick = {
                                onSaveProcessedPdf(activePdf, pageItems.toList(), "edited", compressQuality.toInt()) { processed ->
                                    pendingReplacement = activePdf.localId to processed
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_edited_pdf_button")
                        )
                        GlassSecondaryButton(
                            text = "Compress",
                            icon = Icons.Rounded.Compress,
                            enabled = !isBusy,
                            onClick = {
                                onSaveProcessedPdf(activePdf, pageItems.toList(), "compressed", 55) { processed ->
                                    pendingReplacement = activePdf.localId to processed
                                }
                            },
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = splitRange,
                            onValueChange = { splitRange = it },
                            label = { Text("Split range (e.g. 1-3)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        GlassSecondaryButton(
                            text = "Split",
                            icon = Icons.Rounded.CallSplit,
                            enabled = !isBusy,
                            onClick = {
                                val parsed = parseSplitIndices(splitRange, activePdf.totalPageCount)
                                val splitItems = parsed.map { PdfPageItem(originalIndex = it) }
                                if (splitItems.isNotEmpty()) {
                                    onSaveProcessedPdf(activePdf, splitItems, "split", 85) { processed ->
                                        pendingReplacement = activePdf.localId to processed
                                    }
                                }
                            }
                        )
                    }
                }
            }
        } else {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = HyperViolet, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No PDFs Loaded", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap Add PDFs or Add Images above to organize pages, compress large files, or merge assignments before printing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    }
                }
            }
        }
    }

    pendingReplacement?.let { (origId, processed) ->
        AlertDialog(
            onDismissRequest = { pendingReplacement = null },
            title = { Text("Replace Print Version?") },
            text = {
                Text("Created '${processed.fileName}' (${processed.totalPageCount} pages, ${PricingEngine.formatFileSize(processed.sizeBytes)}). Your original file is preserved. Replace it as the active print version?")
            },
            confirmButton = {
                TextButton(onClick = {
                    onReplaceWithProcessed(origId, processed)
                    pendingReplacement = null
                }) {
                    Text("Replace Print Version")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReplacement = null }) {
                    Text("Keep Both")
                }
            }
        )
    }
}

@Composable
private fun PdfPageThumbCard(
    filePath: String,
    item: PdfPageItem,
    displayOrder: Int,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onRotate: () -> Unit,
    onToggleDelete: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var bitmap by remember(filePath, item.originalIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(filePath, item.originalIndex) {
        bitmap = PdfToolsEngine.renderPdfPageThumbnail(filePath, item.originalIndex, maxWidthPx = 220)
    }

    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.glassSurfaceStrong)
            .border(
                1.dp,
                if (item.deleted) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else tokens.glassBorder,
                RoundedCornerShape(16.dp)
            )
            .padding(8.dp)
            .alpha(if (item.deleted) 0.45f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Page ${item.originalIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(item.rotationDegrees.toFloat())
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pg $displayOrder (Orig ${item.originalIndex + 1})",
            style = MaterialTheme.typography.labelSmall,
            color = if (item.deleted) MaterialTheme.colorScheme.error else EmeraldReady
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = onMoveLeft, enabled = canMoveLeft) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move page left", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRotate) {
                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate page", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onToggleDelete) {
                Icon(
                    imageVector = if (item.deleted) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Delete,
                    contentDescription = if (item.deleted) "Restore page" else "Delete page",
                    tint = if (item.deleted) EmeraldReady else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onMoveRight, enabled = canMoveRight) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move page right", modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun parseSplitIndices(range: String, maxPages: Int): List<Int> {
    val result = mutableListOf<Int>()
    range.split(",").forEach { part ->
        val clean = part.trim()
        if (clean.contains("-")) {
            val bounds = clean.split("-").mapNotNull { it.trim().toIntOrNull() }
            if (bounds.size == 2) {
                val start = bounds[0].coerceIn(1, maxPages)
                val end = bounds[1].coerceIn(1, maxPages)
                for (p in minOf(start, end)..maxOf(start, end)) result.add(p - 1)
            }
        } else {
            clean.toIntOrNull()?.takeIf { it in 1..maxPages }?.let { result.add(it - 1) }
        }
    }
    return result.distinct()
}
