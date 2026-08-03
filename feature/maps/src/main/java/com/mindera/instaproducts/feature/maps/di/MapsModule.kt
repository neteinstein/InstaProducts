package com.mindera.instaproducts.feature.maps.di

import com.mindera.instaproducts.feature.maps.ProductLinkLauncher
import com.mindera.instaproducts.feature.maps.domain.BuildProductUrlUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val mapsModule =
    module {
        factory { BuildProductUrlUseCase() }
        single { ProductLinkLauncher(androidContext(), get()) }
    }
