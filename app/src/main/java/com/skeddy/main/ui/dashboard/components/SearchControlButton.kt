package com.skeddy.main.ui.dashboard.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.skeddy.main.R
import com.skeddy.main.ui.dashboard.SearchAction
import com.skeddy.main.ui.theme.SkeddyMainTheme
import com.skeddy.main.ui.theme.StatusOnline
import com.skeddy.main.ui.theme.StatusPending
import com.skeddy.main.ui.theme.StatusStopped

@Composable
fun SearchControlButton(
    isSearching: Boolean,
    isOnline: Boolean,
    isPaired: Boolean,
    isPending: Boolean,
    pendingAction: SearchAction?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_control"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            // Status row
            SearchStatusRow(
                isSearching = isSearching,
                isOnline = isOnline,
                isPaired = isPaired,
                isPending = isPending,
                pendingAction = pendingAction,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Toggle button
            Button(
                onClick = onToggle,
                enabled = isPaired && !isPending,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_toggle_button"),
            ) {
                Text(
                    text = if (isSearching) {
                        stringResource(R.string.search_stop)
                    } else {
                        stringResource(R.string.search_start)
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchStatusRow(
    isSearching: Boolean,
    isOnline: Boolean,
    isPaired: Boolean,
    isPending: Boolean,
    pendingAction: SearchAction?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_status_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            isPending -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(12.dp)
                        .testTag("search_pending_indicator"),
                    strokeWidth = 2.dp,
                    color = StatusPending,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (pendingAction == SearchAction.START) {
                        stringResource(R.string.search_starting)
                    } else {
                        stringResource(R.string.search_stopping)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = StatusPending,
                )
            }

            !isPaired -> {
                Text(
                    text = "\u2014",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("search_no_device_dash"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.device_not_connected),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            isSearching && isOnline -> {
                PulsingStatusIndicator(color = StatusOnline)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.search_status_searching),
                    style = MaterialTheme.typography.bodyLarge,
                    color = StatusOnline,
                )
            }

            isSearching -> {
                StaticStatusIndicator(
                    color = StatusPending,
                    testTag = "search_status_warning",
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.search_status_active_offline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = StatusPending,
                )
            }

            else -> {
                StaticStatusIndicator(
                    color = StatusStopped,
                    testTag = "search_status_stopped",
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.search_status_stopped),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PulsingStatusIndicator(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    StaticStatusIndicator(
        color = color.copy(alpha = alpha),
        testTag = "search_status_pulsing",
    )
}

@Composable
private fun StaticStatusIndicator(
    color: Color,
    testTag: String,
) {
    Spacer(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .testTag(testTag),
    )
}

// region Previews

@Preview(showBackground = true)
@Composable
private fun SearchControlActiveOnlinePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = true,
            isOnline = true,
            isPaired = true,
            isPending = false,
            pendingAction = null,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchControlActiveOfflinePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = true,
            isOnline = false,
            isPaired = true,
            isPending = false,
            pendingAction = null,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchControlStoppedPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = false,
            isOnline = false,
            isPaired = true,
            isPending = false,
            pendingAction = null,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchControlNoDevicePreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = false,
            isOnline = false,
            isPaired = false,
            isPending = false,
            pendingAction = null,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchControlPendingStartPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = false,
            isOnline = false,
            isPaired = true,
            isPending = true,
            pendingAction = SearchAction.START,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchControlPendingStopPreview() {
    SkeddyMainTheme(dynamicColor = false) {
        SearchControlButton(
            isSearching = true,
            isOnline = true,
            isPaired = true,
            isPending = true,
            pendingAction = SearchAction.STOP,
            onToggle = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

// endregion
