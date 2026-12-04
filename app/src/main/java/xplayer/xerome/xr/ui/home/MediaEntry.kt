package xplayer.xerome.xr.ui.home

import xplayer.xerome.xr.database.entities.PlaybackStateEntity
import java.util.Locale
import java.util.concurrent.TimeUnit

/** One playable item discovered in the device media library. */
data class MediaEntry(
  val uri: String,
  val name: String,
  val folder: String,
  val durationSec: Int,
  val sizeBytes: Long,
  val lastModified: Long,
  val isVideo: Boolean,
)

/** Which halves of the library this install is allowed to read. */
data class MediaAccess(val video: Boolean, val audio: Boolean) {
  val any: Boolean get() = video || audio
}

/** Builds a media entry for a playback state whose file is no longer in the library. */
fun entryFromState(state: PlaybackStateEntity): MediaEntry = MediaEntry(
  uri = state.mediaUri,
  name = state.mediaTitle,
  folder = "",
  durationSec = state.durationSec,
  sizeBytes = 0,
  lastModified = state.lastPlayedAt,
  isVideo = true,
)

/** Formats a duration as "m:ss" or "h:mm:ss". */
fun formatDuration(seconds: Int): String {
  val h = TimeUnit.SECONDS.toHours(seconds.toLong())
  val m = TimeUnit.SECONDS.toMinutes(seconds.toLong()) % 60
  val s = seconds % 60
  return if (h > 0) {
    String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  } else {
    String.format(Locale.US, "%d:%02d", m, s)
  }
}

/** Formats a file size, empty when the size is unknown. */
fun formatSize(bytes: Long): String {
  if (bytes <= 0) return ""
  val units = arrayOf("B", "KB", "MB", "GB", "TB")
  var value = bytes.toDouble()
  var unit = 0
  while (value >= 1024 && unit < units.lastIndex) {
    value /= 1024
    unit++
  }
  return if (unit == 0) {
    String.format(Locale.US, "%d %s", value.toLong(), units[unit])
  } else {
    String.format(Locale.US, "%.1f %s", value, units[unit])
  }
}
