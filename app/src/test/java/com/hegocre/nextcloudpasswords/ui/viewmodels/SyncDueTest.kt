package com.hegocre.nextcloudpasswords.ui.viewmodels

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncDueTest {
    @Test
    fun openingTheAppAgainAfterAMinuteLooksForChanges() =
        assertTrue(PasswordsViewModel.isSyncDue(lastSync = 1_000, now = 61_000))

    @Test
    fun switchingBackQuicklyDoesNotSyncAgain() =
        assertFalse(PasswordsViewModel.isSyncDue(lastSync = 1_000, now = 60_999))

    @Test
    fun theFirstSyncIsLeftToTheLogin() =
        assertFalse(PasswordsViewModel.isSyncDue(lastSync = null, now = 61_000))
}
