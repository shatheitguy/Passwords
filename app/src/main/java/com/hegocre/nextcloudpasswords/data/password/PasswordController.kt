package com.hegocre.nextcloudpasswords.data.password

import android.content.Context
import com.hegocre.nextcloudpasswords.api.ApiController
import com.hegocre.nextcloudpasswords.databases.AppDatabase
import com.hegocre.nextcloudpasswords.utils.common.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Class used to manage the passwords cache and make requests to the [ApiController] password methods.
 * This is a Singleton class and will have only one instance.
 *
 * @param context Context of the application
 */
class PasswordController private constructor(context: Context) {
    private val passwordDatabase = AppDatabase.getInstance(context)
    private val apiController = ApiController.getInstance(context)

    // One at a time: a slow sync that ends after a newer one would bring back what was changed since
    private val syncMutex = Mutex()

    /**
     * Sync the passwords obtained from the [ApiController] with the cached ones.
     *
     * @return Whether they could be obtained.
     */
    suspend fun syncPasswords(): Boolean = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val result = apiController.listPasswords()
            val trashedResult = apiController.listTrashedPasswords()
            if (result is Result.Success && trashedResult is Result.Success) {
                val savedPasswords = passwordDatabase.passwordDao.fetchAllPasswords().first()
                    .associateByTo(HashMap()) { it.id }
                for (password in result.data.plus(trashedResult.data)) {
                    // Tags and the security status can change without a new revision
                    if (savedPasswords.remove(password.id) != password) {
                        passwordDatabase.passwordDao.insertPassword(password)
                    }
                }
                for (id in savedPasswords.keys) {
                    passwordDatabase.passwordDao.deletePassword(id)
                }
                true
            } else false
        }
    }

    fun getPasswords(): Flow<List<Password>> =
        passwordDatabase.passwordDao.fetchAllPasswords()

    companion object {
        private var instance: PasswordController? = null

        /**
         * Get the instance of the [PasswordController], and create it if null.
         *
         * @param context Context of the application.
         * @return The instance of the controller.
         */
        fun getInstance(context: Context): PasswordController {
            synchronized(this) {
                var tempInstance = instance

                if (tempInstance == null) {
                    tempInstance = PasswordController(context)
                    instance = tempInstance
                }

                return tempInstance
            }
        }
    }
}