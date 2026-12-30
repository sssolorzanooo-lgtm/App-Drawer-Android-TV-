package com.example.data

data class HdmiInputEntry(
  val id: String,
  val defaultLabel: String,
  val customLabel: String? = null,
  val portNumber: Int,
  val tvInputId: String? = null,
  val isHardwareDetected: Boolean = false,
  val isConnected: Boolean = true,
) {
  val displayLabel: String
    get() = customLabel?.takeIf { it.isNotBlank() } ?: defaultLabel

  val isRenamed: Boolean
    get() = !customLabel.isNullOrBlank() && customLabel != defaultLabel
}

data class OrganizedHdmiInputs(
  val visibleInputs: List<HdmiInputEntry> = emptyList(),
  val hiddenInputs: List<HdmiInputEntry> = emptyList(),
)

object HdmiInputOrganizer {
  fun organize(
    rawInputs: List<HdmiInputEntry>,
    prefs: DrawerPreferences,
  ): OrganizedHdmiInputs {
    val enriched =
      rawInputs
        .map { entry ->
          val custom = prefs.hdmiCustomNames[entry.id]?.trim()?.takeIf { it.isNotEmpty() }
          entry.copy(customLabel = custom)
        }
        .sortedWith(compareBy<HdmiInputEntry> { it.portNumber }.thenBy { it.defaultLabel.lowercase() })

    val visible = enriched.filterNot { it.id in prefs.hiddenHdmiInputs }
    val hidden = enriched.filter { it.id in prefs.hiddenHdmiInputs }
    return OrganizedHdmiInputs(visibleInputs = visible, hiddenInputs = hidden)
  }
}
