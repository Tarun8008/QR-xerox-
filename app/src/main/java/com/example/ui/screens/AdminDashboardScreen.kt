package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AuditLog
import com.example.model.PlatformSettings
import com.example.model.Shop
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

private enum class AdminSubTab(val label: String) {
    SHOPS("Shops"),
    AUDIT("Audit Logs"),
    PLATFORM("Settings")
}

@Composable
fun AdminDashboardScreen(
    allShopsState: UiState<List<Shop>>,
    auditLogsState: UiState<List<AuditLog>>,
    platformSettings: PlatformSettings,
    isBusy: Boolean,
    onSetShopStatus: (Shop, ShopStatus) -> Unit,
    onSavePlatformSettings: (Long, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val shops = (allShopsState as? UiState.Success)?.data.orEmpty()
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    var subTab by remember { mutableStateOf(AdminSubTab.SHOPS) }
    var search by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CyanGlow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Platform Admin Console", style = MaterialTheme.typography.headlineSmall)
                        Text("Free multi-shop platform • Zero subscriptions", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard("Total Shops", "${shops.size}", ElectricBlue, Icons.Rounded.Storefront, Modifier.weight(1f))
                    GlassStatCard("Active", "${shops.count { it.parsedStatus == ShopStatus.ACTIVE }}", EmeraldReady, Icons.Rounded.CheckCircle, Modifier.weight(1f))
                    GlassStatCard("Pending", "${shops.count { it.parsedStatus == ShopStatus.PENDING }}", AmberPending, Icons.Rounded.PendingActions, Modifier.weight(1f))
                }
            }
        }

        item {
            GlassSegmentedControl(
                options = AdminSubTab.entries,
                selected = subTab,
                labelFor = { it.label },
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            AdminSubTab.SHOPS -> {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Filter shops by name or city...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val filtered = shops.filter {
                    val q = search.trim()
                    q.isEmpty() || it.shopName.contains(q, ignoreCase = true) || it.city.contains(q, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item { GlassCard { Text("No registered shops found.", color = tokens.textMuted) } }
                } else {
                    items(filtered, key = { it.id }) { shop ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shop.shopName, style = MaterialTheme.typography.titleMedium)
                                    Text("${shop.ownerName} • ${shop.city} (${shop.pinCode})", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                                }
                                StatusPill(
                                    label = shop.parsedStatus.label,
                                    color = when (shop.parsedStatus) {
                                        ShopStatus.ACTIVE -> EmeraldReady
                                        ShopStatus.PENDING -> AmberPending
                                        ShopStatus.SUSPENDED, ShopStatus.REJECTED -> RoseRejected
                                        ShopStatus.DEACTIVATED -> HyperViolet
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (shop.parsedStatus != ShopStatus.ACTIVE) {
                                    GlassPrimaryButton(
                                        text = "Approve / Activate",
                                        icon = Icons.Rounded.CheckCircle,
                                        enabled = !isBusy,
                                        accentGradient = listOf(EmeraldReady, ElectricBlue),
                                        onClick = { onSetShopStatus(shop, ShopStatus.ACTIVE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (shop.parsedStatus != ShopStatus.SUSPENDED) {
                                    GlassSecondaryButton(
                                        text = "Suspend",
                                        icon = Icons.Rounded.Block,
                                        enabled = !isBusy,
                                        onClick = { onSetShopStatus(shop, ShopStatus.SUSPENDED) },
                                        modifier = Modifier.weight(0.75f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AdminSubTab.AUDIT -> {
                item { SectionHeader("Security & Activity Audit Logs", "${logs.size} immutable entries") }
                if (logs.isEmpty()) {
                    item { GlassCard { Text("No audit entries yet.", color = tokens.textMuted) } }
                } else {
                    items(logs, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = CyanGlow)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(log.action, style = MaterialTheme.typography.titleSmall)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                                    Text("${log.targetType}: ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                }
                            }
                        }
                    }
                }
            }

            AdminSubTab.PLATFORM -> {
                item {
                    var retHours by remember(platformSettings.defaultRetentionHours) { mutableStateOf(platformSettings.defaultRetentionHours.toString()) }
                    var maxMb by remember(platformSettings.maxUploadLimitMb) { mutableStateOf(platformSettings.maxUploadLimitMb.toString()) }
                    var autoApprove by remember(platformSettings.autoApproveShops) { mutableStateOf(platformSettings.autoApproveShops) }
                    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                        Text("Global Platform Settings", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(retHours, { retHours = it }, label = { Text("Default Retention Hours (24–168)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(maxMb, { maxMb = it }, label = { Text("Max Upload Limit (MB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-approve new shops", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = autoApprove, onCheckedChange = { autoApprove = it })
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassPrimaryButton(
                            text = "Save Platform Settings",
                            loading = isBusy,
                            onClick = {
                                onSavePlatformSettings(
                                    (retHours.toLongOrNull() ?: 48L).coerceIn(24L, 168L),
                                    (maxMb.toLongOrNull() ?: 50L).coerceIn(5L, 200L),
                                    autoApprove
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
