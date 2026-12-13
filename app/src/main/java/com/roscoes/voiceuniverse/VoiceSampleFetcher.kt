package com.roscoes.voiceuniverse

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class VoiceSample(
    val title: String,
    val sourceUrl: String,
    val license: String,
    val creator: String,
    val durationMs: Long,
    val bytes: ByteArray
)

object VoiceSampleFetcher {
    private const val USER_AGENT = "VoiceUniverseAndroid/1.0 (licensed voice-style sample search)"

    /**
     * Finds a Commons audio file whose file-page metadata explicitly states a reusable
     * license. The recording is used only as a broad acoustic reference, never to clone
     * or reproduce an identifiable person's voice.
     */
    fun fetchReusableSample(personName: String): VoiceSample? {
        val query = URLEncoder.encode("filetype:audio \"$personName\"", "UTF-8")
        val apiUrl = URL(
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
                "&gsrsearch=$query&gsrnamespace=6&gsrlimit=8&prop=imageinfo" +
                "&iiprop=url|mime|extmetadata&format=json"
        )
        val connection = (apiUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        val json = try {
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
        val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return null
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val mime = info.optString("mime")
            if (!mime.startsWith("audio/")) continue
            val metadata = info.optJSONObject("extmetadata") ?: continue
            val license = metadata.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                .replace(Regex("<[^>]*>"), "").trim()
            if (!isReusableLicense(license)) continue
            val fileUrl = info.optString("url")
            if (!fileUrl.startsWith("https://")) continue
            val bytes = downloadLimited(fileUrl) ?: continue
            val title = page.optString("title").removePrefix("File:")
            val creator = metadata.optJSONObject("Artist")?.optString("value").orEmpty()
                .replace(Regex("<[^>]*>"), "").trim().ifBlank { "Not listed" }
            val duration = info.optJSONObject("metadata")?.optJSONObject("duration")?.optString("value")
                ?.toLongOrNull() ?: 0L
            return VoiceSample(title, fileUrl, license, creator, duration, bytes)
        }
        return null
    }

    private fun isReusableLicense(value: String): Boolean {
        val license = value.lowercase()
        return license.contains("cc0") ||
            license.contains("public domain") ||
            Regex("(^|\\s)cc[- ]by([ -]|$)").containsMatchIn(license) ||
            Regex("(^|\\s)cc[- ]by[- ]sa([ -]|$)").containsMatchIn(license)
    }

    private fun downloadLimited(url: String): ByteArray? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (connection.contentLengthLong > MAX_BYTES) return null
            connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_BYTES) return null
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private const val MAX_BYTES = 8L * 1024L * 1024L
}
