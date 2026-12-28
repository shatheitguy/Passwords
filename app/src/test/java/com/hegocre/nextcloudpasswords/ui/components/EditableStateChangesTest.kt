package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import com.hegocre.nextcloudpasswords.data.otp.OTP
import com.hegocre.nextcloudpasswords.data.password.CustomField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditableStateChangesTest {
    private val saverScope = SaverScope { true }

    @Suppress("UNCHECKED_CAST")
    private fun <T> T.restoredBy(saver: Saver<T, *>): T {
        val anySaver = saver as Saver<T, Any>
        val saved = with(anySaver) { saverScope.save(this@restoredBy) }!!
        return anySaver.restore(saved)!!
    }

    @Test
    fun untouchedPasswordHasNoChanges() {
        assertFalse(EditablePasswordState(null).hasChanges())
    }

    @Test
    fun editedPasswordHasChanges() {
        val state = EditablePasswordState(null)

        state.label.setTextAndPlaceCursorAtEnd("Nextcloud")

        assertTrue(state.hasChanges())
    }

    @Test
    fun passwordEditedBackToOriginalHasNoChanges() {
        val state = EditablePasswordState(null)

        state.label.setTextAndPlaceCursorAtEnd("Nextcloud")
        state.label.setTextAndPlaceCursorAtEnd("")

        assertFalse(state.hasChanges())
    }

    @Test
    fun addedCustomFieldIsAChange() {
        val state = EditablePasswordState(null)

        state.customFields.add(EditableCustomField(CustomField.TYPE_SECRET, "PIN", "1234"))

        assertTrue(state.hasChanges())
    }

    @Test
    fun oneTimePasswordIsKeptInACustomField() {
        val state = EditablePasswordState(null)

        state.otp = OTP("GEZDGNBVGY3TQOJQ")
        assertTrue(state.hasChanges())
        assertTrue(state.customFieldsJson.contains("client.ios.otp"))
        assertEquals("GEZDGNBVGY3TQOJQ", state.restoredBy(EditablePasswordState.Saver).otp?.secret)

        state.otp = OTP("MFRGGZDFMZTWQ2LK")
        assertEquals(1, state.customFields.size)

        state.otp = null
        assertFalse(state.hasChanges())
    }

    @Test
    fun customFieldNeedsANameAndAValue() {
        val state = EditablePasswordState(null).apply {
            label.setTextAndPlaceCursorAtEnd("Nextcloud")
            password.setTextAndPlaceCursorAtEnd("secret")
            customFields.add(EditableCustomField(CustomField.TYPE_TEXT))
        }
        assertFalse(state.isValid())

        state.customFields[0].label.setTextAndPlaceCursorAtEnd("PIN")
        assertFalse(state.isValid())

        state.customFields[0].value.setTextAndPlaceCursorAtEnd("1234")
        assertTrue(state.isValid())
    }

    @Test
    fun pickedTagsAreKept() {
        val state = EditablePasswordState(null).apply { tags = listOf("a", "b") }

        assertTrue(state.hasChanges())
        assertEquals(listOf("a", "b"), state.restoredBy(EditablePasswordState.Saver).tags)
    }

    @Test
    fun restoredPasswordKeepsItsChanges() {
        val state = EditablePasswordState(null).apply { username.setTextAndPlaceCursorAtEnd("admin") }

        val restored = state.restoredBy(EditablePasswordState.Saver)

        assertTrue(restored.hasChanges())
    }

    @Test
    fun restoredUntouchedPasswordHasNoChanges() {
        val restored = EditablePasswordState(null).restoredBy(EditablePasswordState.Saver)

        assertFalse(restored.hasChanges())
    }

    @Test
    fun defaultFolderOfNewPasswordIsNotAChange() {
        assertFalse(EditablePasswordState(null, defaultFolder = "work-folder-id").hasChanges())
    }

    @Test
    fun defaultParentOfNewFolderIsNotAChange() {
        assertFalse(EditableFolderState(null, defaultParent = "work-folder-id").hasChanges())
    }

    @Test
    fun untouchedFolderHasNoChanges() {
        assertFalse(EditableFolderState(null).hasChanges())
    }

    @Test
    fun editedFolderHasChanges() {
        val state = EditableFolderState(null)

        state.favorite = true

        assertTrue(state.hasChanges())
    }

    @Test
    fun restoredFolderKeepsItsChanges() {
        val state = EditableFolderState(null).apply { label.setTextAndPlaceCursorAtEnd("Work") }

        val restored = state.restoredBy(EditableFolderState.Saver)

        assertTrue(restored.hasChanges())
    }
}
