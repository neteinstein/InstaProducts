package com.mindera.instaproducts.feature.share.domain

import com.mindera.instaproducts.feature.productidentification.domain.ResolveProductUseCase
import com.mindera.instaproducts.feature.videoprocessing.domain.AllTextProgress
import com.mindera.instaproducts.feature.videoprocessing.domain.CollectAllTextUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Orchestrates the full share-to-product-link pipeline using the Gemini API:
 *
 * 1. Fetches the shared video's caption/description (fast metadata-only fetch).
 * 2. Downloads the video and OCRs every extracted frame to collect all on-screen text.
 * 3. Sends the combined text (caption + all frame OCR) to [resolveProductUseCase], which calls the
 *    Gemini Flash API asking it to identify every supported retailer product mentioned, ranked
 *    from most to least likely to be the one the video is actually about.
 * 4. Emits [ShareProcessingProgress.Found] with the ranked [ResolvedProduct] list on success, or
 *    [ShareProcessingProgress.NotFound] / [ShareProcessingProgress.Failed] on failure.
 */
class ProcessSharedUrlUseCase(
    private val collectAllTextUseCase: CollectAllTextUseCase,
    private val resolveProductUseCase: ResolveProductUseCase,
) {
    operator fun invoke(url: String): Flow<ShareProcessingProgress> =
        flow {
            var failedError: Throwable? = null
            val allTexts = mutableListOf<String>()

            collectAllTextUseCase(url).collect { progress ->
                when (progress) {
                    is AllTextProgress.CheckingDescription -> emit(ShareProcessingProgress.CheckingDescription)
                    is AllTextProgress.Downloading -> emit(ShareProcessingProgress.Downloading)
                    is AllTextProgress.ExtractingFrames -> emit(ShareProcessingProgress.ExtractingFrames)
                    is AllTextProgress.AnalyzingFrame -> emit(ShareProcessingProgress.AnalyzingFrame(progress.frameIndex))
                    is AllTextProgress.Completed -> allTexts.addAll(progress.texts)
                    is AllTextProgress.Failed -> failedError = progress.error
                }
            }

            if (failedError != null) {
                emit(ShareProcessingProgress.Failed(failedError))
                return@flow
            }

            if (allTexts.isEmpty()) {
                emit(ShareProcessingProgress.NotFound("No text was found in this video"))
                return@flow
            }

            emit(ShareProcessingProgress.IdentifyingProducts)
            val combinedText = allTexts.joinToString("\n")
            resolveProductUseCase(combinedText).fold(
                onSuccess = { products -> emit(ShareProcessingProgress.Found(products = products)) },
                onFailure = { error ->
                    emit(
                        ShareProcessingProgress.NotFound(
                            "Could not identify a supported product: ${error.message}",
                        ),
                    )
                },
            )
        }
}
