package com.onek.rnbstar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object RnBStarApiClient {
    const val API_BASE = "https://rnbstar-api.1archarisma.workers.dev"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetchCatalog(): Result<Pair<CatalogResponse, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$API_BASE/api/catalog")
                .header("Accept", "application/json")
                .header("User-Agent", "RnBStar-Android/1.0")
                .get()
                .build()

            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IOException("HTTP ${res.code}: unable to load catalog")
                }
                val parsed = RnBStarJsonCodec.decodeCatalog(body)
                parsed to body
            }
        }
    }

    suspend fun submitContactMessage(
        sender: String,
        contact: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("sender", sender.trim())
                put("contact", contact.trim())
                put("message", message.trim())
                put("source", "android")
            }
            val req = Request.Builder()
                .url("$API_BASE/api/contact")
                .header("Accept", "application/json")
                .header("User-Agent", "RnBStar-Android/1.0")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val serverError = runCatching { JSONObject(body).optString("error") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    throw IOException(serverError ?: "HTTP ${res.code}: unable to send message")
                }
            }
        }
    }
}
