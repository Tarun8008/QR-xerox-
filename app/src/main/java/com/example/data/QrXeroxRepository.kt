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
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import java.util.Date

/**
 * Local Room-backed repository so QR Xerox runs immediately with zero login required.
 */
class QrXeroxRepository(private val dao: QrXeroxDao) : QrXeroxDataSource {

    override val isCloudBacked: Boolean = false
    override val dataSourceLabel: String = "Local Offline"

    private val random = SecureRandom()

    private fun randomHex(bytes: Int): String {
        val arr = ByteArray(bytes)
        random.nextBytes(arr)
        return arr.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeSlug(name: String): String {
        val base = name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .ifEmpty { "xerox-shop" }
        return "$base-${randomHex(3)}"
    }

    private fun ShopEntity.toModel() = Shop(
        id = id,
        ownerUid = ownerUid,
        ownerName = ownerName,
        shopName = shopName,
        slug = slug,
        qrCodeToken = qrCodeToken,
        address = address,
        city = city,
        pinCode = pinCode,
        description = description,
        collectionInstructions = collectionInstructions,
        status = status,
        bwSingleRate = bwSingleRate,
        colorSingleRate = colorSingleRate,
        bwDoubleRate = bwDoubleRate,
        colorDoubleRate = colorDoubleRate,
        a3Multiplier = a3Multiplier,
        legalMultiplier = legalMultiplier,
        staplingRate = staplingRate,
        spiralBindingRate = spiralBindingRate,
        laminationRate = laminationRate,
        services = servicesCsv.split(",").filter { it.isNotBlank() },
        paperSizes = paperSizesCsv.split(",").filter { it.isNotBlank() },
        maxUploadMb = maxUploadMb,
        retentionHours = retentionHours,
        createdAt = Timestamp(Date(createdAtMs)),
        updatedAt = Timestamp(Date(updatedAtMs))
    )

    private fun OrderEntity.toModel() = PrintOrder(
        id = id,
        orderCode = orderCode,
        trackingToken = trackingToken,
        shopId = shopId,
        shopName = shopName,
        shopAddress = shopAddress,
        shopOwnerUid = shopOwnerUid,
        customerUid = customerUid,
        customerName = customerName,
        status = status,
        colorMode = colorMode,
        printSides = printSides,
        paperSize = paperSize,
        stapling = stapling,
        spiralBinding = spiralBinding,
        lamination = lamination,
        instructions = instructions,
        fileSummaries = if (fileSummariesDelimited.isBlank()) emptyList() else fileSummariesDelimited.split("\n"),
        totalPages = totalPages,
        totalPrintablePages = totalPrintablePages,
        totalPhysicalSheets = totalPhysicalSheets,
        estimatedAmount = estimatedAmount,
        finalAmount = finalAmount,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        internalNotes = internalNotes,
        retentionHours = retentionHours,
        documentsPurged = documentsPurged,
        createdAt = Timestamp(Date(createdAtMs)),
        updatedAt = Timestamp(Date(updatedAtMs))
    )

    // --- STREAMS ---

    override fun observeActiveShops(): Flow<List<Shop>> =
        dao.observeActiveShops().map { list -> list.map { it.toModel() } }

    override fun observeAllShops(): Flow<List<Shop>> =
        dao.observeAllShops().map { list -> list.map { it.toModel() } }

    override fun observeAllOrders(): Flow<List<PrintOrder>> =
        dao.observeAllOrders().map { list -> list.map { it.toModel() } }

    override fun observeNotifications(): Flow<List<NotificationItem>> =
        dao.observeNotifications().map { list ->
            list.map {
                NotificationItem(
                    id = it.id,
                    recipientUid = it.recipientUid,
                    title = it.title,
                    message = it.message,
                    orderId = it.orderId,
                    category = it.category,
                    seen = it.seen,
                    createdAt = Timestamp(Date(it.createdAtMs))
                )
            }
        }

    override fun observeAuditLogs(): Flow<List<AuditLog>> =
        dao.observeAuditLogs().map { list ->
            list.map {
                AuditLog(
                    id = it.id,
                    actorUid = it.actorUid,
                    actorEmail = it.actorEmail,
                    action = it.action,
                    targetType = it.targetType,
                    targetId = it.targetId,
                    details = it.details,
                    createdAt = Timestamp(Date(it.createdAtMs))
                )
            }
        }

    override suspend fun getShopPrivateInfo(shopId: String): Result<ShopPrivateInfo?> = runCatching {
        dao.getShopPrivate(shopId)?.let {
            ShopPrivateInfo(
                id = "info",
                ownerUid = it.ownerUid,
                privateMobile = it.privateMobile,
                ownerEmail = it.ownerEmail,
                updatedAt = Timestamp(Date(it.updatedAtMs))
            )
        }
    }

    override suspend fun getPlatformSettings(): Result<PlatformSettings> = runCatching {
        val row = dao.getPlatformSettings()
        if (row != null) {
            PlatformSettings(
                id = row.id,
                defaultRetentionHours = row.defaultRetentionHours,
                maxUploadLimitMb = row.maxUploadLimitMb,
                autoApproveShops = row.autoApproveShops,
                updatedAt = Timestamp(Date(row.updatedAtMs))
            )
        } else {
            PlatformSettings(autoApproveShops = true)
        }
    }

    // --- MUTATIONS ---

    override suspend fun registerShop(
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
    ): Result<Shop> = runCatching {
        require(shopName.trim().length in 2..100) { "Shop name must be 2–100 characters" }
        require(address.trim().length in 4..240) { "Address must be 4–240 characters" }
        require(city.trim().length in 2..80) { "City must be 2–80 characters" }
        require(pinCode.trim().length in 4..12) { "PIN code must be 4–12 characters" }

        val now = System.currentTimeMillis()
        val settings = dao.getPlatformSettings()
        val status = if (settings == null || settings.autoApproveShops) ShopStatus.ACTIVE.name else ShopStatus.PENDING.name
        val shopId = "shop_${randomHex(6)}"
        val slug = sanitizeSlug(shopName)
        val qrToken = "qrx_${randomHex(8)}"

        val entity = ShopEntity(
            id = shopId,
            ownerUid = LOCAL_USER_ID,
            ownerName = ownerName.trim().ifEmpty { "Shop Owner" }.take(80),
            shopName = shopName.trim().take(100),
            slug = slug,
            qrCodeToken = qrToken,
            address = address.trim().take(240),
            city = city.trim().take(80),
            pinCode = pinCode.trim().take(12),
            description = description.trim().take(400),
            collectionInstructions = collectionInstructions.trim().ifEmpty {
                "Show your Order ID and pay directly at the counter."
            }.take(300),
            status = status,
            bwSingleRate = bwSingleRate.coerceIn(0.0, 500.0),
            colorSingleRate = colorSingleRate.coerceIn(0.0, 1000.0),
            bwDoubleRate = bwDoubleRate.coerceIn(0.0, 1000.0),
            colorDoubleRate = colorDoubleRate.coerceIn(0.0, 2000.0),
            a3Multiplier = 2.0,
            legalMultiplier = 1.25,
            staplingRate = staplingRate.coerceIn(0.0, 500.0),
            spiralBindingRate = spiralBindingRate.coerceIn(0.0, 1000.0),
            laminationRate = laminationRate.coerceIn(0.0, 1000.0),
            servicesCsv = services.ifEmpty { listOf("BW", "COLOR") }.joinToString(","),
            paperSizesCsv = paperSizes.ifEmpty { listOf("A4") }.joinToString(","),
            maxUploadMb = maxUploadMb.coerceIn(1L, 200L),
            retentionHours = retentionHours.coerceIn(24L, 168L),
            createdAtMs = now,
            updatedAtMs = now
        )
        dao.upsertShop(entity)
        dao.upsertShopPrivate(
            ShopPrivateEntity(
                shopId = shopId,
                ownerUid = LOCAL_USER_ID,
                privateMobile = privateMobile.trim().take(24),
                ownerEmail = "",
                updatedAtMs = now
            )
        )
        addAudit("SHOP_REGISTERED", "SHOP", shopId, "Registered '${entity.shopName}' ($status)")
        entity.toModel()
    }

    override suspend fun updateShopSettings(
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
    ): Result<Unit> = runCatching {
        val current = dao.getShopById(shopId) ?: error("Shop not found.")
        val now = System.currentTimeMillis()
        dao.upsertShop(
            current.copy(
                shopName = shopName.trim().take(100),
                address = address.trim().take(240),
                city = city.trim().take(80),
                pinCode = pinCode.trim().take(12),
                description = description.trim().take(400),
                collectionInstructions = collectionInstructions.trim().take(300),
                bwSingleRate = bwSingleRate.coerceIn(0.0, 500.0),
                colorSingleRate = colorSingleRate.coerceIn(0.0, 1000.0),
                bwDoubleRate = bwDoubleRate.coerceIn(0.0, 1000.0),
                colorDoubleRate = colorDoubleRate.coerceIn(0.0, 2000.0),
                staplingRate = staplingRate.coerceIn(0.0, 500.0),
                spiralBindingRate = spiralBindingRate.coerceIn(0.0, 1000.0),
                laminationRate = laminationRate.coerceIn(0.0, 1000.0),
                servicesCsv = services.ifEmpty { listOf("BW") }.joinToString(","),
                paperSizesCsv = paperSizes.ifEmpty { listOf("A4") }.joinToString(","),
                maxUploadMb = maxUploadMb.coerceIn(1L, 200L),
                retentionHours = retentionHours.coerceIn(24L, 168L),
                updatedAtMs = now
            )
        )
        if (privateMobile != null) {
            dao.upsertShopPrivate(
                ShopPrivateEntity(
                    shopId = shopId,
                    ownerUid = LOCAL_USER_ID,
                    privateMobile = privateMobile.trim().take(24),
                    ownerEmail = "",
                    updatedAtMs = now
                )
            )
        }
        addAudit("SHOP_SETTINGS_UPDATED", "SHOP", shopId, "Updated shop rates/settings")
    }

    override suspend fun regenerateQrToken(shopId: String): Result<String> = runCatching {
        val newToken = "qrx_${randomHex(8)}"
        dao.updateQrToken(shopId, newToken, System.currentTimeMillis())
        addAudit("QR_REGENERATED", "SHOP", shopId, "Regenerated unique shop QR code")
        newToken
    }

    override suspend fun updateShopStatusByAdmin(shop: Shop, newStatus: ShopStatus): Result<Unit> = runCatching {
        dao.updateShopStatus(shop.id, newStatus.name, System.currentTimeMillis())
        addNotification(
            title = "Shop Status Updated",
            message = "${shop.shopName} is now ${newStatus.label}.",
            category = "SHOP_STATUS"
        )
        addAudit("SHOP_STATUS_${newStatus.name}", "SHOP", shop.id, "Changed ${shop.shopName} to ${newStatus.name}")
    }

    override suspend fun submitOrder(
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
    ): Result<PrintOrder> = runCatching {
        require(shop.parsedStatus == ShopStatus.ACTIVE) { "This shop is not currently accepting orders." }
        require(breakdown.lines.isNotEmpty()) { "Please upload at least one document." }

        val now = System.currentTimeMillis()
        val orderId = "ord_${randomHex(6)}"
        val orderCode = "QRX-${(100000 + random.nextInt(899999))}"
        val trackingToken = "trk_${randomHex(8)}"
        val summaries = breakdown.lines.take(30).map { line ->
            line.document.summaryString(line.selectedPages, line.printablePages, line.physicalSheets)
        }

        val entity = OrderEntity(
            id = orderId,
            orderCode = orderCode,
            trackingToken = trackingToken,
            shopId = shop.id,
            shopName = shop.shopName.take(100),
            shopAddress = "${shop.address}, ${shop.city}".take(240),
            shopOwnerUid = shop.ownerUid,
            customerUid = LOCAL_USER_ID,
            customerName = customerName.ifBlank { "Customer" }.take(80),
            status = OrderStatus.PENDING.name,
            colorMode = colorMode.name,
            printSides = printSides.name,
            paperSize = paperSize.name,
            stapling = stapling,
            spiralBinding = spiralBinding,
            lamination = lamination,
            instructions = instructions.trim().take(400),
            fileSummariesDelimited = summaries.joinToString("\n"),
            totalPages = breakdown.totalRawPages.coerceAtLeast(1).toLong(),
            totalPrintablePages = breakdown.totalPrintablePages.coerceAtLeast(1).toLong(),
            totalPhysicalSheets = breakdown.totalPhysicalSheets.coerceAtLeast(1).toLong(),
            estimatedAmount = breakdown.estimatedTotal.coerceAtLeast(0.0),
            finalAmount = breakdown.estimatedTotal.coerceAtLeast(0.0),
            paymentStatus = PaymentStatus.UNPAID.name,
            paymentMethod = "PAY_AT_SHOP",
            internalNotes = "",
            retentionHours = shop.retentionHours.coerceIn(24L, 168L),
            documentsPurged = false,
            createdAtMs = now,
            updatedAtMs = now
        )
        dao.upsertOrder(entity)
        addNotification(
            title = "New Print Order $orderCode",
            message = "${breakdown.totalPrintablePages} printable pages (${breakdown.totalPhysicalSheets} sheets) • Est. ₹${breakdown.estimatedTotal}",
            orderId = orderId,
            category = "NEW_ORDER"
        )
        addAudit("ORDER_CREATED", "ORDER", orderId, "Order $orderCode placed at ${shop.shopName}")
        entity.toModel()
    }

    override suspend fun updateOrderByShopOwner(
        order: PrintOrder,
        newStatus: OrderStatus,
        finalAmount: Double,
        paymentStatus: PaymentStatus,
        internalNotes: String,
        noteText: String
    ): Result<Unit> = runCatching {
        dao.updateOrder(
            orderId = order.id,
            status = newStatus.name,
            finalAmount = finalAmount.coerceIn(0.0, 1000000.0),
            paymentStatus = paymentStatus.name,
            notes = internalNotes.take(500),
            updatedAtMs = System.currentTimeMillis()
        )
        addNotification(
            title = "Order ${order.orderCode}: ${newStatus.label}",
            message = when (newStatus) {
                OrderStatus.ACCEPTED -> "${order.shopName} accepted your order."
                OrderStatus.PRINTING -> "Your documents are now printing."
                OrderStatus.READY_FOR_COLLECTION -> "Ready! Visit ${order.shopName}, pay ₹$finalAmount at counter, and collect."
                OrderStatus.COMPLETED -> "Counter payment confirmed. Order completed!"
                OrderStatus.REJECTED -> "Order was rejected. ${noteText.trim()}"
                OrderStatus.PENDING -> "Order is pending review."
            },
            orderId = order.id,
            category = "ORDER_STATUS"
        )
        addAudit("ORDER_${newStatus.name}", "ORDER", order.id, "${order.orderCode} -> ${newStatus.name} (Pay: ${paymentStatus.name})")
    }

    override suspend fun markOrderDocumentsPurged(order: PrintOrder): Result<Unit> = runCatching {
        dao.markOrderPurged(order.id, System.currentTimeMillis())
        addAudit("DOCUMENTS_PURGED", "ORDER", order.id, "Purged files after retention policy for ${order.orderCode}")
    }

    override suspend fun markNotificationSeen(notificationId: String): Result<Unit> = runCatching {
        dao.markNotificationSeen(notificationId)
    }

    override suspend fun updatePlatformSettings(
        defaultRetentionHours: Long,
        maxUploadLimitMb: Long,
        autoApproveShops: Boolean
    ): Result<Unit> = runCatching {
        dao.upsertPlatformSettings(
            PlatformSettingsEntity(
                id = "global",
                defaultRetentionHours = defaultRetentionHours.coerceIn(24L, 168L),
                maxUploadLimitMb = maxUploadLimitMb.coerceIn(5L, 200L),
                autoApproveShops = autoApproveShops,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        addAudit("PLATFORM_SETTINGS_UPDATED", "SETTINGS", "global", "Retention=${defaultRetentionHours}h, MaxUpload=${maxUploadLimitMb}MB")
    }

    private suspend fun addNotification(
        title: String,
        message: String,
        orderId: String = "",
        category: String = "ORDER_STATUS"
    ) {
        dao.insertNotification(
            NotificationEntity(
                id = "ntf_${randomHex(6)}",
                recipientUid = LOCAL_USER_ID,
                title = title.take(120),
                message = message.take(400),
                orderId = orderId,
                category = category,
                seen = false,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun addAudit(action: String, targetType: String, targetId: String, details: String) {
        dao.insertAuditLog(
            AuditLogEntity(
                id = "aud_${randomHex(6)}",
                actorUid = LOCAL_USER_ID,
                actorEmail = "local",
                action = action.take(80),
                targetType = targetType.take(40),
                targetId = targetId.take(128),
                details = details.take(400),
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    companion object {
        const val LOCAL_USER_ID = "local_device_user"
    }
}
