package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class PayrollRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun requireVerifiedEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        val email = user.email?.trim()?.lowercase(Locale.ROOT)
        require(!email.isNullOrBlank() && user.isEmailVerified) {
            "A verified Google email is required to access payroll records."
        }
        return email
    }

    // --- Role Resolution ---

    suspend fun resolveCurrentSession(): Result<ResolvedSession> = try {
        val user = auth.currentUser ?: error("Not authenticated.")
        val email = user.email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Team Member" }
        val verified = user.isEmailVerified

        val isBootstrappedAdmin = verified && email == OWNER_ADMIN_EMAIL
        val isMarkedAdmin = if (isBootstrappedAdmin) {
            true
        } else {
            try {
                db.collection("admins").document(user.uid).get().await().exists()
            } catch (_: Exception) {
                false
            }
        }

        if (isMarkedAdmin) {
            ensureDefaultStoresExist(user.uid)
            Result.success(
                ResolvedSession(
                    uid = user.uid,
                    email = email,
                    displayName = displayName,
                    emailVerified = verified,
                    role = UserRole.ADMIN,
                )
            )
        } else if (verified && email.isNotBlank()) {
            val querySnap = db.collection("employees")
                .whereEqualTo("employeeEmail", email)
                .get()
                .await()
            val employee = querySnap.documents
                .mapNotNull { doc ->
                    doc.toObject(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .firstOrNull { it.active }

            if (employee != null) {
                if (employee.linkedUid.isBlank()) {
                    try {
                        db.collection("employees").document(employee.id)
                            .update(
                                mapOf(
                                    "linkedUid" to user.uid,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.UPDATE, "employees/${employee.id}")
                    }
                }
                Result.success(
                    ResolvedSession(
                        uid = user.uid,
                        email = email,
                        displayName = employee.fullName.ifBlank { displayName },
                        emailVerified = verified,
                        role = UserRole.EMPLOYEE,
                        employeeRecord = employee.copy(linkedUid = user.uid),
                    )
                )
            } else {
                Result.success(
                    ResolvedSession(
                        uid = user.uid,
                        email = email,
                        displayName = displayName,
                        emailVerified = verified,
                        role = UserRole.UNREGISTERED,
                    )
                )
            }
        } else {
            Result.success(
                ResolvedSession(
                    uid = user.uid,
                    email = email,
                    displayName = displayName,
                    emailVerified = verified,
                    role = UserRole.UNREGISTERED,
                )
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "session_resolution")
        Result.failure(e)
    }

    // --- Stores (Admin Only) ---

    suspend fun ensureDefaultStoresExist(ownerUid: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == ownerUid) { "Signed-in account changed." }
        val defaults = listOf(
            Triple("store_1", "Store 1", "S1"),
            Triple("store_2", "Store 2", "S2"),
            Triple("store_3", "Store 3", "S3"),
        )
        defaults.forEachIndexed { index, (id, name, code) ->
            val ref = db.collection("stores").document(id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "name" to name,
                    "code" to code,
                    "slotIndex" to index,
                    "maxEmployees" to MAX_EMPLOYEES_PER_STORE,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "stores")
        Result.failure(e)
    }

    fun observeStores(): Flow<List<Store>> =
        db.collection("stores")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.slotIndex }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "stores")
                }
                throw error
            }

    suspend fun updateStore(
        storeId: String,
        name: String,
        code: String,
        locationNote: String,
    ): Result<Unit> {
        val path = "stores/$storeId"
        return try {
            requireUserId()
            val trimmedName = name.trim()
            val trimmedCode = code.trim().uppercase(Locale.US).ifBlank {
                "S${STORE_IDS.indexOf(storeId).coerceAtLeast(0) + 1}"
            }
            val trimmedLoc = locationNote.trim()
            require(storeId in STORE_IDS) { "Invalid store slot." }
            require(trimmedName.length in 1..60) { "Store name must be between 1 and 60 characters." }
            require(trimmedCode.length in 1..16) { "Store code must be between 1 and 16 characters." }
            require(trimmedLoc.length <= 120) { "Location note must be 120 characters or fewer." }

            val batch = db.batch()
            val storeRef = db.collection("stores").document(storeId)
            val updateMap = mutableMapOf<String, Any>(
                "name" to trimmedName,
                "code" to trimmedCode,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (trimmedLoc.isNotEmpty()) {
                updateMap["locationNote"] = trimmedLoc
            } else {
                updateMap["locationNote"] = ""
            }
            batch.update(storeRef, updateMap)

            // Sync denormalized storeName to all employees assigned to this store (max 10 docs)
            val empsInStore = db.collection("employees")
                .whereEqualTo("storeId", storeId)
                .get()
                .await()
            empsInStore.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "storeName" to trimmedName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            // Sync storeName onto time entries for this store so reports stay consistent
            val entriesInStore = db.collection("time_entries")
                .whereEqualTo("storeId", storeId)
                .get()
                .await()
            // Firestore batches allow up to 500 writes; guard safely
            entriesInStore.documents.take(450).forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "storeName" to trimmedName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Employees ---

    fun observeAllEmployees(): Flow<List<Employee>> =
        db.collection("employees")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.storeId }, { it.fullName.lowercase(Locale.US) }))
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "employees")
                }
                throw error
            }

    fun observeOwnEmployee(email: String): Flow<Employee?> =
        db.collection("employees")
            .whereEqualTo("employeeEmail", email.trim().lowercase(Locale.ROOT))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { it.active }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "employees")
                }
                throw error
            }

    suspend fun addEmployee(
        storeId: String,
        storeName: String,
        fullName: String,
        employeeEmail: String,
        jobTitle: String,
        hourlyRate: Double,
        payFrequency: PayFrequency = PayFrequency.WEEKLY,
    ): Result<Unit> {
        var path = "employees"
        return try {
            val uid = requireUserId()
            val trimmedName = fullName.trim()
            val normalizedEmail = employeeEmail.trim().lowercase(Locale.ROOT)
            val trimmedTitle = jobTitle.trim()
            val roundedRate = PayrollMath.round2(hourlyRate)

            require(storeId in STORE_IDS) { "Please select a valid store." }
            require(trimmedName.length in 1..80) { "Employee name must be 1–80 characters." }
            require(isValidEmail(normalizedEmail)) { "Please enter a valid Google email address." }
            require(trimmedTitle.length <= 50) { "Job title must be 50 characters or fewer." }
            require(roundedRate in 0.01..500.0) { "Hourly rate must be between $0.01 and $500.00." }

            // Enforce max 10 employees per store
            val existingInStore = db.collection("employees")
                .whereEqualTo("storeId", storeId)
                .get()
                .await()
            require(existingInStore.size() < MAX_EMPLOYEES_PER_STORE) {
                "This store already has the maximum of $MAX_EMPLOYEES_PER_STORE employees."
            }

            // Prevent duplicate email registrations
            val dupCheck = db.collection("employees")
                .whereEqualTo("employeeEmail", normalizedEmail)
                .get()
                .await()
            require(dupCheck.isEmpty) {
                "An employee login with this email already exists."
            }

            val docRef = db.collection("employees").document()
            path = docRef.path
            val payload = mapOf(
                "storeId" to storeId,
                "storeName" to storeName.trim().ifBlank { "Store" },
                "fullName" to trimmedName,
                "employeeEmail" to normalizedEmail,
                "jobTitle" to trimmedTitle,
                "hourlyRate" to roundedRate,
                "payFrequency" to payFrequency.wireValue,
                "active" to true,
                "linkedUid" to "",
                "ownerUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEmployee(
        existing: Employee,
        storeId: String,
        storeName: String,
        fullName: String,
        employeeEmail: String,
        jobTitle: String,
        hourlyRate: Double,
        payFrequency: PayFrequency,
        active: Boolean,
    ): Result<Unit> {
        val path = "employees/${existing.id}"
        return try {
            requireUserId()
            val trimmedName = fullName.trim()
            val normalizedEmail = employeeEmail.trim().lowercase(Locale.ROOT)
            val trimmedTitle = jobTitle.trim()
            val roundedRate = PayrollMath.round2(hourlyRate)

            require(existing.id.isNotBlank()) { "Missing employee ID." }
            require(storeId in STORE_IDS) { "Please select a valid store." }
            require(trimmedName.length in 1..80) { "Employee name must be 1–80 characters." }
            require(isValidEmail(normalizedEmail)) { "Please enter a valid Google email address." }
            require(trimmedTitle.length <= 50) { "Job title must be 50 characters or fewer." }
            require(roundedRate in 0.01..500.0) { "Hourly rate must be between $0.01 and $500.00." }

            if (storeId != existing.storeId) {
                val targetStoreEmps = db.collection("employees")
                    .whereEqualTo("storeId", storeId)
                    .get()
                    .await()
                require(targetStoreEmps.size() < MAX_EMPLOYEES_PER_STORE) {
                    "The destination store already has $MAX_EMPLOYEES_PER_STORE employees."
                }
            }

            if (normalizedEmail != existing.employeeEmail) {
                val dupCheck = db.collection("employees")
                    .whereEqualTo("employeeEmail", normalizedEmail)
                    .get()
                    .await()
                require(dupCheck.documents.none { it.id != existing.id }) {
                    "Another employee already uses this email."
                }
            }

            val emailChanged = normalizedEmail != existing.employeeEmail
            val updates = mapOf(
                "storeId" to storeId,
                "storeName" to storeName.trim().ifBlank { "Store" },
                "fullName" to trimmedName,
                "employeeEmail" to normalizedEmail,
                "jobTitle" to trimmedTitle,
                "hourlyRate" to roundedRate,
                "payFrequency" to payFrequency.wireValue,
                "active" to active,
                "linkedUid" to if (emailChanged) "" else existing.linkedUid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("employees").document(existing.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> {
        val path = "employees/$employeeId"
        return try {
            requireUserId()
            require(employeeId.isNotBlank()) { "Missing employee ID." }
            db.collection("employees").document(employeeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Time Entries ---

    fun observeAllTimeEntries(): Flow<List<TimeEntry>> =
        db.collection("time_entries")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TimeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<TimeEntry> { it.workDate }.thenBy { it.employeeName })
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "time_entries")
                }
                throw error
            }

    fun observeOwnTimeEntries(email: String): Flow<List<TimeEntry>> =
        db.collection("time_entries")
            .whereEqualTo("employeeEmail", email.trim().lowercase(Locale.ROOT))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TimeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.workDate }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "time_entries")
                }
                throw error
            }

    suspend fun addTimeEntry(
        employee: Employee,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        enteredByRole: UserRole,
        overrideRate: Double? = null,
        isDayOff: Boolean = false,
    ): Result<Unit> {
        var path = "time_entries"
        return try {
            val uid = requireUserId()
            val roleStr = if (enteredByRole == UserRole.ADMIN) "ADMIN" else "EMPLOYEE"
            if (enteredByRole == UserRole.EMPLOYEE) {
                val verified = requireVerifiedEmail()
                check(verified == employee.employeeEmail) {
                    "You can only log hours for your own employee profile."
                }
            }
            val regH = if (isDayOff) 0.0 else PayrollMath.round2(regularHours)
            val holH = if (isDayOff) 0.0 else PayrollMath.round2(holidayHours)
            val rate = PayrollMath.round2(overrideRate ?: employee.hourlyRate)
            val trimmedNotes = notes.trim()

            require(PayrollMath.isValidIsoDate(workDate)) { "Invalid date format." }
            require(regH in 0.0..24.0) { "Regular hours must be between 0 and 24." }
            require(holH in 0.0..24.0) { "Holiday hours must be between 0 and 24." }
            if (!isDayOff) {
                if (holH > 0.0) {
                    require(PayrollMath.isCompanyHoliday(workDate)) {
                        "Holiday pay (1.5×) applies only to Thanksgiving, Christmas Eve, and Christmas Day."
                    }
                }
                require((regH + holH) > 0.0 && (regH + holH) <= 24.0) {
                    "Total shift hours must be greater than 0 and up to 24."
                }
            }
            require(rate in 0.01..500.0) { "Hourly rate must be between $0.01 and $500.00." }
            require(trimmedNotes.length <= 240) { "Notes must be 240 characters or fewer." }

            val (regPay, holPay, totalPay) = if (isDayOff) {
                Triple(0.0, 0.0, 0.0)
            } else {
                PayrollMath.computeTotalPay(regH, holH, rate)
            }
            val weekStart = PayrollMath.weekStartForDate(workDate)

            val docRef = db.collection("time_entries").document()
            path = docRef.path
            val payload = mapOf(
                "storeId" to employee.storeId,
                "storeName" to employee.storeName,
                "employeeId" to employee.id,
                "employeeName" to employee.fullName,
                "employeeEmail" to employee.employeeEmail,
                "weekStart" to weekStart,
                "workDate" to workDate,
                "regularHours" to regH,
                "holidayHours" to holH,
                "hourlyRate" to rate,
                "regularPay" to regPay,
                "holidayPay" to holPay,
                "totalPay" to totalPay,
                "isDayOff" to isDayOff,
                "notes" to trimmedNotes,
                "enteredByUid" to uid,
                "enteredByRole" to roleStr,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTimeEntry(
        existing: TimeEntry,
        workDate: String,
        regularHours: Double,
        holidayHours: Double,
        notes: String,
        isAdmin: Boolean,
        overrideRate: Double? = null,
        isDayOff: Boolean = false,
    ): Result<Unit> {
        val path = "time_entries/${existing.id}"
        return try {
            requireUserId()
            require(existing.id.isNotBlank()) { "Missing shift ID." }
            val regH = if (isDayOff) 0.0 else PayrollMath.round2(regularHours)
            val holH = if (isDayOff) 0.0 else PayrollMath.round2(holidayHours)
            val rate = if (isAdmin && overrideRate != null) {
                PayrollMath.round2(overrideRate)
            } else {
                existing.hourlyRate
            }
            val trimmedNotes = notes.trim()

            require(PayrollMath.isValidIsoDate(workDate)) { "Invalid date format." }
            require(regH in 0.0..24.0) { "Regular hours must be between 0 and 24." }
            require(holH in 0.0..24.0) { "Holiday hours must be between 0 and 24." }
            if (!isDayOff) {
                if (holH > 0.0) {
                    require(PayrollMath.isCompanyHoliday(workDate)) {
                        "Holiday pay (1.5×) applies only to Thanksgiving, Christmas Eve, and Christmas Day."
                    }
                }
                require((regH + holH) > 0.0 && (regH + holH) <= 24.0) {
                    "Total shift hours must be greater than 0 and up to 24."
                }
            }
            require(rate in 0.01..500.0) { "Hourly rate must be between $0.01 and $500.00." }
            require(trimmedNotes.length <= 240) { "Notes must be 240 characters or fewer." }

            val (regPay, holPay, totalPay) = if (isDayOff) {
                Triple(0.0, 0.0, 0.0)
            } else {
                PayrollMath.computeTotalPay(regH, holH, rate)
            }
            val weekStart = PayrollMath.weekStartForDate(workDate)

            val updates = mutableMapOf<String, Any>(
                "weekStart" to weekStart,
                "workDate" to workDate,
                "regularHours" to regH,
                "holidayHours" to holH,
                "regularPay" to regPay,
                "holidayPay" to holPay,
                "totalPay" to totalPay,
                "isDayOff" to isDayOff,
                "notes" to trimmedNotes,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isAdmin) {
                updates["hourlyRate"] = rate
            }
            db.collection("time_entries").document(existing.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimeEntry(entryId: String): Result<Unit> {
        val path = "time_entries/$entryId"
        return try {
            requireUserId()
            require(entryId.isNotBlank()) { "Missing shift ID." }
            db.collection("time_entries").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun isValidEmail(email: String): Boolean =
        email.length in 5..120 && Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email)
}
