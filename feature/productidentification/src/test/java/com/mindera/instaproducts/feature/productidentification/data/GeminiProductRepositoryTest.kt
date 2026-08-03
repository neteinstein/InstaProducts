package com.mindera.instaproducts.feature.productidentification.data

import com.mindera.instaproducts.core.common.AppError
import com.mindera.instaproducts.core.common.DefaultDispatcherProvider
import com.mindera.instaproducts.core.settings.domain.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAppSettingsRepository(
    private val apiKey: String?,
) : AppSettingsRepository {
    override fun observeGeminiApiKey(): Flow<String?> = flowOf(apiKey)

    override suspend fun saveGeminiApiKey(apiKey: String) = error("not used in this test")
}

class GeminiProductRepositoryTest {
    @Test
    fun `fails with MissingConfiguration when no api key is saved`() =
        runTest {
            val repository =
                GeminiProductRepository(
                    settingsRepository = FakeAppSettingsRepository(apiKey = null),
                    dispatcherProvider = DefaultDispatcherProvider(),
                )

            val result = repository.resolveFromText("Some video text about a supermarket dessert")

            assertTrue(result.exceptionOrNull() is AppError.MissingConfiguration)
        }

    @Test
    fun `fails with MissingConfiguration when the saved api key is blank`() =
        runTest {
            val repository =
                GeminiProductRepository(
                    settingsRepository = FakeAppSettingsRepository(apiKey = "   "),
                    dispatcherProvider = DefaultDispatcherProvider(),
                )

            val result = repository.resolveFromText("Some video text about a supermarket dessert")

            assertTrue(result.exceptionOrNull() is AppError.MissingConfiguration)
        }
}
