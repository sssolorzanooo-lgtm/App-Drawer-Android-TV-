package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DrawerIcons
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CharcoalSubtleBorder
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.FocusWhite
import com.example.ui.theme.MoveHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.updates.AppReleaseInfo
import com.example.updates.AppUpdateStatus

/**
 * TV-friendly App Updates card embedded in SettingsDialog showing current version/build,
 * manual GitHub Releases check, status feedback, and D-pad-focusable action buttons.
 */
@Composable
fun AppUpdatesSettingsCard(
  versionName: String,
  versionCode: Int,
  updateStatus: AppUpdateStatus,
  onCheckForUpdates: () -> Unit,
  onOpenRelease: (AppReleaseInfo) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isBusy = updateStatus is AppUpdateStatus.Checking
  val shape = RoundedCornerShape(12.dp)

  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(CharcoalPanel)
      .border(1.dp, CharcoalSubtleBorder, shape)
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag("settings_app_updates_card"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(CharcoalElevated),
      ) {
        Icon(
          imageVector = DrawerIcons.SystemUpdate,
          contentDescription = null,
          tint = FavoriteGold,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.settings_updates_title),
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TextPrimary,
        )
        Text(
          text = stringResource(R.string.settings_updates_version_format, versionName, versionCode),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          modifier = Modifier.testTag("settings_updates_current_version"),
        )
      }
    }

    when (updateStatus) {
      AppUpdateStatus.Idle -> Unit
      AppUpdateStatus.Checking -> {
        Text(
          text = stringResource(R.string.settings_updates_checking),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          modifier = Modifier.testTag("settings_updates_status_text"),
        )
      }
      is AppUpdateStatus.UpToDate -> {
        Text(
          text = stringResource(R.string.settings_updates_up_to_date, updateStatus.currentBuild),
          style = MaterialTheme.typography.labelSmall,
          color = TextPrimary,
          modifier = Modifier.testTag("settings_updates_status_text"),
        )
      }
      AppUpdateStatus.NoReleaseYet -> {
        Text(
          text = stringResource(R.string.settings_updates_no_release),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          modifier = Modifier.testTag("settings_updates_status_text"),
        )
      }
      is AppUpdateStatus.UpdateAvailable -> {
        Text(
          text = stringResource(R.string.settings_updates_available, updateStatus.release.buildNumber),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = FavoriteGold,
          modifier = Modifier.testTag("settings_updates_status_text"),
        )
        Text(
          text = stringResource(R.string.settings_updates_browser_note),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        TvUpdateActionButton(
          label = stringResource(R.string.settings_updates_open_release),
          isPrimary = true,
          enabled = true,
          onClick = { onOpenRelease(updateStatus.release) },
          modifier = Modifier.testTag("settings_updates_open_release_button"),
        )
      }
      is AppUpdateStatus.Error -> {
        Text(
          text = updateStatus.message,
          style = MaterialTheme.typography.labelSmall,
          color = MoveHighlight,
          modifier = Modifier.testTag("settings_updates_status_text"),
        )
      }
    }

    TvUpdateActionButton(
      label = stringResource(R.string.settings_updates_check_button),
      isPrimary = false,
      enabled = !isBusy,
      onClick = { if (!isBusy) onCheckForUpdates() },
      modifier = Modifier.testTag("check_for_updates_button"),
    )
  }
}

@Composable
private fun TvUpdateActionButton(
  label: String,
  isPrimary: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(10.dp)
  val backgroundColor = when {
    isFocused -> FocusWhite
    isPrimary -> CrimsonAccent
    else -> CharcoalElevated
  }
  val textColor = when {
    isFocused -> CharcoalPanel
    !enabled -> TextSecondary.copy(alpha = 0.55f)
    isPrimary -> FocusWhite
    else -> TextPrimary
  }
  val borderColor = when {
    isFocused -> FocusWhite
    isPrimary -> CrimsonAccent
    else -> CharcoalSubtleBorder
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .clip(shape)
      .background(backgroundColor)
      .border(width = if (isFocused) 2.dp else 1.dp, color = borderColor, shape = shape)
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (isPrimary || isFocused) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = textColor,
      textAlign = TextAlign.Center,
    )
  }
}
