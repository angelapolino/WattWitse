package com.wattwise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.ui.components.BillStatusBadge
import com.wattwise.app.ui.components.MaroonPrimaryPillButton
import com.wattwise.app.ui.components.PillBadge
import com.wattwise.app.ui.components.WattWiseCard
import com.wattwise.app.ui.components.WattWiseDashboardHeader
import com.wattwise.app.ui.components.WhiteSecondaryPillButton
import com.wattwise.app.ui.theme.BrandMaroon
import com.wattwise.app.ui.theme.CharcoalInk
import com.wattwise.app.ui.theme.MutedTaupe
import com.wattwise.app.ui.theme.NestedChipBg
import com.wattwise.app.ui.theme.SoftBlushBadge
import com.wattwise.app.ui.theme.SoftBlushText
import com.wattwise.app.ui.theme.SoftStone
import com.wattwise.app.ui.theme.SoftStoneAlt
import com.wattwise.app.ui.theme.WarmAlabaster
import com.wattwise.app.viewmodel.DashboardStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    ownerName: String,
    boardingHouseName: String,
    stats: DashboardStats,
    recentBills: List<BillEntity>,
    onOpenRooms: () -> Unit,
    onOpenTenants: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualEntry: () -> Unit,
    onScanMeter: () -> Unit,
    onOpenRates: () -> Unit,
    onOpenBillDetails: (Long) -> Unit,
    onOpenAllBills: () -> Unit
) {
    val currentMonthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseDashboardHeader(
            ownerGreeting = ownerName.ifBlank { "Owner" },
            onOpenRooms = onOpenRooms,
            onOpenSettings = onOpenSettings
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Summary Card matching Reference Image 2
            WattWiseCard(containerColor = SoftStone, cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentMonthLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MutedTaupe
                    )
                    PillBadge(
                        text = if (stats.outstandingUnpaidBalances > java.math.BigDecimal.ZERO) "UNPAID BALANCE" else "BILLING SUMMARY",
                        bgColor = SoftBlushBadge,
                        textColor = SoftBlushText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = CalculateBillUseCase.formatPeso(stats.totalGeneratedBills),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CharcoalInk
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Scan or enter electricity meter readings to automatically calculate room consumption and generate tenant bills.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTaupe
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Nested Rate Chip matching Reference Image 2
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(NestedChipBg)
                        .clickable(onClick = onOpenRates)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            text = "Configured Rate",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = MutedTaupe
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "₱${stats.activeRatePerKwh}/kWh",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CharcoalInk
                        )
                    }
                }
            }

            // Dual Action Row: Manual Entry & Scan Meter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WhiteSecondaryPillButton(
                    text = "Manual Entry",
                    onClick = onManualEntry,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Edit
                )
                MaroonPrimaryPillButton(
                    text = "Scan Meter",
                    onClick = onScanMeter,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.CameraAlt
                )
            }

            // Info Banner Card matching Reference Image 2
            WattWiseCard(containerColor = SoftStoneAlt, cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = BrandMaroon,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "All bills are calculated locally using your configured ₱/kWh rate and saved room readings—fully functional even offline.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = MutedTaupe
                    )
                }
            }

            // Boarding House Tenants Quick Access Card matching Reference Image 2
            WattWiseCard(
                containerColor = SoftStoneAlt,
                cornerRadius = 18.dp,
                onClick = onOpenTenants
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apartment,
                            contentDescription = null,
                            tint = BrandMaroon,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = boardingHouseName.ifBlank { "Boarding House Tenants" },
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalInk
                            )
                            Text(
                                text = "${stats.totalRooms} active room(s) • ${stats.totalTenants} tenant(s)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = MutedTaupe
                            )
                        }
                    }
                    Text(
                        text = "Manage ->",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = BrandMaroon
                    )
                }
            }

            // Complete Boarding House Metrics Grid (Requirements Section 3)
            Text(
                text = "Boarding House Overview",
                style = MaterialTheme.typography.titleMedium,
                color = CharcoalInk,
                modifier = Modifier.padding(top = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    label = "Rooms",
                    value = "${stats.occupiedRooms}/${stats.totalRooms}",
                    sub = "${stats.availableRooms} available",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenRooms
                )
                MiniStatCard(
                    label = "Tenants",
                    value = "${stats.totalTenants}",
                    sub = "Active",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTenants
                )
                MiniStatCard(
                    label = "Total kWh",
                    value = "${"%.1f".format(stats.totalConsumptionKwh)}",
                    sub = "Recorded",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAllBills
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    label = "Collected",
                    value = CalculateBillUseCase.formatPeso(stats.totalCollectedPayments),
                    sub = "Total paid",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAllBills
                )
                MiniStatCard(
                    label = "Outstanding",
                    value = CalculateBillUseCase.formatPeso(stats.outstandingUnpaidBalances),
                    sub = "Unpaid balance",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAllBills
                )
            }

            if (recentBills.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Bills",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                    Text(
                        text = "View All ->",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandMaroon,
                        modifier = Modifier.clickable(onClick = onOpenAllBills)
                    )
                }

                recentBills.take(3).forEach { bill ->
                    WattWiseCard(
                        containerColor = SoftStone,
                        cornerRadius = 18.dp,
                        onClick = { onOpenBillDetails(bill.billId) }
                    ) {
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
                                    text = "${bill.billingPeriod} • ${"%.2f".format(bill.billedConsumptionKwh)} kWh",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MutedTaupe
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CalculateBillUseCase.formatPeso(bill.totalBillAmount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CharcoalInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                BillStatusBadge(status = bill.status)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    WattWiseCard(
        modifier = modifier,
        containerColor = SoftStone,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = MutedTaupe
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = CharcoalInk,
            maxLines = 1
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = MutedTaupe,
            maxLines = 1
        )
    }
}
