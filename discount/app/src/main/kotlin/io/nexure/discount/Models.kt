package io.nexure.discount

import kotlinx.serialization.Serializable

@Serializable
data class DiscountRequest(
    val discountId: String,
    val percent: Double
)

@Serializable
data class ProductResponse(
    val id: String,
    val name: String,
    val basePrice: Double,
    val country: String,
    val discounts: List<AppliedDiscount>,
    val finalPrice: Double
)

@Serializable
data class AppliedDiscount(
    val discountId: String,
    val percent: Double
)