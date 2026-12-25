package lk.dialog.m3e.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import lk.dialog.m3e.BuildConfig
import okhttp3.Request

data class AppUpdateInfo(
    val versionTag: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long?
) {
    val preferredDownloadUrl: String
        get() = apkDownloadUrl?.takeIf { it.isNotBlank() } ?: htmlUrl
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@Serializable
private data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val size: Long = 0L
)

object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Minuga-RC/dialog-m3e/releases/latest"

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "DialogM3E/$currentVersion")
                .get()
                .build()

            DialogNetwork.httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Failed(
                        "GitHub returned HTTP ${response.code}"
                    )
                }
                val raw = response.body.string()
                if (raw.isBlank()) {
                    return@withContext UpdateCheckResult.Failed("Empty release response")
                }

                val dto = DialogNetwork.json.decodeFromString<GitHubReleaseDto>(raw)
                if (dto.draft || dto.prerelease || dto.tagName.isBlank()) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }

                if (isNewerVersion(candidate = dto.tagName, current = currentVersion)) {
                    val apkAsset = dto.assets.firstOrNull { asset ->
                        asset.name.endsWith(".apk", ignoreCase = true) &&
                            asset.downloadUrl.isNotBlank()
                    }
                    UpdateCheckResult.UpdateAvailable(
                        AppUpdateInfo(
                            versionTag = dto.tagName,
                            title = dto.name.ifBlank { "Dialog M3E ${dto.tagName}" },
                            notes = dto.body.trim(),
                            htmlUrl = dto.htmlUrl.ifBlank {
                                "https://github.com/Minuga-RC/dialog-m3e/releases/latest"
                            },
                            apkDownloadUrl = apkAsset?.downloadUrl,
                            apkSizeBytes = apkAsset?.size?.takeIf { it > 0L }
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Failed(t.message ?: "Unable to reach GitHub")
        }
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val candParts = parseVersionParts(candidate)
        val currParts = parseVersionParts(current)
        if (candParts.isEmpty() || currParts.isEmpty()) return false
        val maxLen = maxOf(candParts.size, currParts.size)
        for (i in 0 until maxLen) {
            val c = candParts.getOrElse(i) { 0 }
            val cur = currParts.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').mapNotNull { it.trim().toIntOrNull() }
    }
}
