package com.hegocre.nextcloudpasswords.api

import com.hegocre.nextcloudpasswords.BuildConfig
import com.hegocre.nextcloudpasswords.data.tag.NewTag
import com.hegocre.nextcloudpasswords.data.tag.Tag
import com.hegocre.nextcloudpasswords.utils.common.Error
import com.hegocre.nextcloudpasswords.utils.network.OkHttpRequest
import com.hegocre.nextcloudpasswords.utils.common.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Response
import java.net.SocketTimeoutException
import javax.net.ssl.SSLHandshakeException

/** The calls of the [Tag API](https://git.mdns.eu/nextcloud/passwords/-/wikis/Developers/Api/Tag-Api). */
class TagsApi private constructor(private val server: Server) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class CreatedTag(val id: String)

    suspend fun list(sessionCode: String? = null): Result<List<Tag>> = call(
        expectedCode = 200,
        request = {
            OkHttpRequest.getInstance().get(
                sUrl = server.url + LIST_URL,
                sessionCode = sessionCode,
                username = server.username,
                password = server.password
            )
        },
        read = { json.decodeFromString(it) }
    )

    /** Creates [newTag] and returns its id. */
    suspend fun create(newTag: NewTag, sessionCode: String? = null): Result<String> = call(
        expectedCode = 201,
        request = {
            OkHttpRequest.getInstance().post(
                sUrl = server.url + CREATE_URL,
                sessionCode = sessionCode,
                body = Json.encodeToString(newTag),
                mediaType = OkHttpRequest.JSON,
                username = server.username,
                password = server.password
            )
        },
        read = { json.decodeFromString<CreatedTag>(it).id }
    )

    private suspend fun <T> call(
        expectedCode: Int,
        request: suspend () -> Response,
        read: (String) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            request().use { response ->
                when (response.code) {
                    expectedCode -> Result.Success(read(response.body.string()))
                    412 -> Result.Error(Error.API_NO_SESSION)
                    else -> Result.Error(Error.API_BAD_RESPONSE)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) e.printStackTrace()
            Result.Error(
                when (e) {
                    is SocketTimeoutException -> Error.API_TIMEOUT
                    is SSLHandshakeException -> Error.SSL_HANDSHAKE_EXCEPTION
                    else -> Error.UNKNOWN
                }
            )
        }
    }

    companion object {
        private const val LIST_URL = "/index.php/apps/passwords/api/1.0/tag/list"
        private const val CREATE_URL = "/index.php/apps/passwords/api/1.0/tag/create"

        private var instance: TagsApi? = null

        fun getInstance(server: Server): TagsApi = synchronized(this) {
            instance ?: TagsApi(server).also { instance = it }
        }
    }
}
