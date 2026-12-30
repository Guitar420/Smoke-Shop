package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Employee
import com.example.data.HOLIDAY_MULTIPLIER
import com.example.data.MAX_EMPLOYEES_PER_STORE
import com.example.data.PayFrequency
import com.example.data.PayrollMath
import com.example.data.Store
import com.example.ui.theme.TabularLabelStyle
import java.util.Locale

@Composable
fun RenameStoreDialog(
    store: Store,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, code: String, locationNote: String) -> Unit,
) {
    var name by remember(store.id) { mutableStateOf(store.name) }
    var code by remember(store.id) { mutableStateOf(store.code) }
    var location by remember(store.id) { mutableStateOf(store.locationNote) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Rename Store ${store.slotIndex + 1}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) { name = it; error = null } },
                    label = { Text("Store Name") },
                    placeholder = { Text("e.g. Downtown Flagship") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth().testTag("store_name_input"),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 16) code = it.uppercase(Locale.US) },
                    label = { Text("Short Code") },
                    placeholder = { Text("e.g. DTN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("store_code_input"),
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 120) location = it },
                    label = { Text("Location Note (optional)") },
                    placeholder = { Text("e.g. 420 Main St") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("store_location_input"),
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Store name cannot be empty."
                    } else {
                        onSave(trimmed, code.trim().ifBlank { "S${store.slotIndex + 1}" }, location.trim())
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("store_save_button"),
            ) {
                Text(if (isBusy) "Saving…" else "Save Name")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeEditorSheet(
    stores: List<Store>,
    employees: List<Employee>,
    initialStoreId: String,
    existing: Employee? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        storeId: String,
        storeName: String,
        fullName: String,
        email: String,
        jobTitle: String,
        hourlyRate: Double,
        payFrequency: PayFrequency,
        active: Boolean,
    ) -> Unit,
    onDelete: ((Employee) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStoreId by remember {
        mutableStateOf(existing?.storeId ?: initialStoreId.ifBlank { stores.firstOrNull()?.id ?: "store_1" })
    }
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var email by remember { mutableStateOf(existing?.employeeEmail.orEmpty()) }
    var jobTitle by remember { mutableStateOf(existing?.jobTitle.orEmpty()) }
    var rateText by remember {
        mutableStateOf(
            existing?.let { String.format(Locale.US, "%.2f", it.hourlyRate) }.orEmpty()
        )
    }
    var payFrequency by remember {
        mutableStateOf(existing?.paySchedule ?: PayFrequency.WEEKLY)
    }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsedRate = rateText.toDoubleOrNull() ?: 0.0
    val selectedStore = stores.firstOrNull { it.id == selectedStoreId }
    val countInSelectedStore = employees.count { it.storeId == selectedStoreId && it.id != existing?.id }
    val isStoreFull = countInSelectedStore >= MAX_EMPLOYEES_PER_STORE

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Add Employee & Login" else "Edit Employee",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Assigned Store (max $MAX_EMPLOYEES_PER_STORE/store)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stores.forEach { store ->
                        val count = employees.count { it.storeId == store.id && it.id != existing?.id }
                        FilterChip(
                            selected = selectedStoreId == store.id,
                            onClick = {
                                selectedStoreId = store.id
                                validationError = null
                            },
                            label = { Text("${store.code} ($count/10)") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = selectedStore?.name.orEmpty() + if (isStoreFull) " · Store full (10/10)" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isStoreFull) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { if (it.length <= 80) { fullName = it; validationError = null } },
                label = { Text("Employee Full Name") },
                placeholder = { Text("e.g. Jordan Patel") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth().testTag("employee_name_input"),
            )

            OutlinedTextField(
                value = email,
                onValueChange = { if (it.length <= 120) { email = it; validationError = null } },
                label = { Text("Employee Google Login Email") },
                placeholder = { Text("jordan@gmail.com") },
                supportingText = {
                    Text("When they sign in with this Google email, they can only log hours and view their own earnings.")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("employee_email_input"),
            )

            OutlinedTextField(
                value = jobTitle,
                onValueChange = { if (it.length <= 50) jobTitle = it },
                label = { Text("Role / Position (optional)") },
                placeholder = { Text("e.g. Cashier, Shift Lead") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth().testTag("employee_title_input"),
            )

            OutlinedTextField(
                value = rateText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                        rateText = input
                        validationError = null
                    }
                },
                label = { Text("Base Hourly Rate (Straight Time)") },
                prefix = { Text("$") },
                suffix = { Text("/hr") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("employee_rate_input"),
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Holiday Rate (1.5× · Thanksgiving, Dec 24 & 25)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${PayrollMath.formatCurrency(parsedRate * HOLIDAY_MULTIPLIER)}/hr",
                        style = TabularLabelStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pay Schedule", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PayFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = payFrequency == freq,
                            onClick = { payFrequency = freq },
                            label = { Text(freq.shortLabel) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("employee_pay_freq_${freq.wireValue.lowercase()}"),
                        )
                    }
                }
                Text(
                    text = if (payFrequency == PayFrequency.BIWEEKLY) {
                        "Biweekly employees see 14-day pay period totals in their portal."
                    } else {
                        "Weekly employees see 7-day pay week totals in their portal."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (existing != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Login Active", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Disable to revoke employee sign-in access.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            modifier = Modifier.testTag("employee_active_switch"),
                        )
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
                    val trimmedName = fullName.trim()
                    val normalizedEmail = email.trim().lowercase(Locale.ROOT)
                    val rate = rateText.toDoubleOrNull() ?: 0.0
                    when {
                        isStoreFull -> validationError = "This store already has $MAX_EMPLOYEES_PER_STORE employees."
                        trimmedName.isEmpty() -> validationError = "Please enter the employee's name."
                        !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(normalizedEmail) ->
                            validationError = "Please enter a valid Google email address."
                        rate < 0.01 || rate > 500.0 ->
                            validationError = "Enter an hourly rate between $0.01 and $500.00."
                        else -> onSave(
                            selectedStoreId,
                            selectedStore?.name ?: "Store",
                            trimmedName,
                            normalizedEmail,
                            jobTitle.trim(),
                            PayrollMath.round2(rate),
                            payFrequency,
                            active,
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("employee_save_button"),
            ) {
                Text(if (isBusy) "Saving…" else if (existing == null) "Create Employee Login" else "Save Changes")
            }

            if (existing != null && onDelete != null) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("employee_delete_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Remove Employee")
                }
            }
        }
    }

    if (confirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove ${existing.fullName}?") },
            text = {
                Text("They will immediately lose employee login access. Past shift records remain in your payroll history for reporting.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickEmployeeSheet(
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onPick: (Employee) -> Unit,
    onAddEmployeeFirst: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Log Hours For…", style = MaterialTheme.typography.headlineSmall)
            if (employees.isEmpty()) {
                Text(
                    text = "Add your first employee to start logging Fri–Thu shifts and holiday pay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = {
                        onDismiss()
                        onAddEmployeeFirst()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Employee")
                }
            } else {
                employees.forEach { emp ->
                    Surface(
                        onClick = { onPick(emp) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = emp.storeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${PayrollMath.formatCurrency(emp.hourlyRate)}/hr",
                                style = TabularLabelStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
