package com.mindera.instaproducts.feature.productidentification.domain

import com.mindera.instaproducts.core.common.AppError
import com.mindera.instaproducts.feature.maps.domain.ProductRetailer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeProductRepository(
    private val result: Result<List<ResolvedProduct>>,
) : ProductRepository {
    var lastTextReceived: String? = null

    override suspend fun resolveFromText(text: String): Result<List<ResolvedProduct>> {
        lastTextReceived = text
        return result
    }
}

class ResolveProductUseCaseTest {
    private val sampleProducts =
        listOf(
            ResolvedProduct(
                name = "Plant Kitchen Cookie Dough",
                retailer = ProductRetailer.MARKS_AND_SPENCER,
                url = "https://www.marksandspencer.com/l/search/?q=Plant+Kitchen+Cookie+Dough",
            ),
        )

    @Test
    fun `returns success from repository when text is non-blank`() =
        runTest {
            val repository = FakeProductRepository(Result.success(sampleProducts))
            val useCase = ResolveProductUseCase(repository)

            val result = useCase("some video text about cookie dough")

            assertEquals(sampleProducts, result.getOrNull())
        }

    @Test
    fun `trims whitespace before delegating to repository`() =
        runTest {
            val repository = FakeProductRepository(Result.success(sampleProducts))
            val useCase = ResolveProductUseCase(repository)

            useCase("   some text   ")

            assertEquals("some text", repository.lastTextReceived)
        }

    @Test
    fun `returns InvalidInput error when text is blank`() =
        runTest {
            val repository = FakeProductRepository(Result.success(sampleProducts))
            val useCase = ResolveProductUseCase(repository)

            val result = useCase("   ")

            assertTrue(result.exceptionOrNull() is AppError.InvalidInput)
        }

    @Test
    fun `propagates repository failure unchanged`() =
        runTest {
            val error = AppError.NotFound("Gemini could not identify any supported product")
            val repository = FakeProductRepository(Result.failure(error))
            val useCase = ResolveProductUseCase(repository)

            val result = useCase("some text")

            assertEquals(error, result.exceptionOrNull())
        }

    @Test
    fun `propagates MissingConfiguration error from repository`() =
        runTest {
            val error = AppError.MissingConfiguration("No Gemini API key configured")
            val repository = FakeProductRepository(Result.failure(error))
            val useCase = ResolveProductUseCase(repository)

            val result = useCase("some text")

            assertTrue(result.exceptionOrNull() is AppError.MissingConfiguration)
        }
}
