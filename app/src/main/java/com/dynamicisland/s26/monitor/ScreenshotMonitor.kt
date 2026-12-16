package com.dynamicisland.s26.monitor

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat
import com.dynamicisland.s26.model.IslandActivity
import com.dynamicisland.s26.state.IslandStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScreenshotMonitor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var lastUriString: String? = null

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            checkLatestScreenshot()
        }
    }

    fun hasPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun start() {
        if (registered || !hasPermission()) return
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            registered = true
        }
    }

    fun stop() {
        if (!registered) return
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
        registered = false
    }

    private fun checkLatestScreenshot() {
        if (!hasPermission()) return
        scope.launch {
            val result = withContext(Dispatchers.IO) { queryLatest() } ?: return@launch
            val (uri, thumb) = result
            val uriStr = uri.toString()
            if (uriStr == lastUriString) return@launch
            lastUriString = uriStr

            IslandStateManager.upsertActivity(
                IslandActivity.ScreenshotActivity(
                    uriString = uriStr,
                    thumbnail = thumb,
                    expiresAtMs = System.currentTimeMillis() + 5500L
                )
            )
        }
    }

    private fun queryLatest(): Pair<Uri, android.graphics.Bitmap?>? {
        val nowSec = System.currentTimeMillis() / 1000L
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media.DATE_ADDED
        )
        return runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Images.Media.DATE_ADDED} >= ?",
                arrayOf((nowSec - 12).toString()),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val id = cursor.getLong(0)
                val name = cursor.getString(1).orEmpty()
                val path = cursor.getString(2).orEmpty()
                if (!name.contains("screenshot", true) && !path.contains("screenshot", true)) {
                    return@use null
                }
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                val thumb = runCatching {
                    context.contentResolver.loadThumbnail(uri, Size(256, 256), null)
                }.getOrNull()
                uri to thumb
            }
        }.getOrNull()
    }
}
