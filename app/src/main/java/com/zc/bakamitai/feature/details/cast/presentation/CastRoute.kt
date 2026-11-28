package com.zc.bakamitai.feature.details.cast.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zc.bakamitai.common.ui.util.ObserveAsEvents
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Cast screen's navigation destination.
 *
 * @param slug the show whose characters it lists.
 */
@Composable
fun CastRoute(
    slug: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CastViewModel = koinViewModel { parametersOf(slug) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            CastEffect.NavigateBack -> onNavigateBack()
        }
    }

    CastScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
