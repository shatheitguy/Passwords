package com.hegocre.nextcloudpasswords.data.local

import com.hegocre.nextcloudpasswords.data.local.AutoBackup.SavedFile
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoBackupTest {
    private fun file(day: Int, number: Int = 0) = SavedFile("$day-$number", day * 100L + number, "day $day")

    @Test
    fun keepsTheLastFileOfADay() {
        assertEquals(emptyList<SavedFile>(), AutoBackup.outdated(emptyList()))
        assertEquals(emptyList<SavedFile>(), AutoBackup.outdated(listOf(file(1), file(2))))
        assertEquals(
            listOf(file(1, 0), file(1, 1)),
            AutoBackup.outdated(listOf(file(1, 0), file(1, 1), file(1, 2), file(2)))
        )
    }

    @Test
    fun keepsSevenDaysAndNeverDeletesTheNewest() {
        val files = (1..9).map { file(it) } + file(9, 1)
        assertEquals(listOf(file(1), file(2), file(9)), AutoBackup.outdated(files))
    }
}
