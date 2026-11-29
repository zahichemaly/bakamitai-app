package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.domain.util.FixedTimeZoneProvider
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.util.FixedClock
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.model.NextAiringEpisode
import com.zc.bakamitai.feature.anilist.domain.model.PartialDate
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactStyle
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class MediaInfoUIModelMapperTest {

    private val tokyo = TimeZone.of("Asia/Tokyo")
    private val mapper = MediaInfoUIModelMapper(FixedTimeZoneProvider(tokyo), FixedClock(NOW))

    @Test
    fun `every field becomes a row, with the score as a percent and the season with its year`() {
        val info = mapper.map(media(), fallbackSynopsis = null)

        assertEquals(3, info.titles.size)
        assertEquals(
            listOf(
                UiText.StringResource(StringResource.anilist_score, listOf(91)),
                UiText.StringResource(StringResource.anilist_format_tv),
                UiText.StringResource(StringResource.anilist_status_finished),
                UiText.StringValue("28"),
                UiText.StringResource(
                    StringResource.anilist_season_label,
                    listOf(UiText.StringResource(StringResource.anilist_season_fall), 2023),
                ),
                UiText.StringValue("MADHOUSE"),
            ),
            info.facts.map { it.value },
        )
        assertEquals(FactStyle.SCORE, info.facts.first().style)
        assertEquals(2, info.genres.size)
    }

    @Test
    fun `an airing show has the airing pill, an unknown episode count and its next episode in the device zone`() {
        val next = NextAiringEpisode(episode = 9, airingAt = NOW + 1.days + 3.hours)
        val info = mapper.map(
            media(status = MediaStatus.RELEASING).copy(episodes = null, nextAiring = next),
            fallbackSynopsis = null,
        )

        assertEquals(FactStyle.STATUS_AIRING, info.facts.single { it.style.name.startsWith("STATUS") }.style)
        assertEquals(UiText.StringResource(StringResource.anilist_episodes_unknown), info.facts[3].value)
        val episode = assertNotNull(info.nextEpisode)
        assertEquals(UiText.StringResource(StringResource.anilist_next_episode, listOf(9)), episode.episode)
        // 12:00 UTC + 27 h = 15:00 UTC the next day = 00:00 in Tokyo, on a Monday (30 Nov 2026).
        assertEquals(UiText.TimeValue(LocalTime(0, 0)), episode.time)
        assertEquals(UiText.StringResource(StringResource.day_monday), episode.day)
    }

    @Test
    fun `a next episode in the past is hidden`() {
        val info = mapper.map(media().copy(nextAiring = NextAiringEpisode(3, NOW - 1.hours)), fallbackSynopsis = null)

        assertNull(info.nextEpisode)
    }

    @Test
    fun `missing values drop their rows, and the SubsPlease synopsis stands in`() {
        val bare = media().copy(
            titles = AniListTitles(romaji = "Only Romaji", english = " ", native = null),
            synopsis = null,
            format = null,
            status = null,
            averageScore = null,
            season = null,
            seasonYear = null,
            startDate = PartialDate(2026, null, null),
            studios = emptyList(),
            genres = emptyList(),
        )

        val info = mapper.map(bare, fallbackSynopsis = "From SubsPlease.")

        assertEquals(1, info.titles.size)
        assertEquals(listOf(UiText.StringValue("28"), UiText.StringValue("2026")), info.facts.map { it.value })
        assertEquals(UiText.StringValue("From SubsPlease."), info.synopsis)
        assertEquals(0, info.genres.size)
    }

    @Test
    fun `a season without a year shows the season alone`() {
        val info = mapper.map(media().copy(seasonYear = null, season = MediaSeason.WINTER), fallbackSynopsis = null)

        assertEquals(UiText.StringResource(StringResource.anilist_season_winter), info.facts[4].value)
    }
}
