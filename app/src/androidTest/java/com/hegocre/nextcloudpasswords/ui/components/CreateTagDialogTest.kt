package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.ui.theme.NextcloudPasswordsTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreateTagDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val created = mutableListOf<String>()
    private var isOpen by mutableStateOf(true)

    private fun setDialog(newId: String?) = composeTestRule.setContent {
        NextcloudPasswordsTheme {
            if (isOpen) CreateTagDialog(
                tags = listOf(WORK),
                onCreateTag = { created += it; CompletableDeferred(newId) },
                onDismissRequest = { isOpen = false }
            )
        }
    }

    private fun type(label: String) = composeTestRule.onNode(hasSetTextAction()).performTextInput(label)
    private fun ok() = composeTestRule.onNodeWithText(context.getString(android.R.string.ok))

    @Test
    fun createsTagAndCloses() {
        setDialog(newId = "new")
        ok().assertIsNotEnabled()

        type(" Travel ")
        ok().performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("Travel"), created)
        assertFalse(isOpen)
    }

    @Test
    fun doesNotCreateTheSameTagTwice() {
        setDialog(newId = "new")
        composeTestRule.onNodeWithText("Work").assertIsDisplayed()

        type("work")

        composeTestRule.onNodeWithText(context.getString(R.string.error_tag_exists)).assertIsDisplayed()
        ok().assertIsNotEnabled()
    }

    @Test
    fun staysOpenWhenItFails() {
        setDialog(newId = null)

        type("Travel")
        ok().performClick()
        composeTestRule.waitForIdle()

        assertTrue(isOpen)
    }

    private companion object {
        val WORK = Tag(
            id = "1", label = "Work", color = "#0082C9",
            cseType = "none", cseKey = "", hidden = false, trashed = false
        )
    }
}
