package com.mindera.instaproducts.core.history.domain

/**
 * A minimal snapshot of one product a share resolved to, kept purely for
 * display in the history list - see [HistoryEntry]. Deliberately doesn't depend on
 * `feature:productidentification`'s `ResolvedProduct` - core modules never depend on feature modules, only
 * the other way around - so `feature:share` maps `ResolvedProduct` down to this shape when
 * recording a finished share (see `RecordHistoryEntryUseCase`'s call site in
 * `ProcessSharedUrlWorker`).
 */
data class HistoryProduct(
    val name: String,
    val retailer: String,
    val url: String,
)
