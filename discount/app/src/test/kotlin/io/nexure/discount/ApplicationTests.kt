package io.nexure.discount

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.coroutines.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.sql.DriverManager

class ApplicationTests {

    private val jdbc =
        "jdbc:postgresql://host.docker.internal:5432/productdb?sslmode=disable"

    private val user = "postgres"
    private val pass = "postgres"

    @Test
    fun `test db connection`() {
        DriverManager.getConnection(jdbc, user, pass).use { conn ->
            println("Connected to Postgres version: ${conn.metaData.databaseProductVersion}")
        }
    }

    @Test
    fun `same discount applied concurrently only once`() = testApplication {

        // inject real repository pointing to external Postgres
        val repo = ProductRepository(jdbc, user, pass)

        application {
            module(repo)
        }

        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        val productId = "prod-1"
        val discountId = "concurrent-unique-50"
        val url = "/products/$productId/discount"
        val attempts = 40

        // run 40 concurrent requests to simulate race condition
        val responses = coroutineScope {
            List(attempts) {
                async {
                    client.put(url) {
                        contentType(ContentType.Application.Json)
                        setBody(DiscountRequest(discountId, 10.0))
                    }
                }
            }.awaitAll()
        }

        println("Statuses: ${responses.groupingBy { it.status.value }.eachCount()}")

        // fetch product after concurrency to ensure discount applied once
        val products: List<ProductResponse> =
            client.get("/products?country=Sweden").body()

        val product = products.first { it.id == productId }
        val appliedCount = product.discounts.count { it.discountId == discountId }

        assertEquals(
            1,
            appliedCount,
            "Discount must be inserted exactly once even under concurrency"
        )
    }
}
