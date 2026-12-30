package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import com.hegocre.nextcloudpasswords.data.password.Password
import org.junit.Rule
import org.junit.Test

class ItemListTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun password(label: String) = Password(
        id = label, label = label, username = "", password = "p", url = "", notes = "", customFields = "[]",
        status = 0, statusCode = "GOOD", hash = "", folder = "", revision = "", share = null, shared = false,
        cseType = "none", cseKey = "", sseType = "", client = "", hidden = false, trashed = false,
        favorite = false, editable = true, edited = 0, created = 0, updated = 0
    )

    private var passwords by mutableStateOf(List(40) { password("Entry %02d".format(it)) })

    @Test
    fun aNewFirstEntryIsShown() {
        composeTestRule.setContent { MixedLazyColumn(passwords = passwords) }
        composeTestRule.onNodeWithText("Entry 00").assertIsDisplayed()

        passwords = listOf(password("Apple")) + passwords

        composeTestRule.onNodeWithText("Apple").assertIsDisplayed()
    }

    @Test
    fun aScrolledListKeepsItsPlace() {
        composeTestRule.setContent { MixedLazyColumn(passwords = passwords) }
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        composeTestRule.onNodeWithText("Entry 20").assertIsDisplayed()

        passwords = listOf(password("Apple")) + passwords

        composeTestRule.onNodeWithText("Entry 20").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apple").assertIsNotDisplayed()
    }
}
