package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CsvExporter
import com.example.data.HOLIDAY_MULTIPLIER
import com.example.data.PayFrequency
import com.example.data.PayrollMath
import com.example.data.TimeEntry
import com.example.data.UiState
import com.example.ai.PayrollContextBuilder
import com.example.ui.components.DayOffBadge
import com.example.ui.components.ExportCsvDialog
import com.example.ui.components.HolidayBadge
import com.example.ui.components.PayScheduleBadge
import com.example.ui.components.PayrollAiSheet
import com.example.ui.components.ShiftEditorSheet
import com.example.ui.components.WeekSelectorBar
import com.example.ui.theme.ForestPine
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HolidayAmberBright
import com.example.ui.theme.MintBright
import com.example.ui.theme.TabularLabelStyle
import com.example.ui.theme.TabularMoneyStyle
import com.example.viewmodel.EmployeeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeHomeScreen(
    viewModel: EmployeeViewModel,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.portalState.collectAsStateWithLifecycle()
    val weekStart by viewModel.selectedWeekStart.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLogShift by remember { mutableStateOf(false) }
    var shiftToEdit by remember { mutableStateOf<TimeEntry?>(null) }
    var pendingCsvExport by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val payload = pendingCsvExport
        if (uri != null && payload != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    CsvExporter.writeToStream(stream, payload.second)
                        .onSuccess { viewModel.postMessage("Saved ${payload.first}") }
                        .onFailure { viewModel.postMessage("Could not save CSV file.") }
                }
            } catch (_: Exception) {
                viewModel.postMessage("Could not open destination file.")
            }
        }
        pendingCsvExport = null
    }

    LaunchedEffect(message) {
        val m = message
        if (m != null) {
            snackbarHostState.showSnackbar(m)
            viewModel.clearMessage()
        }
    }

    val currentSnapshot = (uiState as? UiState.Success)?.data
    val currentEmployee = currentSnapshot?.employee

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = currentEmployee?.fullName?.ifBlank { "My Earnings" } ?: "My Earnings",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = currentEmployee?.storeName?.let { "Employee · $it" } ?: viewModel.verifiedEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (currentSnapshot != null && currentEmployee != null) {
                        IconButton(
                            onClick = { showAiSheet = true },
                            modifier = Modifier.testTag("employee_ai_button"),
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Earnings AI assistant",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = {
                                pendingCsvExport = viewModel.buildPersonalCsv(currentEmployee, currentSnapshot)
                            },
                            modifier = Modifier.testTag("employee_export_csv_button"),
                        ) {
                            Icon(
                                Icons.Rounded.FileDownload,
                                contentDescription = "Export my earnings CSV",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("employee_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                    }
                },
            )
        },
        floatingActionButton = {
            if (currentEmployee != null) {
                FloatingActionButton(
                    onClick = { showLogShift = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("employee_log_hours_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Log hours worked")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (val state = uiState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val snap = state.data
                    val emp = snap.employee
                    if (emp == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Your employee profile is inactive. Please contact your store administrator.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            val periodWeeks = emp.paySchedule.periodWeeks
                            item {
                                WeekSelectorBar(
                                    weekStartIso = weekStart,
                                    onPrevWeek = { viewModel.selectWeekDelta(-periodWeeks) },
                                    onNextWeek = { viewModel.selectWeekDelta(periodWeeks) },
                                    onJumpCurrentWeek = { viewModel.jumpToCurrentWeek() },
                                    periodWeeks = periodWeeks,
                                )
                            }

                            // Personal Earnings Hero Card
                            item {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = ForestTeal,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Brush.linearGradient(listOf(ForestTeal, ForestPine)))
                                            .padding(20.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Text(
                                                            text = if (emp.paySchedule == PayFrequency.BIWEEKLY) {
                                                                "MY BIWEEKLY EARNINGS"
                                                            } else {
                                                                "MY WEEKLY EARNINGS"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MintBright,
                                                            letterSpacing = 0.8.sp,
                                                        )
                                                        PayScheduleBadge(frequency = emp.paySchedule)
                                                    }
                                                    Text(
                                                        text = PayrollMath.formatCurrency(snap.weekTotalPay),
                                                        style = TabularMoneyStyle.copy(fontSize = 36.sp),
                                                        color = Color.White,
                                                    )
                                                    Text(
                                                        text = "Payday ${PayrollMath.formatPayday(weekStart, periodWeeks)} · Straight time · No taxes",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.78f),
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White.copy(alpha = 0.14f),
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        horizontalAlignment = Alignment.End,
                                                    ) {
                                                        Text(
                                                            text = "${PayrollMath.formatCurrency(emp.hourlyRate)}/hr",
                                                            style = TabularLabelStyle.copy(fontSize = 13.sp),
                                                            color = Color.White,
                                                        )
                                                        Text(
                                                            text = "1.5× ${PayrollMath.formatCurrency(emp.hourlyRate * HOLIDAY_MULTIPLIER)}",
                                                            style = TabularLabelStyle.copy(fontSize = 11.sp),
                                                            color = Color(0xFFFEF3C7),
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color.White.copy(alpha = 0.12f),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = "Regular (${PayrollMath.formatHours(snap.weekRegularHours)}h)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White.copy(alpha = 0.8f),
                                                        )
                                                        Text(
                                                            text = PayrollMath.formatCurrency(snap.weekRegularPay),
                                                            style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = HolidayAmberBright.copy(alpha = 0.22f),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = "Holiday 1.5× (${PayrollMath.formatHours(snap.weekHolidayHours)}h)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFFFEF3C7),
                                                        )
                                                        Text(
                                                            text = PayrollMath.formatCurrency(snap.weekHolidayPay),
                                                            style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                                            color = Color(0xFFFEF3C7),
                                                        )
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { showLogShift = true },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MintBright,
                                                    contentColor = Color(0xFF062425),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("employee_log_hours_cta"),
                                            ) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Log Hours Worked")
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "All-time straight-time earnings",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = PayrollMath.formatCurrency(snap.allTimeTotalPay),
                                            style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            item {
                                Text("My Logged Shifts", style = MaterialTheme.typography.titleMedium)
                            }

                            if (snap.weekEntries.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                            }
                                            Text(
                                                text = if (emp.paySchedule == PayFrequency.BIWEEKLY) {
                                                    "No shifts logged this pay period"
                                                } else {
                                                    "No shifts logged this week"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = "Tap \"Log Hours Worked\" above. 1.5× applies automatically on Thanksgiving, Christmas Eve & Christmas Day.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(snap.weekEntries, key = { it.id }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(
                                                        text = PayrollMath.formatShiftDate(entry.workDate),
                                                        style = MaterialTheme.typography.titleSmall,
                                                    )
                                                    when {
                                                        entry.isDayOff -> DayOffBadge()
                                                        entry.holidayHours > 0.0 -> HolidayBadge()
                                                    }
                                                }
                                                Text(
                                                    text = if (entry.isDayOff) {
                                                        "Off day · 0h"
                                                    } else {
                                                        "${PayrollMath.formatHours(entry.regularHours)}h regular" +
                                                            if (entry.holidayHours > 0.0) " + ${PayrollMath.formatHours(entry.holidayHours)}h holiday (1.5×)" else ""
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (entry.notes.isNotBlank()) {
                                                    Text(
                                                        text = entry.notes,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (entry.isDayOff) "Off" else PayrollMath.formatCurrency(entry.totalPay),
                                                style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                                color = if (entry.isDayOff) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                            )
                                            IconButton(onClick = { shiftToEdit = entry }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit shift", modifier = Modifier.size(19.dp))
                                            }
                                            IconButton(onClick = { viewModel.deleteShift(entry.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete shift",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showLogShift && currentEmployee != null) {
            ShiftEditorSheet(
                title = "Log My Hours",
                employeeName = currentEmployee.fullName,
                storeName = currentEmployee.storeName,
                baseHourlyRate = currentEmployee.hourlyRate,
                weekStartIso = weekStart,
                periodWeeks = currentEmployee.paySchedule.periodWeeks,
                allowRateOverride = false,
                isBusy = isBusy,
                onDismiss = { showLogShift = false },
                onSave = { date, reg, hol, notes, _, isDayOff ->
                    viewModel.logShift(currentEmployee, date, reg, hol, notes, isDayOff) { ok ->
                        if (ok) showLogShift = false
                    }
                },
            )
        }

        val editShift = shiftToEdit
        if (editShift != null && currentEmployee != null) {
            ShiftEditorSheet(
                title = "Edit My Shift",
                employeeName = editShift.employeeName,
                storeName = editShift.storeName,
                baseHourlyRate = editShift.hourlyRate,
                weekStartIso = PayrollMath.weekStartForDate(editShift.workDate),
                existingEntry = editShift,
                allowRateOverride = false,
                isBusy = isBusy,
                onDismiss = { shiftToEdit = null },
                onSave = { date, reg, hol, notes, _, isDayOff ->
                    viewModel.updateShift(editShift, date, reg, hol, notes, isDayOff) { ok ->
                        if (ok) shiftToEdit = null
                    }
                },
            )
        }

        val csvPayload = pendingCsvExport
        if (csvPayload != null) {
            val pWeeks = currentEmployee?.paySchedule?.periodWeeks ?: 1
            val periodLabel = PayrollMath.formatPeriodRange(weekStart, pWeeks)
            ExportCsvDialog(
                title = "Export My Earnings",
                subtitle = "Download or share your straight-time and 1.5× holiday shifts for $periodLabel.",
                onDismiss = { pendingCsvExport = null },
                onSaveToDevice = { saveCsvLauncher.launch(csvPayload.first) },
                onShareCsv = {
                    CsvExporter.createShareIntent(
                        context = context,
                        fileName = csvPayload.first,
                        csvContent = csvPayload.second,
                        subject = "My Earnings Statement ($periodLabel)",
                    ).onSuccess { intent ->
                        context.startActivity(Intent.createChooser(intent, "Share Earnings CSV"))
                    }.onFailure {
                        viewModel.postMessage("Could not prepare CSV share file.")
                    }
                    pendingCsvExport = null
                },
            )
        }
        if (showAiSheet && currentSnapshot != null && currentEmployee != null) {
            PayrollAiSheet(
                title = "Earnings Assistant",
                subtitle = "Powered by Gemini · Your shifts only",
                contextSummary = PayrollContextBuilder.buildEmployeeContext(
                    employee = currentEmployee,
                    snapshot = currentSnapshot,
                    weekStartIso = weekStart,
                ),
                quickPrompts = listOf(
                    "Break down my earnings",
                    "Which days earn 1.5× holiday pay?",
                    "When is my next payday?",
                ),
                onDismiss = { showAiSheet = false },
            )
        }
    }
}
