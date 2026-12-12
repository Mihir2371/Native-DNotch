package com.example.system

import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import com.example.data.IslandStateStore
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Monitors screenshot & screen-recording folders for newly created files using:
 * 1) User-granted SAF folder tree URI (Play-Policy compliant, zero broad storage permissions)
 * 2) Direct FileObserver on standard Screenshot / Screen Recording directories when accessible
 */
class ScreenshotFolderWatcher(
    private val context: Context,
    private val stateStore: IslandStateStore,
    private val scope: CoroutineScope
) {
    private val fileObservers = mutableListOf<FileObserver>()
    private var safObserver: ContentObserver? = null
    private var observedTreeUri: Uri? = null
    private val seenDocuments = HashSet<String>()
    private var lastTriggerMs = 0L
    private var currentSettings = IslandSettings()

    fun updateSettings(settings: IslandSettings) {
        currentSettings = settings
        val targetUri = settings.screenshotFolderUri?.let { Uri.parse(it) }
        if (targetUri != observedTreeUri) {
            registerSafObserver(targetUri)
        }
    }

    fun start() {
        startDirectoryFileObservers()
    }

    fun stop() {
        fileObservers.forEach { runCatching { it.stopWatching() } }
        fileObservers.clear()
        safObserver?.let { runCatching { context.contentResolver.unregisterContentObserver(it) } }
        safObserver = null
    }

    private fun startDirectoryFileObservers() {
        val dirs = listOf(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Screenshots"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Screen recordings"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Screen recordings")
        ).distinctBy { it.absolutePath }

        dirs.forEach { dir ->
            if (dir.exists() && dir.isDirectory && dir.canRead()) {
                val observer = createObserver(dir)
                runCatching {
                    observer.startWatching()
                    fileObservers.add(observer)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createObserver(dir: File): FileObserver {
        val mask = FileObserver.CREATE or FileObserver.MOVED_TO or FileObserver.CLOSE_WRITE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(dir, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFileEvent(dir, path)
                }
            }
        } else {
            object : FileObserver(dir.absolutePath, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFileEvent(dir, path)
                }
            }
        }
    }

    private fun handleFileEvent(dir: File, path: String?) {
        if (path.isNullOrBlank() || path.startsWith(".pending") || path.startsWith(".")) return
        if (!currentSettings.isActivityEnabled(ActivityType.SCREENSHOT_CAPTURE)) return

        val lower = path.lowercase()
        val isImage = lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
        val isVideo = lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")
        if (!isImage && !isVideo) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 1_800L) return
        lastTriggerMs = now

        scope.launch(Dispatchers.IO) {
            val file = File(dir, path)
            val thumb = if (isImage && file.exists() && file.canRead()) {
                decodeTinyThumbnail(file.absolutePath)
            } else null

            scope.launch(Dispatchers.Main) {
                stateStore.pushActivity(
                    IslandActivity.CaptureCompleteActivity(
                        id = "capture_${now}",
                        isVideo = isVideo,
                        fileName = path,
                        folderName = dir.name,
                        thumbnail = thumb
                    )
                )
            }
        }
    }

    private fun registerSafObserver(treeUri: Uri?) {
        safObserver?.let { runCatching { context.contentResolver.unregisterContentObserver(it) } }
        safObserver = null
        observedTreeUri = treeUri
        seenDocuments.clear()
        if (treeUri == null) return

        scope.launch(Dispatchers.IO) {
            scanSafChildren(treeUri, emitPopup = false)
        }

        val childrenUri = runCatching {
            DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
        }.getOrNull() ?: return

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                scope.launch(Dispatchers.IO) {
                    scanSafChildren(treeUri, emitPopup = true)
                }
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(childrenUri, true, observer)
            safObserver = observer
        }
    }

    private fun scanSafChildren(treeUri: Uri, emitPopup: Boolean) {
        if (!currentSettings.isActivityEnabled(ActivityType.SCREENSHOT_CAPTURE) && emitPopup) return

        val childrenUri = runCatching {
            DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri)
            )
        }.getOrNull() ?: return

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        var newestDocId: String? = null
        var newestName: String? = null
        var newestMime: String? = null
        var newestModified = 0L

        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val mod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L

                    if (!emitPopup) {
                        seenDocuments.add(docId)
                    } else if (!seenDocuments.contains(docId) && !name.startsWith(".pending")) {
                        seenDocuments.add(docId)
                        if (mod >= newestModified && (mime.startsWith("image/") || mime.startsWith("video/"))) {
                            newestModified = mod
                            newestDocId = docId
                            newestName = name
                            newestMime = mime
                        }
                    }
                }
            }
        }

        if (emitPopup && newestDocId != null && newestName != null) {
            val now = System.currentTimeMillis()
            if (now - lastTriggerMs < 1_800L) return
            lastTriggerMs = now

            val isVideo = newestMime?.startsWith("video/") == true
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, newestDocId)
            val thumb = if (!isVideo) decodeTinyThumbnailFromUri(docUri) else null

            scope.launch(Dispatchers.Main) {
                stateStore.pushActivity(
                    IslandActivity.CaptureCompleteActivity(
                        id = "capture_saf_$now",
                        isVideo = isVideo,
                        fileName = newestName!!,
                        folderName = "Screenshots Folder",
                        thumbnail = thumb,
                        uriString = docUri.toString()
                    )
                )
            }
        }
    }

    private fun decodeTinyThumbnail(path: String): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, 96, 96)
            opts.inJustDecodeBounds = false
            opts.inPreferredConfig = Bitmap.Config.RGB_565
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }

    private fun decodeTinyThumbnailFromUri(uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream1 ->
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream1, null, opts)
                opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, 96, 96)
                opts.inJustDecodeBounds = false
                opts.inPreferredConfig = Bitmap.Config.RGB_565
                context.contentResolver.openInputStream(uri)?.use { stream2 ->
                    BitmapFactory.decodeStream(stream2, null, opts)
                }
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
