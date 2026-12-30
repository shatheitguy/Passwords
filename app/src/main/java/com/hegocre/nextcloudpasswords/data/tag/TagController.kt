package com.hegocre.nextcloudpasswords.data.tag

import android.content.Context
import com.hegocre.nextcloudpasswords.api.ApiController
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import com.hegocre.nextcloudpasswords.utils.common.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps the tags of the server in the [AppDatabase]. */
class TagController private constructor(context: Context) {
    private val tagDao = AppDatabase.getInstance(context).tagDao
    private val apiController = ApiController.getInstance(context)

    // One at a time: a slow sync that ends after a newer one would bring back what was changed since
    private val syncMutex = Mutex()

    /** Returns whether the tags could be obtained. */
    suspend fun syncTags(): Boolean = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val result = apiController.listTags()
            if (result is Result.Success) tagDao.replaceTags(result.data)
            result is Result.Success
        }
    }

    fun getTags(): Flow<List<Tag>> = tagDao.fetchAllTags()

    companion object {
        private var instance: TagController? = null

        fun getInstance(context: Context): TagController = synchronized(this) {
            instance ?: TagController(context).also { instance = it }
        }
    }
}
