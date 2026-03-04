package com.skeddy.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.util.Consumer
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.LogoutEventManager
import com.skeddy.main.fcm.SkeddyFirebaseService
import com.skeddy.main.ui.navigation.AppNavigation
import com.skeddy.main.ui.navigation.BottomNavigationBar
import com.skeddy.main.ui.navigation.topLevelRoutes
import com.skeddy.main.ui.theme.SkeddyMainTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var logoutEventManager: LogoutEventManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkeddyMainTheme {
                val navController = rememberNavController()

                // Pending notification destination: read from intent on fresh start only
                var pendingDestination by rememberSaveable {
                    mutableStateOf(
                        if (savedInstanceState == null) {
                            intent?.getStringExtra(SkeddyFirebaseService.EXTRA_NAVIGATE_TO)
                        } else {
                            null
                        }
                    )
                }

                // Handle new intents when app is already running (singleTop)
                DisposableEffect(Unit) {
                    val listener = Consumer<Intent> { newIntent ->
                        newIntent.getStringExtra(SkeddyFirebaseService.EXTRA_NAVIGATE_TO)?.let {
                            pendingDestination = it
                        }
                    }
                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                val showBottomBar = currentDestination?.let { dest ->
                    topLevelRoutes.any { dest.hasRoute(it.route::class) }
                } ?: false

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomBar) {
                            BottomNavigationBar(navController = navController)
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        AppNavigation(
                            navController = navController,
                            isLoggedIn = tokenManager.isLoggedIn(),
                            logoutEventManager = logoutEventManager,
                            pendingDestination = pendingDestination,
                            onDestinationConsumed = { pendingDestination = null }
                        )
                    }
                }
            }
        }
    }
}
