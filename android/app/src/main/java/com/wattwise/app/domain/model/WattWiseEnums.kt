package com.wattwise.app.domain.model

enum class OccupancyStatus(val label: String) {
    OCCUPIED("Occupied"),
    AVAILABLE("Available"),
    MAINTENANCE("Maintenance")
}

enum class MeterType(val label: String) {
    DIGITAL("Digital Meter"),
    ANALOG("Analog Meter")
}

enum class BillingArrangement(val label: String) {
    DIRECT("Direct Room Meter"),
    SHARED("Shared Meter Allocation")
}

enum class SharedAllocationMethod(val label: String) {
    EQUAL("Equal Split"),
    BY_TENANTS("By Occupant Count"),
    CUSTOM_PERCENTAGE("Custom Percentage")
}

enum class CaptureMethod(val label: String) {
    OCR("Camera OCR"),
    MANUAL("Manual Entry")
}

enum class BillStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIALLY_PAID("Partially Paid"),
    PAID("Paid")
}

enum class TenantAccountStatus(val label: String) {
    ACTIVE("Active"),
    MOVED_OUT("Moved Out")
}

enum class ChatRole {
    USER,
    ASSISTANT
}
