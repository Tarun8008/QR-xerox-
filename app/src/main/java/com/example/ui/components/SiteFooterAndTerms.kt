package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LightYellow
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.PureWhite

@Composable
fun WebsiteFooter(
    onOpenHome: () -> Unit,
    onOpenPdfTools: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenOwner: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val bgBrush = if (tokens.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF231F16), Color(0xFF1A160F)))
    } else {
        Brush.verticalGradient(listOf(LightYellow.copy(alpha = 0.65f), CreamSurface))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(bgBrush)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(26.dp))
            .padding(20.dp)
            .testTag("website_footer"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand summary
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QrXerox3DLogo(
                size = 48.dp,
                interactive = false,
                showOrbitRing = false,
                showShadow = false,
                animate = false
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "QR Xerox",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Scan • Upload • Print • Pay at Counter",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            }
            StatusPill(
                label = "Free Forever",
                color = EmeraldReady,
                icon = Icons.Rounded.CheckCircle
            )
        }

        // Link columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "PLATFORM",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                FooterLink("Explore Shops", onOpenHome)
                FooterLink("PDF Studio", onOpenPdfTools)
                FooterLink("Track Orders", onOpenOrders)
                FooterLink("My Shop", onOpenOwner)
                FooterLink("Admin Console", onOpenAdmin)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "LEGAL & ACCOUNT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                FooterLink("Cloud DB Login", onOpenLogin)
                FooterLink(
                    label = "Terms & Conditions",
                    onClick = onOpenTerms,
                    modifier = Modifier.testTag("footer_terms_link")
                )
                FooterLink("Privacy & Auto-Delete", onOpenTerms)
                FooterLink("Counter Payment Policy", onOpenTerms)
            }
        }

        HorizontalDivider(color = tokens.glassBorder)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "© 2026 QR Xerox. Free digital Xerox & QR print platform.",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Zero subscriptions • No hidden charges • Shop owners handle printing & direct counter payments independently. Cloud sync powered by Firebase Firestore & Google Sign-In.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textMuted
            )
        }
    }
}

@Composable
private fun FooterLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsSheet(
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isDark) Color(0xFF1F1B12) else PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LightYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Terms & Conditions",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "QR Xerox • Effective 2026",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close terms")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TermsSectionCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "1. Free Platform Guarantee",
                    body = "QR Xerox is completely free to use for customers and Xerox shops. There are no subscriptions, memberships, paid feature locks, or platform commissions."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "2. Google Sign-In & Privacy",
                    body = "Cloud database sync uses Google Sign-In via Android Credential Manager. No passwords are stored by QR Xerox, and private shop owner phone numbers are never displayed on public shop pages."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.AutoDelete,
                    title = "3. Document Uploads & Auto-Deletion",
                    body = "Uploaded PDFs, images, and office files are processed solely to count pages, apply requested edits, and prepare print orders. Shops and customers can purge local document files after completion or when retention hours expire."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.Payments,
                    title = "4. Pricing & Pay at Counter",
                    body = "Estimated prices are calculated automatically from each shop's configured B&W, color, paper size, binding, and lamination rates. Customers pay directly at the shop counter when collecting printed copies."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.Description,
                    title = "5. Acceptable Content Policy",
                    body = "Customers may only upload documents they have legal permission to print. Illegal, counterfeit, copyrighted-without-permission, or abusive materials are strictly prohibited."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.Storefront,
                    title = "6. Independent Shop Responsibility",
                    body = "Each Xerox shop operates independently and is responsible for print quality, turnaround time, final counter pricing accuracy, and fulfilling accepted orders."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.Security,
                    title = "7. Security & Cloud Database Notice",
                    body = "When signed in, shops, orders, and notifications sync securely to Cloud Firestore protected by per-user security rules. Offline preview mode uses sandboxed local SQLite storage."
                )
                TermsSectionCard(
                    icon = Icons.Rounded.Update,
                    title = "8. Updates to These Terms",
                    body = "These terms may be updated periodically to reflect new platform safety features or legal requirements. Continued use of QR Xerox indicates acceptance of the latest terms."
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            GlassPrimaryButton(
                text = "I Understand & Close",
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terms_accept_button")
            )
        }
    }
}

@Composable
private fun TermsSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (tokens.isDark) Color(0xFF2B2518) else CreamSurface)
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GoldPrimary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (tokens.isDark) Color(0xFFFEFCE8) else EspressoInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
        }
    }
}
