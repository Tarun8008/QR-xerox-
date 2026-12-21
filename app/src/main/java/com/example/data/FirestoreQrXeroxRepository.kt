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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/**
 * Live Firebase Firestore repository connected to the provisioned named database
 * (R.string.firestore_database_id). Every query and write matches /firestore.rules 1:1.
 */
class FirestoreQrXeroxRepository(
    private val db: FirebaseFirestore
) : QrXeroxDataSource {

    override val isCloudBacked: Boolean = true
    override val dataSourceLabel: String = "Cloud DB Live"

    private val auth get() = Firebase.auth
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access the cloud database.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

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

    private fun <T> Query.safeSnapshots(
        clazz: Class<T>,
        path: String,
        uid: String
    ): Flow<List<T>> = this.snapshots()
        .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw fsError ?: error
        }

    // --- REAL-TIME STREAMS ---

    override fun observeActiveShops(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shops")
                .whereEqualTo("status", ShopStatus.ACTIVE.name)
                .safeSnapshots(Shop::class.java, "shops?status=ACTIVE", uid)
                .map { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } }
        )
    }

    override fun observeAllShops(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentUserAdmin()) {
            db.collection("shops")
        } else {
            db.collection("shops").whereEqualTo("ownerUid", uid)
        }
        emitAll(
            query.safeSnapshots(Shop::class.java, "shops", uid)
                .map { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } }
        )
    }

    override fun observeAllOrders(): Flow<List<PrintOrder>> = flow {
        val uid = requireUserId()
        if (isCurrentUserAdmin()) {
            emitAll(
                db.collection("orders")
                    .safeSnapshots(PrintOrder::class.java, "orders", uid)
                    .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
            )
        } else {
            val customerFlow = db.collection("orders")
                .whereEqualTo("customerUid", uid)
                .safeSnapshots(PrintOrder::class.java, "orders?customerUid=$uid", uid)
            val ownerFlow = db.collection("orders")
                .whereEqualTo("shopOwnerUid", uid)
                .safeSnapshots(PrintOrder::class.java, "orders?shopOwnerUid=$uid", uid)
            emitAll(
                combine(customerFlow, ownerFlow) { mine, shopOrders ->
                    (mine + shopOrders)
                        .distinctBy { it.id }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            )
        }
    }

    override fun observeNotifications(): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientUid", uid)
                .safeSnapshots(NotificationItem::class.java, "notifications", uid)
                .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        )
    }

    override fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val query = if (isCurrentUserAdmin()) {
            db.collection("audit_logs")
        } else {
            db.collection("audit_logs").whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.safeSnapshots(AuditLog::class.java, "audit_logs", uid)
                .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }
        )
    }

    override suspend fun getShopPrivateInfo(shopId: String): Result<ShopPrivateInfo?> {
        val path = "shops/$shopId/private/info"
        return try {
            requireUserId()
            val snap = db.collection("shops").document(shopId)
                .collection("private").document("info").get().await()
            val info = snap.toObject(
                ShopPrivateInfo::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(info)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override suspend fun getPlatformSettings(): Result<PlatformSettings> {
        val path = "platform_settings/global"
        return try {
            requireUserId()
            val snap = db.collection("platform_settings").document("global").get().await()
            val settings = snap.toObject(
                PlatformSettings::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: PlatformSettings(autoApproveShops = false)
            Result.success(settings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.success(PlatformSettings(autoApproveShops = false))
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
    ): Result<Shop> {
        var path = "shops"
        return try {
            val uid = requireUserId()
            val cleanName = shopName.trim()
            val cleanAddress = address.trim()
            val cleanCity = city.trim()
            val cleanPin = pinCode.trim()
            require(cleanName.length in 2..100) { "Shop name must be 2–100 characters" }
            require(cleanAddress.length in 4..240) { "Address must be 4–240 characters" }
            require(cleanCity.length in 2..80) { "City must be 2–80 characters" }
            require(cleanPin.length in 4..12) { "PIN code must be 4–12 characters" }

            val shopRef = db.collection("shops").document("shop_${randomHex(6)}")
            path = shopRef.path
            val slug = sanitizeSlug(cleanName)
            val qrToken = "qrx_${randomHex(8)}"
            // Rules only allow PENDING on create for non-admins; admins may set ACTIVE immediately
            val initialStatus = if (isCurrentUserAdmin()) ShopStatus.ACTIVE.name else ShopStatus.PENDING.name
            val resolvedOwner = ownerName.trim().ifEmpty { auth.currentUser?.displayName ?: "Shop Owner" }.take(80)
            val resolvedServices = services.ifEmpty { listOf("BW", "COLOR") }
            val resolvedSizes = paperSizes.ifEmpty { listOf("A4") }

            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to resolvedOwner,
                "shopName" to cleanName.take(100),
                "slug" to slug,
                "qrCodeToken" to qrToken,
                "address" to cleanAddress.take(240),
                "city" to cleanCity.take(80),
                "pinCode" to cleanPin.take(12),
                "description" to description.trim().take(400),
                "collectionInstructions" to collectionInstructions.trim().ifEmpty {
                    "Show your Order ID and pay directly at the counter."
                }.take(300),
                "status" to initialStatus,
                "bwSingleRate" to bwSingleRate.coerceIn(0.0, 500.0),
                "colorSingleRate" to colorSingleRate.coerceIn(0.0, 1000.0),
                "bwDoubleRate" to bwDoubleRate.coerceIn(0.0, 1000.0),
                "colorDoubleRate" to colorDoubleRate.coerceIn(0.0, 2000.0),
                "a3Multiplier" to 2.0,
                "legalMultiplier" to 1.25,
                "staplingRate" to staplingRate.coerceIn(0.0, 500.0),
                "spiralBindingRate" to spiralBindingRate.coerceIn(0.0, 1000.0),
                "laminationRate" to laminationRate.coerceIn(0.0, 1000.0),
                "services" to resolvedServices,
                "paperSizes" to resolvedSizes,
                "maxUploadMb" to maxUploadMb.coerceIn(1L, 200L),
                "retentionHours" to retentionHours.coerceIn(24L, 168L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            shopRef.set(payload).await()

            val privatePayload = mapOf(
                "ownerUid" to uid,
                "privateMobile" to privateMobile.trim().take(24),
                "ownerEmail" to (auth.currentUser?.email ?: "").take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            shopRef.collection("private").document("info").set(privatePayload).await()

            writeAudit(uid, "SHOP_REGISTERED", "SHOP", shopRef.id, "Registered '$cleanName' ($initialStatus)")

            Result.success(
                Shop(
                    id = shopRef.id,
                    ownerUid = uid,
                    ownerName = resolvedOwner,
                    shopName = cleanName.take(100),
                    slug = slug,
                    qrCodeToken = qrToken,
                    address = cleanAddress.take(240),
                    city = cleanCity.take(80),
                    pinCode = cleanPin.take(12),
                    description = description.trim().take(400),
                    status = initialStatus,
                    bwSingleRate = bwSingleRate.coerceIn(0.0, 500.0),
                    colorSingleRate = colorSingleRate.coerceIn(0.0, 1000.0),
                    bwDoubleRate = bwDoubleRate.coerceIn(0.0, 1000.0),
                    colorDoubleRate = colorDoubleRate.coerceIn(0.0, 2000.0),
                    staplingRate = staplingRate.coerceIn(0.0, 500.0),
                    spiralBindingRate = spiralBindingRate.coerceIn(0.0, 1000.0),
                    laminationRate = laminationRate.coerceIn(0.0, 1000.0),
                    services = resolvedServices,
                    paperSizes = resolvedSizes,
                    maxUploadMb = maxUploadMb.coerceIn(1L, 200L),
                    retentionHours = retentionHours.coerceIn(24L, 168L)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            val uid = requireUserId()
            val shopRef = db.collection("shops").document(shopId)
            val updates = mapOf(
                "shopName" to shopName.trim().take(100),
                "address" to address.trim().take(240),
                "city" to city.trim().take(80),
                "pinCode" to pinCode.trim().take(12),
                "description" to description.trim().take(400),
                "collectionInstructions" to collectionInstructions.trim().take(300),
                "bwSingleRate" to bwSingleRate.coerceIn(0.0, 500.0),
                "colorSingleRate" to colorSingleRate.coerceIn(0.0, 1000.0),
                "bwDoubleRate" to bwDoubleRate.coerceIn(0.0, 1000.0),
                "colorDoubleRate" to colorDoubleRate.coerceIn(0.0, 2000.0),
                "staplingRate" to staplingRate.coerceIn(0.0, 500.0),
                "spiralBindingRate" to spiralBindingRate.coerceIn(0.0, 1000.0),
                "laminationRate" to laminationRate.coerceIn(0.0, 1000.0),
                "services" to services.ifEmpty { listOf("BW") },
                "paperSizes" to paperSizes.ifEmpty { listOf("A4") },
                "maxUploadMb" to maxUploadMb.coerceIn(1L, 200L),
                "retentionHours" to retentionHours.coerceIn(24L, 168L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            shopRef.update(updates).await()

            if (privateMobile != null) {
                shopRef.collection("private").document("info").set(
                    mapOf(
                        "ownerUid" to uid,
                        "privateMobile" to privateMobile.trim().take(24),
                        "ownerEmail" to (auth.currentUser?.email ?: "").take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAudit(uid, "SHOP_SETTINGS_UPDATED", "SHOP", shopId, "Updated shop rates/settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun regenerateQrToken(shopId: String): Result<String> {
        val path = "shops/$shopId"
        return try {
            val uid = requireUserId()
            val newToken = "qrx_${randomHex(8)}"
            db.collection("shops").document(shopId).update(
                mapOf(
                    "qrCodeToken" to newToken,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(uid, "QR_REGENERATED", "SHOP", shopId, "Regenerated unique shop QR code")
            Result.success(newToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateShopStatusByAdmin(shop: Shop, newStatus: ShopStatus): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            db.collection("shops").document(shop.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeNotification(
                recipientUid = shop.ownerUid,
                title = "Shop Status Updated",
                message = "${shop.shopName} is now ${newStatus.label}.",
                category = "SHOP_STATUS"
            )
            writeAudit(uid, "SHOP_STATUS_${newStatus.name}", "SHOP", shop.id, "Changed ${shop.shopName} to ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
    ): Result<PrintOrder> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(shop.parsedStatus == ShopStatus.ACTIVE) { "This shop is not currently accepting orders." }
            require(breakdown.lines.isNotEmpty()) { "Please upload at least one document." }

            val orderRef = db.collection("orders").document("ord_${randomHex(6)}")
            path = orderRef.path
            val orderCode = "QRX-${(100000 + random.nextInt(899999))}"
            val trackingToken = "trk_${randomHex(8)}"
            val summaries = breakdown.lines.take(30).map { line ->
                line.document.summaryString(line.selectedPages, line.printablePages, line.physicalSheets)
            }
            val safeCustomerName = customerName.ifBlank { auth.currentUser?.displayName ?: "Customer" }.take(80)
            val safeAddress = "${shop.address}, ${shop.city}".take(240)
            val safeTotal = breakdown.estimatedTotal.coerceAtLeast(0.0)
            val safeRetention = shop.retentionHours.coerceIn(24L, 168L)

            val payload = mapOf(
                "orderCode" to orderCode,
                "trackingToken" to trackingToken,
                "shopId" to shop.id,
                "shopName" to shop.shopName.take(100),
                "shopAddress" to safeAddress,
                "shopOwnerUid" to shop.ownerUid,
                "customerUid" to uid,
                "customerName" to safeCustomerName,
                "status" to OrderStatus.PENDING.name,
                "colorMode" to colorMode.name,
                "printSides" to printSides.name,
                "paperSize" to paperSize.name,
                "stapling" to stapling,
                "spiralBinding" to spiralBinding,
                "lamination" to lamination,
                "instructions" to instructions.trim().take(400),
                "fileSummaries" to summaries,
                "totalPages" to breakdown.totalRawPages.coerceAtLeast(1).toLong(),
                "totalPrintablePages" to breakdown.totalPrintablePages.coerceAtLeast(1).toLong(),
                "totalPhysicalSheets" to breakdown.totalPhysicalSheets.coerceAtLeast(1).toLong(),
                "estimatedAmount" to safeTotal,
                "finalAmount" to safeTotal,
                "paymentStatus" to PaymentStatus.UNPAID.name,
                "paymentMethod" to "PAY_AT_SHOP",
                "internalNotes" to "",
                "retentionHours" to safeRetention,
                "documentsPurged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orderRef.set(payload).await()

            orderRef.collection("history").document("h_${randomHex(5)}").set(
                mapOf(
                    "orderId" to orderRef.id,
                    "customerUid" to uid,
                    "shopOwnerUid" to shop.ownerUid,
                    "actorUid" to uid,
                    "status" to OrderStatus.PENDING.name,
                    "note" to "Order submitted",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeNotification(
                recipientUid = shop.ownerUid,
                title = "New Print Order $orderCode",
                message = "${breakdown.totalPrintablePages} printable pages (${breakdown.totalPhysicalSheets} sheets) • Est. ₹$safeTotal",
                orderId = orderRef.id,
                category = "NEW_ORDER"
            )
            writeAudit(uid, "ORDER_CREATED", "ORDER", orderRef.id, "Order $orderCode placed at ${shop.shopName}")

            Result.success(
                PrintOrder(
                    id = orderRef.id,
                    orderCode = orderCode,
                    trackingToken = trackingToken,
                    shopId = shop.id,
                    shopName = shop.shopName.take(100),
                    shopAddress = safeAddress,
                    shopOwnerUid = shop.ownerUid,
                    customerUid = uid,
                    customerName = safeCustomerName,
                    status = OrderStatus.PENDING.name,
                    colorMode = colorMode.name,
                    printSides = printSides.name,
                    paperSize = paperSize.name,
                    stapling = stapling,
                    spiralBinding = spiralBinding,
                    lamination = lamination,
                    instructions = instructions.trim().take(400),
                    fileSummaries = summaries,
                    totalPages = breakdown.totalRawPages.coerceAtLeast(1).toLong(),
                    totalPrintablePages = breakdown.totalPrintablePages.coerceAtLeast(1).toLong(),
                    totalPhysicalSheets = breakdown.totalPhysicalSheets.coerceAtLeast(1).toLong(),
                    estimatedAmount = safeTotal,
                    finalAmount = safeTotal,
                    paymentStatus = PaymentStatus.UNPAID.name,
                    paymentMethod = "PAY_AT_SHOP",
                    retentionHours = safeRetention,
                    documentsPurged = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateOrderByShopOwner(
        order: PrintOrder,
        newStatus: OrderStatus,
        finalAmount: Double,
        paymentStatus: PaymentStatus,
        internalNotes: String,
        noteText: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val safeAmount = finalAmount.coerceIn(0.0, 1000000.0)
            val orderRef = db.collection("orders").document(order.id)
            orderRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "finalAmount" to safeAmount,
                    "paymentStatus" to paymentStatus.name,
                    "internalNotes" to internalNotes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            orderRef.collection("history").document("h_${randomHex(5)}").set(
                mapOf(
                    "orderId" to order.id,
                    "customerUid" to order.customerUid,
                    "shopOwnerUid" to order.shopOwnerUid,
                    "actorUid" to uid,
                    "status" to newStatus.name,
                    "note" to noteText.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeNotification(
                recipientUid = order.customerUid,
                title = "Order ${order.orderCode}: ${newStatus.label}",
                message = when (newStatus) {
                    OrderStatus.ACCEPTED -> "${order.shopName} accepted your order."
                    OrderStatus.PRINTING -> "Your documents are now printing."
                    OrderStatus.READY_FOR_COLLECTION -> "Ready! Visit ${order.shopName}, pay ₹$safeAmount at counter, and collect."
                    OrderStatus.COMPLETED -> "Counter payment confirmed. Order completed!"
                    OrderStatus.REJECTED -> "Order was rejected. ${noteText.trim()}"
                    OrderStatus.PENDING -> "Order is pending review."
                },
                orderId = order.id,
                category = "ORDER_STATUS"
            )
            writeAudit(uid, "ORDER_${newStatus.name}", "ORDER", order.id, "${order.orderCode} -> ${newStatus.name} (Pay: ${paymentStatus.name})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markOrderDocumentsPurged(order: PrintOrder): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            db.collection("orders").document(order.id).update(
                mapOf(
                    "documentsPurged" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(uid, "DOCUMENTS_PURGED", "ORDER", order.id, "Purged files after retention policy for ${order.orderCode}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markNotificationSeen(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("seen" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePlatformSettings(
        defaultRetentionHours: Long,
        maxUploadLimitMb: Long,
        autoApproveShops: Boolean
    ): Result<Unit> {
        val path = "platform_settings/global"
        return try {
            val uid = requireUserId()
            db.collection("platform_settings").document("global").set(
                mapOf(
                    "defaultRetentionHours" to defaultRetentionHours.coerceIn(24L, 168L),
                    "maxUploadLimitMb" to maxUploadLimitMb.coerceIn(5L, 200L),
                    "autoApproveShops" to autoApproveShops,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(uid, "PLATFORM_SETTINGS_UPDATED", "SETTINGS", "global", "Retention=${defaultRetentionHours}h, MaxUpload=${maxUploadLimitMb}MB")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeNotification(
        recipientUid: String,
        title: String,
        message: String,
        orderId: String = "",
        category: String = "ORDER_STATUS"
    ) {
        if (recipientUid.isBlank()) return
        val ntfRef = db.collection("notifications").document("ntf_${randomHex(6)}")
        val payload = mapOf(
            "recipientUid" to recipientUid,
            "title" to title.take(120),
            "message" to message.take(400),
            "orderId" to orderId,
            "category" to category,
            "seen" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ntfRef.set(payload).await()
    }

    private suspend fun writeAudit(
        uid: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val logRef = db.collection("audit_logs").document("aud_${randomHex(6)}")
        val payload = mapOf(
            "actorUid" to uid,
            "actorEmail" to (auth.currentUser?.email ?: "").take(160),
            "action" to action.take(80),
            "targetType" to targetType.take(40),
            "targetId" to targetId.take(128),
            "details" to details.take(400),
            "createdAt" to FieldValue.serverTimestamp()
        )
        logRef.set(payload).await()
    }

    companion object {
        private const val ADMIN_EMAIL = "ktarun8009@gmail.com"
    }
}
