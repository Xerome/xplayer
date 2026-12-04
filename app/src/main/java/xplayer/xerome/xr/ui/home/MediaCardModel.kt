package xplayer.xerome.xr.ui.home

import xplayer.xerome.xr.database.entities.PlaybackStateEntity

/**
 * One card of the home grids.
 *
 * Both tabs render the same card, so a series and a single movie look alike and the
 * "All media" grid can mix them freely.
 *
 * @param key stable identity for the lazy grid.
 * @param title the line under the poster.
 * @param cover the entry whose poster represents the card.
 * @param subtitle the second line, only used by the wide single column layout.
 * @param badge short progress text drawn on the poster, e.g. "3/12" or "41%".
 * @param progress how much of the card was watched, 0..1.
 * @param isVideo false for an audio file, which has no poster.
 * @param seriesAnchor set for a series: the anchor that opens its episode list.
 * @param uri the file to play when [seriesAnchor] is null.
 * @param watchedEpisodes how many episodes of a series were already started.
 * @param episodeCount how many episodes the series has, 0 for a single file.
 */
data class MediaCardModel(
  val key: String,
  val title: String,
  val cover: MediaEntry,
  val subtitle: String? = null,
  val badge: String? = null,
  val progress: Float = 0f,
  val isVideo: Boolean = true,
  val seriesAnchor: String? = null,
  val uri: String = "",
  val watchedEpisodes: Int = 0,
  val episodeCount: Int = 0,
)

/**
 * Builds the cards of the "All media" tab.
 *
 * Series keep their own card, everything else is shown as a single file, but both use the
 * very same layout so the grid looks uniform.
 */
fun buildLibraryCards(
  grouping: MediaGrouping,
  mediaById: Map<String, MediaEntry>,
  states: Map<String, PlaybackStateEntity>,
): List<MediaCardModel> {
  val cards = ArrayList<Pair<Long, MediaCardModel>>()

  for (series in grouping.series) {
    val members = series.episodes.mapNotNull { mediaById[it.id] }
    if (members.isEmpty()) continue
    val watched = series.episodes.count { (states[it.id]?.lastPosition ?: 0) > 0 }
    val card = MediaCardModel(
      key = "series-${series.anchorId}",
      title = series.title,
      cover = members.first(),
      badge = "$watched/${series.episodeCount}",
      progress = watched.toFloat() / series.episodeCount,
      seriesAnchor = series.anchorId,
      watchedEpisodes = watched,
      episodeCount = series.episodeCount,
    )
    cards += members.maxOf { it.lastModified } to card
  }

  for (ref in grouping.loose) {
    val entry = mediaById[ref.id] ?: continue
    val state = states[entry.uri]
    val duration = if ((state?.durationSec ?: 0) > 0) state!!.durationSec else entry.durationSec
    val fraction = watchedFraction(state?.lastPosition ?: 0, duration)
    val card = MediaCardModel(
      key = "single-${entry.uri}",
      title = entry.name,
      cover = entry,
      subtitle = mediaSubtitle(entry),
      badge = percentBadge(fraction),
      progress = fraction,
      isVideo = entry.isVideo,
      uri = entry.uri,
    )
    cards += entry.lastModified to card
  }

  return cards.sortedByDescending { it.first }.map { it.second }
}

/** Builds the cards of the "Watch history" tab, newest first. */
fun buildHistoryCards(recent: List<PlaybackStateEntity>, mediaById: Map<String, MediaEntry>): List<MediaCardModel> {
  val cards = ArrayList<MediaCardModel>(recent.size)
  for (state in recent) {
    val cover = mediaById[state.mediaUri] ?: entryFromState(state)
    val duration = if (state.durationSec > 0) state.durationSec else cover.durationSec
    val fraction = watchedFraction(state.lastPosition, duration)
    cards += MediaCardModel(
      key = "history-${state.mediaUri}",
      title = state.mediaTitle.ifBlank { cover.name },
      cover = cover,
      subtitle = "${formatDuration(state.lastPosition)} / ${formatDuration(duration)}",
      badge = percentBadge(fraction),
      progress = fraction,
      isVideo = cover.isVideo,
      uri = state.mediaUri,
    )
  }
  return cards
}

/** How much of a file was watched, 0..1. */
fun watchedFraction(positionSec: Int, durationSec: Int): Float = if (durationSec <= 0) {
  0f
} else {
  (positionSec.toFloat() / durationSec).coerceIn(0f, 1f)
}

/** The percentage shown on a single file card, null while nothing was watched. */
fun percentBadge(fraction: Float): String? = if (fraction <= 0f) {
  null
} else {
  "${(fraction * 100).toInt()}%"
}

/** Duration, size and folder of one file, used as the subtitle of the wide layout. */
private fun mediaSubtitle(entry: MediaEntry): String = buildString {
  append(formatDuration(entry.durationSec))
  val size = formatSize(entry.sizeBytes)
  if (size.isNotEmpty()) append("  ·  ").append(size)
  if (entry.folder.isNotBlank()) append("  ·  ").append(entry.folder)
}
