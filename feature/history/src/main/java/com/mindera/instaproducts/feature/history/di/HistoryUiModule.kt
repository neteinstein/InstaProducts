package com.mindera.instaproducts.feature.history.di

import com.mindera.instaproducts.feature.history.presentation.HistoryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Named `historyUiModule` (not `historyModule`) to avoid clashing with `core:history`'s
 * `historyModule` when both are listed side by side in `InstaMapsApplication`'s Koin setup.
 */
val historyUiModule =
    module {
        viewModel {
            HistoryViewModel(observeHistoryUseCase = get())
        }
    }
