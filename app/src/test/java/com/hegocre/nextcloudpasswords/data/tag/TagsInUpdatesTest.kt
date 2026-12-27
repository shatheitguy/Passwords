package com.hegocre.nextcloudpasswords.data.tag

import com.hegocre.nextcloudpasswords.data.password.Password
import com.hegocre.nextcloudpasswords.data.password.toUpdatedPassword
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The server keeps the tags of an entry when an update doesn't have any. */
class TagsInUpdatesTest {
    private val password = Password(
        id = "id", label = "Nextcloud", username = "", password = "secret", url = "", notes = "",
        customFields = "[]", status = 0, statusCode = "GOOD", hash = "", folder = "", revision = "1",
        share = null, shared = false, cseType = "none", cseKey = "", sseType = "none", client = "",
        hidden = false, trashed = false, favorite = false, editable = true, edited = 0, created = 0,
        updated = 0, tags = listOf("a")
    )

    private fun sentTags(tags: List<String>?): JsonElement? =
        Json.parseToJsonElement(Json.encodeToString(password.toUpdatedPassword(tags = tags))).jsonObject["tags"]

    @Test
    fun otherChangesDoNotMentionTags() {
        val update = Json.encodeToString(password.toUpdatedPassword(favorite = true))

        assertNull(Json.parseToJsonElement(update).jsonObject["tags"])
    }

    @Test
    fun newTagsAreSent() {
        assertEquals("[\"a\",\"b\"]", sentTags(listOf("a", "b")).toString())
    }

    @Test
    fun removingAllTagsSendsAnEmptyId() {
        assertEquals("[\"\"]", sentTags(emptyList()).toString())
    }
}
