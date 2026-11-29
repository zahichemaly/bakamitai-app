package com.zc.bakamitai.common.domain.usecase

import com.zc.bakamitai.common.domain.model.AppSettings
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.repository.FakeSettingsRepository
import com.zc.bakamitai.common.domain.repository.FakeShowTitleRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetTitleOverridesUseCaseTest {

    private val slug = ShowSlug("frieren")
    private val settings = FakeSettingsRepository()
    private val titles = FakeShowTitleRepository(mapOf(slug to "Frieren"))
    private val useCase = GetTitleOverridesUseCase(settings, titles)

    @Test
    fun `off gives no overrides`() = runTest {
        assertEquals(TitleOverrides(), useCase())
    }

    @Test
    fun `on gives the English titles`() = runTest {
        settings.settings.value = AppSettings(englishTitles = true)

        assertEquals(TitleOverrides(true, mapOf(slug to "Frieren")), useCase())
    }
}
