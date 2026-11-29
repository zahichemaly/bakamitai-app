package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.model.ScoredCandidate
import com.zc.bakamitai.feature.anilist.domain.model.TitleHints
import org.koin.core.annotation.Factory
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/**
 * Scores the search results against a show's [TitleHints] and returns the one to accept, or `null` when none is
 * good enough: a wrong season is worse than no data (docs/9-anilist.md §4.2). Pure; the weights are starting
 * values to tune on real responses.
 */
@Factory
class ScoreMatchCandidatesUseCase(private val parseHints: ParseTitleHintsUseCase) {

    operator fun invoke(hints: TitleHints, candidates: List<MatchCandidate>): ScoredCandidate? {
        val seasons = candidates.associate { it.id to seasonMarkerOf(it) }
        val ordinals = ordinalPositions(candidates, seasons)
        val ranked = candidates
            .map { candidate ->
                ScoredCandidate(
                    candidate = candidate,
                    score = score(hints, candidate, seasons.getValue(candidate.id), ordinals[candidate.id]),
                )
            }
            .sortedByDescending { it.score }
        val best = ranked.firstOrNull() ?: return null
        val runnerUp = ranked.getOrNull(1)?.score ?: 0.0
        val clearWinner = best.score - runnerUp >= ACCEPT_MARGIN || best.score >= SURE_SCORE
        return best.takeIf { best.score >= ACCEPT_SCORE && clearWinner }
    }

    private fun score(hints: TitleHints, candidate: MatchCandidate, marker: Int?, ordinal: Int?): Double {
        val search = normalize(hints.searchTitle)
        val similarity = titlesOf(candidate)
            .maxOfOrNull { dice(search, normalize(parseHints(it).searchTitle)) }
            ?: 0.0
        val total = TITLE_WEIGHT * similarity +
            seasonTerm(hints.seasonNumber, marker, ordinal) +
            yearTerm(hints.year, candidate) +
            formatTerm(hints.format, candidate.format) +
            if (candidate.status == MediaStatus.RELEASING) RELEASING_BONUS else 0.0
        return min(1.0, max(0.0, total))
    }

    private fun seasonTerm(hint: Int?, marker: Int?, ordinal: Int?): Double = when {
        hint == null -> if (marker != null && marker > 1) NO_HINT_LATER_SEASON else 0.0
        marker == hint -> SEASON_MATCH
        marker != null -> SEASON_MISMATCH
        hint > 1 -> if (ordinal == hint) ORDINAL_MATCH else UNMARKED_LATER_SEASON
        else -> 0.0
    }

    private fun yearTerm(hint: Int?, candidate: MatchCandidate): Double {
        val years = listOfNotNull(candidate.seasonYear, candidate.startYear)
        return when {
            hint == null || years.isEmpty() -> 0.0
            hint in years -> YEAR_MATCH
            else -> YEAR_MISMATCH
        }
    }

    private fun formatTerm(hint: MediaFormat?, format: MediaFormat?): Double = when {
        hint != null -> if (format == hint) FORMAT_MATCH else FORMAT_MISMATCH
        format in SIDE_FORMATS -> SIDE_FORMAT_PENALTY
        else -> 0.0
    }

    /** The season number any of the candidate's titles carries, the romaji one first. */
    private fun seasonMarkerOf(candidate: MatchCandidate): Int? =
        titlesOf(candidate).firstNotNullOfOrNull { parseHints(it).seasonNumber }

    /** For each unmarked TV entry, its place (1-based) among them by start year: the "Nth entry is season N" guess. */
    private fun ordinalPositions(candidates: List<MatchCandidate>, seasons: Map<AniListId, Int?>): Map<AniListId, Int> =
        candidates
            .filter { seasons[it.id] == null && it.format == MediaFormat.TV }
            .sortedBy { it.startYear ?: Int.MAX_VALUE }
            .mapIndexed { index, candidate -> candidate.id to index + 1 }
            .toMap()

    private fun titlesOf(candidate: MatchCandidate): List<String> =
        (listOf(candidate.titles.romaji, candidate.titles.english, candidate.titles.native) + candidate.synonyms)
            .filterNotNull()
            .filter { it.isNotBlank() }

    private companion object {
        const val ACCEPT_SCORE = 0.50
        const val ACCEPT_MARGIN = 0.05
        const val SURE_SCORE = 0.75
        const val TITLE_WEIGHT = 0.60
        const val SEASON_MATCH = 0.30
        const val SEASON_MISMATCH = -0.40
        const val UNMARKED_LATER_SEASON = -0.20
        const val ORDINAL_MATCH = 0.20
        const val NO_HINT_LATER_SEASON = -0.25
        const val YEAR_MATCH = 0.25
        const val YEAR_MISMATCH = -0.25
        const val FORMAT_MATCH = 0.15
        const val FORMAT_MISMATCH = -0.30
        const val SIDE_FORMAT_PENALTY = -0.20
        const val RELEASING_BONUS = 0.05
        val SIDE_FORMATS = setOf(MediaFormat.MOVIE, MediaFormat.SPECIAL, MediaFormat.OVA, MediaFormat.MUSIC)
    }
}

private val COMBINING_MARKS = Regex("\\p{M}+")
private val WHITESPACE = Regex("\\s+")
private const val APOSTROPHES = "'\u2019\u2018`\u00B4"

/** Lowercase, no diacritics, no apostrophes, only letters and digits (CJK kept), single spaces. */
internal fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKD)
    .replace(COMBINING_MARKS, "")
    .lowercase()
    .filterNot { it in APOSTROPHES }
    .map { if (it.isLetterOrDigit()) it else ' ' }
    .joinToString("")
    .trim()
    .replace(WHITESPACE, " ")

/** 1.0 for equal strings, else the Dice coefficient on character bigrams (0 when either is shorter than two). */
internal fun dice(a: String, b: String): Double {
    val left = a.bigrams()
    val right = b.bigrams()
    return when {
        a == b -> if (a.isEmpty()) 0.0 else 1.0
        left.isEmpty() || right.isEmpty() -> 0.0
        else -> 2.0 * sharedCount(left, right) / (left.size + right.size)
    }
}

/** How many bigrams the two lists share, each one counted once per occurrence. */
private fun sharedCount(left: List<String>, right: List<String>): Int {
    val remaining = right.toMutableList()
    return left.count { remaining.remove(it) }
}

private fun String.bigrams(): List<String> = windowed(size = 2)
