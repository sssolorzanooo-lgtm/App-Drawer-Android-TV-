package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.DrawerPreferences
import com.example.ui.components.AppUpdatesSettingsCard
import com.example.ui.theme.CharcoalEdgeDivider
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.updates.AppReleaseInfo
import com.example.updates.AppUpdateStatus

@Composable
fun SettingsDialog(
  columnCount: Int,
  closeWhenLeaving: Boolean,
  totalHiddenCount: Int,
  hasCustomOrder: Boolean,
  onIncrementColumns: () -> Unit,
  onDecrementColumns: () -> Unit,
  onToggleCloseWhenLeaving: () -> Unit,
  onOpenHiddenApps: () -> Unit,
  onResetOrder: () -> Unit,
  onDismiss: () -> Unit,
  initialFocusOnHiddenApps: Boolean = false,
  updateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
  onCheckForUpdates: () -> Unit = {},
  onOpenUpdateRelease: (AppReleaseInfo) -> Unit = {},
) {
  val columnsFocus = remember { FocusRequester() }
  val hiddenAppsFocus = remember { FocusRequester() }
  var sawFreshOkPress by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    val target = if (initialFocusOnHiddenApps) hiddenAppsFocus else columnsFocus
    runCatching { target.requestFocus() }
  }

  val canDecrease = columnCount > DrawerPreferences.MIN_COLUMN_COUNT
  val canIncrease = columnCount < DrawerPreferences.MAX_COLUMN_COUNT
  val isFullScreenActive = columnCount > DrawerPreferences.SIDE_DRAWER_MAX_COLUMNS

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0x99000000))
        .pointerInput(Unit) { detectTapGestures { onDismiss() } }
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(min = 320.dp, max = 440.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(CharcoalElevated)
          .border(1.dp, CharcoalEdgeDivider, RoundedCornerShape(16.dp))
          .pointerInput(Unit) { detectTapGestures {} }
          .focusGroup()
          .onPreviewKeyEvent { keyEvent ->
            if (
              (keyEvent.key == Key.Back || keyEvent.key == Key.Escape) &&
                keyEvent.type == KeyEventType.KeyUp
            ) {
              onDismiss()
              return@onPreviewKeyEvent true
            }
            val isOkKey =
              keyEvent.key == Key.DirectionCenter ||
                keyEvent.key == Key.Enter ||
                keyEvent.key == Key.NumPadEnter
            if (!isOkKey) return@onPreviewKeyEvent false

            when (keyEvent.type) {
              KeyEventType.KeyDown -> {
                if (!sawFreshOkPress) {
                  if (keyEvent.nativeKeyEvent.repeatCount == 0 && !keyEvent.nativeKeyEvent.isLongPress) {
                    sawFreshOkPress = true
                    false
                  } else {
                    true
                  }
                } else {
                  false
                }
              }
              KeyEventType.KeyUp -> {
                if (!sawFreshOkPress) {
                  true
                } else {
                  sawFreshOkPress = false
                  false
                }
              }
              else -> false
            }
          }
          .verticalScroll(rememberScrollState())
          .padding(18.dp)
          .testTag("settings_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = null,
          tint = TextPrimary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = CharcoalSubtleBorder)

      // Columns stepper section
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalPanel)
            .border(1.dp, CharcoalSubtleBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Icon(
          imageVector = DrawerIcons.ViewColumn,
          contentDescription = null,
          tint = TextPrimary,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.settings_columns_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
          )
          Text(
            text =
              if (isFullScreenActive) {
                stringResource(R.string.settings_columns_fullscreen_note)
              } else {
                stringResource(R.string.settings_columns_side_note)
              },
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StepperIconButton(
            icon = DrawerIcons.Remove,
            contentDescription = stringResource(R.string.settings_decrease_columns),
            enabled = canDecrease,
            onClick = { if (canDecrease) onDecrementColumns() },
            modifier = Modifier.focusRequester(columnsFocus).testTag("settings_columns_decrease"),
          )
          Text(
            text = columnCount.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 26.dp).testTag("settings_columns_value"),
          )
          StepperIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.settings_increase_columns),
            enabled = canIncrease,
            onClick = { if (canIncrease) onIncrementColumns() },
            modifier = Modifier.testTag("settings_columns_increase"),
          )
        }
      }

      SettingsToggleRow(
        title = stringResource(R.string.settings_close_when_leaving_title),
        subtitle =
          if (closeWhenLeaving) {
            stringResource(R.string.settings_close_when_leaving_on)
          } else {
            stringResource(R.string.settings_close_when_leaving_off)
          },
        icon = DrawerIcons.PowerSettingsNew,
        checked = closeWhenLeaving,
        onClick = onToggleCloseWhenLeaving,
        modifier = Modifier.testTag("settings_close_when_leaving_row"),
      )

      SettingsActionRow(
        title = stringResource(R.string.settings_hidden_apps_title),
        subtitle =
          if (totalHiddenCount > 0) {
            stringResource(R.string.settings_hidden_items_subtitle, totalHiddenCount)
          } else {
            stringResource(R.string.settings_hidden_none_subtitle)
          },
        icon = DrawerIcons.VisibilityOff,
        enabled = true,
        onClick = onOpenHiddenApps,
        modifier = Modifier.focusRequester(hiddenAppsFocus).testTag("settings_hidden_apps_row"),
      )

      SettingsActionRow(
        title = stringResource(R.string.settings_reset_order_title),
        subtitle =
          if (hasCustomOrder) {
            stringResource(R.string.settings_reset_order_ready)
          } else {
            stringResource(R.string.settings_reset_order_done)
          },
        icon = DrawerIcons.RestartAlt,
        enabled = hasCustomOrder,
        onClick = { if (hasCustomOrder) onResetOrder() },
        modifier = Modifier.testTag("settings_reset_order_row"),
      )

      AppUpdatesSettingsCard(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        updateStatus = updateStatus,
        onCheckForUpdates = onCheckForUpdates,
        onOpenRelease = onOpenUpdateRelease,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.settings_open_android_hint),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          modifier = Modifier.weight(1f),
        )

        var closeFocused by remember { mutableStateOf(false) }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier =
            Modifier.heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (closeFocused) FocusWhite else CrimsonAccent)
              .onFocusChanged { closeFocused = it.isFocused }
              .clickable(onClick = onDismiss)
              .padding(horizontal = 16.dp)
              .testTag("settings_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = if (closeFocused) CharcoalPanel else FocusWhite,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.close_label),
            style = MaterialTheme.typography.labelMedium,
            color = if (closeFocused) CharcoalPanel else FocusWhite,
          )
        }
      }
    }
  }
}

@Composable
private fun StepperIconButton(
  icon: ImageVector,
  contentDescription: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)
  val tint =
    when {
      isFocused -> CharcoalPanel
      enabled -> TextPrimary
      else -> TextSecondary.copy(alpha = 0.4f)
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(48.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else CharcoalElevated)
        .border(
          width = 1.dp,
          color = if (isFocused) FocusWhite else CharcoalSubtleBorder,
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun SettingsActionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(12.dp)
  val titleColor =
    when {
      isFocused -> CharcoalPanel
      enabled -> TextPrimary
      else -> TextSecondary.copy(alpha = 0.55f)
    }
  val subtitleColor =
    when {
      isFocused -> CharcoalPanel.copy(alpha = 0.78f)
      enabled -> TextSecondary
      else -> TextSecondary.copy(alpha = 0.45f)
    }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else CharcoalPanel)
        .border(
          width = 1.dp,
          color = if (isFocused) FocusWhite else CharcoalSubtleBorder,
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = titleColor,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = titleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = subtitleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  checked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(12.dp)
  val titleColor = if (isFocused) CharcoalPanel else TextPrimary
  val subtitleColor = if (isFocused) CharcoalPanel.copy(alpha = 0.78f) else TextSecondary
  val pillBackground =
    when {
      isFocused && checked -> CrimsonAccent
      isFocused -> CharcoalElevated
      checked -> CrimsonAccent
      else -> CharcoalElevated
    }
  val pillTextColor = FocusWhite

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else CharcoalPanel)
        .border(
          width = 1.dp,
          color = if (isFocused) FocusWhite else CharcoalSubtleBorder,
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = titleColor,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = titleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = subtitleColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.clip(RoundedCornerShape(8.dp))
          .background(pillBackground)
          .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Text(
        text =
          if (checked) {
            stringResource(R.string.settings_state_on)
          } else {
            stringResource(R.string.settings_state_off)
          },
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = pillTextColor,
        modifier = Modifier.testTag("settings_close_when_leaving_state"),
      )
    }
  }
}
