package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import com.example.data.InstalledAppsRepository

class DrawerApplication : Application() {

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    @Suppress("DEPRECATION")
    if (level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
      InstalledAppsRepository.clearGraphicsCache()
    }
  }
}
