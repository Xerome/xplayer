package xplayer.xerome.xr.database.repository

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import xplayer.xerome.xr.database.XPlayerDatabase
import xplayer.xerome.xr.database.entities.PlaybackStateEntity
import xplayer.xerome.xr.domain.playbackstate.repository.PlaybackStateRepository

@Inject
@SingleIn(AppScope::class)
class PlaybackStateRepositoryImpl(private val database: XPlayerDatabase) : PlaybackStateRepository {
  override suspend fun upsert(playbackState: PlaybackStateEntity) {
    database.videoDataDao().upsert(playbackState)
  }

  override suspend fun getVideoDataByUri(mediaUri: String): PlaybackStateEntity? =
    database.videoDataDao().getVideoDataByUri(mediaUri)

  override suspend fun getRecent(limit: Int): List<PlaybackStateEntity> = database.videoDataDao().getRecent(limit)

  override suspend fun getAll(): List<PlaybackStateEntity> = database.videoDataDao().getAll()

  override suspend fun deleteByUri(mediaUri: String) {
    database.videoDataDao().deleteByUri(mediaUri)
  }

  override suspend fun clearAllPlaybackStates() {
    database.videoDataDao().clearAllPlaybackStates()
  }
}
