package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HOLIDAY_MULTIPLIER
import com.example.data.PayFrequency
import com.example.data.PayrollMath
import com.example.data.TimeEntry
import com.example.ui.theme.TabularLabelStyle
import com.example.ui.theme.TabularMoneyStyle
import com.example.ui.theme.storeAccentColor
import com.example.ui.theme.storeContainerColor

@Composable
fun WeekSelectorBar(
    weekStartIso: String,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpCurrentWeek: () -> Unit,
    periodWeeks: Int = 1,
    modifier: Modifier = Modifier,
) {
    val isCurrentWeek = weekStartIso == PayrollMath.currentWeekStartIso()
    val rangeLabel = PayrollMath.formatPeriodRange(weekStartIso, periodWeeks)
    val payday = PayrollMath.formatPayday(weekStartIso, periodWeeks)
    val subLabel = when {
        periodWeeks >= 2 -> "Fri–Thu (14d) · Payday $payday"
        isCurrentWeek -> "Current week · Payday $payday"
        else -> "Fri–Thu · Payday $payday"
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevWeek,
                modifier = Modifier.testTag("week_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = if (periodWeeks >= 2) "Previous 2 weeks" else "Previous week",
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onJumpCurrentWeek)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrentWeek) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(
                onClick = onNextWeek,
                modifier = Modifier.testTag("week_next_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = if (periodWeeks >= 2) "Next 2 weeks" else "Next week",
                )
            }
        }
    }
}

@Composable
fun PayScheduleBadge(
    frequency: PayFrequency,
    modifier: Modifier = Modifier,
) {
    val isBiweekly = frequency == PayFrequency.BIWEEKLY
    Surface(
        modifier = modifier,
        color = if (isBiweekly) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = frequency.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isBiweekly) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun HolidayBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text = "1.5× Holiday",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun DayOffBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EventBusy,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Off Day",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun StoreCodeBadge(
    code: String,
    slotIndex: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val accent = storeAccentColor(slotIndex, isDark)
    val container = storeContainerColor(slotIndex, isDark)
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = code.take(3).uppercase(),
            style = TabularLabelStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
fun MiniStatPill(
    label: String,
    value: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
            Text(
                text = value,
                style = TabularMoneyStyle.copy(fontSize = 14.sp),
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ExportCsvDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onSaveToDevice: () -> Unit,
    onShareCsv: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.FileDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onShareCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_share_csv_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share CSV report")
                }
                OutlinedButton(
                    onClick = onSaveToDevice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_save_csv_button"),
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save CSV to device")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftEditorSheet(
    title: String,
    employeeName: String,
    storeName: String,
    baseHourlyRate: Double,
    weekStartIso: String,
    periodWeeks: Int = 1,
    existingEntry: TimeEntry? = null,
    allowRateOverride: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (workDate: String, regularHours: Double, holidayHours: Double, notes: String, overrideRate: Double?, isDayOff: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveWeekStart = remember(existingEntry, weekStartIso) {
        existingEntry?.let { PayrollMath.weekStartForDate(it.workDate) } ?: weekStartIso
    }
    val days = remember(effectiveWeekStart, periodWeeks) {
        PayrollMath.daysInWeek(effectiveWeekStart, periodWeeks)
    }
    val defaultDate = remember(existingEntry, days) {
        existingEntry?.workDate?.takeIf { it in days } ?: run {
            val today = PayrollMath.todayIso()
            if (today in days) today else days.first()
        }
    }

    var selectedDate by remember { mutableStateOf(defaultDate) }
    var isDayOff by remember { mutableStateOf(existingEntry?.isDayOff ?: false) }
    var hoursText by remember {
        mutableStateOf(
            existingEntry?.let {
                val total = PayrollMath.round2(it.regularHours + it.holidayHours)
                if (total > 0.0) PayrollMath.formatHours(total) else "8"
            } ?: "8"
        )
    }
    var rateText by remember {
        mutableStateOf(String.format(java.util.Locale.US, "%.2f", existingEntry?.hourlyRate ?: baseHourlyRate))
    }
    var notes by remember { mutableStateOf(existingEntry?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val holidayName = remember(selectedDate) { PayrollMath.holidayNameForDate(selectedDate) }
    val isHolidayDate = !isDayOff && holidayName != null
    val parsedHours = if (isDayOff) 0.0 else (hoursText.toDoubleOrNull() ?: 0.0)
    val parsedReg = if (isDayOff || isHolidayDate) 0.0 else parsedHours
    val parsedHol = if (!isDayOff && isHolidayDate) parsedHours else 0.0
    val effectiveRate = if (allowRateOverride) {
        rateText.toDoubleOrNull() ?: baseHourlyRate
    } else {
        existingEntry?.hourlyRate ?: baseHourlyRate
    }
    val (regPay, holPay, totalPay) = PayrollMath.computeTotalPay(
        parsedReg.coerceAtLeast(0.0),
        parsedHol.coerceAtLeast(0.0),
        effectiveRate.coerceAtLeast(0.0),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "$employeeName · $storeName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Day picker across the selected pay week
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Shift Date", style = MaterialTheme.typography.labelLarge)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(days) { iso ->
                        val (dayName, dayNum) = PayrollMath.dayChipLabel(iso)
                        val selected = iso == selectedDate
                        val isChipHoliday = PayrollMath.isCompanyHoliday(iso)
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedDate = iso
                                    validationError = null
                                }
                                .testTag("shift_day_chip_$iso"),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                selected && isChipHoliday -> MaterialTheme.colorScheme.tertiary
                                selected -> MaterialTheme.colorScheme.primary
                                isChipHoliday -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            border = when {
                                selected -> null
                                isChipHoliday -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            selected && isChipHoliday -> MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.9f)
                                            selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            isChipHoliday -> MaterialTheme.colorScheme.onTertiaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    if (isChipHoliday) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Holiday 1.5x",
                                            modifier = Modifier.size(10.dp),
                                            tint = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                }
                                Text(
                                    text = dayNum,
                                    style = TabularMoneyStyle.copy(fontSize = 15.sp),
                                    color = when {
                                        selected && isChipHoliday -> MaterialTheme.colorScheme.onTertiary
                                        selected -> MaterialTheme.colorScheme.onPrimary
                                        isChipHoliday -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Day status toggle: Worked Shift vs Off Day
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !isDayOff,
                    onClick = {
                        isDayOff = false
                        validationError = null
                    },
                    label = { Text("Worked Shift") },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("shift_status_worked_chip"),
                )
                FilterChip(
                    selected = isDayOff,
                    onClick = {
                        isDayOff = true
                        validationError = null
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Off Day") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("shift_status_off_chip"),
                )
            }

            if (isDayOff) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventBusy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Marked as Off Day",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Records 0 hours and $0.00 pay for ${PayrollMath.formatShortDate(selectedDate)}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                // Holiday eligibility banner / rule note
                if (isHolidayDate) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$holidayName · Paid at 1.5× automatically",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "${PayrollMath.formatCurrency(effectiveRate * HOLIDAY_MULTIPLIER)}/hr applies to all hours worked on this date.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "1.5× holiday pay applies only to Thanksgiving, Christmas Eve & Christmas Day.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Hours input (automatically 1.5x on eligible holidays, 1.0x straight time otherwise)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                                hoursText = input
                                validationError = null
                            }
                        },
                        label = {
                            Text(
                                if (isHolidayDate) "Hours Worked ($holidayName · 1.5×)"
                                else "Hours Worked (1.0× straight time)"
                            )
                        },
                        suffix = { Text("hrs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (isHolidayDate) "shift_holiday_hours_input" else "shift_regular_hours_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("4", "6", "8", "10", "12").forEach { preset ->
                            FilterChip(
                                selected = hoursText == preset,
                                onClick = {
                                    hoursText = preset
                                    validationError = null
                                },
                                label = { Text("${preset}h") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (isHolidayDate) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                ),
                            )
                        }
                    }
                }

                // Admin-only hourly rate override
                if (allowRateOverride) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                                rateText = input
                                validationError = null
                            }
                        },
                        label = { Text("Hourly Rate for Shift (Admin Override)") },
                        prefix = { Text("$") },
                        suffix = { Text("/hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shift_rate_override_input"),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 240) notes = it },
                label = { Text(if (isDayOff) "Off Day Note (optional)" else "Shift Note (optional)") },
                placeholder = {
                    Text(
                        if (isDayOff) "e.g. Scheduled off, sick day, requested off"
                        else "e.g. Christmas Eve close, inventory"
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shift_notes_input"),
            )

            // Live straight-time payout calculation card
            if (!isDayOff) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isHolidayDate) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$holidayName 1.5× (${PayrollMath.formatHours(parsedHol)}h × ${PayrollMath.formatCurrency(effectiveRate * HOLIDAY_MULTIPLIER)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                Text(
                                    text = PayrollMath.formatCurrency(holPay),
                                    style = TabularLabelStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Regular (${PayrollMath.formatHours(parsedReg)}h × ${PayrollMath.formatCurrency(effectiveRate)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = PayrollMath.formatCurrency(regPay),
                                    style = TabularLabelStyle.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Shift Gross Pay",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Payday ${PayrollMath.formatPayday(PayrollMath.weekStartForDate(selectedDate), periodWeeks)} · No taxes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                )
                            }
                            Text(
                                text = PayrollMath.formatCurrency(totalPay),
                                style = TabularMoneyStyle.copy(fontSize = 22.sp),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    if (isDayOff) {
                        onSave(selectedDate, 0.0, 0.0, notes.trim(), null, true)
                    } else {
                        val hrs = hoursText.toDoubleOrNull() ?: 0.0
                        val reg = if (isHolidayDate) 0.0 else hrs
                        val hol = if (isHolidayDate) hrs else 0.0
                        val rate = if (allowRateOverride) rateText.toDoubleOrNull() else null
                        when {
                            hrs <= 0.0 -> validationError = "Enter hours worked greater than 0."
                            hrs > 24.0 -> validationError = "Total shift hours cannot exceed 24 in a single day."
                            allowRateOverride && (rate == null || rate < 0.01 || rate > 500.0) ->
                                validationError = "Hourly rate must be between $0.01 and $500.00."
                            else -> {
                                onSave(selectedDate, reg, hol, notes.trim(), rate, false)
                            }
                        }
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("shift_save_button"),
            ) {
                Text(
                    when {
                        isBusy -> "Saving…"
                        isDayOff && existingEntry == null -> "Save Off Day"
                        isDayOff -> "Update Off Day"
                        existingEntry == null -> "Save Shift Entry"
                        else -> "Update Shift Entry"
                    }
                )
            }
        }
    }
}
