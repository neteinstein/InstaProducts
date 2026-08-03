package com.mindera.instaproducts.feature.permissions.di

import com.mindera.instaproducts.feature.permissions.presentation.PermissionsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val permissionsUiModule =
    module {
        viewModel {
            PermissionsViewModel(
                isGeminiApiKeyConfiguredUseCase = get(),
            )
        }
    }
