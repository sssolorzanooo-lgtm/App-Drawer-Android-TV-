package com.example.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
  val buildNumber: Int,
  val tagName: String,
  val releasePageUrl: String,
  val apkName: String? = null,
  val downloadUrl: String? = null,
  val sizeBytes: Long = 0L,
  val releaseNotes: String = "",
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
  data class UpToDate(val currentBuild: Int, val latestBuild: Int?) : UpdateCheckResult
  data object NoReleaseYet : UpdateCheckResult
  data class Error(val message: String) : UpdateCheckResult
}

sealed interface AppUpdateStatus {
  data object Idle : AppUpdateStatus
  data object Checking : AppUpdateStatus
  data class UpdateAvailable(val release: AppReleaseInfo) : AppUpdateStatus
  data class UpToDate(val currentBuild: Int) : AppUpdateStatus
  data object NoReleaseYet : AppUpdateStatus
  data class Error(val message: String) : AppUpdateStatus
}

class AppUpdateManager(
  private val httpClient: OkHttpClient = defaultHttpClient(),
) {

  suspend fun checkForUpdate(currentBuild: Int): UpdateCheckResult = withContext(Dispatchers.IO) {
    val request = Request.Builder()
      .url(LATEST_RELEASE_URL)
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", USER_AGENT)
      .get()
      .build()

    try {
      httpClient.newCall(request).execute().use { response ->
        if (response.code == 404) {
          return@withContext UpdateCheckResult.NoReleaseYet
        }
        if (!response.isSuccessful) {
          return@withContext UpdateCheckResult.Error(
            "Couldn't check for updates (HTTP ${response.code}).",
          )
        }
        val body = response.body?.string().orEmpty()
        val release = parseLatestReleaseJson(body)
          ?: return@withContext UpdateCheckResult.NoReleaseYet
        if (release.buildNumber > currentBuild) {
          UpdateCheckResult.UpdateAvailable(release)
        } else {
          UpdateCheckResult.UpToDate(currentBuild, release.buildNumber)
        }
      }
    } catch (_: IOException) {
      UpdateCheckResult.Error("No internet connection. Check your network and try again.")
    } catch (_: Exception) {
      UpdateCheckResult.Error("Couldn't check for updates right now. Please try again.")
    }
  }

  suspend fun checkAndRecordIfSuccessful(
    currentBuild: Int,
    nowMillis: Long = System.currentTimeMillis(),
    onSaveTimestamp: suspend (Long) -> Unit,
  ): UpdateCheckResult {
    val result = checkForUpdate(currentBuild)
    if (shouldSaveLastCheckTimestamp(result)) {
      onSaveTimestamp(nowMillis)
    }
    return result
  }

  companion object {
    const val GITHUB_OWNER = "sssolorzanooo-lgtm"
    const val GITHUB_REPO = "App-Drawer-Android-TV-"
    const val LATEST_RELEASE_URL =
      "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL =
      "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val DAILY_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    const val USER_AGENT = "AppDrawer-Updater"
    private val BUILD_TAG_REGEX = Regex("^build-(\\d+)$", RegexOption.IGNORE_CASE)

    fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(false)
      .build()

    fun shouldAutoCheckNow(lastCheckMillis: Long, nowMillis: Long): Boolean =
      lastCheckMillis <= 0L || (nowMillis - lastCheckMillis) >= DAILY_CHECK_INTERVAL_MS

    fun shouldSaveLastCheckTimestamp(result: UpdateCheckResult): Boolean = when (result) {
      is UpdateCheckResult.UpdateAvailable,
      is UpdateCheckResult.UpToDate,
      UpdateCheckResult.NoReleaseYet,
      -> true
      is UpdateCheckResult.Error -> false
    }

    fun parseBuildNumberFromTag(tagName: String?): Int? {
      if (tagName.isNullOrBlank()) return null
      val match = BUILD_TAG_REGEX.matchEntire(tagName.trim()) ?: return null
      return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
    }

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
      return runCatching {
        val uri = URI(rawUrl.trim())
        if (!uri.scheme.equals("https", ignoreCase = true)) return@runCatching false
        val host = uri.host?.lowercase(Locale.US) ?: return@runCatching false
        host == "api.github.com" ||
          host == "github.com" ||
          host.endsWith(".githubusercontent.com")
      }.getOrDefault(false)
    }

    fun parseLatestReleaseJson(jsonBody: String): AppReleaseInfo? {
      return runCatching {
        val root = JSONObject(jsonBody)
        val tagName = root.optString("tag_name").trim()
        val buildNumber = parseBuildNumberFromTag(tagName) ?: return@runCatching null
        val rawHtmlUrl = root.optString("html_url").trim()
        val releasePageUrl = rawHtmlUrl.takeIf { isAllowedHttpsUrl(it) } ?: RELEASES_PAGE_URL
        val assets = root.optJSONArray("assets") ?: return@runCatching null
        var apkAsset: AppReleaseInfo? = null
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name").trim()
          val downloadUrl = asset.optString("browser_download_url").trim()
          if (name.endsWith(".apk", ignoreCase = true) && isAllowedHttpsUrl(downloadUrl)) {
            apkAsset = AppReleaseInfo(
              buildNumber = buildNumber,
              tagName = tagName,
              releasePageUrl = releasePageUrl,
              apkName = name,
              downloadUrl = downloadUrl,
              sizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L),
              releaseNotes = root.optString("body").trim(),
            )
            break
          }
        }
        apkAsset
      }.getOrNull()
    }

    fun buildOpenReleaseIntent(release: AppReleaseInfo): Intent? {
      val targetUrl = release.releasePageUrl.takeIf { isAllowedHttpsUrl(it) }
        ?: RELEASES_PAGE_URL.takeIf { isAllowedHttpsUrl(it) }
        ?: return null
      return Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }

    fun openReleaseInBrowser(context: Context, release: AppReleaseInfo): Boolean {
      val intent = buildOpenReleaseIntent(release) ?: return false
      return runCatching {
        context.startActivity(intent)
        true
      }.getOrDefault(false)
    }
  }
}
