package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAX_EMPLOYEES_PER_STORE = 10
const val HOLIDAY_MULTIPLIER = 1.5
const val OWNER_ADMIN_EMAIL = "the.real.guitar420@gmail.com"
val STORE_IDS = listOf("store_1", "store_2", "store_3")

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    ADMIN,
    EMPLOYEE,
    UNREGISTERED,
}

enum class PayFrequency(
    val wireValue: String,
    val label: String,
    val shortLabel: String,
    val periodWeeks: Int,
) {
    WEEKLY("WEEKLY", "Weekly", "Weekly", 1),
    BIWEEKLY("BIWEEKLY", "Biweekly (every 2 weeks)", "Biweekly", 2);

    companion object {
        fun fromWire(raw: String?): PayFrequency =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: WEEKLY
    }
}

data class ResolvedSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val emailVerified: Boolean,
    val role: UserRole,
    val employeeRecord: Employee? = null,
)

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val locationNote: String = "",
    val slotIndex: Int = 0,
    val maxEmployees: Int = MAX_EMPLOYEES_PER_STORE,
    val ownerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val fullName: String = "",
    val employeeEmail: String = "",
    val jobTitle: String = "",
    val hourlyRate: Double = 0.0,
    val payFrequency: String = PayFrequency.WEEKLY.wireValue,
    val active: Boolean = true,
    val linkedUid: String = "",
    val ownerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val paySchedule: PayFrequency get() = PayFrequency.fromWire(payFrequency)
}

@Keep
@IgnoreExtraProperties
data class TimeEntry(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val employeeEmail: String = "",
    val weekStart: String = "",
    val workDate: String = "",
    val regularHours: Double = 0.0,
    val holidayHours: Double = 0.0,
    val hourlyRate: Double = 0.0,
    val regularPay: Double = 0.0,
    val holidayPay: Double = 0.0,
    val totalPay: Double = 0.0,
    val isDayOff: Boolean = false,
    val notes: String = "",
    val enteredByUid: String = "",
    val enteredByRole: String = "EMPLOYEE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val totalHours: Double get() = regularHours + holidayHours
}

data class EmployeeWeeklySummary(
    val employeeId: String,
    val employeeName: String,
    val employeeEmail: String,
    val storeId: String,
    val storeName: String,
    val hourlyRate: Double,
    val payFrequency: PayFrequency,
    val regularHours: Double,
    val holidayHours: Double,
    val regularPay: Double,
    val holidayPay: Double,
    val totalPay: Double,
    val shiftCount: Int,
    val offDays: Int = 0,
) {
    val totalHours: Double get() = regularHours + holidayHours
}

data class StoreWeeklySummary(
    val storeId: String,
    val storeName: String,
    val slotIndex: Int,
    val employeeCount: Int,
    val regularHours: Double,
    val holidayHours: Double,
    val regularPay: Double,
    val holidayPay: Double,
    val totalPay: Double,
    val shiftCount: Int,
    val offDays: Int = 0,
) {
    val totalHours: Double get() = regularHours + holidayHours
}
