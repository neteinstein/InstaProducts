package com.mindera.instaproducts.core.common.di

import com.mindera.instaproducts.core.common.DefaultDispatcherProvider
import com.mindera.instaproducts.core.common.DispatcherProvider
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val commonModule =
    module {
        singleOf(::DefaultDispatcherProvider) { bind<DispatcherProvider>() }
    }
