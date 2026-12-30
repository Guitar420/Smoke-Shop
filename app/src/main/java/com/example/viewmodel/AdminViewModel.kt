package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CsvExporter
import com.example.data.Employee
import com.example.data.EmployeeWeeklySummary
import com.example.data.PayFrequency
import com.example.data.PayrollMath
import com.example.data.PayrollRepository
import com.example.data.Store
import com.example.data.StoreWeeklySummary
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardSnapshot(
    val stores: List<Store>,
    val employees: List<Employee>,
    val allEntries: List<TimeEntry>,
    val allWeekEntries: List<TimeEntry>,
    val weekEntries: List<TimeEntry>,
    val storeSummaries: List<StoreWeeklySummary>,
    val employeeSummaries: List<EmployeeWeeklySummary>,
    val totalRegularHours: Double,
    val totalHolidayHours: Double,
    val totalRegularPay: Double,
    val totalHolidayPay: Double,
    val grandTotalPay: Double,
)

class AdminViewModel(
    private val repository: PayrollRepository,
    val currentUserId: String,
    val adminEmail: String,
) : ViewModel() {

    private val _selectedWeekStart = MutableStateFlow(PayrollMath.currentWeekStartIso())
    val selectedWeekStart: StateFlow<String> = _selectedWeekStart.asStateFlow()

    private val _selectedStoreFilter = MutableStateFlow<String?>(null)
    val selectedStoreFilter: StateFlow<String?> = _selectedStoreFilter.asStateFlow()

    private val _payFrequencyFilter = MutableStateFlow<PayFrequency?>(null)
    val payFrequencyFilter: StateFlow<PayFrequency?> = _payFrequencyFilter.asStateFlow()

    private val _reportPeriodWeeks = MutableStateFlow(1)
    val reportPeriodWeeks: StateFlow<Int> = _reportPeriodWeeks.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val storesFlow = repository.observeStores()
        .catch { error -> unwrapAndThrowOrLog(error, "stores") }

    private val employeesFlow = repository.observeAllEmployees()
        .catch { error -> unwrapAndThrowOrLog(error, "employees") }

    private val entriesFlow = repository.observeAllTimeEntries()
        .catch { error -> unwrapAndThrowOrLog(error, "time_entries") }

    val dashboardState: StateFlow<UiState<AdminDashboardSnapshot>> = combine(
        storesFlow,
        employeesFlow,
        entriesFlow,
        _selectedWeekStart,
        combine(_selectedStoreFilter, _payFrequencyFilter, _reportPeriodWeeks) { sf, pf, pw ->
            Triple(sf, pf, pw)
        },
    ) { stores, employees, entries, weekStart, (storeFilter, payFilter, periodWeeks) ->
        val empById = employees.associateBy { it.id }
        val activeWeekStarts = PayrollMath.weekStartsInPeriod(weekStart, periodWeeks)
        val weekEntriesAll = entries.filter { PayrollMath.weekStartForDate(it.workDate) == weekStart }
        val periodEntriesAll = entries.filter { PayrollMath.weekStartForDate(it.workDate) in activeWeekStarts }

        val filteredReportEntries = periodEntriesAll.filter { entry ->
            val matchesStore = storeFilter == null || entry.storeId == storeFilter
            val empSchedule = empById[entry.employeeId]?.paySchedule ?: PayFrequency.WEEKLY
            val matchesSchedule = payFilter == null || empSchedule == payFilter
            matchesStore && matchesSchedule
        }

        val storeSummaries = PayrollMath.buildStoreSummaries(stores, employees, weekEntriesAll)
        val empSummaries = PayrollMath.buildEmployeeSummaries(filteredReportEntries, empById)

        val regH = PayrollMath.round2(filteredReportEntries.sumOf { it.regularHours })
        val holH = PayrollMath.round2(filteredReportEntries.sumOf { it.holidayHours })
        val regP = PayrollMath.round2(filteredReportEntries.sumOf { it.regularPay })
        val holP = PayrollMath.round2(filteredReportEntries.sumOf { it.holidayPay })

        UiState.Success(
            AdminDashboardSnapshot(
                stores = stores,
                employees = employees,
                allEntries = entries,
                allWeekEntries = weekEntriesAll,
                weekEntries = filteredReportEntries,
                storeSummaries = storeSummaries,
                employeeSummaries = empSummaries,
                totalRegularHours = regH,
                totalHolidayHours = holH,
                totalRegularPay = regP,
                totalHolidayPay = holP,
                grandTotalPay = PayrollMath.round2(regP + holP),
            )
        ) as UiState<AdminDashboardSnapshot>
    }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val rootError = fsError ?: error
            Log.w(TAG, "Admin dashboard observation failed", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load payroll data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun unwrapAndThrowOrLog(error: Throwable, label: String): Nothing {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error on $label", fsError ?: error)
        throw (fsError ?: error)
    }

    fun selectWeekDelta(deltaWeeks: Int) {
        _selectedWeekStart.value = PayrollMath.shiftWeek(_selectedWeekStart.value, deltaWeeks)
    }

    fun jumpToCurrentWeek() {
        _selectedWeekStart.value = PayrollMath.currentWeekStartIso()
    }

    fun setStoreFilter(storeId: String?) {
        _selectedStoreFilter.value = storeId
    }

    fun setPayFrequencyFilter(frequency: PayFrequency?) {
        _payFrequencyFilter.value = frequency
        if (frequency == PayFrequency.BIWEEKLY) {
            _reportPeriodWeeks.value = 2
        } else if (frequency == PayFrequency.WEEKLY) {
            _reportPeriodWeeks.value = 1
        }
    }

    fun setReportPeriodWeeks(weeks: Int) {
        _reportPeriodWeeks.value = if (weeks >= 2) 2 else 1
    }

    fun clearMessage() {
        _message.value = null
    }

    fun postMessage(msg: String) {
        _message.value = msg
    }

    fun ensureStoresInitialized() {
        viewModelScope.launch {
            repository.ensureDefaultStoresExist(currentUserId)
                .onFailure { _message.value = it.message ?: "Could not initialize stores." }
        }
    }

    fun saveStore(
        storeId: String,
        name: String,
        code: String,
        locationNote: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateStore(storeId, name, code, locationNote)
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = "Store \"$name\" updated."
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not update store."
                    onComplete(false)
                }
        }
    }

    fun addEmployee(
        storeId: String,
        storeName: String,
        fullName: String,
        email: String,
        jobTitle: String,
        hourlyRate: Double,
        payFrequency: PayFrequency,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addEmployee(
                storeId = storeId,
                storeName = storeName,
                fullName = fullName,
                employeeEmail = email,
                jobTitle = jobTitle,
                hourlyRate = hourlyRate,
                payFrequency = payFrequency,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = "$fullName (${payFrequency.shortLabel}) added with Google login $email."
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not add employee."
                    onComplete(false)
                }
        }
    }

    fun updateEmployee(
        existing: Employee,
        storeId: String,
        storeName: String,
        fullName: String,
        email: String,
        jobTitle: String,
        hourlyRate: Double,
        payFrequency: PayFrequency,
        active: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateEmployee(
                existing = existing,
                storeId = storeId,
                storeName = storeName,
                fullName = fullName,
                employeeEmail = email,
                jobTitle = jobTitle,
                hourlyRate = hourlyRate,
                payFrequency = payFrequency,
                active = active,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = "$fullName updated."
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not update employee."
                    onComplete(false)
                }
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteEmployee(employee.id)
            _isBusy.value = false
            result
                .onSuccess { _message.value = "${employee.fullName} removed." }
                .onFailure { _message.value = it.message ?: "Could not remove employee." }
        }
    }

    fun addTimeEntry(
        employee: Employee,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        overrideRate: Double?,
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
                enteredByRole = UserRole.ADMIN,
                overrideRate = overrideRate,
                isDayOff = isDayOff,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = if (isDayOff) {
                        "Off day marked for ${employee.fullName}."
                    } else {
                        "Shift logged for ${employee.fullName}."
                    }
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not log shift."
                    onComplete(false)
                }
        }
    }

    fun updateTimeEntry(
        existing: TimeEntry,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        overrideRate: Double?,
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
                isAdmin = true,
                overrideRate = overrideRate,
                isDayOff = isDayOff,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    _message.value = if (isDayOff) "Off day updated." else "Shift updated."
                    onComplete(true)
                }
                .onFailure {
                    _message.value = it.message ?: "Could not update shift."
                    onComplete(false)
                }
        }
    }

    fun deleteTimeEntry(entryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTimeEntry(entryId)
            _isBusy.value = false
            result
                .onSuccess { _message.value = "Shift deleted." }
                .onFailure { _message.value = it.message ?: "Could not delete shift." }
        }
    }

    fun buildCsvForCurrentView(snapshot: AdminDashboardSnapshot): Pair<String, String> {
        val week = _selectedWeekStart.value
        val periodWeeks = _reportPeriodWeeks.value
        val filterName = _selectedStoreFilter.value?.let { sid ->
            snapshot.stores.firstOrNull { it.id == sid }?.name ?: sid
        } ?: "all_stores"
        val scheduleSuffix = _payFrequencyFilter.value?.wireValue?.lowercase() ?: if (periodWeeks >= 2) "biweekly" else "weekly"
        val fileName = CsvExporter.defaultFileName("payroll_${filterName}_$scheduleSuffix", week)
        val csv = CsvExporter.buildWeeklySummaryCsv(
            weekStartIso = week,
            summaries = snapshot.employeeSummaries,
            entries = snapshot.weekEntries,
            periodWeeks = periodWeeks,
        )
        return fileName to csv
    }

    private companion object {
        const val TAG = "AdminViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
