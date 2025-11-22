package io.nexure.discount

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.ktorm.database.Database
import org.ktorm.dsl.*
import java.sql.SQLException
import java.math.BigDecimal

class ProductRepository(url: String, user: String?, pass: String?) {
    private val ds: HikariDataSource
    private val db: Database

    init {
        val config = HikariConfig().apply {
            jdbcUrl = url
            username = user
            password = pass
            maximumPoolSize = 10
            driverClassName = "org.postgresql.Driver"
        }
        ds = HikariDataSource(config)
        // run flyway
        Flyway.configure().dataSource(ds).load().migrate()

        db = Database.connect(ds)
    }

    private fun getVatForCountry(country: String) : Double {
        return when (country) {
            "Sweden" -> 0.25
            "Germany" -> 0.19
            "France" -> 0.20
            else -> 0.0
        }
    }

    fun listProductsByCountry(country: String): List<ProductResponse> {
        val rows = db.from(Products).select()
            .where { Products.country eq country }
            .map { row ->
                val id = row[Products.id]!!
                val name = row[Products.name]!!
                val basePrice = (row[Products.basePrice]!! as BigDecimal).toDouble()
                val countryVal = row[Products.country]!!
                // get discounts
                val discounts = db.from(ProductDiscounts)
                    .select()
                    .where { ProductDiscounts.productId eq id }
                    .map { dr ->
                        AppliedDiscount(
                            discountId = dr[ProductDiscounts.discountId]!!,
                            percent = (dr[ProductDiscounts.percent]!! as BigDecimal).toDouble()
                        )
                    }
                val totalDiscountPct = discounts.sumOf { it.percent } / 100.0
                val vat = getVatForCountry(countryVal)
                val finalPrice = basePrice * (1.0 - totalDiscountPct) * (1.0 + vat)
                ProductResponse(id, name, basePrice, countryVal, discounts, finalPrice)
            }
        return rows
    }

    /**
     * Applies a discount to a product. Idempotent: inserting into product_discounts
     * will fail with unique constraint if same (product_id, discount_id) is already present.
     *
     * Returns:
     *  - true if new discount was applied,
     *  - false if discount already existed (idempotent no-op),
     *  - throws exception if product not found or other DB issue.
     */
    fun applyDiscount(productId: String, discountId: String, percent: Double): Boolean {
        // validate percent
        require(percent > 0 && percent < 100) { "percent must be >0 and <100" }

        // confirm product exists
        val exists = db.from(Products).select(Products.id).where { Products.id eq productId }.map { it[Products.id] }
            .firstOrNull() != null

        if (!exists) {
            throw NoSuchElementException("Product $productId not found")
        }

        // Attempt insert. Let DB unique constraint ensure only first succeeds.
        return try {
            db.insert(ProductDiscounts) {
                set(it.productId, productId)
                set(it.discountId, discountId)
                set(it.percent, BigDecimal.valueOf(percent))
                // created_at default handled by DB
            }
            true
        } catch (ex: SQLException) {
            // Postgres unique_violation SQLSTATE = "23505"
            if (ex.sqlState == "23505") {
                // discount already applied -> idempotent success (no update)
                false
            } else {
                throw ex
            }
        }
    }
}