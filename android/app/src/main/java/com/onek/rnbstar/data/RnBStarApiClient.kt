package com.onek.rnbstar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object RnBStarApiClient {
    const val API_BASE = "https://rnbstar-api.1archarisma.workers.dev"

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
}
