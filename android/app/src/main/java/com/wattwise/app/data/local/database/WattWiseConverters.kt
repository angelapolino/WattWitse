package com.wattwise.app.data.local.database

import androidx.room.TypeConverter
import com.wattwise.app.domain.model.BillStatus
import com.wattwise.app.domain.model.BillingArrangement
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.ChatRole
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.model.OccupancyStatus
import com.wattwise.app.domain.model.SharedAllocationMethod
import com.wattwise.app.domain.model.TenantAccountStatus

class WattWiseConverters {
    @TypeConverter fun fromOccupancy(v: OccupancyStatus): String = v.name
    @TypeConverter fun toOccupancy(v: String): OccupancyStatus = OccupancyStatus.valueOf(v)

    @TypeConverter fun fromMeterType(v: MeterType): String = v.name
    @TypeConverter fun toMeterType(v: String): MeterType = MeterType.valueOf(v)

    @TypeConverter fun fromBillingArrangement(v: BillingArrangement): String = v.name
    @TypeConverter fun toBillingArrangement(v: String): BillingArrangement = BillingArrangement.valueOf(v)

    @TypeConverter fun fromSharedMethod(v: SharedAllocationMethod): String = v.name
    @TypeConverter fun toSharedMethod(v: String): SharedAllocationMethod = SharedAllocationMethod.valueOf(v)

    @TypeConverter fun fromCaptureMethod(v: CaptureMethod): String = v.name
    @TypeConverter fun toCaptureMethod(v: String): CaptureMethod = CaptureMethod.valueOf(v)

    @TypeConverter fun fromBillStatus(v: BillStatus): String = v.name
    @TypeConverter fun toBillStatus(v: String): BillStatus = BillStatus.valueOf(v)

    @TypeConverter fun fromTenantStatus(v: TenantAccountStatus): String = v.name
    @TypeConverter fun toTenantStatus(v: String): TenantAccountStatus = TenantAccountStatus.valueOf(v)

    @TypeConverter fun fromChatRole(v: ChatRole): String = v.name
    @TypeConverter fun toChatRole(v: String): ChatRole = ChatRole.valueOf(v)
}
