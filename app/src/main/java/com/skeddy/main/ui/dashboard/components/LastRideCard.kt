package com.skeddy.main.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.RideData
import com.skeddy.main.data.remote.models.RideEvent
import com.skeddy.main.ui.theme.SkeddyMainTheme
import com.skeddy.main.ui.theme.StatusOnline
import com.skeddy.main.util.DateFormatter
import java.util.Locale

@Composable
fun LastRideCard(
    ride: RideEvent,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("last_ride_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: status badge + relative time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusBadge(eventType = ride.eventType)
                RelativeTimeText(createdAt = ride.createdAt)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Payout amount
            Text(
                text = stringResource(
                    R.string.last_ride_payout_format,
                    formatPrice(ride.rideData.price),
                ),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag("last_ride_payout"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Pickup time (pre-formatted by server)
            Text(
                text = ride.rideData.pickupTime,
                style = MaterialTheme.typography.bodyMedium,
            )

            // Pickup location
            Text(
                text = ride.rideData.pickupLocation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Dropoff location
            Text(
                text = ride.rideData.dropoffLocation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Duration and distance
            Text(
                text = stringResource(
                    R.string.last_ride_duration_distance,
                    ride.rideData.duration,
                    ride.rideData.distance,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusBadge(eventType: String) {
    val isAccepted = eventType.equals("ACCEPTED", ignoreCase = true)
    val color = if (isAccepted) {
        StatusOnline
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val text = if (isAccepted) {
        stringResource(R.string.event_accepted)
    } else {
        eventType
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("last_ride_status_badge"),
    ) {
        if (isAccepted) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
private fun RelativeTimeText(createdAt: String) {
    val relativeTime = DateFormatter.relativeTime(createdAt)
    if (relativeTime != null) {
        Text(
            text = stringResource(R.string.last_ride_time_ago, relativeTime),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("last_ride_relative_time"),
        )
    }
}

/**
 * Formats a price Double into a string with exactly two decimal places.
 * Uses US locale to ensure dot as decimal separator regardless of device locale.
 */
internal fun formatPrice(price: Double): String =
    String.format(Locale.US, "%.2f", price)

// region Previews

@Preview(showBackground = true)
@Composable
private fun LastRideCardPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        LastRideCard(
            ride = RideEvent(
                id = "1",
                eventType = "ACCEPTED",
                rideData = RideData(
                    price = 25.50,
                    pickupTime = "Tomorrow \u00b7 6:05AM",
                    pickupLocation = "Maida Ter & Maida Way",
                    dropoffLocation = "East Rd & Leonardville Rd",
                    duration = "9 min",
                    distance = "3.6 mi",
                    riderName = "Kathleen",
                ),
                createdAt = "2026-02-12T14:30:00Z",
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LastRideCardLongAddressesPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        LastRideCard(
            ride = RideEvent(
                id = "2",
                eventType = "ACCEPTED",
                rideData = RideData(
                    price = 150.00,
                    pickupTime = "Today \u00b7 2:30PM",
                    pickupLocation = "123 Very Long Street Name & Another Very Long Street Name",
                    dropoffLocation = "456 Extremely Long Boulevard & Cross Street With Long Name",
                    duration = "45 min",
                    distance = "28.5 mi",
                    riderName = "Alexander",
                ),
                createdAt = "2026-02-12T14:28:00Z",
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}

// endregion
