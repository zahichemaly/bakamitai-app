package com.zc.bakamitai.feature.details.cast.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every character of a show, pushed on the app back stack over Details. */
@Serializable
data class CastNavKey(val slug: String) : NavKey
