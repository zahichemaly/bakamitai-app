package com.zc.bakamitai.feature.anilist.domain

import com.zc.bakamitai.common.domain.model.AppSettings
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.repository.FakeSettingsRepository
import com.zc.bakamitai.common.domain.repository.FakeShowTitleRepository
import com.zc.bakamitai.common.domain.usecase.ObserveSettingsUseCase
import com.zc.bakamitai.common.domain.usecase.ObserveTitleOverridesUseCase
import com.zc.bakamitai.common.util.FixedClock
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.model.VisibleTitleTracker
import com.zc.bakamitai.feature.anilist.domain.repository.FakeAniListRepository
import com.zc.bakamitai.feature.anilist.domain.usecase.ParseTitleHintsUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.ResolveVisibleTitlesUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.ScoreMatchCandidatesUseCase

/**
 * The title overlay and the list pass over fakes, for the list ViewModels' tests (docs/9-anilist.md §5.3): set
 * [titles] as the AniList cache would change, [settings] to switch *English titles*, and read [aniList]'s batches.
 */
class TitleOverlayFakes(
    englishTitles: Boolean = false,
    initialTitles: Map<ShowSlug, String> = emptyMap(),
    val settings: FakeSettingsRepository = FakeSettingsRepository(AppSettings(englishTitles = englishTitles)),
) {
    val titles = FakeShowTitleRepository(initialTitles)
    val aniList = FakeAniListRepository()

    fun observeTitleOverrides() = ObserveTitleOverridesUseCase(settings, titles)

    fun resolveVisibleTitles(): ResolveVisibleTitlesUseCase {
        val parse = ParseTitleHintsUseCase()
        return ResolveVisibleTitlesUseCase(
            repository = aniList,
            observeSettings = ObserveSettingsUseCase(settings),
            tracker = VisibleTitleTracker(),
            parseHints = parse,
            scoreCandidates = ScoreMatchCandidatesUseCase(parse),
            clock = FixedClock(NOW),
        )
    }

    /** Turns *English titles* on or off, as Settings would. */
    fun setEnglishTitles(enabled: Boolean) {
        settings.settings.value = settings.settings.value.copy(englishTitles = enabled)
    }
}
