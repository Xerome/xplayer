package xplayer.xerome.xr.ui.home

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.core.net.toUri
import java.io.File

private val thumbnailCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
  override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/**
 * Small preview for a media entry, cached in memory. Returns null when the system has no
 * thumbnail for it (audio on older versions, or a file the scanner could not decode).
 */
fun loadThumbnail(context: Context, entry: MediaEntry): Bitmap? {
  thumbnailCache.get(entry.uri)?.let { return it }

  val bitmap = runCatching {
    val uri = entry.uri.toUri()
    if (uri.scheme == "content") {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.contentResolver.loadThumbnail(uri, Size(480, 270), null)
      } else if (entry.isVideo) {
        @Suppress("DEPRECATION")
        MediaStore.Video.Thumbnails.getThumbnail(
          context.contentResolver,
          ContentUris.parseId(uri),
          MediaStore.Video.Thumbnails.MINI_KIND,
          null,
        )
      } else {
        null
      }
    } else {
      // A plain path has no thumbnail api, decode the first frame instead.
      decodeVideoFrame(uri.path ?: entry.uri)
    }
  }.getOrNull()

  if (bitmap != null) thumbnailCache.put(entry.uri, bitmap)
  return bitmap
}

/** Extracts the first frame of a local file. */
private fun decodeVideoFrame(path: String): Bitmap? {
  val retriever = MediaMetadataRetriever()
  return try {
    retriever.setDataSource(path)
    retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
  } catch (_: RuntimeException) {
    null
  } finally {
    retriever.release()
  }
}

/**
 * Whether the media behind a uri is still on the device.
 *
 * Used to drop history entries whose file was deleted in the meantime.
 */
fun mediaExists(context: Context, uri: String): Boolean {
  val parsed = runCatching { uri.toUri() }.getOrNull() ?: return false
  return when (parsed.scheme?.lowercase()) {
    null, "" -> File(parsed.path ?: uri).exists()
    "file" -> File(parsed.path ?: "").exists()
    else -> contentExists(context, parsed)
  }
}

/** Whether a content uri can still be opened. */
private fun contentExists(context: Context, uri: Uri): Boolean {
  val byDescriptor = runCatching {
    context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
  }.getOrDefault(false)
  if (byDescriptor) return true
  // Some providers only allow a stream, so try that as well before giving up.
  return runCatching {
    context.contentResolver.openInputStream(uri)?.use { true } ?: false
  }.getOrDefault(false)
}
