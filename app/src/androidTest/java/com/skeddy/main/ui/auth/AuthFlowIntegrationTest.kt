package com.skeddy.main.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.HiltTestActivity
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.AuthInterceptor
import com.skeddy.main.data.remote.LogoutEventManager
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.TokenRefreshAuthenticator
import com.skeddy.main.di.NetworkModule
import com.skeddy.main.ui.navigation.AppNavigation
import com.skeddy.main.ui.navigation.Login
import com.skeddy.main.ui.navigation.Settings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

// Integration tests for the full authentication flow.
// Uses Hilt for DI, MockWebServer for HTTP, and ComposeTestRule for UI assertions.
@HiltAndroidTest
@UninstallModules(NetworkModule::class)
class AuthFlowIntegrationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var logoutEventManager: LogoutEventManager

    @Inject
    lateinit var authenticator: TokenRefreshAuthenticator

    @Before
    fun setup() {
        hiltRule.inject()
        tokenManager.clearTokens()
        authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

        // Grant notification permission to prevent system dialog from blocking tests
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(
                    InstrumentationRegistry.getInstrumentation().targetContext.packageName,
                    "android.permission.POST_NOTIFICATIONS"
                )
        }
    }

    @After
    fun teardown() {
        tokenManager.clearTokens()
    }

    companion object {
        val mockWebServer = MockWebServer()
    }

    // Replaces NetworkModule with MockWebServer-backed dependencies for this test class
    @Module
    @InstallIn(SingletonComponent::class)
    object TestNetworkModule {

        @Provides
        @Singleton
        fun provideJson(): Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        @Provides
        @Singleton
        fun provideOkHttpClient(
            authInterceptor: AuthInterceptor,
            tokenRefreshAuthenticator: TokenRefreshAuthenticator
        ): OkHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenRefreshAuthenticator)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        @Provides
        @Singleton
        fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
            Retrofit.Builder()
                .baseUrl(mockWebServer.url("/"))
                .client(okHttpClient)
                .addConverterFactory(
                    json.asConverterFactory("application/json; charset=UTF8".toMediaType())
                )
                .build()

        @Provides
        @Singleton
        fun provideSkeddyApi(retrofit: Retrofit): SkeddyApi =
            retrofit.create(SkeddyApi::class.java)
    }

    // region JSON response bodies

    private val loginSuccessJson = """
        {"user_id":"test-uid","access_token":"test_access","refresh_token":"test_refresh"}
    """.trimIndent()

    private val refreshSuccessJson = """
        {"user_id":"test-uid","access_token":"new_access","refresh_token":"new_refresh"}
    """.trimIndent()

    private val okJson = """{"ok":true}"""

    private val pairingStatusJson = """
        {"paired":false,"device_id":null}
    """.trimIndent()

    private val searchStatusJson = """
        {"is_active":false,"is_online":false,"last_ping_at":null}
    """.trimIndent()

    private val ridesJson = """
        {"events":[],"total":0,"limit":50,"offset":0}
    """.trimIndent()

    private val profileJson = """
        {"user_id":"test-uid","email":"test@email.com","email_verified":false,"phone_number":null,"created_at":"2026-01-01T00:00:00Z"}
    """.trimIndent()

    // endregion

    // region Dispatcher helpers

    // Responds to all standard dashboard API requests with valid JSON
    private fun defaultDashboardDispatch(request: RecordedRequest): MockResponse? {
        return when {
            request.path?.contains("pairing/status") == true ->
                MockResponse().setResponseCode(200).setBody(pairingStatusJson)
            request.path?.contains("search/status") == true ->
                MockResponse().setResponseCode(200).setBody(searchStatusJson)
            request.path?.contains("rides/events") == true ->
                MockResponse().setResponseCode(200).setBody(ridesJson)
            request.path?.contains("fcm/register") == true ->
                MockResponse().setResponseCode(200).setBody(okJson)
            else -> null
        }
    }

    // Non-throwing check for whether a node with given tag exists in the tree
    private fun nodeExists(tag: String): Boolean {
        return try {
            composeTestRule.onNodeWithTag(tag).assertExists()
            true
        } catch (_: AssertionError) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    // endregion

    // region Test 1: Successful login -> tokens saved -> dashboard shown

    @Test
    fun successfulLogin_savesTokensAndShowsDashboard() {
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path?.contains("auth/login") == true) {
                    return MockResponse().setResponseCode(200).setBody(loginSuccessJson)
                }
                return defaultDashboardDispatch(request)
                    ?: MockResponse().setResponseCode(404)
            }
        }

        composeTestRule.setContent {
            val navController = rememberNavController()
            AppNavigation(
                navController = navController,
                isLoggedIn = false,
                logoutEventManager = logoutEventManager
            )
        }

        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()

        composeTestRule.onNodeWithTag("login_email_field").performTextInput("test@email.com")
        composeTestRule.onNodeWithTag("login_password_field").performTextInput("password123")
        composeTestRule.onNodeWithTag("login_button").performClick()

        // Wait for navigation to Dashboard after successful login
        // (FCM token retrieval may add latency on emulator)
        composeTestRule.waitUntil(10000) { nodeExists("screen_dashboard") }

        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()

        assertEquals("test_access", tokenManager.getAccessToken())
        assertEquals("test_refresh", tokenManager.getRefreshToken())
    }

    // endregion

    // region Test 2: Login with invalid credentials -> error shown

    @Test
    fun loginWithInvalidCredentials_showsError() {
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("auth/login") == true ->
                        MockResponse()
                            .setResponseCode(401)
                            .setBody("""{"detail":"Invalid credentials"}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            val navController = rememberNavController()
            AppNavigation(
                navController = navController,
                isLoggedIn = false,
                logoutEventManager = logoutEventManager
            )
        }

        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()

        composeTestRule.onNodeWithTag("login_email_field").performTextInput("wrong@email.com")
        composeTestRule.onNodeWithTag("login_password_field").performTextInput("wrongpass1")
        composeTestRule.onNodeWithTag("login_button").performClick()

        composeTestRule.waitUntil(5000) { nodeExists("login_error_message") }

        composeTestRule.onNodeWithTag("login_error_message").assertIsDisplayed()

        // Tokens should NOT be saved on failed login
        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
    }

    // endregion

    // region Test 3: Token refresh on 401 -> request retried

    @Test
    fun tokenRefreshOnExpiredToken_retriesRequestAndSavesNewTokens() {
        tokenManager.saveTokens("old_access", "old_refresh")

        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val authHeader = request.getHeader("Authorization")

                // Refresh endpoint always succeeds
                if (request.path?.contains("auth/refresh") == true) {
                    return MockResponse().setResponseCode(200).setBody(refreshSuccessJson)
                }

                if (request.path?.contains("fcm/register") == true) {
                    return MockResponse().setResponseCode(200).setBody(okJson)
                }

                // Protected endpoints: 401 for old token, 200 for new token
                return when {
                    request.path?.contains("pairing/status") == true ->
                        if (authHeader == "Bearer old_access") MockResponse().setResponseCode(401)
                        else MockResponse().setResponseCode(200).setBody(pairingStatusJson)
                    request.path?.contains("search/status") == true ->
                        if (authHeader == "Bearer old_access") MockResponse().setResponseCode(401)
                        else MockResponse().setResponseCode(200).setBody(searchStatusJson)
                    request.path?.contains("rides/events") == true ->
                        if (authHeader == "Bearer old_access") MockResponse().setResponseCode(401)
                        else MockResponse().setResponseCode(200).setBody(ridesJson)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            val navController = rememberNavController()
            AppNavigation(
                navController = navController,
                isLoggedIn = true,
                logoutEventManager = logoutEventManager
            )
        }

        // Wait for token refresh to complete (authenticator saves new tokens)
        composeTestRule.waitUntil(10000) {
            tokenManager.getAccessToken() == "new_access"
        }

        // Dashboard should still be displayed (not redirected to Login)
        composeTestRule.onNodeWithTag("screen_dashboard").assertIsDisplayed()

        assertEquals("new_access", tokenManager.getAccessToken())
        assertEquals("new_refresh", tokenManager.getRefreshToken())
    }

    // endregion

    // region Test 4: Token refresh failure -> logout -> login screen

    @Test
    fun tokenRefreshFailure_clearsTokensAndShowsLoginScreen() {
        tokenManager.saveTokens("expired_access", "expired_refresh")

        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    // Refresh also fails
                    request.path?.contains("auth/refresh") == true ->
                        MockResponse()
                            .setResponseCode(401)
                            .setBody("""{"detail":"Invalid refresh token"}""")
                    // All protected endpoints return 401
                    request.path?.contains("pairing/status") == true ->
                        MockResponse().setResponseCode(401)
                    request.path?.contains("search/status") == true ->
                        MockResponse().setResponseCode(401)
                    request.path?.contains("rides/events") == true ->
                        MockResponse().setResponseCode(401)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            val navController = rememberNavController()
            AppNavigation(
                navController = navController,
                isLoggedIn = true,
                logoutEventManager = logoutEventManager
            )
        }

        // Wait for logout event to trigger navigation to Login
        composeTestRule.waitUntil(10000) { nodeExists("screen_login") }

        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()

        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
    }

    // endregion

    // region Test 5: Logout -> tokens cleared -> login screen

    @Test
    fun logout_clearsTokensAndShowsLoginScreen() {
        tokenManager.saveTokens("active_access", "active_refresh")

        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("auth/me") == true ->
                        MockResponse().setResponseCode(200).setBody(profileJson)
                    request.path?.contains("auth/logout") == true ->
                        MockResponse().setResponseCode(200).setBody(okJson)
                    else -> defaultDashboardDispatch(request)
                        ?: MockResponse().setResponseCode(404)
                }
            }
        }

        lateinit var navController: NavHostController

        composeTestRule.setContent {
            navController = rememberNavController()
            AppNavigation(
                navController = navController,
                isLoggedIn = true,
                logoutEventManager = logoutEventManager
            )
        }

        // Navigate from Dashboard to Settings
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread { navController.navigate(Settings) }
        composeTestRule.waitForIdle()

        // Wait for settings list to appear (data loaded)
        composeTestRule.waitUntil(5000) { nodeExists("settings_list") }

        // Scroll to logout button and click it
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_item_logout"))
        composeTestRule.onNodeWithTag("settings_item_logout").performClick()

        // Wait for navigation to Login after logout completes
        composeTestRule.waitUntil(5000) { nodeExists("screen_login") }

        composeTestRule.onNodeWithTag("screen_login").assertIsDisplayed()

        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
    }

    // endregion
}
