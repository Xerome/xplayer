package xplayer.xerome.xr.ui.preferences

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ListPreference
import me.zhanghai.compose.preference.PreferenceCategory
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SliderPreference
import me.zhanghai.compose.preference.SwitchPreference
import xplayer.xerome.xr.App
import xplayer.xerome.xr.R
import xplayer.xerome.xr.preferences.preference.collectAsState
import xplayer.xerome.xr.presentation.Screen
import xplayer.xerome.xr.presentation.preferences.MultiChoiceSegmentedButton
import xplayer.xerome.xr.ui.home.GridColumns
import xplayer.xerome.xr.ui.theme.DarkMode
import xplayer.xerome.xr.ui.utils.LocalBackStack

@Serializable
object AppearancePreferencesScreen : Screen {
  @Composable
  override fun Content() {
    val preferences = App.graph.appearancePreferences
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(text = stringResource(R.string.pref_appearance_title)) },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
            }
          },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding),
        ) {
          PreferenceCategory(
            title = { Text(text = stringResource(id = R.string.pref_appearance_category_theme)) },
          )
          val darkMode by preferences.darkMode.collectAsState()
          MultiChoiceSegmentedButton(
            choices = DarkMode.entries.map { context.getString(it.titleRes) }.toImmutableList(),
            selectedIndices = persistentListOf(DarkMode.entries.indexOf(darkMode)),
            onClick = { preferences.darkMode.set(DarkMode.entries[it]) },
          )
          val materialYou by preferences.materialYou.collectAsState()
          val isMaterialYouAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
          SwitchPreference(
            value = materialYou,
            onValueChange = { preferences.materialYou.set(it) },
            title = { Text(text = stringResource(id = R.string.pref_appearance_material_you_title)) },
            summary = {
              Text(
                text = stringResource(
                  if (isMaterialYouAvailable) {
                    R.string.pref_appearance_material_you_summary
                  } else {
                    R.string.pref_appearance_material_you_summary_disabled
                  },
                ),
              )
            },
            enabled = isMaterialYouAvailable,
          )
          PreferenceCategory(
            title = { Text(text = stringResource(id = R.string.pref_appearance_category_home)) },
          )
          val gridColumns by preferences.gridColumns.collectAsState()
          ListPreference(
            value = gridColumns,
            onValueChange = {
              preferences.gridColumns.set(it)
              // Picking a column count means the user wants the grid again.
              preferences.listMode.set(false)
            },
            values = GridColumns.entries,
            valueToText = { AnnotatedString(context.getString(it.titleRes)) },
            title = { Text(text = stringResource(id = R.string.pref_home_columns_title)) },
            summary = { Text(text = context.getString(gridColumns.titleRes)) },
          )
          val minDurationMinutes by preferences.minDurationMinutes.collectAsState()
          SliderPreference(
            value = minDurationMinutes.toFloat(),
            onValueChange = { preferences.minDurationMinutes.set(it.toInt()) },
            title = { Text(text = stringResource(id = R.string.pref_home_min_duration_title)) },
            valueRange = 0f..120f,
            summary = {
              Text(
                if (minDurationMinutes == 0) {
                  stringResource(R.string.pref_home_min_duration_off)
                } else {
                  stringResource(R.string.pref_home_min_duration_value, minDurationMinutes)
                },
              )
            },
            onSliderValueChange = { preferences.minDurationMinutes.set(it.toInt()) },
            sliderValue = minDurationMinutes.toFloat(),
          )
        }
      }
    }
  }
}
