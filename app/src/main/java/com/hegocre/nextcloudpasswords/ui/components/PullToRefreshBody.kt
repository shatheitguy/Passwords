package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl
import kotlinx.coroutines.delay

/**
 * Loads the [content] again when it is pulled down, and shows a [ShieldIndicator] above it meanwhile.
 *
 * @param outcome How it ended, for the moment after [isRefreshing].
 */
@Composable
fun PullToRefreshBody(
    isRefreshing: Boolean,
    outcome: ShieldOutcome = ShieldOutcome.Done,
    onRefresh: () -> Unit = {},
    content: @Composable () -> Unit = {}
) {
    // Stays a moment longer than the loading takes, to show that the shield is closed
    var isStaying by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            isStaying = true
        } else if (isStaying) {
            delay(CLOSED_SHIELD_MILLIS)
            isStaying = false
        }
    }
    val isShown = isRefreshing || isStaying
    val state = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isShown,
        onRefresh = onRefresh,
        state = state,
        indicator = {
            PullToRefreshDefaults.IndicatorBox(
                state = state,
                isRefreshing = isShown,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = MaterialTheme.colorScheme.raisedControl,
                elevation = PullToRefreshDefaults.LoadingIndicatorElevation
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().border(RaisedControlBorder(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ShieldIndicator(
                        modifier = Modifier.size(28.dp),
                        outcome = if (isShown && !isRefreshing) outcome else null,
                        progress = if (isShown) null else ({ state.distanceFraction })
                    )
                }
            }
        }
    ) {
        content()
    }
}

private const val CLOSED_SHIELD_MILLIS = 650L
