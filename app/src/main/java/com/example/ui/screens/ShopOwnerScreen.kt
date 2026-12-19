package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.PricingEngine
import com.example.model.PrintOrder
import com.example.model.Shop
import com.example.model.ShopPrivateInfo
import com.example.model.ShopStatus
import com.example.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperViolet
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.RoseRejected
import com.example.util.QrEngine

private enum class OwnerSubTab(val label: String) {
    ORDERS("Orders"),
    QR("QR Poster"),
    SETTINGS("Settings")
}

@Composable
fun ShopOwnerScreen(
    ownerShopsState: UiState<List<Shop>>,
    ownerOrdersState: UiState<List<PrintOrder>>,
    privateInfo: ShopPrivateInfo?,
    defaultOwnerName: String,
    isBusy: Boolean,
    onLoadPrivateInfo: (String) -> Unit,
    onRegisterShop: (
        String, String, String, String, String, String, String, String,
        Double, Double, Double, Double, Double, Double, Double,
        List<String>, List<String>, Long, Long
    ) -> Unit,
    onUpdateSettings: (
        String, String, String, String, String, String, String,
        Double, Double, Double, Double, Double, Double, Double,
        List<String>, List<String>, Long, Long, String?
    ) -> Unit,
    onRegenerateQr: (String) -> Unit,
    onUpdateOrderStatus: (PrintOrder, OrderStatus, Double, PaymentStatus, String, String) -> Unit,
    onPurgeOrderDocs: (PrintOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val shops = (ownerShopsState as? UiState.Success)?.data.orEmpty()
    val primaryShop = shops.firstOrNull()

    if (primaryShop == null) {
        ShopRegistrationView(
            defaultOwnerName = defaultOwnerName,
            isBusy = isBusy,
            onRegisterShop = onRegisterShop,
            modifier = modifier
        )
    } else {
        LaunchedEffect(primaryShop.id) {
            onLoadPrivateInfo(primaryShop.id)
        }
        OwnerDashboardContent(
            shop = primaryShop,
            orders = (ownerOrdersState as? UiState.Success)?.data.orEmpty(),
            privateInfo = privateInfo,
            isBusy = isBusy,
            onUpdateSettings = onUpdateSettings,
            onRegenerateQr = onRegenerateQr,
            onUpdateOrderStatus = onUpdateOrderStatus,
            onPurgeOrderDocs = onPurgeOrderDocs,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopRegistrationView(
    defaultOwnerName: String,
    isBusy: Boolean,
    onRegisterShop: (
        String, String, String, String, String, String, String, String,
        Double, Double, Double, Double, Double, Double, Double,
        List<String>, List<String>, Long, Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var shopName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(defaultOwnerName) }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var privateMobile by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var collectionInstructions by remember { mutableStateOf("Show Order ID and pay at the counter.") }
    var bwSingle by remember { mutableStateOf("2") }
    var colorSingle by remember { mutableStateOf("10") }
    var bwDouble by remember { mutableStateOf("3") }
    var colorDouble by remember { mutableStateOf("18") }
    var retention by remember { mutableStateOf("48") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Register Your Xerox Shop", style = MaterialTheme.typography.headlineSmall)
                        Text("Free forever • Instant unique QR code", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(shopName, { shopName = it }, label = { Text("Shop Name *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("reg_shop_name"))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(ownerName, { ownerName = it }, label = { Text("Owner Name *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(address, { address = it }, label = { Text("Shop Address *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("reg_shop_address"))
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(city, { city = it }, label = { Text("City *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).testTag("reg_shop_city"))
                    OutlinedTextField(pinCode, { pinCode = it }, label = { Text("PIN Code *") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(0.75f).testTag("reg_shop_pin"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    privateMobile, { privateMobile = it },
                    label = { Text("Private Mobile (never shown to customers)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(description, { description = it }, label = { Text("Shop Description") }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(collectionInstructions, { collectionInstructions = it }, label = { Text("Collection Instructions") }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                Text("Default Printing Rates (₹)", style = MaterialTheme.typography.titleSmall, color = tokens.textMuted)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(bwSingle, { bwSingle = it }, label = { Text("B&W Single") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(colorSingle, { colorSingle = it }, label = { Text("Color Single") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(bwDouble, { bwDouble = it }, label = { Text("B&W Duplex") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(colorDouble, { colorDouble = it }, label = { Text("Color Duplex") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(retention, { retention = it }, label = { Text("Document Auto-Delete Retention (hours, 24–72)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                GlassPrimaryButton(
                    text = "Register Shop & Generate QR",
                    icon = Icons.Rounded.QrCode2,
                    loading = isBusy,
                    enabled = shopName.length >= 2 && address.length >= 4 && city.length >= 2 && pinCode.length >= 4,
                    onClick = {
                        onRegisterShop(
                            shopName, ownerName, address, city, pinCode, description,
                            collectionInstructions, privateMobile,
                            bwSingle.toDoubleOrNull() ?: 2.0,
                            colorSingle.toDoubleOrNull() ?: 10.0,
                            bwDouble.toDoubleOrNull() ?: 3.0,
                            colorDouble.toDoubleOrNull() ?: 18.0,
                            5.0, 35.0, 25.0,
                            listOf("BW", "COLOR", "DOUBLE_SIDED", "STAPLING", "SPIRAL_BINDING", "LAMINATION"),
                            listOf("A4", "A3", "LEGAL"),
                            50L,
                            (retention.toLongOrNull() ?: 48L).coerceIn(24L, 168L)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("submit_register_shop_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerDashboardContent(
    shop: Shop,
    orders: List<PrintOrder>,
    privateInfo: ShopPrivateInfo?,
    isBusy: Boolean,
    onUpdateSettings: (
        String, String, String, String, String, String, String,
        Double, Double, Double, Double, Double, Double, Double,
        List<String>, List<String>, Long, Long, String?
    ) -> Unit,
    onRegenerateQr: (String) -> Unit,
    onUpdateOrderStatus: (PrintOrder, OrderStatus, Double, PaymentStatus, String, String) -> Unit,
    onPurgeOrderDocs: (PrintOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var subTab by remember { mutableStateOf(OwnerSubTab.ORDERS) }
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }

    val pendingCount = orders.count { it.parsedStatus == OrderStatus.PENDING }
    val printingCount = orders.count { it.parsedStatus == OrderStatus.PRINTING }
    val readyCount = orders.count { it.parsedStatus == OrderStatus.READY_FOR_COLLECTION }
    val completedRevenue = orders.filter { it.parsedPaymentStatus == PaymentStatus.PAID_AT_COUNTER }.sumOf { it.finalAmount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(shop.shopName, style = MaterialTheme.typography.headlineSmall)
                        Text("${shop.address}, ${shop.city}", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    }
                    StatusPill(
                        label = shop.parsedStatus.label,
                        color = if (shop.parsedStatus == ShopStatus.ACTIVE) EmeraldReady else AmberPending
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard("Pending", "$pendingCount", AmberPending, Icons.Rounded.Print, Modifier.weight(1f))
                    GlassStatCard("Printing", "$printingCount", ElectricBlue, Icons.Rounded.Print, Modifier.weight(1f))
                    GlassStatCard("Ready", "$readyCount", EmeraldReady, Icons.Rounded.CheckCircle, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard("Total Orders", "${orders.size}", HyperViolet, Icons.Rounded.Storefront, Modifier.weight(1f))
                    GlassStatCard("Counter Sales", PricingEngine.formatInr(completedRevenue), CyanGlow, Icons.Rounded.Payments, Modifier.weight(1f))
                }
            }
        }

        item {
            GlassSegmentedControl(
                options = OwnerSubTab.entries,
                selected = subTab,
                labelFor = { it.label },
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            OwnerSubTab.ORDERS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Order Queue", "${orders.size} total orders", modifier = Modifier.weight(1f))
                        GlassSecondaryButton(
                            text = "CSV",
                            icon = Icons.Rounded.Download,
                            enabled = orders.isNotEmpty(),
                            onClick = {
                                val file = QrEngine.exportOrdersCsv(context, shop.shopName, orders)
                                QrEngine.shareFile(context, file, "text/csv", "Export Orders Report")
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All") })
                        listOf(OrderStatus.PENDING, OrderStatus.ACCEPTED, OrderStatus.PRINTING, OrderStatus.READY_FOR_COLLECTION, OrderStatus.COMPLETED).forEach { st ->
                            FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.label) })
                        }
                    }
                }
                val visibleOrders = if (statusFilter == null) orders else orders.filter { it.parsedStatus == statusFilter }
                if (visibleOrders.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No orders match this filter.", style = MaterialTheme.typography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                } else {
                    items(visibleOrders, key = { it.id }) { order ->
                        OwnerOrderCard(
                            order = order,
                            isBusy = isBusy,
                            onUpdateOrderStatus = onUpdateOrderStatus,
                            onPurgeDocs = { onPurgeOrderDocs(order) }
                        )
                    }
                }
            }

            OwnerSubTab.QR -> {
                item {
                    val qrBitmap = remember(shop.publicUrl) {
                        val badge = shop.shopName.split(" ").take(2).joinToString("") { it.take(1) }.ifEmpty { "QX" }
                        QrEngine.generateQrBitmap(shop.publicUrl, 640, badge)
                    }
                    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Unique Shop QR Code", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(shop.publicUrl, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .size(230.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.White)
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Unique shop QR code",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                GlassPrimaryButton(
                                    text = "Share QR PNG",
                                    icon = Icons.Rounded.Share,
                                    onClick = {
                                        val png = QrEngine.exportQrPng(context, shop)
                                        QrEngine.shareFile(context, png, "image/png", "Share Shop QR PNG")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                GlassSecondaryButton(
                                    text = "Poster PDF",
                                    icon = Icons.Rounded.PictureAsPdf,
                                    onClick = {
                                        val pdf = QrEngine.exportQrPosterPdf(context, shop)
                                        QrEngine.shareFile(context, pdf, "application/pdf", "Print QR Poster PDF")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassSecondaryButton(
                                text = "Regenerate QR Token",
                                icon = Icons.Rounded.Refresh,
                                enabled = !isBusy,
                                onClick = { onRegenerateQr(shop.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            OwnerSubTab.SETTINGS -> {
                item {
                    ShopSettingsForm(
                        shop = shop,
                        privateInfo = privateInfo,
                        isBusy = isBusy,
                        onSave = onUpdateSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerOrderCard(
    order: PrintOrder,
    isBusy: Boolean,
    onUpdateOrderStatus: (PrintOrder, OrderStatus, Double, PaymentStatus, String, String) -> Unit,
    onPurgeDocs: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var finalAmtText by remember(order.id, order.finalAmount) { mutableStateOf(order.finalAmount.toString()) }
    var internalNotes by remember(order.id, order.internalNotes) { mutableStateOf(order.internalNotes) }
    val status = order.parsedStatus

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${order.orderCode} • ${order.customerName}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${order.totalPrintablePages} printable pages • ${order.totalPhysicalSheets} sheets • ${order.parsedColorMode.label} ${order.parsedPrintSides.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            }
            StatusPill(status.label, orderStatusColor(status))
        }
        Spacer(modifier = Modifier.height(6.dp))
        order.fileSummaries.forEach { line ->
            Text("• ${line.replace("|", " · ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (order.instructions.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Note: ${order.instructions}", style = MaterialTheme.typography.bodySmall, color = CyanGlow)
        }

        if (status != OrderStatus.COMPLETED && status != OrderStatus.REJECTED) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.glassBorder)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = finalAmtText,
                    onValueChange = { finalAmtText = it },
                    label = { Text("Final Amount (₹)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.65f)
                )
                OutlinedTextField(
                    value = internalNotes,
                    onValueChange = { internalNotes = it },
                    label = { Text("Internal Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            val amt = finalAmtText.toDoubleOrNull() ?: order.finalAmount
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (status) {
                    OrderStatus.PENDING -> {
                        GlassPrimaryButton(
                            text = "Accept",
                            enabled = !isBusy,
                            onClick = { onUpdateOrderStatus(order, OrderStatus.ACCEPTED, amt, PaymentStatus.UNPAID, internalNotes, "Accepted by shop") },
                            modifier = Modifier.weight(1f)
                        )
                        GlassSecondaryButton(
                            text = "Reject",
                            enabled = !isBusy,
                            onClick = { onUpdateOrderStatus(order, OrderStatus.REJECTED, amt, PaymentStatus.UNPAID, internalNotes, internalNotes) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OrderStatus.ACCEPTED -> {
                        GlassPrimaryButton(
                            text = "Start Printing",
                            enabled = !isBusy,
                            onClick = { onUpdateOrderStatus(order, OrderStatus.PRINTING, amt, PaymentStatus.UNPAID, internalNotes, "Printing started") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OrderStatus.PRINTING -> {
                        GlassPrimaryButton(
                            text = "Mark Ready for Pickup",
                            accentGradient = listOf(EmeraldReady, CyanGlow),
                            enabled = !isBusy,
                            onClick = { onUpdateOrderStatus(order, OrderStatus.READY_FOR_COLLECTION, amt, PaymentStatus.UNPAID, internalNotes, "Ready at counter") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OrderStatus.READY_FOR_COLLECTION -> {
                        GlassPrimaryButton(
                            text = "Confirm Counter Payment & Complete",
                            icon = Icons.Rounded.Payments,
                            accentGradient = listOf(EmeraldReady, ElectricBlue),
                            enabled = !isBusy,
                            onClick = { onUpdateOrderStatus(order, OrderStatus.COMPLETED, amt, PaymentStatus.PAID_AT_COUNTER, internalNotes, "Paid ₹$amt at counter") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {}
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    label = "${order.parsedPaymentStatus.label} (${PricingEngine.formatInr(order.finalAmount)})",
                    color = if (status == OrderStatus.COMPLETED) EmeraldReady else RoseRejected
                )
                if (!order.documentsPurged) {
                    GlassSecondaryButton(text = "Purge Files", onClick = onPurgeDocs)
                }
            }
        }
    }
}

@Composable
private fun ShopSettingsForm(
    shop: Shop,
    privateInfo: ShopPrivateInfo?,
    isBusy: Boolean,
    onSave: (
        String, String, String, String, String, String, String,
        Double, Double, Double, Double, Double, Double, Double,
        List<String>, List<String>, Long, Long, String?
    ) -> Unit
) {
    var shopName by remember(shop.id) { mutableStateOf(shop.shopName) }
    var address by remember(shop.id) { mutableStateOf(shop.address) }
    var city by remember(shop.id) { mutableStateOf(shop.city) }
    var pin by remember(shop.id) { mutableStateOf(shop.pinCode) }
    var desc by remember(shop.id) { mutableStateOf(shop.description) }
    var instructions by remember(shop.id) { mutableStateOf(shop.collectionInstructions) }
    var privateMobile by remember(privateInfo?.privateMobile) { mutableStateOf(privateInfo?.privateMobile ?: "") }
    var bwS by remember(shop.id) { mutableStateOf(shop.bwSingleRate.toString()) }
    var colS by remember(shop.id) { mutableStateOf(shop.colorSingleRate.toString()) }
    var bwD by remember(shop.id) { mutableStateOf(shop.bwDoubleRate.toString()) }
    var colD by remember(shop.id) { mutableStateOf(shop.colorDoubleRate.toString()) }
    var staple by remember(shop.id) { mutableStateOf(shop.staplingRate.toString()) }
    var spiral by remember(shop.id) { mutableStateOf(shop.spiralBindingRate.toString()) }
    var lam by remember(shop.id) { mutableStateOf(shop.laminationRate.toString()) }
    var maxMb by remember(shop.id) { mutableStateOf(shop.maxUploadMb.toString()) }
    var retention by remember(shop.id) { mutableStateOf(shop.retentionHours.toString()) }

    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = CyanGlow)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Shop Profile & Printing Rates", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(shopName, { shopName = it }, label = { Text("Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(address, { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(pin, { pin = it }, label = { Text("PIN") }, singleLine = true, modifier = Modifier.weight(0.7f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(privateMobile, { privateMobile = it }, label = { Text("Private Mobile (hidden from customers)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(instructions, { instructions = it }, label = { Text("Collection Instructions") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(bwS, { bwS = it }, label = { Text("B&W 1-side") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(colS, { colS = it }, label = { Text("Color 1-side") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(bwD, { bwD = it }, label = { Text("B&W 2-side") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(colD, { colD = it }, label = { Text("Color 2-side") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(staple, { staple = it }, label = { Text("Staple") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(spiral, { spiral = it }, label = { Text("Spiral") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(lam, { lam = it }, label = { Text("Laminate") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(maxMb, { maxMb = it }, label = { Text("Max MB") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(retention, { retention = it }, label = { Text("Retention (hrs)") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(14.dp))
        GlassPrimaryButton(
            text = "Save Settings",
            loading = isBusy,
            onClick = {
                onSave(
                    shop.id, shopName, address, city, pin, desc, instructions,
                    bwS.toDoubleOrNull() ?: shop.bwSingleRate,
                    colS.toDoubleOrNull() ?: shop.colorSingleRate,
                    bwD.toDoubleOrNull() ?: shop.bwDoubleRate,
                    colD.toDoubleOrNull() ?: shop.colorDoubleRate,
                    staple.toDoubleOrNull() ?: shop.staplingRate,
                    spiral.toDoubleOrNull() ?: shop.spiralBindingRate,
                    lam.toDoubleOrNull() ?: shop.laminationRate,
                    shop.services, shop.paperSizes,
                    (maxMb.toLongOrNull() ?: shop.maxUploadMb).coerceIn(1L, 200L),
                    (retention.toLongOrNull() ?: shop.retentionHours).coerceIn(24L, 168L),
                    privateMobile
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
