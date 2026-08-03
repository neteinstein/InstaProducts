package com.mindera.instaproducts.feature.productidentification.domain

import com.mindera.instaproducts.feature.maps.domain.ProductRetailer

/**
 * A single retailer product [ProductRepository] identified from a shared video's text.
 */
data class ResolvedProduct(
    val name: String,
    val retailer: ProductRetailer,
    val url: String,
)
