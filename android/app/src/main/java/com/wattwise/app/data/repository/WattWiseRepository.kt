package com.wattwise.app.data.repository

import androidx.room.withTransaction
import com.wattwise.app.data.local.SessionDataStore
import com.wattwise.app.data.local.database.WattWiseDatabase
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
import com.wattwise.app.domain.model.BillStatus
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.ChatRole
import com.wattwise.app.domain.model.OccupancyStatus
import com.wattwise.app.domain.model.TenantAccountStatus
import com.wattwise.app.domain.usecase.BillCalculationInput
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.domain.usecase.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.math.RoundingMode

class WattWiseRepository(
    private val db: WattWiseDatabase,
    private val sessionDataStore: SessionDataStore
) {
    private val ownerDao = db.ownerDao()
    private val roomDao = db.roomDao()
    private val tenantDao = db.tenantDao()
    private val readingDao = db.meterReadingDao()
    private val billDao = db.billDao()
    private val paymentDao = db.paymentDao()
    private val settingsDao = db.settingsDao()
    private val chatDao = db.chatDao()
    private val calculateBillUseCase = CalculateBillUseCase()

    val isLoggedIn: Flow<Boolean> = sessionDataStore.isLoggedIn
    val hasCompletedOnboarding: Flow<Boolean> = sessionDataStore.hasCompletedOnboarding

    fun observeOwner(): Flow<OwnerEntity?> = ownerDao.observeOwner()
    fun observeBoardingHouse(): Flow<BoardingHouseEntity?> = ownerDao.observeBoardingHouse()
    fun observeActiveRooms(): Flow<List<RoomEntity>> = roomDao.observeActiveRooms()
    fun observeAllRooms(): Flow<List<RoomEntity>> = roomDao.observeAllRoomsIncludingArchived()
    fun observeRoomById(roomId: Long): Flow<RoomEntity?> = roomDao.observeRoomById(roomId)

    fun observeAllTenants(): Flow<List<TenantEntity>> = tenantDao.observeAllTenants()
    fun observeTenantById(tenantId: Long): Flow<TenantEntity?> = tenantDao.observeTenantById(tenantId)
    fun observeActiveTenantForRoom(roomId: Long): Flow<TenantEntity?> = tenantDao.observeActiveTenantForRoom(roomId)

    fun observeReadingsForRoom(roomId: Long): Flow<List<MeterReadingEntity>> = readingDao.observeReadingsForRoom(roomId)
    fun observeAllReadings(): Flow<List<MeterReadingEntity>> = readingDao.observeAllReadings()

    fun observeAllBills(): Flow<List<BillEntity>> = billDao.observeAllBills()
    fun observeBillsForRoom(roomId: Long): Flow<List<BillEntity>> = billDao.observeBillsForRoom(roomId)
    fun observeBillsForTenant(tenantId: Long): Flow<List<BillEntity>> = billDao.observeBillsForTenant(tenantId)
    fun observeBillById(billId: Long): Flow<BillEntity?> = billDao.observeBillById(billId)

    fun observePaymentsForBill(billId: Long): Flow<List<PaymentEntity>> = paymentDao.observePaymentsForBill(billId)
    fun observeAllPayments(): Flow<List<PaymentEntity>> = paymentDao.observeAllPayments()

    fun observeSettings(): Flow<AppSettingsEntity> = settingsDao.observeSettings().map {
        it ?: AppSettingsEntity()
    }
    fun observeRateHistory(): Flow<List<RateHistoryEntity>> = settingsDao.observeRateHistory()

    suspend fun hasOwnerAccount(): Boolean = ownerDao.getOwner() != null

    suspend fun setupOwnerAccount(
        fullName: String,
        identifier: String,
        password: String,
        boardingHouseName: String,
        address: String,
        initialRatePerKwh: String
    ): Result<Long> = runCatching {
        require(fullName.isNotBlank()) { "Owner name is required." }
        require(identifier.isNotBlank()) { "Username or email is required." }
        require(password.length >= 4) { "PIN/Password must be at least 4 characters." }
        require(boardingHouseName.isNotBlank()) { "Boarding house name is required." }
        val rate = initialRatePerKwh.toBigDecimalOrNull()
            ?: throw IllegalArgumentException("Invalid electricity rate.")
        require(rate > BigDecimal.ZERO) { "Electricity rate must be greater than zero." }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)

        val ownerId = db.withTransaction {
            val id = ownerDao.insertOwner(
                OwnerEntity(
                    fullName = fullName.trim(),
                    emailOrUsername = identifier.trim(),
                    passwordHash = hash,
                    passwordSalt = salt
                )
            )
            ownerDao.insertBoardingHouse(
                BoardingHouseEntity(
                    ownerId = id,
                    name = boardingHouseName.trim(),
                    address = address.trim()
                )
            )
            val rateFormatted = rate.setScale(2, RoundingMode.HALF_UP).toPlainString()
            settingsDao.upsertSettings(
                AppSettingsEntity(
                    settingsId = 1,
                    currentRatePerKwh = rateFormatted
                )
            )
            settingsDao.insertRateHistory(
                RateHistoryEntity(
                    ratePerKwh = rateFormatted,
                    defaultAdditionalCharges = "0.00",
                    defaultDiscounts = "0.00",
                    note = "Initial boarding house rate"
                )
            )
            id
        }
        sessionDataStore.setSession(ownerId)
        ownerId
    }

    suspend fun login(identifier: String, password: String): Result<OwnerEntity> = runCatching {
        val owner = ownerDao.findByIdentifier(identifier.trim())
            ?: ownerDao.getOwner()?.takeIf { identifier.isBlank() }
            ?: throw IllegalArgumentException("Account not found.")
        if (!PasswordHasher.verify(password, owner.passwordHash, owner.passwordSalt)) {
            throw IllegalArgumentException("Incorrect password or PIN.")
        }
        sessionDataStore.setSession(owner.ownerId)
        owner
    }

    suspend fun logout() {
        sessionDataStore.clearSession()
    }

    suspend fun updateOwnerAndHouse(fullName: String, houseName: String, address: String, contact: String): Result<Unit> = runCatching {
        db.withTransaction {
            val owner = ownerDao.getOwner() ?: error("Owner not found.")
            ownerDao.updateOwner(owner.copy(fullName = fullName.trim()))
            val house = ownerDao.getBoardingHouse()
            if (house != null) {
                ownerDao.updateBoardingHouse(
                    house.copy(
                        name = houseName.trim(),
                        address = address.trim(),
                        contactNumber = contact.trim()
                    )
                )
            }
        }
    }

    suspend fun saveRoom(room: RoomEntity): Result<Long> = runCatching {
        require(room.roomNumberOrName.isNotBlank()) { "Room number or name is required." }
        val houseId = ownerDao.getBoardingHouse()?.houseId ?: 1L
        val target = room.copy(houseId = houseId)
        if (target.roomId == 0L) {
            roomDao.insertRoom(target)
        } else {
            roomDao.updateRoom(target)
            target.roomId
        }
    }

    /**
     * Preserves historical billing/reading data: archives room if history exists,
     * otherwise permanently deletes if unused.
     */
    suspend fun deleteOrArchiveRoom(roomId: Long): Result<String> = runCatching {
        val billsCount = roomDao.countBillsForRoom(roomId)
        val readingsCount = roomDao.countReadingsForRoom(roomId)
        if (billsCount > 0 || readingsCount > 0) {
            roomDao.archiveRoom(roomId)
            "Room archived to preserve $billsCount bill(s) and $readingsCount reading(s)."
        } else {
            roomDao.deleteRoomHard(roomId)
            "Room deleted."
        }
    }

    suspend fun saveTenant(tenant: TenantEntity): Result<Long> = runCatching {
        require(tenant.fullName.isNotBlank()) { "Tenant full name is required." }
        db.withTransaction {
            val id = if (tenant.tenantId == 0L) {
                tenantDao.insertTenant(tenant)
            } else {
                tenantDao.updateTenant(tenant)
                tenant.tenantId
            }
            if (tenant.roomId != null && tenant.accountStatus == TenantAccountStatus.ACTIVE) {
                roomDao.getRoomById(tenant.roomId)?.let { room ->
                    if (room.occupancyStatus != OccupancyStatus.OCCUPIED) {
                        roomDao.updateRoom(room.copy(occupancyStatus = OccupancyStatus.OCCUPIED))
                    }
                }
            }
            id
        }
    }

    suspend fun removeTenant(tenantId: Long): Result<String> = runCatching {
        val tenant = tenantDao.getTenantById(tenantId) ?: throw IllegalArgumentException("Tenant not found.")
        val billCount = tenantDao.countBillsForTenant(tenantId)
        if (billCount > 0) {
            tenantDao.updateTenant(tenant.copy(accountStatus = TenantAccountStatus.MOVED_OUT, roomId = null))
            "Tenant marked as Moved Out to preserve $billCount historical bill(s)."
        } else {
            tenantDao.deleteTenantHard(tenantId)
            "Tenant removed."
        }
    }

    suspend fun getLatestOrInitialReadingKwh(roomId: Long): Double {
        val latest = readingDao.getLatestReadingForRoom(roomId)
        if (latest != null) return latest.currentReadingKwh
        return roomDao.getRoomById(roomId)?.initialReadingKwh ?: 0.0
    }

    suspend fun hasDuplicatePeriod(roomId: Long, billingPeriod: String): Boolean {
        return billDao.countBillsForRoomAndPeriod(roomId, billingPeriod.trim()) > 0
    }

    suspend fun previewSharedCounts(room: RoomEntity): Pair<Int, Int> {
        if (room.billingArrangement != BillingArrangement.SHARED || room.sharedMeterGroup.isBlank()) {
            val activeTenants = tenantDao.getActiveTenantsForRoom(room.roomId).size.coerceAtLeast(1)
            return 1 to activeTenants
        }
        val groupRooms = roomDao.getRoomsBySharedMeterGroup(room.sharedMeterGroup)
            .ifEmpty { listOf(room) }
        val roomTenants = tenantDao.getActiveTenantsForRoom(room.roomId).size.coerceAtLeast(1)
        val totalTenants = groupRooms.sumOf {
            tenantDao.getActiveTenantsForRoom(it.roomId).size.coerceAtLeast(1)
        }.coerceAtLeast(1)
        return groupRooms.size to totalTenants
    }

    suspend fun confirmReadingAndCreateBill(
        roomId: Long,
        previousReadingKwh: Double,
        currentReadingKwh: Double,
        isMeterRollover: Boolean,
        meterRolloverMaxKwh: Double,
        captureMethod: CaptureMethod,
        ocrRawText: String?,
        billingPeriod: String,
        appliedRatePerKwh: BigDecimal,
        additionalCharges: BigDecimal,
        discounts: BigDecimal,
        notes: String
    ): Result<Long> = runCatching {
        require(billingPeriod.isNotBlank()) { "Billing period is required." }
        if (billDao.countBillsForRoomAndPeriod(roomId, billingPeriod.trim()) > 0) {
            throw IllegalStateException("A bill already exists for ${billingPeriod.trim()} in this room.")
        }

        val room = roomDao.getRoomById(roomId) ?: throw IllegalArgumentException("Room not found.")
        val activeTenants = tenantDao.getActiveTenantsForRoom(roomId)
        val primaryTenant = activeTenants.firstOrNull()

        val (sharedRoomsCount, totalSharedOccupants) = previewSharedCounts(room)

        val calc = calculateBillUseCase.execute(
            BillCalculationInput(
                previousReadingKwh = previousReadingKwh,
                currentReadingKwh = currentReadingKwh,
                isMeterRollover = isMeterRollover,
                meterRolloverMaxKwh = meterRolloverMaxKwh,
                ratePerKwh = appliedRatePerKwh,
                additionalCharges = additionalCharges,
                discounts = discounts,
                billingArrangement = room.billingArrangement,
                sharedAllocationMethod = room.sharedAllocationMethod,
                sharedRoomsCount = sharedRoomsCount,
                roomOccupantCount = activeTenants.size.coerceAtLeast(1),
                totalSharedOccupantCount = totalSharedOccupants,
                customAllocationPercentage = room.allocationPercentage
            )
        ).getOrThrow()

        db.withTransaction {
            val readingId = readingDao.insertReading(
                MeterReadingEntity(
                    roomId = room.roomId,
                    meterIdentifierSnapshot = room.meterIdentifier,
                    meterType = room.meterType,
                    captureMethod = captureMethod,
                    previousReadingKwh = previousReadingKwh,
                    currentReadingKwh = currentReadingKwh,
                    consumptionKwh = calc.totalMeterConsumptionKwh.toDouble(),
                    isMeterRollover = isMeterRollover,
                    ocrRawText = ocrRawText,
                    billingPeriod = billingPeriod.trim(),
                    isConfirmed = true
                )
            )

            billDao.insertBill(
                BillEntity(
                    roomId = room.roomId,
                    roomNameSnapshot = room.roomNumberOrName,
                    tenantId = primaryTenant?.tenantId,
                    tenantNameSnapshot = primaryTenant?.fullName ?: "Unassigned / Vacant",
                    readingId = readingId,
                    billingPeriod = billingPeriod.trim(),
                    previousReadingKwh = previousReadingKwh,
                    currentReadingKwh = currentReadingKwh,
                    totalMeterConsumptionKwh = calc.totalMeterConsumptionKwh.toDouble(),
                    billedConsumptionKwh = calc.billedConsumptionKwh.toDouble(),
                    billingArrangement = room.billingArrangement,
                    allocationDescription = calc.allocationDescription,
                    appliedRatePerKwh = calc.appliedRatePerKwh.toPlainString(),
                    baseElectricityCost = calc.baseElectricityCost.toPlainString(),
                    additionalCharges = calc.additionalCharges.toPlainString(),
                    discounts = calc.discounts.toPlainString(),
                    totalBillAmount = calc.finalBillAmount.toPlainString(),
                    totalPaidAmount = "0.00",
                    status = if (calc.finalBillAmount == BigDecimal.ZERO.setScale(2)) BillStatus.PAID else BillStatus.UNPAID,
                    notes = notes.trim()
                )
            )
        }
    }

    suspend fun recordPayment(
        billId: Long,
        amount: BigDecimal,
        paymentDate: String,
        notes: String
    ): Result<Unit> = runCatching {
        require(amount > BigDecimal.ZERO) { "Payment amount must be greater than zero." }
        require(paymentDate.isNotBlank()) { "Payment date is required." }

        db.withTransaction {
            val bill = billDao.getBillById(billId) ?: throw IllegalArgumentException("Bill not found.")
            val totalBill = bill.totalBillAmount.toBigDecimal()
            val alreadyPaid = bill.totalPaidAmount.toBigDecimal()
            val remaining = totalBill.subtract(alreadyPaid)

            if (remaining <= BigDecimal.ZERO) {
                throw IllegalStateException("This bill is already fully paid.")
            }
            if (amount > remaining) {
                throw IllegalArgumentException(
                    "Payment (${CalculateBillUseCase.formatPeso(amount)}) exceeds remaining balance (${CalculateBillUseCase.formatPeso(remaining)})."
                )
            }

            paymentDao.insertPayment(
                PaymentEntity(
                    billId = billId,
                    amountPaid = amount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                    paymentDate = paymentDate.trim(),
                    notes = notes.trim()
                )
            )

            val newPaidTotal = alreadyPaid.add(amount).setScale(2, RoundingMode.HALF_UP)
            val newStatus = when {
                newPaidTotal >= totalBill -> BillStatus.PAID
                newPaidTotal > BigDecimal.ZERO -> BillStatus.PARTIALLY_PAID
                else -> BillStatus.UNPAID
            }
            billDao.updateBill(
                bill.copy(
                    totalPaidAmount = newPaidTotal.toPlainString(),
                    status = newStatus
                )
            )
        }
    }

    /**
     * Updating rates only affects future calculations. Existing bills preserve their stored appliedRatePerKwh.
     */
    suspend fun updateElectricityRates(
        ratePerKwh: BigDecimal,
        defaultCharges: BigDecimal,
        defaultDiscounts: BigDecimal,
        note: String
    ): Result<Unit> = runCatching {
        require(ratePerKwh > BigDecimal.ZERO) { "Rate per kWh must be greater than zero." }
        require(defaultCharges >= BigDecimal.ZERO && defaultDiscounts >= BigDecimal.ZERO) {
            "Charges and discounts cannot be negative."
        }
        val rateStr = ratePerKwh.setScale(2, RoundingMode.HALF_UP).toPlainString()
        val chargesStr = defaultCharges.setScale(2, RoundingMode.HALF_UP).toPlainString()
        val discountStr = defaultDiscounts.setScale(2, RoundingMode.HALF_UP).toPlainString()

        db.withTransaction {
            settingsDao.upsertSettings(
                AppSettingsEntity(
                    settingsId = 1,
                    currentRatePerKwh = rateStr,
                    defaultAdditionalCharges = chargesStr,
                    defaultDiscounts = discountStr,
                    updatedAt = System.currentTimeMillis()
                )
            )
            settingsDao.insertRateHistory(
                RateHistoryEntity(
                    ratePerKwh = rateStr,
                    defaultAdditionalCharges = chargesStr,
                    defaultDiscounts = discountStr,
                    note = note.trim().ifBlank { "Updated electricity rate" }
                )
            )
        }
    }

    suspend fun getOrCreateDefaultChatSession(): Long {
        val latest = chatDao.getLatestSession()
        if (latest != null) return latest.sessionId
        return chatDao.insertSession(ChatSessionEntity(title = "WattWise Assistant"))
    }

    fun observeChatMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId)

    suspend fun getChatMessages(sessionId: Long): List<ChatMessageEntity> =
        chatDao.getMessages(sessionId)

    suspend fun saveChatMessage(sessionId: Long, role: ChatRole, content: String, isError: Boolean = false) {
        chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                isError = isError
            )
        )
        chatDao.touchSession(sessionId, System.currentTimeMillis())
    }

    suspend fun clearChatHistory(sessionId: Long) {
        chatDao.clearSessionMessages(sessionId)
    }

    suspend fun buildSanitizedBillingContextSnapshot(): String {
        val house = ownerDao.getBoardingHouse()
        val settings = settingsDao.getSettings() ?: AppSettingsEntity()
        val rooms = roomDao.getActiveRoomsSnapshot()
        val recentBills = billDao.getRecentBillsSnapshot(15)
        val sb = StringBuilder()
        sb.appendLine("Boarding House: ${house?.name ?: "Not configured"}")
        sb.appendLine("Current Configured Electricity Rate: ₱${settings.currentRatePerKwh}/kWh")
        sb.appendLine("Default Additional Charges: ₱${settings.defaultAdditionalCharges}, Default Discounts: ₱${settings.defaultDiscounts}")
        sb.appendLine("Active Rooms (${rooms.size}):")
        rooms.forEach { room ->
            sb.appendLine("- ${room.roomNumberOrName} | Status: ${room.occupancyStatus.label} | Meter: ${room.meterType.label} (${room.meterIdentifier.ifBlank { "No ID" }}) | Arrangement: ${room.billingArrangement.label}")
        }
        sb.appendLine("Recent Bills (${recentBills.size}):")
        recentBills.forEach { bill ->
            val remaining = bill.totalBillAmount.toBigDecimal() - bill.totalPaidAmount.toBigDecimal()
            sb.appendLine("- ${bill.billingPeriod} | ${bill.roomNameSnapshot} (${bill.tenantNameSnapshot}) | Prev: ${bill.previousReadingKwh} -> Curr: ${bill.currentReadingKwh} (${bill.billedConsumptionKwh} kWh) | Rate: ₱${bill.appliedRatePerKwh}/kWh | Total: ₱${bill.totalBillAmount} | Paid: ₱${bill.totalPaidAmount} | Balance: ₱${remaining.toPlainString()} | Status: ${bill.status.label}")
        }
        return sb.toString()
    }
}
