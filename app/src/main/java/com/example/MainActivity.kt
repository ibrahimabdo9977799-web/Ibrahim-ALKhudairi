package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.isAuthorizedAdmin
import com.example.auth.signOut
import com.example.data.PromoCodeRepository
import com.example.ui.AdminScreenDestination
import com.example.ui.PromoAdminViewModel
import com.example.ui.screens.AdminSignInScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PromoEditorScreen
import com.example.ui.screens.RedemptionsScreen
import com.example.ui.screens.UnauthorizedAccessScreen
import com.example.ui.theme.MetroBlitzAdminTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MetroBlitzAdminTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MetroBlitzAdminApp()
                }
            }
        }
    }
}

@Composable
fun MetroBlitzAdminApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val user = currentUser
    when {
        user == null -> {
            AdminSignInScreen(
                onAuthSuccess = { /* authStateFlow updates automatically */ }
            )
        }

        !isAuthorizedAdmin(user) -> {
            UnauthorizedAccessScreen(
                signedInEmail = user.email,
                onSignOutClick = {
                    signOut(credentialManager = credentialManager, scope = scope)
                },
            )
        }

        else -> {
            val uid = user.uid
            val adminEmail = user.email.orEmpty()
            key(uid) {
                AuthorizedAdminHost(
                    currentUserId = uid,
                    adminEmail = adminEmail,
                    onSignOutClick = {
                        signOut(credentialManager = credentialManager, scope = scope)
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthorizedAdminHost(
    currentUserId: String,
    adminEmail: String,
    onSignOutClick: () -> Unit,
) {
    val viewModel: PromoAdminViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PromoAdminViewModel(PromoCodeRepository(db))
            }
        },
    )

    val promoCodesState by viewModel.promoCodesState.collectAsStateWithLifecycle()
    val redemptionCounts by viewModel.redemptionCounts.collectAsStateWithLifecycle()
    val redemptionsState by viewModel.redemptionsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val pendingToggleCodes by viewModel.pendingToggleCodes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    when (val dest = destination) {
        is AdminScreenDestination.Dashboard -> {
            DashboardScreen(
                adminEmail = adminEmail,
                promoCodesState = promoCodesState,
                redemptionCounts = redemptionCounts,
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                pendingToggleCodes = pendingToggleCodes,
                snackbarHostState = snackbarHostState,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onFilterSelect = viewModel::selectFilter,
                onCreateNewClick = viewModel::openCreateEditor,
                onEditClick = viewModel::openEditEditor,
                onToggleActive = viewModel::togglePromoCodeActive,
                onDeleteConfirm = viewModel::deletePromoCode,
                onOpenRedemptions = viewModel::openRedemptions,
                onCodeCopied = { code -> viewModel.showMessage("تم نسخ الكود: $code") },
                onRetry = viewModel::retryLoad,
                onSignOutClick = onSignOutClick,
            )
        }

        is AdminScreenDestination.Editor -> {
            PromoEditorScreen(
                editingCode = dest.editingCode,
                isSaving = isSaving,
                onBack = viewModel::navigateBackToDashboard,
                onSave = viewModel::savePromoCode,
            )
        }

        is AdminScreenDestination.Redemptions -> {
            RedemptionsScreen(
                promoCode = dest.promoCode,
                redemptionsState = redemptionsState,
                snackbarHostState = snackbarHostState,
                onCodeCopied = { code -> viewModel.showMessage("تم نسخ الكود: $code") },
                onBack = viewModel::navigateBackToDashboard,
            )
        }
    }
}
