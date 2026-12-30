package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.signOut
import com.example.data.PayrollRepository
import com.example.data.ResolvedSession
import com.example.data.UiState
import com.example.data.UserRole
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EmployeeHomeScreen
import com.example.ui.screens.UnregisteredAccountScreen
import com.example.ui.screens.admin.AdminHomeScreen
import com.example.ui.theme.ShiftLedgerTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.EmployeeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            ShiftLedgerTheme {
                ShiftLedgerAppRoot()
            }
        }
    }
}

@Composable
fun ShiftLedgerAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedRoleRouter(
                uid = user.uid,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null },
                    )
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedRoleRouter(
    uid: String,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val repository = remember(appContext) {
        val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        PayrollRepository(db)
    }

    var retryTick by remember { mutableIntStateOf(0) }
    var sessionState by remember { mutableStateOf<UiState<ResolvedSession>>(UiState.Loading) }

    LaunchedEffect(uid, retryTick) {
        sessionState = UiState.Loading
        repository.resolveCurrentSession()
            .onSuccess { resolved ->
                sessionState = UiState.Success(resolved)
            }
            .onFailure { error ->
                sessionState = UiState.Error(error.message ?: "Unable to verify account role.")
            }
    }

    when (val state = sessionState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Verifying account permissions…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        is UiState.Error -> {
            UnregisteredAccountScreen(
                email = Firebase.auth.currentUser?.email.orEmpty(),
                isEmailVerified = Firebase.auth.currentUser?.isEmailVerified ?: false,
                onRetryLookup = { retryTick++ },
                onSignOut = onSignOut,
            )
        }

        is UiState.Success -> {
            val session = state.data
            when (session.role) {
                UserRole.ADMIN -> {
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_$uid",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                AdminViewModel(
                                    repository = PayrollRepository(db),
                                    currentUserId = uid,
                                    adminEmail = session.email,
                                )
                            }
                        },
                    )
                    AdminHomeScreen(
                        viewModel = adminVm,
                        onSignOut = onSignOut,
                    )
                }

                UserRole.EMPLOYEE -> {
                    val employeeVm: EmployeeViewModel = viewModel(
                        key = "employee_$uid",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                EmployeeViewModel(
                                    repository = PayrollRepository(db),
                                    currentUserId = uid,
                                    verifiedEmail = session.email,
                                    initialEmployee = session.employeeRecord,
                                )
                            }
                        },
                    )
                    EmployeeHomeScreen(
                        viewModel = employeeVm,
                        onSignOut = onSignOut,
                    )
                }

                UserRole.UNREGISTERED -> {
                    UnregisteredAccountScreen(
                        email = session.email,
                        isEmailVerified = session.emailVerified,
                        onRetryLookup = { retryTick++ },
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }
}
