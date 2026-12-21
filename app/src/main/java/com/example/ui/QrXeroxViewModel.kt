package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.QrXeroxDataSource
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.model.AuditLog
import com.example.model.ColorMode
import com.example.model.NotificationItem
import com.example.model.OrderStatus
import com.example.model.PaperSize
import com.example.model.PaymentStatus
import com.example.model.PdfPageItem
import com.example.model.PlatformSettings
import com.example.model.PriceBreakdown
import com.example.model.PricingEngine
import com.example.model.PrintOrder
import com.example.model.PrintSides
import com.example.model.Shop
import com.example.model.ShopPrivateInfo
import com.example.model.ShopStatus
import com.example.model.UiState
import com.example.model.UploadedDocument
import com.example.util.PdfToolsEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    HOME("Explore"),
    PDF_TOOLS("PDF Studio"),
    ORDERS("Orders"),
    OWNER("My Shop"),
    ADMIN("Admin")
}

class QrXeroxViewModel(
    private val repository: QrXeroxDataSource
) : ViewModel() {

    val isCloudBacked: Boolean get() = repository.isCloudBacked
    val dataSourceLabel: String get() = repository.dataSourceLabel

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w("QrXeroxVM", "Error in $tag stream", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    // Reactive Room streams (zero login required)
    val activeShops: StateFlow<UiState<List<Shop>>> =
        repository.observeActiveShops().toUiStateFlow("activeShops")

    val allShops: StateFlow<UiState<List<Shop>>> =
        repository.observeAllShops().toUiStateFlow("allShops")

    val orders: StateFlow<UiState<List<PrintOrder>>> =
        repository.observeAllOrders().toUiStateFlow("orders")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications().toUiStateFlow("notifications")

    val auditLogs: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs().toUiStateFlow("auditLogs")

    private val _selectedTab = MutableStateFlow(AppDestination.HOME)
    val selectedTab: StateFlow<AppDestination> = _selectedTab.asStateFlow()

    private val _selectedShop = MutableStateFlow<Shop?>(null)
    val selectedShop: StateFlow<Shop?> = _selectedShop.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _lastCreatedOrder = MutableStateFlow<PrintOrder?>(null)
    val lastCreatedOrder: StateFlow<PrintOrder?> = _lastCreatedOrder.asStateFlow()

    private val _platformSettings = MutableStateFlow(PlatformSettings(autoApproveShops = true))
    val platformSettings: StateFlow<PlatformSettings> = _platformSettings.asStateFlow()

    private val _ownerPrivateInfo = MutableStateFlow<ShopPrivateInfo?>(null)
    val ownerPrivateInfo: StateFlow<ShopPrivateInfo?> = _ownerPrivateInfo.asStateFlow()

    private val _uploadedDocs = MutableStateFlow<List<UploadedDocument>>(emptyList())
    val uploadedDocs: StateFlow<List<UploadedDocument>> = _uploadedDocs.asStateFlow()

    private val _colorMode = MutableStateFlow(ColorMode.BW)
    val colorMode: StateFlow<ColorMode> = _colorMode.asStateFlow()

    private val _printSides = MutableStateFlow(PrintSides.SINGLE)
    val printSides: StateFlow<PrintSides> = _printSides.asStateFlow()

    private val _paperSize = MutableStateFlow(PaperSize.A4)
    val paperSize: StateFlow<PaperSize> = _paperSize.asStateFlow()

    private val _stapling = MutableStateFlow(false)
    val stapling: StateFlow<Boolean> = _stapling.asStateFlow()

    private val _spiralBinding = MutableStateFlow(false)
    val spiralBinding: StateFlow<Boolean> = _spiralBinding.asStateFlow()

    private val _lamination = MutableStateFlow(false)
    val lamination: StateFlow<Boolean> = _lamination.asStateFlow()

    private val _instructions = MutableStateFlow("")
    val instructions: StateFlow<String> = _instructions.asStateFlow()

    val priceBreakdown: StateFlow<PriceBreakdown?> = combine(
        _selectedShop,
        _uploadedDocs,
        combine(_colorMode, _printSides, _paperSize) { c, s, p -> Triple(c, s, p) },
        combine(_stapling, _spiralBinding, _lamination) { st, sp, lm -> Triple(st, sp, lm) }
    ) { shop, docs, modeTriple, extraTriple ->
        if (shop == null) null
        else PricingEngine.calculate(
            shop = shop,
            documents = docs,
            colorMode = modeTriple.first,
            printSides = modeTriple.second,
            paperSize = modeTriple.third,
            stapling = extraTriple.first,
            spiralBinding = extraTriple.second,
            lamination = extraTriple.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    init {
        viewModelScope.launch {
            repository.getPlatformSettings().onSuccess { _platformSettings.value = it }
        }
    }

    fun selectTab(tab: AppDestination) {
        _selectedTab.value = tab
        if (tab != AppDestination.HOME) {
            _selectedShop.value = null
        }
    }

    fun toggleTheme() { _darkMode.value = !_darkMode.value }
    fun clearBanner() { _bannerMessage.value = null }
    fun dismissOrderConfirmation() { _lastCreatedOrder.value = null }
    fun closeShop() { _selectedShop.value = null }

    fun openShop(shop: Shop) {
        _selectedShop.value = shop
        _selectedTab.value = AppDestination.HOME
        if (_paperSize.value.name !in shop.paperSizes && shop.paperSizes.isNotEmpty()) {
            _paperSize.value = PaperSize.entries.firstOrNull { it.name in shop.paperSizes } ?: PaperSize.A4
        }
        if ("COLOR" !in shop.services) _colorMode.value = ColorMode.BW
        if ("DOUBLE_SIDED" !in shop.services) _printSides.value = PrintSides.SINGLE
        if ("STAPLING" !in shop.services) _stapling.value = false
        if ("SPIRAL_BINDING" !in shop.services) _spiralBinding.value = false
        if ("LAMINATION" !in shop.services) _lamination.value = false
    }

    fun openShopBySlugOrId(rawSlug: String): Boolean {
        val shopsList = (activeShops.value as? UiState.Success)?.data.orEmpty()
        val match = shopsList.firstOrNull {
            it.slug.equals(rawSlug, ignoreCase = true) ||
                it.id.equals(rawSlug, ignoreCase = true) ||
                it.qrCodeToken.equals(rawSlug, ignoreCase = true)
        }
        return if (match != null) {
            openShop(match)
            _bannerMessage.value = "Opened ${match.shopName} via QR"
            true
        } else {
            _bannerMessage.value = "No active shop found for '$rawSlug'"
            false
        }
    }

    fun setColorMode(mode: ColorMode) { _colorMode.value = mode }
    fun setPrintSides(sides: PrintSides) { _printSides.value = sides }
    fun setPaperSize(size: PaperSize) { _paperSize.value = size }
    fun setStapling(enabled: Boolean) { _stapling.value = enabled }
    fun setSpiralBinding(enabled: Boolean) { _spiralBinding.value = enabled }
    fun setLamination(enabled: Boolean) { _lamination.value = enabled }
    fun setInstructions(text: String) { _instructions.value = text.take(400) }

    fun importDocuments(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val maxMb = _selectedShop.value?.maxUploadMb ?: _platformSettings.value.maxUploadLimitMb
        viewModelScope.launch {
            _isBusy.value = true
            var added = 0
            val errors = mutableListOf<String>()
            val current = _uploadedDocs.value.toMutableList()
            for (uri in uris) {
                PdfToolsEngine.importDocument(context, uri, maxMb)
                    .onSuccess { doc -> current.add(doc); added++ }
                    .onFailure { errors.add(it.message ?: "Failed to import file") }
            }
            _uploadedDocs.value = current
            _isBusy.value = false
            _bannerMessage.value = when {
                errors.isNotEmpty() && added > 0 -> "Added $added file(s). Issue: ${errors.first()}"
                errors.isNotEmpty() -> errors.first()
                else -> "Added $added document(s) with page count ready."
            }
        }
    }

    fun removeDocument(localId: String) {
        val target = _uploadedDocs.value.firstOrNull { it.localId == localId }
        _uploadedDocs.value = _uploadedDocs.value.filterNot { it.localId == localId }
        target?.let { PdfToolsEngine.deleteLocalFile(it.localPath) }
    }

    fun updateDocumentCopies(localId: String, copies: Int) {
        _uploadedDocs.value = _uploadedDocs.value.map {
            if (it.localId == localId) it.copy(copies = copies.coerceIn(1, 500)) else it
        }
    }

    fun updateDocumentPageRange(localId: String, range: String) {
        _uploadedDocs.value = _uploadedDocs.value.map {
            if (it.localId == localId) it.copy(pageRangeInput = range.take(60)) else it
        }
    }

    fun moveDocument(index: Int, delta: Int) {
        val list = _uploadedDocs.value.toMutableList()
        val newIndex = index + delta
        if (index in list.indices && newIndex in list.indices) {
            val item = list.removeAt(index)
            list.add(newIndex, item)
            _uploadedDocs.value = list
        }
    }

    fun replaceDocumentWithProcessed(originalLocalId: String, processed: UploadedDocument) {
        val exists = _uploadedDocs.value.any { it.localId == originalLocalId }
        _uploadedDocs.value = if (exists) {
            _uploadedDocs.value.map { if (it.localId == originalLocalId) processed else it }
        } else {
            _uploadedDocs.value + processed
        }
        _bannerMessage.value = "Selected processed PDF '${processed.fileName}' for printing."
    }

    fun saveProcessedPdf(
        context: Context,
        source: UploadedDocument,
        pages: List<PdfPageItem>,
        label: String,
        compressQuality: Int = 85,
        onReady: (UploadedDocument) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            PdfToolsEngine.saveEditedPdf(context, source, pages, label, compressQuality)
                .onSuccess { processed ->
                    _uploadedDocs.value = _uploadedDocs.value + processed
                    _bannerMessage.value = "Saved '${processed.fileName}' (${processed.totalPageCount} pages)."
                    onReady(processed)
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not process PDF." }
            _isBusy.value = false
        }
    }

    fun mergeSelectedPdfs(context: Context, sources: List<UploadedDocument>) {
        viewModelScope.launch {
            _isBusy.value = true
            PdfToolsEngine.mergePdfs(context, sources)
                .onSuccess { merged ->
                    _uploadedDocs.value = _uploadedDocs.value + merged
                    _bannerMessage.value = "Merged into '${merged.fileName}' (${merged.totalPageCount} pages)."
                }
                .onFailure { _bannerMessage.value = it.message ?: "Merge failed." }
            _isBusy.value = false
        }
    }

    fun convertImagesToPdf(context: Context, images: List<UploadedDocument>) {
        viewModelScope.launch {
            _isBusy.value = true
            PdfToolsEngine.convertImagesToPdf(context, images)
                .onSuccess { pdfDoc ->
                    _uploadedDocs.value = _uploadedDocs.value + pdfDoc
                    _bannerMessage.value = "Converted to '${pdfDoc.fileName}' (${pdfDoc.totalPageCount} pages)."
                }
                .onFailure { _bannerMessage.value = it.message ?: "Conversion failed." }
            _isBusy.value = false
        }
    }

    fun submitCurrentOrder() {
        val shop = _selectedShop.value ?: run {
            _bannerMessage.value = "Please select a shop first."
            return
        }
        val breakdown = priceBreakdown.value
        if (breakdown == null || breakdown.lines.isEmpty()) {
            _bannerMessage.value = "Upload at least one document before submitting."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitOrder(
                shop = shop,
                customerName = "Walk-in Customer",
                breakdown = breakdown,
                colorMode = _colorMode.value,
                printSides = _printSides.value,
                paperSize = _paperSize.value,
                stapling = _stapling.value,
                spiralBinding = _spiralBinding.value,
                lamination = _lamination.value,
                instructions = _instructions.value
            ).onSuccess { order ->
                _lastCreatedOrder.value = order
                _instructions.value = ""
                _bannerMessage.value = "Order ${order.orderCode} submitted! Pay at counter on pickup."
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not submit order."
            }
            _isBusy.value = false
        }
    }

    fun loadOwnerPrivateInfo(shopId: String) {
        viewModelScope.launch {
            repository.getShopPrivateInfo(shopId).onSuccess { _ownerPrivateInfo.value = it }
        }
    }

    fun registerShop(
        shopName: String,
        ownerName: String,
        address: String,
        city: String,
        pinCode: String,
        description: String,
        collectionInstructions: String,
        privateMobile: String,
        bwSingleRate: Double,
        colorSingleRate: Double,
        bwDoubleRate: Double,
        colorDoubleRate: Double,
        staplingRate: Double,
        spiralBindingRate: Double,
        laminationRate: Double,
        services: List<String>,
        paperSizes: List<String>,
        maxUploadMb: Long,
        retentionHours: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerShop(
                shopName, ownerName, address, city, pinCode, description, collectionInstructions,
                privateMobile, bwSingleRate, colorSingleRate, bwDoubleRate, colorDoubleRate,
                staplingRate, spiralBindingRate, laminationRate, services, paperSizes,
                maxUploadMb, retentionHours
            ).onSuccess { shop ->
                _bannerMessage.value = "Shop '${shop.shopName}' is ready with your unique QR code!"
            }.onFailure { _bannerMessage.value = it.message ?: "Registration failed." }
            _isBusy.value = false
        }
    }

    fun updateShopSettings(
        shopId: String,
        shopName: String,
        address: String,
        city: String,
        pinCode: String,
        description: String,
        collectionInstructions: String,
        bwSingleRate: Double,
        colorSingleRate: Double,
        bwDoubleRate: Double,
        colorDoubleRate: Double,
        staplingRate: Double,
        spiralBindingRate: Double,
        laminationRate: Double,
        services: List<String>,
        paperSizes: List<String>,
        maxUploadMb: Long,
        retentionHours: Long,
        privateMobile: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateShopSettings(
                shopId, shopName, address, city, pinCode, description, collectionInstructions,
                bwSingleRate, colorSingleRate, bwDoubleRate, colorDoubleRate,
                staplingRate, spiralBindingRate, laminationRate, services, paperSizes,
                maxUploadMb, retentionHours, privateMobile
            ).onSuccess { _bannerMessage.value = "Shop settings and printing rates saved." }
                .onFailure { _bannerMessage.value = it.message ?: "Failed to save settings." }
            _isBusy.value = false
        }
    }

    fun regenerateQr(shopId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.regenerateQrToken(shopId)
                .onSuccess { _bannerMessage.value = "Shop QR code regenerated." }
                .onFailure { _bannerMessage.value = it.message ?: "Could not regenerate QR." }
            _isBusy.value = false
        }
    }

    fun updateOrderStatus(
        order: PrintOrder,
        newStatus: OrderStatus,
        finalAmount: Double = order.finalAmount,
        paymentStatus: PaymentStatus = order.parsedPaymentStatus,
        internalNotes: String = order.internalNotes,
        noteText: String = ""
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOrderByShopOwner(order, newStatus, finalAmount, paymentStatus, internalNotes, noteText)
                .onSuccess { _bannerMessage.value = "${order.orderCode} updated to ${newStatus.label}." }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update order." }
            _isBusy.value = false
        }
    }

    fun purgeExpiredDocuments(context: Context, order: PrintOrder) {
        viewModelScope.launch {
            val deletedLocal = PdfToolsEngine.purgeExpiredLocalFiles(context, order.retentionHours)
            repository.markOrderDocumentsPurged(order)
                .onSuccess { _bannerMessage.value = "Purged documents for ${order.orderCode} ($deletedLocal file(s) deleted)." }
                .onFailure { _bannerMessage.value = it.message ?: "Could not mark documents purged." }
        }
    }

    fun setShopStatusAdmin(shop: Shop, newStatus: ShopStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateShopStatusByAdmin(shop, newStatus)
                .onSuccess { _bannerMessage.value = "${shop.shopName} set to ${newStatus.label}." }
                .onFailure { _bannerMessage.value = it.message ?: "Action failed." }
            _isBusy.value = false
        }
    }

    fun savePlatformSettings(retentionHours: Long, maxUploadMb: Long, autoApprove: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePlatformSettings(retentionHours, maxUploadMb, autoApprove)
                .onSuccess {
                    _platformSettings.value = PlatformSettings(
                        defaultRetentionHours = retentionHours,
                        maxUploadLimitMb = maxUploadMb,
                        autoApproveShops = autoApprove
                    )
                    _bannerMessage.value = "Platform settings updated."
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update settings." }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationSeen(notificationId) }
    }
}
