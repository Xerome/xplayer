package xplayer.xerome.xr.preferences

import android.os.Build
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import xplayer.xerome.xr.preferences.preference.PreferenceStore
import xplayer.xerome.xr.preferences.preference.getEnum
import xplayer.xerome.xr.ui.home.GridColumns
import xplayer.xerome.xr.ui.theme.DarkMode

@Inject
@SingleIn(AppScope::class)
class AppearancePreferences(preferenceStore: PreferenceStore) {
  val darkMode = preferenceStore.getEnum("dark_mode", DarkMode.System)
  val materialYou = preferenceStore.getBoolean("material_you", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)

  /** Column count of the media grid, shared by both home tabs. [GridColumns.Auto] means
   * "derive it from the width". */
  val gridColumns = preferenceStore.getEnum("home_grid_columns", GridColumns.Auto)

  /**
   * Collapses the media grid down to a single column, which renders as a list with
   * posters. Toggled from the top bar; [gridColumns] remembers what to fall back to.
   */
  val listMode = preferenceStore.getBoolean("home_list_mode", false)

  /** Clips shorter than this many minutes are hidden from the library. 0 shows everything. */
  val minDurationMinutes = preferenceStore.getInt("home_min_duration_minutes", 1)
}
