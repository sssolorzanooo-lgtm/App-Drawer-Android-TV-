package com.example

import com.example.data.AppEntry
import com.example.data.AppOrderingEngine
import com.example.data.DrawerPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOrderingEngineTest {

  private fun sampleApps(): List<AppEntry> =
    listOf(
      AppEntry(packageName = "com.youtube.tv", label = "YouTube", isLeanback = true),
      AppEntry(packageName = "com.netflix.ninja", label = "Netflix", isLeanback = true),
      AppEntry(packageName = "com.sideload.browser", label = "Browser", isLeanback = false),
      AppEntry(packageName = "com.disney.plus", label = "Disney+", isLeanback = true),
      AppEntry(packageName = "com.vlc.player", label = "VLC", isLeanback = true),
    )

  @Test
  fun organize_sortsAlphabeticallyByDefault() {
    val organized = AppOrderingEngine.organize(sampleApps(), DrawerPreferences())
    assertTrue(organized.favorites.isEmpty())
    assertTrue(organized.hiddenApps.isEmpty())
    assertEquals(
      listOf("Browser", "Disney+", "Netflix", "VLC", "YouTube"),
      organized.regularApps.map { it.label },
    )
  }

  @Test
  fun organize_pinsFavoritesOnTopAndFiltersHiddenApps() {
    val prefs =
      DrawerPreferences(
        favoritePackages = setOf("com.youtube.tv", "com.disney.plus"),
        hiddenPackages = setOf("com.sideload.browser"),
      )
    val organized = AppOrderingEngine.organize(sampleApps(), prefs)

    assertEquals(listOf("Disney+", "YouTube"), organized.favorites.map { it.label })
    assertEquals(listOf("Netflix", "VLC"), organized.regularApps.map { it.label })
    assertEquals(listOf("Browser"), organized.hiddenApps.map { it.label })
  }

  @Test
  fun moveWithinSection_reordersRegularAppAndPreservesFavorites() {
    val prefs = DrawerPreferences(favoritePackages = setOf("com.youtube.tv"))
    val organized = AppOrderingEngine.organize(sampleApps(), prefs)

    // Move "VLC" (index 3) left by 1 slot -> index 2 (before "Netflix" at index 2)
    // Regulars initially: [Browser, Disney+, Netflix, VLC]
    val newOrder =
      AppOrderingEngine.moveWithinSection(
        favorites = organized.favorites,
        regularApps = organized.regularApps,
        targetPackage = "com.vlc.player",
        delta = -1,
      )

    assertEquals(
      listOf(
        "com.youtube.tv",
        "com.sideload.browser",
        "com.disney.plus",
        "com.vlc.player",
        "com.netflix.ninja",
      ),
      newOrder,
    )
  }

  @Test
  fun moveWithinSection_returnsNullWhenAtBoundary() {
    val organized = AppOrderingEngine.organize(sampleApps(), DrawerPreferences())
    val boundaryMove =
      AppOrderingEngine.moveWithinSection(
        favorites = organized.favorites,
        regularApps = organized.regularApps,
        targetPackage = "com.sideload.browser",
        delta = -1,
      )
    assertNull(boundaryMove)
  }
}
