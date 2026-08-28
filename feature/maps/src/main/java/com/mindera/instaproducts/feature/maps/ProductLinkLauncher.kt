package com.mindera.instaproducts.feature.maps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.mindera.instaproducts.feature.maps.domain.BuildProductUrlUseCase
import com.mindera.instaproducts.feature.maps.domain.ProductRetailer

/**
 * Fires the Intent that opens a retailer product link. The destination is an `https://` URL, so
 * Android may open a native retailer app if it claims that domain, otherwise it falls back to the
 * user's browser automatically.
 *
 * Note: `resolveActivity` returns null on Android 11+ for https intents without a <queries>
 * manifest block, so we attempt `startActivity` directly and handle the unlikely failure case.
 */
class ProductLinkLauncher(
    private val context: Context,
    private val buildProductUrlUseCase: BuildProductUrlUseCase,
) {
    fun launch(
        retailer: ProductRetailer,
        productName: String,
    ): Boolean = launch(buildProductUrlUseCase(retailer, productName))

    fun launch(url: String): Boolean {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
