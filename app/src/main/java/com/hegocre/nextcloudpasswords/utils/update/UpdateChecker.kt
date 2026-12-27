package com.hegocre.nextcloudpasswords.utils.update

import com.hegocre.nextcloudpasswords.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

sealed interface UpdateResult {
    /** A newer [version] can be downloaded from the page at [url]. */
    data class Available(val version: String, val url: String) : UpdateResult
    data object UpToDate : UpdateResult

    /** The repository can't be read without signing in, or has no releases yet. */
    data object NoReleases : UpdateResult
    data object Failed : UpdateResult
}

/**
 * Looks for a newer release of this app on GitHub, in the repository at [sourceUrl]. Nothing about
 * the user or their server is sent, and it only runs when asked to.
 */
class UpdateChecker(
    sourceUrl: String = BuildConfig.SOURCE_URL,
    private val currentVersion: String = BuildConfig.VERSION_NAME,
    private val apiUrl: HttpUrl = "https://api.github.com/".toHttpUrl(),
    // Not the client used for the server, which may carry credentials or accept its own certificate
    private val client: OkHttpClient = OkHttpClient()
) {
    private val repository: List<String>? = sourceUrl.toHttpUrlOrNull()
        ?.takeIf { it.isHttps && it.host == "github.com" }
        ?.pathSegments?.filter { it.isNotEmpty() }
        ?.takeIf { it.size >= 2 }
        ?.let { listOf(it[0], it[1].removeSuffix(".git")) }

    val isConfigured: Boolean get() = repository != null

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        val (owner, name) = repository ?: return@withContext UpdateResult.NoReleases
        val url = apiUrl.newBuilder()
            .addPathSegment("repos").addPathSegment(owner).addPathSegment(name)
            .addPathSegment("releases").addPathSegment("latest")
            .build()
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> UpdateResult.NoReleases
                    !response.isSuccessful -> UpdateResult.Failed
                    else -> {
                        val release = json.decodeFromString<Release>(response.body.string())
                        if (isNewer(release.tag, currentVersion)) {
                            UpdateResult.Available(
                                version = release.tag.removePrefix("v"),
                                // Built here, so that the answer can't lead to another site
                                url = "https://github.com/".toHttpUrl().newBuilder()
                                    .addPathSegment(owner).addPathSegment(name)
                                    .addPathSegment("releases").addPathSegment("latest")
                                    .build().toString()
                            )
                        } else UpdateResult.UpToDate
                    }
                }
            }
        } catch (_: IOException) {
            UpdateResult.Failed
        } catch (_: IllegalArgumentException) {
            // An answer that is not the expected JSON
            UpdateResult.Failed
        }
    }

    @Serializable
    private data class Release(@SerialName("tag_name") val tag: String)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Compares versions such as "v1.10.0" and "1.9.2-DEBUG" by their numbers. */
        fun isNewer(candidate: String, current: String): Boolean {
            val new = numbers(candidate) ?: return false
            val old = numbers(current) ?: return false
            for (i in 0 until maxOf(new.size, old.size)) {
                val difference = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
                if (difference != 0) return difference > 0
            }
            return false
        }

        private fun numbers(version: String): List<Int>? =
            Regex("""^v?(\d+(?:\.\d+)*)""").find(version.trim())
                ?.groupValues?.get(1)?.split('.')
                ?.map { it.toIntOrNull() ?: return null }
    }
}
