package com.skeddy.main.data.remote

import com.skeddy.main.data.remote.models.AuthResponse
import com.skeddy.main.data.remote.models.ChangePasswordRequest
import com.skeddy.main.data.remote.models.DeleteAccountRequest
import com.skeddy.main.data.remote.models.FcmRegisterRequest
import com.skeddy.main.data.remote.models.FiltersResponse
import com.skeddy.main.data.remote.models.LoginRequest
import com.skeddy.main.data.remote.models.OkResponse
import com.skeddy.main.data.remote.models.PairingCodeResponse
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.ProfileResponse
import com.skeddy.main.data.remote.models.RefreshRequest
import com.skeddy.main.data.remote.models.RegisterRequest
import com.skeddy.main.data.remote.models.RequestResetRequest
import com.skeddy.main.data.remote.models.ResetPasswordRequest
import com.skeddy.main.data.remote.models.RidesResponse
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.data.remote.models.UpdateFiltersRequest
import com.skeddy.main.data.remote.models.UpdatePhoneRequest
import com.skeddy.main.data.remote.models.VerifyEmailRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface SkeddyApi {

    // Auth

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("auth/logout")
    suspend fun logout(): OkResponse

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshRequest): AuthResponse

    @POST("auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): OkResponse

    @POST("auth/request-reset")
    suspend fun requestPasswordReset(@Body request: RequestResetRequest): OkResponse

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): OkResponse

    @POST("auth/verify-email")
    suspend fun verifyEmail(@Body request: VerifyEmailRequest): OkResponse

    @POST("auth/resend-verification")
    suspend fun resendVerification(): OkResponse

    @GET("auth/me")
    suspend fun getProfile(): ProfileResponse

    @PUT("auth/phone")
    suspend fun updatePhone(@Body request: UpdatePhoneRequest): OkResponse

    @HTTP(method = "DELETE", path = "auth/account", hasBody = true)
    suspend fun deleteAccount(@Body request: DeleteAccountRequest): OkResponse

    // FCM

    @POST("fcm/register")
    suspend fun registerFcm(@Body request: FcmRegisterRequest): OkResponse

    // Pairing

    @POST("pairing/generate")
    suspend fun generatePairingCode(): PairingCodeResponse

    @GET("pairing/status")
    suspend fun getPairingStatus(): PairingStatusResponse

    @DELETE("pairing")
    suspend fun unpair(): OkResponse

    // Filters

    @GET("filters")
    suspend fun getFilters(): FiltersResponse

    @PUT("filters")
    suspend fun updateFilters(@Body request: UpdateFiltersRequest): OkResponse

    // Search

    @POST("search/start")
    suspend fun startSearch(): OkResponse

    @POST("search/stop")
    suspend fun stopSearch(): OkResponse

    @GET("search/status")
    suspend fun getSearchStatus(): SearchStatusResponse

    // Rides

    @GET("rides/events")
    suspend fun getRides(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("since") since: String? = null,
    ): RidesResponse
}
