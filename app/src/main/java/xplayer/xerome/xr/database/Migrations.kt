package xplayer.xerome.xr.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val Migrations: Array<Migration> = arrayOf(
  MIGRATION1to2,
  MIGRATION2to3,
  MIGRATION3to4,
  MIGRATION4to5,
  MIGRATION5to6,
)

private object MIGRATION1to2 : Migration(1, 2) {
  override fun migrate(db: SupportSQLiteDatabase) {
    listOf("subDelay", "secondarySubDelay", "audioDelay").forEach {
      db.execSQL("ALTER TABLE PlaybackStateEntity ADD COLUMN $it INTEGER NOT NULL DEFAULT 0")
    }
    db.execSQL("ALTER TABLE PlaybackStateEntity ADD COLUMN subSpeed REAL NOT NULL DEFAULT 0")
  }
}

private object MIGRATION2to3 : Migration(2, 3) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE PlaybackStateEntity ADD COLUMN playbackSpeed REAL NOT NULL DEFAULT 0")
  }
}

private object MIGRATION3to4 : Migration(3, 4) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `CustomButtonEntity` (
        `id` INTEGER NOT NULL,
        `title` TEXT NOT NULL, 
        `content` TEXT NOT NULL, 
        `index` INTEGER NOT NULL, 
        PRIMARY KEY(`id`)
      )
      """.trimIndent(),
    )
  }
}

private object MIGRATION4to5 : Migration(4, 5) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL(
      """
        ALTER TABLE CustomButtonEntity ADD COLUMN longPressContent TEXT NOT NULL DEFAULT ''
      """.trimIndent(),
    )
  }
}

/**
 * Playback history is now keyed by the media URI instead of the file name, so that
 * two files sharing a name in different folders no longer share a position, and so
 * the recents list has something it can actually open. Rows migrated from older
 * versions keep the file name in `mediaUri`; the UI hides them because they are not
 * openable URIs.
 */
private object MIGRATION5to6 : Migration(5, 6) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS `PlaybackStateEntity_new` (
        `mediaUri` TEXT NOT NULL,
        `mediaTitle` TEXT NOT NULL,
        `lastPosition` INTEGER NOT NULL,
        `durationSec` INTEGER NOT NULL,
        `lastPlayedAt` INTEGER NOT NULL,
        `playbackSpeed` REAL NOT NULL,
        `sid` INTEGER NOT NULL,
        `subDelay` INTEGER NOT NULL,
        `subSpeed` REAL NOT NULL,
        `secondarySid` INTEGER NOT NULL,
        `secondarySubDelay` INTEGER NOT NULL,
        `aid` INTEGER NOT NULL,
        `audioDelay` INTEGER NOT NULL,
        PRIMARY KEY(`mediaUri`)
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      INSERT INTO `PlaybackStateEntity_new` (
        `mediaUri`, `mediaTitle`, `lastPosition`, `durationSec`, `lastPlayedAt`,
        `playbackSpeed`, `sid`, `subDelay`, `subSpeed`, `secondarySid`,
        `secondarySubDelay`, `aid`, `audioDelay`
      )
      SELECT
        `mediaTitle`, `mediaTitle`, `lastPosition`, 0, 0,
        `playbackSpeed`, `sid`, `subDelay`, `subSpeed`, `secondarySid`,
        `secondarySubDelay`, `aid`, `audioDelay`
      FROM `PlaybackStateEntity`
      """.trimIndent(),
    )
    db.execSQL("DROP TABLE `PlaybackStateEntity`")
    db.execSQL("ALTER TABLE `PlaybackStateEntity_new` RENAME TO `PlaybackStateEntity`")
  }
}
