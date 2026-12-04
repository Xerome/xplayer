package xplayer.xerome.xr.ui.home

// Turns a flat list of media files into "series" (a set of consecutive episodes sharing
// one base title) and loose singles.
//
// The only signal is the file name. Two files belong to the same series when, after the
// episode marker, the season marker and the quality tags are stripped, the remaining
// titles are identical and their episode numbers are consecutive.
//
// Examples:
//  - "狂飙 第01集.mp4" / "狂飙 第02集.mp4" -> one series with two episodes
//  - "漫长的季节 第01集.mp4" / "第02集" / "第04集" -> a series of two plus a loose file,
//    because episode 3 is missing and the numbers must be consecutive
//  - "庆余年 第一季 第01集" / "庆余年 第二季 第01集" -> two series, one per season
//  - "三体.mp4" / "三体2.mp4" -> one series, the trailing digit is read as episode 2
//  - "三体 第01集.mp4" / "三体游戏 第01集.mp4" -> two series, the base titles differ

/** Identity and name of a media file, kept minimal so the rules stay framework free. */
data class MediaFileRef(val id: String, val name: String)

/** One episode of a [MediaSeries]. */
data class SeriesEpisode(val id: String, val name: String, val season: Int, val ordinal: Int)

/** A detected series: consecutive episodes that share one base title. */
data class MediaSeries(val title: String, val episodes: List<SeriesEpisode>) {
  /** Stable across rescans, so it can be used as a navigation key. */
  val anchorId: String get() = episodes.first().id

  val episodeCount: Int get() = episodes.size
}

/** Result of [groupMediaFiles]. */
data class MediaGrouping(val series: List<MediaSeries>, val loose: List<MediaFileRef>)

/** One file that might belong to a series, with the numbers the rules need. */
internal class Candidate(val file: MediaFileRef, val parsed: ParsedName) {
  /** Sort key: season first, then episode number. */
  var key: Int = 0
}

/**
 * Groups [files] into series and loose singles.
 *
 * @param files the media files, typically ordered newest first.
 */
fun groupMediaFiles(files: List<MediaFileRef>): MediaGrouping {
  val candidates = ArrayList<Candidate>(files.size)
  for (file in files) {
    val parsed = parseMediaName(file.name)
    if (parsed != null) candidates += Candidate(file, parsed)
  }

  // Files whose name carries no usable signal at all can never be grouped.
  val byBase = LinkedHashMap<String, MutableList<Candidate>>()
  for (candidate in candidates) {
    byBase.getOrPut(candidate.parsed.base) { mutableListOf() } += candidate
  }

  val series = ArrayList<MediaSeries>()
  for (members in byBase.values) {
    series += splitIntoSeries(members)
  }

  val consumed = HashSet<String>()
  for (item in series) {
    for (episode in item.episodes) consumed += episode.id
  }
  return MediaGrouping(
    series = series,
    loose = files.filter { it.id !in consumed },
  )
}

/**
 * Cuts one base-title bucket into series.
 *
 * Files are bucketed per season first, then sorted by episode number and cut wherever the
 * numbers jump by more than one: a gap means the missing episode is not on this device, so
 * the files around the gap are two different series.
 */
private fun splitIntoSeries(members: List<Candidate>): List<MediaSeries> {
  val runs = splitIntoRuns(prepareCandidates(members))
  return runs.mapNotNull { buildSeries(it) }
}

/** Sorts the members of one base-title bucket and numbers them. */
private fun prepareCandidates(members: List<Candidate>): List<Candidate> {
  val bySeason = LinkedHashMap<Int?, MutableList<Candidate>>()
  for (member in members) {
    bySeason.getOrPut(member.parsed.season) { mutableListOf() } += member
  }

  val keyed = ArrayList<Candidate>()
  for ((season, group) in bySeason) {
    // A file without an episode number is the first episode, unless the bucket already
    // spells out episode one.
    val hasExplicitFirst = group.any { it.parsed.ordinal == 1 }
    for (member in group) {
      if (member.parsed.ordinal == null && !hasExplicitFirst) {
        member.parsed.ordinal = 1
      }
      member.key = (season ?: 0) * 1000 + (member.parsed.ordinal ?: -1)
    }
    keyed += group.filter { it.parsed.ordinal != null }
  }
  keyed.sortBy { it.key }
  return keyed
}

/** Cuts the numbered candidates wherever the episode numbers jump by more than one. */
private fun splitIntoRuns(keyed: List<Candidate>): List<List<Candidate>> {
  val runs = ArrayList<MutableList<Candidate>>()
  for (candidate in keyed) {
    val previous = runs.lastOrNull()?.lastOrNull()
    val continues = previous != null &&
      previous.parsed.season == candidate.parsed.season &&
      candidate.key - previous.key in 0..1
    if (continues) {
      runs.last() += candidate
    } else {
      runs += mutableListOf(candidate)
    }
  }
  return runs
}

/** Builds a series out of one run, or null when the run holds a single episode. */
private fun buildSeries(run: List<Candidate>): MediaSeries? {
  if (run.distinctBy { it.key }.size < 2) return null
  val season = run.first().parsed.season
  val title = run.groupingBy { it.parsed.title }.eachCount().maxByOrNull { it.value }?.key
    ?: run.first().parsed.title
  val displayTitle = if (season != null && season > 0) {
    "$title · 第${seasonLabel(season)}季"
  } else {
    title
  }
  return MediaSeries(
    title = displayTitle,
    episodes = run.map {
      SeriesEpisode(
        id = it.file.id,
        name = it.file.name,
        season = season ?: 0,
        ordinal = it.parsed.ordinal ?: 0,
      )
    },
  )
}
