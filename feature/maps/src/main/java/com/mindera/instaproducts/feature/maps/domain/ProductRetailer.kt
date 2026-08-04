package com.mindera.instaproducts.feature.maps.domain

/**
 * The only supported retailers for this product-identification flow. Sainsbury's is the preferred
 * retailer for every product; Argos is used only as a fallback when a product (or a close
 * equivalent) isn't sold by Sainsbury's.
 */
enum class ProductRetailer(
    val apiValue: String,
    val displayName: String,
) {
    SAINSBURYS(apiValue = "sainsburys", displayName = "Sainsbury's"),
    ARGOS(apiValue = "argos", displayName = "Argos"),
    ;

    companion object {
        fun fromApiValue(value: String): ProductRetailer? = entries.firstOrNull { it.apiValue == value }
    }
}
