package com.zc.bakamitai.feature.anilist.domain.model

/** AniList's `MediaFormat` for anime. A value the app doesn't know is read as `null`, never a crash. */
enum class MediaFormat { TV, TV_SHORT, MOVIE, SPECIAL, OVA, ONA, MUSIC }
