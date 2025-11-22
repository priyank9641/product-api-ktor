package io.nexure.discount

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.server.response.*
import io.ktor.server.request.*

const val DISCOUNT_ENDPOINT = "/discount"

fun main() {
    val jdbc = System.getenv("JDBC_DATABASE_URL") ?: "jdbc:postgresql://localhost:5432/productdb"
    val user = System.getenv("JDBC_DATABASE_USERNAME") ?: "postgres"
    val pass = System.getenv("JDBC_DATABASE_PASSWORD") ?: "postgres"

    val repo = ProductRepository(jdbc, user, pass)

    embeddedServer(
        Netty,
        port = 8080,
        host = "0.0.0.0"
    ) {

        install(ContentNegotiation) {
            json()
        }
        module(repo)
    }.start(wait = true)
}

fun Application.module(repository: ProductRepository) {
    install(ContentNegotiation) { json() }

    routing {
        get("/products") {
            val country = call.request.queryParameters["country"]
                ?: return@get call.respondText(
                    "Missing country query param",
                    status = HttpStatusCode.BadRequest
                )

            val products = repository.listProductsByCountry(country)
            call.respond(products)
        }

        put("/products/{id}/discount") {
            val id = call.parameters["id"]
                ?: return@put call.respondText(
                    "Missing product id",
                    status = HttpStatusCode.BadRequest
                )
            val req = call.receive<DiscountRequest>()

            try {
                val applied = repository.applyDiscount(id, req.discountId, req.percent)
                if (applied) call.respond(HttpStatusCode.Created, "Discount applied")
                else call.respond(HttpStatusCode.OK, "Discount already applied (idempotent)")

            } catch (e: NoSuchElementException) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to e.message))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to e.message))
            } catch (e: Exception) {
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (e.message ?: "unknown")))
            }
        }
    }

}
