package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ColorMode
import com.example.model.PaperSize
import com.example.model.PriceBreakdown
import com.example.model.PricingEngine
import com.example.model.PrintOrder
import com.example.model.PrintSides
import com.example.model.Shop
import com.example.model.UploadedDocument
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperViolet
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopPageScreen(
    shop: Shop,
    documents: List<UploadedDocument>,
    colorMode: ColorMode,
    printSides: PrintSides,
    paperSize: PaperSize,
    stapling: Boolean,
    spiralBinding: Boolean,
    lamination: Boolean,
    instructions: String,
    priceBreakdown: PriceBreakdown?,
    isBusy: Boolean,
    lastCreatedOrder: PrintOrder?,
    onBack: () -> Unit,
    onImportFiles: (List<Uri>) -> Unit,
    onOpenPdfTools: () -> Unit,
    onRemoveDoc: (String) -> Unit,
    onUpdateCopies: (String, Int) -> Unit,
    onUpdatePageRange: (String, String) -> Unit,
    onMoveDoc: (Int, Int) -> Unit,
    onSetColorMode: (ColorMode) -> Unit,
    onSetPrintSides: (PrintSides) -> Unit,
    onSetPaperSize: (PaperSize) -> Unit,
    onSetStapling: (Boolean) -> Unit,
    onSetSpiralBinding: (Boolean) -> Unit,
    onSetLamination: (Boolean) -> Unit,
    onSetInstructions: (String) -> Unit,
    onSubmitOrder: () -> Unit,
    onDismissConfirmation: () -> Unit,
    onTrackOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current

    val anyDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImportFiles(uris) }

    val pdfOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) onImportFiles(uris) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Shop header (strictly NO private mobile number exposed)
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("shop_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to shops"
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_shop_campus_logo_1797670161103),
                        contentDescription = shop.shopName,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, tokens.glassBorder, RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shop.shopName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${shop.address}, ${shop.city} - ${shop.pinCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted,
                                maxLines = 2
                            )
                        }
                    }
                }
                if (shop.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = shop.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill("B&W ${PricingEngine.formatInr(shop.bwSingleRate)}/pg", ElectricBlue)
                    StatusPill("Color ${PricingEngine.formatInr(shop.colorSingleRate)}/pg", HyperViolet)
                    StatusPill("B&W Duplex ${PricingEngine.formatInr(shop.bwDoubleRate)}/sh", CyanGlow)
                    StatusPill("Pay at Counter", EmeraldReady)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pickup: ${shop.collectionInstructions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            }
        }

        // Two clearly visible upload options
        item {
            SectionHeader(
                title = "Upload Documents",
                subtitle = "Max ${shop.maxUploadMb}MB • Auto-deleted ${shop.retentionHours}h after completion"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPrimaryButton(
                    text = "Upload Files",
                    icon = Icons.Rounded.UploadFile,
                    onClick = {
                        anyDocLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "image/jpeg",
                                "image/png",
                                "image/webp",
                                "text/plain",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_device_files_button")
                )
                GlassPrimaryButton(
                    text = "Upload PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    accentGradient = listOf(CyanGlow, ElectricBlue),
                    onClick = { pdfOnlyLauncher.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_pdf_only_button")
                )
            }
            if (documents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                GlassSecondaryButton(
                    text = "Open PDF Editing Tools",
                    icon = Icons.Rounded.PictureAsPdf,
                    onClick = onOpenPdfTools,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_open_pdf_tools_button")
                )
            }
        }

        // Uploaded documents list with page count, range, copies, reorder
        if (documents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Selected Files (${documents.size})",
                    subtitle = "Actual PDF pages counted locally"
                )
            }
            itemsIndexed(documents, key = { _, doc -> doc.localId }) { idx, doc ->
                val selectedPages = PricingEngine.parseSelectedPageCount(doc.pageRangeInput, doc.totalPageCount)
                val printable = selectedPages * doc.copies
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    (if (doc.isPdf) HyperViolet else if (doc.isImage) CyanGlow else ElectricBlue)
                                        .copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    doc.isPdf -> Icons.Rounded.PictureAsPdf
                                    doc.isImage -> Icons.Rounded.Image
                                    else -> Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = when {
                                    doc.isPdf -> HyperViolet
                                    doc.isImage -> CyanGlow
                                    else -> ElectricBlue
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${doc.extension.uppercase()} • ${PricingEngine.formatFileSize(doc.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted
                                )
                                StatusPill(
                                    label = if (doc.isEstimatedPageCount) "~${doc.totalPageCount}p est" else "${doc.totalPageCount}p",
                                    color = if (doc.isEstimatedPageCount) AmberPending else EmeraldReady
                                )
                            }
                        }
                        IconButton(onClick = { onMoveDoc(idx, -1) }, enabled = idx > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(onClick = { onMoveDoc(idx, 1) }, enabled = idx < documents.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                        }
                        IconButton(onClick = { onRemoveDoc(doc.localId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove file", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = doc.pageRangeInput,
                            onValueChange = { onUpdatePageRange(doc.localId, it) },
                            label = { Text("Pages (e.g. 1-5)") },
                            placeholder = { Text("All (${doc.totalPageCount})") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, tokens.glassBorder, RoundedCornerShape(14.dp))
                        ) {
                            IconButton(onClick = { onUpdateCopies(doc.localId, doc.copies - 1) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease copies")
                            }
                            Text(
                                text = "${doc.copies}x",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { onUpdateCopies(doc.localId, doc.copies + 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase copies")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$selectedPages selected × ${doc.copies} copies = $printable printable pages",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                }
            }
        }

        // Printing Options
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Print, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Printing Options",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Text("Color Mode", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                val colorOptions = buildList {
                    add(ColorMode.BW)
                    if ("COLOR" in shop.services) add(ColorMode.COLOR)
                }
                GlassSegmentedControl(
                    options = colorOptions,
                    selected = colorMode,
                    labelFor = { it.label },
                    onSelect = onSetColorMode
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Print Sides", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                val sideOptions = buildList {
                    add(PrintSides.SINGLE)
                    if ("DOUBLE_SIDED" in shop.services) add(PrintSides.DOUBLE)
                }
                GlassSegmentedControl(
                    options = sideOptions,
                    selected = printSides,
                    labelFor = { it.label },
                    onSelect = onSetPrintSides
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Paper Size", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                val paperOptions = PaperSize.entries.filter { it.name in shop.paperSizes }.ifEmpty { listOf(PaperSize.A4) }
                GlassSegmentedControl(
                    options = paperOptions,
                    selected = paperSize,
                    labelFor = { it.label },
                    onSelect = onSetPaperSize
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Finishing & Binding", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if ("STAPLING" in shop.services) {
                        FilterChip(
                            selected = stapling,
                            onClick = { onSetStapling(!stapling) },
                            label = { Text("Stapling (+${PricingEngine.formatInr(shop.staplingRate)})") }
                        )
                    }
                    if ("SPIRAL_BINDING" in shop.services) {
                        FilterChip(
                            selected = spiralBinding,
                            onClick = { onSetSpiralBinding(!spiralBinding) },
                            label = { Text("Spiral (+${PricingEngine.formatInr(shop.spiralBindingRate)})") }
                        )
                    }
                    if ("LAMINATION" in shop.services) {
                        FilterChip(
                            selected = lamination,
                            onClick = { onSetLamination(!lamination) },
                            label = { Text("Lamination (+${PricingEngine.formatInr(shop.laminationRate)}/sh)") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = instructions,
                    onValueChange = onSetInstructions,
                    label = { Text("Custom printing instructions") },
                    placeholder = { Text("e.g., Cover page in color, rest B&W") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Price breakdown & Submit
        if (priceBreakdown != null && documents.isNotEmpty()) {
            item {
                GlassCard(
                    strong = true,
                    borderColor = CyanGlow.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Estimated Price Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BreakdownRow("Total Printable Pages", "${priceBreakdown.totalPrintablePages} pages")
                    BreakdownRow("Physical Sheets Required", "${priceBreakdown.totalPhysicalSheets} sheets")
                    BreakdownRow("Base Printing Subtotal", PricingEngine.formatInr(priceBreakdown.basePrintingSubtotal))
                    if (priceBreakdown.staplingFee > 0) BreakdownRow("Stapling", PricingEngine.formatInr(priceBreakdown.staplingFee))
                    if (priceBreakdown.spiralBindingFee > 0) BreakdownRow("Spiral Binding", PricingEngine.formatInr(priceBreakdown.spiralBindingFee))
                    if (priceBreakdown.laminationFee > 0) BreakdownRow("Lamination", PricingEngine.formatInr(priceBreakdown.laminationFee))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.glassBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Estimated Total", style = MaterialTheme.typography.titleMedium)
                            Text("Payment: Pay at Shop Counter", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                        }
                        Text(
                            text = PricingEngine.formatInr(priceBreakdown.estimatedTotal),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = CyanGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassPrimaryButton(
                        text = "Submit Print Order",
                        icon = Icons.Rounded.Send,
                        loading = isBusy,
                        onClick = onSubmitOrder,
                        accentGradient = listOf(ElectricBlue, HyperViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_order_button")
                    )
                }
            }
        }
    }

    // Order Confirmation Dialog
    if (lastCreatedOrder != null) {
        AlertDialog(
            onDismissRequest = onDismissConfirmation,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldReady)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Order Confirmed!")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Order ID: ${lastCreatedOrder.orderCode}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Shop: ${lastCreatedOrder.shopName}\n${lastCreatedOrder.shopAddress}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Estimated: ${PricingEngine.formatInr(lastCreatedOrder.estimatedAmount)} • Pay directly at counter",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldReady
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tracking Token", style = MaterialTheme.typography.labelSmall)
                            Text(lastCreatedOrder.trackingToken, style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Tracking Token", lastCreatedOrder.trackingToken))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy tracking token")
                        }
                    }
                    Text(
                        text = "Documents are automatically purged ${lastCreatedOrder.retentionHours}h after completion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDismissConfirmation()
                    onTrackOrders()
                }) {
                    Text("Track Order")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirmation) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = LocalGlassTokens.current.textMuted)
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
