package com.mindera.instaproducts.feature.settings.di

import com.mindera.instaproducts.feature.settings.presentation.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Named `settingsUiModule` (not `settingsModule`) to avoid clashing with `core:settings`'s
 * `settingsModule` when both are listed side by side in `InstaMapsApplication`'s Koin setup.
 */
val settingsUiModule =
    module {
        viewModel {
            SettingsViewModel(
                observeGeminiApiKeyUseCase = get(),
                saveGeminiApiKeyUseCase = get(),
                validateGeminiApiKeyUseCase = get(),
                checkForUpdateUseCase = get(),
                downloadAppUpdateUseCase = get(),
                appUpdateInstaller = get(),
            )
        }
    }
