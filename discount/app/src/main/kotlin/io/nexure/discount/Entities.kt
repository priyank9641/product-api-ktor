package io.nexure.discount

import io.nexure.discount.Products.primaryKey
import org.ktorm.entity.Entity
import org.ktorm.schema.decimal
import org.ktorm.schema.varchar
import java.math.BigDecimal
import java.util.Date

interface ProductDiscountEntity : Entity<ProductDiscountEntity> {
    companion object : Entity.Factory<ProductDiscountEntity>()

    var id: Long
    var productId: String
    var discountId: String
    var percent: BigDecimal
    var createdAt: Date
}

interface ProductEntity : Entity<ProductEntity> {
    companion object : Entity.Factory<ProductEntity>()

    var id: Long
    var name: String
    var basePrice: BigDecimal
    var country: String
}