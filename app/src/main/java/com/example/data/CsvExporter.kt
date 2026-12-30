package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream
import java.util.Locale

object CsvExporter {

    /**
     * Escapes a CSV cell using RFC-4180 quoting and prevents spreadsheet formula injection.
     */
    private fun csvCell(raw: String): String {
        val neutralized = if (
            raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
        ) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun money(value: Double): String =
        String.format(Locale.US, "%.2f", PayrollMath.round2(value))

    private fun hours(value: Double): String =
        String.format(Locale.US, "%.2f", PayrollMath.round2(value))

    fun buildWeeklySummaryCsv(
        weekStartIso: String,
        summaries: List<EmployeeWeeklySummary>,
        entries: List<TimeEntry>,
        periodWeeks: Int = 1,
    ): String {
        val sb = StringBuilder()
        val periodLabel = PayrollMath.formatPeriodRange(weekStartIso, periodWeeks)
        val reportHeading = if (periodWeeks >= 2) {
            "ShiftLedger Biweekly Payroll Report (Straight Time - No Taxes)"
        } else {
            "ShiftLedger Weekly Payroll Report (Straight Time - No Taxes)"
        }

        sb.appendLine(reportHeading)
        sb.appendLine("Pay Period (Fri–Thu),${csvCell(periodLabel)}")
        sb.appendLine("Payday,${csvCell(PayrollMath.formatPayday(weekStartIso, periodWeeks))}")
        sb.appendLine("Holiday Multiplier,1.5x (Thanksgiving, Christmas Eve, Christmas Day only)")
        sb.appendLine()

        // Summary table
        sb.appendLine("SUMMARY BY EMPLOYEE")
        sb.appendLine(
            listOf(
                "Store",
                "Employee Name",
                "Email",
                "Pay Schedule",
                "Base Rate ($/hr)",
                "Holiday Rate 1.5x ($/hr)",
                "Regular Hours",
                "Holiday Hours (1.5x)",
                "Total Hours",
                "Regular Pay ($)",
                "Holiday Pay ($)",
                "Gross Straight-Time Pay ($)",
                "Shifts",
                "Off Days",
            ).joinToString(",") { csvCell(it) }
        )

        summaries.forEach { s ->
            sb.appendLine(
                listOf(
                    csvCell(s.storeName),
                    csvCell(s.employeeName),
                    csvCell(s.employeeEmail),
                    csvCell(s.payFrequency.shortLabel),
                    money(s.hourlyRate),
                    money(s.hourlyRate * HOLIDAY_MULTIPLIER),
                    hours(s.regularHours),
                    hours(s.holidayHours),
                    hours(s.totalHours),
                    money(s.regularPay),
                    money(s.holidayPay),
                    money(s.totalPay),
                    s.shiftCount.toString(),
                    s.offDays.toString(),
                ).joinToString(",")
            )
        }

        val totalRegH = summaries.sumOf { it.regularHours }
        val totalHolH = summaries.sumOf { it.holidayHours }
        val totalRegP = summaries.sumOf { it.regularPay }
        val totalHolP = summaries.sumOf { it.holidayPay }
        val totalShifts = summaries.sumOf { it.shiftCount }
        val totalOffDays = summaries.sumOf { it.offDays }
        val grandTotal = PayrollMath.round2(totalRegP + totalHolP)

        sb.appendLine(
            listOf(
                csvCell("ALL TOTALS"),
                csvCell(""),
                csvCell(""),
                csvCell(""),
                "",
                "",
                hours(totalRegH),
                hours(totalHolH),
                hours(totalRegH + totalHolH),
                money(totalRegP),
                money(totalHolP),
                money(grandTotal),
                totalShifts.toString(),
                totalOffDays.toString(),
            ).joinToString(",")
        )

        sb.appendLine()
        sb.appendLine("DETAILED SHIFT ENTRIES")
        sb.appendLine(
            listOf(
                "Date",
                "Store",
                "Employee Name",
                "Email",
                "Base Rate ($/hr)",
                "Regular Hours",
                "Holiday Hours (1.5x)",
                "Regular Pay ($)",
                "Holiday Pay ($)",
                "Total Pay ($)",
                "Entered By",
                "Status",
                "Notes",
            ).joinToString(",") { csvCell(it) }
        )

        entries.sortedWith(compareBy({ it.storeName }, { it.employeeName }, { it.workDate })).forEach { e ->
            val status = when {
                e.isDayOff -> "Off Day"
                e.holidayHours > 0.0 -> "Holiday (1.5x)"
                else -> "Worked"
            }
            sb.appendLine(
                listOf(
                    csvCell(e.workDate),
                    csvCell(e.storeName),
                    csvCell(e.employeeName),
                    csvCell(e.employeeEmail),
                    money(e.hourlyRate),
                    hours(e.regularHours),
                    hours(e.holidayHours),
                    money(e.regularPay),
                    money(e.holidayPay),
                    money(e.totalPay),
                    csvCell(e.enteredByRole),
                    csvCell(status),
                    csvCell(e.notes),
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    fun buildEmployeeCsv(
        employee: Employee,
        weekStartIso: String,
        entries: List<TimeEntry>,
        periodWeeks: Int = employee.paySchedule.periodWeeks,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ShiftLedger Employee Earnings Statement (Straight Time - No Taxes)")
        sb.appendLine("Employee,${csvCell(employee.fullName)}")
        sb.appendLine("Store,${csvCell(employee.storeName)}")
        sb.appendLine("Pay Schedule,${csvCell(employee.paySchedule.shortLabel)}")
        sb.appendLine("Pay Period (Fri–Thu),${csvCell(PayrollMath.formatPeriodRange(weekStartIso, periodWeeks))}")
        sb.appendLine("Payday,${csvCell(PayrollMath.formatPayday(weekStartIso, periodWeeks))}")
        sb.appendLine("Holiday Multiplier,1.5x (Thanksgiving, Christmas Eve, Christmas Day only)")
        sb.appendLine("Base Hourly Rate,${money(employee.hourlyRate)}")
        sb.appendLine("Holiday Rate (1.5x),${money(employee.hourlyRate * HOLIDAY_MULTIPLIER)}")
        sb.appendLine()
        sb.appendLine(
            listOf(
                "Date",
                "Regular Hours",
                "Holiday Hours (1.5x)",
                "Regular Pay ($)",
                "Holiday Pay ($)",
                "Total Pay ($)",
                "Status",
                "Notes",
            ).joinToString(",") { csvCell(it) }
        )
        entries.sortedBy { it.workDate }.forEach { e ->
            val status = when {
                e.isDayOff -> "Off Day"
                e.holidayHours > 0.0 -> "Holiday (1.5x)"
                else -> "Worked"
            }
            sb.appendLine(
                listOf(
                    csvCell(e.workDate),
                    hours(e.regularHours),
                    hours(e.holidayHours),
                    money(e.regularPay),
                    money(e.holidayPay),
                    money(e.totalPay),
                    csvCell(status),
                    csvCell(e.notes),
                ).joinToString(",")
            )
        }
        val regH = entries.sumOf { it.regularHours }
        val holH = entries.sumOf { it.holidayHours }
        val regP = entries.sumOf { it.regularPay }
        val holP = entries.sumOf { it.holidayPay }
        sb.appendLine(
            listOf(
                csvCell("TOTAL"),
                hours(regH),
                hours(holH),
                money(regP),
                money(holP),
                money(regP + holP),
                csvCell(""),
                csvCell(""),
            ).joinToString(",")
        )
        return sb.toString()
    }

    fun defaultFileName(prefix: String, weekStartIso: String): String {
        val safePrefix = prefix.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val safeWeek = weekStartIso.replace(Regex("[^0-9\\-]"), "")
        return "${safePrefix}_${safeWeek}.csv"
    }

    fun writeToStream(outputStream: OutputStream, csvContent: String): Result<Unit> = runCatching {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(csvContent)
            writer.flush()
        }
    }

    fun createShareIntent(
        context: Context,
        fileName: String,
        csvContent: String,
        subject: String,
    ): Result<Intent> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val file = File(exportDir, safeName)
        require(file.canonicalPath.startsWith(exportDir.canonicalPath + File.separator)) {
            "Invalid export file path."
        }
        file.writeText(csvContent, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
