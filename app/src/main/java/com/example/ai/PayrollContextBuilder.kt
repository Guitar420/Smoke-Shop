package com.example.ai

import com.example.data.Employee
import com.example.data.PayrollMath
import com.example.viewmodel.AdminDashboardSnapshot
import com.example.viewmodel.EmployeePortalSnapshot

object PayrollContextBuilder {

    fun buildAdminContext(
        snapshot: AdminDashboardSnapshot,
        weekStartIso: String,
        periodWeeks: Int,
        storeFilterId: String?,
    ): String = buildString {
        val periodLabel = PayrollMath.formatPeriodRange(weekStartIso, periodWeeks)
        val paydayLabel = PayrollMath.formatPayday(weekStartIso, periodWeeks)
        val filterName = storeFilterId?.let { id ->
            snapshot.stores.firstOrNull { it.id == id }?.name
        } ?: "All 3 Stores"

        appendLine("Role: Administrator")
        appendLine("Period (Fri–Thu): $periodLabel ($periodWeeks week${if (periodWeeks == 1) "" else "s"})")
        appendLine("Payday: $paydayLabel")
        appendLine("Active Store Filter: $filterName")
        appendLine("Total Employees Configured: ${snapshot.employees.size}")
        appendLine("Filtered Gross Pay (straight time, no taxes): ${PayrollMath.formatCurrency(snapshot.grandTotalPay)}")
        appendLine("Filtered Regular Hours: ${PayrollMath.formatHours(snapshot.totalRegularHours)}h (${PayrollMath.formatCurrency(snapshot.totalRegularPay)})")
        appendLine("Filtered Holiday 1.5x Hours: ${PayrollMath.formatHours(snapshot.totalHolidayHours)}h (${PayrollMath.formatCurrency(snapshot.totalHolidayPay)})")
        appendLine()

        appendLine("Stores (current 1-week Fri–Thu summary):")
        snapshot.storeSummaries.forEach { s ->
            appendLine(
                "- ${s.storeName}: ${s.employeeCount} staff, ${PayrollMath.formatHours(s.regularHours)}h reg, " +
                    "${PayrollMath.formatHours(s.holidayHours)}h hol (1.5x), total ${PayrollMath.formatCurrency(s.totalPay)}"
            )
        }

        if (snapshot.employeeSummaries.isNotEmpty()) {
            appendLine()
            appendLine("Employee Breakdown (filtered period):")
            snapshot.employeeSummaries.forEach { e ->
                appendLine(
                    "- ${e.employeeName} (${e.storeName}, ${e.payFrequency.shortLabel}, " +
                        "${PayrollMath.formatCurrency(e.hourlyRate)}/hr): " +
                        "${PayrollMath.formatHours(e.regularHours)}h reg, " +
                        "${PayrollMath.formatHours(e.holidayHours)}h hol (1.5x), " +
                        "total ${PayrollMath.formatCurrency(e.totalPay)} across ${e.shiftCount} shift(s)" +
                        if (e.offDays > 0) ", ${e.offDays} off day(s)" else ""
                )
            }
        } else {
            appendLine()
            appendLine("Employee Breakdown: No shifts logged for the selected filter and period.")
        }
    }

    fun buildEmployeeContext(
        employee: Employee,
        snapshot: EmployeePortalSnapshot,
        weekStartIso: String,
    ): String = buildString {
        val periodWeeks = employee.paySchedule.periodWeeks
        val periodLabel = PayrollMath.formatPeriodRange(weekStartIso, periodWeeks)
        val paydayLabel = PayrollMath.formatPayday(weekStartIso, periodWeeks)

        appendLine("Role: Employee (own records only)")
        appendLine("Name: ${employee.fullName}")
        appendLine("Store: ${employee.storeName}")
        appendLine("Pay Schedule: ${employee.paySchedule.shortLabel} (${periodWeeks * 7} days)")
        appendLine("Hourly Rate: ${PayrollMath.formatCurrency(employee.hourlyRate)}/hr (1.5x holiday rate: ${PayrollMath.formatCurrency(employee.hourlyRate * 1.5)}/hr)")
        appendLine("Selected Period (Fri–Thu): $periodLabel")
        appendLine("Payday: $paydayLabel")
        appendLine("Period Regular Hours: ${PayrollMath.formatHours(snapshot.weekRegularHours)}h (${PayrollMath.formatCurrency(snapshot.weekRegularPay)})")
        appendLine("Period Holiday 1.5x Hours: ${PayrollMath.formatHours(snapshot.weekHolidayHours)}h (${PayrollMath.formatCurrency(snapshot.weekHolidayPay)})")
        appendLine("Period Gross Pay (no taxes): ${PayrollMath.formatCurrency(snapshot.weekTotalPay)}")
        appendLine("All-Time Gross Pay: ${PayrollMath.formatCurrency(snapshot.allTimeTotalPay)}")

        if (snapshot.weekEntries.isNotEmpty()) {
            appendLine()
            appendLine("Logged Shifts in Period:")
            snapshot.weekEntries.forEach { entry ->
                if (entry.isDayOff) {
                    appendLine(
                        "- ${entry.workDate}: OFF DAY (0h, $0.00)" +
                            if (entry.notes.isNotBlank()) " (${entry.notes})" else ""
                    )
                } else {
                    val holTag = PayrollMath.holidayNameForDate(entry.workDate)?.let { " [$it 1.5x]" } ?: ""
                    appendLine(
                        "- ${entry.workDate}$holTag: ${PayrollMath.formatHours(entry.regularHours)}h reg, " +
                            "${PayrollMath.formatHours(entry.holidayHours)}h hol, " +
                            "pay ${PayrollMath.formatCurrency(entry.totalPay)}" +
                            if (entry.notes.isNotBlank()) " (${entry.notes})" else ""
                    )
                }
            }
        } else {
            appendLine()
            appendLine("Logged Shifts in Period: None yet.")
        }
    }
}
