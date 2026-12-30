package com.example

import com.example.updates.AppUpdateManager
import com.example.updates.UpdateCheckResult
import com.example.updates.AppReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateManagerTest {

  @Test
  fun parseBuildNumberFromTag_validAndInvalid() {
    assertEquals(42, AppUpdateManager.parseBuildNumberFromTag("build-42"))
    assertEquals(7, AppUpdateManager.parseBuildNumberFromTag("BUILD-7"))
    assertNull(AppUpdateManager.parseBuildNumberFromTag("v1.0.0"))
    assertNull(AppUpdateManager.parseBuildNumberFromTag("build-0"))
    assertNull(AppUpdateManager.parseBuildNumberFromTag(null))
  }

  @Test
  fun isAllowedHttpsUrl_restrictsToGitHubHttps() {
    assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/latest"))
    assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://api.github.com/repos/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/latest"))
    assertTrue(AppUpdateManager.isAllowedHttpsUrl("https://objects.githubusercontent.com/file.apk"))
    assertFalse(AppUpdateManager.isAllowedHttpsUrl("http://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-"))
    assertFalse(AppUpdateManager.isAllowedHttpsUrl("https://evil.example.com/app.apk"))
  }

  @Test
  fun parseLatestReleaseJson_extractsApkAndReleasePage() {
    val json = """
      {
        "tag_name": "build-12",
        "html_url": "https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/tag/build-12",
        "body": "Bug fixes",
        "assets": [
          {
            "name": "AppDrawer-v1.0-build12.apk",
            "browser_download_url": "https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/download/build-12/AppDrawer-v1.0-build12.apk",
            "size": 2500000
          }
        ]
      }
    """.trimIndent()

    val info = AppUpdateManager.parseLatestReleaseJson(json)
    assertNotNull(info)
    assertEquals(12, info!!.buildNumber)
    assertEquals("build-12", info.tagName)
    assertEquals("AppDrawer-v1.0-build12.apk", info.apkName)
    assertEquals(
      "https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/tag/build-12",
      info.releasePageUrl,
    )
    assertEquals(2_500_000L, info.sizeBytes)
    assertEquals("Bug fixes", info.releaseNotes)
  }

  @Test
  fun shouldAutoCheckNow_respectsDailyInterval() {
    val now = 1_000_000_000L
    assertTrue(AppUpdateManager.shouldAutoCheckNow(0L, now))
    assertFalse(AppUpdateManager.shouldAutoCheckNow(now - 60_000L, now))
    assertTrue(AppUpdateManager.shouldAutoCheckNow(now - AppUpdateManager.DAILY_CHECK_INTERVAL_MS, now))
  }

  @Test
  fun shouldSaveLastCheckTimestamp_onlyOnNonErrorResults() {
    val sample = AppReleaseInfo(
      buildNumber = 2,
      tagName = "build-2",
      releasePageUrl = AppUpdateManager.RELEASES_PAGE_URL,
    )
    assertTrue(AppUpdateManager.shouldSaveLastCheckTimestamp(UpdateCheckResult.UpdateAvailable(sample)))
    assertTrue(AppUpdateManager.shouldSaveLastCheckTimestamp(UpdateCheckResult.UpToDate(1, 1)))
    assertTrue(AppUpdateManager.shouldSaveLastCheckTimestamp(UpdateCheckResult.NoReleaseYet))
    assertFalse(AppUpdateManager.shouldSaveLastCheckTimestamp(UpdateCheckResult.Error("Offline")))
  }

  @Test
  fun repoAndUserAgent_matchAppDrawer() {
    assertEquals("sssolorzanooo-lgtm", AppUpdateManager.GITHUB_OWNER)
    assertEquals("App-Drawer-Android-TV-", AppUpdateManager.GITHUB_REPO)
    assertEquals("AppDrawer-Updater", AppUpdateManager.USER_AGENT)
  }
}
