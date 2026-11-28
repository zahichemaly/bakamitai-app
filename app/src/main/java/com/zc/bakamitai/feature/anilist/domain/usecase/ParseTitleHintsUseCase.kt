package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.TitleHints
import org.koin.core.annotation.Factory

/**
 * Reads the season, year and format a SubsPlease title carries, and the title without those markers
 * (docs/9-anilist.md §4.2). Pure. The matcher also applies it to a candidate's own titles to find their season.
 */
@Factory
class ParseTitleHintsUseCase {

    operator fun invoke(title: String): TitleHints {
        val trimmed = title.trim()
        val stripped = strip(Stripped(trimmed, season = null, year = null))
        val searchTitle = stripped.text.cleanUp().ifBlank { trimmed }
        return TitleHints(
            searchTitle = searchTitle,
            fallbackTitle = fallbackOf(searchTitle),
            seasonNumber = stripped.season,
            year = stripped.year,
            format = FORMAT_MARKERS.firstOrNull { (regex, _) -> regex.containsMatchIn(trimmed) }?.second,
        )
    }

    /** Removes the markers at the end of the text, one at a time, until none is left. */
    private tailrec fun strip(current: Stripped): Stripped {
        val hit = REMOVABLE_MARKERS.firstNotNullOfOrNull { marker ->
            marker.regex.find(current.text)?.let { match -> marker to match }
        } ?: return current
        val (marker, match) = hit
        val value = marker.read(match)
        return strip(
            Stripped(
                text = current.text.removeRange(match.range).trimEnd(),
                season = if (marker.kind == MarkerKind.SEASON) current.season ?: value else current.season,
                year = if (marker.kind == MarkerKind.YEAR) current.year ?: value else current.year,
            ),
        )
    }

    private fun fallbackOf(searchTitle: String): String? {
        val fallback = searchTitle.replace(PARENTHESES, " ").substringBefore(SUBTITLE_SEPARATOR).cleanUp()
        return fallback.takeIf { it.isNotBlank() && it != searchTitle }
    }

    private fun String.cleanUp(): String = replace(WHITESPACE, " ").trim().trimEnd('-', ':', ',').trim()

    private data class Stripped(val text: String, val season: Int?, val year: Int?)

    private enum class MarkerKind { SEASON, YEAR, PART }

    private class Marker(val kind: MarkerKind, val regex: Regex, val read: (MatchResult) -> Int)

    private companion object {
        const val SUBTITLE_SEPARATOR = " - "

        val WHITESPACE = Regex("\\s+")
        val PARENTHESES = Regex("[(\\[][^)\\]]*[)\\]]")

        val ORDINAL_WORDS = mapOf("second" to 2, "third" to 3, "fourth" to 4, "fifth" to 5)
        val ROMAN = mapOf("II" to 2, "III" to 3, "IV" to 4, "V" to 5)

        /** `\s+inner$` or `\s*(inner)$`: a marker at the end, bare or in parentheses or brackets. */
        fun endOf(inner: String, ignoreCase: Boolean = true): Regex {
            val options = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            return Regex("(?:\\s+$inner|\\s*[(\\[]\\s*$inner\\s*[)\\]])$", options)
        }

        fun marker(kind: MarkerKind, inner: String, ignoreCase: Boolean = true, read: (MatchResult) -> Int) =
            Marker(kind, endOf(inner, ignoreCase), read)

        /** The text of the first capture group that took part in the match (the pattern appears twice). */
        fun MatchResult.captured(): String = groupValues.drop(1).first { it.isNotEmpty() }

        fun MatchResult.number(): Int = captured().toInt()

        val REMOVABLE_MARKERS = listOf(
            marker(MarkerKind.YEAR, "(19[6-9]\\d|20\\d{2}|2100)") { it.number() },
            marker(MarkerKind.SEASON, "S\\s?(\\d{1,2})") { it.number() },
            marker(MarkerKind.SEASON, "Season\\s+(\\d{1,2})") { it.number() },
            marker(MarkerKind.SEASON, "(\\d{1,2})(?:st|nd|rd|th)(?:\\s+Season)?") { it.number() },
            marker(MarkerKind.SEASON, "(Second|Third|Fourth|Fifth)\\s+Season") {
                ORDINAL_WORDS.getValue(it.captured().lowercase())
            },
            marker(MarkerKind.SEASON, "(II|III|IV|V)", ignoreCase = false) { ROMAN.getValue(it.captured()) },
            marker(MarkerKind.PART, "(?:Part|Cour)\\s+(\\d+)") { it.number() },
        )

        val FORMAT_MARKERS = listOf(
            endOf("(?:The\\s+)?Movie") to MediaFormat.MOVIE,
            endOf("(?:OVA|OAD)") to MediaFormat.OVA,
            endOf("(?:Special|SP)") to MediaFormat.SPECIAL,
        )
    }
}
