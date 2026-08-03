package com.mindera.instaproducts.feature.share.work

/**
 * Contract for the result notification's tap action. `feature:share` builds an implicit
 * [android.content.Intent] scoped to the app's own package with this action, rather than
 * referencing `:app`'s launcher activity directly - `:app` depends on `feature:share`, not the
 * other way around. `:app` declares a matching `<intent-filter>` on its launcher activity and
 * reads this extra back out to call `ProductLinkLauncher` once it's actually resumed.
 */
object ShareDeepLink {
    const val ACTION_OPEN_PRODUCT_URL = "org.mindera.instaproducts.action.OPEN_PRODUCT_URL"
    const val EXTRA_PRODUCT_URL = "org.mindera.instaproducts.extra.PRODUCT_URL"
}
