package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Domain model containing build-time store configuration flags.
 *
 * @property storeName Unique name of the store flavor (e.g. "myket", "bazaar", "standard").
 * @property isMyket Flag indicating if the current variant is the Myket build flavor.
 * @property isBazaar Flag indicating if the current variant is the Cafe Bazaar build flavor.
 * @property showOtherStores Flag indicating whether additional store options can be displayed.
 */
data class StoreConfig(
    val storeName: String,
    val isMyket: Boolean,
    val isBazaar: Boolean,
    val showOtherStores: Boolean
)
