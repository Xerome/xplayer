package xplayer.xerome.xr.ui.home

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat

fun mediaPermissionsForSdk(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
  arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
} else {
  arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

fun currentMediaAccess(context: Context): MediaAccess {
  val granted = { permission: String ->
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
  }
  return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    // On Android 14+ "select some videos" grants only READ_MEDIA_VISUAL_USER_SELECTED,
    // while READ_MEDIA_VIDEO still reports denied. Treat it as usable so the list shows
    // the subset instead of claiming there is no permission at all.
    val partialVisual = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
      granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    MediaAccess(
      video = granted(Manifest.permission.READ_MEDIA_VIDEO) || partialVisual,
      audio = granted(Manifest.permission.READ_MEDIA_AUDIO),
    )
  } else {
    val legacy = granted(Manifest.permission.READ_EXTERNAL_STORAGE)
    MediaAccess(video = legacy, audio = legacy)
  }
}

/** Walks MediaStore and returns everything the given access allows, newest first. */
fun queryDeviceMedia(context: Context, access: MediaAccess, minDurationSec: Int = 0): List<MediaEntry> {
  val out = ArrayList<MediaEntry>()
  if (access.video) {
    queryCollection(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, minDurationSec, out)
  }
  if (access.audio) {
    queryCollection(context, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, false, minDurationSec, out)
  }
  return out.sortedByDescending { it.lastModified }
}

private fun queryCollection(
  context: Context,
  baseUri: Uri,
  isVideo: Boolean,
  minDurationSec: Int,
  out: MutableList<MediaEntry>,
) {
  val durationColumn =
    if (isVideo) MediaStore.Video.Media.DURATION else MediaStore.Audio.Media.DURATION
  val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    MediaStore.MediaColumns.RELATIVE_PATH
  } else {
    @Suppress("DEPRECATION")
    MediaStore.MediaColumns.DATA
  }

  val projection = arrayOf(
    MediaStore.MediaColumns._ID,
    MediaStore.MediaColumns.DISPLAY_NAME,
    MediaStore.MediaColumns.SIZE,
    MediaStore.MediaColumns.DATE_MODIFIED,
    durationColumn,
    pathColumn,
  )

  // MediaStore reports durations in milliseconds. Entries with an unknown duration (NULL
  // or 0) are kept rather than silently dropped, since the scanner may just not have
  // probed them yet.
  val selection = if (minDurationSec > 0) {
    "$durationColumn >= ? OR $durationColumn IS NULL OR $durationColumn = 0"
  } else {
    null
  }
  val selectionArgs = if (minDurationSec > 0) {
    arrayOf((minDurationSec * 1000L).toString())
  } else {
    null
  }

  runCatching {
    context.contentResolver.query(
      baseUri,
      projection,
      selection,
      selectionArgs,
      "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
    )?.use { cursor ->
      readEntries(cursor, baseUri, isVideo, durationColumn, pathColumn, out)
    }
  }
}

/** Turns one MediaStore cursor into [MediaEntry] items. */
private fun readEntries(
  cursor: Cursor,
  baseUri: Uri,
  isVideo: Boolean,
  durationColumn: String,
  pathColumn: String,
  out: MutableList<MediaEntry>,
) {
  val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
  val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
  val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
  val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
  val durationIdx = cursor.getColumnIndexOrThrow(durationColumn)
  val pathIdx = cursor.getColumnIndexOrThrow(pathColumn)

  while (cursor.moveToNext()) {
    val id = cursor.getLong(idIdx)
    val name = cursor.getString(nameIdx) ?: continue
    val rawPath = cursor.getString(pathIdx).orEmpty()
    val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      rawPath.trimEnd('/').substringAfterLast('/')
    } else {
      rawPath.substringBeforeLast('/', "").substringAfterLast('/')
    }
    out += MediaEntry(
      uri = ContentUris.withAppendedId(baseUri, id).toString(),
      name = name,
      folder = folder,
      durationSec = cursor.getInt(durationIdx) / 1000,
      sizeBytes = cursor.getLong(sizeIdx),
      lastModified = cursor.getLong(dateIdx) * 1000L,
      isVideo = isVideo,
    )
  }
}
