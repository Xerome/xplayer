package xplayer.xerome.xr.di

import android.content.Context
import androidx.room.Room
import com.github.k1rakishou.fsaf.FileManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.serialization.json.Json
import xplayer.xerome.xr.database.Migrations
import xplayer.xerome.xr.database.XPlayerDatabase
import xplayer.xerome.xr.database.repository.CustomButtonRepositoryImpl
import xplayer.xerome.xr.database.repository.PlaybackStateRepositoryImpl
import xplayer.xerome.xr.domain.custombuttons.repository.CustomButtonRepository
import xplayer.xerome.xr.domain.playbackstate.repository.PlaybackStateRepository
import xplayer.xerome.xr.preferences.AdvancedPreferences
import xplayer.xerome.xr.preferences.AppearancePreferences
import xplayer.xerome.xr.preferences.AudioPreferences
import xplayer.xerome.xr.preferences.DecoderPreferences
import xplayer.xerome.xr.preferences.GesturePreferences
import xplayer.xerome.xr.preferences.PlayerPreferences
import xplayer.xerome.xr.preferences.SubtitlesPreferences
import xplayer.xerome.xr.preferences.preference.AndroidPreferenceStore
import xplayer.xerome.xr.preferences.preference.PreferenceStore

@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {
  val context: Context
  val json: Json
  val fileManager: FileManager

  val database: XPlayerDatabase
  val customButtonRepository: CustomButtonRepository
  val playbackStateRepository: PlaybackStateRepository

  val playerPreferences: PlayerPreferences
  val audioPreferences: AudioPreferences
  val subtitlesPreferences: SubtitlesPreferences
  val appearancePreferences: AppearancePreferences
  val decoderPreferences: DecoderPreferences
  val advancedPreferences: AdvancedPreferences
  val gesturePreferences: GesturePreferences

  @Binds val CustomButtonRepositoryImpl.bind: CustomButtonRepository

  @Binds val PlaybackStateRepositoryImpl.bind: PlaybackStateRepository

  @Provides
  @SingleIn(AppScope::class)
  fun provideJson(): Json = Json {
    isLenient = true
    ignoreUnknownKeys = true
  }

  @Provides
  @SingleIn(AppScope::class)
  fun provideFileManager(context: Context): FileManager = FileManager(context)

  @Provides
  @SingleIn(AppScope::class)
  fun provideDatabase(context: Context): XPlayerDatabase = Room
    .databaseBuilder(context, XPlayerDatabase::class.java, "xplayer.db")
    .addMigrations(migrations = Migrations)
    .build()

  @Provides
  @SingleIn(AppScope::class)
  fun providePreferenceStore(context: Context): PreferenceStore = AndroidPreferenceStore(context)

  @DependencyGraph.Factory
  fun interface Factory {
    fun create(@Provides context: Context): AppGraph
  }
}
