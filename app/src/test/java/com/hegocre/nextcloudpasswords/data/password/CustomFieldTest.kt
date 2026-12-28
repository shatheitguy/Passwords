package com.hegocre.nextcloudpasswords.data.password

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test for [CustomField.isSensitive], which decides whether a custom field value
 * must be flagged as sensitive when copied to the clipboard, and for [CustomField.listFrom].
 */
class CustomFieldTest {
    private fun field(type: String) = CustomField(label = "label", type = type, value = "value")

    @Test
    fun secretFieldIsSensitive() {
        assertTrue(field(CustomField.TYPE_SECRET).isSensitive)
    }

    @Test
    fun nonSecretFieldsAreNotSensitive() {
        assertFalse(field(CustomField.TYPE_TEXT).isSensitive)
        assertFalse(field(CustomField.TYPE_EMAIL).isSensitive)
        assertFalse(field(CustomField.TYPE_URL).isSensitive)
        assertFalse(field(CustomField.TYPE_FILE).isSensitive)
        assertFalse(field(CustomField.TYPE_DATA).isSensitive)
    }

    @Test
    fun readsWhatTheIphoneAppWrites() {
        val fields = listOf(field(CustomField.TYPE_TEXT), field(CustomField.TYPE_DATA).copy(value = "{\"a\":1}"))
        assertEquals(fields, CustomField.listFrom(Json.encodeToString(fields)))
        assertEquals(emptyList<CustomField>(), CustomField.listFrom("[]"))
        assertEquals(emptyList<CustomField>(), CustomField.listFrom(""))
    }

    @Test
    fun oneBadFieldDoesNotHideTheOthers() {
        val json = """[{"label":"PIN","type":"secret","value":null}, null, {"label":"x"},
            {"id":7,"label":"label","type":"text","value":"value"}]"""
        assertEquals(listOf(field(CustomField.TYPE_TEXT)), CustomField.listFrom(json))
        for (other in listOf("null", "5", "[", "\"text\"")) {
            assertEquals(emptyList<CustomField>(), CustomField.listFrom(other))
        }
    }

    @Test
    fun readsTheFormOfOldServers() {
        val json = """{"PIN":{"type":"secret","value":"1"},"_client":{"type":"text","value":"2"},"bad":{}}"""
        assertEquals(
            listOf(CustomField("PIN", "secret", "1"), CustomField("client", "data", "2")),
            CustomField.listFrom(json)
        )
    }

    @Test
    fun unknownTypeIsNotSensitive() {
        assertFalse(field("something-else").isSensitive)
    }
}
