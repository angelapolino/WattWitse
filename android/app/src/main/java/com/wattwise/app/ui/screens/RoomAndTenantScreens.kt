package com.wattwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.MeterReadingEntity
import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.data.local.entity.TenantEntity
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.model.OccupancyStatus
import com.wattwise.app.domain.model.SharedAllocationMethod
import com.wattwise.app.domain.model.TenantAccountStatus
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.ui.components.BillStatusBadge
import com.wattwise.app.ui.components.EmptyStateCard
import com.wattwise.app.ui.components.MaroonPrimaryPillButton
import com.wattwise.app.ui.components.PillBadge
import com.wattwise.app.ui.components.WattWiseCard
import com.wattwise.app.ui.components.WattWiseSubTopBar
import com.wattwise.app.ui.components.WhiteSecondaryPillButton
import com.wattwise.app.ui.theme.BrandMaroon
import com.wattwise.app.ui.theme.CharcoalInk
import com.wattwise.app.ui.theme.CrispWhite
import com.wattwise.app.ui.theme.MutedTaupe
import com.wattwise.app.ui.theme.PaidGreenBg
import com.wattwise.app.ui.theme.PaidGreenText
import com.wattwise.app.ui.theme.SoftBlushBadge
import com.wattwise.app.ui.theme.SoftBlushText
import com.wattwise.app.ui.theme.SoftStone
import com.wattwise.app.ui.theme.WarmAlabaster
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RoomManagementScreen(
    rooms: List<RoomEntity>,
    tenants: List<TenantEntity>,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onAddRoom: () -> Unit,
    onOpenRoomDetails: (Long) -> Unit,
    onEditRoom: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(rooms, search) {
        if (search.isBlank()) rooms
        else rooms.filter {
            it.roomNumberOrName.contains(search, ignoreCase = true) ||
                it.meterIdentifier.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = WarmAlabaster,
        topBar = {
            WattWiseSubTopBar(
                title = "Room Management",
                subtitle = "${rooms.size} active room(s)",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRoom,
                containerColor = BrandMaroon,
                contentColor = CrispWhite
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Room")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search room or meter ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    title = "No rooms yet",
                    message = "Add your boarding house rooms, assign meters (digital or analog), and configure direct or shared billing.",
                    actionLabel = "Add First Room",
                    onAction = onAddRoom
                )
            } else {
                filtered.forEach { room ->
                    val roomTenants = tenants.filter {
                        it.roomId == room.roomId && it.accountStatus == TenantAccountStatus.ACTIVE
                    }
                    val roomBills = bills.filter { it.roomId == room.roomId }
                    val unpaid = roomBills.fold(BigDecimal.ZERO) { acc, b ->
                        val rem = (b.totalBillAmount.toBigDecimal() - b.totalPaidAmount.toBigDecimal())
                            .coerceAtLeast(BigDecimal.ZERO)
                        acc.add(rem)
                    }

                    WattWiseCard(
                        containerColor = SoftStone,
                        onClick = { onOpenRoomDetails(room.roomId) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.roomNumberOrName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CharcoalInk
                                )
                                Text(
                                    text = if (roomTenants.isEmpty()) "No active tenant assigned"
                                    else "Tenant: ${roomTenants.joinToString { it.fullName }}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MutedTaupe
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PillBadge(
                                    text = room.occupancyStatus.label,
                                    bgColor = if (room.occupancyStatus == OccupancyStatus.AVAILABLE) PaidGreenBg else SoftBlushBadge,
                                    textColor = if (room.occupancyStatus == OccupancyStatus.AVAILABLE) PaidGreenText else SoftBlushText
                                )
                                IconButton(onClick = { onEditRoom(room.roomId) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Room", tint = CharcoalInk)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${room.meterType.label} • ${room.billingArrangement.label} • Meter: ${room.meterIdentifier.ifBlank { "N/A" }}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = MutedTaupe
                        )
                        if (unpaid > BigDecimal.ZERO) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Unpaid Balance: ${CalculateBillUseCase.formatPeso(unpaid)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandMaroon
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditRoomScreen(
    existingRoom: RoomEntity?,
    onBack: () -> Unit,
    onSave: (RoomEntity) -> Unit,
    onDeleteOrArchive: ((Long) -> Unit)? = null
) {
    var roomName by remember(existingRoom) { mutableStateOf(existingRoom?.roomNumberOrName ?: "") }
    var meterId by remember(existingRoom) { mutableStateOf(existingRoom?.meterIdentifier ?: "") }
    var occupancy by remember(existingRoom) { mutableStateOf(existingRoom?.occupancyStatus ?: OccupancyStatus.AVAILABLE) }
    var meterType by remember(existingRoom) { mutableStateOf(existingRoom?.meterType ?: MeterType.DIGITAL) }
    var arrangement by remember(existingRoom) { mutableStateOf(existingRoom?.billingArrangement ?: BillingArrangement.DIRECT) }
    var sharedGroup by remember(existingRoom) { mutableStateOf(existingRoom?.sharedMeterGroup ?: "Main Meter") }
    var sharedMethod by remember(existingRoom) { mutableStateOf(existingRoom?.sharedAllocationMethod ?: SharedAllocationMethod.EQUAL) }
    var customPercent by remember(existingRoom) { mutableStateOf((existingRoom?.allocationPercentage ?: 50.0).toString()) }
    var initialReading by remember(existingRoom) { mutableStateOf((existingRoom?.initialReadingKwh ?: 0.0).toString()) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    if (showConfirmDelete && existingRoom != null && onDeleteOrArchive != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Remove ${existingRoom.roomNumberOrName}?") },
            text = {
                Text("If this room has existing meter readings or bills, it will be archived safely so historical billing records are never lost.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDelete = false
                    onDeleteOrArchive(existingRoom.roomId)
                }) {
                    Text("Confirm", color = BrandMaroon)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = if (existingRoom == null) "Add Room" else "Edit Room",
            onBack = onBack,
            actions = {
                if (existingRoom != null && onDeleteOrArchive != null) {
                    IconButton(onClick = { showConfirmDelete = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete or Archive Room", tint = BrandMaroon)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WattWiseCard(containerColor = SoftStone) {
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { roomName = it },
                    label = { Text("Room Number or Name (e.g., Room 101)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = meterId,
                    onValueChange = { meterId = it },
                    label = { Text("Meter ID / Serial (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = initialReading,
                    onValueChange = { initialReading = it },
                    label = { Text("Initial Baseline Meter Reading (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Occupancy Status", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OccupancyStatus.entries.forEach { status ->
                        FilterChip(
                            selected = occupancy == status,
                            onClick = { occupancy = status },
                            label = { Text(status.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandMaroon,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Electricity Meter Type", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MeterType.entries.forEach { type ->
                        FilterChip(
                            selected = meterType == type,
                            onClick = { meterType = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandMaroon,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }
                if (meterType == MeterType.ANALOG) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Analog meters use manual entry only so mechanical dials are read accurately.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = MutedTaupe
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Billing Arrangement", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillingArrangement.entries.forEach { arr ->
                        FilterChip(
                            selected = arrangement == arr,
                            onClick = { arrangement = arr },
                            label = { Text(arr.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandMaroon,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }

                if (arrangement == BillingArrangement.SHARED) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = sharedGroup,
                        onValueChange = { sharedGroup = it },
                        label = { Text("Shared Meter Group Name (e.g., Floor 1 Meter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Owner-Configured Allocation Method", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SharedAllocationMethod.entries.forEach { method ->
                            FilterChip(
                                selected = sharedMethod == method,
                                onClick = { sharedMethod = method },
                                label = { Text(method.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandMaroon,
                                    selectedLabelColor = CrispWhite
                                )
                            )
                        }
                    }
                    if (sharedMethod == SharedAllocationMethod.CUSTOM_PERCENTAGE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customPercent,
                            onValueChange = { customPercent = it },
                            label = { Text("Room Allocation Percentage (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            MaroonPrimaryPillButton(
                text = if (existingRoom == null) "Save Room" else "Update Room",
                onClick = {
                    val entity = (existingRoom ?: RoomEntity(houseId = 1L, roomNumberOrName = roomName)).copy(
                        roomNumberOrName = roomName.trim(),
                        meterIdentifier = meterId.trim(),
                        occupancyStatus = occupancy,
                        meterType = meterType,
                        billingArrangement = arrangement,
                        sharedMeterGroup = if (arrangement == BillingArrangement.SHARED) sharedGroup.trim() else "",
                        sharedAllocationMethod = sharedMethod,
                        allocationPercentage = customPercent.toDoubleOrNull() ?: 100.0,
                        initialReadingKwh = initialReading.toDoubleOrNull() ?: 0.0
                    )
                    onSave(entity)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun RoomDetailsScreen(
    room: RoomEntity?,
    assignedTenants: List<TenantEntity>,
    readings: List<MeterReadingEntity>,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onEditRoom: (Long) -> Unit,
    onRecordReading: (Long) -> Unit,
    onOpenBillDetails: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = room?.roomNumberOrName ?: "Room Details",
            subtitle = room?.let { "${it.meterType.label} • ${it.billingArrangement.label}" },
            onBack = onBack,
            actions = {
                if (room != null) {
                    IconButton(onClick = { onEditRoom(room.roomId) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Room", tint = CharcoalInk)
                    }
                }
            }
        )

        if (room == null) {
            Column(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(title = "Room not found", message = "This room may have been deleted.")
            }
            return
        }

        val latestReading = readings.firstOrNull()
        val prevValue = latestReading?.previousReadingKwh ?: room.initialReadingKwh
        val currValue = latestReading?.currentReadingKwh ?: room.initialReadingKwh

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WattWiseCard(containerColor = SoftStone) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Meter ID: ${room.meterIdentifier.ifBlank { "Not specified" }}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (assignedTenants.isEmpty()) "Assigned Tenant: None"
                            else "Tenant: ${assignedTenants.joinToString { it.fullName }}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CharcoalInk
                        )
                    }
                    PillBadge(text = room.occupancyStatus.label)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Previous Reading", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        Text("${"%.2f".format(prevValue)} kWh", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Latest Reading", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        Text("${"%.2f".format(currValue)} kWh", style = MaterialTheme.typography.titleMedium.copy(color = BrandMaroon))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                MaroonPrimaryPillButton(
                    text = "Record New Reading",
                    onClick = { onRecordReading(room.roomId) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Speed
                )
            }

            Text("Meter Reading Log (${readings.size})", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
            if (readings.isEmpty()) {
                EmptyStateCard(title = "No readings yet", message = "Tap Record New Reading above to scan or enter a meter reading.")
            } else {
                readings.forEach { r ->
                    WattWiseCard(containerColor = SoftStone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(r.billingPeriod, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                            PillBadge(text = r.captureMethod.label)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${"%.2f".format(r.previousReadingKwh)} -> ${"%.2f".format(r.currentReadingKwh)} kWh (${"%.2f".format(r.consumptionKwh)} kWh used)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedTaupe
                        )
                    }
                }
            }

            Text("Billing History (${bills.size})", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
            if (bills.isEmpty()) {
                EmptyStateCard(title = "No bills generated", message = "Confirmed meter readings will generate itemized electricity bills here.")
            } else {
                bills.forEach { bill ->
                    WattWiseCard(containerColor = SoftStone, onClick = { onOpenBillDetails(bill.billId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(bill.billingPeriod, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                                Text(
                                    "${"%.2f".format(bill.billedConsumptionKwh)} kWh @ ₱${bill.appliedRatePerKwh}/kWh",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    CalculateBillUseCase.formatPeso(bill.totalBillAmount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                BillStatusBadge(bill.status)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun TenantManagementScreen(
    tenants: List<TenantEntity>,
    rooms: List<RoomEntity>,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onAddTenant: () -> Unit,
    onEditTenant: (Long) -> Unit,
    onOpenBillDetails: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val roomMap = remember(rooms) { rooms.associateBy { it.roomId } }
    val filtered = remember(tenants, search) {
        if (search.isBlank()) tenants
        else tenants.filter { it.fullName.contains(search, ignoreCase = true) || it.contactNumber.contains(search) }
    }

    Scaffold(
        containerColor = WarmAlabaster,
        topBar = {
            WattWiseSubTopBar(
                title = "Tenant Management",
                subtitle = "${tenants.count { it.accountStatus == TenantAccountStatus.ACTIVE }} active tenant(s)",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTenant,
                containerColor = BrandMaroon,
                contentColor = CrispWhite
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Tenant")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search tenant name or contact") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    title = "No tenants registered",
                    message = "Add tenants and assign them to rooms to link electricity bills, payment histories, and receipts.",
                    actionLabel = "Add First Tenant",
                    onAction = onAddTenant
                )
            } else {
                filtered.forEach { tenant ->
                    val assignedRoom = tenant.roomId?.let { roomMap[it]?.roomNumberOrName } ?: "Unassigned"
                    val tenantBills = bills.filter { it.tenantId == tenant.tenantId }
                    val balance = tenantBills.fold(BigDecimal.ZERO) { acc, b ->
                        val rem = (b.totalBillAmount.toBigDecimal() - b.totalPaidAmount.toBigDecimal())
                            .coerceAtLeast(BigDecimal.ZERO)
                        acc.add(rem)
                    }

                    WattWiseCard(containerColor = SoftStone, onClick = { onEditTenant(tenant.tenantId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tenant.fullName, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                                Text(
                                    text = "$assignedRoom • ${tenant.contactNumber.ifBlank { "No contact" }}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MutedTaupe
                                )
                                Text(
                                    text = "Move-in: ${tenant.moveInDate}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = MutedTaupe
                                )
                            }
                            PillBadge(
                                text = tenant.accountStatus.label,
                                bgColor = if (tenant.accountStatus == TenantAccountStatus.ACTIVE) PaidGreenBg else SoftBlushBadge,
                                textColor = if (tenant.accountStatus == TenantAccountStatus.ACTIVE) PaidGreenText else SoftBlushText
                            )
                        }

                        if (tenantBills.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Balance: ${CalculateBillUseCase.formatPeso(balance)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (balance > BigDecimal.ZERO) BrandMaroon else PaidGreenText
                                )
                                TextButton(onClick = { onOpenBillDetails(tenantBills.first().billId) }) {
                                    Text("Latest Bill ->", color = BrandMaroon)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditTenantScreen(
    existingTenant: TenantEntity?,
    rooms: List<RoomEntity>,
    tenantBills: List<BillEntity>,
    onBack: () -> Unit,
    onSave: (TenantEntity) -> Unit,
    onRemoveTenant: ((Long) -> Unit)? = null,
    onOpenBillDetails: (Long) -> Unit
) {
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    var fullName by remember(existingTenant) { mutableStateOf(existingTenant?.fullName ?: "") }
    var contact by remember(existingTenant) { mutableStateOf(existingTenant?.contactNumber ?: "") }
    var moveInDate by remember(existingTenant) { mutableStateOf(existingTenant?.moveInDate ?: todayStr) }
    var selectedRoomId by remember(existingTenant) { mutableStateOf(existingTenant?.roomId) }
    var status by remember(existingTenant) { mutableStateOf(existingTenant?.accountStatus ?: TenantAccountStatus.ACTIVE) }
    var notes by remember(existingTenant) { mutableStateOf(existingTenant?.notes ?: "") }
    var showRemoveDialog by remember { mutableStateOf(false) }

    if (showRemoveDialog && existingTenant != null && onRemoveTenant != null) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text("Remove ${existingTenant.fullName}?") },
            text = { Text("Tenants with billing records will be marked Moved Out to preserve payment history.") },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveDialog = false
                    onRemoveTenant(existingTenant.tenantId)
                }) { Text("Confirm", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = if (existingTenant == null) "Add Tenant" else "Tenant Details",
            onBack = onBack,
            actions = {
                if (existingTenant != null && onRemoveTenant != null) {
                    IconButton(onClick = { showRemoveDialog = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove Tenant", tint = BrandMaroon)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WattWiseCard(containerColor = SoftStone) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Contact Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = moveInDate,
                    onValueChange = { moveInDate = it },
                    label = { Text("Move-in Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Assign Room", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(8.dp))
                if (rooms.isEmpty()) {
                    Text("No active rooms created yet. You can assign a room later.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedRoomId == null,
                            onClick = { selectedRoomId = null },
                            label = { Text("Unassigned") }
                        )
                        rooms.forEach { r ->
                            FilterChip(
                                selected = selectedRoomId == r.roomId,
                                onClick = { selectedRoomId = r.roomId },
                                label = { Text(r.roomNumberOrName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandMaroon,
                                    selectedLabelColor = CrispWhite
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Account Status", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TenantAccountStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandMaroon,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }
            }

            MaroonPrimaryPillButton(
                text = if (existingTenant == null) "Save Tenant" else "Update Tenant",
                onClick = {
                    val entity = (existingTenant ?: TenantEntity(
                        fullName = fullName,
                        contactNumber = contact,
                        moveInDate = moveInDate
                    )).copy(
                        fullName = fullName.trim(),
                        contactNumber = contact.trim(),
                        moveInDate = moveInDate.trim(),
                        roomId = selectedRoomId,
                        accountStatus = status,
                        notes = notes.trim()
                    )
                    onSave(entity)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (tenantBills.isNotEmpty()) {
                Text("Tenant Bills & Payments", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                tenantBills.forEach { bill ->
                    WattWiseCard(containerColor = SoftStone, onClick = { onOpenBillDetails(bill.billId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${bill.billingPeriod} • ${bill.roomNameSnapshot}", style = MaterialTheme.typography.titleMedium)
                                Text("Paid: ${CalculateBillUseCase.formatPeso(bill.totalPaidAmount)}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(CalculateBillUseCase.formatPeso(bill.totalBillAmount), fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                BillStatusBadge(bill.status)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
