package com.tvbox.app.data

import android.util.Log
import com.tvbox.app.domain.ApiLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteApiLineDto(
    val id: String,
    val name: String,
    val baseUrls: List<String>,
)

@Serializable
data class RemoteApiLinesResponse(
    val updatedAt: String = "",
    val lines: List<RemoteApiLineDto> = emptyList(),
)

class RemoteApiLinesRepository {
    private val client = LenientHttpClient.create(
        connectTimeoutMs = 8_000,
        readTimeoutMs = 10_000,
    )
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(): List<ApiLine> = withContext(Dispatchers.IO) {
        for (url in REMOTE_URLS) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Cache-Control", "no-cache")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "fetch $url -> HTTP ${response.code}")
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = runCatching {
                        json.decodeFromString<RemoteApiLinesResponse>(body)
                    }.getOrNull()
                    if (parsed == null || parsed.lines.isEmpty()) {
                        Log.w(TAG, "fetch $url -> parse failed, body=${body.take(120)}")
                        return@use
                    }
                    val result = parsed.lines
                        .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.baseUrls.isNotEmpty() }
                        .map { ApiLine(id = it.id, name = it.name, baseUrls = it.baseUrls) }
                    Log.i(TAG, "fetch OK from $url -> ${result.size} lines")
                    return@withContext result
                }
            } catch (t: Throwable) {
                Log.w(TAG, "fetch $url failed: ${t.javaClass.simpleName}: ${t.message}")
            }
        }
        Log.w(TAG, "all remote urls failed")
        emptyList()
    }

    private companion object {
        const val TAG = "RemoteApiLines"
        val REMOTE_URLS = listOf(
            "https://cdn.jsdelivr.net/gh/jman880416/tv-live-source@main/vod-sites.json",
            "https://raw.githubusercontent.com/jman880416/tv-live-source/main/vod-sites.json",
        )
    }
}
