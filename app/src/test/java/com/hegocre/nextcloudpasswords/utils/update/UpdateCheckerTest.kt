package com.hegocre.nextcloudpasswords.utils.update

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateCheckerTest {
    private var request: Request? = null

    private fun check(
        code: Int = 200,
        body: String = """{"tag_name":"v1.4.0","html_url":"https://evil.example/"}""",
        sourceUrl: String = "https://github.com/acme/passwords",
        isOffline: Boolean = false
    ): UpdateResult {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            request = chain.request()
            if (isOffline) throw IOException("offline")
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("").body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        return runBlocking { UpdateChecker(sourceUrl, "1.3.1", client = client).check() }
    }

    @Test
    fun newerReleaseIsOfferedFromTheConfiguredRepositoryOnly() {
        assertEquals(
            UpdateResult.Available("1.4.0", "https://github.com/acme/passwords/releases/latest"),
            check()
        )
        assertEquals("https://api.github.com/repos/acme/passwords/releases/latest", request?.url.toString())
        assertNull(request?.header("Authorization"))
    }

    @Test
    fun sameOrOlderReleaseIsUpToDate() {
        assertEquals(UpdateResult.UpToDate, check(body = """{"tag_name":"1.3.1"}"""))
        assertEquals(UpdateResult.UpToDate, check(body = """{"tag_name":"v1.2.9"}"""))
    }

    @Test
    fun problemsAreReported() {
        assertEquals(UpdateResult.NoReleases, check(code = 404))
        assertEquals(UpdateResult.Failed, check(code = 403))
        assertEquals(UpdateResult.Failed, check(body = "<html>"))
        assertEquals(UpdateResult.Failed, check(isOffline = true))
    }

    @Test
    fun onlyGitHubRepositoriesAreAsked() {
        for (url in listOf("", "https://github.com/acme", "http://github.com/a/b", "https://example.com/a/b")) {
            assertFalse(url, UpdateChecker(url).isConfigured)
            assertEquals(url, UpdateResult.NoReleases, check(sourceUrl = url))
            assertNull(url, request)
        }
        assertTrue(UpdateChecker("https://github.com/acme/passwords.git").isConfigured)
    }

    @Test
    fun versionsAreComparedByNumber() {
        assertTrue(UpdateChecker.isNewer("v1.10.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("2", "1.9.9-DEBUG"))
        assertTrue(UpdateChecker.isNewer("1.3.1.1", "1.3.1"))
        assertFalse(UpdateChecker.isNewer("1.3", "1.3.0"))
        assertFalse(UpdateChecker.isNewer("latest", "1.3.0"))
        assertFalse(UpdateChecker.isNewer("99999999999999", "1.3.0"))
    }
}
