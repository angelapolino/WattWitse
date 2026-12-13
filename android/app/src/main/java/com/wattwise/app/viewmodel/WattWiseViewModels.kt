package com.wattwise.app.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wattwise.app.BuildConfig
import com.wattwise.app.WattWiseApplication
import com.wattwise.app.data.local.entity.AppSettingsEntity
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.BoardingHouseEntity
import com.wattwise.app.data.local.entity.ChatMessageEntity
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
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.model.OccupancyStatus
import com.wattwise.app.domain.model.TenantAccountStatus
import com.wattwise.app.domain.usecase.BillCalculationInput
import com.wattwise.app.domain.usecase.BillCalculationResult
import com.wattwise.app.domain.usecase.ReceiptBitmapGenerator
import com.wattwise.app.domain.usecase.ReceiptImageFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class DashboardStats(
    val totalRooms: Int = 0,
    val occupiedRooms: Int = 0,
    val availableRooms: Int = 0,
    val totalTenants: Int = 0,
    val totalConsumptionKwh: Double = 0.0,
    val totalGeneratedBills: BigDecimal = BigDecimal.ZERO,
    val totalCollectedPayments: BigDecimal = BigDecimal.ZERO,
    val outstandingUnpaidBalances: BigDecimal = BigDecimal.ZERO,
    val activeRatePerKwh: String = "12.50"
)

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasExistingOwner: Boolean = false
)

class MainSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WattWiseApplication
    private val repo = app.repository

    val sessionLoggedInState: StateFlow<Boolean?> = repo.isLoggedIn
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isLoggedIn: StateFlow<Boolean> = repo.isLoggedIn
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val owner: StateFlow<OwnerEntity?> = repo.observeOwner()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val boardingHouse: StateFlow<BoardingHouseEntity?> = repo.observeBoardingHouse()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    init {
        refreshOwnerPresence()
    }

    fun refreshOwnerPresence() {
        viewModelScope.launch {
            val exists = repo.hasOwnerAccount()
            _authState.update { it.copy(hasExistingOwner = exists) }
        }
    }

    fun clearError() {
        _authState.update { it.copy(error = null) }
    }

    fun setupAccount(
        fullName: String,
        identifier: String,
        password: String,
        houseName: String,
        address: String,
        initialRate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null) }
            repo.setupOwnerAccount(fullName, identifier, password, houseName, address, initialRate)
                .onSuccess {
                    _authState.update { it.copy(isLoading = false, hasExistingOwner = true) }
                    onSuccess()
                }
                .onFailure { err ->
                    _authState.update { it.copy(isLoading = false, error = err.message ?: "Setup failed.") }
                }
        }
    }

    fun login(identifier: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null) }
            repo.login(identifier, password)
                .onSuccess {
                    _authState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                .onFailure { err ->
                    _authState.update { it.copy(isLoading = false, error = err.message ?: "Login failed.") }
                }
        }
    }

    fun updateProfile(
        fullName: String,
        houseName: String,
        address: String,
        contact: String,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            repo.updateOwnerAndHouse(fullName, houseName, address, contact)
                .onSuccess { onDone("Profile updated successfully.") }
                .onFailure { onDone(it.message ?: "Unable to update profile.") }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.logout()
            onDone()
        }
    }
}

class ManagementViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WattWiseApplication
    private val repo = app.repository

    val rooms: StateFlow<List<RoomEntity>> = repo.observeActiveRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tenants: StateFlow<List<TenantEntity>> = repo.observeAllTenants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillEntity>> = repo.observeAllBills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repo.observeAllPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readings: StateFlow<List<MeterReadingEntity>> = repo.observeAllReadings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettingsEntity> = repo.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val rateHistory: StateFlow<List<RateHistoryEntity>> = repo.observeRateHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = combine(
        rooms,
        tenants,
        bills,
        settings
    ) { roomList, tenantList, billList, currentSettings ->
        val occupied = roomList.count { it.occupancyStatus == OccupancyStatus.OCCUPIED }
        val available = roomList.count { it.occupancyStatus == OccupancyStatus.AVAILABLE }
        val activeTenants = tenantList.count { it.accountStatus == TenantAccountStatus.ACTIVE }
        val totalKwh = billList.sumOf { it.billedConsumptionKwh }
        val totalGenerated = billList.fold(BigDecimal.ZERO) { acc, b ->
            acc.add(b.totalBillAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        }
        val totalCollected = billList.fold(BigDecimal.ZERO) { acc, b ->
            acc.add(b.totalPaidAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        }
        val outstanding = totalGenerated.subtract(totalCollected).coerceAtLeast(BigDecimal.ZERO)

        DashboardStats(
            totalRooms = roomList.size,
            occupiedRooms = occupied,
            availableRooms = available,
            totalTenants = activeTenants,
            totalConsumptionKwh = totalKwh,
            totalGeneratedBills = totalGenerated,
            totalCollectedPayments = totalCollected,
            outstandingUnpaidBalances = outstanding,
            activeRatePerKwh = currentSettings.currentRatePerKwh
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private val roomFlows = ConcurrentHashMap<Long, StateFlow<RoomEntity?>>()
    private val tenantFlows = ConcurrentHashMap<Long, StateFlow<TenantEntity?>>()
    private val billsForRoomFlows = ConcurrentHashMap<Long, StateFlow<List<BillEntity>>>()
    private val readingsForRoomFlows = ConcurrentHashMap<Long, StateFlow<List<MeterReadingEntity>>>()
    private val billsForTenantFlows = ConcurrentHashMap<Long, StateFlow<List<BillEntity>>>()
    private val billFlows = ConcurrentHashMap<Long, StateFlow<BillEntity?>>()
    private val paymentsForBillFlows = ConcurrentHashMap<Long, StateFlow<List<PaymentEntity>>>()

    fun observeRoom(roomId: Long): StateFlow<RoomEntity?> =
        roomFlows.getOrPut(roomId) {
            repo.observeRoomById(roomId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observeTenant(tenantId: Long): StateFlow<TenantEntity?> =
        tenantFlows.getOrPut(tenantId) {
            repo.observeTenantById(tenantId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observeBillsForRoom(roomId: Long): StateFlow<List<BillEntity>> =
        billsForRoomFlows.getOrPut(roomId) {
            repo.observeBillsForRoom(roomId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun observeReadingsForRoom(roomId: Long): StateFlow<List<MeterReadingEntity>> =
        readingsForRoomFlows.getOrPut(roomId) {
            repo.observeReadingsForRoom(roomId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun observeBillsForTenant(tenantId: Long): StateFlow<List<BillEntity>> =
        billsForTenantFlows.getOrPut(tenantId) {
            repo.observeBillsForTenant(tenantId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun observeBill(billId: Long): StateFlow<BillEntity?> =
        billFlows.getOrPut(billId) {
            repo.observeBillById(billId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observePaymentsForBill(billId: Long): StateFlow<List<PaymentEntity>> =
        paymentsForBillFlows.getOrPut(billId) {
            repo.observePaymentsForBill(billId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun saveRoom(room: RoomEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.saveRoom(room)
                .onSuccess {
                    _statusMessage.value = "Room saved."
                    onSuccess()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Failed to save room."
                }
        }
    }

    fun deleteOrArchiveRoom(roomId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteOrArchiveRoom(roomId)
                .onSuccess { msg ->
                    _statusMessage.value = msg
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Unable to remove room."
                }
        }
    }

    fun saveTenant(tenant: TenantEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.saveTenant(tenant)
                .onSuccess {
                    _statusMessage.value = "Tenant saved."
                    onSuccess()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Failed to save tenant."
                }
        }
    }

    fun removeTenant(tenantId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.removeTenant(tenantId)
                .onSuccess { msg ->
                    _statusMessage.value = msg
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Failed to remove tenant."
                }
        }
    }

    fun updateRates(
        ratePerKwh: String,
        defaultCharges: String,
        defaultDiscounts: String,
        note: String,
        onDone: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val r = ratePerKwh.toBigDecimalOrNull()
            val c = defaultCharges.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val d = defaultDiscounts.toBigDecimalOrNull() ?: BigDecimal.ZERO
            if (r == null) {
                onDone(false, "Please enter a valid rate per kWh.")
                return@launch
            }
            repo.updateElectricityRates(r, c, d, note)
                .onSuccess { onDone(true, "Electricity rates updated. Previous bills remain unchanged.") }
                .onFailure { onDone(false, it.message ?: "Unable to save rates.") }
        }
    }

    fun recordPayment(
        billId: Long,
        amountText: String,
        paymentDate: String,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val amount = amountText.toBigDecimalOrNull()
            if (amount == null || amount <= BigDecimal.ZERO) {
                onResult(false, "Enter a valid positive payment amount.")
                return@launch
            }
            repo.recordPayment(billId, amount, paymentDate, notes)
                .onSuccess { onResult(true, "Payment recorded.") }
                .onFailure { onResult(false, it.message ?: "Payment failed.") }
        }
    }

    fun deleteBillHistory(billId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteBillHistory(billId)
                .onSuccess { msg ->
                    _statusMessage.value = msg
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Unable to delete bill."
                }
        }
    }

    fun clearAllBillingHistory(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.clearAllBillingHistory()
                .onSuccess { msg ->
                    _statusMessage.value = msg
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Unable to clear history."
                }
        }
    }

    fun deletePaymentTransaction(paymentId: Long) {
        viewModelScope.launch {
            repo.deletePaymentTransaction(paymentId)
                .onSuccess { msg ->
                    _statusMessage.value = msg
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Unable to delete payment."
                }
        }
    }
}

data class ReadingFlowState(
    val selectedRoom: RoomEntity? = null,
    val meterType: MeterType = MeterType.DIGITAL,
    val captureMethod: CaptureMethod = CaptureMethod.MANUAL,
    val previousReadingKwh: Double = 0.0,
    val currentReadingInput: String = "",
    val isMeterRollover: Boolean = false,
    val rolloverMaxInput: String = "99999",
    val billingPeriod: String = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()),
    val capturedImageUri: Uri? = null,
    val isOcrProcessing: Boolean = false,
    val ocrCandidates: List<String> = emptyList(),
    val ocrRawText: String? = null,
    val ocrError: String? = null,
    val rateInput: String = "12.50",
    val additionalChargesInput: String = "0.00",
    val discountsInput: String = "0.00",
    val notesInput: String = "",
    val sharedRoomsCount: Int = 1,
    val roomOccupantCount: Int = 1,
    val totalSharedOccupantCount: Int = 1,
    val calculationPreview: BillCalculationResult? = null,
    val validationError: String? = null,
    val isSaving: Boolean = false
)

class ReadingFlowViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WattWiseApplication
    private val repo = app.repository
    private val calcUseCase = app.calculateBillUseCase

    private val _state = MutableStateFlow(ReadingFlowState())
    val state: StateFlow<ReadingFlowState> = _state.asStateFlow()

    fun selectRoomAndMethod(room: RoomEntity, captureMethod: CaptureMethod) {
        viewModelScope.launch {
            val prev = repo.getLatestOrInitialReadingKwh(room.roomId)
            val settings = repo.observeSettings().first()
            val (sharedRooms, totalOccupants) = repo.previewSharedCounts(room)
            val effectiveMethod = if (room.meterType == MeterType.ANALOG) CaptureMethod.MANUAL else captureMethod

            _state.update {
                it.copy(
                    selectedRoom = room,
                    meterType = room.meterType,
                    captureMethod = effectiveMethod,
                    previousReadingKwh = prev,
                    currentReadingInput = "",
                    isMeterRollover = false,
                    capturedImageUri = null,
                    ocrCandidates = emptyList(),
                    ocrRawText = null,
                    ocrError = null,
                    rateInput = settings.currentRatePerKwh,
                    additionalChargesInput = settings.defaultAdditionalCharges,
                    discountsInput = settings.defaultDiscounts,
                    notesInput = "",
                    sharedRoomsCount = sharedRooms,
                    totalSharedOccupantCount = totalOccupants,
                    roomOccupantCount = 1,
                    calculationPreview = null,
                    validationError = null
                )
            }
        }
    }

    fun selectRoomAndProcessGalleryUri(room: RoomEntity, uri: Uri) {
        viewModelScope.launch {
            val prev = repo.getLatestOrInitialReadingKwh(room.roomId)
            val settings = repo.observeSettings().first()
            val (sharedRooms, totalOccupants) = repo.previewSharedCounts(room)

            _state.update {
                it.copy(
                    selectedRoom = room,
                    meterType = room.meterType,
                    captureMethod = CaptureMethod.OCR,
                    previousReadingKwh = prev,
                    currentReadingInput = "",
                    isMeterRollover = false,
                    capturedImageUri = uri,
                    isOcrProcessing = true,
                    ocrCandidates = emptyList(),
                    ocrRawText = null,
                    ocrError = null,
                    rateInput = settings.currentRatePerKwh,
                    additionalChargesInput = settings.defaultAdditionalCharges,
                    discountsInput = settings.defaultDiscounts,
                    notesInput = "",
                    sharedRoomsCount = sharedRooms,
                    totalSharedOccupantCount = totalOccupants,
                    roomOccupantCount = 1,
                    calculationPreview = null,
                    validationError = null
                )
            }

            runOcrWithOptionalAiAssist(uri = uri, focusOnCenterGuide = false)
        }
    }

    fun processCapturedImage(uri: Uri, focusOnCenterGuide: Boolean = true) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    capturedImageUri = uri,
                    isOcrProcessing = true,
                    ocrError = null,
                    captureMethod = CaptureMethod.OCR
                )
            }
            runOcrWithOptionalAiAssist(uri = uri, focusOnCenterGuide = focusOnCenterGuide)
        }
    }

    private suspend fun runOcrWithOptionalAiAssist(uri: Uri, focusOnCenterGuide: Boolean) {
        val localResult = app.ocrProcessor.extractMeterReading(uri, focusOnCenterGuide = focusOnCenterGuide)
        var best = localResult.getOrNull()?.bestCandidate
        var candidates = localResult.getOrNull()?.allCandidates ?: emptyList()
        val rawText = localResult.getOrNull()?.rawText

        val canUseAiVision = app.networkChecker.isOnline() && BuildConfig.GEMINI_API_KEY.isNotBlank()
        val shouldUseAiAssist = canUseAiVision && (!focusOnCenterGuide || best == null)

        if (shouldUseAiAssist) {
            app.geminiClient.readMeterDigitsFromUri(app, uri).onSuccess { aiReading ->
                best = aiReading
                candidates = (listOf(aiReading) + candidates).distinct().take(6)
            }
        }

        val errorMsg = when {
            best != null -> null
            localResult.isFailure -> localResult.exceptionOrNull()?.message
                ?: "OCR failed on image. Please retake or enter manually."
            else -> "No clear big meter digits detected. Try zooming closer, using Flash, or entering manually."
        }

        _state.update {
            it.copy(
                isOcrProcessing = false,
                ocrCandidates = candidates,
                ocrRawText = rawText,
                currentReadingInput = best ?: "",
                ocrError = errorMsg
            )
        }
    }

    fun rescanCapturedImageWithAi() {
        val uri = _state.value.capturedImageUri ?: return
        viewModelScope.launch {
            _state.update { it.copy(isOcrProcessing = true, ocrError = null) }
            app.geminiClient.readMeterDigitsFromUri(app, uri)
                .onSuccess { aiReading ->
                    _state.update { s ->
                        val merged = (listOf(aiReading) + s.ocrCandidates).distinct().take(6)
                        s.copy(
                            isOcrProcessing = false,
                            currentReadingInput = aiReading,
                            ocrCandidates = merged,
                            ocrError = null
                        )
                    }
                    recomputePreview()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isOcrProcessing = false,
                            ocrError = err.message ?: "Smart AI Scan could not read the image."
                        )
                    }
                }
        }
    }

    suspend fun analyzeLiveScannerFrame(bitmap: Bitmap) =
        app.ocrProcessor.extractMeterReadingFromBitmap(
            bitmap = bitmap,
            focusOnCenterGuide = true,
            liveMode = true
        )

    fun applyLiveDetectedReading(
        reading: String,
        candidates: List<String>,
        rawText: String?
    ) {
        _state.update {
            it.copy(
                captureMethod = CaptureMethod.OCR,
                currentReadingInput = reading,
                ocrCandidates = candidates,
                ocrRawText = rawText,
                ocrError = null,
                validationError = null
            )
        }
        recomputePreview()
    }

    fun updateReadingDraft(
        currentReading: String? = null,
        billingPeriod: String? = null,
        isRollover: Boolean? = null,
        rolloverMax: String? = null,
        rate: String? = null,
        charges: String? = null,
        discounts: String? = null,
        notes: String? = null
    ) {
        _state.update { s ->
            s.copy(
                currentReadingInput = currentReading ?: s.currentReadingInput,
                billingPeriod = billingPeriod ?: s.billingPeriod,
                isMeterRollover = isRollover ?: s.isMeterRollover,
                rolloverMaxInput = rolloverMax ?: s.rolloverMaxInput,
                rateInput = rate ?: s.rateInput,
                additionalChargesInput = charges ?: s.additionalChargesInput,
                discountsInput = discounts ?: s.discountsInput,
                notesInput = notes ?: s.notesInput,
                validationError = null
            )
        }
        recomputePreview()
    }

    fun validateAndPrepareConfirmation(): Boolean {
        val s = _state.value
        val room = s.selectedRoom
        if (room == null) {
            _state.update { it.copy(validationError = "Please select a room first.") }
            return false
        }
        val curr = s.currentReadingInput.toDoubleOrNull()
        if (curr == null || curr < 0) {
            _state.update { it.copy(validationError = "Please enter a valid numeric meter reading.") }
            return false
        }
        if (s.billingPeriod.isBlank()) {
            _state.update { it.copy(validationError = "Billing period is required (e.g., December 2026).") }
            return false
        }
        val rate = s.rateInput.toBigDecimalOrNull()
        if (rate == null || rate <= BigDecimal.ZERO) {
            _state.update { it.copy(validationError = "Electricity rate must be greater than zero.") }
            return false
        }
        val charges = s.additionalChargesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val discounts = s.discountsInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

        val result = calcUseCase.execute(
            BillCalculationInput(
                previousReadingKwh = s.previousReadingKwh,
                currentReadingKwh = curr,
                isMeterRollover = s.isMeterRollover,
                meterRolloverMaxKwh = s.rolloverMaxInput.toDoubleOrNull() ?: 0.0,
                ratePerKwh = rate,
                additionalCharges = charges,
                discounts = discounts,
                billingArrangement = room.billingArrangement,
                sharedAllocationMethod = room.sharedAllocationMethod,
                sharedRoomsCount = s.sharedRoomsCount,
                roomOccupantCount = s.roomOccupantCount,
                totalSharedOccupantCount = s.totalSharedOccupantCount,
                customAllocationPercentage = room.allocationPercentage
            )
        )

        return result.fold(
            onSuccess = { calc ->
                _state.update { it.copy(calculationPreview = calc, validationError = null) }
                true
            },
            onFailure = { err ->
                _state.update { it.copy(validationError = err.message ?: "Invalid reading.") }
                false
            }
        )
    }

    private fun recomputePreview() {
        val s = _state.value
        val room = s.selectedRoom ?: return
        val curr = s.currentReadingInput.toDoubleOrNull() ?: return
        val rate = s.rateInput.toBigDecimalOrNull() ?: return
        val charges = s.additionalChargesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val discounts = s.discountsInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

        calcUseCase.execute(
            BillCalculationInput(
                previousReadingKwh = s.previousReadingKwh,
                currentReadingKwh = curr,
                isMeterRollover = s.isMeterRollover,
                meterRolloverMaxKwh = s.rolloverMaxInput.toDoubleOrNull() ?: 0.0,
                ratePerKwh = rate,
                additionalCharges = charges,
                discounts = discounts,
                billingArrangement = room.billingArrangement,
                sharedAllocationMethod = room.sharedAllocationMethod,
                sharedRoomsCount = s.sharedRoomsCount,
                roomOccupantCount = s.roomOccupantCount,
                totalSharedOccupantCount = s.totalSharedOccupantCount,
                customAllocationPercentage = room.allocationPercentage
            )
        ).onSuccess { calc ->
            _state.update { it.copy(calculationPreview = calc) }
        }
    }

    fun confirmAndSaveBill(onSuccess: (Long) -> Unit) {
        if (!validateAndPrepareConfirmation()) return
        val s = _state.value
        val room = s.selectedRoom ?: return
        val curr = s.currentReadingInput.toDoubleOrNull() ?: return
        val rate = s.rateInput.toBigDecimalOrNull() ?: return
        val charges = s.additionalChargesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val discounts = s.discountsInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, validationError = null) }
            repo.confirmReadingAndCreateBill(
                roomId = room.roomId,
                previousReadingKwh = s.previousReadingKwh,
                currentReadingKwh = curr,
                isMeterRollover = s.isMeterRollover,
                meterRolloverMaxKwh = s.rolloverMaxInput.toDoubleOrNull() ?: 0.0,
                captureMethod = s.captureMethod,
                ocrRawText = s.ocrRawText,
                billingPeriod = s.billingPeriod,
                appliedRatePerKwh = rate,
                additionalCharges = charges,
                discounts = discounts,
                notes = s.notesInput
            ).onSuccess { billId ->
                _state.update { it.copy(isSaving = false) }
                onSuccess(billId)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSaving = false,
                        validationError = err.message ?: "Unable to save reading and bill."
                    )
                }
            }
        }
    }
}

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WattWiseApplication
    private val repo = app.repository
    private val gemini = app.geminiClient
    private val networkChecker = app.networkChecker

    private val _sessionId = MutableStateFlow<Long?>(null)
    val messages: StateFlow<List<ChatMessageEntity>> = _sessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeChatMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isOnline = MutableStateFlow(networkChecker.isOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var lastPendingPrompt: String? = null

    init {
        viewModelScope.launch {
            repo.loggedInOwnerId.collect {
                _sessionId.value = repo.getOrCreateDefaultChatSession()
                refreshConnectivity()
            }
        }
    }

    fun refreshConnectivity() {
        _isOnline.value = networkChecker.isOnline()
    }

    fun sendMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() || _isLoading.value) return

        viewModelScope.launch {
            refreshConnectivity()
            val sid = _sessionId.value ?: repo.getOrCreateDefaultChatSession().also { _sessionId.value = it }
            lastPendingPrompt = cleanPrompt
            _lastError.value = null

            val priorHistory = repo.getChatMessages(sid)
            repo.saveChatMessage(sid, ChatRole.USER, cleanPrompt, isError = false)

            if (!networkChecker.isOnline()) {
                val offlineMsg = "You are offline. WattWise Assistant requires an internet connection, but your saved conversations remain readable and all local billing tools still work offline."
                _lastError.value = offlineMsg
                repo.saveChatMessage(sid, ChatRole.ASSISTANT, offlineMsg, isError = true)
                return@launch
            }

            _isLoading.value = true
            val contextSnapshot = repo.buildSanitizedBillingContextSnapshot()
            gemini.sendMessage(priorHistory, cleanPrompt, contextSnapshot)
                .onSuccess { reply ->
                    _isLoading.value = false
                    lastPendingPrompt = null
                    repo.saveChatMessage(sid, ChatRole.ASSISTANT, reply, isError = false)
                }
                .onFailure { err ->
                    _isLoading.value = false
                    val msg = err.message ?: "Unable to reach WattWise Assistant."
                    _lastError.value = msg
                    repo.saveChatMessage(sid, ChatRole.ASSISTANT, msg, isError = true)
                }
        }
    }

    fun retryLast() {
        refreshConnectivity()
        lastPendingPrompt?.let { sendMessage(it) }
    }

    fun clearConversation() {
        viewModelScope.launch {
            _sessionId.value?.let { repo.clearChatHistory(it) }
            _lastError.value = null
            lastPendingPrompt = null
        }
    }
}

object ReceiptHelper {
    fun buildBitmap(
        houseName: String,
        bill: BillEntity,
        latestPayment: PaymentEntity?
    ): Bitmap = ReceiptBitmapGenerator.generateBitmap(houseName, bill, latestPayment)

    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        bill: BillEntity,
        format: ReceiptImageFormat
    ): Result<Uri> = ReceiptBitmapGenerator.saveToGallery(
        context = context,
        bitmap = bitmap,
        fileNamePrefix = "WattWise_Receipt_${bill.roomNameSnapshot.replace(" ", "_")}",
        format = format
    )

    fun createShareUri(
        context: Context,
        bitmap: Bitmap,
        bill: BillEntity,
        format: ReceiptImageFormat
    ): Result<Uri> = ReceiptBitmapGenerator.createShareUri(
        context = context,
        bitmap = bitmap,
        fileNamePrefix = "WattWise_Receipt_${bill.roomNameSnapshot.replace(" ", "_")}",
        format = format
    )
}
