package com.clothingfinder.app.data.checklist

/**
 * S-15: Device-local purchase status record for a single outfit item.
 *
 * [isPurchased] reflects only what the user has manually recorded.
 * It does NOT confirm payment, delivery, or stock availability.
 */
data class ChecklistEntity(
    val outfitId: String,
    val listingId: String,
    /** true = user manually marked as Purchased; false = Not Purchased (default). */
    val isPurchased: Boolean = false,
)
