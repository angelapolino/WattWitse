package com.wattwise.app.domain.usecase

import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.SharedAllocationMethod
import java.math.BigDecimal
import java.math.RoundingMode

data class BillCalculationInput(
    val previousReadingKwh: Double,
    val currentReadingKwh: Double,
    val isMeterRollover: Boolean = false,
    val meterRolloverMaxKwh: Double = 0.0,
    val ratePerKwh: BigDecimal,
    val additionalCharges: BigDecimal,
    val discounts: BigDecimal,
    val billingArrangement: BillingArrangement,
    val sharedAllocationMethod: SharedAllocationMethod = SharedAllocationMethod.EQUAL,
    val sharedRoomsCount: Int = 1,
    val roomOccupantCount: Int = 1,
    val totalSharedOccupantCount: Int = 1,
    val customAllocationPercentage: Double = 100.0
)

data class BillCalculationResult(
    val totalMeterConsumptionKwh: BigDecimal,
    val billedConsumptionKwh: BigDecimal,
    val allocationDescription: String,
    val appliedRatePerKwh: BigDecimal,
    val baseElectricityCost: BigDecimal,
    val additionalCharges: BigDecimal,
    val discounts: BigDecimal,
    val finalBillAmount: BigDecimal
)

class CalculateBillUseCase {
    fun execute(input: BillCalculationInput): Result<BillCalculationResult> {
        if (input.ratePerKwh < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Electricity rate cannot be negative."))
        }
        if (input.additionalCharges < BigDecimal.ZERO || input.discounts < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Charges and discounts cannot be negative."))
        }

        val prev = BigDecimal.valueOf(input.previousReadingKwh)
        val curr = BigDecimal.valueOf(input.currentReadingKwh)

        val rawMeterConsumption = if (input.isMeterRollover && curr < prev) {
            if (input.meterRolloverMaxKwh <= input.previousReadingKwh) {
                return Result.failure(IllegalArgumentException("Meter rollover maximum must exceed previous reading."))
            }
            BigDecimal.valueOf(input.meterRolloverMaxKwh).subtract(prev).add(curr)
        } else {
            if (curr < prev) {
                return Result.failure(
                    IllegalArgumentException("Current reading (${curr.toPlainString()} kWh) cannot be lower than previous reading (${prev.toPlainString()} kWh).")
                )
            }
            curr.subtract(prev)
        }.setScale(2, RoundingMode.HALF_UP)

        val (billedKwh, allocationDesc) = when (input.billingArrangement) {
            BillingArrangement.DIRECT -> {
                rawMeterConsumption to "100% Direct Room Meter (${rawMeterConsumption.toPlainString()} kWh)"
            }
            BillingArrangement.SHARED -> {
                when (input.sharedAllocationMethod) {
                    SharedAllocationMethod.EQUAL -> {
                        val count = input.sharedRoomsCount.coerceAtLeast(1)
                        val share = rawMeterConsumption.divide(BigDecimal.valueOf(count.toLong()), 2, RoundingMode.HALF_UP)
                        share to "Shared Equal Split (1 of $count rooms = ${share.toPlainString()} kWh of ${rawMeterConsumption.toPlainString()} kWh)"
                    }
                    SharedAllocationMethod.BY_TENANTS -> {
                        val total = input.totalSharedOccupantCount.coerceAtLeast(1)
                        val occ = input.roomOccupantCount.coerceAtLeast(0)
                        val ratio = BigDecimal.valueOf(occ.toLong()).divide(BigDecimal.valueOf(total.toLong()), 4, RoundingMode.HALF_UP)
                        val share = rawMeterConsumption.multiply(ratio).setScale(2, RoundingMode.HALF_UP)
                        share to "Shared by Occupants ($occ/$total tenants = ${share.toPlainString()} kWh of ${rawMeterConsumption.toPlainString()} kWh)"
                    }
                    SharedAllocationMethod.CUSTOM_PERCENTAGE -> {
                        val pct = BigDecimal.valueOf(input.customAllocationPercentage.coerceIn(0.0, 100.0))
                        val share = rawMeterConsumption.multiply(pct)
                            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
                        share to "Shared Custom (${pct.stripTrailingZeros().toPlainString()}% = ${share.toPlainString()} kWh of ${rawMeterConsumption.toPlainString()} kWh)"
                    }
                }
            }
        }

        val rate = input.ratePerKwh.setScale(2, RoundingMode.HALF_UP)
        val baseCost = billedKwh.multiply(rate).setScale(2, RoundingMode.HALF_UP)
        val charges = input.additionalCharges.setScale(2, RoundingMode.HALF_UP)
        val discount = input.discounts.setScale(2, RoundingMode.HALF_UP)

        val computedTotal = baseCost.add(charges).subtract(discount)
        val finalBill = if (computedTotal < BigDecimal.ZERO) BigDecimal.ZERO.setScale(2) else computedTotal.setScale(2, RoundingMode.HALF_UP)

        return Result.success(
            BillCalculationResult(
                totalMeterConsumptionKwh = rawMeterConsumption,
                billedConsumptionKwh = billedKwh,
                allocationDescription = allocationDesc,
                appliedRatePerKwh = rate,
                baseElectricityCost = baseCost,
                additionalCharges = charges,
                discounts = discount,
                finalBillAmount = finalBill
            )
        )
    }

    companion object {
        fun formatPeso(amount: BigDecimal, symbol: String = "₱"): String {
            return "$symbol%,.2f".format(amount.setScale(2, RoundingMode.HALF_UP))
        }

        fun formatPeso(amountString: String, symbol: String = "₱"): String {
            val bd = amountString.toBigDecimalOrNull() ?: BigDecimal.ZERO
            return formatPeso(bd, symbol)
        }
    }
}
