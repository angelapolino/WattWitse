package com.wattwise.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattwise.app.data.local.entity.AppSettingsEntity
import com.wattwise.app.data.local.entity.BoardingHouseEntity
import com.wattwise.app.data.local.entity.ChatMessageEntity
import com.wattwise.app.data.local.entity.OwnerEntity
import com.wattwise.app.data.local.entity.RateHistoryEntity
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.ChatRole
import com.wattwise.app.domain.usecase.BillCalculationInput
import com.wattwise.app.domain.usecase.CalculateBillUseCase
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
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val STARTER_PROMPTS = listOf(
    "How is my electricity bill calculated?",
    "How can I reduce electricity consumption?",
    "Why is my electricity bill higher this month?",
    "What does kWh mean?",
    "Give me electricity-saving tips for my boarding house."
)

@Composable
fun WattWiseAssistantScreen(
    messages: List<ChatMessageEntity>,
    isLoading: Boolean,
    isOnline: Boolean,
    lastError: String?,
    onBack: (() -> Unit)? = null,
    onRefreshConnectivity: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        onRefreshConnectivity()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Conversation?") },
            text = { Text("This deletes saved messages from this WattWise Assistant conversation.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearChat()
                }) { Text("Clear", color = BrandMaroon) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "WattWise Assistant",
            subtitle = "Electricity & Boarding House AI Helper",
            onBack = onBack,
            actions = {
                if (messages.isNotEmpty()) {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Chat", tint = CharcoalInk)
                    }
                }
            }
        )

        if (!isOnline) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = SoftBlushBadge
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = SoftBlushText)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Offline: AI Assistant requires internet. Saved chat history and all billing features remain available.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = SoftBlushText
                        )
                    }
                    TextButton(onClick = onRefreshConnectivity) {
                        Text("Retry", color = BrandMaroon, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Starter Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            STARTER_PROMPTS.forEach { prompt ->
                Surface(
                    shape = CircleShape,
                    color = SoftStone,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.clickable(enabled = !isLoading) { onSendMessage(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = CharcoalInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    WattWiseCard(containerColor = SoftStone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandMaroon)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Ask WattWise Assistant", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ask about kWh formulas, unusually high consumption, meter readings, or affordable electricity-saving tips for your boarding house in English, Filipino, or Cebuano.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedTaupe
                        )
                    }
                }
            }

            items(messages, key = { it.messageId }) { msg ->
                val isUser = msg.role == ChatRole.USER
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = when {
                            msg.isError -> SoftBlushBadge
                            isUser -> BrandMaroon
                            else -> SoftStone
                        },
                        border = if (isUser) null else BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                                color = when {
                                    msg.isError -> SoftBlushText
                                    isUser -> CrispWhite
                                    else -> CharcoalInk
                                }
                            )
                            if (msg.isError) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = onRetry,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BrandMaroon, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retry", color = BrandMaroon)
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = BrandMaroon, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text("WattWise Assistant is thinking...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (lastError != null && messages.none { it.isError }) {
            Text(
                text = lastError,
                color = SoftBlushText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Surface(color = CrispWhite, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask about electricity or bills...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (inputText.isNotBlank() && !isLoading) BrandMaroon else HairlineBorder)
                        .clickable(enabled = inputText.isNotBlank() && !isLoading) {
                            val text = inputText
                            inputText = ""
                            onSendMessage(text)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = CrispWhite)
                }
            }
        }
    }
}

@Composable
fun ElectricityRateSettingsScreen(
    settings: AppSettingsEntity,
    rateHistory: List<RateHistoryEntity>,
    onBack: (() -> Unit)? = null,
    onSaveRates: (
        ratePerKwh: String,
        defaultCharges: String,
        defaultDiscounts: String,
        note: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit
) {
    var rateInput by remember(settings.currentRatePerKwh) { mutableStateOf(settings.currentRatePerKwh) }
    var chargesInput by remember(settings.defaultAdditionalCharges) { mutableStateOf(settings.defaultAdditionalCharges) }
    var discountsInput by remember(settings.defaultDiscounts) { mutableStateOf(settings.defaultDiscounts) }
    var noteInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Interactive Local Bill Estimator
    var calcPrev by remember { mutableStateOf("1250") }
    var calcCurr by remember { mutableStateOf("1380") }
    val calcEngine = remember { CalculateBillUseCase() }
    val previewCalc = remember(calcPrev, calcCurr, rateInput, chargesInput, discountsInput) {
        val p = calcPrev.toDoubleOrNull()
        val c = calcCurr.toDoubleOrNull()
        val r = rateInput.toBigDecimalOrNull()
        if (p != null && c != null && r != null) {
            calcEngine.execute(
                BillCalculationInput(
                    previousReadingKwh = p,
                    currentReadingKwh = c,
                    ratePerKwh = r,
                    additionalCharges = chargesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    discounts = discountsInput.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    billingArrangement = BillingArrangement.DIRECT
                )
            ).getOrNull()
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Rate Settings & Calculator",
            subtitle = "Active Rate: ₱${settings.currentRatePerKwh}/kWh",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            feedback?.let { (ok, msg) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (ok) PaidGreenBg else SoftBlushBadge
                ) {
                    Text(
                        text = msg,
                        color = if (ok) PaidGreenText else SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Configure Electricity Rate (₱)", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Changing the rate applies only to future bills. Previously generated bills keep their saved historical rate.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = MutedTaupe
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = rateInput,
                    onValueChange = { rateInput = it },
                    label = { Text("Electricity Rate per kWh (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = chargesInput,
                    onValueChange = { chargesInput = it },
                    label = { Text("Default Additional Charges (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = discountsInput,
                    onValueChange = { discountsInput = it },
                    label = { Text("Default Discounts (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Change Note (e.g., Utility Tariff Update)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                MaroonPrimaryPillButton(
                    text = "Save Rate Configuration",
                    onClick = {
                        onSaveRates(rateInput, chargesInput, discountsInput, noteInput) { ok, msg ->
                            feedback = ok to msg
                            if (ok) noteInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Quick kWh Bill Estimator", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = calcPrev,
                        onValueChange = { calcPrev = it },
                        label = { Text("Previous kWh") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calcCurr,
                        onValueChange = { calcCurr = it },
                        label = { Text("Current kWh") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (previewCalc != null) {
                    BreakdownRow("Estimated Consumption", "${previewCalc.billedConsumptionKwh.toPlainString()} kWh")
                    BreakdownRow("Base Electricity Cost", CalculateBillUseCase.formatPeso(previewCalc.baseElectricityCost))
                    BreakdownRow("Estimated Final Bill", CalculateBillUseCase.formatPeso(previewCalc.finalBillAmount))
                } else {
                    Text("Enter valid readings where current >= previous.", style = MaterialTheme.typography.bodyMedium, color = SoftBlushText)
                }
            }

            if (rateHistory.isNotEmpty()) {
                Text("Previous Rate Configurations", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                val fmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
                rateHistory.forEach { entry ->
                    WattWiseCard(containerColor = SoftStone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("₱${entry.ratePerKwh}/kWh", fontWeight = FontWeight.Bold, color = CharcoalInk)
                            Text(fmt.format(Date(entry.changedAt)), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (entry.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(entry.note, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    owner: OwnerEntity?,
    house: BoardingHouseEntity?,
    onBack: () -> Unit,
    onOpenRates: () -> Unit,
    onUpdateProfile: (fullName: String, houseName: String, address: String, contact: String, onDone: (String) -> Unit) -> Unit,
    onLogout: () -> Unit
) {
    var fullName by remember(owner) { mutableStateOf(owner?.fullName ?: "") }
    var houseName by remember(house) { mutableStateOf(house?.name ?: "") }
    var address by remember(house) { mutableStateOf(house?.address ?: "") }
    var contact by remember(house) { mutableStateOf(house?.contactNumber ?: "") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "General Settings",
            subtitle = "Boarding house & account preferences",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            statusMsg?.let { msg ->
                Surface(shape = RoundedCornerShape(16.dp), color = PaidGreenBg) {
                    Text(msg, color = PaidGreenText, modifier = Modifier.padding(14.dp))
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Owner & Boarding House Details", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Owner Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = houseName,
                    onValueChange = { houseName = it },
                    label = { Text("Boarding House Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Contact Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                MaroonPrimaryPillButton(
                    text = "Save Profile Changes",
                    onClick = {
                        onUpdateProfile(fullName, houseName, address, contact) { msg ->
                            statusMsg = msg
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WattWiseCard(containerColor = SoftStone, onClick = onOpenRates) {
                Text("Electricity Rate Settings", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Text("Configure ₱/kWh rate, default charges, and discounts.", style = MaterialTheme.typography.bodyMedium)
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Offline-First Local Storage", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "All rooms, tenants, meter readings, bills, payments, receipts, and chat logs are stored locally in Room Database and work without internet connectivity.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            WhiteSecondaryPillButton(
                text = "Lock / Sign Out",
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Logout
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
