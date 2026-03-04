package com.skeddy.main.data.repository

import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.PairingCodeResponse
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

// Handles device pairing operations: status, code generation, and unpairing.
@Singleton
class PairingRepository @Inject constructor(
    private val api: SkeddyApi,
) {

    suspend fun getStatus(): Result<PairingStatusResponse> = safeApiCall {
        api.getPairingStatus()
    }

    suspend fun generateCode(): Result<PairingCodeResponse> = safeApiCall {
        api.generatePairingCode()
    }

    suspend fun unpair(): Result<Unit> = safeApiCall {
        api.unpair()
    }.map { }
}
