package com.skeddy.main.ui.pairing

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.skeddy.main.HiltTestActivity
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.AuthInterceptor
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.TokenRefreshAuthenticator
import com.skeddy.main.di.NetworkModule
import com.skeddy.main.ui.settings.SettingsContent
import com.skeddy.main.ui.settings.SettingsScreen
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

// Integration tests for the device pairing flow.
// Verifies the full stack: UI (PairingDialog) -> ViewModel -> Repository -> API (MockWebServer).
@HiltAndroidTest
@UninstallModules(NetworkModule::class)
class PairingFlowIntegrationTest {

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

    private val generateCodeJson = """
        {"code":"482917","expires_at":"2026-02-17T15:05:00Z"}
    """.trimIndent()

    private val notPairedJson = """
        {"paired":false,"device_id":null}
    """.trimIndent()

    private val pairedJson = """
        {"paired":true,"device_id":"dev-1","device_model":"Samsung Galaxy A14"}
    """.trimIndent()

    private val okJson = """{"ok":true}"""

    private val profileJson = """
        {"user_id":"test-uid","email":"test@email.com","email_verified":true,"phone_number":null,"created_at":"2026-01-01T00:00:00Z"}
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

    // endregion

    // region Test 1: Generate code -> code displayed -> polling indicator shown

    @Test
    fun generateCode_displaysCodeAndPollingIndicator() {
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("pairing/generate") == true ->
                        MockResponse().setResponseCode(201).setBody(generateCodeJson)
                    request.path?.contains("pairing/status") == true ->
                        MockResponse().setResponseCode(200).setBody(notPairedJson)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            PairingDialog(
                onDismiss = {},
                onSuccess = {},
            )
        }

        // PairingDialog triggers generateCode() via LaunchedEffect on composition
        composeTestRule.waitUntil(5000) { nodeExists("pairing_code_text") }

        composeTestRule.onNodeWithTag("pairing_code_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_code_text").assertTextContains("482917")
        composeTestRule.onNodeWithTag("pairing_timer_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_waiting_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pairing_waiting_text").assertIsDisplayed()
    }

    // endregion

    // region Test 2: Polling success -> onSuccess callback triggered

    @Test
    fun pollingDetectsPairedDevice_triggersSuccessCallback() {
        var pollCount = 0

        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("pairing/generate") == true ->
                        MockResponse().setResponseCode(201).setBody(generateCodeJson)
                    request.path?.contains("pairing/status") == true -> {
                        pollCount++
                        if (pollCount >= 2) {
                            MockResponse().setResponseCode(200).setBody(pairedJson)
                        } else {
                            MockResponse().setResponseCode(200).setBody(notPairedJson)
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        var successCalled = false

        composeTestRule.setContent {
            PairingDialog(
                onDismiss = {},
                onSuccess = { successCalled = true },
            )
        }

        // Polling interval is 3s; after 2 polls (~6s+) pairing/status returns paired=true
        composeTestRule.waitUntil(15000) { successCalled }

        assertTrue(successCalled)
    }

    // endregion

    // region Test 3: Countdown timer is active after code generation

    @Test
    fun countdownTimerIsActiveAfterCodeGeneration() {
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("pairing/generate") == true ->
                        MockResponse().setResponseCode(201).setBody(generateCodeJson)
                    request.path?.contains("pairing/status") == true ->
                        MockResponse().setResponseCode(200).setBody(notPairedJson)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            PairingDialog(
                onDismiss = {},
                onSuccess = {},
            )
        }

        // Wait for code to appear with initial timer value
        composeTestRule.waitUntil(5000) { nodeExists("pairing_timer_text") }
        composeTestRule.onNodeWithTag("pairing_timer_text")
            .assertTextContains("05:00", substring = true)

        // Wait for countdown to tick at least once (>1 second)
        composeTestRule.waitUntil(5000) {
            try {
                composeTestRule.onNodeWithTag("pairing_timer_text")
                    .assertTextContains("04:5", substring = true)
                true
            } catch (_: AssertionError) {
                false
            }
        }

        // Timer has ticked — confirms countdown is running
        composeTestRule.onNodeWithTag("pairing_code_text").assertIsDisplayed()
    }

    // endregion

    // region Test 4: Unpair flow via Settings -> confirmation -> API call -> unpaired state

    @Test
    fun unpairDevice_sendsDeleteAndShowsUnpairedState() {
        mockWebServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.path?.contains("auth/me") == true ->
                        MockResponse().setResponseCode(200).setBody(profileJson)
                    request.path?.contains("pairing/status") == true ->
                        MockResponse().setResponseCode(200).setBody(pairedJson)
                    request.method == "DELETE" && request.path?.contains("pairing") == true ->
                        MockResponse().setResponseCode(200).setBody(okJson)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        composeTestRule.setContent {
            SettingsScreen(onLogout = {})
        }

        // Wait for settings to load (profile + pairing status fetched)
        composeTestRule.waitUntil(5000) { nodeExists("settings_list") }

        // Scroll to and click "Unpair Device"
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_item_unpair"))
        composeTestRule.onNodeWithTag("settings_item_unpair").performClick()

        // Confirmation dialog should appear
        composeTestRule.waitUntil(3000) { nodeExists("unpair_dialog") }
        composeTestRule.onNodeWithTag("unpair_dialog").assertIsDisplayed()

        // Confirm unpair
        composeTestRule.onNodeWithTag("unpair_confirm_button").performClick()

        // After successful DELETE /pairing, dialog closes and "Pair Device" button appears
        composeTestRule.waitUntil(5000) { nodeExists("settings_item_pair") }
        composeTestRule.onNodeWithTag("settings_item_pair").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unpair_dialog").assertDoesNotExist()
    }

    // endregion
}
