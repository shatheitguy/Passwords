package com.hegocre.nextcloudpasswords.data.folder

import android.content.Context
import com.hegocre.nextcloudpasswords.api.ApiController
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import com.hegocre.nextcloudpasswords.utils.common.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Class used to manage the folders cache and make requests to the [ApiController] folder methods.
 * This is a Singleton class and will have only one instance.
 *
 * @param context Context of the application
 */
class FolderController private constructor(context: Context) {
    private val folderDatabase = AppDatabase.getInstance(context)
    private val apiController = ApiController.getInstance(context)

    // One at a time: a slow sync that ends after a newer one would bring back what was changed since
    private val syncMutex = Mutex()

    /**
     * Sync the folders obtained from the [ApiController] with the cached ones.
     *
     * @return Whether they could be obtained.
     */
    suspend fun syncFolders(): Boolean = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val result = apiController.listFolders()
            if (result is Result.Success) {
                val savedFoldersSet = folderDatabase.folderDao.fetchAllFoldersId().toHashSet()
                for (folder in result.data) {
                    val oldRevision = folderDatabase.folderDao.getFolderRevision(folder.id)
                    if (oldRevision == null || oldRevision != folder.revision) {
                        folderDatabase.folderDao.insertFolder(folder)
                    }
                    savedFoldersSet.remove(folder.id)
                }
                for (id in savedFoldersSet) {
                    folderDatabase.folderDao.deleteFolder(id)
                }
                true
            } else false
        }
    }

    fun getFolders(): Flow<List<Folder>> =
        folderDatabase.folderDao.fetchAllFolders()

    companion object {
        private var instance: FolderController? = null

        /**
         * Get the instance of the [FolderController], and create it if null.
         *
         * @param context Context of the application.
         * @return The instance of the controller.
         */
        fun getInstance(context: Context): FolderController {
            synchronized(this) {
                var tempInstance = instance

                if (tempInstance == null) {
                    tempInstance = FolderController(context)
                    instance = tempInstance
                }

                return tempInstance
            }
        }
    }
}