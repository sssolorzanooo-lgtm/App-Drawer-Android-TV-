package com.example.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppEntry
import com.example.data.DrawerPreferences
import com.example.data.HdmiInputEntry
import com.example.ui.components.AppUpdateBanner
import com.example.ui.theme.CharcoalEdgeDivider
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.DrawerScrim
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.updates.AppReleaseInfo
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
private val RowStableBringIntoViewSpec =
  object : BringIntoViewSpec {
    override fun calculateScrollDistance(
      offset: Float,
      size: Float,
      containerSize: Float,
    ): Float {
      val trailingEdge = offset + size
      val delta =
        when {
          // Row is already fully visible vertically: do not scroll.
          offset >= 0f && trailingEdge <= containerSize -> 0f
          // Item spans past both edges: hold steady instead of oscillating.
          offset < 0f && trailingEdge > containerSize -> 0f
          abs(offset) < abs(trailingEdge - containerSize) -> offset
          else -> trailingEdge - containerSize
        }
      return if (abs(delta) < 1f) 0f else delta
    }
  }

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun DrawerScreen(
  uiState: DrawerUiState,
  isDrawerVisible: Boolean,
  windowFocusTrigger: Int,
  resetToTopTrigger: Int = 0,
  onLaunchApp: (AppEntry) -> Unit,
  onAppInfo: (AppEntry) -> Unit,
  onUninstallApp: (AppEntry) -> Unit,
  onSwitchHdmi: (HdmiInputEntry) -> Unit,
  onCloseDrawer: () -> Unit,
  onItemFocused: (String) -> Unit,
  onOpenContextMenu: (String) -> Unit,
  onDismissContextMenu: () -> Unit,
  onOpenHdmiContextMenu: (String) -> Unit,
  onDismissHdmiContextMenu: () -> Unit,
  onStartRenameHdmi: (String) -> Unit,
  onSaveHdmiName: (String, String) -> Unit,
  onResetHdmiName: (String) -> Unit,
  onDismissRenameHdmi: () -> Unit,
  onHideHdmiInput: (String) -> Unit,
  onUnhideHdmiInput: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onStartMoveMode: (String) -> Unit,
  onMoveDelta: (Int) -> Unit,
  onFinishMoveMode: () -> Unit,
  onHideApp: (String) -> Unit,
  onUnhideApp: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onDismissSettings: () -> Unit,
  onOpenAndroidSettings: () -> Unit,
  onIncrementColumns: () -> Unit,
  onDecrementColumns: () -> Unit,
  onToggleCloseWhenLeaving: () -> Unit,
  onOpenHiddenApps: () -> Unit,
  onDismissHiddenApps: () -> Unit,
  onResetOrder: () -> Unit,
  onClearError: () -> Unit,
  onCheckForUpdates: () -> Unit = {},
  onOpenUpdateRelease: (AppReleaseInfo) -> Unit = {},
  onDismissUpdateBanner: (Int) -> Unit = {},
) {
  val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
  val gridState = rememberLazyGridState()
  val isWindowFocused = LocalWindowInfo.current.isWindowFocused
  val inputModeManager = LocalInputModeManager.current
  val view = LocalView.current
  val isTelevision =
    (LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
      Configuration.UI_MODE_TYPE_TELEVISION
  var hasActiveDrawerFocus by remember { mutableStateOf(false) }
  var activeFocusedKey by remember { mutableStateOf<String?>(null) }
  var wasModalOpen by remember { mutableStateOf(false) }
  var keyBeforeModal by remember { mutableStateOf<String?>(null) }
  var handledResetTrigger by remember { mutableIntStateOf(resetToTopTrigger) }
  var pendingResetToTop by remember { mutableStateOf(false) }
  var returningFromHiddenApps by remember { mutableStateOf(false) }
  val isModalOpen =
    uiState.contextMenuApp != null ||
      uiState.contextMenuHdmi != null ||
      uiState.renamingHdmi != null ||
      uiState.showSettingsDialog ||
      uiState.showHiddenDialog
  val scrimDescription = stringResource(R.string.drawer_scrim_description)

  fun requesterFor(focusKey: String): FocusRequester {
    return focusRequesters.getOrPut(focusKey) { FocusRequester() }
  }

  val allAppFocusKeys =
    remember(uiState.favorites, uiState.regularApps) {
      uiState.favorites.map { DrawerViewModel.appFocusKey(it.packageName) } +
        uiState.regularApps.map { DrawerViewModel.appFocusKey(it.packageName) }
    }
  val allHdmiFocusKeys =
    remember(uiState.hdmiInputs) {
      uiState.hdmiInputs.map { DrawerViewModel.hdmiFocusKey(it.id) }
    }
  val bannerFocusKeys =
    remember(uiState.updateBannerRelease) {
      if (uiState.updateBannerRelease != null) {
        listOf(
          DrawerViewModel.UPDATE_BANNER_LATER_FOCUS_KEY,
          DrawerViewModel.UPDATE_BANNER_ACTION_FOCUS_KEY,
        )
      } else {
        emptyList()
      }
    }
  val allVisibleFocusKeys =
    remember(bannerFocusKeys, allHdmiFocusKeys, allAppFocusKeys) {
      bannerFocusKeys + allHdmiFocusKeys + allAppFocusKeys + listOf(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY)
    }

  fun gridIndexForFocusKey(focusKey: String): Int? {
    var index = 0
    if (uiState.hdmiInputs.isNotEmpty()) {
      if (focusKey in allHdmiFocusKeys) return 0
      index += 1
    }
    if (uiState.favorites.isNotEmpty()) {
      index += 1 // header_favorites
      val favIdx =
        uiState.favorites.indexOfFirst { DrawerViewModel.appFocusKey(it.packageName) == focusKey }
      if (favIdx >= 0) return index + favIdx
      index += uiState.favorites.size
    }
    if (uiState.regularApps.isNotEmpty()) {
      index += 1 // header_apps
      val regIdx =
        uiState.regularApps.indexOfFirst { DrawerViewModel.appFocusKey(it.packageName) == focusKey }
      if (regIdx >= 0) return index + regIdx
      index += uiState.regularApps.size
    } else if (uiState.favorites.isEmpty()) {
      index += 1 // empty_apps_inline
    }
    if (focusKey == DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY) return index
    return null
  }

  val panelColumns =
    uiState.columnCount.coerceIn(
      DrawerPreferences.MIN_COLUMN_COUNT,
      DrawerPreferences.MAX_COLUMN_COUNT,
    )

  val topSectionFirstRowKeys =
    remember(uiState.favorites, uiState.regularApps, panelColumns) {
      val topApps = if (uiState.favorites.isNotEmpty()) uiState.favorites else uiState.regularApps
      topApps.take(panelColumns).map { DrawerViewModel.appFocusKey(it.packageName) }.toSet()
    }
  val appsSectionFirstRowKeys =
    remember(uiState.favorites, uiState.regularApps, panelColumns) {
      if (uiState.favorites.isNotEmpty() && uiState.regularApps.isNotEmpty()) {
        uiState.regularApps
          .take(panelColumns)
          .map { DrawerViewModel.appFocusKey(it.packageName) }
          .toSet()
      } else {
        emptySet()
      }
    }
  val appsHeaderGridIndex =
    remember(uiState.hdmiInputs, uiState.favorites, uiState.regularApps) {
      if (uiState.regularApps.isEmpty()) {
        null
      } else {
        var idx = 0
        if (uiState.hdmiInputs.isNotEmpty()) idx += 1
        if (uiState.favorites.isNotEmpty()) idx += 1 + uiState.favorites.size
        idx
      }
    }

  // Flag a fresh top-first-app reset whenever the activity resumes from being left.
  LaunchedEffect(resetToTopTrigger) {
    if (resetToTopTrigger > handledResetTrigger) {
      handledResetTrigger = resetToTopTrigger
      pendingResetToTop = true
      wasModalOpen = false
      keyBeforeModal = null
    }
  }

  // When navigating back up into the first row of a section, reveal its header if scrolled away.
  // Moving left/right on the same row leaves firstVisibleItemIndex/offset unchanged so siblings never shift.
  LaunchedEffect(
    activeFocusedKey,
    topSectionFirstRowKeys,
    appsSectionFirstRowKeys,
    appsHeaderGridIndex,
  ) {
    val focused = activeFocusedKey ?: return@LaunchedEffect
    if (isModalOpen || pendingResetToTop) return@LaunchedEffect
    when {
      focused in topSectionFirstRowKeys -> {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
          gridState.animateScrollToItem(index = 0, scrollOffset = 0)
        }
      }
      focused in appsSectionFirstRowKeys && appsHeaderGridIndex != null -> {
        if (
          gridState.firstVisibleItemIndex > appsHeaderGridIndex ||
            (gridState.firstVisibleItemIndex == appsHeaderGridIndex &&
              gridState.firstVisibleItemScrollOffset > 0)
        ) {
          gridState.animateScrollToItem(index = appsHeaderGridIndex, scrollOffset = 0)
        }
      }
    }
  }

  // Ensure initial focus lands cleanly on the first app tile (or HDMI pill when no apps),
  // reset straight to the top first app on return from background,
  // and restore focus after exiting menus or moving a tile.
  LaunchedEffect(
    allVisibleFocusKeys,
    isModalOpen,
    uiState.isLoading,
    uiState.movingPackage,
    isWindowFocused,
    windowFocusTrigger,
    pendingResetToTop,
    hasActiveDrawerFocus,
  ) {
    if (isModalOpen) {
      if (!wasModalOpen) {
        keyBeforeModal = activeFocusedKey ?: uiState.focusedItemKey
        wasModalOpen = true
      }
      return@LaunchedEffect
    }
    if (!isWindowFocused) {
      return@LaunchedEffect
    }

    if (pendingResetToTop) {
      if (uiState.isLoading) {
        return@LaunchedEffect
      }
      val firstAppTarget =
        allAppFocusKeys.firstOrNull()
          ?: allHdmiFocusKeys.firstOrNull()
          ?: DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY
      runCatching { gridState.scrollToItem(index = 0, scrollOffset = 0) }
      if (isTelevision || !view.isInTouchMode) {
        inputModeManager.requestInputMode(InputMode.Keyboard)
      }
      if (!view.hasFocus()) {
        view.requestFocus()
      }

      var focusedReset = false
      val firstRequester = focusRequesters[firstAppTarget]
      if (firstRequester != null && runCatching { firstRequester.requestFocus() }.isSuccess) {
        focusedReset = true
      } else {
        delay(60)
        runCatching { gridState.scrollToItem(index = 0, scrollOffset = 0) }
        delay(60)
        val retryRequester = focusRequesters[firstAppTarget]
        if (retryRequester != null && runCatching { retryRequester.requestFocus() }.isSuccess) {
          focusedReset = true
        } else {
          val resetCandidates =
            (allAppFocusKeys + allHdmiFocusKeys + listOf(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY))
              .distinct()
          for (candidateKey in resetCandidates) {
            val requester = focusRequesters[candidateKey] ?: continue
            if (runCatching { requester.requestFocus() }.isSuccess) {
              focusedReset = true
              break
            }
          }
        }
      }
      if (focusedReset || allVisibleFocusKeys.isEmpty()) {
        pendingResetToTop = false
      }
      wasModalOpen = false
      keyBeforeModal = null
      return@LaunchedEffect
    }

    val justClosedModal = wasModalOpen
    val restoreTarget =
      uiState.movingPackage?.let { DrawerViewModel.appFocusKey(it) }
        ?: uiState.focusedItemKey?.takeIf { it in allVisibleFocusKeys }
        ?: (if (justClosedModal) keyBeforeModal else null)?.takeIf { it in allVisibleFocusKeys }
        ?: allAppFocusKeys.firstOrNull()
        ?: allHdmiFocusKeys.firstOrNull()
        ?: DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY

    val alreadyOnValidTarget =
      if (uiState.movingPackage != null || justClosedModal) {
        activeFocusedKey != null && activeFocusedKey == restoreTarget
      } else {
        hasActiveDrawerFocus && activeFocusedKey != null && activeFocusedKey in allVisibleFocusKeys
      }
    if (alreadyOnValidTarget) {
      wasModalOpen = false
      keyBeforeModal = null
      return@LaunchedEffect
    }

    val candidates =
      (listOfNotNull(restoreTarget) +
          allAppFocusKeys +
          allHdmiFocusKeys +
          listOf(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY))
        .distinct()
    if (candidates.isEmpty()) {
      wasModalOpen = false
      keyBeforeModal = null
      return@LaunchedEffect
    }

    suspend fun tryFocusAny(): Boolean {
      if (isTelevision || !view.isInTouchMode) {
        inputModeManager.requestInputMode(InputMode.Keyboard)
      }
      if (!view.hasFocus()) {
        view.requestFocus()
      }
      for (candidateKey in candidates) {
        val requester = focusRequesters[candidateKey] ?: continue
        if (runCatching { requester.requestFocus() }.isSuccess && hasActiveDrawerFocus) {
          return true
        }
      }
      return false
    }

    delay(50)
    val nowAlreadyOnValidTarget =
      if (uiState.movingPackage != null || justClosedModal) {
        activeFocusedKey != null && activeFocusedKey == restoreTarget
      } else {
        hasActiveDrawerFocus && activeFocusedKey != null && activeFocusedKey in allVisibleFocusKeys
      }
    if (!nowAlreadyOnValidTarget) {
      if (!tryFocusAny()) {
        gridIndexForFocusKey(restoreTarget)?.let { targetIndex ->
          runCatching { gridState.scrollToItem(targetIndex) }
        }
        delay(90)
        tryFocusAny()
      }
    }
    wasModalOpen = false
    keyBeforeModal = null
  }

  // Auto-dismiss transient launch/HDMI status banner
  LaunchedEffect(uiState.errorMessage) {
    if (uiState.errorMessage != null) {
      delay(3_500L)
      onClearError()
    }
  }

  val totalHiddenCount = uiState.hiddenApps.size + uiState.hiddenHdmiInputs.size

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize().onPreviewKeyEvent { keyEvent ->
        val isDirectionalKey =
          keyEvent.key == Key.DirectionUp ||
            keyEvent.key == Key.DirectionDown ||
            keyEvent.key == Key.DirectionLeft ||
            keyEvent.key == Key.DirectionRight
        if (
          !isModalOpen &&
            !hasActiveDrawerFocus &&
            isDirectionalKey &&
            keyEvent.type == KeyEventType.KeyDown
        ) {
          inputModeManager.requestInputMode(InputMode.Keyboard)
          if (!view.hasFocus()) {
            view.requestFocus()
          }
          val fallbackTarget =
            uiState.movingPackage?.let { DrawerViewModel.appFocusKey(it) }
              ?: uiState.focusedItemKey?.takeIf { it in allVisibleFocusKeys }
              ?: allAppFocusKeys.firstOrNull()
              ?: allHdmiFocusKeys.firstOrNull()
              ?: DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY
          val candidates =
            (listOfNotNull(fallbackTarget) +
                allAppFocusKeys +
                allHdmiFocusKeys +
                listOf(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY))
              .distinct()
          for (candidateKey in candidates) {
            val requester = focusRequesters[candidateKey] ?: continue
            if (runCatching { requester.requestFocus() }.isSuccess && hasActiveDrawerFocus) {
              return@onPreviewKeyEvent true
            }
          }
        }
        false
      },
  ) {
    val isCompactWidth = maxWidth < 600.dp
    val isFullScreenDrawer = panelColumns > DrawerPreferences.SIDE_DRAWER_MAX_COLUMNS
    val targetPanelFraction =
      when {
        isFullScreenDrawer -> 1f
        isCompactWidth -> 0.90f
        else -> 0.70f
      }
    val panelFraction by animateFloatAsState(targetValue = targetPanelFraction, label = "panelWidth")

    // Dimmed backdrop on the left when in side-drawer mode so the previous app stays visible underneath
    AnimatedVisibility(
      visible = isDrawerVisible && !isFullScreenDrawer,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(DrawerScrim)
            .pointerInput(uiState.movingPackage) {
              detectTapGestures {
                if (uiState.movingPackage != null) {
                  onFinishMoveMode()
                } else {
                  onCloseDrawer()
                }
              }
            }
            .semantics { contentDescription = scrimDescription }
            .testTag("drawer_backdrop_scrim"),
      )
    }

    // Charcoal gray drawer panel (side window for <= 5 columns, full screen for > 5 columns)
    AnimatedVisibility(
      visible = isDrawerVisible,
      enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
      exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
      modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(panelFraction),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(CharcoalPanel)
            .pointerInput(Unit) { detectTapGestures {} }
            .focusProperties {
              enter = { if (isModalOpen) FocusRequester.Cancel else FocusRequester.Default }
            }
            .onFocusChanged { hasActiveDrawerFocus = it.hasFocus }
            .testTag("drawer_right_panel"),
      ) {
        // Subtle vertical divider along the left edge when anchored as a side drawer
        if (!isFullScreenDrawer) {
          Box(
            modifier =
              Modifier.align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(1.dp)
                .background(CharcoalEdgeDivider),
          )
        }

        Column(
          modifier =
            Modifier.fillMaxSize()
              .safeDrawingPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          if (uiState.errorMessage != null) {
            ErrorBanner(message = uiState.errorMessage)
            Spacer(modifier = Modifier.height(12.dp))
          }

          uiState.updateBannerRelease?.let { bannerRelease ->
            AppUpdateBanner(
              release = bannerRelease,
              onOpenRelease = { onOpenUpdateRelease(bannerRelease) },
              onLater = { onDismissUpdateBanner(bannerRelease.buildNumber) },
              laterFocusRequester = requesterFor(DrawerViewModel.UPDATE_BANNER_LATER_FOCUS_KEY),
              updateFocusRequester = requesterFor(DrawerViewModel.UPDATE_BANNER_ACTION_FOCUS_KEY),
              onLaterFocused = {
                if (!isModalOpen) onItemFocused(DrawerViewModel.UPDATE_BANNER_LATER_FOCUS_KEY)
              },
              onUpdateFocused = {
                if (!isModalOpen) onItemFocused(DrawerViewModel.UPDATE_BANNER_ACTION_FOCUS_KEY)
              },
              onLaterFocusStateChanged = { focused ->
                val key = DrawerViewModel.UPDATE_BANNER_LATER_FOCUS_KEY
                if (focused) {
                  activeFocusedKey = key
                } else if (activeFocusedKey == key) {
                  activeFocusedKey = null
                }
              },
              onUpdateFocusStateChanged = { focused ->
                val key = DrawerViewModel.UPDATE_BANNER_ACTION_FOCUS_KEY
                if (focused) {
                  activeFocusedKey = key
                } else if (activeFocusedKey == key) {
                  activeFocusedKey = null
                }
              },
            )
            Spacer(modifier = Modifier.height(10.dp))
          }

          when {
            uiState.isLoading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FocusWhite)
              }
            }
            uiState.hdmiInputs.isEmpty() &&
              uiState.favorites.isEmpty() &&
              uiState.regularApps.isEmpty() -> {
              Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  EmptyDrawerState()
                }
                Box(
                  contentAlignment = Alignment.CenterEnd,
                  modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                  SettingsGearButton(
                    focusRequester = requesterFor(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY),
                    onFocused = {
                      if (!isModalOpen) onItemFocused(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY)
                    },
                    onFocusStateChanged = { focused ->
                      val key = DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY
                      if (focused) {
                        activeFocusedKey = key
                      } else if (activeFocusedKey == key) {
                        activeFocusedKey = null
                      }
                    },
                    onShortPress = onOpenSettings,
                    onLongPress = onOpenAndroidSettings,
                  )
                }
              }
            }
            else -> {
              CompositionLocalProvider(
                LocalOverscrollConfiguration provides null,
                LocalBringIntoViewSpec provides RowStableBringIntoViewSpec,
              ) {
                LazyVerticalGrid(
                  state = gridState,
                  columns = GridCells.Fixed(panelColumns),
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                  verticalArrangement = Arrangement.spacedBy(14.dp),
                  contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 20.dp),
                  modifier = Modifier.fillMaxSize().testTag("apps_grid"),
                ) {
                if (uiState.hdmiInputs.isNotEmpty()) {
                  item(span = { GridItemSpan(maxLineSpan) }, key = "header_hdmi_inputs") {
                    HdmiInputsBar(
                      inputs = uiState.hdmiInputs,
                      focusRequesterFor = { id -> requesterFor(DrawerViewModel.hdmiFocusKey(id)) },
                      onInputFocused = { id ->
                        val key = DrawerViewModel.hdmiFocusKey(id)
                        if (!isModalOpen) onItemFocused(key)
                      },
                      onInputFocusStateChanged = { id, focused ->
                        val key = DrawerViewModel.hdmiFocusKey(id)
                        if (focused) {
                          activeFocusedKey = key
                        } else if (activeFocusedKey == key) {
                          activeFocusedKey = null
                        }
                      },
                      onSelectInput = onSwitchHdmi,
                      onOpenContextMenu = { entry -> onOpenHdmiContextMenu(entry.id) },
                      modifier = Modifier.padding(bottom = 4.dp),
                    )
                  }
                }

                if (uiState.favorites.isNotEmpty()) {
                  item(span = { GridItemSpan(maxLineSpan) }, key = "header_favorites") {
                    SectionHeader(
                      title = stringResource(R.string.section_favorites),
                      modifier = Modifier.padding(bottom = 4.dp).testTag("section_header_favorites"),
                    )
                  }
                  items(
                    items = uiState.favorites,
                    key = { "fav_${it.packageName}" },
                  ) { app ->
                    val appKey = DrawerViewModel.appFocusKey(app.packageName)
                    AppTileCard(
                      app = app,
                      columns = panelColumns,
                      isMoving = uiState.movingPackage == app.packageName,
                      focusRequester = requesterFor(appKey),
                      onFocused = { if (!isModalOpen) onItemFocused(appKey) },
                      onFocusStateChanged = { focused ->
                        if (focused) {
                          activeFocusedKey = appKey
                        } else if (activeFocusedKey == appKey) {
                          activeFocusedKey = null
                        }
                      },
                      onClick = { onLaunchApp(app) },
                      onLongClick = { onOpenContextMenu(app.packageName) },
                      onMoveDelta = onMoveDelta,
                      onFinishMove = onFinishMoveMode,
                      modifier =
                        if (uiState.movingPackage != null) {
                          Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec =
                              spring<IntOffset>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                              ),
                          )
                        } else {
                          Modifier
                        },
                    )
                  }
                }

                if (uiState.regularApps.isNotEmpty()) {
                  item(span = { GridItemSpan(maxLineSpan) }, key = "header_apps") {
                    SectionHeader(
                      title = stringResource(R.string.section_apps),
                      modifier =
                        Modifier.padding(
                          top = if (uiState.favorites.isNotEmpty()) 10.dp else 0.dp,
                          bottom = 4.dp,
                        )
                          .testTag("section_header_apps"),
                    )
                  }
                  items(
                    items = uiState.regularApps,
                    key = { it.packageName },
                  ) { app ->
                    val appKey = DrawerViewModel.appFocusKey(app.packageName)
                    AppTileCard(
                      app = app,
                      columns = panelColumns,
                      isMoving = uiState.movingPackage == app.packageName,
                      focusRequester = requesterFor(appKey),
                      onFocused = { if (!isModalOpen) onItemFocused(appKey) },
                      onFocusStateChanged = { focused ->
                        if (focused) {
                          activeFocusedKey = appKey
                        } else if (activeFocusedKey == appKey) {
                          activeFocusedKey = null
                        }
                      },
                      onClick = { onLaunchApp(app) },
                      onLongClick = { onOpenContextMenu(app.packageName) },
                      onMoveDelta = onMoveDelta,
                      onFinishMove = onFinishMoveMode,
                      modifier =
                        if (uiState.movingPackage != null) {
                          Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec =
                              spring<IntOffset>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                              ),
                          )
                        } else {
                          Modifier
                        },
                    )
                  }
                } else if (uiState.favorites.isEmpty()) {
                  item(span = { GridItemSpan(maxLineSpan) }, key = "empty_apps_inline") {
                    EmptyDrawerState()
                  }
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "footer_settings_gear") {
                  Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                  ) {
                    SettingsGearButton(
                      focusRequester = requesterFor(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY),
                      onFocused = {
                        if (!isModalOpen) onItemFocused(DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY)
                      },
                      onFocusStateChanged = { focused ->
                        val key = DrawerViewModel.SETTINGS_GEAR_FOCUS_KEY
                        if (focused) {
                          activeFocusedKey = key
                        } else if (activeFocusedKey == key) {
                          activeFocusedKey = null
                        }
                      },
                      onShortPress = onOpenSettings,
                      onLongPress = onOpenAndroidSettings,
                    )
                  }
                }
              }
              }
            }
          }
        }
      }
    }

    uiState.contextMenuApp?.let { selectedApp ->
      ContextMenuDialog(
        app = selectedApp,
        onToggleFavorite = { onToggleFavorite(selectedApp.packageName) },
        onMove = { onStartMoveMode(selectedApp.packageName) },
        onHide = { onHideApp(selectedApp.packageName) },
        onAppInfo = {
          onDismissContextMenu()
          onAppInfo(selectedApp)
        },
        onUninstall = {
          onDismissContextMenu()
          onUninstallApp(selectedApp)
        },
        onDismiss = onDismissContextMenu,
      )
    }

    uiState.contextMenuHdmi?.let { selectedHdmi ->
      HdmiContextMenuDialog(
        input = selectedHdmi,
        onRename = { onStartRenameHdmi(selectedHdmi.id) },
        onResetName = { onResetHdmiName(selectedHdmi.id) },
        onHide = { onHideHdmiInput(selectedHdmi.id) },
        onDismiss = onDismissHdmiContextMenu,
      )
    }

    uiState.renamingHdmi?.let { renamingHdmi ->
      HdmiRenameDialog(
        input = renamingHdmi,
        onSave = { updatedName -> onSaveHdmiName(renamingHdmi.id, updatedName) },
        onDismiss = onDismissRenameHdmi,
      )
    }

    if (uiState.showSettingsDialog) {
      SettingsDialog(
        columnCount = panelColumns,
        closeWhenLeaving = uiState.closeWhenLeaving,
        totalHiddenCount = totalHiddenCount,
        hasCustomOrder = uiState.hasCustomOrder,
        onIncrementColumns = onIncrementColumns,
        onDecrementColumns = onDecrementColumns,
        onToggleCloseWhenLeaving = onToggleCloseWhenLeaving,
        onOpenHiddenApps = {
          returningFromHiddenApps = true
          onOpenHiddenApps()
        },
        onResetOrder = onResetOrder,
        onDismiss = {
          returningFromHiddenApps = false
          onDismissSettings()
        },
        initialFocusOnHiddenApps = returningFromHiddenApps,
        updateStatus = uiState.updateStatus,
        onCheckForUpdates = onCheckForUpdates,
        onOpenUpdateRelease = onOpenUpdateRelease,
      )
    }

    if (uiState.showHiddenDialog) {
      HiddenAppsDialog(
        hiddenApps = uiState.hiddenApps,
        hiddenHdmiInputs = uiState.hiddenHdmiInputs,
        onUnhideApp = onUnhideApp,
        onUnhideHdmi = onUnhideHdmiInput,
        onDismiss = onDismissHiddenApps,
      )
    }
  }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    color = TextPrimary,
    modifier = modifier,
  )
}

@Composable
private fun ErrorBanner(message: String) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(Color(0x33E53935))
        .border(1.dp, CrimsonAccent, RoundedCornerShape(10.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Text(text = message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsGearButton(
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onFocusStateChanged: (Boolean) -> Unit,
  onShortPress: () -> Unit,
  onLongPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  var okHoldJob by remember { mutableStateOf<Job?>(null) }
  var okPressedDown by remember { mutableStateOf(false) }
  var okLongPressTriggered by remember { mutableStateOf(false) }
  val description = stringResource(R.string.settings_gear_description)

  DisposableEffect(Unit) {
    onDispose {
      okHoldJob?.cancel()
      okHoldJob = null
    }
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(48.dp)
        .shadow(elevation = if (isFocused) 8.dp else 0.dp, shape = CircleShape, clip = false)
        .clip(CircleShape)
        .background(if (isFocused) FocusWhite else Color.Transparent)
        .border(
          width = 1.dp,
          color = if (isFocused) FocusWhite else Color.Transparent,
          shape = CircleShape,
        )
        .focusRequester(focusRequester)
        .onFocusChanged { state ->
          isFocused = state.isFocused
          onFocusStateChanged(state.isFocused)
          if (state.isFocused) {
            onFocused()
          } else {
            okHoldJob?.cancel()
            okHoldJob = null
            okPressedDown = false
            okLongPressTriggered = false
          }
        }
        .onPreviewKeyEvent { keyEvent ->
          val isOkKey =
            keyEvent.key == Key.DirectionCenter ||
              keyEvent.key == Key.Enter ||
              keyEvent.key == Key.NumPadEnter

          when {
            keyEvent.key == Key.Menu && keyEvent.type == KeyEventType.KeyDown -> {
              onLongPress()
              true
            }
            isOkKey && keyEvent.type == KeyEventType.KeyDown -> {
              if (!okPressedDown) {
                okPressedDown = true
                okLongPressTriggered = false
                okHoldJob?.cancel()
                okHoldJob =
                  scope.launch {
                    delay(420L)
                    if (okPressedDown && !okLongPressTriggered) {
                      okLongPressTriggered = true
                      onLongPress()
                    }
                  }
              } else if (keyEvent.nativeKeyEvent.isLongPress && !okLongPressTriggered) {
                okLongPressTriggered = true
                okHoldJob?.cancel()
                okHoldJob = null
                onLongPress()
              }
              true
            }
            isOkKey && keyEvent.type == KeyEventType.KeyUp -> {
              okHoldJob?.cancel()
              okHoldJob = null
              val wasPressed = okPressedDown
              val wasLongPressed = okLongPressTriggered
              okPressedDown = false
              okLongPressTriggered = false
              if (wasPressed && !wasLongPressed) {
                onShortPress()
              }
              true
            }
            else -> false
          }
        }
        .combinedClickable(
          onClick = onShortPress,
          onLongClick = onLongPress,
        )
        .testTag("settings_gear_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.Settings,
      contentDescription = description,
      tint = if (isFocused) CharcoalPanel else TextSecondary.copy(alpha = 0.72f),
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
private fun EmptyDrawerState() {
  Column(
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().padding(24.dp).testTag("empty_drawer_state"),
  ) {
    Box(
      modifier =
        Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(CharcoalElevated),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DrawerIcons.Apps,
        contentDescription = null,
        tint = TextSecondary,
        modifier = Modifier.size(34.dp),
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = stringResource(R.string.empty_apps_title),
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.empty_apps_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
      textAlign = TextAlign.Center,
    )
  }
}
