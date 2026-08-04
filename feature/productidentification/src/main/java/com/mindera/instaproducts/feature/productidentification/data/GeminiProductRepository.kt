package com.mindera.instaproducts.feature.productidentification.data

import com.mindera.instaproducts.core.common.AppError
import com.mindera.instaproducts.core.common.DispatcherProvider
import com.mindera.instaproducts.core.common.describeOrDefault
import com.mindera.instaproducts.core.common.safeCall
import com.mindera.instaproducts.core.settings.domain.AppSettingsRepository
import com.mindera.instaproducts.feature.maps.domain.BuildProductUrlUseCase
import com.mindera.instaproducts.feature.maps.domain.ProductRetailer
import com.mindera.instaproducts.feature.productidentification.domain.ProductRepository
import com.mindera.instaproducts.feature.productidentification.domain.ResolvedProduct
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * [ProductRepository] backed by the Gemini Flash REST API. Sends all collected text
 * (video caption + OCR frames) as a single prompt and parses the response as a ranked JSON array
 * of supported retailer products (see [buildPrompt]/[parseProducts]).
 *
 * Uses the standard [java.net.HttpURLConnection] and Android's built-in [org.json] for JSON
 * handling - no additional SDK dependency needed.
 *
 * The Gemini API key is read from [AppSettingsRepository] on every call so a key saved on the
 * Settings screen takes effect immediately without restarting the app.
 */
class GeminiProductRepository(
    private val settingsRepository: AppSettingsRepository,
    private val dispatcherProvider: DispatcherProvider,
    private val buildProductUrlUseCase: BuildProductUrlUseCase = BuildProductUrlUseCase(),
) : ProductRepository {
    override suspend fun resolveFromText(text: String): Result<List<ResolvedProduct>> {
        val apiKey = settingsRepository.observeGeminiApiKey().first()
        if (apiKey.isNullOrBlank()) {
            return Result.failure(
                AppError.MissingConfiguration("No Gemini API key configured - add one in Settings"),
            )
        }

        return withContext(dispatcherProvider.io) {
            safeCall(
                mapError = { throwable ->
                    when (throwable) {
                        is AppError -> throwable
                        // A malformed/non-JSON Gemini response (e.g. it ignores the format
                        // instruction) surfaces as a JSONException from parseProducts - that's a
                        // parsing failure, not a network one, even though it's caught in the same
                        // safeCall block as the HTTP request itself.
                        is JSONException ->
                            AppError.Parsing(throwable.describeOrDefault("Could not parse Gemini's response"), throwable)
                        else -> AppError.Network(throwable.describeOrDefault("Gemini API call failed"), throwable)
                    }
                },
            ) {
                val prompt = buildPrompt(text)
                val requestBody = buildRequestBody(prompt)
                val responseText = postToGemini(apiKey, requestBody)
                parseProducts(responseText)
            }
        }
    }

    private fun buildPrompt(text: String): String =
        "These are the caption and on-screen text from a video that talks about one or more " +
            "products. From this text, identify every distinct product the video is likely " +
            "recommending or showing, ordered from most to least likely to be the video's main " +
            "subject. Sainsbury's is the only preferred retailer, so for every product apply this " +
            "rule: (1) if the product (or an equivalent, e.g. its Sainsbury's own-brand " +
            "alternative) is sold by Sainsbury's, use that Sainsbury's product's name and set " +
            "\"retailer\" to \"sainsburys\"; (2) only if the product is not something Sainsbury's " +
            "would plausibly stock (e.g. electronics, homeware, toys, tools, clothing or other " +
            "general merchandise rather than groceries/household essentials), identify the " +
            "closest equivalent product sold by Argos instead and set \"retailer\" to \"argos\". " +
            "Never omit a product just because the exact branded item isn't sold by Sainsbury's - " +
            "always substitute the closest Sainsbury's or Argos equivalent. Return ONLY a JSON " +
            "array (no markdown code fences, no explanation), where each element is an object " +
            "with exactly two fields: \"name\" (the shopper-facing product name, including " +
            "variant/size when known) and \"retailer\" (one of: \"sainsburys\", \"argos\"). " +
            "Example: [{\"name\":\"Taste the Difference Belgian Chocolate Salted Caramel Sauce\",\"retailer\":\"sainsburys\"}]. " +
            "If you cannot identify any product from the text, return an empty JSON array: []\n\n" +
            text.take(MAX_INPUT_CHARS)

    private fun buildRequestBody(prompt: String): String =
        JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt)),
                    ),
                ),
            ).toString()

    private fun postToGemini(
        apiKey: String,
        requestBody: String,
    ): String {
        val connection = URL("$GEMINI_API_URL?key=$apiKey").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                val errorBody =
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                throw AppError.Network("Gemini API error $responseCode: $errorBody")
            }

            return connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
        } finally {
            connection.disconnect()
        }
    }

    private fun parseProducts(responseText: String): List<ResolvedProduct> {
        val rawText =
            JSONObject(responseText)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()

        // Gemini sometimes wraps its JSON in a markdown code fence despite being told not to -
        // strip that defensively rather than fail the whole request over formatting.
        val json =
            rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

        if (json.isEmpty() || json.equals("UNKNOWN", ignoreCase = true)) {
            throw AppError.NotFound("Gemini could not identify any supported product from the provided text")
        }

        val array = JSONArray(json)
        val products =
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val name = item.optString("name").trim()
                if (name.isEmpty()) return@mapNotNull null
                val retailer = ProductRetailer.fromApiValue(item.optString("retailer").trim()) ?: return@mapNotNull null
                ResolvedProduct(
                    name = name,
                    retailer = retailer,
                    url = buildProductUrlUseCase(retailer = retailer, productName = name),
                )
            }

        if (products.isEmpty()) {
            throw AppError.NotFound("Gemini could not identify any supported product from the provided text")
        }
        return products
    }

    private companion object {
        // "gemini-flash-latest" is a Google-maintained alias that always resolves to the current
        // stable Flash model, so this doesn't need to be bumped by hand every time Google retires
        // a pinned model version (e.g. gemini-1.5-flash was retired, breaking this integration).
        const val GEMINI_API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent"

        /** Caps the text sent to Gemini to avoid excessively large requests. */
        const val MAX_INPUT_CHARS = 10_000
    }
}
