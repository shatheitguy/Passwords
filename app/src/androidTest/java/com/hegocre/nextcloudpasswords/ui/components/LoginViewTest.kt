package com.hegocre.nextcloudpasswords.ui.components

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/**
 * Tests for [LoginView] URL validation. Only the rejecting branches are
 * exercised: a valid URL would launch the real WebLoginActivity/WebView.
 */
class LoginViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private var loginSucceeded = false
    private var loginFailed = false

    private fun setLoginView() {
        composeTestRule.setContent {
            NextcloudPasswordsTheme {
                LoginView(
                    loginIntent = Intent(),
                    onLoginSuccess = { loginSucceeded = true },
                    onLoginFailed = { loginFailed = true }
                )
            }
        }
    }

    private fun captionText(): String =
        "${context.getString(R.string.example)}: cloud.example.com"

    private fun clickLogin() {
        composeTestRule.onNodeWithText(context.getString(R.string.action_continue))
            .performClick()
    }

    @Test
    fun showsServerAddressFieldAndCaption() {
        setLoginView()

        composeTestRule.onNodeWithText(context.getString(R.string.server_address))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(captionText()).assertIsDisplayed()
    }

    @Test
    fun pastedHttpsIsNotShownTwice() {
        setLoginView()

        composeTestRule.onNode(hasSetTextAction()).performTextInput(" https://cloud.example.com/nextcloud")

        composeTestRule.onNode(hasSetTextAction())
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.EditableText, AnnotatedString("cloud.example.com/nextcloud")
                )
            )
    }

    @Test
    fun blankUrlShowsEmptyErrorInsteadOfCaption() {
        setLoginView()

        clickLogin()

        composeTestRule.onNodeWithText(context.getString(R.string.error_url_cannot_be_empty))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(captionText()).assertDoesNotExist()
        assertFalse(loginSucceeded)
        assertFalse(loginFailed)
    }

    @Test
    fun httpUrlShowsMustStartWithHttpsError() {
        setLoginView()

        composeTestRule.onNode(hasSetTextAction()).performTextInput("http://cloud.example.com")
        // (onNode is a member of the compose rule)
        clickLogin()

        composeTestRule.onNodeWithText(context.getString(R.string.error_url_must_start_https))
            .assertIsDisplayed()
        assertFalse(loginSucceeded)
        assertFalse(loginFailed)
    }
}
