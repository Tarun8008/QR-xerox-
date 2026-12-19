package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.PricingEngine
import com.example.model.PrintOrder
import com.example.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.RoseRejected
import com.example.ui.theme.SkyPrinting

@Composable
fun OrdersTrackingScreen(
    ordersState: UiState<List<PrintOrder>>,
    onPurgeOrderDocs: (PrintOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Order Tracking",
                subtitle = "Live counter-pickup progress & retention status"
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search Order ID or Tracking Token...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_tracking_search_input")
            )
        }

        when (ordersState) {
            is UiState.Loading -> items(3) { GlassShimmerBox(height = 140.dp) }
            is UiState.Error -> item {
                GlassCard { Text(ordersState.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                val filtered = ordersState.data.filter { order ->
                    val q = query.trim()
                    q.isEmpty() ||
                        order.orderCode.contains(q, ignoreCase = true) ||
                        order.trackingToken.contains(q, ignoreCase = true) ||
                        order.shopName.contains(q, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_orders_1797670161699),
                                    contentDescription = "No orders yet",
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(24.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No Print Orders Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Scan a shop QR code or pick an active shop to submit your first order.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        CustomerOrderCard(order = order, onPurgeDocs = { onPurgeOrderDocs(order) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(
    order: PrintOrder,
    onPurgeDocs: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val status = order.parsedStatus
    val statusColor = orderStatusColor(status)

    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(order.orderCode, style = MaterialTheme.typography.titleLarge)
                Text("Token: ${order.trackingToken}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            }
            StatusPill(status.label, statusColor)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("${order.shopName} • ${order.shopAddress}", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
        }

        Spacer(modifier = Modifier.height(12.dp))
        OrderTimelineBar(currentStatus = status)

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = tokens.glassBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${order.totalPrintablePages} printable pages • ${order.totalPhysicalSheets} sheets",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
            Text(
                "${order.parsedColorMode.label} • ${order.parsedPrintSides.label} • ${order.parsedPaperSize.label}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanGlow
            )
        }

        if (order.fileSummaries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            order.fileSummaries.forEach { line ->
                val parts = line.split("|")
                val fileLabel = parts.getOrNull(0) ?: line
                val meta = parts.drop(1).joinToString(" • ")
                Text("• $fileLabel ($meta)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = if (order.parsedPaymentStatus == PaymentStatus.PAID_AT_COUNTER) "Paid at Counter" else "Pay at Shop Counter",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldReady
                    )
                    Text(
                        text = "Est. ${PricingEngine.formatInr(order.estimatedAmount)} • Final ${PricingEngine.formatInr(order.finalAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                }
            }
            Text(
                PricingEngine.formatInr(order.finalAmount),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = CyanGlow
            )
        }

        if (status == OrderStatus.COMPLETED || status == OrderStatus.REJECTED) {
            Spacer(modifier = Modifier.height(10.dp))
            if (order.documentsPurged) {
                StatusPill("Documents deleted per retention policy", EmeraldReady, icon = Icons.Rounded.DeleteSweep)
            } else {
                GlassSecondaryButton(
                    text = "Purge Local Copies Now",
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = onPurgeDocs,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun OrderTimelineBar(currentStatus: OrderStatus) {
    if (currentStatus == OrderStatus.REJECTED) {
        StatusPill("Order Rejected by Shop", RoseRejected)
        return
    }
    val stages = listOf("Pending", "Accepted", "Printing", "Ready", "Done")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stages.forEachIndexed { idx, label ->
            val reached = idx <= currentStatus.stepIndex
            val dotColor = if (reached) CyanGlow else LocalGlassTokens.current.glassBorder
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else LocalGlassTokens.current.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

fun orderStatusColor(status: OrderStatus): Color = when (status) {
    OrderStatus.PENDING -> AmberPending
    OrderStatus.ACCEPTED -> ElectricBlue
    OrderStatus.PRINTING -> SkyPrinting
    OrderStatus.READY_FOR_COLLECTION -> EmeraldReady
    OrderStatus.COMPLETED -> CyanGlow
    OrderStatus.REJECTED -> RoseRejected
}
