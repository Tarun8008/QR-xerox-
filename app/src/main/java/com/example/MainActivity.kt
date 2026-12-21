package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreQrXeroxRepository
import com.example.data.QrXeroxDatabase
import com.example.data.QrXeroxRepository
import com.example.model.NotificationItem
import com.example.model.UiState
import com.example.ui.AppDestination
import com.example.ui.QrXeroxViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.QrXerox3DLogo
import com.example.ui.components.TermsAndConditionsSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CloudAuthScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.OrdersTrackingScreen
import com.example.ui.screens.PdfToolsScreen
import com.example.ui.screens.QrScannerSheet
import com.example.ui.screens.ShopOwnerScreen
import com.example.ui.screens.ShopPageScreen
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LightYellow
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.PureWhite
import com.example.ui.theme.QRXeroxTheme
import com.example.util.QrEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var pendingShopSlug by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingShopSlug = extractDeepLinkSlug(intent)

        setContent {
            var currentUser by remember {
                mutableStateOf<FirebaseUser?>(
                    try {
                        Firebase.auth.currentUser
                    } catch (_: Exception) {
                        null
                    }
                )
            }

            DisposableEffect(Unit) {
                val auth = try {
                    Firebase.auth
                } catch (_: Exception) {
                    null
                }
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                auth?.addAuthStateListener(listener)
                onDispose { auth?.removeAuthStateListener(listener) }
            }

            val scopeKey = currentUser?.uid ?: "local_offline"

            key(scopeKey) {
                val vm: QrXeroxViewModel = viewModel(
                    key = scopeKey,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dataSource = if (currentUser != null) {
                                val dbId = app.getString(R.string.firestore_database_id)
                                val firestore = FirebaseFirestore.getInstance(dbId)
                                FirestoreQrXeroxRepository(firestore)
                            } else {
                                val db = QrXeroxDatabase.getInstance(app)
                                QrXeroxRepository(db.dao())
                            }
                            QrXeroxViewModel(dataSource)
                        }
                    }
                )
                val isDark by vm.darkMode.collectAsStateWithLifecycle()
                QRXeroxTheme(darkTheme = isDark) {
                    QrXeroxAppShell(
                        vm = vm,
                        currentUser = currentUser,
                        initialShopSlug = pendingShopSlug,
                        onDeepLinkConsumed = { pendingShopSlug = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingShopSlug = extractDeepLinkSlug(intent)
    }

    private fun extractDeepLinkSlug(intent: Intent?): String? {
        val uriString = intent?.dataString ?: return null
        return QrEngine.extractSlugOrId(uriString)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QrXeroxAppShell(
    vm: QrXeroxViewModel,
    currentUser: FirebaseUser?,
    initialShopSlug: String?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val selectedShop by vm.selectedShop.collectAsStateWithLifecycle()
    val activeShops by vm.activeShops.collectAsStateWithLifecycle()
    val allShops by vm.allShops.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val notificationsState by vm.notifications.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val platformSettings by vm.platformSettings.collectAsStateWithLifecycle()
    val ownerPrivateInfo by vm.ownerPrivateInfo.collectAsStateWithLifecycle()

    val uploadedDocs by vm.uploadedDocs.collectAsStateWithLifecycle()
    val colorMode by vm.colorMode.collectAsStateWithLifecycle()
    val printSides by vm.printSides.collectAsStateWithLifecycle()
    val paperSize by vm.paperSize.collectAsStateWithLifecycle()
    val stapling by vm.stapling.collectAsStateWithLifecycle()
    val spiralBinding by vm.spiralBinding.collectAsStateWithLifecycle()
    val lamination by vm.lamination.collectAsStateWithLifecycle()
    val instructions by vm.instructions.collectAsStateWithLifecycle()
    val priceBreakdown by vm.priceBreakdown.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val isDark by vm.darkMode.collectAsStateWithLifecycle()
    val lastCreatedOrder by vm.lastCreatedOrder.collectAsStateWithLifecycle()

    var showScanner by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showCloudAuth by remember { mutableStateOf(false) }
    var showTermsSheet by remember { mutableStateOf(false) }

    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.seen }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearBanner()
        }
    }

    LaunchedEffect(initialShopSlug, activeShops) {
        if (initialShopSlug != null && activeShops is UiState.Success) {
            vm.openShopBySlugOrId(initialShopSlug)
            onDeepLinkConsumed()
        }
    }

    val destinations = AppDestination.entries
    val tokens = LocalGlassTokens.current
    val isCloudConnected = currentUser != null && vm.isCloudBacked

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!showCloudAuth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QrXerox3DLogo(
                                    size = 40.dp,
                                    interactive = true,
                                    showOrbitRing = false,
                                    showShadow = false,
                                    animate = false
                                )
                                Column {
                                    Text(
                                        text = "QR Xerox",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isCloudConnected) {
                                            "Cloud Firestore Live"
                                        } else {
                                            "Free • Local Offline Mode"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCloudConnected) EmeraldReady else tokens.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(
                                    onClick = { showCloudAuth = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCloudConnected) {
                                        EmeraldReady.copy(alpha = 0.12f)
                                    } else {
                                        LightYellow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCloudConnected) EmeraldReady.copy(alpha = 0.45f) else tokens.glassBorder
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("header_cloud_db_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCloudConnected) {
                                                Icons.Rounded.CloudDone
                                            } else {
                                                Icons.Rounded.CloudSync
                                            },
                                            contentDescription = "Cloud Database",
                                            tint = if (isCloudConnected) EmeraldReady else EspressoInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isCloudConnected) "Cloud" else "Sync DB",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isCloudConnected) EmeraldReady else EspressoInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showNotifications = true },
                                    modifier = Modifier.testTag("notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge { Text("$unreadCount") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Notifications,
                                            contentDescription = "Notifications"
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = vm::toggleTheme,
                                    modifier = Modifier.testTag("theme_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Toggle theme"
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !showCloudAuth) {
                        NavigationBar(
                            containerColor = if (tokens.isDark) tokens.glassSurfaceStrong else PureWhite,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            destinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = selectedTab == dest,
                                    onClick = { vm.selectTab(dest) },
                                    icon = { Icon(destIcon(dest), contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EspressoInk,
                                        selectedTextColor = EspressoInk,
                                        indicatorColor = GoldYellow,
                                        unselectedIconColor = tokens.textMuted,
                                        unselectedTextColor = tokens.textMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !showCloudAuth) {
                        NavigationRail(
                            containerColor = if (tokens.isDark) tokens.glassSurfaceStrong else PureWhite,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            destinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = selectedTab == dest,
                                    onClick = { vm.selectTab(dest) },
                                    icon = { Icon(destIcon(dest), contentDescription = dest.label) },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = Triple(showCloudAuth, selectedTab, selectedShop),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "main_tab_transition"
                        ) { (isAuthOpen, tab, shop) ->
                            when {
                                isAuthOpen -> {
                                    CloudAuthScreen(
                                        currentUser = currentUser,
                                        onAuthSuccess = { showCloudAuth = false },
                                        onSignedOut = { showCloudAuth = false },
                                        onOpenTerms = { showTermsSheet = true },
                                        onBack = { showCloudAuth = false }
                                    )
                                }
                                tab == AppDestination.HOME && shop != null -> {
                                    ShopPageScreen(
                                        shop = shop,
                                        documents = uploadedDocs,
                                        colorMode = colorMode,
                                        printSides = printSides,
                                        paperSize = paperSize,
                                        stapling = stapling,
                                        spiralBinding = spiralBinding,
                                        lamination = lamination,
                                        instructions = instructions,
                                        priceBreakdown = priceBreakdown,
                                        isBusy = isBusy,
                                        lastCreatedOrder = lastCreatedOrder,
                                        onBack = vm::closeShop,
                                        onImportFiles = { vm.importDocuments(context, it) },
                                        onOpenPdfTools = { vm.selectTab(AppDestination.PDF_TOOLS) },
                                        onRemoveDoc = vm::removeDocument,
                                        onUpdateCopies = vm::updateDocumentCopies,
                                        onUpdatePageRange = vm::updateDocumentPageRange,
                                        onMoveDoc = vm::moveDocument,
                                        onSetColorMode = vm::setColorMode,
                                        onSetPrintSides = vm::setPrintSides,
                                        onSetPaperSize = vm::setPaperSize,
                                        onSetStapling = vm::setStapling,
                                        onSetSpiralBinding = vm::setSpiralBinding,
                                        onSetLamination = vm::setLamination,
                                        onSetInstructions = vm::setInstructions,
                                        onSubmitOrder = vm::submitCurrentOrder,
                                        onDismissConfirmation = vm::dismissOrderConfirmation,
                                        onTrackOrders = { vm.selectTab(AppDestination.ORDERS) }
                                    )
                                }
                                tab == AppDestination.HOME -> {
                                    CustomerHomeScreen(
                                        shopsState = activeShops,
                                        isCloudConnected = isCloudConnected,
                                        onScanQrClick = { showScanner = true },
                                        onOpenPdfTools = { vm.selectTab(AppDestination.PDF_TOOLS) },
                                        onOpenOrders = { vm.selectTab(AppDestination.ORDERS) },
                                        onOpenShop = vm::openShop,
                                        onOpenOwnerTab = { vm.selectTab(AppDestination.OWNER) },
                                        onOpenAdminTab = { vm.selectTab(AppDestination.ADMIN) },
                                        onOpenLogin = { showCloudAuth = true },
                                        onOpenTerms = { showTermsSheet = true }
                                    )
                                }
                                tab == AppDestination.PDF_TOOLS -> {
                                    PdfToolsScreen(
                                        documents = uploadedDocs,
                                        isBusy = isBusy,
                                        onImportFiles = { vm.importDocuments(context, it) },
                                        onSaveProcessedPdf = { src, pages, label, quality, onReady ->
                                            vm.saveProcessedPdf(context, src, pages, label, quality, onReady)
                                        },
                                        onReplaceWithProcessed = vm::replaceDocumentWithProcessed,
                                        onMergePdfs = { vm.mergeSelectedPdfs(context, it) },
                                        onConvertImagesToPdf = { vm.convertImagesToPdf(context, it) }
                                    )
                                }
                                tab == AppDestination.ORDERS -> {
                                    OrdersTrackingScreen(
                                        ordersState = orders,
                                        onPurgeOrderDocs = { vm.purgeExpiredDocuments(context, it) }
                                    )
                                }
                                tab == AppDestination.OWNER -> {
                                    ShopOwnerScreen(
                                        ownerShopsState = allShops,
                                        ownerOrdersState = orders,
                                        privateInfo = ownerPrivateInfo,
                                        defaultOwnerName = currentUser?.displayName ?: "",
                                        isBusy = isBusy,
                                        onLoadPrivateInfo = vm::loadOwnerPrivateInfo,
                                        onRegisterShop = vm::registerShop,
                                        onUpdateSettings = vm::updateShopSettings,
                                        onRegenerateQr = vm::regenerateQr,
                                        onUpdateOrderStatus = vm::updateOrderStatus,
                                        onPurgeOrderDocs = { vm.purgeExpiredDocuments(context, it) }
                                    )
                                }
                                tab == AppDestination.ADMIN -> {
                                    AdminDashboardScreen(
                                        allShopsState = allShops,
                                        auditLogsState = auditLogs,
                                        platformSettings = platformSettings,
                                        isBusy = isBusy,
                                        onSetShopStatus = vm::setShopStatusAdmin,
                                        onSavePlatformSettings = vm::savePlatformSettings
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        QrScannerSheet(
            onDismiss = { showScanner = false },
            onCodeScanned = { slug ->
                showScanner = false
                vm.openShopBySlugOrId(slug)
            }
        )
    }

    if (showTermsSheet) {
        TermsAndConditionsSheet(onDismiss = { showTermsSheet = false })
    }

    if (showNotifications) {
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
            containerColor = if (tokens.isDark) tokens.backdropBottom else PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                if (notifications.isEmpty()) {
                    Text(
                        "You are all caught up.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        items(notifications, key = { it.id }) { item: NotificationItem ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (!item.seen) CyanGlow else null
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textMuted
                                        )
                                    }
                                    if (!item.seen) {
                                        TextButton(onClick = { vm.markNotificationRead(item.id) }) {
                                            Text("Mark read")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun destIcon(dest: AppDestination) = when (dest) {
    AppDestination.HOME -> Icons.Rounded.Explore
    AppDestination.PDF_TOOLS -> Icons.Rounded.PictureAsPdf
    AppDestination.ORDERS -> Icons.Rounded.ReceiptLong
    AppDestination.OWNER -> Icons.Rounded.Storefront
    AppDestination.ADMIN -> Icons.Rounded.AdminPanelSettings
}
