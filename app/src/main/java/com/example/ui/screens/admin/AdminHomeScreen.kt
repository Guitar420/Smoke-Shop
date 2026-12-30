package com.example.ui.screens.admin

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CsvExporter
import com.example.data.Employee
import com.example.data.PayrollMath
import com.example.data.Store
import com.example.data.TimeEntry
import com.example.data.UiState
import com.example.ai.PayrollContextBuilder
import com.example.ui.components.ExportCsvDialog
import com.example.ui.components.PayrollAiSheet
import com.example.ui.components.ShiftEditorSheet
import com.example.viewmodel.AdminViewModel

private enum class AdminDestination(val label: String) {
    OVERVIEW("Overview"),
    STORES("Stores"),
    REPORTS("Reports"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    viewModel: AdminViewModel,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val weekStart by viewModel.selectedWeekStart.collectAsStateWithLifecycle()
    val storeFilter by viewModel.selectedStoreFilter.collectAsStateWithLifecycle()
    val payFreqFilter by viewModel.payFrequencyFilter.collectAsStateWithLifecycle()
    val reportPeriodWeeks by viewModel.reportPeriodWeeks.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AdminDestination.OVERVIEW) }
    var activeStoreTabId by remember { mutableStateOf("store_1") }

    // Modal states
    var storeToRename by remember { mutableStateOf<Store?>(null) }
    var showAddEmployeeForStore by remember { mutableStateOf<String?>(null) }
    var employeeToEdit by remember { mutableStateOf<Employee?>(null) }
    var showPickEmployeeForShift by remember { mutableStateOf(false) }
    var shiftTargetEmployee by remember { mutableStateOf<Employee?>(null) }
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val currentSnapshot = (uiState as? UiState.Success)?.data

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    title = {
                        Column {
                            Text("ShiftLedger", style = MaterialTheme.typography.titleLarge)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Admin · ${viewModel.adminEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentSnapshot != null) {
                            IconButton(
                                onClick = { showAiSheet = true },
                                modifier = Modifier.testTag("admin_topbar_ai_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "Payroll AI assistant",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pendingCsvExport = viewModel.buildCsvForCurrentView(currentSnapshot)
                                },
                                modifier = Modifier.testTag("admin_topbar_export_csv"),
                            ) {
                                Icon(
                                    Icons.Rounded.FileDownload,
                                    contentDescription = "Export CSV",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("admin_sign_out_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        AdminDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = when (dest) {
                                            AdminDestination.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                            AdminDestination.STORES -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
                                            AdminDestination.REPORTS -> if (selected) Icons.Rounded.Assessment else Icons.Outlined.Assessment
                                        },
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("admin_nav_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentSnapshot != null) {
                    FloatingActionButton(
                        onClick = {
                            if (currentTab == AdminDestination.STORES) {
                                showAddEmployeeForStore = activeStoreTabId
                            } else {
                                showPickEmployeeForShift = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("admin_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (currentTab == AdminDestination.STORES) "Add Employee" else "Log Hours",
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.size(12.dp))
                        AdminDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = when (dest) {
                                            AdminDestination.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                            AdminDestination.STORES -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
                                            AdminDestination.REPORTS -> if (selected) Icons.Rounded.Assessment else Icons.Outlined.Assessment
                                        },
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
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
                            when (currentTab) {
                                AdminDestination.OVERVIEW -> AdminOverviewTab(
                                    snapshot = snap,
                                    weekStartIso = weekStart,
                                    onPrevWeek = { viewModel.selectWeekDelta(-1) },
                                    onNextWeek = { viewModel.selectWeekDelta(1) },
                                    onJumpCurrentWeek = { viewModel.jumpToCurrentWeek() },
                                    onOpenStore = { storeId ->
                                        activeStoreTabId = storeId
                                        currentTab = AdminDestination.STORES
                                    },
                                    onRenameStore = { storeToRename = it },
                                    onExportCsv = {
                                        pendingCsvExport = viewModel.buildCsvForCurrentView(snap)
                                    },
                                    onQuickLogShift = { showPickEmployeeForShift = true },
                                )

                                AdminDestination.STORES -> AdminStoresTab(
                                    snapshot = snap,
                                    selectedStoreId = activeStoreTabId,
                                    onSelectStore = { activeStoreTabId = it },
                                    onRenameStore = { storeToRename = it },
                                    onAddEmployee = { showAddEmployeeForStore = it },
                                    onEditEmployee = { employeeToEdit = it },
                                    onLogHoursForEmployee = { shiftTargetEmployee = it },
                                )

                                AdminDestination.REPORTS -> AdminReportsTab(
                                    snapshot = snap,
                                    weekStartIso = weekStart,
                                    storeFilterId = storeFilter,
                                    payFrequencyFilter = payFreqFilter,
                                    reportPeriodWeeks = reportPeriodWeeks,
                                    onStoreFilterChange = { viewModel.setStoreFilter(it) },
                                    onPayFrequencyFilterChange = { viewModel.setPayFrequencyFilter(it) },
                                    onReportPeriodWeeksChange = { viewModel.setReportPeriodWeeks(it) },
                                    onPrevWeek = { viewModel.selectWeekDelta(-reportPeriodWeeks) },
                                    onNextWeek = { viewModel.selectWeekDelta(reportPeriodWeeks) },
                                    onJumpCurrentWeek = { viewModel.jumpToCurrentWeek() },
                                    onExportCsv = {
                                        pendingCsvExport = viewModel.buildCsvForCurrentView(snap)
                                    },
                                    onEditEntry = { shiftToEdit = it },
                                    onDeleteEntry = { viewModel.deleteTimeEntry(it) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Dialogs & Bottom Sheets ---
        val renameTarget = storeToRename
        if (renameTarget != null) {
            RenameStoreDialog(
                store = renameTarget,
                isBusy = isBusy,
                onDismiss = { storeToRename = null },
                onSave = { name, code, loc ->
                    viewModel.saveStore(renameTarget.id, name, code, loc) { ok ->
                        if (ok) storeToRename = null
                    }
                },
            )
        }

        val addForStore = showAddEmployeeForStore
        if (addForStore != null && currentSnapshot != null) {
            EmployeeEditorSheet(
                stores = currentSnapshot.stores,
                employees = currentSnapshot.employees,
                initialStoreId = addForStore,
                isBusy = isBusy,
                onDismiss = { showAddEmployeeForStore = null },
                onSave = { storeId, storeName, fullName, email, title, rate, payFrequency, _ ->
                    viewModel.addEmployee(storeId, storeName, fullName, email, title, rate, payFrequency) { ok ->
                        if (ok) showAddEmployeeForStore = null
                    }
                },
            )
        }

        val editEmp = employeeToEdit
        if (editEmp != null && currentSnapshot != null) {
            EmployeeEditorSheet(
                stores = currentSnapshot.stores,
                employees = currentSnapshot.employees,
                initialStoreId = editEmp.storeId,
                existing = editEmp,
                isBusy = isBusy,
                onDismiss = { employeeToEdit = null },
                onSave = { storeId, storeName, fullName, email, title, rate, payFrequency, active ->
                    viewModel.updateEmployee(editEmp, storeId, storeName, fullName, email, title, rate, payFrequency, active) { ok ->
                        if (ok) employeeToEdit = null
                    }
                },
                onDelete = { emp ->
                    viewModel.deleteEmployee(emp)
                    employeeToEdit = null
                },
            )
        }

        if (showPickEmployeeForShift && currentSnapshot != null) {
            PickEmployeeSheet(
                employees = currentSnapshot.employees.filter { it.active },
                onDismiss = { showPickEmployeeForShift = false },
                onPick = { emp ->
                    showPickEmployeeForShift = false
                    shiftTargetEmployee = emp
                },
                onAddEmployeeFirst = {
                    currentTab = AdminDestination.STORES
                    showAddEmployeeForStore = activeStoreTabId
                },
            )
        }

        val targetEmp = shiftTargetEmployee
        if (targetEmp != null) {
            ShiftEditorSheet(
                title = "Log Shift Hours",
                employeeName = targetEmp.fullName,
                storeName = targetEmp.storeName,
                baseHourlyRate = targetEmp.hourlyRate,
                weekStartIso = weekStart,
                allowRateOverride = true,
                isBusy = isBusy,
                onDismiss = { shiftTargetEmployee = null },
                onSave = { date, reg, hol, notes, overrideRate, isDayOff ->
                    viewModel.addTimeEntry(targetEmp, date, reg, hol, notes, overrideRate, isDayOff) { ok ->
                        if (ok) shiftTargetEmployee = null
                    }
                },
            )
        }

        val editShift = shiftToEdit
        if (editShift != null) {
            ShiftEditorSheet(
                title = "Edit Shift Hours",
                employeeName = editShift.employeeName,
                storeName = editShift.storeName,
                baseHourlyRate = editShift.hourlyRate,
                weekStartIso = PayrollMath.weekStartForDate(editShift.workDate),
                existingEntry = editShift,
                allowRateOverride = true,
                isBusy = isBusy,
                onDismiss = { shiftToEdit = null },
                onSave = { date, reg, hol, notes, overrideRate, isDayOff ->
                    viewModel.updateTimeEntry(editShift, date, reg, hol, notes, overrideRate, isDayOff) { ok ->
                        if (ok) shiftToEdit = null
                    }
                },
            )
        }

        val csvPayload = pendingCsvExport
        if (csvPayload != null) {
            ExportCsvDialog(
                title = if (reportPeriodWeeks >= 2) "Export Biweekly CSV" else "Export Weekly CSV",
                subtitle = "Includes pay schedule, summary totals, and detailed shifts for ${PayrollMath.formatPeriodRange(weekStart, reportPeriodWeeks)}. Straight time, no taxes.",
                onDismiss = { pendingCsvExport = null },
                onSaveToDevice = {
                    saveCsvLauncher.launch(csvPayload.first)
                },
                onShareCsv = {
                    CsvExporter.createShareIntent(
                        context = context,
                        fileName = csvPayload.first,
                        csvContent = csvPayload.second,
                        subject = "ShiftLedger Payroll Report (${PayrollMath.formatPeriodRange(weekStart, reportPeriodWeeks)})",
                    ).onSuccess { intent ->
                        context.startActivity(Intent.createChooser(intent, "Share Payroll CSV"))
                    }.onFailure {
                        viewModel.postMessage("Could not prepare CSV share file.")
                    }
                    pendingCsvExport = null
                },
            )
        }
        if (showAiSheet && currentSnapshot != null) {
            PayrollAiSheet(
                title = "Payroll Assistant",
                subtitle = "Powered by Gemini · Current view snapshot",
                contextSummary = PayrollContextBuilder.buildAdminContext(
                    snapshot = currentSnapshot,
                    weekStartIso = weekStart,
                    periodWeeks = reportPeriodWeeks,
                    storeFilterId = storeFilter,
                ),
                quickPrompts = listOf(
                    "Summarize this period's payroll",
                    "Compare my 3 stores",
                    "Show holiday & schedule breakdown",
                    "When is payday?",
                ),
                onDismiss = { showAiSheet = false },
            )
        }
    }
}
