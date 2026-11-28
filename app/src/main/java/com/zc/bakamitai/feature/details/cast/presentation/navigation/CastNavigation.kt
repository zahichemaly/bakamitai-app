package com.zc.bakamitai.feature.details.cast.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.zc.bakamitai.common.ui.navigation.Navigator
import com.zc.bakamitai.feature.details.cast.presentation.CastRoute

/** Opens a show's Cast screen ("See all" on Details' Cast & Staff tab). */
fun Navigator.navigateToCast(slug: String) = navigate(CastNavKey(slug))

/**
 * Registers the Cast screen.
 *
 * @param onNavigateBack leaves it: the back arrow.
 */
fun EntryProviderScope<NavKey>.castEntry(onNavigateBack: () -> Unit) {
    entry<CastNavKey> { key ->
        CastRoute(slug = key.slug, onNavigateBack = onNavigateBack)
    }
}
