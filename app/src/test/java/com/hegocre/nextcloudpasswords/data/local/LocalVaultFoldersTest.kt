package com.hegocre.nextcloudpasswords.data.local

import com.hegocre.nextcloudpasswords.api.FoldersApi
import com.hegocre.nextcloudpasswords.data.folder.Folder
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVaultFoldersTest {
    private val root = FoldersApi.DEFAULT_FOLDER_UUID

    private fun folder(id: String, parent: String) = Folder(
        id = id, label = id, parent = parent, revision = "", cseType = "none", cseKey = "",
        sseType = "none", client = "", hidden = false, trashed = false, favorite = false,
        created = 0, updated = 0, edited = 0
    )

    private fun validParents(vararg folders: Folder) =
        LocalVault.withValidParents(folders.toList()).associate { it.id to it.parent }

    @Test
    fun findsFoldersAtEveryLevel() {
        val folders = listOf(folder("c", "b"), folder("b", "a"), folder("a", root), folder("x", root))
        assertEquals(setOf("a", "b", "c"), LocalVault.withDescendants("a", folders))
        assertEquals(setOf("c"), LocalVault.withDescendants("c", folders))
    }

    @Test
    fun descendantsOfFoldersInsideOfEachOther() {
        val folders = listOf(folder("a", "b"), folder("b", "a"))
        assertEquals(setOf("a", "b"), LocalVault.withDescendants("a", folders))
    }

    @Test
    fun keepsValidParents() {
        assertEquals(
            mapOf("c" to "b", "b" to "a", "a" to root),
            validParents(folder("c", "b"), folder("b", "a"), folder("a", root))
        )
    }

    @Test
    fun movesFoldersWithAMissingParentToTheTop() {
        assertEquals(mapOf("a" to root, "b" to "a"), validParents(folder("a", "gone"), folder("b", "a")))
    }

    @Test
    fun breaksCircles() {
        assertEquals(mapOf("a" to root, "b" to "a"), validParents(folder("a", "b"), folder("b", "a")))
        assertEquals(mapOf("a" to root), validParents(folder("a", "a")))
        // Not part of the circle, but leads into it
        val parents = validParents(folder("x", "a"), folder("a", "b"), folder("b", "a"))
        for (start in parents.keys) {
            var id = start
            repeat(3) { id = parents[id] ?: root }
            assertEquals(root, id)
        }
    }
}
