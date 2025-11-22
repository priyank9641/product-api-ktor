# Country-Based Product API (Kotlin + Ktor + PostgreSQL)

## What it does
- Stores products
- Stores applied discounts (per product)
- Calculates `finalPrice = basePrice × (1 - totalDiscount%) × (1 + VAT%)`
- Ensures the *same discount id* cannot be applied more than once to the same product, even under concurrent requests.

Supported VAT:
- Sweden: 25%
- Germany: 19%
- France: 20%

## Requirements
- JDK 17+
- Docker & Docker Compose (for Postgres), or a running PostgreSQL instance
- Gradle (wrapper included)

## Run with Docker Compose 
   Start Postgres and App:
   ```bash
   docker-compose up -d
   ```

The server listens on http://localhost:8080

## Running the concurrency test

Start DB and app as above.

   Run tests:
   ```bash
   ./gradlew test --info
   ```
The test `same discount applied concurrently only once` will issue many concurrent HTTP requests and assert only one discount row exists.

## Notes

Concurrency safety is enforced at DB level with a UNIQUE(product_id, discount_id) constraint and INSERT ... ON CONFLICT DO NOTHING.

Discounts are additive (sum of percentages). We cap total discounts just below 100% (99.99%) to avoid negative prices.