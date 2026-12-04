package xplayer.xerome.xr.ui.home

import androidx.annotation.StringRes
import xplayer.xerome.xr.R

/**
 * Column count of the media grid.
 *
 * The whole home screen is built on a single grid, so "list" is simply a grid with one
 * column. [Auto] derives the count from the available width (min 150dp per column),
 * which is what tablets and landscape windows benefit from; the fixed entries override
 * it when a specific density is wanted.
 *
 * Both tabs, "All media" and "Watch history", share this setting.
 */
enum class GridColumns(val count: Int, @StringRes val titleRes: Int) {
  Auto(0, R.string.pref_home_columns_auto),
  Two(2, R.string.pref_home_columns_2),
  Three(3, R.string.pref_home_columns_3),
  Four(4, R.string.pref_home_columns_4),
  Five(5, R.string.pref_home_columns_5),
}
