package com.skeddy.main.ui.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.text.format.DateFormat
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.PairingStatusResponse
import com.skeddy.main.data.remote.models.SearchStatusResponse
import com.skeddy.main.ui.theme.SkeddyMainTheme
import com.skeddy.main.ui.theme.StatusOffline
import com.skeddy.main.ui.theme.StatusOnline
import com.skeddy.main.ui.theme.StatusPending
import com.skeddy.main.util.DateFormatter

@Composable
fun DeviceStatusCard(
    pairingStatus: PairingStatusResponse?,
    searchStatus: SearchStatusResponse?,
    onPairDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_status_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            when {
                pairingStatus?.paired != true -> NotPairedContent(onPairDevice)
                searchStatus?.forceUpdate == true -> PairedContent(
                    statusColor = StatusPending,
                    statusText = stringResource(R.string.device_update_required),
                    secondaryText = stringResource(R.string.device_update_required_detail),
                    lastPingAt = searchStatus.lastPingAt,
                    testTag = "device_status_force_update",
                )
                searchStatus?.isOnline == true -> PairedContent(
                    statusColor = StatusOnline,
                    statusText = stringResource(R.string.device_online),
                    lastPingAt = searchStatus.lastPingAt,
                    testTag = "device_status_online",
                )
                else -> PairedContent(
                    statusColor = StatusOffline,
                    statusText = stringResource(R.string.device_offline),
                    lastPingAt = searchStatus?.lastPingAt,
                    testTag = "device_status_offline",
                )
            }
        }
    }
}

@Composable
private fun NotPairedContent(onPairDevice: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_status_not_paired"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.device_not_paired),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onPairDevice,
            modifier = Modifier.testTag("pair_device_button"),
        ) {
            Text(text = stringResource(R.string.pair_device))
        }
    }
}

@Composable
private fun PairedContent(
    statusColor: Color,
    statusText: String,
    lastPingAt: String?,
    testTag: String,
    secondaryText: String? = null,
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val pingTime = remember(lastPingAt, is24Hour) {
        DateFormatter.formatTime(lastPingAt, is24Hour)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        StatusIndicator(color = statusColor)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (secondaryText != null) {
                Text(
                    text = secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (pingTime != null) {
                Text(
                    text = stringResource(R.string.last_ping, pingTime),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatusIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .testTag("status_indicator"),
    )
}

// region Previews

@Preview(showBackground = true)
@Composable
private fun DeviceStatusCardNotPairedPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        DeviceStatusCard(
            pairingStatus = PairingStatusResponse(paired = false, deviceId = null),
            searchStatus = null,
            onPairDevice = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceStatusCardOnlinePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        DeviceStatusCard(
            pairingStatus = PairingStatusResponse(paired = true, deviceId = "device_1"),
            searchStatus = SearchStatusResponse(
                isActive = true,
                isOnline = true,
                lastPingAt = "2026-02-12T10:00:00Z",
            ),
            onPairDevice = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceStatusCardForceUpdatePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        DeviceStatusCard(
            pairingStatus = PairingStatusResponse(paired = true, deviceId = "device_1"),
            searchStatus = SearchStatusResponse(
                isActive = false,
                isOnline = true,
                lastPingAt = "2026-02-12T10:00:00Z",
                forceUpdate = true,
            ),
            onPairDevice = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeviceStatusCardOfflinePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        DeviceStatusCard(
            pairingStatus = PairingStatusResponse(paired = true, deviceId = "device_1"),
            searchStatus = SearchStatusResponse(
                isActive = false,
                isOnline = false,
                lastPingAt = "2026-02-12T09:00:00Z",
            ),
            onPairDevice = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

// endregion
