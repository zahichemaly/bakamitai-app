package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus

fun MediaFormat.toLabel(): UiText = UiText.StringResource(
    when (this) {
        MediaFormat.TV -> StringResource.anilist_format_tv
        MediaFormat.TV_SHORT -> StringResource.anilist_format_tv_short
        MediaFormat.MOVIE -> StringResource.anilist_format_movie
        MediaFormat.SPECIAL -> StringResource.anilist_format_special
        MediaFormat.OVA -> StringResource.anilist_format_ova
        MediaFormat.ONA -> StringResource.anilist_format_ona
        MediaFormat.MUSIC -> StringResource.anilist_format_music
    },
)

fun MediaStatus.toLabel(): UiText = UiText.StringResource(
    when (this) {
        MediaStatus.FINISHED -> StringResource.anilist_status_finished
        MediaStatus.RELEASING -> StringResource.anilist_status_releasing
        MediaStatus.NOT_YET_RELEASED -> StringResource.anilist_status_not_yet_released
        MediaStatus.CANCELLED -> StringResource.anilist_status_cancelled
        MediaStatus.HIATUS -> StringResource.anilist_status_hiatus
    },
)

fun MediaSeason.toLabel(): UiText = UiText.StringResource(
    when (this) {
        MediaSeason.WINTER -> StringResource.anilist_season_winter
        MediaSeason.SPRING -> StringResource.anilist_season_spring
        MediaSeason.SUMMER -> StringResource.anilist_season_summer
        MediaSeason.FALL -> StringResource.anilist_season_fall
    },
)
