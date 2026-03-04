package com.skeddy.main.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.skeddy.main.R
import com.skeddy.main.data.remote.LogoutEventManager
import com.skeddy.main.fcm.SkeddyFirebaseService
import com.skeddy.main.ui.auth.AuthViewModel
import com.skeddy.main.ui.auth.ForgotPasswordScreen
import com.skeddy.main.ui.auth.LoginScreen
import com.skeddy.main.ui.auth.RegisterScreen
import com.skeddy.main.ui.auth.ResetCodeScreen
import com.skeddy.main.ui.auth.ResetPasswordScreen
import com.skeddy.main.ui.auth.VerifyEmailScreen
import com.skeddy.main.ui.dashboard.DashboardScreen
import com.skeddy.main.ui.events.EventsScreen
import com.skeddy.main.ui.filters.FiltersScreen
import com.skeddy.main.ui.pairing.PairingDialog
import com.skeddy.main.ui.settings.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

// Auth Flow routes

@Serializable
object Login

@Serializable
object Register

@Serializable
object ForgotPassword

@Serializable
data class ResetCode(val email: String)

@Serializable
data class ResetPassword(val email: String = "", val code: String = "")

@Serializable
data class VerifyEmail(val email: String)

// Main Flow routes

@Serializable
object Dashboard

@Serializable
object Events

@Serializable
object Filters

@Serializable
object Settings

@Serializable
object Pairing

@Composable
fun AppNavigation(
    navController: NavHostController,
    isLoggedIn: Boolean,
    logoutEventManager: LogoutEventManager,
    pendingDestination: String? = null,
    onDestinationConsumed: () -> Unit = {}
) {
    // Navigate to Login screen when token refresh fails
    LaunchedEffect(Unit) {
        logoutEventManager.logoutEvent.collect {
            withContext(Dispatchers.Main) {
                navController.navigate(Login) {
                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                }
            }
        }
    }

    // Navigate to pending notification destination for already logged-in users
    LaunchedEffect(pendingDestination) {
        if (pendingDestination != null && isLoggedIn) {
            navigateToNotificationDestination(navController, pendingDestination, fromAuth = false)
            onDestinationConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (isLoggedIn) Dashboard else Login
    ) {
        // Auth Flow
        composable<Login> {
            val viewModel: AuthViewModel = hiltViewModel()
            val state by viewModel.loginState.collectAsStateWithLifecycle()
            val currentPendingDest by rememberUpdatedState(pendingDestination)

            LaunchedEffect(Unit) {
                viewModel.loginSuccessEvent.collect {
                    val dest = currentPendingDest
                    if (dest != null) {
                        navigateToNotificationDestination(navController, dest, fromAuth = true)
                        onDestinationConsumed()
                    } else {
                        navController.navigate(Dashboard) {
                            popUpTo<Login> { inclusive = true }
                        }
                    }
                }
            }

            LoginScreen(
                isLoading = state.isLoading,
                error = state.errorResId?.let { stringResource(it) },
                onLogin = viewModel::login,
                onNavigateToForgotPassword = { navController.navigate(ForgotPassword) },
                onNavigateToRegister = { navController.navigate(Register) },
            )
        }
        composable<Register> {
            val viewModel: AuthViewModel = hiltViewModel()
            val state by viewModel.registerState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.registerSuccessEvent.collect { email ->
                    navController.navigate(VerifyEmail(email = email)) {
                        popUpTo<Login> { inclusive = true }
                    }
                }
            }

            RegisterScreen(
                isLoading = state.isLoading,
                error = state.errorResId?.let { stringResource(it) },
                onRegister = viewModel::register,
                onNavigateToLogin = { navController.popBackStack() },
                onErrorClear = viewModel::clearRegisterError,
            )
        }
        composable<ForgotPassword> {
            val viewModel: AuthViewModel = hiltViewModel()
            val state by viewModel.forgotPasswordState.collectAsStateWithLifecycle()

            LaunchedEffect(state.emailSent, state.email) {
                if (state.emailSent && state.email.isNotBlank()) {
                    navController.navigate(ResetCode(email = state.email))
                    viewModel.resetForgotPasswordState()
                }
            }

            ForgotPasswordScreen(
                isLoading = state.isLoading,
                error = state.errorResId?.let { stringResource(it) },
                onSendCode = viewModel::requestPasswordReset,
                onNavigateToLogin = { navController.popBackStack() },
            )
        }
        composable<ResetCode> { backStackEntry ->
            val route = backStackEntry.toRoute<ResetCode>()
            val viewModel: AuthViewModel = hiltViewModel()
            val resetCodeState by viewModel.resetCodeState.collectAsStateWithLifecycle()

            ResetCodeScreen(
                email = route.email,
                isResending = resetCodeState.isResending,
                resendCount = resetCodeState.resendCount,
                error = resetCodeState.errorResId?.let { stringResource(it) },
                onCodeComplete = { code ->
                    navController.navigate(ResetPassword(email = route.email, code = code))
                },
                onResendCode = { viewModel.resendResetCode(route.email) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<ResetPassword> { backStackEntry ->
            val route = backStackEntry.toRoute<ResetPassword>()
            val viewModel: AuthViewModel = hiltViewModel()
            val state by viewModel.resetPasswordState.collectAsStateWithLifecycle()

            ResetPasswordScreen(
                email = route.email,
                code = route.code,
                isLoading = state.isLoading,
                passwordReset = state.passwordReset,
                error = state.errorResId?.let { stringResource(it) },
                onResetPassword = viewModel::resetPassword,
                onNavigateToLogin = {
                    navController.navigate(Login) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    }
                },
                onErrorClear = viewModel::clearResetPasswordError,
            )
        }
        composable<VerifyEmail> { backStackEntry ->
            val route = backStackEntry.toRoute<VerifyEmail>()
            val viewModel: AuthViewModel = hiltViewModel()
            val state by viewModel.verifyEmailState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.verifyEmailSuccessEvent.collect {
                    navController.navigate(Dashboard) {
                        popUpTo<VerifyEmail> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            VerifyEmailScreen(
                email = route.email,
                isVerifying = state.isVerifying,
                isResending = state.isResending,
                resendCount = state.resendCount,
                error = state.errorResId?.let { stringResource(it) },
                onCodeComplete = viewModel::verifyEmail,
                onResendCode = viewModel::resendVerificationCode,
                onSkip = {
                    navController.navigate(Dashboard) {
                        popUpTo<VerifyEmail> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        // Main Flow
        composable<Dashboard> {
            DashboardScreen(
                onNavigateToPairing = { navController.navigate(Pairing) },
                onNavigateToVerifyEmail = { email -> navController.navigate(VerifyEmail(email)) },
            )
        }
        composable<Pairing> {
            PairingDialog(
                onDismiss = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() },
            )
        }
        composable<Events> { EventsScreen() }
        composable<Filters> { FiltersScreen() }
        composable<Settings> {
            SettingsScreen(
                onLogout = {
                    navController.navigate(Login) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    }
                },
            )
        }
    }
}

private fun navigateToNotificationDestination(
    navController: NavHostController,
    destination: String,
    fromAuth: Boolean
) {
    if (fromAuth) {
        // Navigate to Dashboard first to establish proper back stack
        navController.navigate(Dashboard) {
            popUpTo<Login> { inclusive = true }
        }
        // If destination is Events, navigate using bottom nav pattern
        if (destination == SkeddyFirebaseService.NAV_EVENTS) {
            navController.navigate(Events) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    } else {
        // Already in main flow — use same navigation pattern as BottomNavigationBar
        // to keep the back stack consistent
        val route: Any = when (destination) {
            SkeddyFirebaseService.NAV_EVENTS -> Events
            SkeddyFirebaseService.NAV_DASHBOARD -> Dashboard
            else -> return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}
