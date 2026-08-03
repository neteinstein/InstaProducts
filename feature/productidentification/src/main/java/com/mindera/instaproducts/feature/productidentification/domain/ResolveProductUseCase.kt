package com.mindera.instaproducts.feature.productidentification.domain

import com.mindera.instaproducts.core.common.AppError

/**
 * Sends all text collected from a shared video (caption + OCR frames) to the Gemini API via
 * [ProductRepository] and returns the resolved products, ranked most-to-least likely. Returns a
 * [Result.failure] wrapping [AppError.NotFound] when Gemini cannot identify any supported product,
 * or another [AppError] subtype for network/config failures - see [ProductRepository] for details.
 */
class ResolveProductUseCase(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(text: String): Result<List<ResolvedProduct>> {
        if (text.isBlank()) {
            return Result.failure(AppError.InvalidInput("No text provided to identify products from"))
        }
        return productRepository.resolveFromText(text.trim())
    }
}
