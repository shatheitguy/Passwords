package com.hegocre.nextcloudpasswords.ui.components

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.R
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The way from the first page to the others. Nothing gets set up here, see LocalModeTest for that. */
class StartViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var finished = false

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)
    private fun assertShown(id: Int) = composeTestRule.onNodeWithText(string(id)).assertIsDisplayed()
    private fun click(id: Int) = composeTestRule.onNodeWithText(string(id)).performClick()
    private fun clickBack() =
        composeTestRule.onNodeWithContentDescription(string(R.string.navigation_back)).performClick()

    @Before
    fun setUp() = composeTestRule.setContent {
        NCPLoginScreen(Intent(), onLoginSuccess = { finished = true }, onLoginFailed = { finished = true })
    }

    @Test
    fun startsWithBothChoices() {
        composeTestRule.onNodeWithText(string(R.string.start_title, string(R.string.app_name))).assertIsDisplayed()
        assertShown(R.string.start_phone_title)
        assertShown(R.string.start_server_title)
        composeTestRule.onNodeWithText("v${string(R.string.version_name)} (${string(R.string.version_code)})")
            .assertIsDisplayed()
    }

    @Test
    fun opensAndLeavesTheServerPage() {
        click(R.string.start_server_title)
        assertShown(R.string.server_title)
        clickBack()
        assertShown(R.string.start_subtitle)
    }

    @Test
    fun explainsThePhoneBeforeSettingItUp() {
        click(R.string.start_server_title)
        click(R.string.server_use_phone)
        assertShown(R.string.local_setup_subtitle)
        assertShown(R.string.local_setup_warning)
        assertShown(R.string.local_setup_restore)
        assertShown(R.string.local_setup_create_passcode)
        clickBack()
        assertShown(R.string.start_subtitle)
        assertFalse(finished)
    }
}
