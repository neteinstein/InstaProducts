package com.mindera.instaproducts.feature.videoprocessing.data

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import com.mindera.instaproducts.core.common.AppError
import com.mindera.instaproducts.core.common.describeOrDefault
import com.mindera.instaproducts.core.common.safeCall
import com.mindera.instaproducts.feature.videoprocessing.domain.TextRecognitionRepository
import kotlinx.coroutines.tasks.await

/**
 * On-device OCR via ML Kit's Latin-script text recognizer. [recognizer] is expensive to spin up,
 * so Koin provides a single shared instance for the app's lifetime rather than one per frame.
 */
class MlKitTextRecognitionRepository(
    private val recognizer: TextRecognizer,
) : TextRecognitionRepository {
    override suspend fun recognizeText(bitmap: Bitmap): Result<String> =
        safeCall(mapError = { AppError.PlatformUnavailable(it.describeOrDefault("Text recognition failed"), it) }) {
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image).await().text
        }
}
