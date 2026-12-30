package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppEntry
import com.example.data.HdmiInputEntry
import com.example.ui.theme.CharcoalEdgeDivider
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun HiddenAppsDialog(
  hiddenApps: List<AppEntry>,
  hiddenHdmiInputs: List<HdmiInputEntry>,
  onUnhideApp: (String) -> Unit,
  onUnhideHdmi: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val closeFocusRequester = remember { FocusRequester() }
  val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
  var sawFreshOkPress by remember { mutableStateOf(false) }
  var lastFocusedKey by remember { mutableStateOf<String?>(null) }
  var pendingFocusKey by remember { mutableStateOf<String?>(null) }
  var pendingFocusClose by remember { mutableStateOf(false) }
  var didInitialFocus by remember { mutableStateOf(false) }

  val visibleKeys =
    remember(hiddenHdmiInputs, hiddenApps) {
      hiddenHdmiInputs.map { "hdmi:${it.id}" } + hiddenApps.map { "app:${it.packageName}" }
    }

  fun requesterFor(key: String): FocusRequester {
    return rowFocusRequesters.getOrPut(key) { FocusRequester() }
  }

  fun nextFocusAfterRemoving(key: String): String? {
    val index = visibleKeys.indexOf(key)
    if (index < 0) return visibleKeys.firstOrNull()
    return visibleKeys.getOrNull(index + 1) ?: visibleKeys.getOrNull(index - 1)
  }

  // Initial focus lands on the first hidden item when available so users can unhide immediately.
  LaunchedEffect(Unit) {
    val initialKey = visibleKeys.firstOrNull()
    if (initialKey != null) {
      val focused = runCatching { requesterFor(initialKey).requestFocus() }.isSuccess
      if (!focused) {
        delay(32)
        if (runCatching { requesterFor(initialKey).requestFocus() }.isFailure) {
          runCatching { closeFocusRequester.requestFocus() }
        }
      }
    } else {
      runCatching { closeFocusRequester.requestFocus() }
    }
    didInitialFocus = true
  }

  // Keep focus anchored inside the dialog whenever an item is unhidden and removed from the list.
  LaunchedEffect(visibleKeys, pendingFocusKey, pendingFocusClose, didInitialFocus) {
    if (!didInitialFocus) return@LaunchedEffect
    rowFocusRequesters.keys.retainAll(visibleKeys.toSet())

    val desiredKey = pendingFocusKey
    when {
      desiredKey != null && desiredKey in visibleKeys -> {
        val targetRequester = requesterFor(desiredKey)
        if (runCatching { targetRequester.requestFocus() }.isFailure) {
          delay(32)
          if (runCatching { targetRequester.requestFocus() }.isFailure) {
            runCatching { closeFocusRequester.requestFocus() }
          }
        }
        pendingFocusKey = null
        pendingFocusClose = false
      }
      pendingFocusClose || visibleKeys.isEmpty() -> {
        delay(16)
        runCatching { closeFocusRequester.requestFocus() }
        pendingFocusKey = null
        pendingFocusClose = false
      }
      desiredKey != null && desiredKey !in visibleKeys -> {
        val fallbackKey = visibleKeys.firstOrNull()
        if (fallbackKey != null) {
          delay(16)
          if (runCatching { requesterFor(fallbackKey).requestFocus() }.isFailure) {
            runCatching { closeFocusRequester.requestFocus() }
          }
        } else {
          runCatching { closeFocusRequester.requestFocus() }
        }
        pendingFocusKey = null
        pendingFocusClose = false
      }
      lastFocusedKey != null && lastFocusedKey !in visibleKeys -> {
        val fallbackKey = visibleKeys.firstOrNull()
        if (fallbackKey != null) {
          delay(16)
          if (runCatching { requesterFor(fallbackKey).requestFocus() }.isFailure) {
            runCatching { closeFocusRequester.requestFocus() }
          }
        } else {
          runCatching { closeFocusRequester.requestFocus() }
        }
      }
    }
  }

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
        Modifier.widthIn(min = 300.dp, max = 440.dp)
          .heightIn(max = 440.dp)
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
          .padding(18.dp)
          .testTag("hidden_apps_dialog"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.hidden_apps_title),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )

        var closeFocused by remember { mutableStateOf(false) }
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (closeFocused) FocusWhite else Color.Transparent)
              .focusRequester(closeFocusRequester)
              .onFocusChanged {
                closeFocused = it.isFocused
                if (it.isFocused) lastFocusedKey = null
              }
              .clickable(onClick = onDismiss)
              .testTag("hidden_apps_close_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close_label),
            tint = if (closeFocused) CharcoalPanel else TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      HorizontalDivider(color = CharcoalSubtleBorder)

      if (hiddenApps.isEmpty() && hiddenHdmiInputs.isEmpty()) {
        Text(
          text = stringResource(R.string.hdmi_hidden_empty_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          modifier = Modifier.padding(vertical = 16.dp),
        )
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (hiddenHdmiInputs.isNotEmpty()) {
            item(key = "header_hidden_hdmi") {
              Text(
                text = stringResource(R.string.hdmi_hidden_section_title),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
            items(hiddenHdmiInputs, key = { "hidden_hdmi_${it.id}" }) { hdmi ->
              val key = "hdmi:${hdmi.id}"
              HiddenHdmiRow(
                input = hdmi,
                focusRequester = requesterFor(key),
                onFocused = { lastFocusedKey = key },
                onUnhide = {
                  val nextKey = nextFocusAfterRemoving(key)
                  pendingFocusKey = nextKey
                  pendingFocusClose = nextKey == null
                  onUnhideHdmi(hdmi.id)
                },
              )
            }
          }

          if (hiddenApps.isNotEmpty()) {
            if (hiddenHdmiInputs.isNotEmpty()) {
              item(key = "header_hidden_apps") {
                Text(
                  text = stringResource(R.string.section_apps),
                  style = MaterialTheme.typography.labelMedium,
                  color = TextSecondary,
                  modifier = Modifier.padding(top = 6.dp),
                )
              }
            }
            items(hiddenApps, key = { it.packageName }) { app ->
              val key = "app:${app.packageName}"
              HiddenAppRow(
                app = app,
                focusRequester = requesterFor(key),
                onFocused = { lastFocusedKey = key },
                onUnhide = {
                  val nextKey = nextFocusAfterRemoving(key)
                  pendingFocusKey = nextKey
                  pendingFocusClose = nextKey == null
                  onUnhideApp(app.packageName)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HiddenHdmiRow(
  input: HdmiInputEntry,
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onUnhide: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else CharcoalPanel)
        .focusRequester(focusRequester)
        .onFocusChanged {
          isFocused = it.isFocused
          if (it.isFocused) onFocused()
        }
        .clickable(onClick = onUnhide)
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .testTag("unhide_hdmi_${input.id}"),
  ) {
    Icon(
      imageVector = DrawerIcons.SettingsInputHdmi,
      contentDescription = stringResource(R.string.hdmi_icon_description, input.displayLabel),
      tint = if (isFocused) CharcoalPanel else CrimsonAccent,
      modifier = Modifier.size(22.dp),
    )

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = input.displayLabel,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isFocused) CharcoalPanel else TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (input.isRenamed) {
        Text(
          text = input.defaultLabel,
          style = MaterialTheme.typography.bodySmall,
          color = if (isFocused) CharcoalPanel.copy(alpha = 0.72f) else TextSecondary,
          maxLines = 1,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = DrawerIcons.Visibility,
        contentDescription = null,
        tint = if (isFocused) CharcoalPanel else TextSecondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(R.string.action_unhide),
        style = MaterialTheme.typography.labelMedium,
        color = if (isFocused) CharcoalPanel else TextSecondary,
      )
    }
  }
}

@Composable
private fun HiddenAppRow(
  app: AppEntry,
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onUnhide: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else CharcoalPanel)
        .focusRequester(focusRequester)
        .onFocusChanged {
          isFocused = it.isFocused
          if (it.isFocused) onFocused()
        }
        .clickable(onClick = onUnhide)
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .testTag("unhide_app_${app.packageName}"),
  ) {
    if (app.iconImage != null) {
      Image(
        bitmap = app.iconImage,
        contentDescription = app.label,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)),
      )
    } else {
      Icon(
        imageVector = DrawerIcons.Apps,
        contentDescription = app.label,
        tint = if (isFocused) CharcoalPanel else TextPrimary,
        modifier = Modifier.size(24.dp),
      )
    }

    Text(
      text = app.label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (isFocused) CharcoalPanel else TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = DrawerIcons.Visibility,
        contentDescription = null,
        tint = if (isFocused) CharcoalPanel else TextSecondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(R.string.action_unhide),
        style = MaterialTheme.typography.labelMedium,
        color = if (isFocused) CharcoalPanel else TextSecondary,
      )
    }
  }
}
