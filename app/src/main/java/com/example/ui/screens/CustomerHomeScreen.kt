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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.QrXerox3DLogo
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WebsiteFooter
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.HyperViolet
import com.example.ui.theme.LightYellow
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SunYellow

@Composable
fun CustomerHomeScreen(
    shopsState: UiState<List<Shop>>,
    isCloudConnected: Boolean,
    onScanQrClick: () -> Unit,
    onOpenPdfTools: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenShop: (Shop) -> Unit,
    onOpenOwnerTab: () -> Unit,
    onOpenAdminTab: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val tokens = LocalGlassTokens.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // White & Light Yellow Hero with Animated 3D QR Xerox Logo
        item {
            val heroBrush = if (tokens.isDark) {
                Brush.verticalGradient(listOf(Color(0xFF282214), Color(0xFF1A160E)))
            } else {
                Brush.verticalGradient(
                    colors = listOf(PureWhite, CreamSurface, LightYellow.copy(alpha = 0.85f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(heroBrush)
                    .border(1.2.dp, tokens.glassBorder, RoundedCornerShape(30.dp))
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatusPill(
                        label = "Free Forever • Pay at Counter",
                        color = EmeraldReady,
                        icon = Icons.Rounded.CheckCircle
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Interactive 3D Rotating Logo Animation
                    QrXerox3DLogo(
                        size = 148.dp,
                        interactive = true,
                        showOrbitRing = true,
                        showShadow = true,
                        modifier = Modifier.testTag("home_3d_logo")
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Tap logo to spin 3D",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Print Without Waiting",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Scan any shop QR, upload or edit PDFs, see exact pricing instantly, and pay directly at the counter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassPrimaryButton(
                            text = "Scan Shop QR",
                            icon = Icons.Rounded.QrCodeScanner,
                            onClick = onScanQrClick,
                            accentGradient = listOf(SunYellow, GoldYellow),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_scan_qr_button")
                        )
                        GlassSecondaryButton(
                            text = if (isCloudConnected) "Cloud Live" else "Cloud DB",
                            icon = if (isCloudConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            onClick = onOpenLogin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_login_button")
                        )
                    }
                }
            }
        }

        // How it works 3-step strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepBadgeCard("1", "Scan QR", Icons.Rounded.QrCodeScanner, Modifier.weight(1f))
                StepBadgeCard("2", "Upload PDF", Icons.Rounded.UploadFile, Modifier.weight(1f))
                StepBadgeCard("3", "Pay Counter", Icons.Rounded.Payments, Modifier.weight(1f))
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LightYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "PDF Studio",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ButterYellow.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = EspressoInk
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "For Xerox Shops",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GoldPrimary) },
                placeholder = { Text("Search shop name or city...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (tokens.isDark) Color(0xFF231F16) else PureWhite,
                    unfocusedContainerColor = if (tokens.isDark) Color(0xFF231F16) else CreamSurface,
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = tokens.glassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shop_search_input")
            )
        }

        when (shopsState) {
            is UiState.Loading -> {
                items(2) {
                    GlassShimmerBox(height = 104.dp)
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
                                        .size(104.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Active Shops Yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Register your own Xerox shop in My Shop to generate your first live QR code and start receiving orders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted,
                                    textAlign = TextAlign.Center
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

        // Website Footer with Quick Links, Terms & Conditions, and Copyright
        item {
            Spacer(modifier = Modifier.height(8.dp))
            WebsiteFooter(
                onOpenHome = { /* already on Home */ },
                onOpenPdfTools = onOpenPdfTools,
                onOpenOrders = onOpenOrders,
                onOpenOwner = onOpenOwnerTab,
                onOpenAdmin = onOpenAdminTab,
                onOpenLogin = onOpenLogin,
                onOpenTerms = onOpenTerms
            )
        }
    }
}

@Composable
private fun StepBadgeCard(
    step: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (tokens.isDark) Color(0xFF231F16) else CreamSurface)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(GoldYellow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EspressoInk,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$step. $label",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
                        tint = GoldPrimary,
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
                    .background(LightYellow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open shop",
                    tint = EspressoInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
