package com.onix.mae.internal.probe

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * The two DNS fallback helpers consumed by the upstream MAE prober, extracted from
 * DnsRaceTester without its unrelated game-booster UI and resource dependencies.
 */
internal object MaeDnsFallback {
    suspend fun resolveViaDohByIp(hostname: String): List<String> = withContext(Dispatchers.IO) {
        val attempts = listOf(
            "https://8.8.8.8/resolve?name=$hostname&type=A" to null,
            "https://8.8.4.4/resolve?name=$hostname&type=A" to null,
            "https://1.1.1.1/dns-query?name=$hostname&type=A" to "application/dns-json",
        )
        for ((url, accept) in attempts) {
            try {
                val rb = Request.Builder().url(url)
                if (accept != null) rb.addHeader("Accept", accept)
                val body = dohByIpClient.newCall(rb.build()).execute().use { it.body?.string() }
                if (body.isNullOrEmpty()) continue
                val answers = JSONObject(body).optJSONArray("Answer") ?: continue
                val ips = (0 until answers.length()).mapNotNull { i ->
                    answers.optJSONObject(i)?.takeIf { it.optInt("type") == 1 }?.optString("data")
                }.filter { it.isNotBlank() }
                if (ips.isNotEmpty()) return@withContext ips
            } catch (_: Exception) {
                // Match upstream: try the next pinned resolver.
            }
        }
        emptyList()
    }

    fun buildDnsQuery(hostname: String): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        baos.write(0xAB); baos.write(0xCD)
        baos.write(0x01); baos.write(0x00)
        baos.write(0x00); baos.write(0x01)
        baos.write(0x00); baos.write(0x00)
        baos.write(0x00); baos.write(0x00)
        baos.write(0x00); baos.write(0x00)
        for (label in hostname.split(".")) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            baos.write(bytes.size)
            baos.write(bytes)
        }
        baos.write(0)
        baos.write(0x00); baos.write(0x01)
        baos.write(0x00); baos.write(0x01)
        return baos.toByteArray()
    }

    private val dohByIpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .callTimeout(2500, TimeUnit.MILLISECONDS)
            .build()
    }
}
