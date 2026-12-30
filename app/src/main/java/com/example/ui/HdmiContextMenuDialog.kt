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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HdmiInputEntry
import com.example.ui.theme.CharcoalEdgeDivider
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HdmiContextMenuDialog(
  input: HdmiInputEntry,
  onRename: () -> Unit,
  onResetName: () -> Unit,
  onHide: () -> Unit,
  onDismiss: () -> Unit,
) {
  val firstActionFocus = remember { FocusRequester() }
  var sawFreshOkPress by remember(input.id) { mutableStateOf(false) }

  LaunchedEffect(input.id) {
    runCatching { firstActionFocus.requestFocus() }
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
        Modifier.widthIn(min = 280.dp, max = 360.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(CharcoalElevated)
          .border(1.dp, CharcoalEdgeDivider, RoundedCornerShape(16.dp))
          .pointerInput(Unit) { detectTapGestures {} }
          .focusGroup()
          .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.DirectionRight) {
              return@onPreviewKeyEvent true
            }
            if ((keyEvent.key == Key.Back || keyEvent.key == Key.Escape) && keyEvent.type == KeyEventType.KeyUp) {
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
          .padding(16.dp)
          .testTag("hdmi_context_menu"),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(CharcoalPanel),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DrawerIcons.SettingsInputHdmi,
            contentDescription = stringResource(R.string.hdmi_icon_description, input.displayLabel),
            tint = CrimsonAccent,
            modifier = Modifier.size(24.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = input.displayLabel,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (input.isRenamed) {
            Text(
              text = input.defaultLabel,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      }

      HorizontalDivider(color = CharcoalSubtleBorder)
      Spacer(modifier = Modifier.height(2.dp))

      HdmiContextActionRow(
        label = stringResource(R.string.hdmi_action_rename),
        icon = Icons.Rounded.Edit,
        onClick = onRename,
        modifier = Modifier.focusRequester(firstActionFocus).testTag("hdmi_context_rename"),
      )

      if (input.isRenamed) {
        HdmiContextActionRow(
          label = stringResource(R.string.hdmi_action_reset_name, input.defaultLabel),
          icon = DrawerIcons.RestartAlt,
          onClick = onResetName,
          modifier = Modifier.testTag("hdmi_context_reset"),
        )
      }

      HdmiContextActionRow(
        label = stringResource(R.string.hdmi_action_hide),
        icon = DrawerIcons.VisibilityOff,
        onClick = onHide,
        modifier = Modifier.testTag("hdmi_context_hide"),
      )
    }
  }
}

@Composable
private fun HdmiContextActionRow(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(shape)
        .background(if (isFocused) FocusWhite else Color.Transparent)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (isFocused) CharcoalPanel else TextPrimary,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (isFocused) CharcoalPanel else TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
