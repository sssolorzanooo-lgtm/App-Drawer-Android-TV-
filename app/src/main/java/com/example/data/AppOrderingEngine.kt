package com.example.data

data class OrganizedApps(
  val favorites: List<AppEntry> = emptyList(),
  val regularApps: List<AppEntry> = emptyList(),
  val hiddenApps: List<AppEntry> = emptyList(),
)

object AppOrderingEngine {

  fun organize(installedApps: List<AppEntry>, preferences: DrawerPreferences): OrganizedApps {
    val hiddenSet = preferences.hiddenPackages
    val favoriteSet = preferences.favoritePackages
    val orderIndex =
      preferences.customOrder.withIndex().associate { (index, pkg) -> pkg to index }

    val hidden =
      installedApps
        .filter { it.packageName in hiddenSet }
        .sortedWith(compareBy<AppEntry> { it.label.lowercase() }.thenBy { it.packageName })

    val visible =
      installedApps
        .filter { it.packageName !in hiddenSet }
        .map { it.copy(isFavorite = it.packageName in favoriteSet) }

    val comparator =
      Comparator<AppEntry> { a, b ->
        val idxA = orderIndex[a.packageName]
        val idxB = orderIndex[b.packageName]
        when {
          idxA != null && idxB != null -> idxA.compareTo(idxB)
          idxA != null -> -1
          idxB != null -> 1
          else -> {
            val labelCmp = a.label.lowercase().compareTo(b.label.lowercase())
            if (labelCmp != 0) labelCmp else a.packageName.compareTo(b.packageName)
          }
        }
      }

    val favorites = visible.filter { it.isFavorite }.sortedWith(comparator)
    val regulars = visible.filter { !it.isFavorite }.sortedWith(comparator)

    return OrganizedApps(favorites = favorites, regularApps = regulars, hiddenApps = hidden)
  }

  /**
   * Moves [targetPackage] by [delta] slots within its own section (favorites or regular apps),
   * returning the full updated package order list to persist.
   */
  fun moveWithinSection(
    favorites: List<AppEntry>,
    regularApps: List<AppEntry>,
    targetPackage: String,
    delta: Int,
  ): List<String>? {
    val favIndex = favorites.indexOfFirst { it.packageName == targetPackage }
    if (favIndex >= 0) {
      val newIndex = (favIndex + delta).coerceIn(0, favorites.lastIndex)
      if (newIndex == favIndex) return null
      val mutableFavs = favorites.map { it.packageName }.toMutableList()
      val moved = mutableFavs.removeAt(favIndex)
      mutableFavs.add(newIndex, moved)
      return mutableFavs + regularApps.map { it.packageName }
    }

    val regIndex = regularApps.indexOfFirst { it.packageName == targetPackage }
    if (regIndex >= 0) {
      val newIndex = (regIndex + delta).coerceIn(0, regularApps.lastIndex)
      if (newIndex == regIndex) return null
      val mutableRegs = regularApps.map { it.packageName }.toMutableList()
      val moved = mutableRegs.removeAt(regIndex)
      mutableRegs.add(newIndex, moved)
      return favorites.map { it.packageName } + mutableRegs
    }

    return null
  }
}
