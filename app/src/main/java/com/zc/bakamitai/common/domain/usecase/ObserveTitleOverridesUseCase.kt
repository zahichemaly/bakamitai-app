package com.zc.bakamitai.common.domain.usecase

import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.repository.SettingsRepository
import com.zc.bakamitai.common.domain.repository.ShowTitleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

/**
 * The [TitleOverrides] every title-showing screen follows: empty while the English titles setting is off, else the
 * cached English titles. A change that leaves the result equal doesn't re-emit, so lists don't re-render for it.
 */
@Factory
class ObserveTitleOverridesUseCase(
    private val settings: SettingsRepository,
    private val titles: ShowTitleRepository,
) {
    operator fun invoke(): Flow<TitleOverrides> {
        val enabled = settings.observeSettings().map { it.englishTitles }.distinctUntilChanged()
        return combine(enabled, titles.observeEnglishTitles()) { isEnabled, english ->
            TitleOverrides(isEnabled = isEnabled, titles = if (isEnabled) english else emptyMap())
        }.distinctUntilChanged()
    }
}
