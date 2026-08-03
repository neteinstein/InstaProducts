package com.mindera.instaproducts.feature.share.di

import com.mindera.instaproducts.feature.share.domain.ParseSharedTextUseCase
import com.mindera.instaproducts.feature.share.domain.ProcessSharedUrlUseCase
import com.mindera.instaproducts.feature.share.presentation.ShareViewModel
import com.mindera.instaproducts.feature.share.work.ShareNotifier
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * [ShareNotifier] is registered here (not constructed directly by [com.mindera.instaproducts.feature.share.work.ProcessSharedUrlWorker])
 * so both the Worker (via `KoinComponent`/`by inject()`, since `WorkManager`'s default factory can't
 * take extra constructor params) and any future caller share the same instance/channel setup.
 */
val shareModule =
    module {
        factory { ParseSharedTextUseCase() }
        factory {
            ProcessSharedUrlUseCase(
                collectAllTextUseCase = get(),
                resolveProductUseCase = get(),
            )
        }
        single { ShareNotifier(context = androidContext()) }
        viewModel {
            ShareViewModel(
                context = androidContext(),
                parseSharedTextUseCase = get(),
                observeInstagramAuthStateUseCase = get(),
            )
        }
    }
