package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CsvExporter
import com.example.data.Employee
import com.example.data.PayrollMath
import com.example.data.PayrollRepository
import com.example.data.TimeEntry
import com.example.data.UiState
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EmployeePortalSnapshot(
    val employee: Employee?,
    val allEntries: List<TimeEntry>,
    val weekEntries: List<TimeEntry>,
    val weekRegularHours: Double,
    val weekHolidayHours: Double,
    val weekRegularPay: Double,
    val weekHolidayPay: Double,
    val weekTotalPay: Double,
    val allTimeTotalPay: Double,
)

class EmployeeViewModel(
    private val repository: PayrollRepository,
    val currentUserId: String,
    val verifiedEmail: String,
    initialEmployee: Employee?,
) : ViewModel() {

    private val _selectedWeekStart = MutableStateFlow(PayrollMath.currentWeekStartIso())
    val selectedWeekStart: StateFlow<String> = _selectedWeekStart.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val portalState: StateFlow<UiState<EmployeePortalSnapshot>> = combine(
        repository.observeOwnEmployee(verifiedEmail),
        repository.observeOwnTimeEntries(verifiedEmail),
        _selectedWeekStart,
    ) { employee, entries, weekStart ->
        val effectiveEmp = employee ?: initialEmployee
        val periodWeeks = effectiveEmp?.paySchedule?.periodWeeks ?: 1
        val activeWeeks = PayrollMath.weekStartsInPeriod(weekStart, periodWeeks)
        val periodEntries = entries.filter { PayrollMath.weekStartForDate(it.workDate) in activeWeeks }
        val regH = PayrollMath.round2(periodEntries.sumOf { it.regularHours })
        val holH = PayrollMath.round2(periodEntries.sumOf { it.holidayHours })
        val regP = PayrollMath.round2(periodEntries.sumOf { it.regularPay })
        val holP = PayrollMath.round2(periodEntries.sumOf { it.holidayPay })
        val allTime = PayrollMath.round2(entries.sumOf { it.totalPay })

        UiState.Success(
            EmployeePortalSnapshot(
                employee = effectiveEmp,
                allEntries = entries,
                weekEntries = periodEntries,
                weekRegularHours = regH,
                weekHolidayHours = holH,
                weekRegularPay = regP,
                weekHolidayPay = holP,
                weekTotalPay = PayrollMath.round2(regP + holP),
                allTimeTotalPay = allTime,
            )
        ) as UiState<EmployeePortalSnapshot>
    }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val rootError = fsError ?: error
            Log.w(TAG, "Employee portal observation failed", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your earnings."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    fun selectWeekDelta(deltaWeeks: Int) {
        _selectedWeekStart.value = PayrollMath.shiftWeek(_selectedWeekStart.value, deltaWeeks)
    }

    fun jumpToCurrentWeek() {
        _selectedWeekStart.value = PayrollMath.currentWeekStartIso()
    }

    fun clearMessage() {
        _message.value = null
    }

    fun postMessage(msg: String) {
        _message.value = msg
    }

    fun logShift(
        employee: Employee,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        isDayOff: Boolean = false,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addTimeEntry(
                employee = employee,
                workDate = workDate,
                regularHours = regularHours,
                holidayHours = holidayHours,
                notes = notes,
                enteredByRole = UserRole.EMPLOYEE,
                overrideRate = null,
                isDayOff = isDayOff,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = if (isDayOff) {
                        "Off day marked for ${PayrollMath.formatShortDate(workDate)}."
                    } else {
                        "Hours logged for ${PayrollMath.formatShortDate(workDate)}."
                    }
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not save your shift."
                    onComplete(false)
                }
        }
    }

    fun updateShift(
        existing: TimeEntry,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        isDayOff: Boolean = false,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTimeEntry(
                existing = existing,
                workDate = workDate,
                regularHours = regularHours,
                holidayHours = holidayHours,
                notes = notes,
                isAdmin = false,
                overrideRate = null,
                isDayOff = isDayOff,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = if (isDayOff) "Off day updated." else "Shift updated."
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not update your shift."
                    onComplete(false)
                }
        }
    }

    fun deleteShift(entryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTimeEntry(entryId)
            _isBusy.value = false
            result
                .onSuccess { _message.value = "Shift removed." }
                .onFailure { _message.value = it.message ?: "Could not remove shift." }
        }
    }

    fun buildPersonalCsv(employee: Employee, snapshot: EmployeePortalSnapshot): Pair<String, String> {
        val week = _selectedWeekStart.value
        val fileName = CsvExporter.defaultFileName("earnings_${employee.fullName}", week)
        val csv = CsvExporter.buildEmployeeCsv(
            employee = employee,
            weekStartIso = week,
            entries = snapshot.weekEntries,
            periodWeeks = employee.paySchedule.periodWeeks,
        )
        return fileName to csv
    }

    private companion object {
        const val TAG = "EmployeeViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
