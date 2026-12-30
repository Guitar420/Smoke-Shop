package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Employee
import com.example.data.EmployeeWeeklySummary
import com.example.data.HOLIDAY_MULTIPLIER
import com.example.data.MAX_EMPLOYEES_PER_STORE
import com.example.data.PayFrequency
import com.example.data.PayrollMath
import com.example.data.Store
import com.example.data.TimeEntry
import com.example.ui.components.DayOffBadge
import com.example.ui.components.HolidayBadge
import com.example.ui.components.MiniStatPill
import com.example.ui.components.PayScheduleBadge
import com.example.ui.components.StoreCodeBadge
import com.example.ui.components.WeekSelectorBar
import com.example.ui.theme.ForestPine
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HolidayAmberBright
import com.example.ui.theme.MintBright
import com.example.ui.theme.TabularLabelStyle
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.theme.storeAccentColor
import com.example.viewmodel.AdminDashboardSnapshot

@Composable
fun AdminOverviewTab(
    snapshot: AdminDashboardSnapshot,
    weekStartIso: String,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpCurrentWeek: () -> Unit,
    onOpenStore: (String) -> Unit,
    onRenameStore: (Store) -> Unit,
    onExportCsv: () -> Unit,
    onQuickLogShift: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            WeekSelectorBar(
                weekStartIso = weekStartIso,
                onPrevWeek = onPrevWeek,
                onNextWeek = onNextWeek,
                onJumpCurrentWeek = onJumpCurrentWeek,
            )
        }

        // Hero Gross Weekly Payroll Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ForestTeal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ForestTeal, ForestPine)
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "WEEKLY PAYROLL (FRI–THU) · ALL STORES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintBright,
                                    letterSpacing = 0.8.sp,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = PayrollMath.formatCurrency(snapshot.grandTotalPay),
                                    style = TabularMoneyStyle.copy(fontSize = 34.sp),
                                    color = Color.White,
                                )
                                Text(
                                    text = "Payday ${PayrollMath.formatPayday(weekStartIso, 1)} · Straight time · No taxes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                )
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
                                        text = "Regular (${PayrollMath.formatHours(snapshot.totalRegularHours)}h)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                    Text(
                                        text = PayrollMath.formatCurrency(snapshot.totalRegularPay),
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
                                        text = "Holiday 1.5× (${PayrollMath.formatHours(snapshot.totalHolidayHours)}h)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFEF3C7),
                                    )
                                    Text(
                                        text = PayrollMath.formatCurrency(snapshot.totalHolidayPay),
                                        style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                        color = Color(0xFFFEF3C7),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onQuickLogShift,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintBright,
                                    contentColor = Color(0xFF062425),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("overview_log_hours_button"),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log Hours", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onExportCsv,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("overview_export_csv_button"),
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Your 3 Stores", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${snapshot.employees.size} / ${snapshot.stores.size * MAX_EMPLOYEES_PER_STORE} staff",
                    style = TabularLabelStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(snapshot.stores, key = { it.id }) { store ->
            val summary = snapshot.storeSummaries.firstOrNull { it.storeId == store.id }
            val empCount = snapshot.employees.count { it.storeId == store.id }
            val isDark = isSystemInDarkTheme()
            val accent = storeAccentColor(store.slotIndex, isDark)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenStore(store.id) }
                    .testTag("store_summary_card_${store.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StoreCodeBadge(code = store.code, slotIndex = store.slotIndex)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = store.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append("$empCount / $MAX_EMPLOYEES_PER_STORE employees")
                                    if (store.locationNote.isNotBlank()) append(" · ${store.locationNote}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onRenameStore(store) },
                            modifier = Modifier.testTag("rename_store_btn_${store.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Rename ${store.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (empCount.toFloat() / MAX_EMPLOYEES_PER_STORE).coerceIn(0f, 1f) },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniStatPill(
                            label = "Week Pay",
                            value = PayrollMath.formatCurrency(summary?.totalPay ?: 0.0),
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatPill(
                            label = "Regular Hrs",
                            value = "${PayrollMath.formatHours(summary?.regularHours ?: 0.0)}h",
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatPill(
                            label = "Holiday 1.5×",
                            value = "${PayrollMath.formatHours(summary?.holidayHours ?: 0.0)}h",
                            highlighted = (summary?.holidayHours ?: 0.0) > 0.0,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStoresTab(
    snapshot: AdminDashboardSnapshot,
    selectedStoreId: String,
    onSelectStore: (String) -> Unit,
    onRenameStore: (Store) -> Unit,
    onAddEmployee: (String) -> Unit,
    onEditEmployee: (Employee) -> Unit,
    onLogHoursForEmployee: (Employee) -> Unit,
) {
    val activeStore = snapshot.stores.firstOrNull { it.id == selectedStoreId } ?: snapshot.stores.firstOrNull()
    val storeEmployees = snapshot.employees.filter { it.storeId == activeStore?.id }
    val isFull = storeEmployees.size >= MAX_EMPLOYEES_PER_STORE

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 3 Store Selector Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(snapshot.stores, key = { it.id }) { store ->
                    val count = snapshot.employees.count { it.storeId == store.id }
                    FilterChip(
                        selected = activeStore?.id == store.id,
                        onClick = { onSelectStore(store.id) },
                        label = {
                            Text("${store.name} ($count/$MAX_EMPLOYEES_PER_STORE)", maxLines = 1)
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("store_filter_chip_${store.id}"),
                    )
                }
            }
        }

        if (activeStore != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StoreCodeBadge(code = activeStore.code, slotIndex = activeStore.slotIndex)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeStore.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${storeEmployees.size} of $MAX_EMPLOYEES_PER_STORE employee slots used",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { onRenameStore(activeStore) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Rename")
                            }
                        }

                        Button(
                            onClick = { onAddEmployee(activeStore.id) },
                            enabled = !isFull,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("add_employee_to_store_button"),
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isFull) "Store Full (10/10 Employees)" else "Add Employee & Login")
                        }
                    }
                }
            }

            if (storeEmployees.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.GroupAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text("No employees in ${activeStore.name}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Add up to 10 employees with their hourly rate and Google email so they can log their own hours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(storeEmployees, key = { it.id }) { emp ->
                    val empWeekEntries = snapshot.allWeekEntries.filter { it.employeeId == emp.id }
                    val weekPay = empWeekEntries.sumOf { it.totalPay }
                    val weekHrs = empWeekEntries.sumOf { it.totalHours }
                    val weekOffDays = empWeekEntries.count { it.isDayOff }
                    EmployeeRowCard(
                        employee = emp,
                        weekPay = weekPay,
                        weekHours = weekHrs,
                        weekOffDays = weekOffDays,
                        onEdit = { onEditEmployee(emp) },
                        onLogHours = { onLogHoursForEmployee(emp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmployeeRowCard(
    employee: Employee,
    weekPay: Double,
    weekHours: Double,
    weekOffDays: Int = 0,
    onEdit: () -> Unit,
    onLogHours: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = employee.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        PayScheduleBadge(frequency = employee.paySchedule)
                        if (!employee.active) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = "Inactive",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (employee.jobTitle.isNotBlank()) {
                        Text(
                            text = employee.jobTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (employee.linkedUid.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.MailOutline,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (employee.linkedUid.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = employee.employeeEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${PayrollMath.formatCurrency(employee.hourlyRate)}/hr",
                        style = TabularMoneyStyle.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "1.5× ${PayrollMath.formatCurrency(employee.hourlyRate * HOLIDAY_MULTIPLIER)}",
                        style = TabularLabelStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        when {
                            weekHours > 0 -> {
                                append("This week: ${PayrollMath.formatHours(weekHours)}h · ${PayrollMath.formatCurrency(weekPay)}")
                                if (weekOffDays > 0) append(" · $weekOffDays off")
                            }
                            weekOffDays > 0 -> append("This week: $weekOffDays off day${if (weekOffDays == 1) "" else "s"}")
                            employee.linkedUid.isNotBlank() -> append("Login linked · No hours yet")
                            else -> append("Awaiting first sign-in")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onLogHours,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hours")
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${employee.fullName}")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReportsTab(
    snapshot: AdminDashboardSnapshot,
    weekStartIso: String,
    storeFilterId: String?,
    payFrequencyFilter: PayFrequency?,
    reportPeriodWeeks: Int,
    onStoreFilterChange: (String?) -> Unit,
    onPayFrequencyFilterChange: (PayFrequency?) -> Unit,
    onReportPeriodWeeksChange: (Int) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpCurrentWeek: () -> Unit,
    onExportCsv: () -> Unit,
    onEditEntry: (TimeEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            WeekSelectorBar(
                weekStartIso = weekStartIso,
                onPrevWeek = onPrevWeek,
                onNextWeek = onNextWeek,
                onJumpCurrentWeek = onJumpCurrentWeek,
                periodWeeks = reportPeriodWeeks,
            )
        }

        // Pay Schedule Filter & Period Length Toggle
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = payFrequencyFilter == null,
                        onClick = { onPayFrequencyFilterChange(null) },
                        label = { Text("All Schedules") },
                        modifier = Modifier.testTag("report_payfreq_all"),
                    )
                }
                items(PayFrequency.entries) { freq ->
                    FilterChip(
                        selected = payFrequencyFilter == freq,
                        onClick = { onPayFrequencyFilterChange(freq) },
                        label = { Text(freq.shortLabel) },
                        modifier = Modifier.testTag("report_payfreq_${freq.wireValue.lowercase()}"),
                    )
                }
                item {
                    FilterChip(
                        selected = reportPeriodWeeks == 2,
                        onClick = { onReportPeriodWeeksChange(if (reportPeriodWeeks == 2) 1 else 2) },
                        label = { Text(if (reportPeriodWeeks == 2) "14-Day Period" else "7-Day Period") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                        modifier = Modifier.testTag("report_period_toggle"),
                    )
                }
            }
        }

        // Store Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = storeFilterId == null,
                        onClick = { onStoreFilterChange(null) },
                        label = { Text("All 3 Stores") },
                        modifier = Modifier.testTag("report_filter_all"),
                    )
                }
                items(snapshot.stores, key = { it.id }) { store ->
                    FilterChip(
                        selected = storeFilterId == store.id,
                        onClick = { onStoreFilterChange(store.id) },
                        label = { Text(store.name, maxLines = 1) },
                        modifier = Modifier.testTag("report_filter_${store.id}"),
                    )
                }
            }
        }

        // Weekly Summary Report Card + Proportional Regular vs Holiday Bar
        item {
            val total = snapshot.grandTotalPay.coerceAtLeast(0.01)
            val regularFraction = if (snapshot.grandTotalPay > 0.0) {
                (snapshot.totalRegularPay / total).toFloat().coerceIn(0f, 1f)
            } else {
                1f
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (reportPeriodWeeks >= 2) "Biweekly Summary Report" else "Weekly Summary Report",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Payday ${PayrollMath.formatPayday(weekStartIso, reportPeriodWeeks)} · Straight time · No taxes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onExportCsv,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reports_export_csv_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniStatPill(
                            label = "Gross Total",
                            value = PayrollMath.formatCurrency(snapshot.grandTotalPay),
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatPill(
                            label = "Total Hrs",
                            value = "${PayrollMath.formatHours(snapshot.totalRegularHours + snapshot.totalHolidayHours)}h",
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatPill(
                            label = "Holiday Pay",
                            value = PayrollMath.formatCurrency(snapshot.totalHolidayPay),
                            highlighted = snapshot.totalHolidayPay > 0.0,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (snapshot.grandTotalPay > 0.0) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.tertiary),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(regularFraction.coerceAtLeast(0.001f))
                                        .height(10.dp)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                if (regularFraction < 0.999f) {
                                    Box(
                                        modifier = Modifier
                                            .weight((1f - regularFraction).coerceAtLeast(0.001f))
                                            .height(10.dp)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Regular: ${PayrollMath.formatCurrency(snapshot.totalRegularPay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Holiday 1.5×: ${PayrollMath.formatCurrency(snapshot.totalHolidayPay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (snapshot.employeeSummaries.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Summarize,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                        Text("No hours logged this week", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Once you or your employees log shifts, Fri–Thu totals and CSV reports appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item {
                Text("Pay by Employee", style = MaterialTheme.typography.titleMedium)
            }
            items(snapshot.employeeSummaries, key = { it.employeeId }) { summary ->
                EmployeeSummaryCard(summary)
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("Shift Ledger (${snapshot.weekEntries.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(snapshot.weekEntries, key = { it.id }) { entry ->
                AdminShiftRowCard(
                    entry = entry,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onDeleteEntry(entry.id) },
                )
            }
        }
    }
}

@Composable
private fun EmployeeSummaryCard(summary: EmployeeWeeklySummary) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(summary.employeeName, style = MaterialTheme.typography.titleSmall)
                    PayScheduleBadge(frequency = summary.payFrequency)
                }
                Text(
                    text = "${summary.storeName} · ${PayrollMath.formatHours(summary.regularHours)}h reg" +
                        if (summary.holidayHours > 0) " + ${PayrollMath.formatHours(summary.holidayHours)}h hol (1.5×)" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (summary.holidayHours > 0) {
                    HolidayBadge()
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = PayrollMath.formatCurrency(summary.totalPay),
                    style = TabularMoneyStyle.copy(fontSize = 17.sp),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = buildString {
                        append("${summary.shiftCount} shift${if (summary.shiftCount == 1) "" else "s"}")
                        if (summary.offDays > 0) append(" · ${summary.offDays} off")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdminShiftRowCard(
    entry: TimeEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.employeeName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    when {
                        entry.isDayOff -> DayOffBadge()
                        entry.holidayHours > 0.0 -> HolidayBadge()
                    }
                }
                Text(
                    text = if (entry.isDayOff) {
                        "${PayrollMath.formatShortDate(entry.workDate)} · ${entry.storeName} · Off day (0h)"
                    } else {
                        "${PayrollMath.formatShortDate(entry.workDate)} · ${entry.storeName} · " +
                            "${PayrollMath.formatHours(entry.regularHours)}h reg" +
                            if (entry.holidayHours > 0) " + ${PayrollMath.formatHours(entry.holidayHours)}h hol" else ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entry.notes.isNotBlank()) {
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = if (entry.isDayOff) "Off" else PayrollMath.formatCurrency(entry.totalPay),
                style = TabularMoneyStyle.copy(fontSize = 15.sp),
                color = if (entry.isDayOff) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 4.dp),
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit shift", modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onDelete) {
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
