package xplayer.xerome.xr.database

import androidx.room.Database
import androidx.room.RoomDatabase
import xplayer.xerome.xr.database.dao.CustomButtonDao
import xplayer.xerome.xr.database.dao.PlaybackStateDao
import xplayer.xerome.xr.database.entities.CustomButtonEntity
import xplayer.xerome.xr.database.entities.PlaybackStateEntity

@Database(entities = [PlaybackStateEntity::class, CustomButtonEntity::class], version = 6)
abstract class XPlayerDatabase : RoomDatabase() {
  abstract fun videoDataDao(): PlaybackStateDao
  abstract fun customButtonDao(): CustomButtonDao
}
