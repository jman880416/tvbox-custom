package com.tvbox.app.data

import com.tvbox.app.domain.ApiLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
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
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(): List<ApiLine> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(REMOTE_URL)
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            val body = response.body?.string().orEmpty()
            val parsed = runCatching {
                json.decodeFromString<RemoteApiLinesResponse>(body)
            }.getOrNull() ?: return@withContext emptyList()
            parsed.lines
                .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.baseUrls.isNotEmpty() }
                .map { ApiLine(id = it.id, name = it.name, baseUrls = it.baseUrls) }
        }
    }

    private companion object {
        const val REMOTE_URL =
            "https://raw.githubusercontent.com/jman880416/tv-live-source/main/vod-sites.json"
    }
}
