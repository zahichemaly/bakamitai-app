package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import com.zc.bakamitai.feature.anilist.domain.model.ScoredCandidate
import com.zc.bakamitai.feature.anilist.domain.model.TitleHints
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import org.koin.core.annotation.Factory

/**
 * Finds a show's AniList entry for Details: search by the title without its markers, score, and accept or not
 * (docs/9-anilist.md §4.2). When the first search finds nothing acceptable, one more search runs with the
 * fallback title. The result is saved either way, so a show costs at most two searches per week of failure.
 * Returns the id, or `null` for "no match".
 */
@Factory
class ResolveAniListMatchUseCase(
    private val repository: AniListRepository,
    private val parseHints: ParseTitleHintsUseCase,
    private val scoreCandidates: ScoreMatchCandidatesUseCase,
) {

    suspend operator fun invoke(slug: ShowSlug, title: String): Result<AniListId?> {
        val hints = parseHints(title)
        val first = search(hints.searchTitle, hints).getOrElse { return Result.failure(it) }
        val accepted = first ?: searchFallback(hints).getOrElse { return Result.failure(it) }
        return repository.saveMatches(listOf(MatchResult(slug, accepted?.candidate, accepted?.score)))
            .map { accepted?.candidate?.id }
    }

    private suspend fun searchFallback(hints: TitleHints): Result<ScoredCandidate?> =
        hints.fallbackTitle?.let { search(it, hints) } ?: Result.success(null)

    private suspend fun search(query: String, hints: TitleHints): Result<ScoredCandidate?> =
        repository.searchCandidates(query).map { candidates -> scoreCandidates(hints, candidates) }
}
