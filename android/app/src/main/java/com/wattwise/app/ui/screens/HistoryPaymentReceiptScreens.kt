package com.wattwise.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.PaymentEntity
import com.wattwise.app.domain.model.BillStatus
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.domain.usecase.ReceiptImageFormat
import com.wattwise.app.ui.components.BillStatusBadge
import com.wattwise.app.ui.components.EmptyStateCard
import com.wattwise.app.ui.components.MaroonPrimaryPillButton
import com.wattwise.app.ui.components.WattWiseCard
import com.wattwise.app.ui.components.WattWiseSubTopBar
import com.wattwise.app.ui.components.WhiteSecondaryPillButton
import com.wattwise.app.ui.theme.BrandMaroon
import com.wattwise.app.ui.theme.CharcoalInk
import com.wattwise.app.ui.theme.CrispWhite
import com.wattwise.app.ui.theme.HairlineBorder
import com.wattwise.app.ui.theme.MutedTaupe
import com.wattwise.app.ui.theme.PaidGreenBg
import com.wattwise.app.ui.theme.PaidGreenText
import com.wattwise.app.ui.theme.SoftBlushBadge
import com.wattwise.app.ui.theme.SoftBlushText
import com.wattwise.app.ui.theme.SoftStone
import com.wattwise.app.ui.theme.WarmAlabaster
import com.wattwise.app.viewmodel.ReceiptHelper
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillingHistoryScreen(
    bills: List<BillEntity>,
    onBack: (() -> Unit)? = null,
    onOpenBillDetails: (Long) -> Unit,
    onDeleteBill: (Long) -> Unit,
    onClearAllHistory: () -> Unit
) {
    var selectedStatus by remember { mutableStateOf<BillStatus?>(null) }
    var selectedPeriod by remember { mutableStateOf("All Periods") }
    var billPendingDelete by remember { mutableStateOf<BillEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val periods = remember(bills) {
        listOf("All Periods") + bills.map { it.billingPeriod }.distinct()
    }

    val filtered = remember(bills, selectedStatus, selectedPeriod) {
        bills.filter { bill ->
            (selectedStatus == null || bill.status == selectedStatus) &&
                (selectedPeriod == "All Periods" || bill.billingPeriod == selectedPeriod)
        }
    }

    billPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { billPendingDelete = null },
            title = { Text("Delete Bill History?") },
            text = {
                Text("This will permanently remove the bill for ${target.roomNameSnapshot} (${target.billingPeriod}) and its linked payment records.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.billId
                    billPendingDelete = null
                    onDeleteBill(id)
                }) { Text("Delete", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { billPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear All Billing History?") },
            text = {
                Text("This will delete all recorded bills, payment transactions, and meter reading logs for this boarding house.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearAllDialog = false
                    onClearAllHistory()
                }) { Text("Clear All", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Billing History",
            subtitle = "${filtered.size} bill(s) shown",
            onBack = onBack,
            actions = {
                if (bills.isNotEmpty()) {
                    IconButton(onClick = { showClearAllDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear All Billing History",
                            tint = BrandMaroon
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandMaroon,
                        selectedLabelColor = CrispWhite
                    )
                )
                BillStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandMaroon,
                            selectedLabelColor = CrispWhite
                        )
                    )
                }
            }

            if (periods.size > 2) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CharcoalInk,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    title = "No matching bills",
                    message = "Confirmed meter readings will appear here with complete kWh usage, applied rate, and payment tracking."
                )
            } else {
                filtered.forEach { bill ->
                    val remaining = (bill.totalBillAmount.toBigDecimal() - bill.totalPaidAmount.toBigDecimal())
                        .coerceAtLeast(BigDecimal.ZERO)

                    WattWiseCard(containerColor = SoftStone, onClick = { onOpenBillDetails(bill.billId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${bill.roomNameSnapshot} • ${bill.tenantNameSnapshot}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CharcoalInk
                                )
                                Text(
                                    text = bill.billingPeriod,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MutedTaupe
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BillStatusBadge(bill.status)
                                IconButton(onClick = { billPendingDelete = bill }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Bill",
                                        tint = BrandMaroon
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Reading: ${"%.2f".format(bill.previousReadingKwh)} -> ${"%.2f".format(bill.currentReadingKwh)} kWh (${"%.2f".format(bill.billedConsumptionKwh)} kWh @ ₱${bill.appliedRatePerKwh}/kWh)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = MutedTaupe
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total: ${CalculateBillUseCase.formatPeso(bill.totalBillAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CharcoalInk
                            )
                            Text(
                                text = "Balance: ${CalculateBillUseCase.formatPeso(remaining)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (remaining > BigDecimal.ZERO) BrandMaroon else PaidGreenText
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun BillDetailsScreen(
    bill: BillEntity?,
    payments: List<PaymentEntity>,
    onBack: () -> Unit,
    onRecordPayment: (Long) -> Unit,
    onOpenPaymentHistory: (Long) -> Unit,
    onOpenReceiptPreview: (Long) -> Unit,
    onDeleteBill: (Long) -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog && bill != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete This Bill?") },
            text = {
                Text("Deleting this bill for ${bill.roomNameSnapshot} (${bill.billingPeriod}) also removes its payment history.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteBill(bill.billId)
                }) { Text("Delete", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Bill Details",
            subtitle = bill?.let { "${it.roomNameSnapshot} • ${it.billingPeriod}" },
            onBack = onBack,
            actions = {
                if (bill != null) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete Bill",
                            tint = BrandMaroon
                        )
                    }
                }
            }
        )

        if (bill == null) {
            Column(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(title = "Bill not found", message = "This bill record could not be loaded.")
            }
            return
        }

        val remaining = (bill.totalBillAmount.toBigDecimal() - bill.totalPaidAmount.toBigDecimal())
            .coerceAtLeast(BigDecimal.ZERO)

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
                        Text(bill.tenantNameSnapshot, style = MaterialTheme.typography.titleLarge, color = CharcoalInk)
                        Text("${bill.roomNameSnapshot} • ${bill.billingPeriod}", style = MaterialTheme.typography.bodyMedium)
                    }
                    BillStatusBadge(bill.status)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = HairlineBorder)
                BreakdownRow("Previous Reading", "${"%.2f".format(bill.previousReadingKwh)} kWh")
                BreakdownRow("Current Reading", "${"%.2f".format(bill.currentReadingKwh)} kWh")
                BreakdownRow("Billed Consumption", "${"%.2f".format(bill.billedConsumptionKwh)} kWh")
                BreakdownRow("Applied Rate", "₱${bill.appliedRatePerKwh}/kWh")
                Text(
                    text = bill.allocationDescription,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = BrandMaroon,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                BreakdownRow("Base Electricity Cost", CalculateBillUseCase.formatPeso(bill.baseElectricityCost))
                BreakdownRow("Additional Charges", CalculateBillUseCase.formatPeso(bill.additionalCharges))
                BreakdownRow("Discounts", "-${CalculateBillUseCase.formatPeso(bill.discounts)}")
                BreakdownRow("Total Bill", CalculateBillUseCase.formatPeso(bill.totalBillAmount))
                BreakdownRow("Total Payments", CalculateBillUseCase.formatPeso(bill.totalPaidAmount))
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Remaining Balance", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = CalculateBillUseCase.formatPeso(remaining),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (remaining > BigDecimal.ZERO) BrandMaroon else PaidGreenText
                    )
                }
                if (bill.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Notes: ${bill.notes}", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (remaining > BigDecimal.ZERO) {
                MaroonPrimaryPillButton(
                    text = "Record Payment",
                    onClick = { onRecordPayment(bill.billId) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Payments
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteSecondaryPillButton(
                    text = "Payments (${payments.size})",
                    onClick = { onOpenPaymentHistory(bill.billId) },
                    modifier = Modifier.weight(1f)
                )
                MaroonPrimaryPillButton(
                    text = "Receipt",
                    onClick = { onOpenReceiptPreview(bill.billId) },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.ReceiptLong
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PaymentRecordingScreen(
    bill: BillEntity?,
    onBack: () -> Unit,
    onSubmitPayment: (
        billId: Long,
        amountText: String,
        paymentDate: String,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val remaining = remember(bill) {
        if (bill == null) BigDecimal.ZERO
        else (bill.totalBillAmount.toBigDecimal() - bill.totalPaidAmount.toBigDecimal())
            .coerceAtLeast(BigDecimal.ZERO)
    }
    var amountText by remember(remaining) { mutableStateOf(remaining.toPlainString()) }
    var paymentDate by remember { mutableStateOf(today) }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Record Payment",
            subtitle = bill?.let { "${it.roomNameSnapshot} • ${it.tenantNameSnapshot}" },
            onBack = onBack
        )

        if (bill == null) return

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMsg != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = SoftBlushBadge) {
                    Text(errorMsg!!, color = SoftBlushText, modifier = Modifier.padding(14.dp))
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                BreakdownRow("Total Bill", CalculateBillUseCase.formatPeso(bill.totalBillAmount))
                BreakdownRow("Paid So Far", CalculateBillUseCase.formatPeso(bill.totalPaidAmount))
                BreakdownRow("Remaining Balance", CalculateBillUseCase.formatPeso(remaining))
            }

            WattWiseCard(containerColor = SoftStone) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("Payment Amount (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = paymentDate,
                    onValueChange = { paymentDate = it },
                    label = { Text("Payment Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Payment Notes (e.g., Cash / GCash Ref)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            MaroonPrimaryPillButton(
                text = "Save Payment Transaction",
                onClick = {
                    onSubmitPayment(bill.billId, amountText, paymentDate, notes) { ok, msg ->
                        if (ok) onBack() else errorMsg = msg
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PaymentHistoryScreen(
    bill: BillEntity?,
    payments: List<PaymentEntity>,
    onBack: () -> Unit,
    onRecordPayment: (Long) -> Unit,
    onDeletePayment: (Long) -> Unit
) {
    var paymentPendingDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    paymentPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { paymentPendingDelete = null },
            title = { Text("Delete Payment Record?") },
            text = {
                Text("Removing this payment of ${CalculateBillUseCase.formatPeso(target.amountPaid)} will recalculate the bill's remaining balance.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.paymentId
                    paymentPendingDelete = null
                    onDeletePayment(id)
                }) { Text("Delete", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { paymentPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Payment History",
            subtitle = bill?.let { "${it.roomNameSnapshot} • ${it.billingPeriod}" },
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (payments.isEmpty()) {
                EmptyStateCard(
                    title = "No payments recorded",
                    message = "All partial and full payment transactions are preserved here chronologically.",
                    actionLabel = if (bill != null) "Record Payment" else null,
                    onAction = bill?.let { { onRecordPayment(it.billId) } }
                )
            } else {
                payments.forEachIndexed { idx, p ->
                    WattWiseCard(containerColor = SoftStone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Transaction #${payments.size - idx}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CharcoalInk
                                )
                                Text(p.paymentDate, style = MaterialTheme.typography.bodyMedium, color = MutedTaupe)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = CalculateBillUseCase.formatPeso(p.amountPaid),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PaidGreenText
                                )
                                IconButton(onClick = { paymentPendingDelete = p }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Payment",
                                        tint = BrandMaroon
                                    )
                                }
                            }
                        }
                        if (p.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Notes: ${p.notes}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptPreviewScreen(
    boardingHouseName: String,
    bill: BillEntity?,
    latestPayment: PaymentEntity?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedFormat by remember { mutableStateOf(ReceiptImageFormat.PNG) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val bitmap: Bitmap? = remember(boardingHouseName, bill, latestPayment) {
        bill?.let { ReceiptHelper.buildBitmap(boardingHouseName, it, latestPayment) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Receipt Preview",
            subtitle = bill?.let { "Receipt #WW-${it.billId.toString().padStart(5, '0')}" },
            onBack = onBack
        )

        if (bill == null || bitmap == null) {
            Column(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(title = "Receipt unavailable", message = "Bill details could not be loaded.")
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            feedbackBanner?.let { (isOk, msg) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOk) PaidGreenBg else SoftBlushBadge
                ) {
                    Text(
                        text = msg,
                        color = if (isOk) PaidGreenText else SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptImageFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text("Save as ${fmt.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandMaroon,
                            selectedLabelColor = CrispWhite
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Electricity Billing Receipt Preview",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WhiteSecondaryPillButton(
                    text = "Save ${selectedFormat.name}",
                    onClick = {
                        ReceiptHelper.saveToGallery(context, bitmap, bill, selectedFormat)
                            .onSuccess {
                                feedbackBanner = true to "Receipt saved to Pictures/WattWiseReceipts as ${selectedFormat.name}."
                            }
                            .onFailure {
                                feedbackBanner = false to (it.message ?: "Failed to save receipt image.")
                            }
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Download
                )

                MaroonPrimaryPillButton(
                    text = "Share",
                    onClick = {
                        ReceiptHelper.createShareUri(context, bitmap, bill, selectedFormat)
                            .onSuccess { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = selectedFormat.mimeType
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Electricity Receipt"))
                            }
                            .onFailure {
                                feedbackBanner = false to (it.message ?: "Unable to share receipt.")
                            }
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Share
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
