package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Tests for [PullToRefreshBody] and the [ShieldIndicator] that it shows. */
class PullToRefreshBodyTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var isRefreshing by mutableStateOf(false)
    private var refreshes = 0
    private var isConnected: Boolean? by mutableStateOf(null)
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun setList() = composeTestRule.setContent {
        NextcloudPasswordsTheme {
            PullToRefreshBody(
                isRefreshing = isRefreshing,
                outcome = ShieldOutcome.of(isConnected),
                onRefresh = { refreshes++; isRefreshing = true }
            ) {
                LazyColumn(Modifier.fillMaxSize()) { item { Text("Webshop") } }
            }
        }
    }

    private fun assertLoadingIsShown(isShown: Boolean) = composeTestRule
        .onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
        .assertCountEquals(if (isShown) 1 else 0)

    @Test
    fun pullingDownLoadsAgain() {
        setList()
        assertLoadingIsShown(false)

        composeTestRule.onNodeWithText("Webshop").performTouchInput { swipeDown(endY = 2000f) }

        composeTestRule.runOnIdle { assertEquals(1, refreshes) }
        assertLoadingIsShown(true)
    }

    @Test
    fun showsForAMomentThatTheServerAnswered() = assertOutcomeIsShown(true, R.string.server_connected)

    @Test
    fun showsForAMomentThatTheServerDidNotAnswer() = assertOutcomeIsShown(false, R.string.server_not_connected)

    private fun assertOutcomeIsShown(isServerConnected: Boolean, description: Int) {
        setList()
        isRefreshing = true
        composeTestRule.waitForIdle()
        assertLoadingIsShown(true)

        composeTestRule.mainClock.autoAdvance = false
        isConnected = isServerConnected
        isRefreshing = false
        composeTestRule.mainClock.advanceTimeBy(400)
        assertLoadingIsShown(false)
        composeTestRule.onNodeWithContentDescription(context.getString(description)).assertExists()

        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.onNodeWithContentDescription(context.getString(description)).assertDoesNotExist()
    }

    @Test
    fun theConnectionButtonTellsTheStateAndAsksAgain() {
        var taps = 0
        composeTestRule.setContent {
            NextcloudPasswordsTheme { ConnectionButton(isConnected = isConnected, onClick = { taps++ }) }
        }
        assertLoadingIsShown(true)

        isConnected = true
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.server_connected)).assertExists()

        isConnected = false
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.server_not_connected)).performClick()
        composeTestRule.runOnIdle { assertEquals(1, taps) }
    }
}
