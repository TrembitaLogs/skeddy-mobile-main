package com.skeddy.main.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RidesResponse(
    val events: List<RideEvent>,
    val total: Int,
    val limit: Int,
    val offset: Int,
)

@Serializable
data class RideEvent(
    val id: String,
    @SerialName("event_type") val eventType: String,
    @SerialName("ride_data") val rideData: RideData,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class RideData(
    val price: Double,
    @SerialName("pickup_time") val pickupTime: String,
    @SerialName("pickup_location") val pickupLocation: String,
    @SerialName("dropoff_location") val dropoffLocation: String,
    val duration: String,
    val distance: String,
    @SerialName("rider_name") val riderName: String,
)
