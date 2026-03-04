package com.skeddy.main.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FiltersResponse(
    @SerialName("min_price") val minPrice: Double,
    @SerialName("start_time") val startTime: String,
    @SerialName("working_time") val workingTime: Int,
    @SerialName("working_days") val workingDays: List<String>,
)

@Serializable
data class UpdateFiltersRequest(
    @SerialName("min_price") val minPrice: Double,
    @SerialName("start_time") val startTime: String,
    @SerialName("working_time") val workingTime: Int,
    @SerialName("working_days") val workingDays: List<String>,
)
