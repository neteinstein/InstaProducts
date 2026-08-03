package com.mindera.instaproducts.feature.productidentification.domain

/**
 * Boundary between the product-identification domain layer and whatever AI service interprets raw
 * text into supported retailer products (Gemini Flash in production; fakeable in tests).
 */
interface ProductRepository {
    /**
     * Given all raw text gathered from a video (caption + OCR'd frames), asks the AI to identify
     * every supported retailer product being discussed and returns them ordered from most to least
     * likely to be the video's real subject.
     */
    suspend fun resolveFromText(text: String): Result<List<ResolvedProduct>>
}
