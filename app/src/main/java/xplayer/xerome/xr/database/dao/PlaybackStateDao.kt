package xplayer.xerome.xr.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import xplayer.xerome.xr.database.entities.PlaybackStateEntity

@Dao
interface PlaybackStateDao {
  @Upsert
  suspend fun upsert(playbackStateEntity: PlaybackStateEntity)

  @Query("SELECT * FROM PlaybackStateEntity WHERE mediaUri = :mediaUri LIMIT 1")
  suspend fun getVideoDataByUri(mediaUri: String): PlaybackStateEntity?

  @Query("SELECT * FROM PlaybackStateEntity ORDER BY lastPlayedAt DESC LIMIT :limit")
  suspend fun getRecent(limit: Int): List<PlaybackStateEntity>

  /** Every stored playback state, used to compute how far a whole series was watched. */
  @Query("SELECT * FROM PlaybackStateEntity")
  suspend fun getAll(): List<PlaybackStateEntity>

  @Query("DELETE FROM PlaybackStateEntity WHERE mediaUri = :mediaUri")
  suspend fun deleteByUri(mediaUri: String)

  @Query("DELETE FROM PlaybackStateEntity")
  suspend fun clearAllPlaybackStates()
}
