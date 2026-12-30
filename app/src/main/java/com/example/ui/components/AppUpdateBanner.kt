package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DrawerIcons
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.updates.AppReleaseInfo

/**
 * Compact TV-friendly banner shown when a newer App Drawer GitHub Release build is available,
 * offering explicit user action ("Open release") or deferral ("Later") with full D-pad focus.
 */
@Composable
fun AppUpdateBanner(
  release: AppReleaseInfo,
  onOpenRelease: () -> Unit,
  onLater: () -> Unit,
  modifier: Modifier = Modifier,
  laterFocusRequester: FocusRequester? = null,
  updateFocusRequester: FocusRequester? = null,
  onLaterFocusStateChanged: (Boolean) -> Unit = {},
  onUpdateFocusStateChanged: (Boolean) -> Unit = {},
  onLaterFocused: () -> Unit = {},
  onUpdateFocused: () -> Unit = {},
) {
  Surface(
    color = CharcoalElevated,
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, FavoriteGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
      .testTag("app_update_banner"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
      Icon(
        imageVector = DrawerIcons.SystemUpdate,
        contentDescription = null,
        tint = FavoriteGold,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = stringResource(R.string.update_banner_title, release.buildNumber),
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      BannerActionButton(
        label = stringResource(R.string.settings_updates_later),
        isPrimary = false,
        onClick = onLater,
        focusRequester = laterFocusRequester,
        onFocusStateChanged = onLaterFocusStateChanged,
        onFocused = onLaterFocused,
        modifier = Modifier.testTag("update_banner_later_button"),
      )

      BannerActionButton(
        label = stringResource(R.string.settings_updates_open_release),
        isPrimary = true,
        onClick = onOpenRelease,
        focusRequester = updateFocusRequester,
        onFocusStateChanged = onUpdateFocusStateChanged,
        onFocused = onUpdateFocused,
        modifier = Modifier.testTag("update_banner_update_button"),
      )
    }
  }
}

@Composable
private fun BannerActionButton(
  label: String,
  isPrimary: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  focusRequester: FocusRequester? = null,
  onFocusStateChanged: (Boolean) -> Unit = {},
  onFocused: () -> Unit = {},
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)
  val backgroundColor = when {
    isFocused -> FocusWhite
    isPrimary -> FavoriteGold
    else -> CharcoalPanel
  }
  val contentColor = when {
    isFocused -> CharcoalPanel
    isPrimary -> CharcoalPanel
    else -> TextSecondary
  }
  val borderColor = when {
    isFocused -> FocusWhite
    isPrimary -> FavoriteGold
    else -> CharcoalSubtleBorder
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(shape)
      .background(backgroundColor)
      .border(width = if (isFocused) 2.dp else 1.dp, color = borderColor, shape = shape)
      .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
      .onFocusChanged { state ->
        isFocused = state.isFocused
        onFocusStateChanged(state.isFocused)
        if (state.isFocused) {
          onFocused()
        }
      }
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = contentColor,
      fontWeight = if (isPrimary || isFocused) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}
