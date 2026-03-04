package com.skeddy.main.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.skeddy.main.R
import com.skeddy.main.data.remote.models.RideEvent

@Composable
fun EventsScreen(
    viewModel: EventsViewModel = hiltViewModel(),
) {
    val rides = viewModel.rides.collectAsLazyPagingItems()
    EventsContent(rides = rides)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventsContent(
    rides: LazyPagingItems<RideEvent>,
) {
    var isUserRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(rides.loadState.refresh) {
        if (rides.loadState.refresh !is LoadState.Loading) {
            isUserRefreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isUserRefreshing,
        onRefresh = {
            isUserRefreshing = true
            rides.refresh()
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_events"),
    ) {
        val showInitialLoading = rides.loadState.refresh is LoadState.Loading &&
            rides.itemCount == 0 && !isUserRefreshing
        val showRefreshError = rides.loadState.refresh is LoadState.Error &&
            rides.itemCount == 0
        val showEmptyState = rides.itemCount == 0 &&
            rides.loadState.refresh is LoadState.NotLoading

        when {
            showInitialLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.testTag("events_initial_loading"),
                    )
                }
            }

            showRefreshError -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.testTag("events_error_state"),
                    ) {
                        Text(
                            text = stringResource(R.string.error_unknown),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { rides.retry() },
                            modifier = Modifier.testTag("events_retry_button"),
                        ) {
                            Text(text = stringResource(R.string.retry))
                        }
                    }
                }
            }

            showEmptyState -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.no_events),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("events_empty_state"),
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("events_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        count = rides.itemCount,
                        key = rides.itemKey { it.id },
                    ) { index ->
                        rides[index]?.let { ride ->
                            EventCard(ride = ride)
                        }
                    }

                    // Loading indicator for infinite scroll (append)
                    if (rides.loadState.append is LoadState.Loading) {
                        item(key = "append_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.testTag("events_append_loading"),
                                )
                            }
                        }
                    }

                    // Error on append with retry
                    if (rides.loadState.append is LoadState.Error) {
                        item(key = "append_error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(R.string.error_unknown),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("events_append_error_text"),
                                )
                                TextButton(
                                    onClick = { rides.retry() },
                                    modifier = Modifier.testTag("events_append_retry"),
                                ) {
                                    Text(text = stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
