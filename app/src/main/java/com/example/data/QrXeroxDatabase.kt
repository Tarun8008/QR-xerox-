package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val ownerName: String,
    val shopName: String,
    val slug: String,
    val qrCodeToken: String,
    val address: String,
    val city: String,
    val pinCode: String,
    val description: String,
    val collectionInstructions: String,
    val status: String,
    val bwSingleRate: Double,
    val colorSingleRate: Double,
    val bwDoubleRate: Double,
    val colorDoubleRate: Double,
    val a3Multiplier: Double,
    val legalMultiplier: Double,
    val staplingRate: Double,
    val spiralBindingRate: Double,
    val laminationRate: Double,
    val servicesCsv: String,
    val paperSizesCsv: String,
    val maxUploadMb: Long,
    val retentionHours: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "shop_private")
data class ShopPrivateEntity(
    @PrimaryKey val shopId: String,
    val ownerUid: String,
    val privateMobile: String,
    val ownerEmail: String,
    val updatedAtMs: Long
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val orderCode: String,
    val trackingToken: String,
    val shopId: String,
    val shopName: String,
    val shopAddress: String,
    val shopOwnerUid: String,
    val customerUid: String,
    val customerName: String,
    val status: String,
    val colorMode: String,
    val printSides: String,
    val paperSize: String,
    val stapling: Boolean,
    val spiralBinding: Boolean,
    val lamination: Boolean,
    val instructions: String,
    val fileSummariesDelimited: String,
    val totalPages: Long,
    val totalPrintablePages: Long,
    val totalPhysicalSheets: Long,
    val estimatedAmount: Double,
    val finalAmount: Double,
    val paymentStatus: String,
    val paymentMethod: String,
    val internalNotes: String,
    val retentionHours: Long,
    val documentsPurged: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val recipientUid: String,
    val title: String,
    val message: String,
    val orderId: String,
    val category: String,
    val seen: Boolean,
    val createdAtMs: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val actorEmail: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val details: String,
    val createdAtMs: Long
)

@Entity(tableName = "platform_settings")
data class PlatformSettingsEntity(
    @PrimaryKey val id: String = "global",
    val defaultRetentionHours: Long = 48L,
    val maxUploadLimitMb: Long = 50L,
    val autoApproveShops: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface QrXeroxDao {
    @Query("SELECT * FROM shops WHERE status = 'ACTIVE' ORDER BY createdAtMs DESC")
    fun observeActiveShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops ORDER BY createdAtMs DESC")
    fun observeAllShops(): Flow<List<ShopEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShop(shop: ShopEntity)

    @Query("SELECT * FROM shops WHERE id = :shopId LIMIT 1")
    suspend fun getShopById(shopId: String): ShopEntity?

    @Query("UPDATE shops SET status = :status, updatedAtMs = :updatedAtMs WHERE id = :shopId")
    suspend fun updateShopStatus(shopId: String, status: String, updatedAtMs: Long)

    @Query("UPDATE shops SET qrCodeToken = :token, updatedAtMs = :updatedAtMs WHERE id = :shopId")
    suspend fun updateQrToken(shopId: String, token: String, updatedAtMs: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopPrivate(info: ShopPrivateEntity)

    @Query("SELECT * FROM shop_private WHERE shopId = :shopId LIMIT 1")
    suspend fun getShopPrivate(shopId: String): ShopPrivateEntity?

    @Query("SELECT * FROM orders ORDER BY createdAtMs DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Query("UPDATE orders SET status = :status, finalAmount = :finalAmount, paymentStatus = :paymentStatus, internalNotes = :notes, updatedAtMs = :updatedAtMs WHERE id = :orderId")
    suspend fun updateOrder(orderId: String, status: String, finalAmount: Double, paymentStatus: String, notes: String, updatedAtMs: Long)

    @Query("UPDATE orders SET documentsPurged = 1, updatedAtMs = :updatedAtMs WHERE id = :orderId")
    suspend fun markOrderPurged(orderId: String, updatedAtMs: Long)

    @Query("SELECT * FROM notifications ORDER BY createdAtMs DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET seen = 1 WHERE id = :id")
    suspend fun markNotificationSeen(id: String)

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMs DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM platform_settings WHERE id = 'global' LIMIT 1")
    suspend fun getPlatformSettings(): PlatformSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformSettings(settings: PlatformSettingsEntity)
}

@Database(
    entities = [
        ShopEntity::class,
        ShopPrivateEntity::class,
        OrderEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        PlatformSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QrXeroxDatabase : RoomDatabase() {
    abstract fun dao(): QrXeroxDao

    companion object {
        @Volatile
        private var instance: QrXeroxDatabase? = null

        fun getInstance(context: Context): QrXeroxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QrXeroxDatabase::class.java,
                    "qr_xerox_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
