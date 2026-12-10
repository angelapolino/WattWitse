package com.wattwise.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
    @Query("SELECT * FROM owners WHERE ownerId = :ownerId LIMIT 1")
    fun observeOwnerById(ownerId: Long): Flow<OwnerEntity?>

    @Query("SELECT * FROM owners WHERE ownerId = :ownerId LIMIT 1")
    suspend fun getOwnerById(ownerId: Long): OwnerEntity?

    @Query("SELECT * FROM owners LIMIT 1")
    suspend fun getAnyOwner(): OwnerEntity?

    @Query("SELECT COUNT(*) FROM owners")
    suspend fun countOwners(): Int

    @Query("SELECT * FROM owners WHERE LOWER(emailOrUsername) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): OwnerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOwner(owner: OwnerEntity): Long

    @Update
    suspend fun updateOwner(owner: OwnerEntity)

    @Query("SELECT * FROM boarding_houses WHERE ownerId = :ownerId LIMIT 1")
    fun observeBoardingHouseByOwner(ownerId: Long): Flow<BoardingHouseEntity?>

    @Query("SELECT * FROM boarding_houses WHERE ownerId = :ownerId LIMIT 1")
    suspend fun getBoardingHouseByOwner(ownerId: Long): BoardingHouseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoardingHouse(house: BoardingHouseEntity): Long

    @Update
    suspend fun updateBoardingHouse(house: BoardingHouseEntity)
}

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms WHERE houseId = :houseId AND isArchived = 0 ORDER BY roomNumberOrName ASC")
    fun observeActiveRoomsForHouse(houseId: Long): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE roomId = :roomId LIMIT 1")
    fun observeRoomById(roomId: Long): Flow<RoomEntity?>

    @Query("SELECT * FROM rooms WHERE roomId = :roomId LIMIT 1")
    suspend fun getRoomById(roomId: Long): RoomEntity?

    @Query("SELECT * FROM rooms WHERE houseId = :houseId AND isArchived = 0 ORDER BY roomNumberOrName ASC")
    suspend fun getActiveRoomsSnapshotForHouse(houseId: Long): List<RoomEntity>

    @Query("SELECT * FROM rooms WHERE houseId = :houseId AND isArchived = 0 AND sharedMeterGroup = :groupName AND sharedMeterGroup != ''")
    suspend fun getRoomsBySharedMeterGroup(houseId: Long, groupName: String): List<RoomEntity>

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
    @Query("SELECT * FROM tenants WHERE houseId = :houseId ORDER BY accountStatus ASC, fullName ASC")
    fun observeTenantsForHouse(houseId: Long): Flow<List<TenantEntity>>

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

    @Query(
        """
        SELECT mr.* FROM meter_readings mr
        INNER JOIN rooms r ON mr.roomId = r.roomId
        WHERE r.houseId = :houseId
        ORDER BY mr.recordedAt DESC
        """
    )
    fun observeReadingsForHouse(houseId: Long): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE roomId = :roomId ORDER BY recordedAt DESC LIMIT 1")
    suspend fun getLatestReadingForRoom(roomId: Long): MeterReadingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReading(reading: MeterReadingEntity): Long

    @Query("DELETE FROM meter_readings WHERE readingId = :readingId")
    suspend fun deleteReadingById(readingId: Long)

    @Query("DELETE FROM meter_readings WHERE roomId IN (SELECT roomId FROM rooms WHERE houseId = :houseId)")
    suspend fun deleteReadingsForHouse(houseId: Long)
}

@Dao
interface BillDao {
    @Query(
        """
        SELECT b.* FROM bills b
        INNER JOIN rooms r ON b.roomId = r.roomId
        WHERE r.houseId = :houseId
        ORDER BY b.createdAt DESC
        """
    )
    fun observeBillsForHouse(houseId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE roomId = :roomId ORDER BY createdAt DESC")
    fun observeBillsForRoom(roomId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE tenantId = :tenantId ORDER BY createdAt DESC")
    fun observeBillsForTenant(tenantId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE billId = :billId LIMIT 1")
    fun observeBillById(billId: Long): Flow<BillEntity?>

    @Query(
        """
        SELECT b.* FROM bills b
        INNER JOIN rooms r ON b.roomId = r.roomId
        WHERE r.houseId = :houseId
        ORDER BY b.createdAt DESC
        LIMIT :limit
        """
    )
    suspend fun getRecentBillsSnapshotForHouse(houseId: Long, limit: Int = 15): List<BillEntity>

    @Query("SELECT * FROM bills WHERE billId = :billId LIMIT 1")
    suspend fun getBillById(billId: Long): BillEntity?

    @Query("SELECT COUNT(*) FROM bills WHERE roomId = :roomId AND billingPeriod = :billingPeriod")
    suspend fun countBillsForRoomAndPeriod(roomId: Long, billingPeriod: String): Int

    @Query("SELECT COUNT(*) FROM bills WHERE readingId = :readingId")
    suspend fun countBillsUsingReading(readingId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Query("DELETE FROM bills WHERE billId = :billId")
    suspend fun deleteBillById(billId: Long)

    @Query("DELETE FROM bills WHERE roomId IN (SELECT roomId FROM rooms WHERE houseId = :houseId)")
    suspend fun deleteBillsForHouse(houseId: Long)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY recordedAt DESC")
    fun observePaymentsForBill(billId: Long): Flow<List<PaymentEntity>>

    @Query(
        """
        SELECT p.* FROM payments p
        INNER JOIN bills b ON p.billId = b.billId
        INNER JOIN rooms r ON b.roomId = r.roomId
        WHERE r.houseId = :houseId
        ORDER BY p.recordedAt DESC
        """
    )
    fun observePaymentsForHouse(houseId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY recordedAt ASC")
    suspend fun getPaymentsForBill(billId: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE paymentId = :paymentId LIMIT 1")
    suspend fun getPaymentById(paymentId: Long): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Query("DELETE FROM payments WHERE paymentId = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    @Query("DELETE FROM payments WHERE billId = :billId")
    suspend fun deletePaymentsForBill(billId: Long)

    @Query(
        """
        DELETE FROM payments
        WHERE billId IN (
            SELECT b.billId FROM bills b
            INNER JOIN rooms r ON b.roomId = r.roomId
            WHERE r.houseId = :houseId
        )
        """
    )
    suspend fun deletePaymentsForHouse(houseId: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE settingsId = :settingsId LIMIT 1")
    fun observeSettings(settingsId: Int): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE settingsId = :settingsId LIMIT 1")
    suspend fun getSettings(settingsId: Int): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Query("SELECT * FROM rate_history WHERE ownerId = :ownerId ORDER BY changedAt DESC")
    fun observeRateHistory(ownerId: Long): Flow<List<RateHistoryEntity>>

    @Insert
    suspend fun insertRateHistory(entry: RateHistoryEntity): Long
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions WHERE ownerId = :ownerId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSessionForOwner(ownerId: Long): ChatSessionEntity?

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
