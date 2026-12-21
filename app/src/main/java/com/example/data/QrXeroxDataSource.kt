package com.example.data

import com.example.model.AuditLog
import com.example.model.ColorMode
import com.example.model.NotificationItem
import com.example.model.OrderStatus
import com.example.model.PaperSize
import com.example.model.PaymentStatus
import com.example.model.PlatformSettings
import com.example.model.PriceBreakdown
import com.example.model.PrintOrder
import com.example.model.PrintSides
import com.example.model.Shop
import com.example.model.ShopPrivateInfo
import com.example.model.ShopStatus
import kotlinx.coroutines.flow.Flow

/**
 * Shared contract implemented by both the local Room offline store and the live
 * Firebase Firestore cloud database repository.
 */
interface QrXeroxDataSource {
    val isCloudBacked: Boolean
    val dataSourceLabel: String

    fun observeActiveShops(): Flow<List<Shop>>
    fun observeAllShops(): Flow<List<Shop>>
    fun observeAllOrders(): Flow<List<PrintOrder>>
    fun observeNotifications(): Flow<List<NotificationItem>>
    fun observeAuditLogs(): Flow<List<AuditLog>>

    suspend fun getShopPrivateInfo(shopId: String): Result<ShopPrivateInfo?>
    suspend fun getPlatformSettings(): Result<PlatformSettings>

    suspend fun registerShop(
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
    ): Result<Shop>

    suspend fun updateShopSettings(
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
    ): Result<Unit>

    suspend fun regenerateQrToken(shopId: String): Result<String>
    suspend fun updateShopStatusByAdmin(shop: Shop, newStatus: ShopStatus): Result<Unit>

    suspend fun submitOrder(
        shop: Shop,
        customerName: String,
        breakdown: PriceBreakdown,
        colorMode: ColorMode,
        printSides: PrintSides,
        paperSize: PaperSize,
        stapling: Boolean,
        spiralBinding: Boolean,
        lamination: Boolean,
        instructions: String
    ): Result<PrintOrder>

    suspend fun updateOrderByShopOwner(
        order: PrintOrder,
        newStatus: OrderStatus,
        finalAmount: Double,
        paymentStatus: PaymentStatus,
        internalNotes: String,
        noteText: String
    ): Result<Unit>

    suspend fun markOrderDocumentsPurged(order: PrintOrder): Result<Unit>
    suspend fun markNotificationSeen(notificationId: String): Result<Unit>
    suspend fun updatePlatformSettings(
        defaultRetentionHours: Long,
        maxUploadLimitMb: Long,
        autoApproveShops: Boolean
    ): Result<Unit>
}
