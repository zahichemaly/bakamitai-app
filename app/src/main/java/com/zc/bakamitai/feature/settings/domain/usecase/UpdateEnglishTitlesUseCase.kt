package com.zc.bakamitai.feature.settings.domain.usecase

import com.zc.bakamitai.common.domain.repository.SettingsRepository
import org.koin.core.annotation.Factory

/** Saves the English titles switch (docs/9-anilist.md §2.6). Every screen that shows a title follows it at once. */
@Factory
class UpdateEnglishTitlesUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean): Result<Unit> = repository.setEnglishTitles(enabled)
}
