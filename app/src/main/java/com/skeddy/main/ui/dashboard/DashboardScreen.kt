package com.skeddy.main.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.skeddy.main.R
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.skeddy.main.ui.dashboard.components.DeviceStatusCard
import com.skeddy.main.ui.dashboard.components.LastRideCard
import com.skeddy.main.ui.dashboard.components.SearchControlButton
import com.skeddy.main.ui.dashboard.components.VerificationBanner
import com.skeddy.main.ui.permission.NotificationPermissionHandler

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToPairing: () -> Unit,
    onNavigateToVerifyEmail: (email: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.refresh()
                delay(30_000L)
            }
        }
    }

    NotificationPermissionHandler(snackbarHostState = snackbarHostState)

    DashboardContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::refresh,
        onToggleSearch = viewModel::toggleSearch,
        onPairDevice = onNavigateToPairing,
        onDismissError = viewModel::dismissError,
        onNavigateToVerifyEmail = onNavigateToVerifyEmail,
        onDismissEmailNotVerifiedDialog = viewModel::dismissEmailNotVerifiedDialog,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardContent(
    uiState: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onToggleSearch: () -> Unit,
    onPairDevice: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateToVerifyEmail: (email: String) -> Unit,
    onDismissEmailNotVerifiedDialog: () -> Unit,
) {

    if (uiState.showEmailNotVerifiedDialog) {
        AlertDialog(
            onDismissRequest = onDismissEmailNotVerifiedDialog,
            title = { Text(stringResource(R.string.email_not_verified_title)) },
            text = { Text(stringResource(R.string.email_not_verified_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissEmailNotVerifiedDialog()
                        uiState.userEmail?.let { onNavigateToVerifyEmail(it) }
                    },
                ) {
                    Text(stringResource(R.string.verify_now))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissEmailNotVerifiedDialog) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Show error Snackbar when error is not null
    LaunchedEffect(uiState.error) {
        uiState.error?.let { errorMessage ->
            snackbarHostState.showSnackbar(
                message = errorMessage,
                duration = SnackbarDuration.Short,
            )
            onDismissError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_dashboard"),
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (uiState.emailVerified == false && uiState.userEmail != null) {
                    VerificationBanner(
                        onVerifyClick = { onNavigateToVerifyEmail(uiState.userEmail) },
                    )
                }

                DeviceStatusCard(
                    pairingStatus = uiState.pairingStatus,
                    searchStatus = uiState.searchStatus,
                    onPairDevice = onPairDevice,
                )

                SearchControlButton(
                    isSearching = uiState.searchStatus?.isActive == true,
                    isOnline = uiState.searchStatus?.isOnline == true,
                    isPaired = uiState.pairingStatus?.paired == true,
                    isPending = uiState.isSearchPending,
                    pendingAction = uiState.pendingSearchAction,
                    onToggle = onToggleSearch,
                )

                uiState.recentRides.forEach { ride ->
                    LastRideCard(ride = ride)
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("dashboard_snackbar_host"),
        )
    }
}
