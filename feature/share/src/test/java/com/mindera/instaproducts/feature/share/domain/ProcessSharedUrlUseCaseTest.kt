package com.mindera.instaproducts.feature.share.domain

import android.graphics.Bitmap
import com.mindera.instaproducts.core.common.AppError
import com.mindera.instaproducts.core.common.DispatcherProvider
import com.mindera.instaproducts.feature.maps.domain.ProductRetailer
import com.mindera.instaproducts.feature.productidentification.domain.ProductRepository
import com.mindera.instaproducts.feature.productidentification.domain.ResolveProductUseCase
import com.mindera.instaproducts.feature.productidentification.domain.ResolvedProduct
import com.mindera.instaproducts.feature.videoprocessing.domain.CollectAllTextUseCase
import com.mindera.instaproducts.feature.videoprocessing.domain.DownloadedVideo
import com.mindera.instaproducts.feature.videoprocessing.domain.FrameExtractorRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.TextRecognitionRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.VideoDownloadRepository
import com.mindera.instaproducts.feature.videoprocessing.domain.VideoFrame
import com.mindera.instaproducts.feature.videoprocessing.domain.VideoMetadataRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
private class TestDispatcherProvider(
    dispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(),
) : DispatcherProvider {
    override val main = dispatcher
    override val io = dispatcher
    override val default = dispatcher
    override val unconfined = dispatcher
}

private class FakeVideoDownloadRepository(
    private val result: Result<DownloadedVideo> = Result.success(DownloadedVideo(File("fake-video.mp4"))),
) : VideoDownloadRepository {
    var downloadCalled = false

    override suspend fun download(url: String): Result<DownloadedVideo> {
        downloadCalled = true
        return result
    }

    override suspend fun delete(video: DownloadedVideo) = Unit
}

private class FakeFrameExtractorRepository(
    private val frames: List<VideoFrame>,
) : FrameExtractorRepository {
    override fun extractFrames(
        video: DownloadedVideo,
        intervalMs: Long,
    ) = flowOf(*frames.toTypedArray())
}

private class FakeTextRecognitionRepository(
    private val textByBitmap: Map<Bitmap, String>,
) : TextRecognitionRepository {
    override suspend fun recognizeText(bitmap: Bitmap): Result<String> = Result.success(textByBitmap[bitmap].orEmpty())
}

private class FakeVideoMetadataRepository(
    private val result: Result<String> = Result.success(""),
) : VideoMetadataRepository {
    override suspend fun fetchDescription(url: String): Result<String> = result
}

private class FakeProductRepository(
    private val result: Result<List<ResolvedProduct>>,
) : ProductRepository {
    var lastTextReceived: String? = null

    override suspend fun resolveFromText(text: String): Result<List<ResolvedProduct>> {
        lastTextReceived = text
        return result
    }
}

class ProcessSharedUrlUseCaseTest {
    private fun useCaseFor(
        frameText: String,
        productResult: Result<List<ResolvedProduct>> =
            Result.success(
                listOf(
                    ResolvedProduct(
                        name = "Collection Belgian Chocolate Salted Caramel Sauce",
                        retailer = ProductRetailer.SAINSBURYS,
                        url = "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=Collection+Belgian+Chocolate+Salted+Caramel+Sauce",
                    ),
                ),
            ),
        videoDownloadResult: Result<DownloadedVideo> = Result.success(DownloadedVideo(File("fake-video.mp4"))),
        descriptionResult: Result<String> = Result.success(""),
    ): Triple<ProcessSharedUrlUseCase, FakeProductRepository, FakeVideoDownloadRepository> {
        val bitmap = mock<Bitmap>()
        val productRepository = FakeProductRepository(productResult)
        val videoDownloadRepository = FakeVideoDownloadRepository(videoDownloadResult)
        val collectAllTextUseCase =
            CollectAllTextUseCase(
                videoMetadataRepository = FakeVideoMetadataRepository(descriptionResult),
                videoDownloadRepository = videoDownloadRepository,
                frameExtractorRepository = FakeFrameExtractorRepository(listOf(VideoFrame(0L, bitmap))),
                textRecognitionRepository = FakeTextRecognitionRepository(mapOf(bitmap to frameText)),
                dispatcherProvider = TestDispatcherProvider(),
            )
        val useCase =
            ProcessSharedUrlUseCase(
                collectAllTextUseCase = collectAllTextUseCase,
                resolveProductUseCase = ResolveProductUseCase(productRepository),
            )
        return Triple(useCase, productRepository, videoDownloadRepository)
    }

    @Test
    fun `resolves to Found when Gemini returns a product`() =
        runTest {
            val products =
                listOf(
                    ResolvedProduct(
                        name = "Collection Belgian Chocolate Salted Caramel Sauce",
                        retailer = ProductRetailer.SAINSBURYS,
                        url = "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=Collection+Belgian+Chocolate+Salted+Caramel+Sauce",
                    ),
                )
            val (useCase, _, _) =
                useCaseFor(
                    frameText = "Salted caramel sauce",
                    productResult = Result.success(products),
                )

            val progress = useCase("https://instagram.com/reel/abc").toList()

            val found = progress.filterIsInstance<ShareProcessingProgress.Found>().single()
            assertEquals(products, found.products)
        }

    @Test
    fun `resolves to Found with every product Gemini returns, in ranked order`() =
        runTest {
            val products =
                listOf(
                    ResolvedProduct(
                        name = "Collection Belgian Chocolate Salted Caramel Sauce",
                        retailer = ProductRetailer.SAINSBURYS,
                        url = "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=Collection+Belgian+Chocolate+Salted+Caramel+Sauce",
                    ),
                    ResolvedProduct(
                        name = "Taste the Difference Garlic Bread",
                        retailer = ProductRetailer.SAINSBURYS,
                        url = "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=Taste+the+Difference+Garlic+Bread",
                    ),
                )
            val (useCase, _, _) =
                useCaseFor(
                    frameText = "Salted caramel sauce and garlic bread",
                    productResult = Result.success(products),
                )

            val progress = useCase("https://instagram.com/reel/abc").toList()

            val found = progress.filterIsInstance<ShareProcessingProgress.Found>().single()
            assertEquals(2, found.products.size)
            assertEquals("Collection Belgian Chocolate Salted Caramel Sauce", found.products.first().name)
            assertEquals("Taste the Difference Garlic Bread", found.products.last().name)
        }

    @Test
    fun `sends combined caption and frame OCR text to Gemini`() =
        runTest {
            val products =
                listOf(
                    ResolvedProduct(
                        name = "No.1 Pistachio Gelato",
                        retailer = ProductRetailer.ARGOS,
                        url = "https://www.argos.co.uk/search/No.1+Pistachio+Gelato/",
                    ),
                )
            val (useCase, productRepository, _) =
                useCaseFor(
                    frameText = "No.1 pistachio gelato",
                    descriptionResult = Result.success("Argos freezer find"),
                    productResult = Result.success(products),
                )

            useCase("https://instagram.com/reel/abc").toList()

            val textSent = productRepository.lastTextReceived.orEmpty()
            assertTrue("Caption should be in sent text", "Argos freezer find" in textSent)
            assertTrue("Frame OCR should be in sent text", "No.1 pistachio gelato" in textSent)
        }

    @Test
    fun `emits CheckingDescription, Downloading, ExtractingFrames and IdentifyingProducts progress steps`() =
        runTest {
            val (useCase, _, _) = useCaseFor(frameText = "some text")

            val progress = useCase("https://instagram.com/reel/abc").toList()

            assertTrue(progress.contains(ShareProcessingProgress.CheckingDescription))
            assertTrue(progress.contains(ShareProcessingProgress.Downloading))
            assertTrue(progress.contains(ShareProcessingProgress.ExtractingFrames))
            assertTrue(progress.contains(ShareProcessingProgress.IdentifyingProducts))
        }

    @Test
    fun `emits NotFound when Gemini cannot identify the product`() =
        runTest {
            val (useCase, _, _) =
                useCaseFor(
                    frameText = "just a nice video",
                    productResult = Result.failure(AppError.NotFound("Gemini could not identify any supported product")),
                )

            val progress = useCase("https://instagram.com/reel/abc").toList()

            assertTrue(progress.last() is ShareProcessingProgress.NotFound)
        }

    @Test
    fun `emits NotFound when no text at all is found in the video`() =
        runTest {
            val (useCase, _, _) = useCaseFor(frameText = "")

            val progress = useCase("https://instagram.com/reel/abc").toList()

            assertTrue(progress.last() is ShareProcessingProgress.NotFound)
            assertFalse(progress.contains(ShareProcessingProgress.IdentifyingProducts))
        }

    @Test
    fun `propagates a download failure as a terminal Failed state`() =
        runTest {
            val error = AppError.Network("boom")
            val (useCase, _, _) = useCaseFor(frameText = "", videoDownloadResult = Result.failure(error))

            val progress = useCase("https://instagram.com/reel/abc").toList()

            assertEquals(
                listOf(
                    ShareProcessingProgress.CheckingDescription,
                    ShareProcessingProgress.Downloading,
                    ShareProcessingProgress.Failed(error),
                ),
                progress,
            )
        }
}
