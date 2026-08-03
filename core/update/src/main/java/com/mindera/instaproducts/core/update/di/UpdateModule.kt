package com.mindera.instaproducts.core.update.di

import com.mindera.instaproducts.core.update.AppUpdateInstaller
import com.mindera.instaproducts.core.update.data.GitHubUpdateRepository
import com.mindera.instaproducts.core.update.domain.CheckForUpdateUseCase
import com.mindera.instaproducts.core.update.domain.ClearDownloadedUpdateUseCase
import com.mindera.instaproducts.core.update.domain.DownloadAppUpdateUseCase
import com.mindera.instaproducts.core.update.domain.UpdateRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Wires the GitHub-Releases-backed [UpdateRepository], its use cases, and [AppUpdateInstaller] -
 * mirrors `GeocodingModule`'s shape (single repository + factory use cases). Constructed with
 * `androidContext()` explicitly, matching `MapsModule`/`VideoProcessingModule`'s convention for
 * classes that need a [android.content.Context].
 */
val updateModule =
    module {
        single<UpdateRepository> { GitHubUpdateRepository(context = androidContext(), dispatcherProvider = get()) }
        factory { CheckForUpdateUseCase(repository = get()) }
        factory { DownloadAppUpdateUseCase(repository = get()) }
        factory { ClearDownloadedUpdateUseCase(repository = get()) }
        single { AppUpdateInstaller(androidContext()) }
    }
