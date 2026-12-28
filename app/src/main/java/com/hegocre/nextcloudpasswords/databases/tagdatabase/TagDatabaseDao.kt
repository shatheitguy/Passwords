package com.hegocre.nextcloudpasswords.databases.tagdatabase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.hegocre.nextcloudpasswords.data.tag.Tag
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDatabaseDao {
    @Query("SELECT * FROM tags")
    fun fetchAllTags(): Flow<List<Tag>>

    @Query("SELECT * FROM tags")
    suspend fun getTags(): List<Tag>

    @Insert
    suspend fun insertTags(tags: List<Tag>)

    @Query("DELETE FROM tags")
    suspend fun deleteDatabase()

    @Transaction
    suspend fun replaceTags(tags: List<Tag>) {
        deleteDatabase()
        insertTags(tags)
    }
}
