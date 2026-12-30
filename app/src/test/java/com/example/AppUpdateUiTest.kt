package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.ui.DrawerScreen
import com.example.ui.DrawerUiState
import com.example.ui.theme.AppDrawerTheme
import com.example.updates.AppReleaseInfo
import com.example.updates.AppUpdateStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
class AppUpdateUiTest {

  @get:Rule val composeRule = createComposeRule()

  private val sampleRelease = AppReleaseInfo(
    buildNumber = 15,
    tagName = "build-15",
    releasePageUrl = "https://github.com/sssolorzanooo-lgtm/App-Drawer-Android-TV-/releases/tag/build-15",
    apkName = "AppDrawer-v1.0-build15.apk",
  )

  private val sampleApps = (1..5).map { idx ->
    AppEntry(
      packageName = "com.example.app$idx",
      label = "App $idx",
      isLeanback = true,
    )
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun updateBanner_isReachableWithDpadAndActionsWork() {
    var openedBuild = -1
    var dismissedBuild = -1

    composeRule.setContent {
      AppDrawerTheme {
        var banner by remember { mutableStateOf<AppReleaseInfo?>(sampleRelease) }
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState = DrawerUiState(
              isLoading = false,
              regularApps = sampleApps,
              updateStatus = AppUpdateStatus.UpdateAvailable(sampleRelease),
              updateBannerRelease = banner,
            ),
            isDrawerVisible = true,
            windowFocusTrigger = 1,
            onLaunchApp = {},
            onAppInfo = {},
            onUninstallApp = {},
            onSwitchHdmi = {},
            onCloseDrawer = {},
            onItemFocused = {},
            onOpenContextMenu = {},
            onDismissContextMenu = {},
            onOpenHdmiContextMenu = {},
            onDismissHdmiContextMenu = {},
            onStartRenameHdmi = {},
            onSaveHdmiName = { _, _ -> },
            onResetHdmiName = {},
            onDismissRenameHdmi = {},
            onHideHdmiInput = {},
            onUnhideHdmiInput = {},
            onToggleFavorite = {},
            onStartMoveMode = {},
            onMoveDelta = {},
            onFinishMoveMode = {},
            onHideApp = {},
            onUnhideApp = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onOpenAndroidSettings = {},
            onIncrementColumns = {},
            onDecrementColumns = {},
            onToggleCloseWhenLeaving = {},
            onOpenHiddenApps = {},
            onDismissHiddenApps = {},
            onResetOrder = {},
            onClearError = {},
            onOpenUpdateRelease = { openedBuild = it.buildNumber },
            onDismissUpdateBanner = {
              dismissedBuild = it
              banner = null
            },
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Banner is visible, while initial focus still lands on the first app tile
    composeRule.onNodeWithTag("app_update_banner").assertIsDisplayed()
    val firstTile = composeRule.onNodeWithTag("app_tile_com.example.app1")
    firstTile.assertIsFocused()

    // Navigate up into the banner and activate Open release
    firstTile.performKeyInput { pressKey(Key.DirectionUp) }
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()

    val laterButton = composeRule.onNodeWithTag("update_banner_later_button")
    val openButton = composeRule.onNodeWithTag("update_banner_update_button")

    laterButton.assertIsFocused()
    laterButton.performKeyInput { pressKey(Key.DirectionRight) }
    composeRule.waitForIdle()
    openButton.assertIsFocused()
    openButton.performKeyInput { pressKey(Key.DirectionCenter) }
    composeRule.waitForIdle()
    assertEquals(15, openedBuild)

    // Dismiss via Later
    openButton.performKeyInput { pressKey(Key.DirectionLeft) }
    composeRule.waitForIdle()
    laterButton.performClick()
    composeRule.waitForIdle()
    assertEquals(15, dismissedBuild)
    composeRule.onNodeWithTag("app_update_banner").assertDoesNotExist()
  }

  @Test
  fun settingsDialog_showsUpdatesCardAndTriggersCheckAndOpenRelease() {
    var checkCount = 0
    var openedBuild = -1

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState = DrawerUiState(
              isLoading = false,
              regularApps = sampleApps,
              showSettingsDialog = true,
              updateStatus = AppUpdateStatus.UpdateAvailable(sampleRelease),
            ),
            isDrawerVisible = true,
            windowFocusTrigger = 1,
            onLaunchApp = {},
            onAppInfo = {},
            onUninstallApp = {},
            onSwitchHdmi = {},
            onCloseDrawer = {},
            onItemFocused = {},
            onOpenContextMenu = {},
            onDismissContextMenu = {},
            onOpenHdmiContextMenu = {},
            onDismissHdmiContextMenu = {},
            onStartRenameHdmi = {},
            onSaveHdmiName = { _, _ -> },
            onResetHdmiName = {},
            onDismissRenameHdmi = {},
            onHideHdmiInput = {},
            onUnhideHdmiInput = {},
            onToggleFavorite = {},
            onStartMoveMode = {},
            onMoveDelta = {},
            onFinishMoveMode = {},
            onHideApp = {},
            onUnhideApp = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onOpenAndroidSettings = {},
            onIncrementColumns = {},
            onDecrementColumns = {},
            onToggleCloseWhenLeaving = {},
            onOpenHiddenApps = {},
            onDismissHiddenApps = {},
            onResetOrder = {},
            onClearError = {},
            onCheckForUpdates = { checkCount++ },
            onOpenUpdateRelease = { openedBuild = it.buildNumber },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_app_updates_card", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithTag("settings_updates_open_release_button", useUnmergedTree = true)
      .performScrollTo()
      .performClick()
    composeRule.onNodeWithTag("check_for_updates_button", useUnmergedTree = true)
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()

    assertEquals(15, openedBuild)
    assertEquals(1, checkCount)
  }
}
