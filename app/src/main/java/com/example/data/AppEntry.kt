package com.example.data

import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap

data class AppEntry(
  val packageName: String,
  val label: String,
  val isLeanback: Boolean,
  val isFavorite: Boolean = false,
  val bannerImage: ImageBitmap? = null,
  val iconImage: ImageBitmap? = null,
  val accentColorInt: Int = 0xFF34373D.toInt(),
  val launchIntent: Intent? = null,
)
