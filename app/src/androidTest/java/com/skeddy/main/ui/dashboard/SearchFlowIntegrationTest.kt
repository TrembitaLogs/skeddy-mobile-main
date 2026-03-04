package com.skeddy.main.ui.dashboard

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.HiltTestActivity
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.AuthInterceptor
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.TokenRefreshAuthenticator
import com.skeddy.main.di.NetworkModule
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

// Integration tests for the search control flow on the Dashboard.
// Verifies the full stack: UI (DashboardScreen) -> ViewModel -> Repository -> API (MockWebServer).
@HiltAndroidTest
@UninstallModules(NetworkModule::class)
class SearchFlowIntegrationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HiltTestActivity>()

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var authenticator: TokenRefreshAuthenticator

    @Before
    fun setup() {
        hiltRule.inject()
        tokenManager.saveTokens("test_access", "test_refresh")
        authenticator.refreshBaseUrl = mockWebServer.url("/").toString()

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

    private val pairedJson = """
        {"paired":true,"device_id":"dev-1","device_model":"Test Device"}
    """.trimIndent()

    private val okJson = """{"ok":true}"""

    private val profileJson = """
        {"user_id":"user-1","email":"test@test.com","email_verified":true,"phone_number":null,"created_at":"2026-02-17T10:00:00Z"}
    """.trimIndent()

    private val ridesEmptyJson = """
        {"events":[],"total":0,"limit":50,"offset":0}
    """.trimIndent()

    private fun searchStatusJson(isActive: Boolean, isOnline: Boolean): String = """
        {"is_active":$isActive,"is_online":$isOnline,"last_ping_at":"2026-02-17T14:00:00Z"}
    """.trimIndent()

    // endregion

    // region Helpers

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

    // Creates a dispatcher for dashboard initial load with configurable search state
    private fun dashboardDispatcher(
        isActive: Boolean,
        isOnline: Boolean,
        onSearchStart: (() -> Unit)? = null,
        onSearchStop: (() -> Unit)? = null,
    ): Dispatcher = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            return when {
                request.path?.contains("pairing/status") == true ->
                    MockResponse().setResponseCode(200).setBody(pairedJson)
                request.path?.contains("search/status") == true ->
                    MockResponse().setResponseCode(200)
                        .setBody(searchStatusJson(isActive, isOnline))
                request.path?.contains("rides/events") == true ->
                    MockResponse().setResponseCode(200).setBody(ridesEmptyJson)
                request.path?.contains("auth/me") == true ->
                    MockResponse().setResponseCode(200).setBody(profileJson)
                request.path?.contains("fcm/register") == true ->
                    MockResponse().setResponseCode(200).setBody(okJson)
                request.path?.contains("search/start") == true -> {
                    onSearchStart?.invoke()
                    MockResponse().setResponseCode(200).setBody(okJson)
                }
                request.path?.contains("search/stop") == true -> {
                    onSearchStop?.invoke()
                    MockResponse().setResponseCode(200).setBody(okJson)
                }
                else -> MockResponse().setResponseCode(404)
            }
        }
    }

    // endregion

    // region Test 1: Start search -> pending state shown

    @Test
    fun startSearch_showsPendingIndicator() {
        mockWebServer.dispatcher = dashboardDispatcher(isActive = false, isOnline = true)

        composeTestRule.setContent {
            DashboardScreen(onNavigateToPairing = {}, onNavigateToVerifyEmail = {})
        }

        // Wait for dashboard to load with search stopped state
        composeTestRule.waitUntil(5000) { nodeExists("search_status_stopped") }
        composeTestRule.onNodeWithTag("search_status_stopped").assertIsDisplayed()

        // Click Start Search
        composeTestRule.onNodeWithTag("search_toggle_button").performClick()

        // Pending indicator should appear
        composeTestRule.waitUntil(5000) { nodeExists("search_pending_indicator") }
        composeTestRule.onNodeWithTag("search_pending_indicator").assertIsDisplayed()
    }

    // endregion

    // region Test 2: Stop search -> pending state shown

    @Test
    fun stopSearch_showsPendingIndicator() {
        mockWebServer.dispatcher = dashboardDispatcher(isActive = true, isOnline = true)

        composeTestRule.setContent {
            DashboardScreen(onNavigateToPairing = {}, onNavigateToVerifyEmail = {})
        }

        // Wait for dashboard to load with active+online search state
        composeTestRule.waitUntil(5000) { nodeExists("search_status_pulsing") }
        composeTestRule.onNodeWithTag("search_status_pulsing").assertIsDisplayed()

        // Click Stop Search
        composeTestRule.onNodeWithTag("search_toggle_button").performClick()

        // Pending indicator should appear
        composeTestRule.waitUntil(5000) { nodeExists("search_pending_indicator") }
        composeTestRule.onNodeWithTag("search_pending_indicator").assertIsDisplayed()
    }

    // endregion

    // region Test 3: Start search -> refresh -> active state confirmed

    @Test
    fun startSearch_afterRefresh_showsActiveState() {
        val searchStarted = AtomicBoolean(false)

        // Initial state: search stopped. After start, subsequent status calls return active.
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("pairing/status") == true ->
                        MockResponse().setResponseCode(200).setBody(pairedJson)
                    request.path?.contains("search/start") == true -> {
                        searchStarted.set(true)
                        MockResponse().setResponseCode(200).setBody(okJson)
                    }
                    request.path?.contains("search/status") == true -> {
                        val active = searchStarted.get()
                        MockResponse().setResponseCode(200)
                            .setBody(searchStatusJson(isActive = active, isOnline = true))
                    }
                    request.path?.contains("rides/events") == true ->
                        MockResponse().setResponseCode(200).setBody(ridesEmptyJson)
                    request.path?.contains("auth/me") == true ->
                        MockResponse().setResponseCode(200).setBody(profileJson)
                    request.path?.contains("fcm/register") == true ->
                        MockResponse().setResponseCode(200).setBody(okJson)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            DashboardScreen(onNavigateToPairing = {}, onNavigateToVerifyEmail = {})
        }

        // Wait for initial load — search stopped
        composeTestRule.waitUntil(5000) { nodeExists("search_status_stopped") }

        // Click Start Search
        composeTestRule.onNodeWithTag("search_toggle_button").performClick()

        // Wait for pending state
        composeTestRule.waitUntil(5000) { nodeExists("search_pending_indicator") }

        // Trigger pull-to-refresh; now search/status returns isActive=true
        composeTestRule.onNodeWithTag("screen_dashboard")
            .performTouchInput { swipeDown() }

        // After refresh, pending clears and active+online state is shown
        composeTestRule.waitUntil(10000) { nodeExists("search_status_pulsing") }
        composeTestRule.onNodeWithTag("search_status_pulsing").assertIsDisplayed()
    }

    // endregion

    // region Test 4: Search active + device offline -> warning shown

    @Test
    fun searchActiveDeviceOffline_showsWarningState() {
        mockWebServer.dispatcher = dashboardDispatcher(isActive = true, isOnline = false)

        composeTestRule.setContent {
            DashboardScreen(onNavigateToPairing = {}, onNavigateToVerifyEmail = {})
        }

        // Wait for dashboard to load
        composeTestRule.waitUntil(5000) { nodeExists("search_control") }

        // Active + Offline should show warning indicator
        composeTestRule.waitUntil(5000) { nodeExists("search_status_warning") }
        composeTestRule.onNodeWithTag("search_status_warning").assertIsDisplayed()
    }

    // endregion
}
