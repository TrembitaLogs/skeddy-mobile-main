package com.skeddy.main.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PairingCodeResponse(
    val code: String,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class PairingStatusResponse(
    val paired: Boolean,
    @SerialName("device_id") val deviceId: String?,
    @SerialName("device_model") val deviceModel: String? = null,
)
