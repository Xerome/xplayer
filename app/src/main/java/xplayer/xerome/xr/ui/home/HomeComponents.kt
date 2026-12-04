package xplayer.xerome.xr.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xplayer.xerome.xr.R
import xplayer.xerome.xr.ui.theme.spacing

/** Poster shape used by every cover on the home screen. */
private val PosterShape = RoundedCornerShape(8.dp)

/** Loads (and caches) the poster of a media entry. */
@Composable
fun rememberThumbnail(entry: MediaEntry): Bitmap? {
  val context = LocalContext.current
  return produceState<Bitmap?>(initialValue = null, entry.uri) {
    value = withContext(Dispatchers.IO) { loadThumbnail(context, entry) }
  }.value
}

/** A thin bar that shows how much of something was already watched. */
@Composable
fun ThinProgressBar(fraction: Float, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(3.dp)
      .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(fraction.coerceIn(0f, 1f))
        .height(3.dp)
        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
    )
  }
}

/**
 * Poster of one card.
 *
 * The progress badge sits in the bottom left corner, the duration in the bottom right one,
 * so both can be shown at the same time.
 */
@Composable
private fun Poster(
  entry: MediaEntry,
  modifier: Modifier = Modifier,
  icon: ImageVector = Icons.Default.Movie,
  badge: String? = null,
  showDuration: Boolean = true,
) {
  Box(
    modifier = modifier
      .aspectRatio(16f / 9f)
      .clip(PosterShape)
      .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center,
  ) {
    val thumbnail = rememberThumbnail(entry)
    if (thumbnail != null) {
      Image(
        bitmap = thumbnail.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (badge != null) {
      Text(
        text = badge,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(4.dp)
          .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(3.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp),
      )
    }
    if (showDuration && entry.durationSec > 0) {
      Text(
        text = formatDuration(entry.durationSec),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(4.dp)
          .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(3.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp),
      )
    }
  }
}

/** One card of the home grids, shown when the grid has more than one column. */
@Composable
fun MediaCard(card: MediaCardModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .clickable(onClick = onClick)
      .padding(MaterialTheme.spacing.smaller),
  ) {
    Poster(
      entry = card.cover,
      modifier = Modifier.fillMaxWidth(),
      icon = card.icon(),
      badge = card.badge,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = card.title,
      style = MaterialTheme.typography.bodySmall,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(3.dp))
    ThinProgressBar(fraction = card.progress)
  }
}

/**
 * One card of the home grids, shown as a wide row with a poster on the left. This is what
 * a grid with a single column renders, so the poster stays visible in "list" mode as well.
 */
@Composable
fun MediaRowCard(card: MediaCardModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Poster(
      entry = card.cover,
      modifier = Modifier.width(120.dp),
      icon = card.icon(),
      badge = card.badge,
      showDuration = false,
    )
    Spacer(Modifier.width(MaterialTheme.spacing.medium))
    Column(Modifier.weight(1f)) {
      Text(
        text = card.title,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (card.episodeCount > 0) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = stringResource(
            R.string.home_series_progress,
            card.watchedEpisodes,
            card.episodeCount,
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      } else if (card.subtitle != null) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = card.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(6.dp))
      ThinProgressBar(fraction = card.progress)
    }
  }
}

/** The icon shown when a card has no poster. */
private fun MediaCardModel.icon(): ImageVector = when {
  episodeCount > 0 -> Icons.Default.Tv
  isVideo -> Icons.Default.Movie
  else -> Icons.Default.Audiotrack
}

/** Renders a card with the layout that matches the current column count. */
@Composable
fun HomeCard(card: MediaCardModel, singleColumn: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  if (singleColumn) {
    MediaRowCard(card = card, onClick = onClick, modifier = modifier)
  } else {
    MediaCard(card = card, onClick = onClick, modifier = modifier)
  }
}

/** Shown when the app may not read the media library yet. */
@Composable
fun PermissionCard(onGrant: () -> Unit, onBrowse: () -> Unit, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .padding(MaterialTheme.spacing.medium),
  ) {
    Column(Modifier.padding(MaterialTheme.spacing.medium)) {
      Text(
        text = stringResource(R.string.home_permission_title),
        style = MaterialTheme.typography.titleSmall,
      )
      Spacer(Modifier.height(MaterialTheme.spacing.smaller))
      Text(
        text = stringResource(R.string.home_permission_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(MaterialTheme.spacing.medium))
      Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller)) {
        Button(onClick = onGrant) {
          Text(stringResource(R.string.home_permission_grant))
        }
        Button(onClick = onBrowse) {
          Text(stringResource(R.string.home_open_file_picker))
        }
      }
    }
  }
}

/** Placeholder for a grid that has nothing to show. */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier.padding(
      start = MaterialTheme.spacing.medium,
      end = MaterialTheme.spacing.medium,
      top = MaterialTheme.spacing.large,
      bottom = MaterialTheme.spacing.large,
    ),
  )
}

/** One episode inside the series detail screen. */
@Composable
fun EpisodeRow(
  entry: MediaEntry,
  episodeLabel: String,
  positionSec: Int,
  durationSec: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Poster(entry = entry, modifier = Modifier.width(120.dp))
    Spacer(Modifier.width(MaterialTheme.spacing.medium))
    Column(Modifier.weight(1f)) {
      Text(
        text = episodeLabel,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = entry.name,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(6.dp))
      ThinProgressBar(
        fraction = if (durationSec > 0) {
          positionSec.toFloat() / durationSec
        } else {
          0f
        },
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (durationSec > 0) {
          "${formatDuration(positionSec)} / ${formatDuration(durationSec)}"
        } else {
          formatDuration(positionSec)
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
