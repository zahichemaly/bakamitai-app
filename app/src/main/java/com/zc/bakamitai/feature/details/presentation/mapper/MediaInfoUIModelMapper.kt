package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.domain.util.TimeZoneProvider
import com.zc.bakamitai.common.ui.mapper.toDayName
import com.zc.bakamitai.common.ui.mapper.toTimeLabel
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.AniListMedia
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.model.NextAiringEpisode
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactStyle
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactUIModel
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow.model.NextEpisodeUIModel
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.model.TitleLineUIModel
import com.zc.bakamitai.feature.details.presentation.model.MediaInfoUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Factory
import kotlin.time.Clock

/**
 * The Info tab from AniList's details (docs/9-anilist.md §2.2). A class because the next episode needs the device's
 * time zone and now: an episode already aired is hidden. A missing value drops its row.
 */
@Factory
class MediaInfoUIModelMapper(private val timeZoneProvider: TimeZoneProvider, private val clock: Clock) {

    /** [fallbackSynopsis] is SubsPlease's, shown when AniList has none. */
    fun map(media: AniListMedia, fallbackSynopsis: String?): MediaInfoUIModel = MediaInfoUIModel(
        titles = media.toTitleLines(),
        facts = media.toFacts(),
        nextEpisode = media.nextAiring?.toUIModel(),
        synopsis = (media.synopsis?.toPlainSynopsis() ?: fallbackSynopsis)?.let { UiText.StringValue(it) },
        genres = media.genres.map { UiText.StringValue(it) }.toImmutableList(),
        siteUrl = media.siteUrl,
    )

    private fun NextAiringEpisode.toUIModel(): NextEpisodeUIModel? {
        if (airingAt <= clock.now()) return null
        val local = airingAt.toLocalDateTime(timeZoneProvider.current())
        return NextEpisodeUIModel(
            episode = UiText.StringResource(StringResource.anilist_next_episode, listOf(episode)),
            day = local.date.dayOfWeek.toDayName(),
            time = local.time.toTimeLabel(),
        )
    }
}

private fun AniListMedia.toTitleLines(): ImmutableList<TitleLineUIModel> = listOfNotNull(
    titles.romaji.toTitleLine(UiText.StringResource(StringResource.anilist_title_romaji)),
    titles.english.toTitleLine(UiText.StringResource(StringResource.anilist_title_english)),
    titles.native.toTitleLine(UiText.StringResource(StringResource.anilist_title_native)),
).toImmutableList()

private fun String?.toTitleLine(label: UiText): TitleLineUIModel? =
    this?.takeIf { it.isNotBlank() }?.let { TitleLineUIModel(label, UiText.StringValue(it)) }

private fun AniListMedia.toFacts(): ImmutableList<FactUIModel> = listOfNotNull(
    averageScore?.let {
        FactUIModel(
            label = UiText.StringResource(StringResource.anilist_fact_score),
            value = UiText.StringResource(StringResource.anilist_score, listOf(it)),
            style = FactStyle.SCORE,
        )
    },
    format?.let { FactUIModel(UiText.StringResource(StringResource.anilist_fact_format), it.toLabel()) },
    status?.let {
        FactUIModel(
            label = UiText.StringResource(StringResource.anilist_fact_status),
            value = it.toLabel(),
            style = if (it == MediaStatus.RELEASING) FactStyle.STATUS_AIRING else FactStyle.STATUS,
        )
    },
    FactUIModel(
        label = UiText.StringResource(StringResource.anilist_fact_episodes),
        value = episodes?.let { UiText.StringValue(it.toString()) }
            ?: UiText.StringResource(StringResource.anilist_episodes_unknown),
    ),
    seasonLabel()?.let { FactUIModel(UiText.StringResource(StringResource.anilist_fact_season), it) },
    studios.takeIf { it.isNotEmpty() }?.let {
        FactUIModel(UiText.StringResource(StringResource.anilist_fact_studios), UiText.StringValue(it.joinToString()))
    },
).toImmutableList()

/** "Fall 2026"; the season alone or the year alone when AniList has only one; `null` with neither. */
private fun AniListMedia.seasonLabel(): UiText? {
    val year = seasonYear ?: startDate?.year
    val name = season?.toLabel()
    return when {
        name != null && year != null -> UiText.StringResource(StringResource.anilist_season_label, listOf(name, year))
        name != null -> name
        year != null -> UiText.StringValue(year.toString())
        else -> null
    }
}
