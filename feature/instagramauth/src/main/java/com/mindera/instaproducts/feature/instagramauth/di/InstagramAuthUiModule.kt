package com.mindera.instaproducts.feature.instagramauth.di

import com.mindera.instaproducts.feature.instagramauth.presentation.InstagramLoginViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Named `instagramAuthUiModule` (not `instagramAuthModule`) to avoid clashing with
 * `core:instagramauth`'s `instagramAuthModule` when both are listed side by side in
 * `InstaMapsApplication`'s Koin setup - mirrors `feature:settings`'s `settingsUiModule`.
 */
val instagramAuthUiModule =
    module {
        viewModel {
            InstagramLoginViewModel(saveInstagramSessionUseCase = get())
        }
    }
