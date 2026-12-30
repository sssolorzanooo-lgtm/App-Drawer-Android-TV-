package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.AppEntry
import com.example.data.AppOrderingEngine
import com.example.data.DrawerPreferences
import com.example.data.DrawerPreferencesStore
import com.example.data.HdmiInputEntry
import com.example.data.HdmiInputOrganizer
import com.example.data.HdmiInputRepository
import com.example.data.InstalledAppsRepository
import com.example.updates.AppReleaseInfo
import com.example.updates.AppUpdateManager
import com.example.updates.AppUpdateStatus
import com.example.updates.UpdateCheckResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DrawerUiState(
  val isLoading: Boolean = true,
  val hdmiInputs: List<HdmiInputEntry> = emptyList(),
  val hiddenHdmiInputs: List<HdmiInputEntry> = emptyList(),
  val favorites: List<AppEntry> = emptyList(),
  val regularApps: List<AppEntry> = emptyList(),
  val hiddenApps: List<AppEntry> = emptyList(),
  val hasCustomOrder: Boolean = false,
  val columnCount: Int = DrawerPreferences.DEFAULT_COLUMN_COUNT,
  val closeWhenLeaving: Boolean = false,
  val focusedItemKey: String? = null,
  val movingPackage: String? = null,
  val contextMenuApp: AppEntry? = null,
  val contextMenuHdmi: HdmiInputEntry? = null,
  val renamingHdmi: HdmiInputEntry? = null,
  val showSettingsDialog: Boolean = false,
  val showHiddenDialog: Boolean = false,
  val errorMessage: String? = null,
  val updateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
  val updateBannerRelease: AppReleaseInfo? = null,
)

class DrawerViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = InstalledAppsRepository(application)
  private val hdmiRepository = HdmiInputRepository(application)
  private val preferencesStore = DrawerPreferencesStore(application)
  private val updateManager = AppUpdateManager()

  private val installedAppsFlow = MutableStateFlow<List<AppEntry>>(emptyList())
  private val rawHdmiInputsFlow = MutableStateFlow<List<HdmiInputEntry>>(emptyList())
  private val isLoadingFlow = MutableStateFlow(true)
  private val focusedItemKeyFlow = MutableStateFlow<String?>(null)
  private var lastFocusedItemKey: String? = null
  private val movingPackageFlow = MutableStateFlow<String?>(null)
  private val contextMenuPackageFlow = MutableStateFlow<String?>(null)
  private val contextMenuHdmiIdFlow = MutableStateFlow<String?>(null)
  private val renamingHdmiIdFlow = MutableStateFlow<String?>(null)
  private val showSettingsDialogFlow = MutableStateFlow(false)
  private val showHiddenDialogFlow = MutableStateFlow(false)
  private val errorMessageFlow = MutableStateFlow<String?>(null)
  private val optimisticCustomOrderFlow = MutableStateFlow<List<String>?>(null)
  private val updateStatusFlow = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
  private val dismissedBannerBuildFlow = MutableStateFlow<Int?>(null)
  private var refreshJob: Job? = null
  private var saveOrderJob: Job? = null

  private data class InteractionState(
    val focusedItemKey: String?,
    val movingPackage: String?,
    val contextMenuPackage: String?,
    val contextMenuHdmiId: String?,
    val renamingHdmiId: String?,
    val showSettingsDialog: Boolean,
    val showHiddenDialog: Boolean,
    val errorMessage: String?,
  )

  private val baseInteractionFlow =
    combine(
      focusedItemKeyFlow,
      movingPackageFlow,
      contextMenuPackageFlow,
      contextMenuHdmiIdFlow,
      renamingHdmiIdFlow,
    ) { focusedKey, moving, contextPkg, contextHdmiId, renamingHdmiId ->
      InteractionState(
        focusedItemKey = focusedKey,
        movingPackage = moving,
        contextMenuPackage = contextPkg,
        contextMenuHdmiId = contextHdmiId,
        renamingHdmiId = renamingHdmiId,
        showSettingsDialog = false,
        showHiddenDialog = false,
        errorMessage = null,
      )
    }

  private val interactionFlow =
    combine(
      baseInteractionFlow,
      showSettingsDialogFlow,
      showHiddenDialogFlow,
      errorMessageFlow,
    ) { base, showSettings, showHidden, error ->
      base.copy(
        showSettingsDialog = showSettings,
        showHiddenDialog = showHidden,
        errorMessage = error,
      )
    }

  private val updateStateFlow =
    combine(updateStatusFlow, dismissedBannerBuildFlow) { status, dismissedBuild ->
      val banner = (status as? AppUpdateStatus.UpdateAvailable)
        ?.release
        ?.takeIf { it.buildNumber != dismissedBuild }
      status to banner
    }

  private val effectivePreferencesFlow =
    combine(preferencesStore.preferencesFlow, optimisticCustomOrderFlow) { prefs, optimisticOrder ->
      if (optimisticOrder != null) {
        prefs.copy(customOrder = optimisticOrder)
      } else {
        prefs
      }
    }

  private val coreDataFlow =
    combine(
      installedAppsFlow,
      rawHdmiInputsFlow,
      effectivePreferencesFlow,
      isLoadingFlow,
    ) { installed, rawHdmi, prefs: DrawerPreferences, loading ->
      CoreDataState(installed, rawHdmi, prefs, loading)
    }

  private data class CoreDataState(
    val installed: List<AppEntry>,
    val rawHdmi: List<HdmiInputEntry>,
    val prefs: DrawerPreferences,
    val loading: Boolean,
  )

  val uiState: StateFlow<DrawerUiState> =
    combine(
        coreDataFlow,
        interactionFlow,
        updateStateFlow,
      ) { core, interaction, (updateStatus, updateBannerRelease) ->
        val organizedApps = AppOrderingEngine.organize(core.installed, core.prefs)
        val organizedHdmi = HdmiInputOrganizer.organize(core.rawHdmi, core.prefs)
        val contextApp =
          interaction.contextMenuPackage?.let { pkg ->
            organizedApps.favorites.firstOrNull { it.packageName == pkg }
              ?: organizedApps.regularApps.firstOrNull { it.packageName == pkg }
          }
        val contextHdmi =
          interaction.contextMenuHdmiId?.let { id ->
            organizedHdmi.visibleInputs.firstOrNull { it.id == id }
          }
        val renamingHdmi =
          interaction.renamingHdmiId?.let { id ->
            organizedHdmi.visibleInputs.firstOrNull { it.id == id }
              ?: organizedHdmi.hiddenInputs.firstOrNull { it.id == id }
          }
        DrawerUiState(
          isLoading = core.loading,
          hdmiInputs = organizedHdmi.visibleInputs,
          hiddenHdmiInputs = organizedHdmi.hiddenInputs,
          favorites = organizedApps.favorites,
          regularApps = organizedApps.regularApps,
          hiddenApps = organizedApps.hiddenApps,
          hasCustomOrder = core.prefs.customOrder.isNotEmpty(),
          columnCount = core.prefs.columnCount,
          closeWhenLeaving = core.prefs.closeWhenLeaving,
          focusedItemKey = interaction.focusedItemKey,
          movingPackage = interaction.movingPackage,
          contextMenuApp = contextApp,
          contextMenuHdmi = contextHdmi,
          renamingHdmi = renamingHdmi,
          showSettingsDialog = interaction.showSettingsDialog,
          showHiddenDialog = interaction.showHiddenDialog,
          errorMessage = interaction.errorMessage,
          updateStatus = updateStatus,
          updateBannerRelease = updateBannerRelease,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DrawerUiState(),
      )

  init {
    refreshApps()
    viewModelScope.launch {
      val initialPrefs = preferencesStore.preferencesFlow.first()
      if (
        AppUpdateManager.shouldAutoCheckNow(
          lastCheckMillis = initialPrefs.lastUpdateCheckMillis,
          nowMillis = System.currentTimeMillis(),
        )
      ) {
        checkForUpdates(isAutomatic = true)
      }
    }
  }

  fun refreshApps(changedPackage: String? = null) {
    InstalledAppsRepository.invalidatePackage(changedPackage)
    refreshJob?.cancel()
    refreshJob =
      viewModelScope.launch {
        val existingByPackage =
          installedAppsFlow.value
            .filter { it.packageName != changedPackage }
            .associateBy { it.packageName }
        if (installedAppsFlow.value.isEmpty()) {
          isLoadingFlow.value = true
        }
        val hdmiDeferred = async { hdmiRepository.loadHdmiInputs() }
        repository.loadInstalledAppsProgressive().collect { apps ->
          val mergedApps =
            apps.map { app ->
              if (app.bannerImage == null && app.iconImage == null) {
                val previous = existingByPackage[app.packageName]
                if (previous != null && (previous.bannerImage != null || previous.iconImage != null)) {
                  app.copy(
                    bannerImage = previous.bannerImage,
                    iconImage = previous.iconImage,
                    accentColorInt = previous.accentColorInt,
                  )
                } else {
                  app
                }
              } else {
                app
              }
            }
          installedAppsFlow.value = mergedApps
          isLoadingFlow.value = false
        }
        rawHdmiInputsFlow.value = hdmiDeferred.await()
        isLoadingFlow.value = false
      }
  }

  fun onItemFocused(focusKey: String) {
    lastFocusedItemKey = focusKey
  }

  fun resetFocusToTop() {
    lastFocusedItemKey = null
    focusedItemKeyFlow.value = null
    movingPackageFlow.value = null
    contextMenuPackageFlow.value = null
    contextMenuHdmiIdFlow.value = null
    renamingHdmiIdFlow.value = null
    showSettingsDialogFlow.value = false
    showHiddenDialogFlow.value = false
  }

  fun openContextMenu(packageName: String) {
    if (movingPackageFlow.value != null) {
      movingPackageFlow.value = null
    }
    showSettingsDialogFlow.value = false
    contextMenuHdmiIdFlow.value = null
    renamingHdmiIdFlow.value = null
    focusedItemKeyFlow.value = null
    contextMenuPackageFlow.value = packageName
  }

  fun dismissContextMenu() {
    contextMenuPackageFlow.value = null
  }

  fun openHdmiContextMenu(inputId: String) {
    if (movingPackageFlow.value != null) {
      movingPackageFlow.value = null
    }
    showSettingsDialogFlow.value = false
    contextMenuPackageFlow.value = null
    renamingHdmiIdFlow.value = null
    focusedItemKeyFlow.value = null
    contextMenuHdmiIdFlow.value = inputId
  }

  fun dismissHdmiContextMenu() {
    contextMenuHdmiIdFlow.value = null
  }

  fun startRenameHdmi(inputId: String) {
    contextMenuHdmiIdFlow.value = null
    renamingHdmiIdFlow.value = inputId
    focusedItemKeyFlow.value = hdmiFocusKey(inputId)
  }

  fun dismissRenameHdmi() {
    renamingHdmiIdFlow.value = null
  }

  fun saveHdmiName(inputId: String, newName: String) {
    viewModelScope.launch {
      preferencesStore.renameHdmiInput(inputId, newName)
      renamingHdmiIdFlow.value = null
      focusedItemKeyFlow.value = hdmiFocusKey(inputId)
    }
  }

  fun resetHdmiName(inputId: String) {
    viewModelScope.launch {
      preferencesStore.resetHdmiInputName(inputId)
      contextMenuHdmiIdFlow.value = null
      focusedItemKeyFlow.value = hdmiFocusKey(inputId)
    }
  }

  fun hideHdmiInput(inputId: String) {
    val nextKey = nextFocusKeyAfterHidingHdmi(uiState.value, inputId)
    lastFocusedItemKey = nextKey
    focusedItemKeyFlow.value = nextKey
    contextMenuHdmiIdFlow.value = null
    viewModelScope.launch { preferencesStore.hideHdmiInput(inputId) }
  }

  fun unhideHdmiInput(inputId: String) {
    viewModelScope.launch { preferencesStore.unhideHdmiInput(inputId) }
  }

  fun toggleFavorite(packageName: String) {
    viewModelScope.launch {
      preferencesStore.toggleFavorite(packageName)
      contextMenuPackageFlow.value = null
      focusedItemKeyFlow.value = appFocusKey(packageName)
    }
  }

  fun startMoveMode(packageName: String) {
    contextMenuPackageFlow.value = null
    movingPackageFlow.value = packageName
    focusedItemKeyFlow.value = appFocusKey(packageName)
  }

  fun finishMoveMode() {
    movingPackageFlow.value = null
  }

  fun moveActiveTile(delta: Int) {
    val activePkg = movingPackageFlow.value ?: return
    val current = uiState.value
    val basePrefs =
      DrawerPreferences(
        favoritePackages = current.favorites.map { it.packageName }.toSet(),
        customOrder = optimisticCustomOrderFlow.value ?: emptyList(),
      )
    val workingOrganized =
      if (optimisticCustomOrderFlow.value != null) {
        AppOrderingEngine.organize(current.favorites + current.regularApps, basePrefs)
      } else {
        null
      }
    val updatedOrder =
      AppOrderingEngine.moveWithinSection(
        favorites = workingOrganized?.favorites ?: current.favorites,
        regularApps = workingOrganized?.regularApps ?: current.regularApps,
        targetPackage = activePkg,
        delta = delta,
      ) ?: return
    optimisticCustomOrderFlow.value = updatedOrder
    saveOrderJob?.cancel()
    saveOrderJob =
      viewModelScope.launch {
        preferencesStore.saveCustomOrder(updatedOrder)
        if (optimisticCustomOrderFlow.value == updatedOrder) {
          optimisticCustomOrderFlow.value = null
        }
      }
  }

  fun hideApp(packageName: String) {
    val nextKey = nextFocusKeyAfterHidingApp(uiState.value, packageName)
    lastFocusedItemKey = nextKey
    focusedItemKeyFlow.value = nextKey
    contextMenuPackageFlow.value = null
    if (movingPackageFlow.value == packageName) {
      movingPackageFlow.value = null
    }
    viewModelScope.launch { preferencesStore.hidePackage(packageName) }
  }

  fun unhideApp(packageName: String) {
    viewModelScope.launch { preferencesStore.unhidePackage(packageName) }
  }

  fun openSettingsDialog() {
    contextMenuPackageFlow.value = null
    contextMenuHdmiIdFlow.value = null
    renamingHdmiIdFlow.value = null
    showHiddenDialogFlow.value = false
    focusedItemKeyFlow.value = null
    showSettingsDialogFlow.value = true
  }

  fun dismissSettingsDialog() {
    showSettingsDialogFlow.value = false
  }

  fun openHiddenAppsFromSettings() {
    showSettingsDialogFlow.value = false
    showHiddenDialogFlow.value = true
  }

  fun incrementColumns() {
    val current = uiState.value.columnCount
    if (current < DrawerPreferences.MAX_COLUMN_COUNT) {
      viewModelScope.launch { preferencesStore.setColumnCount(current + 1) }
    }
  }

  fun decrementColumns() {
    val current = uiState.value.columnCount
    if (current > DrawerPreferences.MIN_COLUMN_COUNT) {
      viewModelScope.launch { preferencesStore.setColumnCount(current - 1) }
    }
  }

  fun toggleCloseWhenLeaving() {
    viewModelScope.launch { preferencesStore.toggleCloseWhenLeaving() }
  }

  fun releaseMemoryCache() {
    InstalledAppsRepository.clearGraphicsCache()
  }

  fun openHiddenAppsDialog() {
    showSettingsDialogFlow.value = false
    showHiddenDialogFlow.value = true
  }

  fun dismissHiddenAppsDialog() {
    showHiddenDialogFlow.value = false
    showSettingsDialogFlow.value = true
  }

  private fun nextFocusKeyAfterHidingApp(current: DrawerUiState, packageName: String): String {
    val favIndex = current.favorites.indexOfFirst { it.packageName == packageName }
    if (favIndex >= 0) {
      val nextFav =
        current.favorites.getOrNull(favIndex + 1) ?: current.favorites.getOrNull(favIndex - 1)
      return nextFav?.let { appFocusKey(it.packageName) }
        ?: current.regularApps.firstOrNull()?.let { appFocusKey(it.packageName) }
        ?: current.hdmiInputs.lastOrNull()?.let { hdmiFocusKey(it.id) }
        ?: SETTINGS_GEAR_FOCUS_KEY
    }
    val regIndex = current.regularApps.indexOfFirst { it.packageName == packageName }
    if (regIndex >= 0) {
      val nextReg =
        current.regularApps.getOrNull(regIndex + 1) ?: current.regularApps.getOrNull(regIndex - 1)
      return nextReg?.let { appFocusKey(it.packageName) }
        ?: current.favorites.lastOrNull()?.let { appFocusKey(it.packageName) }
        ?: current.hdmiInputs.lastOrNull()?.let { hdmiFocusKey(it.id) }
        ?: SETTINGS_GEAR_FOCUS_KEY
    }
    return SETTINGS_GEAR_FOCUS_KEY
  }

  private fun nextFocusKeyAfterHidingHdmi(current: DrawerUiState, inputId: String): String {
    val hdmiIndex = current.hdmiInputs.indexOfFirst { it.id == inputId }
    if (hdmiIndex >= 0) {
      val nextHdmi =
        current.hdmiInputs.getOrNull(hdmiIndex + 1) ?: current.hdmiInputs.getOrNull(hdmiIndex - 1)
      return nextHdmi?.let { hdmiFocusKey(it.id) }
        ?: current.favorites.firstOrNull()?.let { appFocusKey(it.packageName) }
        ?: current.regularApps.firstOrNull()?.let { appFocusKey(it.packageName) }
        ?: SETTINGS_GEAR_FOCUS_KEY
    }
    return SETTINGS_GEAR_FOCUS_KEY
  }

  fun resetOrder() {
    saveOrderJob?.cancel()
    optimisticCustomOrderFlow.value = null
    viewModelScope.launch {
      movingPackageFlow.value = null
      preferencesStore.resetCustomOrder()
    }
  }

  fun checkForUpdatesManually() {
    checkForUpdates(isAutomatic = false)
  }

  private fun checkForUpdates(isAutomatic: Boolean) {
    if (updateStatusFlow.value is AppUpdateStatus.Checking) {
      return
    }
    viewModelScope.launch {
      if (!isAutomatic) {
        updateStatusFlow.value = AppUpdateStatus.Checking
      }
      val result = updateManager.checkAndRecordIfSuccessful(
        currentBuild = BuildConfig.VERSION_CODE,
        nowMillis = System.currentTimeMillis(),
      ) { savedAtMillis ->
        preferencesStore.setLastUpdateCheckMillis(savedAtMillis)
      }
      when (result) {
        is UpdateCheckResult.UpdateAvailable -> {
          dismissedBannerBuildFlow.value = null
          updateStatusFlow.value = AppUpdateStatus.UpdateAvailable(result.release)
        }
        is UpdateCheckResult.UpToDate -> {
          if (!isAutomatic) {
            updateStatusFlow.value = AppUpdateStatus.UpToDate(result.currentBuild)
          }
        }
        UpdateCheckResult.NoReleaseYet -> {
          if (!isAutomatic) {
            updateStatusFlow.value = AppUpdateStatus.NoReleaseYet
          }
        }
        is UpdateCheckResult.Error -> {
          if (!isAutomatic) {
            updateStatusFlow.value = AppUpdateStatus.Error(result.message)
          }
        }
      }
    }
  }

  fun dismissUpdateBanner(buildNumber: Int) {
    dismissedBannerBuildFlow.value = buildNumber
  }

  fun openUpdateRelease(release: AppReleaseInfo) {
    val app = getApplication<Application>()
    val opened = AppUpdateManager.openReleaseInBrowser(app, release)
    if (!opened) {
      updateStatusFlow.value =
        AppUpdateStatus.Error(app.getString(R.string.settings_updates_browser_failed))
    }
  }

  fun showError(message: String) {
    errorMessageFlow.value = message
  }

  fun clearError() {
    errorMessageFlow.value = null
  }

  companion object {
    const val SETTINGS_GEAR_FOCUS_KEY = "settings_gear"
    const val UPDATE_BANNER_LATER_FOCUS_KEY = "update_banner_later"
    const val UPDATE_BANNER_ACTION_FOCUS_KEY = "update_banner_action"

    fun appFocusKey(packageName: String): String = "app:$packageName"
    fun hdmiFocusKey(inputId: String): String = "hdmi:$inputId"
  }
}
