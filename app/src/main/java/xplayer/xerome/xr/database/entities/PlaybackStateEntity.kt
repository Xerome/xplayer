package xplayer.xerome.xr.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class PlaybackStateEntity(
  /** Stable identity of the media: the original intent URI (content:// or file path). */
  @PrimaryKey val mediaUri: String,
  /** Human readable name shown in the UI. */
  val mediaTitle: String,
  val lastPosition: Int, // in seconds
  val durationSec: Int,
  val lastPlayedAt: Long, // epoch millis, used for ordering the recents list
  val playbackSpeed: Double,
  val sid: Int,
  val subDelay: Int,
  val subSpeed: Double,
  val secondarySid: Int,
  val secondarySubDelay: Int,
  val aid: Int,
  val audioDelay: Int,
)
