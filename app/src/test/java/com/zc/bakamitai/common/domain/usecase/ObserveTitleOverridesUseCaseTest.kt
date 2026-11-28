package com.zc.bakamitai.common.domain.usecase

import app.cash.turbine.test
import com.zc.bakamitai.common.domain.model.AppSettings
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.repository.FakeSettingsRepository
import com.zc.bakamitai.common.domain.repository.FakeShowTitleRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveTitleOverridesUseCaseTest {

    private val slug = ShowSlug("frieren")
    private val settings = FakeSettingsRepository()
    private val titles = FakeShowTitleRepository(mapOf(slug to "Frieren"))
    private val useCase = ObserveTitleOverridesUseCase(settings, titles)

    @Test
    fun `the switch off gives an empty map`() = runTest {
        useCase().test {
            assertEquals(TitleOverrides(isEnabled = false), awaitItem())
        }
    }

    @Test
    fun `the switch on gives the English titles and follows both sources`() = runTest {
        settings.settings.value = AppSettings(englishTitles = true)

        useCase().test {
            assertEquals(TitleOverrides(true, mapOf(slug to "Frieren")), awaitItem())

            titles.titles.value = mapOf(slug to "Frieren", ShowSlug("b") to "B")
            assertEquals(TitleOverrides(true, mapOf(slug to "Frieren", ShowSlug("b") to "B")), awaitItem())

            settings.settings.value = AppSettings(englishTitles = false)
            assertEquals(TitleOverrides(false), awaitItem())
        }
    }

    @Test
    fun `an equal result is not emitted again`() = runTest {
        settings.settings.value = AppSettings(englishTitles = true)

        useCase().test {
            awaitItem()
            titles.titles.value = mapOf(slug to "Frieren")
            settings.settings.value = AppSettings(englishTitles = true, newEpisodeAlerts = false)
            expectNoEvents()
        }
    }
}
