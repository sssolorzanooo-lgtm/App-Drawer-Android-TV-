package com.example

import com.example.data.DrawerPreferences
import com.example.data.HdmiInputEntry
import com.example.data.HdmiInputOrganizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HdmiInputOrganizerTest {

  private fun sampleHardwareInputs(): List<HdmiInputEntry> =
    listOf(
      HdmiInputEntry(id = "hw_2", defaultLabel = "HDMI 2", portNumber = 2, tvInputId = "hw_2", isHardwareDetected = true),
      HdmiInputEntry(id = "hw_1", defaultLabel = "HDMI 1", portNumber = 1, tvInputId = "hw_1", isHardwareDetected = true),
      HdmiInputEntry(id = "hw_3", defaultLabel = "HDMI 3", portNumber = 3, tvInputId = "hw_3", isHardwareDetected = true),
      HdmiInputEntry(id = "hw_4", defaultLabel = "HDMI 4", portNumber = 4, tvInputId = "hw_4", isHardwareDetected = true),
    )

  @Test
  fun organize_returnsEmptyWhenNoHardwareInputsDetected() {
    val organized = HdmiInputOrganizer.organize(emptyList(), DrawerPreferences())
    assertTrue(organized.visibleInputs.isEmpty())
    assertTrue(organized.hiddenInputs.isEmpty())
  }

  @Test
  fun organize_appliesCustomNamesAndSortsByPort() {
    val prefs =
      DrawerPreferences(
        hdmiCustomNames = mapOf("hw_1" to "  PS5  ", "hw_2" to "   "),
      )

    val organized = HdmiInputOrganizer.organize(sampleHardwareInputs(), prefs)

    assertEquals(4, organized.visibleInputs.size)
    val first = organized.visibleInputs[0]
    val second = organized.visibleInputs[1]

    assertEquals("PS5", first.displayLabel)
    assertEquals("HDMI 1", first.defaultLabel)
    assertTrue(first.isRenamed)

    assertEquals("HDMI 2", second.displayLabel)
    assertFalse(second.isRenamed)
  }

  @Test
  fun organize_filtersHiddenHdmiInputsSeparately() {
    val prefs =
      DrawerPreferences(
        hdmiCustomNames = mapOf("hw_3" to "Switch"),
        hiddenHdmiInputs = setOf("hw_3", "hw_4"),
      )

    val organized = HdmiInputOrganizer.organize(sampleHardwareInputs(), prefs)

    assertEquals(listOf("HDMI 1", "HDMI 2"), organized.visibleInputs.map { it.displayLabel })
    assertEquals(listOf("Switch", "HDMI 4"), organized.hiddenInputs.map { it.displayLabel })
  }
}
