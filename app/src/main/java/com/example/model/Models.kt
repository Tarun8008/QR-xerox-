package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppRole(val label: String) {
    CUSTOMER("Customer"),
    SHOP_OWNER("Shop Owner")
}

enum class ShopStatus(val label: String) {
    PENDING("Pending Approval"),
    ACTIVE("Active"),
    DEACTIVATED("Deactivated"),
    SUSPENDED("Suspended"),
    REJECTED("Rejected")
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PENDING("Pending", 0),
    ACCEPTED("Accepted", 1),
    PRINTING("Printing", 2),
    READY_FOR_COLLECTION("Ready for Pickup", 3),
    COMPLETED("Completed", 4),
    REJECTED("Rejected", -1)
}

enum class ColorMode(val label: String) {
    BW("Black & White"),
    COLOR("Colour")
}

enum class PrintSides(val label: String) {
    SINGLE("Single-Sided"),
    DOUBLE("Double-Sided")
}

enum class PaperSize(val label: String) {
    A4("A4"),
    A3("A3"),
    LEGAL("Legal")
}

enum class PaymentStatus(val label: String) {
    UNPAID("Pay at Shop"),
    PAID_AT_COUNTER("Paid at Counter")
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = AppRole.CUSTOMER.name,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val shopName: String = "",
    val slug: String = "",
    val qrCodeToken: String = "",
    val address: String = "",
    val city: String = "",
    val pinCode: String = "",
    val description: String = "",
    val collectionInstructions: String = "Show your Order ID and pay directly at the counter.",
    val status: String = ShopStatus.PENDING.name,
    val bwSingleRate: Double = 2.0,
    val colorSingleRate: Double = 10.0,
    val bwDoubleRate: Double = 3.0,
    val colorDoubleRate: Double = 18.0,
    val a3Multiplier: Double = 2.0,
    val legalMultiplier: Double = 1.25,
    val staplingRate: Double = 5.0,
    val spiralBindingRate: Double = 35.0,
    val laminationRate: Double = 25.0,
    val services: List<String> = listOf("BW", "COLOR", "DOUBLE_SIDED", "STAPLING", "SPIRAL_BINDING", "LAMINATION"),
    val paperSizes: List<String> = listOf("A4", "A3", "LEGAL"),
    val maxUploadMb: Long = 50L,
    val retentionHours: Long = 48L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val publicUrl: String get() = "https://qrxerox.com/shop/$slug?t=$qrCodeToken"
    val parsedStatus: ShopStatus get() = safeEnum(status, ShopStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class ShopPrivateInfo(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val privateMobile: String = "",
    val ownerEmail: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrintOrder(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val trackingToken: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val shopAddress: String = "",
    val shopOwnerUid: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val status: String = OrderStatus.PENDING.name,
    val colorMode: String = ColorMode.BW.name,
    val printSides: String = PrintSides.SINGLE.name,
    val paperSize: String = PaperSize.A4.name,
    val stapling: Boolean = false,
    val spiralBinding: Boolean = false,
    val lamination: Boolean = false,
    val instructions: String = "",
    val fileSummaries: List<String> = emptyList(),
    val totalPages: Long = 1L,
    val totalPrintablePages: Long = 1L,
    val totalPhysicalSheets: Long = 1L,
    val estimatedAmount: Double = 0.0,
    val finalAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val paymentMethod: String = "PAY_AT_SHOP",
    val internalNotes: String = "",
    val retentionHours: Long = 48L,
    val documentsPurged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = safeEnum(status, OrderStatus.PENDING)
    val parsedColorMode: ColorMode get() = safeEnum(colorMode, ColorMode.BW)
    val parsedPrintSides: PrintSides get() = safeEnum(printSides, PrintSides.SINGLE)
    val parsedPaperSize: PaperSize get() = safeEnum(paperSize, PaperSize.A4)
    val parsedPaymentStatus: PaymentStatus get() = safeEnum(paymentStatus, PaymentStatus.UNPAID)
}

@Keep
@IgnoreExtraProperties
data class OrderHistoryEntry(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val customerUid: String = "",
    val shopOwnerUid: String = "",
    val actorUid: String = "",
    val status: String = OrderStatus.PENDING.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val message: String = "",
    val orderId: String = "",
    val category: String = "ORDER_STATUS",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val defaultRetentionHours: Long = 48L,
    val maxUploadLimitMb: Long = 50L,
    val autoApproveShops: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Local document handling models (files kept private on device)
data class UploadedDocument(
    val localId: String,
    val fileName: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val localPath: String,
    val totalPageCount: Int,
    val isEstimatedPageCount: Boolean,
    val pageRangeInput: String = "",
    val copies: Int = 1,
    val isProcessedVariant: Boolean = false,
    val parentOriginalName: String? = null
) {
    val isPdf: Boolean get() = extension.equals("pdf", ignoreCase = true)
    val isImage: Boolean get() = extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")

    fun summaryString(selectedPages: Int, printablePages: Int, physicalSheets: Int): String {
        val flag = if (isEstimatedPageCount) "est" else "actual"
        return "$fileName|${selectedPages}p|${copies}x|${printablePages}pp|${physicalSheets}sh|$flag"
    }
}

data class DocumentPriceLine(
    val document: UploadedDocument,
    val selectedPages: Int,
    val copies: Int,
    val printablePages: Int,
    val physicalSheets: Int,
    val printingCost: Double
)

data class PriceBreakdown(
    val lines: List<DocumentPriceLine>,
    val totalRawPages: Int,
    val totalPrintablePages: Int,
    val totalPhysicalSheets: Int,
    val basePrintingSubtotal: Double,
    val paperSizeMultiplier: Double,
    val staplingFee: Double,
    val spiralBindingFee: Double,
    val laminationFee: Double,
    val estimatedTotal: Double
)

data class PdfPageItem(
    val originalIndex: Int,
    val rotationDegrees: Int = 0,
    val deleted: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
