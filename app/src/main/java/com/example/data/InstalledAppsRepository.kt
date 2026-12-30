package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

  private data class RawCandidate(
    val packageName: String,
    val resolveInfo: ResolveInfo,
    val isLeanback: Boolean,
    val cacheSignature: String,
    val label: String,
    val launchIntent: Intent,
  )

  private data class CachedGraphics(
    val signature: String,
    val bannerImage: ImageBitmap?,
    val iconImage: ImageBitmap?,
    val accentColorInt: Int,
  )

  private data class DiskMetaEntry(
    val signature: String,
    val accentColorInt: Int,
    val hasBanner: Boolean,
    val hasIcon: Boolean,
  )

  private val cacheDir: File by lazy {
    File(context.cacheDir, DISK_CACHE_DIR_NAME).apply {
      mkdirs()
      cacheDirRef = this
    }
  }

  fun loadInstalledAppsProgressive(): Flow<List<AppEntry>> =
    flow {
        val pm = context.packageManager
        val candidates = queryCandidates(pm)

        if (candidates.isEmpty()) {
          emit(emptyList())
          return@flow
        }

        val diskMeta = loadDiskMetaIfNeeded(cacheDir)
        val semaphore = Semaphore(MAX_DECODE_CONCURRENCY)

        // Hydrate any missing RAM cache entries from the compact local disk cache first
        // so banners and icons render right away even after a cold start or memory trim.
        val diskCandidates =
          candidates.filter { candidate ->
            val mem = graphicsCache[candidate.packageName]
            (mem == null || mem.signature != candidate.cacheSignature) &&
              diskMeta[candidate.packageName]?.signature == candidate.cacheSignature
          }
        if (diskCandidates.isNotEmpty()) {
          coroutineScope {
            diskCandidates
              .map { candidate ->
                async {
                  semaphore.withPermit {
                    val meta = diskMeta[candidate.packageName] ?: return@withPermit
                    readFromDiskCache(candidate.packageName, meta)?.let { loaded ->
                      graphicsCache[candidate.packageName] = loaded
                    }
                  }
                }
              }
              .awaitAll()
          }
        }

        val initialEntries =
          candidates.map { candidate ->
            val cached = graphicsCache[candidate.packageName]?.takeIf {
              it.signature == candidate.cacheSignature
            }
            AppEntry(
              packageName = candidate.packageName,
              label = candidate.label,
              isLeanback = candidate.isLeanback,
              bannerImage = cached?.bannerImage,
              iconImage = cached?.iconImage,
              accentColorInt = cached?.accentColorInt ?: DEFAULT_CARD_COLOR,
              launchIntent = candidate.launchIntent,
            )
          }

        val uncached =
          candidates.filter { candidate ->
            val cached = graphicsCache[candidate.packageName]
            cached == null || cached.signature != candidate.cacheSignature
          }

        if (uncached.isEmpty()) {
          emit(initialEntries)
          pruneStaleDiskEntries(candidates.map { it.packageName }.toSet())
          return@flow
        }

        // Only emit placeholder entries for brand-new/updated apps while already-cached tiles
        // appear immediately with their real artwork.
        emit(initialEntries)

        val decoded =
          coroutineScope {
            uncached
              .map { candidate ->
                async {
                  semaphore.withPermit {
                    val graphics = decodeAndCacheGraphics(pm, candidate)
                    candidate.packageName to graphics
                  }
                }
              }
              .awaitAll()
          }
            .toMap()

        val hydratedEntries =
          candidates.map { candidate ->
            val graphics =
              decoded[candidate.packageName]
                ?: graphicsCache[candidate.packageName]?.takeIf {
                  it.signature == candidate.cacheSignature
                }
            AppEntry(
              packageName = candidate.packageName,
              label = candidate.label,
              isLeanback = candidate.isLeanback,
              bannerImage = graphics?.bannerImage,
              iconImage = graphics?.iconImage,
              accentColorInt = graphics?.accentColorInt ?: DEFAULT_CARD_COLOR,
              launchIntent = candidate.launchIntent,
            )
          }
        emit(hydratedEntries)
        pruneStaleDiskEntries(candidates.map { it.packageName }.toSet())
      }
      .flowOn(Dispatchers.IO)

  suspend fun loadInstalledApps(): List<AppEntry> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val candidates = queryCandidates(pm)
      val diskMeta = loadDiskMetaIfNeeded(cacheDir)
      val semaphore = Semaphore(MAX_DECODE_CONCURRENCY)
      coroutineScope {
        candidates
          .map { candidate ->
            async {
              semaphore.withPermit {
                val mem =
                  graphicsCache[candidate.packageName]?.takeIf {
                    it.signature == candidate.cacheSignature
                  }
                val fromDisk =
                  if (mem == null) {
                    diskMeta[candidate.packageName]
                      ?.takeIf { it.signature == candidate.cacheSignature }
                      ?.let { readFromDiskCache(candidate.packageName, it) }
                      ?.also { graphicsCache[candidate.packageName] = it }
                  } else {
                    null
                  }
                val graphics = mem ?: fromDisk ?: decodeAndCacheGraphics(pm, candidate)
                AppEntry(
                  packageName = candidate.packageName,
                  label = candidate.label,
                  isLeanback = candidate.isLeanback,
                  bannerImage = graphics.bannerImage,
                  iconImage = graphics.iconImage,
                  accentColorInt = graphics.accentColorInt,
                  launchIntent = candidate.launchIntent,
                )
              }
            }
          }
          .awaitAll()
      }
    }

  private fun queryCandidates(pm: PackageManager): List<RawCandidate> {
    val selfPackage = context.packageName
    val leanbackIntent =
      Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) }
    val standardIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

    val leanbackResolved = queryIntentActivitiesCompat(pm, leanbackIntent)
    val standardResolved = queryIntentActivitiesCompat(pm, standardIntent)

    val byPackage = linkedMapOf<String, Pair<ResolveInfo, Boolean>>()

    for (info in leanbackResolved) {
      val pkg = info.activityInfo?.packageName ?: continue
      if (pkg == selfPackage) continue
      if (!isAllowedInDrawer(pkg, info.activityInfo.applicationInfo)) continue
      byPackage.putIfAbsent(pkg, info to true)
    }

    for (info in standardResolved) {
      val pkg = info.activityInfo?.packageName ?: continue
      if (pkg == selfPackage) continue
      if (!isAllowedInDrawer(pkg, info.activityInfo.applicationInfo)) continue
      byPackage.putIfAbsent(pkg, info to false)
    }

    val candidates =
      byPackage.values
        .mapNotNull { (resolveInfo, isLeanback) -> buildRawCandidate(pm, resolveInfo, isLeanback) }
        .toMutableList()

    // Some Android TV firmware exposes System Settings only via Settings.ACTION_SETTINGS.
    val hasSettingsEntry =
      candidates.any { it.packageName in SETTINGS_SYSTEM_PACKAGES }
    if (!hasSettingsEntry) {
      val settingsIntent = Intent(Settings.ACTION_SETTINGS)
      val settingsResolve =
        queryIntentActivitiesCompat(pm, settingsIntent).firstOrNull { info ->
          val pkg = info.activityInfo?.packageName
          pkg != null && pkg != selfPackage
        }
      if (settingsResolve != null) {
        buildRawCandidate(
          pm = pm,
          resolveInfo = settingsResolve,
          isLeanback = false,
          overrideIntent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )?.let { candidates.add(it) }
      }
    }

    return candidates.sortedWith(
      compareBy<RawCandidate> { it.label.lowercase() }.thenBy { it.packageName }
    )
  }

  private fun isAllowedInDrawer(packageName: String, appInfo: ApplicationInfo?): Boolean {
    if (packageName in ALLOWED_SYSTEM_PACKAGES) return true
    return isUserInstalledApp(appInfo)
  }

  private fun isUserInstalledApp(appInfo: ApplicationInfo?): Boolean {
    if (appInfo == null) return false
    return (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
  }

  private fun buildRawCandidate(
    pm: PackageManager,
    resolveInfo: ResolveInfo,
    isLeanback: Boolean,
    overrideIntent: Intent? = null,
  ): RawCandidate? {
    val activityInfo = resolveInfo.activityInfo ?: return null
    val packageName = activityInfo.packageName ?: return null
    val label = resolveInfo.loadLabel(pm).toString().trim().ifEmpty { packageName }

    val launchIntent =
      overrideIntent
        ?: (if (isLeanback) {
          pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
        } else {
          pm.getLaunchIntentForPackage(packageName)
        })
        ?: Intent(Intent.ACTION_MAIN).apply {
          component = ComponentName(packageName, activityInfo.name)
          addCategory(
            if (isLeanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER
          )
        }
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val sourceDir = activityInfo.applicationInfo?.sourceDir.orEmpty()
    val signature = "$isLeanback|$sourceDir|${activityInfo.name}|$label"

    return RawCandidate(
      packageName = packageName,
      resolveInfo = resolveInfo,
      isLeanback = isLeanback,
      cacheSignature = signature,
      label = label,
      launchIntent = launchIntent,
    )
  }

  private fun decodeAndCacheGraphics(
    pm: PackageManager,
    candidate: RawCandidate,
  ): CachedGraphics {
    val activityInfo = candidate.resolveInfo.activityInfo
    val bannerDrawable =
      activityInfo?.loadBanner(pm)
        ?: activityInfo?.applicationInfo?.let { pm.getApplicationBanner(it) }
    val bannerBitmap = bannerDrawable?.let { drawableToBitmap(it, maxWidth = 320, maxHeight = 180) }

    val iconDrawable = candidate.resolveInfo.loadIcon(pm)
    val iconBitmap = iconDrawable?.let { drawableToBitmap(it, maxWidth = 160, maxHeight = 160) }
    val accentColor = iconBitmap?.let { computeHarmoniousCardColor(it) } ?: DEFAULT_CARD_COLOR

    val graphics =
      CachedGraphics(
        signature = candidate.cacheSignature,
        bannerImage = bannerBitmap?.asImageBitmap(),
        iconImage = iconBitmap?.asImageBitmap(),
        accentColorInt = accentColor,
      )
    graphicsCache[candidate.packageName] = graphics
    writeToDiskCache(
      packageName = candidate.packageName,
      signature = candidate.cacheSignature,
      bannerBitmap = bannerBitmap,
      iconBitmap = iconBitmap,
      accentColorInt = accentColor,
    )
    return graphics
  }

  private fun readFromDiskCache(packageName: String, meta: DiskMetaEntry): CachedGraphics? {
    return runCatching {
        val bannerFile = diskBannerFile(cacheDir, packageName)
        val iconFile = diskIconFile(cacheDir, packageName)
        if (meta.hasBanner && !bannerFile.exists()) return null
        if (meta.hasIcon && !iconFile.exists()) return null

        val bannerBitmap =
          if (meta.hasBanner) BitmapFactory.decodeFile(bannerFile.absolutePath) else null
        val iconBitmap =
          if (meta.hasIcon) BitmapFactory.decodeFile(iconFile.absolutePath) else null
        if (meta.hasBanner && bannerBitmap == null) return null
        if (meta.hasIcon && iconBitmap == null) return null

        CachedGraphics(
          signature = meta.signature,
          bannerImage = bannerBitmap?.asImageBitmap(),
          iconImage = iconBitmap?.asImageBitmap(),
          accentColorInt = meta.accentColorInt,
        )
      }
      .getOrNull()
  }

  private fun writeToDiskCache(
    packageName: String,
    signature: String,
    bannerBitmap: Bitmap?,
    iconBitmap: Bitmap?,
    accentColorInt: Int,
  ) {
    runCatching {
      val bannerFile = diskBannerFile(cacheDir, packageName)
      val iconFile = diskIconFile(cacheDir, packageName)
      val format = webpCompressFormat()

      if (bannerBitmap != null) {
        writeBitmapAtomically(bannerFile, bannerBitmap, format, quality = 86)
      } else {
        bannerFile.delete()
      }

      if (iconBitmap != null) {
        writeBitmapAtomically(iconFile, iconBitmap, format, quality = 88)
      } else {
        iconFile.delete()
      }

      synchronized(metaLock) {
        val meta = loadDiskMetaLocked(cacheDir)
        meta[packageName] =
          DiskMetaEntry(
            signature = sanitizeMetaField(signature),
            accentColorInt = accentColorInt,
            hasBanner = bannerBitmap != null,
            hasIcon = iconBitmap != null,
          )
        saveDiskMetaLocked(cacheDir, meta)
      }
    }
  }

  private fun writeBitmapAtomically(
    target: File,
    bitmap: Bitmap,
    format: Bitmap.CompressFormat,
    quality: Int,
  ) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    FileOutputStream(tmp).use { out -> bitmap.compress(format, quality, out) }
    if (!tmp.renameTo(target)) {
      target.delete()
      tmp.renameTo(target)
    }
  }

  private fun webpCompressFormat(): Bitmap.CompressFormat =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Bitmap.CompressFormat.WEBP_LOSSY
    } else {
      @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
    }

  private fun loadDiskMetaIfNeeded(dir: File): Map<String, DiskMetaEntry> =
    synchronized(metaLock) { loadDiskMetaLocked(dir).toMap() }

  private fun loadDiskMetaLocked(dir: File): MutableMap<String, DiskMetaEntry> {
    diskMetaCache?.let { return it }
    val loaded = mutableMapOf<String, DiskMetaEntry>()
    val metaFile = File(dir, META_FILE_NAME)
    if (metaFile.exists()) {
      runCatching {
        metaFile.forEachLine { line ->
          val parts = line.split('\t')
          if (parts.size == 5) {
            val pkg = parts[0]
            val sig = parts[1]
            val accent = parts[2].toIntOrNull() ?: DEFAULT_CARD_COLOR
            val hasBanner = parts[3] == "1"
            val hasIcon = parts[4] == "1"
            loaded[pkg] = DiskMetaEntry(sig, accent, hasBanner, hasIcon)
          }
        }
      }
    }
    diskMetaCache = loaded
    return loaded
  }

  private fun pruneStaleDiskEntries(validPackages: Set<String>) {
    synchronized(metaLock) {
      val meta = loadDiskMetaLocked(cacheDir)
      val stalePackages = meta.keys.filter { it !in validPackages }
      if (stalePackages.isEmpty()) return
      stalePackages.forEach { pkg ->
        meta.remove(pkg)
        graphicsCache.remove(pkg)
        diskBannerFile(cacheDir, pkg).delete()
        diskIconFile(cacheDir, pkg).delete()
      }
      runCatching { saveDiskMetaLocked(cacheDir, meta) }
    }
  }

  private fun queryIntentActivitiesCompat(
    pm: PackageManager,
    intent: Intent,
  ): List<ResolveInfo> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
      @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
    }
  }

  private fun drawableToBitmap(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap? {
    return runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
          val bmp = drawable.bitmap
          if (bmp.width <= maxWidth && bmp.height <= maxHeight) {
            return bmp
          }
          val scale = minOf(maxWidth.toFloat() / bmp.width, maxHeight.toFloat() / bmp.height)
          val targetW = (bmp.width * scale).toInt().coerceAtLeast(1)
          val targetH = (bmp.height * scale).toInt().coerceAtLeast(1)
          return Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
        }

        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidth
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeight
        val scale = minOf(1f, maxWidth.toFloat() / intrinsicW, maxHeight.toFloat() / intrinsicH)
        val width = (intrinsicW * scale).toInt().coerceAtLeast(1)
        val height = (intrinsicH * scale).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        bitmap
      }
      .getOrNull()
  }

  private fun computeHarmoniousCardColor(bitmap: Bitmap): Int {
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0

    val stepX = (bitmap.width / 8).coerceAtLeast(1)
    val stepY = (bitmap.height / 8).coerceAtLeast(1)
    for (x in 0 until bitmap.width step stepX) {
      for (y in 0 until bitmap.height step stepY) {
        val pixel = bitmap.getPixel(x, y)
        val alpha = Color.alpha(pixel)
        if (alpha < 128) continue
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        if (r > 235 && g > 235 && b > 235) continue
        if (r < 20 && g < 20 && b < 20) continue
        rSum += r
        gSum += g
        bSum += b
        count++
      }
    }

    if (count == 0) return DEFAULT_CARD_COLOR

    val avgR = (rSum / count).toInt()
    val avgG = (gSum / count).toInt()
    val avgB = (bSum / count).toInt()

    val hsv = FloatArray(3)
    Color.RGBToHSV(avgR, avgG, avgB, hsv)
    hsv[1] = (hsv[1] * 0.78f).coerceIn(0.20f, 0.70f)
    hsv[2] = hsv[2].coerceIn(0.22f, 0.42f)
    return Color.HSVToColor(hsv)
  }

  companion object {
    private const val DEFAULT_CARD_COLOR = 0xFF34373D.toInt()
    private const val MAX_DECODE_CONCURRENCY = 6
    private const val DISK_CACHE_DIR_NAME = "drawer_gfx_v1"
    private const val META_FILE_NAME = "meta.tsv"
    private val SETTINGS_SYSTEM_PACKAGES =
      setOf(
        "com.android.tv.settings",
        "com.android.settings",
      )
    private val ALLOWED_SYSTEM_PACKAGES =
      SETTINGS_SYSTEM_PACKAGES +
        setOf(
          "com.android.vending", // Google Play Store
        )
    private val graphicsCache = ConcurrentHashMap<String, CachedGraphics>()
    private val metaLock = Any()
    private var diskMetaCache: MutableMap<String, DiskMetaEntry>? = null
    @Volatile private var cacheDirRef: File? = null

    private fun safeFilePrefix(packageName: String): String =
      packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    private fun diskBannerFile(dir: File, packageName: String): File =
      File(dir, "${safeFilePrefix(packageName)}.banner.webp")

    private fun diskIconFile(dir: File, packageName: String): File =
      File(dir, "${safeFilePrefix(packageName)}.icon.webp")

    private fun sanitizeMetaField(value: String): String =
      value.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    private fun saveDiskMetaLocked(dir: File, meta: Map<String, DiskMetaEntry>) {
      val metaFile = File(dir, META_FILE_NAME)
      val tmpFile = File(dir, "$META_FILE_NAME.tmp")
      val content = buildString {
        meta.forEach { (pkg, entry) ->
          append(sanitizeMetaField(pkg))
          append('\t')
          append(sanitizeMetaField(entry.signature))
          append('\t')
          append(entry.accentColorInt)
          append('\t')
          append(if (entry.hasBanner) '1' else '0')
          append('\t')
          append(if (entry.hasIcon) '1' else '0')
          append('\n')
        }
      }
      tmpFile.writeText(content)
      if (!tmpFile.renameTo(metaFile)) {
        metaFile.delete()
        tmpFile.renameTo(metaFile)
      }
    }

    fun invalidatePackage(packageName: String?) {
      if (packageName == null) return
      graphicsCache.remove(packageName)
      cacheDirRef?.let { dir ->
        synchronized(metaLock) {
          diskMetaCache?.remove(packageName)
          diskBannerFile(dir, packageName).delete()
          diskIconFile(dir, packageName).delete()
          diskMetaCache?.let { meta -> runCatching { saveDiskMetaLocked(dir, meta) } }
        }
      }
    }

    fun clearGraphicsCache() {
      graphicsCache.clear()
    }
  }
}
