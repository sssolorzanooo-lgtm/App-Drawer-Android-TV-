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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppEntry
import com.example.ui.theme.CharcoalEdgeDivider
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ContextMenuDialog(
  app: AppEntry,
  onToggleFavorite: () -> Unit,
  onMove: () -> Unit,
  onHide: () -> Unit,
  onAppInfo: () -> Unit,
  onUninstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val firstActionFocus = remember { FocusRequester() }
  var sawFreshOkPress by remember(app.packageName) { mutableStateOf(false) }

  LaunchedEffect(app.packageName) {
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
          .testTag("app_context_menu"),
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
          when {
            app.iconImage != null -> {
              Image(
                bitmap = app.iconImage,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)),
              )
            }
            app.bannerImage != null -> {
              Image(
                bitmap = app.bannerImage,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            else -> {
              Icon(
                imageVector = DrawerIcons.Apps,
                contentDescription = app.label,
                tint = TextPrimary,
              )
            }
          }
        }

        Text(
          text = app.label,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = CharcoalSubtleBorder)
      Spacer(modifier = Modifier.height(2.dp))

      ContextActionRow(
        label =
          if (app.isFavorite) {
            stringResource(R.string.action_unpin_favorite)
          } else {
            stringResource(R.string.action_pin_favorite)
          },
        icon = if (app.isFavorite) Icons.Rounded.Star else DrawerIcons.StarBorder,
        iconTint = if (app.isFavorite) FavoriteGold else TextPrimary,
        onClick = onToggleFavorite,
        modifier = Modifier.focusRequester(firstActionFocus).testTag("context_action_favorite"),
      )

      ContextActionRow(
        label = stringResource(R.string.action_move),
        icon = DrawerIcons.OpenWith,
        onClick = onMove,
        modifier = Modifier.testTag("context_action_move"),
      )

      ContextActionRow(
        label = stringResource(R.string.action_hide),
        icon = DrawerIcons.VisibilityOff,
        onClick = onHide,
        modifier = Modifier.testTag("context_action_hide"),
      )

      ContextActionRow(
        label = stringResource(R.string.action_app_info),
        icon = Icons.Rounded.Info,
        onClick = onAppInfo,
        modifier = Modifier.testTag("context_action_info"),
      )

      ContextActionRow(
        label = stringResource(R.string.action_uninstall),
        icon = DrawerIcons.DeleteOutline,
        iconTint = CrimsonAccent,
        onClick = onUninstall,
        modifier = Modifier.testTag("context_action_uninstall"),
      )
    }
  }
}

@Composable
private fun ContextActionRow(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  iconTint: Color = TextPrimary,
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
      tint = if (isFocused) CharcoalPanel else iconTint,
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
