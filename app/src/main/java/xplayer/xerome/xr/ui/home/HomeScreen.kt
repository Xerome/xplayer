package xplayer.xerome.xr.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.github.k1rakishou.fsaf.FileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import xplayer.xerome.xr.App
import xplayer.xerome.xr.R
import xplayer.xerome.xr.database.entities.PlaybackStateEntity
import xplayer.xerome.xr.preferences.preference.collectAsState
import xplayer.xerome.xr.presentation.Screen
import xplayer.xerome.xr.ui.player.PlayerActivity
import xplayer.xerome.xr.ui.preferences.PreferencesScreen
import xplayer.xerome.xr.ui.theme.spacing
import xplayer.xerome.xr.ui.utils.LocalBackStack

/** The two tabs of the home screen. */
private enum class HomeTab(val titleRes: Int, val icon: ImageVector) {
  AllMedia(R.string.home_tab_all_media, Icons.Default.VideoLibrary),
  History(R.string.home_tab_history, Icons.Default.History),
}

@Serializable
object HomeScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val gridColumns by App.graph.appearancePreferences.gridColumns.collectAsState()
    val listMode by App.graph.appearancePreferences.listMode.collectAsState()
    val minDurationMinutes by App.graph.appearancePreferences.minDurationMinutes.collectAsState()

    // One grid drives both tabs: "list" is just a grid with a single column, which still
    // shows posters next to the text.
    val columnCount = if (listMode) 1 else gridColumns.count
    val gridCells = remember(columnCount) {
      if (columnCount <= 0) GridCells.Adaptive(minSize = 150.dp) else GridCells.Fixed(columnCount)
    }
    val singleColumn = columnCount == 1

    var access by remember { mutableStateOf(currentMediaAccess(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.RequestMultiplePermissions(),
    ) { access = currentMediaAccess(context) }

    LaunchedEffect(Unit) {
      if (!access.any) permissionLauncher.launch(mediaPermissionsForSdk())
    }

    val library = rememberLibrary(access = access, minDurationMinutes = minDurationMinutes)
    val mediaById = remember(library.media) { library.media.associateBy { it.uri } }
    val mediaUris = remember(mediaById) { mediaById.keys }
    val history = rememberPlaybackStates(mediaUris)

    val libraryCards = remember(library.grouping, mediaById, history.states) {
      buildLibraryCards(library.grouping, mediaById, history.states)
    }
    val historyCards = remember(history.recent, mediaById) {
      buildHistoryCards(history.recent, mediaById)
    }

    val fileManager = FileManager(context)
    val directoryPicker = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocumentTree(),
    ) { picked ->
      openPickedDirectory(
        uri = picked,
        context = context,
        fileManager = fileManager,
        backstack = backstack,
      )
    }

    val pagerState = rememberPagerState(pageCount = { HomeTab.entries.size })
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(HomeTab.AllMedia) }

    // Swiping the page changes the highlighted tab as well.
    LaunchedEffect(pagerState) {
      snapshotFlow { pagerState.currentPage }.collect { page ->
        selectedTab = HomeTab.entries.getOrElse(page) { HomeTab.AllMedia }
      }
    }

    Scaffold(
      topBar = {
        HomeTopBar(
          listMode = listMode,
          onToggleLayout = { App.graph.appearancePreferences.listMode.set(!listMode) },
          onOpenPicker = { directoryPicker.launch(null) },
          onOpenSettings = { backstack.add(PreferencesScreen) },
        )
      },
      bottomBar = {
        HomeTabBar(
          selected = selectedTab,
          onSelect = { tab ->
            selectedTab = tab
            scope.launch {
              pagerState.animateScrollToPage(tab.ordinal)
            }
          },
        )
      },
    ) { padding ->
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) { page ->
        when (HomeTab.entries.getOrElse(page) { HomeTab.AllMedia }) {
          HomeTab.AllMedia -> AllMediaPage(
            cards = libraryCards,
            scanning = library.scanning,
            hasAccess = access.any,
            columns = gridCells,
            singleColumn = singleColumn,
            onGrant = { permissionLauncher.launch(mediaPermissionsForSdk()) },
            onBrowse = { directoryPicker.launch(null) },
            onCardClick = { card ->
              val anchor = card.seriesAnchor
              if (anchor != null) {
                backstack.add(SeriesDetailScreen(anchor))
              } else {
                playFile(card.uri, context)
              }
            },
          )

          HomeTab.History -> HistoryPage(
            cards = historyCards,
            columns = gridCells,
            singleColumn = singleColumn,
            onCardClick = { card -> playFile(card.uri, context) },
          )
        }
      }
    }
  }

  fun playFile(filepath: String, context: Context) {
    val i = Intent(Intent.ACTION_VIEW, filepath.toUri())
    i.setClass(context, PlayerActivity::class.java)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(i)
  }
}

/** The scanned media library, already split into series and loose files. */
private class LibraryState(val media: List<MediaEntry>, val grouping: MediaGrouping, val scanning: Boolean)

/** Everything that was played before, newest first, plus a lookup by uri. */
private class PlaybackHistory(val recent: List<PlaybackStateEntity>, val states: Map<String, PlaybackStateEntity>)

/** Scans the media library and groups the result into series. */
@Composable
private fun rememberLibrary(access: MediaAccess, minDurationMinutes: Int): LibraryState {
  val context = LocalContext.current
  var media by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
  var grouping by remember { mutableStateOf(MediaGrouping(emptyList(), emptyList())) }
  var scanning by remember { mutableStateOf(false) }

  LaunchedEffect(access, minDurationMinutes) {
    if (!access.any) {
      media = emptyList()
      grouping = MediaGrouping(emptyList(), emptyList())
      return@LaunchedEffect
    }
    scanning = true
    val (entries, grouped) = withContext(Dispatchers.IO) {
      val entries = queryDeviceMedia(context, access, minDurationMinutes * 60)
      entries to groupMediaFiles(entries.map { MediaFileRef(it.uri, it.name) })
    }
    media = entries
    grouping = grouped
    scanning = false
  }
  return LibraryState(media, grouping, scanning)
}

/**
 * Reads the stored playback states, refreshed whenever the screen comes back to front.
 *
 * Entries whose file is gone from the device are dropped, so the history never shows a
 * record that cannot be opened any more.
 */
@Composable
private fun rememberPlaybackStates(mediaUris: Set<String>): PlaybackHistory {
  val context = LocalContext.current
  var recent by remember { mutableStateOf<List<PlaybackStateEntity>>(emptyList()) }
  var states by remember { mutableStateOf<Map<String, PlaybackStateEntity>>(emptyMap()) }

  val lifecycleOwner = LocalLifecycleOwner.current
  LaunchedEffect(lifecycleOwner, mediaUris) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      val all = App.graph.playbackStateRepository.getAll()
      states = all.associateBy { it.mediaUri }
      recent = withContext(Dispatchers.IO) {
        all.filter { it.mediaUri in mediaUris || mediaExists(context, it.mediaUri) }
          .sortedByDescending { it.lastPlayedAt }
      }
    }
  }
  return PlaybackHistory(recent, states)
}

/** Opens the folder the user picked in the system file browser. */
private fun openPickedDirectory(
  uri: Uri?,
  context: Context,
  fileManager: FileManager,
  backstack: NavBackStack<NavKey>,
) {
  if (uri == null) return
  runCatching {
    context.contentResolver.takePersistableUriPermission(
      uri,
      Intent.FLAG_GRANT_READ_URI_PERMISSION,
    )
  }
  backstack.add(FilePickerScreen(fileManager.fromUri(uri)!!.getFullPath()))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
  listMode: Boolean,
  onToggleLayout: () -> Unit,
  onOpenPicker: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  TopAppBar(
    // Logo and name share one title slot: a navigationIcon would reserve ~48dp of fixed
    // width no matter how small the image is.
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(id = R.drawable.ic_launcher_foreground),
          contentDescription = "app_logo",
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.smaller))
        Text(
          text = stringResource(id = R.string.app_name),
          style = MaterialTheme.typography.titleMedium,
        )
      }
    },
    actions = {
      IconButton(onClick = onToggleLayout) {
        Icon(
          imageVector = if (listMode) {
            Icons.Default.GridView
          } else {
            Icons.AutoMirrored.Filled.ViewList
          },
          contentDescription = stringResource(R.string.home_toggle_layout),
        )
      }
      IconButton(onClick = onOpenPicker) {
        Icon(
          Icons.Default.FolderOpen,
          contentDescription = stringResource(R.string.home_open_file_picker),
        )
      }
      IconButton(onClick = onOpenSettings) {
        Icon(Icons.Default.Settings, null)
      }
    },
  )
}

/** The two tabs at the bottom of the screen; they mirror the swipeable pages. */
@Composable
private fun HomeTabBar(selected: HomeTab, onSelect: (HomeTab) -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .padding(
        start = MaterialTheme.spacing.medium,
        end = MaterialTheme.spacing.medium,
        top = MaterialTheme.spacing.small,
        bottom = MaterialTheme.spacing.small,
      ),
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    for (tab in HomeTab.entries) {
      HomeTabButton(
        label = stringResource(tab.titleRes),
        icon = tab.icon,
        selected = tab == selected,
        onClick = { onSelect(tab) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

/** One button of the tab bar. */
@Composable
private fun HomeTabButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val background = if (selected) {
    MaterialTheme.colorScheme.secondaryContainer
  } else {
    MaterialTheme.colorScheme.surfaceVariant
  }
  val foreground = if (selected) {
    MaterialTheme.colorScheme.onSecondaryContainer
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(background)
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp, horizontal = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = foreground,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = foreground,
        maxLines = 1,
      )
    }
  }
}
