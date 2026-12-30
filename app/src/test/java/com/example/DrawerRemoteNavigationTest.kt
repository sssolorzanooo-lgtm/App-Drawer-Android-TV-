package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.example.data.AppEntry
import com.example.data.DrawerPreferences
import com.example.data.HdmiInputEntry
import com.example.ui.DrawerScreen
import com.example.ui.DrawerUiState
import com.example.ui.theme.AppDrawerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
class DrawerRemoteNavigationTest {

  @get:Rule val composeRule = createComposeRule()

  private fun sampleApps(count: Int = 6, favoriteFirst: Boolean = false): List<AppEntry> =
    (1..count).map { idx ->
      AppEntry(
        packageName = "com.example.app$idx",
        label = "App $idx",
        isLeanback = true,
        isFavorite = favoriteFirst && idx == 1,
      )
    }

  private fun sampleHdmiInputs(): List<HdmiInputEntry> =
    listOf(
      HdmiInputEntry(
        id = "hdmi_1",
        tvInputId = "tv_hdmi_1",
        portNumber = 1,
        defaultLabel = "HDMI 1",
        customLabel = null,
        isHardwareDetected = true,
        isConnected = true,
      ),
      HdmiInputEntry(
        id = "hdmi_2",
        tvInputId = "tv_hdmi_2",
        portNumber = 2,
        defaultLabel = "HDMI 2",
        customLabel = null,
        isHardwareDetected = true,
        isConnected = false,
      ),
    )

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun longPressOk_opensContextMenuWithoutAutoClickingFavorite() {
    var favoriteToggleCount = 0
    val apps = sampleApps()

    composeRule.setContent {
      AppDrawerTheme {
        var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = apps,
                contextMenuApp = contextMenuApp,
              ),
            isDrawerVisible = true,
            windowFocusTrigger = 1,
            onLaunchApp = {},
            onAppInfo = {},
            onUninstallApp = {},
            onSwitchHdmi = {},
            onCloseDrawer = {},
            onItemFocused = {},
            onOpenContextMenu = { pkg -> contextMenuApp = apps.first { it.packageName == pkg } },
            onDismissContextMenu = { contextMenuApp = null },
            onOpenHdmiContextMenu = {},
            onDismissHdmiContextMenu = {},
            onStartRenameHdmi = {},
            onSaveHdmiName = { _, _ -> },
            onResetHdmiName = {},
            onDismissRenameHdmi = {},
            onHideHdmiInput = {},
            onUnhideHdmiInput = {},
            onToggleFavorite = { favoriteToggleCount++ },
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
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()

    val firstTile = composeRule.onNodeWithTag("app_tile_com.example.app1")
    firstTile.assertIsFocused()

    // Hold OK down past the 420ms threshold while keeping the button pressed
    firstTile.performKeyInput { keyDown(Key.DirectionCenter) }
    composeRule.mainClock.advanceTimeBy(550)
    composeRule.waitForIdle()

    // Menu should open, and Pin to Favorites should NOT have been triggered
    composeRule.onNodeWithTag("app_context_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("context_action_favorite").assertIsFocused()
    assertEquals(0, favoriteToggleCount)

    // Releasing the held OK button must NOT trigger Pin to Favorites
    composeRule.onNodeWithTag("context_action_favorite").performKeyInput {
      keyUp(Key.DirectionCenter)
    }
    composeRule.waitForIdle()
    assertEquals(0, favoriteToggleCount)

    // User can navigate down in the popup without losing focus or auto-clicking
    composeRule.onNodeWithTag("context_action_favorite").performKeyInput {
      pressKey(Key.DirectionDown)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("context_action_move").assertIsFocused()
    assertEquals(0, favoriteToggleCount)

    // Navigating back up and pressing OK triggers Pin to Favorites
    composeRule.onNodeWithTag("context_action_move").performKeyInput {
      pressKey(Key.DirectionUp)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("context_action_favorite").performKeyInput {
      pressKey(Key.DirectionCenter)
    }
    composeRule.waitForIdle()
    assertEquals(1, favoriteToggleCount)
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun hdmiLongPressOk_opensContextMenuWithoutAutoClickingRename() {
    var renameTriggeredCount = 0
    val apps = sampleApps(5)
    val hdmiInputs = sampleHdmiInputs()

    composeRule.setContent {
      AppDrawerTheme {
        var contextMenuHdmi by remember { mutableStateOf<HdmiInputEntry?>(null) }
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                hdmiInputs = hdmiInputs,
                regularApps = apps,
                contextMenuHdmi = contextMenuHdmi,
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
            onOpenHdmiContextMenu = { id -> contextMenuHdmi = hdmiInputs.first { it.id == id } },
            onDismissHdmiContextMenu = { contextMenuHdmi = null },
            onStartRenameHdmi = { renameTriggeredCount++ },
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()

    // Navigate up from first app tile to HDMI 1 pill
    composeRule.onNodeWithTag("app_tile_com.example.app1").performKeyInput {
      pressKey(Key.DirectionUp)
    }
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()
    val hdmiTile = composeRule.onNodeWithTag("hdmi_tile_hdmi_1")
    hdmiTile.assertIsFocused()

    hdmiTile.performKeyInput { keyDown(Key.DirectionCenter) }
    composeRule.mainClock.advanceTimeBy(550)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("hdmi_context_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("hdmi_context_rename").assertIsFocused()
    assertEquals(0, renameTriggeredCount)

    composeRule.onNodeWithTag("hdmi_context_rename").performKeyInput {
      keyUp(Key.DirectionCenter)
    }
    composeRule.waitForIdle()
    assertEquals(0, renameTriggeredCount)
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun returningToDrawer_restoresFocusAndAllowsDpadNavigationAcrossFiveColumnRow() {
    val apps = sampleApps(10)
    val triggerState = mutableIntStateOf(1)
    var focusedKey by mutableStateOf<String?>(null)
    var contextMenuApp by mutableStateOf<AppEntry?>(null)

    composeRule.setContent {
      AppDrawerTheme {
        val trigger by triggerState
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = apps,
                focusedItemKey = focusedKey,
                contextMenuApp = contextMenuApp,
              ),
            isDrawerVisible = true,
            windowFocusTrigger = trigger,
            onLaunchApp = {},
            onAppInfo = {},
            onUninstallApp = {},
            onSwitchHdmi = {},
            onCloseDrawer = {},
            onItemFocused = { focusedKey = it },
            onOpenContextMenu = { pkg -> contextMenuApp = apps.first { it.packageName == pkg } },
            onDismissContextMenu = { contextMenuApp = null },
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Navigate right to App 2, then down to App 7 (5 columns per row: row1 = 1..5, row2 = 6..10)
    composeRule.onNodeWithTag("app_tile_com.example.app1").performKeyInput {
      pressKey(Key.DirectionRight)
    }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_tile_com.example.app2").assertIsFocused()

    composeRule.onNodeWithTag("app_tile_com.example.app2").performKeyInput {
      pressKey(Key.DirectionDown)
    }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_tile_com.example.app7").assertIsFocused()

    // Simulate returning to the app window
    triggerState.intValue = 2
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    // Focus stays on App 7 and D-pad right moves to App 8
    composeRule.onNodeWithTag("app_tile_com.example.app7").assertIsFocused()
    composeRule.onNodeWithTag("app_tile_com.example.app7").performKeyInput {
      pressKey(Key.DirectionRight)
    }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    assertEquals("app:com.example.app8", focusedKey)
    composeRule.onNodeWithTag("app_tile_com.example.app8").assertIsFocused()

    // Simulate opening and dismissing context menu (drawer temporarily loses focus, then restores it)
    contextMenuApp = apps[7] // App 8
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("context_action_favorite").assertIsFocused()

    contextMenuApp = null
    triggerState.intValue = 3
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("app_tile_com.example.app8").assertIsFocused()
    composeRule.onNodeWithTag("app_tile_com.example.app8").performKeyInput {
      pressKey(Key.DirectionRight)
    }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    assertEquals("app:com.example.app9", focusedKey)
    composeRule.onNodeWithTag("app_tile_com.example.app9").assertIsFocused()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun settingsGear_opensSettingsAndLongPressOpensAndroidSettings() {
    var androidSettingsCount = 0
    var showSettings by mutableStateOf(false)
    var showHidden by mutableStateOf(false)
    var columnCount by mutableIntStateOf(DrawerPreferences.DEFAULT_COLUMN_COUNT)
    var closeWhenLeaving by mutableStateOf(false)
    var resetOrderCount = 0
    val apps = sampleApps(8, favoriteFirst = true)
    val hiddenApps = listOf(apps.last())
    val visibleFavs = listOf(apps.first())
    val visibleRegulars = apps.drop(1).dropLast(1)

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                favorites = visibleFavs,
                regularApps = visibleRegulars,
                hiddenApps = hiddenApps,
                hasCustomOrder = true,
                columnCount = columnCount,
                closeWhenLeaving = closeWhenLeaving,
                showSettingsDialog = showSettings,
                showHiddenDialog = showHidden,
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
            onOpenSettings = { showSettings = true },
            onDismissSettings = { showSettings = false },
            onOpenAndroidSettings = { androidSettingsCount++ },
            onIncrementColumns = {
              if (columnCount < DrawerPreferences.MAX_COLUMN_COUNT) columnCount++
            },
            onDecrementColumns = {
              if (columnCount > DrawerPreferences.MIN_COLUMN_COUNT) columnCount--
            },
            onToggleCloseWhenLeaving = { closeWhenLeaving = !closeWhenLeaving },
            onOpenHiddenApps = {
              showSettings = false
              showHidden = true
            },
            onDismissHiddenApps = { showHidden = false },
            onResetOrder = { resetOrderCount++ },
            onClearError = {},
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // No favorite star icon badge on favorite tiles, and no footer hidden/reset buttons on main page
    composeRule.onNodeWithContentDescription("Favorite app").assertDoesNotExist()
    composeRule.onNodeWithTag("footer_hidden_apps_button").assertDoesNotExist()
    composeRule.onNodeWithTag("footer_reset_order_button").assertDoesNotExist()

    // Default 5 columns keeps the side window look (70% of 960dp = 672dp) with backdrop scrim
    composeRule.onNodeWithTag("drawer_backdrop_scrim").assertIsDisplayed()
    composeRule.onNodeWithTag("drawer_right_panel").assertWidthIsEqualTo(672.dp)

    // Gear button sits below all apps at the bottom-right corner (not floating over the last row)
    val gear = composeRule.onNodeWithTag("settings_gear_button")
    gear.assertIsDisplayed()
    val lastAppBounds = composeRule.onNodeWithTag("app_tile_com.example.app7").getUnclippedBoundsInRoot()
    val gearBounds = gear.getUnclippedBoundsInRoot()
    assertTrue(gearBounds.top >= lastAppBounds.bottom)
    assertTrue(gearBounds.left > 750.dp)

    // Navigate via D-pad down from Favorite App 1 to Regular Apps and then down to the Settings gear button
    composeRule.onNodeWithTag("app_tile_com.example.app1").performKeyInput {
      pressKey(Key.DirectionDown)
    }
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_tile_com.example.app2").performKeyInput {
      pressKey(Key.DirectionDown)
    }
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_tile_com.example.app7").performKeyInput {
      pressKey(Key.DirectionDown)
    }
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.waitForIdle()
    gear.assertIsFocused()

    // Long-pressing OK on gear opens Android Settings without opening Settings menu
    gear.performKeyInput { keyDown(Key.DirectionCenter) }
    composeRule.mainClock.advanceTimeBy(550)
    composeRule.waitForIdle()
    assertEquals(1, androidSettingsCount)
    composeRule.onNodeWithTag("settings_dialog").assertDoesNotExist()
    gear.performKeyInput { keyUp(Key.DirectionCenter) }
    composeRule.waitForIdle()

    // Short press opens Settings popup
    gear.performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_columns_value").assertTextEquals("5")

    // Close When Leaving defaults to OFF (keep running in background RAM) and toggles to ON
    composeRule.onNodeWithTag("settings_close_when_leaving_state", useUnmergedTree = true)
      .assertTextEquals("OFF")
    composeRule.onNodeWithTag("settings_close_when_leaving_row").performClick()
    composeRule.waitForIdle()
    assertEquals(true, closeWhenLeaving)
    composeRule.onNodeWithTag("settings_close_when_leaving_state", useUnmergedTree = true)
      .assertTextEquals("ON")

    // Incrementing to 6 triggers full-screen mode (full 960dp width) and hides the scrim
    composeRule.onNodeWithTag("settings_columns_increase").performClick()
    composeRule.mainClock.advanceTimeBy(400)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_columns_value").assertTextEquals("6")
    composeRule.onNodeWithTag("drawer_right_panel").assertWidthIsEqualTo(960.dp)
    composeRule.onNodeWithTag("drawer_backdrop_scrim").assertDoesNotExist()

    // Stepper respects upper clamp of 9 and lower clamp of 3
    repeat(5) { composeRule.onNodeWithTag("settings_columns_increase").performClick() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_columns_value").assertTextEquals("9")
    repeat(8) { composeRule.onNodeWithTag("settings_columns_decrease").performClick() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_columns_value").assertTextEquals("3")

    // Reset order & Hidden apps live inside Settings menu
    composeRule.onNodeWithTag("settings_reset_order_row").performClick()
    composeRule.waitForIdle()
    assertEquals(1, resetOrderCount)

    composeRule.onNodeWithTag("settings_hidden_apps_row").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_dialog").assertDoesNotExist()
    composeRule.onNodeWithTag("hidden_apps_dialog").assertIsDisplayed()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun moveModeLeftToRight_updatesOrderSmoothlyAndKeepsFocusOnMovedTile() {
    var apps by mutableStateOf(sampleApps(5))
    var movingPkg by mutableStateOf<String?>("com.example.app1")

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = apps,
                movingPackage = movingPkg,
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
            onStartMoveMode = { movingPkg = it },
            onMoveDelta = { delta ->
              val currentIdx = apps.indexOfFirst { it.packageName == movingPkg }
              if (currentIdx >= 0) {
                val targetIdx = (currentIdx + delta).coerceIn(0, apps.lastIndex)
                if (targetIdx != currentIdx) {
                  val mutable = apps.toMutableList()
                  val item = mutable.removeAt(currentIdx)
                  mutable.add(targetIdx, item)
                  apps = mutable
                }
              }
            },
            onFinishMoveMode = { movingPkg = null },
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    val movedTile = composeRule.onNodeWithTag("app_tile_com.example.app1")
    movedTile.assertIsFocused()

    movedTile.performKeyInput { pressKey(Key.DirectionRight) }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    assertEquals("com.example.app2", apps[0].packageName)
    assertEquals("com.example.app1", apps[1].packageName)
    movedTile.assertIsFocused()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun centerRowLeftToRight_doesNotShiftSiblingTilesVertically() {
    val apps = sampleApps(35)

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState = DrawerUiState(isLoading = false, regularApps = apps),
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Navigate down 3 rows to the center row (5 cols/row: row1=1..5, row2=6..10, row3=11..15, row4=16..20)
    listOf("app1", "app6", "app11").forEach { name ->
      composeRule.onNodeWithTag("app_tile_com.example.$name").performKeyInput {
        pressKey(Key.DirectionDown)
      }
      composeRule.mainClock.advanceTimeBy(200)
      composeRule.waitForIdle()
    }

    val rowStart = composeRule.onNodeWithTag("app_tile_com.example.app16")
    val rowItem2 = composeRule.onNodeWithTag("app_tile_com.example.app17")
    val rowItem3 = composeRule.onNodeWithTag("app_tile_com.example.app18")
    val rowItem4 = composeRule.onNodeWithTag("app_tile_com.example.app19")
    val rowEnd = composeRule.onNodeWithTag("app_tile_com.example.app20")
    rowStart.assertIsFocused()

    val baselineTop16 = rowStart.getUnclippedBoundsInRoot().top
    val baselineTop17 = rowItem2.getUnclippedBoundsInRoot().top
    val baselineTop18 = rowItem3.getUnclippedBoundsInRoot().top
    val baselineTop19 = rowItem4.getUnclippedBoundsInRoot().top
    val baselineTop20 = rowEnd.getUnclippedBoundsInRoot().top

    // Traverse left -> right across the center row; every tile's vertical slot bounds must stay fixed
    listOf(rowStart, rowItem2, rowItem3).forEachIndexed { idx, tile ->
      tile.performKeyInput { pressKey(Key.DirectionRight) }
      composeRule.mainClock.advanceTimeBy(250)
      composeRule.waitForIdle()
      val nextTile = listOf(rowItem2, rowItem3, rowItem4)[idx]
      nextTile.assertIsFocused()
      assertEquals(baselineTop16, rowStart.getUnclippedBoundsInRoot().top)
      assertEquals(baselineTop17, rowItem2.getUnclippedBoundsInRoot().top)
      assertEquals(baselineTop18, rowItem3.getUnclippedBoundsInRoot().top)
      assertEquals(baselineTop19, rowItem4.getUnclippedBoundsInRoot().top)
      assertEquals(baselineTop20, rowEnd.getUnclippedBoundsInRoot().top)
    }
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun navigateDownThenUpToTopRow_restoresAppsHeaderAndTopHeadroom() {
    val apps = sampleApps(35)

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState = DrawerUiState(isLoading = false, regularApps = apps),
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Navigate down 5 rows to force the Apps header off screen
    listOf("app1", "app6", "app11", "app16", "app21").forEach { name ->
      composeRule.onNodeWithTag("app_tile_com.example.$name").performKeyInput {
        pressKey(Key.DirectionDown)
      }
      composeRule.mainClock.advanceTimeBy(200)
      composeRule.waitForIdle()
    }

    // Navigate back up to the first row
    listOf("app26", "app21", "app16", "app11", "app6").forEach { name ->
      composeRule.onNodeWithTag("app_tile_com.example.$name").performKeyInput {
        pressKey(Key.DirectionUp)
      }
      composeRule.mainClock.advanceTimeBy(250)
      composeRule.waitForIdle()
    }
    composeRule.mainClock.advanceTimeBy(500)
    composeRule.waitForIdle()

    val firstTile = composeRule.onNodeWithTag("app_tile_com.example.app1")
    val header = composeRule.onNodeWithTag("section_header_apps")
    val grid = composeRule.onNodeWithTag("apps_grid")

    firstTile.assertIsFocused()
    header.assertIsDisplayed()

    val gridBounds = grid.getUnclippedBoundsInRoot()
    val headerBounds = header.getUnclippedBoundsInRoot()
    val firstTileBounds = firstTile.getUnclippedBoundsInRoot()

    // Extra top clearance guarantees both the header and the 1.14x/1.16x zoomed tile never clip
    assertTrue(headerBounds.top >= gridBounds.top + 18.dp)
    assertTrue(firstTileBounds.top >= headerBounds.bottom + 14.dp)

    // Moving right on the top row must keep header and siblings completely stationary
    val baselineHeaderTop = headerBounds.top
    val baselineFirstTop = firstTileBounds.top
    firstTile.performKeyInput { pressKey(Key.DirectionRight) }
    composeRule.mainClock.advanceTimeBy(250)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("app_tile_com.example.app2").assertIsFocused()
    assertEquals(baselineHeaderTop, header.getUnclippedBoundsInRoot().top)
    assertEquals(baselineFirstTop, firstTile.getUnclippedBoundsInRoot().top)
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun returnFromBackground_resetsToTopFirstAppAndShowsHeader() {
    val apps = sampleApps(35)
    var resetTrigger by mutableIntStateOf(0)

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState = DrawerUiState(isLoading = false, regularApps = apps),
            isDrawerVisible = true,
            windowFocusTrigger = 1,
            resetToTopTrigger = resetTrigger,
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Scroll down deep into the grid
    listOf("app1", "app6", "app11", "app16", "app21").forEach { name ->
      composeRule.onNodeWithTag("app_tile_com.example.$name").performKeyInput {
        pressKey(Key.DirectionDown)
      }
      composeRule.mainClock.advanceTimeBy(200)
      composeRule.waitForIdle()
    }
    composeRule.onNodeWithTag("app_tile_com.example.app26").assertIsFocused()

    // Simulate leaving the app and coming back
    composeRule.runOnIdle { resetTrigger++ }
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    val firstTile = composeRule.onNodeWithTag("app_tile_com.example.app1")
    val header = composeRule.onNodeWithTag("section_header_apps")
    val grid = composeRule.onNodeWithTag("apps_grid")

    firstTile.assertIsFocused()
    header.assertIsDisplayed()
    assertTrue(header.getUnclippedBoundsInRoot().top >= grid.getUnclippedBoundsInRoot().top + 18.dp)
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun moveMode_doesNotShowTopInstructionBanner() {
    val apps = sampleApps(6)

    composeRule.setContent {
      AppDrawerTheme {
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = apps,
                movingPackage = "com.example.app1",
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("move_mode_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("app_tile_com.example.app1").assertIsFocused()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun hidingApp_selectsNextReplacementAppInsteadOfTopFirst() {
    val allApps = sampleApps(8)

    composeRule.setContent {
      AppDrawerTheme {
        var visibleApps by remember { mutableStateOf(allApps) }
        var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
        var focusedKey by remember { mutableStateOf<String?>(null) }
        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = visibleApps,
                contextMenuApp = contextMenuApp,
                focusedItemKey = focusedKey,
              ),
            isDrawerVisible = true,
            windowFocusTrigger = 1,
            onLaunchApp = {},
            onAppInfo = {},
            onUninstallApp = {},
            onSwitchHdmi = {},
            onCloseDrawer = {},
            onItemFocused = {},
            onOpenContextMenu = { pkg ->
              focusedKey = null
              contextMenuApp = visibleApps.first { it.packageName == pkg }
            },
            onDismissContextMenu = { contextMenuApp = null },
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
            onHideApp = { pkg ->
              val idx = visibleApps.indexOfFirst { it.packageName == pkg }
              val nextPkg =
                visibleApps.getOrNull(idx + 1)?.packageName
                  ?: visibleApps.getOrNull(idx - 1)?.packageName
              focusedKey = nextPkg?.let { com.example.ui.DrawerViewModel.appFocusKey(it) }
              contextMenuApp = null
              visibleApps = visibleApps.filterNot { it.packageName == pkg }
            },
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
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    // Move to app3 and open its context menu
    composeRule.onNodeWithTag("app_tile_com.example.app1").performKeyInput {
      pressKey(Key.DirectionRight)
    }
    composeRule.onNodeWithTag("app_tile_com.example.app2").performKeyInput {
      pressKey(Key.DirectionRight)
    }
    composeRule.onNodeWithTag("app_tile_com.example.app3").assertIsFocused()
    composeRule.onNodeWithTag("app_tile_com.example.app3").performKeyInput { pressKey(Key.Menu) }
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("context_action_hide").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("app_tile_com.example.app3").assertDoesNotExist()
    composeRule.onNodeWithTag("app_tile_com.example.app4").assertIsFocused()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun hiddenApps_unhidingKeepsFocusInDialogAndBackReturnsToSettings() {
    val allApps = sampleApps(6)

    composeRule.setContent {
      AppDrawerTheme {
        var hiddenPkgs by remember {
          mutableStateOf(listOf("com.example.app2", "com.example.app3", "com.example.app4"))
        }
        var showSettings by remember { mutableStateOf(true) }
        var showHidden by remember { mutableStateOf(false) }

        Box(modifier = Modifier.size(960.dp, 540.dp)) {
          DrawerScreen(
            uiState =
              DrawerUiState(
                isLoading = false,
                regularApps = allApps.filterNot { it.packageName in hiddenPkgs },
                hiddenApps = allApps.filter { it.packageName in hiddenPkgs },
                showSettingsDialog = showSettings,
                showHiddenDialog = showHidden,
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
            onUnhideApp = { pkg -> hiddenPkgs = hiddenPkgs - pkg },
            onOpenSettings = { showSettings = true },
            onDismissSettings = { showSettings = false },
            onOpenAndroidSettings = {},
            onIncrementColumns = {},
            onDecrementColumns = {},
            onToggleCloseWhenLeaving = {},
            onOpenHiddenApps = {
              showSettings = false
              showHidden = true
            },
            onDismissHiddenApps = {
              showHidden = false
              showSettings = true
            },
            onResetOrder = {},
            onClearError = {},
          )
        }
      }
    }

    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_hidden_apps_row").performClick()
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("hidden_apps_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unhide_app_com.example.app2").assertIsFocused()

    // Unhide app2 -> focus moves to app3, NOT to the background drawer
    composeRule.onNodeWithTag("unhide_app_com.example.app2").performClick()
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unhide_app_com.example.app3").assertIsFocused()

    // Unhide app3 -> focus moves to app4
    composeRule.onNodeWithTag("unhide_app_com.example.app3").performClick()
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unhide_app_com.example.app4").assertIsFocused()

    // Unhide app4 -> list is empty, focus moves to dialog Close button
    composeRule.onNodeWithTag("unhide_app_com.example.app4").performClick()
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hidden_apps_close_button").assertIsFocused()

    // Pressing Back returns to Settings menu with focus on Hidden Apps row
    composeRule.onNodeWithTag("hidden_apps_close_button").performKeyInput {
      pressKey(Key.Escape)
    }
    composeRule.mainClock.advanceTimeBy(200)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("hidden_apps_dialog").assertDoesNotExist()
    composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_hidden_apps_row").assertIsFocused()
  }
}
