package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PricingEngine
import com.example.model.Shop
import com.example.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperViolet
import com.example.ui.theme.LocalGlassTokens

@Composable
fun CustomerHomeScreen(
    shopsState: UiState<List<Shop>>,
    onScanQrClick: () -> Unit,
    onOpenPdfTools: () -> Unit,
    onOpenShop: (Shop) -> Unit,
    onOpenOwnerTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val tokens = LocalGlassTokens.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_liquid_glass_1797670161122),
                    contentDescription = "QR Xerox digital printing hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xD9050A18), Color(0x660B132B))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        label = "Free Forever • Pay at Counter",
                        color = EmeraldReady,
                        icon = Icons.Rounded.CheckCircle
                    )
                    Column {
                        Text(
                            text = "Print Without Waiting",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scan a shop QR, edit PDFs, get exact pricing, and collect at the counter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFDBEAFE),
                            maxLines = 2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPrimaryButton(
                            text = "Scan Shop QR",
                            icon = Icons.Rounded.QrCodeScanner,
                            onClick = onScanQrClick,
                            accentGradient = listOf(CyanGlow, ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_scan_qr_button")
                        )
                        GlassSecondaryButton(
                            text = "PDF Tools",
                            icon = Icons.Rounded.PictureAsPdf,
                            onClick = onOpenPdfTools,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_pdf_tools_button")
                        )
                    }
                }
            }
        }

        // Quick action strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    onClick = onOpenPdfTools,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_upload_pdf_card"),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ElectricBlue)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "PDF Studio",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Merge, split, rotate",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                }
                GlassCard(
                    onClick = onOpenOwnerTab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_register_shop_card"),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HyperViolet.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = HyperViolet)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "For Xerox Shops",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Get your free QR",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                }
            }
        }

        // Active Shops Directory Header + Search
        item {
            SectionHeader(
                title = "Active Xerox Shops",
                subtitle = "Tap any shop to upload documents & print"
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search shop name or city...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_search_input")
            )
        }

        when (shopsState) {
            is UiState.Loading -> {
                items(3) {
                    GlassShimmerBox(height = 112.dp)
                }
            }
            is UiState.Error -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Could not load shops",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = shopsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    }
                }
            }
            is UiState.Success -> {
                val filtered = shopsState.data.filter { shop ->
                    val q = searchQuery.trim()
                    q.isEmpty() ||
                        shop.shopName.contains(q, ignoreCase = true) ||
                        shop.city.contains(q, ignoreCase = true) ||
                        shop.address.contains(q, ignoreCase = true)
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
                                    contentDescription = "No active shops yet",
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(22.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Active Shops Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Register your own Xerox shop in My Shop to generate your first live QR code and start receiving orders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                GlassPrimaryButton(
                                    text = "Register a Xerox Shop",
                                    icon = Icons.Rounded.Storefront,
                                    onClick = onOpenOwnerTab
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { shop ->
                        AnimatedVisibility(visible = true, enter = fadeIn()) {
                            ShopDirectoryCard(
                                shop = shop,
                                onClick = { onOpenShop(shop) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopDirectoryCard(
    shop: Shop,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shop_card_${shop.id}"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.img_shop_campus_logo_1797670161103),
                contentDescription = "${shop.shopName} logo",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shop.shopName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = CyanGlow,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${shop.address}, ${shop.city}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        label = "B&W ${PricingEngine.formatInr(shop.bwSingleRate)}/pg",
                        color = ElectricBlue
                    )
                    StatusPill(
                        label = "Color ${PricingEngine.formatInr(shop.colorSingleRate)}/pg",
                        color = HyperViolet
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open shop",
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
