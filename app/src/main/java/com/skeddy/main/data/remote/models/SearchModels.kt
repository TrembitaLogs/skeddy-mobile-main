package com.skeddy.main.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchStatusResponse(
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("is_online") val isOnline: Boolean,
    @SerialName("last_ping_at") val lastPingAt: String?,
    @SerialName("force_update") val forceUpdate: Boolean = false,
    val paired: Boolean = false,
)

@Serializable
data class FcmRegisterRequest(
    @SerialName("fcm_token") val fcmToken: String,
)
