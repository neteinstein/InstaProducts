package com.mindera.instaproducts.feature.maps.domain

/**
 * The only supported retailers for this product-identification flow.
 */
enum class ProductRetailer(
    val apiValue: String,
    val displayName: String,
) {
    MARKS_AND_SPENCER(apiValue = "marks_and_spencer", displayName = "M&S"),
    SAINSBURYS(apiValue = "sainsburys", displayName = "Sainsbury's"),
    WAITROSE(apiValue = "waitrose", displayName = "Waitrose"),
    ;

    companion object {
        fun fromApiValue(value: String): ProductRetailer? = entries.firstOrNull { it.apiValue == value }
    }
}
