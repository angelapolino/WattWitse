package com.wattwise.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wattwise.app.domain.model.BillStatus
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.ChatRole
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.model.OccupancyStatus
import com.wattwise.app.domain.model.SharedAllocationMethod
import com.wattwise.app.domain.model.TenantAccountStatus

@Entity(tableName = "owners")
data class OwnerEntity(
    @PrimaryKey(autoGenerate = true) val ownerId: Long = 0,
    val fullName: String,
    val emailOrUsername: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "boarding_houses",
    foreignKeys = [
        ForeignKey(
            entity = OwnerEntity::class,
            parentColumns = ["ownerId"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ownerId")]
)
data class BoardingHouseEntity(
    @PrimaryKey(autoGenerate = true) val houseId: Long = 0,
    val ownerId: Long,
    val name: String,
    val address: String = "",
    val contactNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "rooms",
    foreignKeys = [
        ForeignKey(
            entity = BoardingHouseEntity::class,
            parentColumns = ["houseId"],
            childColumns = ["houseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("houseId")]
)
data class RoomEntity(
    @PrimaryKey(autoGenerate = true) val roomId: Long = 0,
    val houseId: Long,
    val roomNumberOrName: String,
    val occupancyStatus: OccupancyStatus = OccupancyStatus.AVAILABLE,
    val meterIdentifier: String = "",
    val meterType: MeterType = MeterType.DIGITAL,
    val billingArrangement: BillingArrangement = BillingArrangement.DIRECT,
    val sharedMeterGroup: String = "",
    val sharedAllocationMethod: SharedAllocationMethod = SharedAllocationMethod.EQUAL,
    val allocationPercentage: Double = 100.0,
    val initialReadingKwh: Double = 0.0,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tenants",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["roomId"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("roomId")]
)
data class TenantEntity(
    @PrimaryKey(autoGenerate = true) val tenantId: Long = 0,
    @ColumnInfo(defaultValue = "1") val houseId: Long = 1L,
    val roomId: Long? = null,
    val fullName: String,
    val contactNumber: String,
    val moveInDate: String,
    val accountStatus: TenantAccountStatus = TenantAccountStatus.ACTIVE,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["roomId"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("roomId"), Index("billingPeriod")]
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true) val readingId: Long = 0,
    val roomId: Long,
    val meterIdentifierSnapshot: String,
    val meterType: MeterType,
    val captureMethod: CaptureMethod,
    val previousReadingKwh: Double,
    val currentReadingKwh: Double,
    val consumptionKwh: Double,
    val isMeterRollover: Boolean = false,
    val ocrRawText: String? = null,
    val billingPeriod: String,
    val recordedAt: Long = System.currentTimeMillis(),
    val isConfirmed: Boolean = true
)

@Entity(
    tableName = "bills",
    foreignKeys = [
        ForeignKey(
            entity = RoomEntity::class,
            parentColumns = ["roomId"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TenantEntity::class,
            parentColumns = ["tenantId"],
            childColumns = ["tenantId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = MeterReadingEntity::class,
            parentColumns = ["readingId"],
            childColumns = ["readingId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("roomId"), Index("tenantId"), Index("readingId"), Index("billingPeriod")]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val billId: Long = 0,
    val roomId: Long,
    val roomNameSnapshot: String,
    val tenantId: Long?,
    val tenantNameSnapshot: String,
    val readingId: Long,
    val billingPeriod: String,
    val previousReadingKwh: Double,
    val currentReadingKwh: Double,
    val totalMeterConsumptionKwh: Double,
    val billedConsumptionKwh: Double,
    val billingArrangement: BillingArrangement,
    val allocationDescription: String = "100% Direct Meter",
    val appliedRatePerKwh: String, // Stored as decimal string for exact BigDecimal arithmetic
    val baseElectricityCost: String,
    val additionalCharges: String,
    val discounts: String,
    val totalBillAmount: String,
    val totalPaidAmount: String = "0.00",
    val status: BillStatus = BillStatus.UNPAID,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["billId"],
            childColumns = ["billId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("billId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val paymentId: Long = 0,
    val billId: Long,
    val amountPaid: String, // Decimal string
    val paymentDate: String,
    val notes: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val settingsId: Int = 1,
    val currentRatePerKwh: String = "12.50",
    val defaultAdditionalCharges: String = "0.00",
    val defaultDiscounts: String = "0.00",
    val currencySymbol: String = "₱",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "rate_history")
data class RateHistoryEntity(
    @PrimaryKey(autoGenerate = true) val historyId: Long = 0,
    @ColumnInfo(defaultValue = "1") val ownerId: Long = 1L,
    val ratePerKwh: String,
    val defaultAdditionalCharges: String,
    val defaultDiscounts: String,
    val note: String = "",
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val sessionId: Long = 0,
    @ColumnInfo(defaultValue = "1") val ownerId: Long = 1L,
    val title: String = "WattWise Assistant",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val messageId: Long = 0,
    val sessionId: Long,
    val role: ChatRole,
    val content: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
