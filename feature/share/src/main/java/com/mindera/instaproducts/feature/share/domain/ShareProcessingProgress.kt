package com.mindera.instaproducts.feature.share.domain

import com.mindera.instaproducts.feature.productidentification.domain.ResolvedProduct

/**
 * Progress for the full share-to-product-link pipeline. Layers product identification on top of
 * [com.mindera.instaproducts.feature.videoprocessing.domain.VideoAnalysisProgress] (see
 * [ProcessSharedUrlUseCase]) so the UI can show one continuous story - download, extract, read,
 * search - instead of switching state shapes partway through.
 */
sealed class ShareProcessingProgress {
    data object CheckingDescription : ShareProcessingProgress()

    data object Downloading : ShareProcessingProgress()

    data object ExtractingFrames : ShareProcessingProgress()

    data class AnalyzingFrame(val frameIndex: Int) : ShareProcessingProgress()

    data object IdentifyingProducts : ShareProcessingProgress()

    /** [products] is never empty - ordered most-to-least likely to be the video's real subject. */
    data class Found(val products: List<ResolvedProduct>) : ShareProcessingProgress()

    data class NotFound(val message: String) : ShareProcessingProgress()

    data class Failed(val error: Throwable) : ShareProcessingProgress()
}
