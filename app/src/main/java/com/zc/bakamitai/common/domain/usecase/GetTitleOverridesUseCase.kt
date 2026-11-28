package com.zc.bakamitai.common.domain.usecase

import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.repository.SettingsRepository
import com.zc.bakamitai.common.domain.repository.ShowTitleRepository
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/** The [TitleOverrides] right now, for one-shot readers such as a notification (docs/9-anilist.md §4.7). */
@Factory
class GetTitleOverridesUseCase(
    private val settings: SettingsRepository,
    private val titles: ShowTitleRepository,
) {
    suspend operator fun invoke(): TitleOverrides {
        val isEnabled = settings.observeSettings().first().englishTitles
        return TitleOverrides(isEnabled = isEnabled, titles = if (isEnabled) titles.getEnglishTitles() else emptyMap())
    }
}
