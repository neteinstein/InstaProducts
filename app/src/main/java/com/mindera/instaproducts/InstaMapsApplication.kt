package com.mindera.instaproducts

import android.app.Application
import com.mindera.instaproducts.core.common.di.commonModule
import com.mindera.instaproducts.core.history.di.historyModule
import com.mindera.instaproducts.core.instagramauth.di.instagramAuthModule
import com.mindera.instaproducts.core.settings.di.settingsModule
import com.mindera.instaproducts.core.update.di.updateModule
import com.mindera.instaproducts.feature.history.di.historyUiModule
import com.mindera.instaproducts.feature.instagramauth.di.instagramAuthUiModule
import com.mindera.instaproducts.feature.maps.di.mapsModule
import com.mindera.instaproducts.feature.permissions.di.permissionsUiModule
import com.mindera.instaproducts.feature.productidentification.di.productIdentificationModule
import com.mindera.instaproducts.feature.settings.di.settingsUiModule
import com.mindera.instaproducts.feature.share.di.shareModule
import com.mindera.instaproducts.feature.videoprocessing.di.videoProcessingModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

/**
 * Composition root: starts Koin once, wiring every feature/core module's DI graph together. The
 * Gemini API key is entered at runtime from
 * `core:settings`'s DataStore-backed repository, populated by the user on the Settings screen
 * (`feature:settings`), so [settingsModule] must be present before [productIdentificationModule]/[shareModule]
 * (which both depend on it) resolve their dependencies. Likewise [instagramAuthModule] must be
 * present before [videoProcessingModule]/[shareModule] (which both depend on it). Koin doesn't
 * require module ordering, but listed here in dependency order for readability.
 */
class InstaMapsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@InstaMapsApplication)
            modules(
                commonModule,
                settingsModule,
                instagramAuthModule,
                historyModule,
                updateModule,
                mapsModule,
                productIdentificationModule,
                videoProcessingModule,
                shareModule,
                settingsUiModule,
                instagramAuthUiModule,
                historyUiModule,
                permissionsUiModule,
            )
        }
    }
}
