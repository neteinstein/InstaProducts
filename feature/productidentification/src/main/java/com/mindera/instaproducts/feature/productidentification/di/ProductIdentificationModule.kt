package com.mindera.instaproducts.feature.productidentification.di

import com.mindera.instaproducts.feature.productidentification.data.GeminiProductRepository
import com.mindera.instaproducts.feature.productidentification.domain.ProductRepository
import com.mindera.instaproducts.feature.productidentification.domain.ResolveProductUseCase
import org.koin.dsl.module

val productIdentificationModule =
    module {
        single<ProductRepository> {
            GeminiProductRepository(settingsRepository = get(), dispatcherProvider = get())
        }
        factory { ResolveProductUseCase(get()) }
    }
