package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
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

private val HDMI_PRESETS =
  listOf("PS5", "Xbox", "Switch", "Apple TV", "PC", "Soundbar", "Cable", "Blu-ray")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HdmiRenameDialog(
  input: HdmiInputEntry,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var nameText by remember(input.id) { mutableStateOf(input.displayLabel) }
  val fieldFocusRequester = remember { FocusRequester() }
  val saveFocusRequester = remember { FocusRequester() }

  LaunchedEffect(input.id) {
    runCatching { fieldFocusRequester.requestFocus() }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xA6000000))
        .pointerInput(Unit) { detectTapGestures { onDismiss() } }
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(min = 320.dp, max = 460.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(CharcoalElevated)
          .border(1.dp, CharcoalEdgeDivider, RoundedCornerShape(16.dp))
          .pointerInput(Unit) { detectTapGestures {} }
          .padding(20.dp)
          .testTag("hdmi_rename_dialog"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = DrawerIcons.SettingsInputHdmi,
          contentDescription = null,
          tint = CrimsonAccent,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = stringResource(R.string.hdmi_rename_title, input.defaultLabel),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
      }

      OutlinedTextField(
        value = nameText,
        onValueChange = { updated ->
          if (updated.length <= 24) {
            nameText = updated
          }
        },
        label = { Text(text = stringResource(R.string.hdmi_rename_label)) },
        placeholder = { Text(text = stringResource(R.string.hdmi_rename_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSave(nameText) }),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = CharcoalPanel,
            unfocusedContainerColor = CharcoalPanel,
            focusedBorderColor = FocusWhite,
            unfocusedBorderColor = CharcoalSubtleBorder,
            focusedLabelColor = FocusWhite,
            unfocusedLabelColor = TextSecondary,
            cursorColor = CrimsonAccent,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .focusRequester(fieldFocusRequester)
            .testTag("hdmi_rename_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.hdmi_presets_label),
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          HDMI_PRESETS.forEach { preset ->
            PresetChip(
              label = preset,
              isSelected = nameText.equals(preset, ignoreCase = true),
              onClick = {
                nameText = preset
                runCatching { saveFocusRequester.requestFocus() }
              },
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        modifier = Modifier.fillMaxWidth(),
      ) {
        DialogButton(
          label = stringResource(R.string.hdmi_cancel_label),
          isPrimary = false,
          onClick = onDismiss,
          modifier = Modifier.testTag("hdmi_rename_cancel"),
        )
        DialogButton(
          label = stringResource(R.string.hdmi_save_label),
          isPrimary = true,
          onClick = { onSave(nameText) },
          modifier = Modifier.focusRequester(saveFocusRequester).testTag("hdmi_rename_save"),
        )
      }
    }
  }
}

@Composable
private fun PresetChip(
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(8.dp)
  val bgColor =
    when {
      isFocused -> FocusWhite
      isSelected -> Color(0x33E53935)
      else -> CharcoalPanel
    }
  val borderColor =
    when {
      isFocused -> FocusWhite
      isSelected -> CrimsonAccent
      else -> CharcoalSubtleBorder
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.heightIn(min = 48.dp)
        .clip(shape)
        .background(bgColor)
        .border(1.dp, borderColor, shape)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("hdmi_preset_$label"),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (isFocused) CharcoalPanel else TextPrimary,
    )
  }
}

@Composable
private fun DialogButton(
  label: String,
  isPrimary: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)
  val bgColor =
    when {
      isFocused -> FocusWhite
      isPrimary -> CrimsonAccent
      else -> CharcoalPanel
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bgColor)
        .border(
          width = 1.dp,
          color = if (isFocused) FocusWhite else CharcoalSubtleBorder,
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (isFocused) CharcoalPanel else TextPrimary,
    )
  }
}
