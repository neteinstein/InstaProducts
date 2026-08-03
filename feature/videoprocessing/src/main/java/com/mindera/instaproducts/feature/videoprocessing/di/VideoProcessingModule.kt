package com.mindera.instaproducts.feature.videoprocessing.di

import com.google.mlkit.nl.entityextraction.EntityExtraction
import com.google.mlkit.nl.entityextraction.EntityExtractorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.mindera.instaproducts.feature.videoprocessing.data.MediaMetadataRetrieverFrameExtractor
import com.mindera.instaproducts.feature.videoprocessing.data.MlKitEntityExtractionRepository
import com.mindera.instaproducts.feature.videoprocessing.data.MlKitTextRecognitionRepository
import com.mindera.instaproducts.feature.videoprocessing.data.YtDlpVideoDownloadRepository
import com.mindera.instaproducts.feature.videoprocessing.data.YtDlpVideoMetadataRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.CollectAllTextUseCase
import com.mindera.instaproducts.feature.videoprocessing.domain.EntityExtractionRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.ExtractLocationCandidatesFromDescriptionUseCase
import com.mindera.instaproducts.feature.videoprocessing.domain.ExtractLocationCandidatesUseCase
import com.mindera.instaproducts.feature.videoprocessing.domain.FrameExtractorRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.LocationTextAnalyzer
import com.mindera.instaproducts.feature.videoprocessing.domain.LocationTextParser
import com.mindera.instaproducts.feature.videoprocessing.domain.TextRecognitionRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.VideoDownloadRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.VideoMetadataRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val videoProcessingModule =
    module {
        single { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
        single { EntityExtraction.getClient(EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build()) }

        // Constructed with androidContext() explicitly (rather than constructor-injected via a
        // plain get<Context>()) to match the pattern already established in
        // feature:productidentification's Koin module.
        single<VideoDownloadRepository> {
            YtDlpVideoDownloadRepository(
                context = androidContext(),
                dispatcherProvider = get(),
                instagramAuthRepository = get(),
            )
        }
        single<VideoMetadataRepository> {
            YtDlpVideoMetadataRepository(context = androidContext(), dispatcherProvider = get())
        }
        singleOf(::MediaMetadataRetrieverFrameExtractor) { bind<FrameExtractorRepository>() }
        singleOf(::MlKitTextRecognitionRepository) { bind<TextRecognitionRepository>() }
        singleOf(::MlKitEntityExtractionRepository) { bind<EntityExtractionRepository>() }

        factory { LocationTextParser() }
        factory { LocationTextAnalyzer(entityExtractionRepository = get(), locationTextParser = get()) }
        factory {
            ExtractLocationCandidatesUseCase(
                videoDownloadRepository = get(),
                frameExtractorRepository = get(),
                textRecognitionRepository = get(),
                locationTextAnalyzer = get(),
                dispatcherProvider = get(),
            )
        }
        factory {
            ExtractLocationCandidatesFromDescriptionUseCase(
                videoMetadataRepository = get(),
                locationTextAnalyzer = get(),
            )
        }
        factory {
            CollectAllTextUseCase(
                videoMetadataRepository = get(),
                videoDownloadRepository = get(),
                frameExtractorRepository = get(),
                textRecognitionRepository = get(),
                dispatcherProvider = get(),
            )
        }
    }
