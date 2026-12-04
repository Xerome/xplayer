package xplayer.xerome.xr.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import xplayer.xerome.xr.App
import xplayer.xerome.xr.R
import xplayer.xerome.xr.database.entities.PlaybackStateEntity
import xplayer.xerome.xr.preferences.preference.collectAsState
import xplayer.xerome.xr.presentation.Screen
import xplayer.xerome.xr.ui.theme.spacing
import xplayer.xerome.xr.ui.utils.LocalBackStack

/**
 * The episodes of one detected series.
 *
 * @param anchorId the uri of the first episode, used to find the series again after a
 * rescan of the media library.
 */
@Serializable
data class SeriesDetailScreen(val anchorId: String) : Screen {
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val minDurationMinutes by App.graph.appearancePreferences.minDurationMinutes.collectAsState()

    var series by remember { mutableStateOf<MediaSeries?>(null) }
    var entries by remember { mutableStateOf<Map<String, MediaEntry>>(emptyMap()) }
    var states by remember { mutableStateOf<Map<String, PlaybackStateEntity>>(emptyMap()) }

    // The library is rescanned with the same filter the home screen uses, so the episode
    // list always matches what the home screen promised.
    LaunchedEffect(minDurationMinutes) {
      val access = currentMediaAccess(context)
      val (found, byId) = withContext(Dispatchers.IO) {
        if (!access.any) {
          null to emptyMap()
        } else {
          val scanned = queryDeviceMedia(context, access, minDurationMinutes * 60)
          val grouped = groupMediaFiles(scanned.map { MediaFileRef(it.uri, it.name) })
          grouped.series.firstOrNull { it.anchorId == anchorId } to
            scanned.associateBy { it.uri }
        }
      }
      series = found
      entries = byId
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
      lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
        states = App.graph.playbackStateRepository.getAll().associateBy { it.mediaUri }
      }
    }

    val current = series
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = current?.title ?: stringResource(R.string.home_series_title),
              maxLines = 1,
            )
          },
          navigationIcon = {
            IconButton(onClick = { backstack.removeLastOrNull() }) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
            }
          },
        )
      },
    ) { padding ->
      if (current == null) {
        Text(
          text = stringResource(R.string.home_series_missing),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(padding).padding(MaterialTheme.spacing.medium),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        ) {
          item {
            Text(
              text = stringResource(R.string.home_series_episode_count, current.episodeCount),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(
                start = MaterialTheme.spacing.medium,
                end = MaterialTheme.spacing.medium,
                top = MaterialTheme.spacing.small,
                bottom = MaterialTheme.spacing.smaller,
              ),
            )
          }
          items(items = current.episodes, key = { it.id }) { episode ->
            val entry = entries[episode.id]
            if (entry != null) {
              val state = states[episode.id]
              EpisodeRow(
                entry = entry,
                episodeLabel = stringResource(R.string.home_series_episode_label, episode.ordinal),
                positionSec = state?.lastPosition ?: 0,
                durationSec = state?.durationSec ?: entry.durationSec,
                onClick = { HomeScreen.playFile(entry.uri, context) },
              )
            }
          }
        }
      }
    }
  }
}
