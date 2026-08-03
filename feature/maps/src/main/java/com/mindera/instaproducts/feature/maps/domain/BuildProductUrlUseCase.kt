package com.mindera.instaproducts.feature.maps.domain

import java.net.URLEncoder

/**
 * Builds a retailer product-search universal link from a resolved product. The result is a normal
 * `https://...` URL so Android can hand it to the retailer app when that app claims the domain, or
 * fall back to the browser otherwise.
 */
class BuildProductUrlUseCase {
    operator fun invoke(
        retailer: ProductRetailer,
        productName: String,
    ): String {
        require(productName.isNotBlank()) { "productName must not be blank" }

        val encodedQuery = URLEncoder.encode(productName.trim(), "UTF-8")
        return when (retailer) {
            ProductRetailer.MARKS_AND_SPENCER -> "https://www.marksandspencer.com/l/search/?q=$encodedQuery"
            ProductRetailer.SAINSBURYS -> "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=$encodedQuery"
            ProductRetailer.WAITROSE -> "https://www.waitrose.com/ecom/search?query=$encodedQuery"
        }
    }
}
