package com.example.data

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HdmiInputRepository(private val context: Context) {

  suspend fun loadHdmiInputs(): List<HdmiInputEntry> =
    withContext(Dispatchers.IO) { detectHardwareHdmiInputs() }

  private fun detectHardwareHdmiInputs(): List<HdmiInputEntry> {
    val manager =
      context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
    val rawList = runCatching { manager.tvInputList }.getOrNull().orEmpty()

    val hdmiInfos =
      rawList.filter { info ->
        info.isPassthroughInput &&
          (info.type == TvInputInfo.TYPE_HDMI ||
            info.loadLabel(context).toString().contains("hdmi", ignoreCase = true) ||
            info.id.contains("hdmi", ignoreCase = true))
      }

    if (hdmiInfos.isEmpty()) return emptyList()

    val channelsSupported =
      Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI)
        .resolveActivity(context.packageManager) != null

    val switchableInfos =
      hdmiInfos.filter { info ->
        channelsSupported ||
          Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(info.id))
            .resolveActivity(context.packageManager) != null
      }

    if (switchableInfos.isEmpty()) return emptyList()

    return switchableInfos
      .mapIndexed { index, info ->
        val systemCustomLabel =
          runCatching { info.loadCustomLabel(context)?.toString()?.trim() }.getOrNull()
        val systemLabel = runCatching { info.loadLabel(context).toString().trim() }.getOrNull()
        val baseLabel =
          systemCustomLabel?.takeIf { it.isNotEmpty() }
            ?: systemLabel?.takeIf { it.isNotEmpty() }
            ?: "HDMI ${index + 1}"
        val parsedPort =
          extractPortNumber(systemLabel)
            ?: extractPortNumber(systemCustomLabel)
            ?: extractPortNumber(info.id)
            ?: (index + 1)
        val inputState = runCatching { manager.getInputState(info.id) }.getOrNull()
        val connected = inputState != TvInputManager.INPUT_STATE_DISCONNECTED

        HdmiInputEntry(
          id = info.id,
          defaultLabel = baseLabel,
          portNumber = parsedPort,
          tvInputId = info.id,
          isHardwareDetected = true,
          isConnected = connected,
        )
      }
      .sortedWith(compareBy<HdmiInputEntry> { it.portNumber }.thenBy { it.defaultLabel.lowercase() })
  }

  private fun extractPortNumber(text: String?): Int? {
    if (text.isNullOrBlank()) return null
    return PORT_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
  }

  companion object {
    private val PORT_REGEX = Regex("""(?:hdmi\s*|port\s*|#|^)(\d+)""", RegexOption.IGNORE_CASE)
  }
}
