package com.hegocre.nextcloudpasswords.data.local

import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.data.tag.Tag
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class VaultBackupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val content = VaultContent(
        passwords = emptyList(),
        folders = emptyList(),
        tags = listOf(Tag("id", "Família 家族", "#F44336", "none", "", false, false))
    )
    private val file by lazy { VaultBackup.seal(content, "correct horse é") }

    @Test
    fun opensWithItsPassword() {
        assertTrue(VaultBackup.isBackup(file))
        assertEquals(content, VaultBackup.open(file, "correct horse é"))
    }

    @Test
    fun doesNotOpenWithAnother() {
        for (password in listOf("", "correct horse", "Correct horse é")) {
            assertThrows(BackupPasswordException::class.java) { VaultBackup.open(file, password) }
        }
    }

    @Test
    fun showsNothingAndIsNeverTheSame() {
        assertFalse("Fam" in file.toString(Charsets.UTF_8))
        assertFalse(file.contentEquals(VaultBackup.seal(content, "correct horse é")))
    }

    @Test
    fun aKeyMadeOnceWorksForManyBackups() {
        val key = VaultBackup.newKey("correct horse é")
        val files = listOf(VaultBackup.seal(content, key), VaultBackup.seal(content.copy(tags = emptyList()), key))
        assertEquals(content, VaultBackup.open(files[0], "correct horse é"))
        assertEquals(emptyList<Tag>(), VaultBackup.open(files[1], "correct horse é").tags)
        assertThrows(BackupPasswordException::class.java) { VaultBackup.open(files[1], "correct horse") }
        assertFalse(files[0].contentEquals(VaultBackup.seal(content, key)))
    }

    @Test
    fun noticesChanges() {
        val text = file.toString(Charsets.UTF_8)
        val index = text.indexOf("\"content\":\"") + 40
        val changed = text.replaceRange(index, index + 1, if (text[index] == 'A') "B" else "A")
        assertThrows(BackupPasswordException::class.java) {
            VaultBackup.open(changed.toByteArray(), "correct horse é")
        }
        assertThrows(BackupFormatException::class.java) {
            VaultBackup.open(file.copyOf(file.size / 2), "correct horse é")
        }
    }

    @Test
    fun rejectsOtherFiles() {
        val text = file.toString(Charsets.UTF_8)
        for (other in listOf(
            "", "hello", "{}", "[1]", "\u0000\u0001",
            text.replace("\"version\":1", "\"version\":2"),
            // Would use up the memory of the phone, or take forever
            text.replace("\"memoryBytes\":67108864", "\"memoryBytes\":67108864000"),
            text.replace("\"operations\":3", "\"operations\":3000000")
        )) {
            assertFalse(other.take(200), VaultBackup.isBackup(other.toByteArray()))
        }
    }

    @Test
    fun writesAndReadsFiles() {
        val target = File(context.cacheDir, "test.pwbackup")
        try {
            target.writeBytes(ByteArray(file.size * 2))
            VaultBackup.write(context, target.toUri(), file)
            assertArrayEquals(file, VaultBackup.read(context, target.toUri()))
        } finally {
            target.delete()
        }
        assertThrows(IOException::class.java) { VaultBackup.read(context, target.toUri()) }
    }
}
