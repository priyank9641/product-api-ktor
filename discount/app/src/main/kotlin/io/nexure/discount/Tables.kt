package io.nexure.discount

import com.sun.rowset.internal.Row
import org.ktorm.schema.*


object Products : Table<ProductEntity>("products") {
    val id = varchar("id").primaryKey()
    val name = varchar("name")
    val basePrice = decimal("base_price")
    val country = varchar("country")
}

object ProductDiscounts : Table<ProductDiscountEntity>("product_discounts") {
    val id = long("id").primaryKey()
    val productId = varchar("product_id")
    val discountId = varchar("discount_id")
    val percent = decimal("percent")
    val createdAt = datetime("created_at")
}