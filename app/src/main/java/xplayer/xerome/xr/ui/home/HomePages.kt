package xplayer.xerome.xr.ui.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import xplayer.xerome.xr.R
import xplayer.xerome.xr.ui.theme.spacing

/**
 * The "All media" tab.
 *
 * Everything the device holds lives in one grid: detected series keep their own card,
 * single movies are shown with the very same layout.
 */
@Composable
fun AllMediaPage(
  cards: List<MediaCardModel>,
  scanning: Boolean,
  hasAccess: Boolean,
  columns: GridCells,
  singleColumn: Boolean,
  onGrant: () -> Unit,
  onBrowse: () -> Unit,
  onCardClick: (MediaCardModel) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyVerticalGrid(
    columns = columns,
    modifier = modifier.fillMaxSize(),
    contentPadding = gridContentPadding(),
  ) {
    if (!hasAccess) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        PermissionCard(onGrant = onGrant, onBrowse = onBrowse)
      }
    }
    if (hasAccess && cards.isEmpty() && !scanning) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHint(stringResource(R.string.home_library_empty))
      }
    }
    items(items = cards, key = { it.key }) { card ->
      HomeCard(card = card, singleColumn = singleColumn, onClick = { onCardClick(card) })
    }
  }
}

/** The "Watch history" tab: everything that was played before, newest first. */
@Composable
fun HistoryPage(
  cards: List<MediaCardModel>,
  columns: GridCells,
  singleColumn: Boolean,
  onCardClick: (MediaCardModel) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyVerticalGrid(
    columns = columns,
    modifier = modifier.fillMaxSize(),
    contentPadding = gridContentPadding(),
  ) {
    if (cards.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHint(stringResource(R.string.home_history_empty))
      }
    }
    items(items = cards, key = { it.key }) { card ->
      HomeCard(card = card, singleColumn = singleColumn, onClick = { onCardClick(card) })
    }
  }
}

/** Padding used by both tab grids. */
@Composable
private fun gridContentPadding(): PaddingValues = PaddingValues(
  start = MaterialTheme.spacing.smaller,
  end = MaterialTheme.spacing.smaller,
  top = MaterialTheme.spacing.small,
  bottom = MaterialTheme.spacing.large,
)
