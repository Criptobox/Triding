package com.example.data.remote

import com.example.data.model.JiHuConfig
import com.example.data.model.JiHuReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real JiHu (GitLab CN / GitLab CE/EE) Releases API v4 client.
 * Fetches public repository releases, compares semantic versions against BuildConfig.VERSION_NAME,
 * and returns a verified HTTPS link to open externally via Intent.ACTION_VIEW
 * (Creator Program compliant: never uses REQUEST_INSTALL_PACKAGES or installs APKs inside the app).
 */
class JiHuUpdateService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    sealed interface CheckResult {
        data class Success(val release: JiHuReleaseInfo) : CheckResult
        data class NoReleases(val repoUrl: String) : CheckResult
        data class Failure(val message: String) : CheckResult
    }

    suspend fun fetchLatestRelease(
        config: JiHuConfig,
        installedVersion: String
    ): CheckResult = withContext(Dispatchers.IO) {
        val baseUrl = config.instanceUrl.trim().trimEnd('/')
        val projectPath = config.projectPath.trim().trim('/')

        if (!baseUrl.startsWith("https://")) {
            return@withContext CheckResult.Failure("La URL de JiHu debe usar https:// por seguridad.")
        }
        if (projectPath.isBlank() || !projectPath.contains("/")) {
            return@withContext CheckResult.Failure("Introduce la ruta del proyecto en formato usuario/repositorio.")
        }

        val encodedPath = URLEncoder.encode(projectPath, "UTF-8")
        val apiUrl = "$baseUrl/api/v4/projects/$encodedPath/releases?per_page=1"
        val repoReleasesUrl = "$baseUrl/$projectPath/-/releases"

        try {
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/json")
                .header("User-Agent", "TradingIntel-Android/$installedVersion")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext CheckResult.Failure(
                        "Repositorio no encontrado o privado en JiHu ($projectPath). Verifica la ruta o haz público el release."
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext CheckResult.Failure(
                        "JiHu respondió HTTP ${response.code}. Comprueba la conexión o la URL de la instancia."
                    )
                }

                val body = response.body?.string().orEmpty()
                val releasesArray = JSONArray(body)
                if (releasesArray.length() == 0) {
                    return@withContext CheckResult.NoReleases(repoReleasesUrl)
                }

                val obj = releasesArray.getJSONObject(0)
                val tagName = obj.optString("tag_name", "").ifBlank { "v0.0.0" }
                val name = obj.optString("name", tagName)
                val description = obj.optString("description", "Sin notas de versión publicadas.")
                    .trim()
                    .ifBlank { "Sin notas de versión publicadas." }
                val releasedAt = obj.optString("released_at", "").take(10).ifBlank { "Reciente" }

                val linksObj = obj.optJSONObject("_links")
                val webUrl = linksObj?.optString("self", "").takeIf { !it.isNullOrBlank() && it.startsWith("https://") }
                    ?: repoReleasesUrl

                // Look for an explicit .apk link attached to the JiHu release assets
                var apkUrl: String? = null
                val assetsObj = obj.optJSONObject("assets")
                val assetLinks = assetsObj?.optJSONArray("links")
                if (assetLinks != null) {
                    for (i in 0 until assetLinks.length()) {
                        val link = assetLinks.getJSONObject(i)
                        val directUrl = link.optString("direct_asset_url", "")
                            .ifBlank { link.optString("url", "") }
                        val linkName = link.optString("name", "").lowercase()
                        if (directUrl.startsWith("https://") &&
                            (directUrl.lowercase().endsWith(".apk") || linkName.contains("apk"))
                        ) {
                            apkUrl = directUrl
                            break
                        }
                    }
                }

                CheckResult.Success(
                    JiHuReleaseInfo(
                        tagName = tagName,
                        name = name,
                        description = description,
                        releasedAt = releasedAt,
                        webUrl = webUrl,
                        apkDownloadUrl = apkUrl,
                        isNewerThanInstalled = isVersionNewer(tagName, installedVersion)
                    )
                )
            }
        } catch (e: Exception) {
            CheckResult.Failure(
                "No se pudo conectar con JiHu: ${e.localizedMessage ?: "error de red"}"
            )
        }
    }

    /**
     * Compares semantic versions like "v1.2.0" vs "1.0.0".
     */
    fun isVersionNewer(remoteTag: String, installedVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(installedVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return cleaned.split(".").map { it.toIntOrNull() ?: 0 }
    }
}
