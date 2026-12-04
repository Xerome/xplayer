package xplayer.xerome.xr.domain.playbackstate.repository

import xplayer.xerome.xr.database.entities.PlaybackStateEntity

interface PlaybackStateRepository {

  suspend fun upsert(playbackState: PlaybackStateEntity)

  suspend fun getVideoDataByUri(mediaUri: String): PlaybackStateEntity?

  suspend fun getRecent(limit: Int): List<PlaybackStateEntity>

  suspend fun getAll(): List<PlaybackStateEntity>

  suspend fun deleteByUri(mediaUri: String)

  suspend fun clearAllPlaybackStates()
}
