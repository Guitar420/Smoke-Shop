package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.round

object PayrollMath {

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private val shortDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val fullDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)

    private val monthDayYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, yyyy", Locale.US)

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    fun computeRegularPay(regularHours: Double, hourlyRate: Double): Double =
        round2(regularHours * hourlyRate)

    fun computeHolidayPay(holidayHours: Double, hourlyRate: Double): Double =
        round2(holidayHours * hourlyRate * HOLIDAY_MULTIPLIER)

    fun computeTotalPay(regularHours: Double, holidayHours: Double, hourlyRate: Double): Triple<Double, Double, Double> {
        val reg = computeRegularPay(regularHours, hourlyRate)
        val hol = computeHolidayPay(holidayHours, hourlyRate)
        return Triple(reg, hol, round2(reg + hol))
    }

    fun formatCurrency(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(Locale.US)
        return nf.format(round2(amount))
    }

    fun formatHours(hours: Double): String {
        val r = round2(hours)
        return if (r % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", r)
        } else if ((r * 10.0) % 1.0 == 0.0) {
            String.format(Locale.US, "%.1f", r)
        } else {
            String.format(Locale.US, "%.2f", r)
        }
    }

    fun todayIso(): String = isoFormat.format(Date())

    /**
     * Returns the Friday (YYYY-MM-DD) starting the Fri–Thu pay week containing [dateIso].
     */
    fun weekStartForDate(dateIso: String): String {
        val date = try {
            isoFormat.parse(dateIso) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val cal = Calendar.getInstance(Locale.US).apply {
            firstDayOfWeek = Calendar.FRIDAY
            time = date
        }
        val diffFromFriday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.FRIDAY -> 0
            Calendar.SATURDAY -> -1
            Calendar.SUNDAY -> -2
            Calendar.MONDAY -> -3
            Calendar.TUESDAY -> -4
            Calendar.WEDNESDAY -> -5
            Calendar.THURSDAY -> -6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_MONTH, diffFromFriday)
        return isoFormat.format(cal.time)
    }

    fun currentWeekStartIso(): String = weekStartForDate(todayIso())

    /**
     * Returns the Friday payday (the day right after the period's final Thursday).
     */
    fun paydayForPeriod(startWeekIso: String, weeks: Int): String {
        val start = try {
            isoFormat.parse(startWeekIso) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val cal = Calendar.getInstance(Locale.US).apply {
            time = start
            add(Calendar.DAY_OF_MONTH, weeks.coerceAtLeast(1) * 7)
        }
        return isoFormat.format(cal.time)
    }

    fun formatPayday(startWeekIso: String, weeks: Int): String {
        val iso = paydayForPeriod(startWeekIso, weeks)
        val date = try {
            isoFormat.parse(iso) ?: return iso
        } catch (_: Exception) {
            return iso
        }
        return SimpleDateFormat("EEE, MMM d", Locale.US).format(date)
    }

    /**
     * Returns the company holiday name for [dateIso] if it qualifies for 1.5x holiday pay.
     * Eligible holidays: Thanksgiving Day (4th Thursday of November), Christmas Eve (Dec 24), Christmas Day (Dec 25).
     */
    fun holidayNameForDate(dateIso: String): String? {
        val date = try {
            isoFormat.parse(dateIso) ?: return null
        } catch (_: Exception) {
            return null
        }
        val cal = Calendar.getInstance(Locale.US).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0-indexed
        val day = cal.get(Calendar.DAY_OF_MONTH)

        if (month == Calendar.DECEMBER && day == 24) return "Christmas Eve"
        if (month == Calendar.DECEMBER && day == 25) return "Christmas Day"
        if (month == Calendar.NOVEMBER && day == thanksgivingDayOfNovember(year)) return "Thanksgiving"
        return null
    }

    fun isCompanyHoliday(dateIso: String): Boolean = holidayNameForDate(dateIso) != null

    /**
     * Computes the day-of-month (22..28) for the 4th Thursday in November for [year].
     */
    private fun thanksgivingDayOfNovember(year: Int): Int {
        val cal = Calendar.getInstance(Locale.US).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val offsetToFirstThursday = (Calendar.THURSDAY - firstDayOfWeek + 7) % 7
        return 1 + offsetToFirstThursday + 21
    }

    fun shiftWeek(weekStartIso: String, deltaWeeks: Int): String {
        val date = try {
            isoFormat.parse(weekStartIso) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val cal = Calendar.getInstance(Locale.US).apply {
            time = date
            add(Calendar.DAY_OF_MONTH, deltaWeeks * 7)
        }
        return isoFormat.format(cal.time)
    }

    fun formatWeekRange(weekStartIso: String): String =
        formatPeriodRange(weekStartIso, weeks = 1)

    fun formatPeriodRange(startWeekIso: String, weeks: Int): String {
        val start = try {
            isoFormat.parse(startWeekIso) ?: return startWeekIso
        } catch (_: Exception) {
            return startWeekIso
        }
        val totalDays = (weeks.coerceAtLeast(1) * 7) - 1
        val cal = Calendar.getInstance(Locale.US).apply {
            time = start
            add(Calendar.DAY_OF_MONTH, totalDays)
        }
        val end = cal.time
        return "${shortDateFormat.format(start)} – ${monthDayYearFormat.format(end)}"
    }

    fun weekStartsInPeriod(startWeekIso: String, weeks: Int): Set<String> =
        (0 until weeks.coerceAtLeast(1)).map { offset -> shiftWeek(startWeekIso, offset) }.toSet()

    fun formatShiftDate(dateIso: String): String {
        val date = try {
            isoFormat.parse(dateIso) ?: return dateIso
        } catch (_: Exception) {
            return dateIso
        }
        return fullDateFormat.format(date)
    }

    fun formatShortDate(dateIso: String): String {
        val date = try {
            isoFormat.parse(dateIso) ?: return dateIso
        } catch (_: Exception) {
            return dateIso
        }
        return shortDateFormat.format(date)
    }

    fun isValidIsoDate(dateIso: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateIso)) return false
        return try {
            isoFormat.parse(dateIso) != null
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Generates the 7 or 14 ISO dates (starting Friday) for the given [weekStartIso].
     */
    fun daysInWeek(weekStartIso: String, periodWeeks: Int = 1): List<String> {
        val start = try {
            isoFormat.parse(weekStartIso) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        val cal = Calendar.getInstance(Locale.US).apply { time = start }
        val totalDays = (periodWeeks.coerceAtLeast(1) * 7)
        return (0 until totalDays).map {
            val iso = isoFormat.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            iso
        }
    }

    fun dayChipLabel(dateIso: String): Pair<String, String> {
        val date = try {
            isoFormat.parse(dateIso) ?: return "Day" to ""
        } catch (_: Exception) {
            return "Day" to ""
        }
        val dayName = SimpleDateFormat("EEE", Locale.US).format(date)
        val dayNum = SimpleDateFormat("d", Locale.US).format(date)
        return dayName to dayNum
    }

    fun buildEmployeeSummaries(
        entries: List<TimeEntry>,
        employeesById: Map<String, Employee>,
    ): List<EmployeeWeeklySummary> {
        return entries
            .groupBy { it.employeeId }
            .map { (empId, empEntries) ->
                val sample = empEntries.first()
                val emp = employeesById[empId]
                val regH = round2(empEntries.sumOf { it.regularHours })
                val holH = round2(empEntries.sumOf { it.holidayHours })
                val regP = round2(empEntries.sumOf { it.regularPay })
                val holP = round2(empEntries.sumOf { it.holidayPay })
                EmployeeWeeklySummary(
                    employeeId = empId,
                    employeeName = emp?.fullName?.ifBlank { sample.employeeName } ?: sample.employeeName,
                    employeeEmail = emp?.employeeEmail?.ifBlank { sample.employeeEmail } ?: sample.employeeEmail,
                    storeId = emp?.storeId?.ifBlank { sample.storeId } ?: sample.storeId,
                    storeName = emp?.storeName?.ifBlank { sample.storeName } ?: sample.storeName,
                    hourlyRate = emp?.hourlyRate ?: sample.hourlyRate,
                    payFrequency = emp?.paySchedule ?: PayFrequency.WEEKLY,
                    regularHours = regH,
                    holidayHours = holH,
                    regularPay = regP,
                    holidayPay = holP,
                    totalPay = round2(regP + holP),
                    shiftCount = empEntries.count { !it.isDayOff },
                    offDays = empEntries.count { it.isDayOff },
                )
            }
            .sortedByDescending { it.totalPay }
    }

    fun buildStoreSummaries(
        stores: List<Store>,
        employees: List<Employee>,
        entries: List<TimeEntry>,
    ): List<StoreWeeklySummary> {
        return stores.sortedBy { it.slotIndex }.map { store ->
            val storeEntries = entries.filter { it.storeId == store.id }
            val empCount = employees.count { it.storeId == store.id }
            val regH = round2(storeEntries.sumOf { it.regularHours })
            val holH = round2(storeEntries.sumOf { it.holidayHours })
            val regP = round2(storeEntries.sumOf { it.regularPay })
            val holP = round2(storeEntries.sumOf { it.holidayPay })
            StoreWeeklySummary(
                storeId = store.id,
                storeName = store.name,
                slotIndex = store.slotIndex,
                employeeCount = empCount,
                regularHours = regH,
                holidayHours = holH,
                regularPay = regP,
                holidayPay = holP,
                totalPay = round2(regP + holP),
                shiftCount = storeEntries.count { !it.isDayOff },
                offDays = storeEntries.count { it.isDayOff },
            )
        }
    }
}
