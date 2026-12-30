package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.AppEntry
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.MoveHighlight
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTileCard(
  app: AppEntry,
  columns: Int,
  isMoving: Boolean,
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onMoveDelta: (Int) -> Unit,
  onFinishMove: () -> Unit,
  modifier: Modifier = Modifier,
  onFocusStateChanged: (Boolean) -> Unit = {},
) {
  var isFocused by remember { mutableStateOf(false) }
  val interactionSource = remember { MutableInteractionSource() }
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
      targetValue =
        when {
          isMoving -> 1.16f
          isFocused -> 1.14f
          else -> 1.0f
        },
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "tileScale",
    )

  val shape = RoundedCornerShape(8.dp)
  val borderColor = if (isMoving) MoveHighlight else CharcoalSubtleBorder
  val borderWidth = if (isMoving) 2.5.dp else 1.dp

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .zIndex(if (isMoving || isFocused) 2f else 0f)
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

          if (isMoving) {
            when (keyEvent.key) {
              Key.DirectionLeft -> {
                if (keyEvent.type == KeyEventType.KeyDown) onMoveDelta(-1)
                true
              }
              Key.DirectionRight -> {
                if (keyEvent.type == KeyEventType.KeyDown) onMoveDelta(1)
                true
              }
              Key.DirectionUp -> {
                if (keyEvent.type == KeyEventType.KeyDown) onMoveDelta(-columns)
                true
              }
              Key.DirectionDown -> {
                if (keyEvent.type == KeyEventType.KeyDown) onMoveDelta(columns)
                true
              }
              Key.Enter,
              Key.DirectionCenter,
              Key.NumPadEnter,
              Key.Back,
              Key.Escape -> {
                if (keyEvent.type == KeyEventType.KeyDown) onFinishMove()
                true
              }
              else -> false
            }
          } else {
            when {
              keyEvent.key == Key.Menu && keyEvent.type == KeyEventType.KeyDown -> {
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
        }
        .combinedClickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = {
            if (isMoving) {
              onFinishMove()
            } else {
              onClick()
            }
          },
          onLongClick = { onLongClick() },
        )
        .testTag("app_tile_${app.packageName}"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier =
        Modifier.fillMaxWidth().graphicsLayer {
          scaleX = scale
          scaleY = scale
        },
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .shadow(
              elevation =
                when {
                  isMoving -> 20.dp
                  isFocused -> 18.dp
                  else -> 2.dp
                },
              shape = shape,
              clip = false,
            )
            .clip(shape)
            .background(CharcoalElevated)
            .border(width = borderWidth, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
      ) {
        if (app.bannerImage != null) {
          Image(
            bitmap = app.bannerImage,
            contentDescription = app.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          SideloadedBannerFallback(app = app)
        }

        if (isMoving) {
          MoveModeOverlay()
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 4.dp),
      ) {
        Text(
          text = if (isFocused || isMoving || app.bannerImage == null) app.label else "",
          style =
            MaterialTheme.typography.bodySmall.copy(
              fontWeight = if (isFocused || isMoving) FontWeight.SemiBold else FontWeight.Normal,
              lineHeight = 16.sp,
            ),
          color = if (isFocused || isMoving) TextPrimary else TextPrimary.copy(alpha = 0.72f),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun SideloadedBannerFallback(app: AppEntry) {
  val baseColor = Color(app.accentColorInt)
  val darkerColor =
    Color(
      red = (baseColor.red * 0.62f).coerceIn(0f, 1f),
      green = (baseColor.green * 0.62f).coerceIn(0f, 1f),
      blue = (baseColor.blue * 0.62f).coerceIn(0f, 1f),
      alpha = 1f,
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(colors = listOf(baseColor, darkerColor, CharcoalElevated))
        )
        .padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      if (app.iconImage != null) {
        Image(
          bitmap = app.iconImage,
          contentDescription = app.label,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(32.dp).clip(RoundedCornerShape(7.dp)),
        )
      } else {
        Box(
          modifier =
            Modifier.size(32.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x33FFFFFF)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DrawerIcons.Apps,
            contentDescription = app.label,
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Text(
        text = app.label,
        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
        color = TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun MoveModeOverlay() {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0x55000000)).padding(4.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.KeyboardArrowUp,
      contentDescription = null,
      tint = FocusWhite,
      modifier = Modifier.align(Alignment.TopCenter).size(18.dp),
    )
    Icon(
      imageVector = Icons.Rounded.KeyboardArrowDown,
      contentDescription = null,
      tint = FocusWhite,
      modifier = Modifier.align(Alignment.BottomCenter).size(18.dp),
    )
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
      contentDescription = null,
      tint = FocusWhite,
      modifier = Modifier.align(Alignment.CenterStart).size(18.dp),
    )
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = FocusWhite,
      modifier = Modifier.align(Alignment.CenterEnd).size(18.dp),
    )
  }
}
