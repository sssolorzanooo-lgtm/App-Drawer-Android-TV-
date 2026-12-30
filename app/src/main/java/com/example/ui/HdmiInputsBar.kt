package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.HdmiInputEntry
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HdmiInputsBar(
  inputs: List<HdmiInputEntry>,
  focusRequesterFor: (String) -> FocusRequester,
  onInputFocused: (String) -> Unit,
  onSelectInput: (HdmiInputEntry) -> Unit,
  onOpenContextMenu: (HdmiInputEntry) -> Unit,
  modifier: Modifier = Modifier,
  onInputFocusStateChanged: (String, Boolean) -> Unit = { _, _ -> },
) {
  if (inputs.isEmpty()) return

  Column(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.fillMaxWidth().testTag("hdmi_inputs_bar"),
  ) {
    Text(
      text = stringResource(R.string.section_hdmi_inputs),
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
    )

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
      modifier = Modifier.fillMaxWidth().testTag("hdmi_inputs_row"),
    ) {
      items(items = inputs, key = { it.id }) { input ->
        HdmiInputPill(
          input = input,
          focusRequester = focusRequesterFor(input.id),
          onFocused = { onInputFocused(input.id) },
          onFocusStateChanged = { focused -> onInputFocusStateChanged(input.id, focused) },
          onClick = { onSelectInput(input) },
          onLongClick = { onOpenContextMenu(input) },
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HdmiInputPill(
  input: HdmiInputEntry,
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onFocusStateChanged: (Boolean) -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  var okHoldJob by remember { mutableStateOf<Job?>(null) }
  var okPressedDown by remember { mutableStateOf(false) }
  var okLongPressTriggered by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose {
      okHoldJob?.cancel()
      okHoldJob = null
    }
  }

  val scale by
    animateFloatAsState(
      targetValue = if (isFocused) 1.08f else 1.0f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "hdmiPillScale",
    )

  val shape = RoundedCornerShape(10.dp)
  val borderColor = if (isFocused) FocusWhite else CharcoalSubtleBorder
  val borderWidth = if (isFocused) 2.dp else 1.dp
  val containerColor = if (isFocused) FocusWhite else CharcoalElevated

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      Modifier.zIndex(if (isFocused) 2f else 0f)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .heightIn(min = 48.dp)
        .widthIn(min = 112.dp, max = 188.dp)
        .shadow(
          elevation = if (isFocused) 8.dp else 1.dp,
          shape = shape,
          clip = false,
        )
        .clip(shape)
        .background(containerColor)
        .border(width = borderWidth, color = borderColor, shape = shape)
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
            keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Menu -> {
              onLongClick()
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
                      onLongClick()
                    }
                  }
              } else if (keyEvent.nativeKeyEvent.isLongPress && !okLongPressTriggered) {
                okLongPressTriggered = true
                okHoldJob?.cancel()
                okHoldJob = null
                onLongClick()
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
                onClick()
              }
              true
            }
            else -> false
          }
        }
        .combinedClickable(
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .testTag("hdmi_tile_${input.id}"),
  ) {
    Box(
      modifier =
        Modifier.size(28.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(
            if (isFocused) CrimsonAccent else Color(0x28E53935),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DrawerIcons.SettingsInputHdmi,
        contentDescription = stringResource(R.string.hdmi_icon_description, input.displayLabel),
        tint = if (isFocused) FocusWhite else CrimsonAccent,
        modifier = Modifier.size(17.dp),
      )
    }

    Column(modifier = Modifier.weight(1f, fill = false)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = input.displayLabel,
          style = MaterialTheme.typography.titleSmall,
          color = if (isFocused) CharcoalPanel else TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (input.isHardwareDetected && input.isConnected) {
          Spacer(modifier = Modifier.width(1.dp))
          Box(
            modifier =
              Modifier.size(6.dp)
                .clip(CircleShape)
                .background(Color(0xFF4CAF50)),
          )
        }
      }

      if (input.isRenamed) {
        Text(
          text = stringResource(R.string.hdmi_port_subtitle_format, input.defaultLabel),
          style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
          color = if (isFocused) CharcoalPanel.copy(alpha = 0.72f) else TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
