package com.wattwise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.wattwise.app.data.local.entity.AppSettingsEntity
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.BoardingHouseEntity
import com.wattwise.app.data.local.entity.ChatMessageEntity
import com.wattwise.app.data.local.entity.ChatSessionEntity
import com.wattwise.app.data.local.entity.MeterReadingEntity
import com.wattwise.app.data.local.entity.OwnerEntity
import com.wattwise.app.data.local.entity.PaymentEntity
import com.wattwise.app.data.local.entity.RateHistoryEntity
import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.data.local.entity.TenantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OwnerDao {
    @Query("SELECT * FROM owners LIMIT 1")
    fun observeOwner(): Flow<OwnerEntity?>

    @Query("SELECT * FROM owners LIMIT 1")
    suspend fun getOwner(): OwnerEntity?

    @Query("SELECT * FROM owners WHERE LOWER(emailOrUsername) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): OwnerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOwner(owner: OwnerEntity): Long

    @Update
    suspend fun updateOwner(owner: OwnerEntity)

    @Query("SELECT * FROM boarding_houses LIMIT 1")
    fun observeBoardingHouse(): Flow<BoardingHouseEntity?>

    @Query("SELECT * FROM boarding_houses LIMIT 1")
    suspend fun getBoardingHouse(): BoardingHouseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoardingHouse(house: BoardingHouseEntity): Long

    @Update
    suspend fun updateBoardingHouse(house: BoardingHouseEntity)
}

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms WHERE isArchived = 0 ORDER BY roomNumberOrName ASC")
    fun observeActiveRooms(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms ORDER BY roomNumberOrName ASC")
    fun observeAllRoomsIncludingArchived(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE roomId = :roomId LIMIT 1")
    fun observeRoomById(roomId: Long): Flow<RoomEntity?>

    @Query("SELECT * FROM rooms WHERE roomId = :roomId LIMIT 1")
    suspend fun getRoomById(roomId: Long): RoomEntity?

    @Query("SELECT * FROM rooms WHERE isArchived = 0 ORDER BY roomNumberOrName ASC")
    suspend fun getActiveRoomsSnapshot(): List<RoomEntity>

    @Query("SELECT * FROM rooms WHERE isArchived = 0 AND sharedMeterGroup = :groupName AND sharedMeterGroup != ''")
    suspend fun getRoomsBySharedMeterGroup(groupName: String): List<RoomEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoom(room: RoomEntity): Long

    @Update
    suspend fun updateRoom(room: RoomEntity)

    @Query("SELECT COUNT(*) FROM bills WHERE roomId = :roomId")
    suspend fun countBillsForRoom(roomId: Long): Int

    @Query("SELECT COUNT(*) FROM meter_readings WHERE roomId = :roomId")
    suspend fun countReadingsForRoom(roomId: Long): Int

    @Query("DELETE FROM rooms WHERE roomId = :roomId")
    suspend fun deleteRoomHard(roomId: Long)

    @Query("UPDATE rooms SET isArchived = 1 WHERE roomId = :roomId")
    suspend fun archiveRoom(roomId: Long)
}

@Dao
interface TenantDao {
    @Query("SELECT * FROM tenants ORDER BY accountStatus ASC, fullName ASC")
    fun observeAllTenants(): Flow<List<TenantEntity>>

    @Query("SELECT * FROM tenants WHERE roomId = :roomId AND accountStatus = 'ACTIVE' LIMIT 1")
    fun observeActiveTenantForRoom(roomId: Long): Flow<TenantEntity?>

    @Query("SELECT * FROM tenants WHERE roomId = :roomId AND accountStatus = 'ACTIVE'")
    suspend fun getActiveTenantsForRoom(roomId: Long): List<TenantEntity>

    @Query("SELECT * FROM tenants WHERE tenantId = :tenantId LIMIT 1")
    fun observeTenantById(tenantId: Long): Flow<TenantEntity?>

    @Query("SELECT * FROM tenants WHERE tenantId = :tenantId LIMIT 1")
    suspend fun getTenantById(tenantId: Long): TenantEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTenant(tenant: TenantEntity): Long

    @Update
    suspend fun updateTenant(tenant: TenantEntity)

    @Query("SELECT COUNT(*) FROM bills WHERE tenantId = :tenantId")
    suspend fun countBillsForTenant(tenantId: Long): Int

    @Query("DELETE FROM tenants WHERE tenantId = :tenantId")
    suspend fun deleteTenantHard(tenantId: Long)
}

@Dao
interface MeterReadingDao {
    @Query("SELECT * FROM meter_readings WHERE roomId = :roomId ORDER BY recordedAt DESC")
    fun observeReadingsForRoom(roomId: Long): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings ORDER BY recordedAt DESC")
    fun observeAllReadings(): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE roomId = :roomId ORDER BY recordedAt DESC LIMIT 1")
    suspend fun getLatestReadingForRoom(roomId: Long): MeterReadingEntity?

    @Query("SELECT COUNT(*) FROM meter_readings WHERE roomId = :roomId AND billingPeriod = :billingPeriod")
    suspend fun countReadingsForPeriod(roomId: Long, billingPeriod: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReading(reading: MeterReadingEntity): Long
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun observeAllBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observeBillsForRoom(roomId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE tenantId = :tenantId ORDER BY createdAt DESC")
    fun observeBillsForTenant(tenantId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE billId = :billId LIMIT 1")
    fun observeBillById(billId: Long): Flow<BillEntity?>

    @Query("SELECT * FROM bills ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentBillsSnapshot(limit: Int = 15): List<BillEntity>

    @Query("SELECT * FROM bills WHERE billId = :billId LIMIT 1")
    suspend fun getBillById(billId: Long): BillEntity?

    @Query("SELECT COUNT(*) FROM bills WHERE roomId = :roomId AND billingPeriod = :billingPeriod")
    suspend fun countBillsForRoomAndPeriod(roomId: Long, billingPeriod: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY recordedAt DESC")
    fun observePaymentsForBill(billId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY recordedAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY recordedAt ASC")
    suspend fun getPaymentsForBill(billId: Long): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE settingsId = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE settingsId = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Query("SELECT * FROM rate_history ORDER BY changedAt DESC")
    fun observeRateHistory(): Flow<List<RateHistoryEntity>>

    @Insert
    suspend fun insertRateHistory(entry: RateHistoryEntity): Long
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSession(): ChatSessionEntity?

    @Insert
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt WHERE sessionId = :sessionId")
    suspend fun touchSession(sessionId: Long, updatedAt: Long)

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessages(sessionId: Long): List<ChatMessageEntity>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearSessionMessages(sessionId: Long)
}
