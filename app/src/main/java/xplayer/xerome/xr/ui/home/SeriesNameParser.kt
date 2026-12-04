package xplayer.xerome.xr.ui.home

// Reads the parts out of a media file name that the series grouping rules need.
//
// The name is reduced to three pieces:
//  - the season, e.g. "第二季" -> 2
//  - the episode number, e.g. "第01集" -> 1, "S01E02" -> 2, "Part 3" -> 3
//  - the remaining title, e.g. "狂飙 1080P" -> "狂飙"
//
// Everything else - quality tags, language tags, separators - is noise and removed.

/** The parts of a file name the grouping rules care about. */
internal class ParsedName(
  /** Title without any episode/season marker, used to bucket candidate series. */
  val base: String,
  /** Season number, null when the name does not mention one. */
  val season: Int?,
  /** Episode number, null when the name does not mention one. */
  var ordinal: Int?,
  /** Title shown to the user, without the episode marker. */
  val title: String,
)

/** Season and episode markers stripped off a file name. */
private class NameMarkers(val season: Int?, val ordinal: Int?, val text: String)

private val SEASON_RE = Regex("""第\s*([0-9０-９]+|[零〇一二两三四五六七八九十百千]+)\s*季""")

private val EPISODE_RES = listOf(
  Regex("""第\s*([0-9０-９]+|[零〇一二两三四五六七八九十百千]+)\s*[集话期篇幕回部卷]"""),
  Regex("""(?i)\bS(\d{1,2})E(\d{1,3})\b"""),
  Regex("""(?i)\bEP?(\d{1,3})\b"""),
  Regex("""(?i)\b(?:part|vol|volume|chapter|ch)[ .]?(\d{1,3})\b"""),
)

/** Quality / language / edition tags that carry no identity. */
private val NOISE_TAGS = listOf(
  "1080p", "1080i", "720p", "480p", "2160p", "4k", "hdr", "hevc", "x264", "x265",
  "web-dl", "webrip", "bluray", "bdrip", "hdtv", "dvdrip", "remux", "h265",
  "中文字幕", "高清", "超清", "标清", "蓝光", "原盘", "中字", "日语", "国语", "粤语",
  "英语", "完整版", "未删减", "修复版", "重制版", "高码", "重置版", "收藏版", "典藏版",
)

private val NOISE_RE = Regex(
  NOISE_TAGS.joinToString("|") { Regex.escape(it) },
  RegexOption.IGNORE_CASE,
)

private val TRAILING_DIGITS_RE = Regex("""\d+$""")

private val TRAILING_DIGITS_AT_END_RE = Regex("""\d+\s*$""")

private val SEPARATOR_RE = Regex("""[\s._\-]+""")

private val CN_DIGITS = mapOf(
  '零' to 0, '〇' to 0, '一' to 1, '二' to 2, '两' to 2, '三' to 3, '四' to 4,
  '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9,
)

private val CN_UNITS = mapOf('十' to 10, '百' to 100, '千' to 1000)

private val CN_DIGIT_CHARS = listOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九")

/**
 * Reads a Chinese numeral such as 十二 or 二十. Returns null when the text is not a
 * numeral at all.
 */
private fun cnToInt(text: String): Int? {
  val trimmed = text.trim()
  return when {
    trimmed.isEmpty() -> null
    trimmed.all { it in '0'..'9' } -> trimmed.toIntOrNull()
    else -> parseChineseNumeral(trimmed)
  }
}

private fun parseChineseNumeral(text: String): Int? {
  if (!text.all { it in CN_DIGITS || it in CN_UNITS }) return null
  var section = 0
  var number = 0
  for (ch in text) {
    val digit = CN_DIGITS[ch]
    if (digit != null) {
      number = digit
    } else {
      section += (if (number == 0) 1 else number) * (CN_UNITS[ch] ?: 0)
      number = 0
    }
  }
  return section + number
}

/** Renders a season number as a Chinese numeral, e.g. 2 -> 二. */
private fun cnNumeral(value: Int): String = when {
  value < 0 -> value.toString()

  value < 10 -> CN_DIGIT_CHARS[value]

  value < 20 -> "十" + if (value % 10 == 0) "" else CN_DIGIT_CHARS[value % 10]

  value < 100 -> CN_DIGIT_CHARS[value / 10] + "十" +
    if (value % 10 == 0) "" else CN_DIGIT_CHARS[value % 10]

  else -> value.toString()
}

/** Folds full width digits into ASCII so they can be parsed like normal ones. */
private fun normalizeDigits(text: String): String {
  val builder = StringBuilder(text.length)
  for (ch in text) {
    builder.append(if (ch in '０'..'９') '0' + (ch - '０') else ch)
  }
  return builder.toString()
}

/** The file name without its extension, when it clearly has one. */
private fun stemOf(rawName: String): String {
  val dot = rawName.lastIndexOf('.')
  return if (dot > rawName.length - 6) rawName.substring(0, dot) else rawName
}

/** Removes the season and episode markers from a file name. */
private fun stripMarkers(rawName: String): NameMarkers {
  var text = normalizeDigits(stemOf(rawName))
  var season: Int? = null
  var ordinal: Int? = null

  val seasonMatch = SEASON_RE.find(text)
  if (seasonMatch != null) {
    season = cnToInt(seasonMatch.groupValues[1])
    text = text.substring(0, seasonMatch.range.first) + " " + text.substring(seasonMatch.range.last + 1)
  }

  val found = EPISODE_RES.withIndex().firstNotNullOfOrNull { (index, pattern) ->
    pattern.find(text)?.let { index to it }
  }
  if (found != null) {
    val (index, match) = found
    if (index == 1) {
      // S01E02 carries both numbers.
      season = match.groupValues[1].toIntOrNull()
      ordinal = match.groupValues[2].toIntOrNull()
    } else {
      ordinal = cnToInt(match.groupValues[1])
    }
    text = text.substring(0, match.range.first) + " " + text.substring(match.range.last + 1)
  }
  return NameMarkers(season, ordinal, text)
}

/** The title without episode markers, plus the trailing number read as an episode. */
private fun splitTrailingNumber(cleaned: String): Pair<String, Int?> {
  val base = cleaned.filter { it.isLetterOrDigit() }
  return TRAILING_DIGITS_RE.find(base)
    ?.takeIf { base.length > it.value.length }
    ?.let { base.substring(0, it.range.first) to it.value.toIntOrNull() }
    ?: (base to null)
}

/** The title shown to the user. */
private fun buildTitle(cleaned: String, fallback: String): String {
  val withoutTrailing = cleaned.replace(TRAILING_DIGITS_AT_END_RE, "")
  val normalized = withoutTrailing.replace(SEPARATOR_RE, " ").trim()
  return normalized.ifEmpty { fallback }
}

/**
 * Splits a file name into the parts the grouping rules care about.
 *
 * @return null when the name carries no usable title at all.
 */
internal fun parseMediaName(rawName: String): ParsedName? {
  val markers = stripMarkers(rawName)
  val cleaned = NOISE_RE.replace(markers.text, " ")
  val (base, sequence) = splitTrailingNumber(cleaned)
  return if (base.isEmpty()) {
    null
  } else {
    ParsedName(
      base = base,
      season = markers.season,
      ordinal = markers.ordinal ?: sequence,
      title = buildTitle(cleaned, base),
    )
  }
}

/** The Chinese numeral of a season, e.g. 2 -> 二. */
internal fun seasonLabel(season: Int): String = cnNumeral(season)
