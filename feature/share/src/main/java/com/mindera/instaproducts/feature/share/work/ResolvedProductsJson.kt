package com.mindera.instaproducts.feature.share.work

import com.mindera.instaproducts.feature.maps.domain.ProductRetailer
import com.mindera.instaproducts.feature.productidentification.domain.ResolvedProduct
import org.json.JSONArray
import org.json.JSONObject

/**
 * `androidx.work.Data` only supports primitives (strings, primitive arrays, ...) - there's no way
 * to attach a `List<ResolvedProduct>` to a `WorkInfo` directly. [ProcessSharedUrlWorker]
 * serializes the ranked list Gemini returned to this JSON string under
 * [ProcessSharedUrlWorker.KEY_PRODUCTS_JSON] on success; `ShareViewModel` parses it back out with
 * [toResolvedProducts] once it observes that `WorkInfo`. Kept `internal` (not `private`) so it's
 * shared between those two call sites - both inside `feature:share` - without becoming part of
 * any other module's contract.
 */
internal fun List<ResolvedProduct>.toJson(): String {
    val array = JSONArray()
    forEach { product ->
        array.put(
            JSONObject().apply {
                put("name", product.name)
                put("retailer", product.retailer.apiValue)
                put("url", product.url)
            },
        )
    }
    return array.toString()
}

internal fun String.toResolvedProducts(): List<ResolvedProduct> {
    val array = JSONArray(this)
    return (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        val retailer =
            requireNotNull(ProductRetailer.fromApiValue(item.getString("retailer"))) {
                "Unsupported retailer in worker payload"
            }
        ResolvedProduct(
            name = item.getString("name"),
            retailer = retailer,
            url = item.getString("url"),
        )
    }
}
