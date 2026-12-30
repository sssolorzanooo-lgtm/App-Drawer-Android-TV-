package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.media.tv.TvContract
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppEntry
import com.example.data.HdmiInputEntry
import com.example.ui.DrawerScreen
import com.example.ui.DrawerViewModel
import com.example.ui.theme.AppDrawerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: DrawerViewModel by viewModels()
  private var windowFocusTrigger by mutableIntStateOf(0)
  private var resumeGeneration by mutableIntStateOf(0)
  private var resetToTopTrigger by mutableIntStateOf(0)
  private var hasLeftActivity = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    setContent {
      AppDrawerTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        var isDrawerVisible by remember { mutableStateOf(true) }
        val coroutineScope = rememberCoroutineScope()

        LaunchedEffect(resumeGeneration) {
          isDrawerVisible = true
        }

        DisposableEffect(Unit) {
          val receiver =
            object : BroadcastReceiver() {
              override fun onReceive(context: Context?, intent: Intent?) {
                val changedPkg = intent?.data?.schemeSpecificPart
                viewModel.refreshApps(changedPackage = changedPkg)
              }
            }
          val filter =
            IntentFilter().apply {
              addAction(Intent.ACTION_PACKAGE_ADDED)
              addAction(Intent.ACTION_PACKAGE_REMOVED)
              addAction(Intent.ACTION_PACKAGE_REPLACED)
              addDataScheme("package")
            }
          ContextCompat.registerReceiver(
            this@MainActivity,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
          )
          onDispose { unregisterReceiver(receiver) }
        }

        val leaveDrawer: () -> Unit = {
          if (uiState.closeWhenLeaving) {
            viewModel.releaseMemoryCache()
            finishAndRemoveTask()
          }
        }

        val closeDrawerSmoothly: () -> Unit = {
          coroutineScope.launch {
            isDrawerVisible = false
            delay(180)
            if (uiState.closeWhenLeaving) {
              viewModel.releaseMemoryCache()
              finishAndRemoveTask()
            } else {
              moveTaskToBack(true)
            }
          }
        }

        BackHandler {
          when {
            uiState.renamingHdmi != null -> viewModel.dismissRenameHdmi()
            uiState.contextMenuHdmi != null -> viewModel.dismissHdmiContextMenu()
            uiState.contextMenuApp != null -> viewModel.dismissContextMenu()
            uiState.showHiddenDialog -> viewModel.dismissHiddenAppsDialog()
            uiState.showSettingsDialog -> viewModel.dismissSettingsDialog()
            uiState.movingPackage != null -> viewModel.finishMoveMode()
            else -> closeDrawerSmoothly()
          }
        }

        DrawerScreen(
          uiState = uiState,
          isDrawerVisible = isDrawerVisible,
          windowFocusTrigger = windowFocusTrigger,
          resetToTopTrigger = resetToTopTrigger,
          onLaunchApp = { app -> launchApp(app, leaveDrawer) },
          onAppInfo = { app -> openAppInfo(app.packageName) },
          onUninstallApp = { app -> uninstallApp(app) },
          onSwitchHdmi = { input -> switchHdmiInput(input, leaveDrawer) },
          onCloseDrawer = closeDrawerSmoothly,
          onItemFocused = viewModel::onItemFocused,
          onOpenContextMenu = viewModel::openContextMenu,
          onDismissContextMenu = viewModel::dismissContextMenu,
          onOpenHdmiContextMenu = viewModel::openHdmiContextMenu,
          onDismissHdmiContextMenu = viewModel::dismissHdmiContextMenu,
          onStartRenameHdmi = viewModel::startRenameHdmi,
          onSaveHdmiName = viewModel::saveHdmiName,
          onResetHdmiName = viewModel::resetHdmiName,
          onDismissRenameHdmi = viewModel::dismissRenameHdmi,
          onHideHdmiInput = viewModel::hideHdmiInput,
          onUnhideHdmiInput = viewModel::unhideHdmiInput,
          onToggleFavorite = viewModel::toggleFavorite,
          onStartMoveMode = viewModel::startMoveMode,
          onMoveDelta = viewModel::moveActiveTile,
          onFinishMoveMode = viewModel::finishMoveMode,
          onHideApp = viewModel::hideApp,
          onUnhideApp = viewModel::unhideApp,
          onOpenSettings = viewModel::openSettingsDialog,
          onDismissSettings = viewModel::dismissSettingsDialog,
          onOpenAndroidSettings = { openAndroidSettings() },
          onIncrementColumns = viewModel::incrementColumns,
          onDecrementColumns = viewModel::decrementColumns,
          onToggleCloseWhenLeaving = viewModel::toggleCloseWhenLeaving,
          onOpenHiddenApps = viewModel::openHiddenAppsFromSettings,
          onDismissHiddenApps = viewModel::dismissHiddenAppsDialog,
          onResetOrder = viewModel::resetOrder,
          onClearError = viewModel::clearError,
          onCheckForUpdates = viewModel::checkForUpdatesManually,
          onOpenUpdateRelease = viewModel::openUpdateRelease,
          onDismissUpdateBanner = viewModel::dismissUpdateBanner,
        )
      }
    }
  }

  override fun onStop() {
    super.onStop()
    hasLeftActivity = true
  }

  override fun onResume() {
    super.onResume()
    resumeGeneration++
    if (hasLeftActivity) {
      hasLeftActivity = false
      viewModel.resetFocusToTop()
      resetToTopTrigger++
    }
    viewModel.refreshApps()
    windowFocusTrigger++
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      windowFocusTrigger++
    }
  }

  private fun launchApp(app: AppEntry, onAfterLeave: () -> Unit) {
    val intent = app.launchIntent
    if (intent == null) {
      viewModel.showError(getString(R.string.app_launch_error, app.label))
      return
    }
    runCatching {
        startActivity(intent)
        onAfterLeave()
      }
      .onFailure { viewModel.showError(getString(R.string.app_launch_error, app.label)) }
  }

  private fun switchHdmiInput(input: HdmiInputEntry, onAfterLeave: () -> Unit) {
    val tvInputId = input.tvInputId
    if (tvInputId != null) {
      val passthroughUri = TvContract.buildChannelUriForPassthroughInput(tvInputId)
      val passthroughIntent =
        Intent(Intent.ACTION_VIEW, passthroughUri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      if (passthroughIntent.resolveActivity(packageManager) != null) {
        val launched =
          runCatching {
              startActivity(passthroughIntent)
              onAfterLeave()
            }
            .isSuccess
        if (launched) return
      }

      val channelsIntent =
        Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      if (channelsIntent.resolveActivity(packageManager) != null) {
        val launched =
          runCatching {
              startActivity(channelsIntent)
              onAfterLeave()
            }
            .isSuccess
        if (launched) return
      }
    }

    viewModel.showError(getString(R.string.hdmi_switch_error, input.displayLabel))
  }

  private fun openAppInfo(packageName: String) {
    val infoIntent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { startActivity(infoIntent) }
      .onFailure { viewModel.showError(getString(R.string.app_launch_error, packageName)) }
  }

  private fun uninstallApp(app: AppEntry) {
    val deleteIntent =
      Intent(Intent.ACTION_DELETE).apply {
        data = Uri.fromParts("package", app.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { startActivity(deleteIntent) }
      .onFailure { viewModel.showError(getString(R.string.app_uninstall_error, app.label)) }
  }

  private fun openAndroidSettings() {
    val settingsIntent =
      Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { startActivity(settingsIntent) }
      .onFailure { viewModel.showError(getString(R.string.android_settings_error)) }
  }
}
