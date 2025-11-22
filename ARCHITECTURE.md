## Overview

### Ktor server exposing two endpoints:

 - GET /products?country={country} — returns products in that country with finalPrice.

 - PUT /products/{id}/discount — apply discount to a product idempotently.

### PostgreSQL database:

    products table — base products.

    product_discounts table — applied discounts; UNIQUE(product_id, discount_id) ensures the same discount cannot be applied twice.

### Concurrency approach:

    DB-level uniqueness.

    If multiple parallel requests try to apply the same discount:
    
    One insert succeeds
    
    All others fail with Postgres SQLSTATE 23505 (unique_violation)
    
    These cases are treated as idempotent success (discount already applied)

    No in-memory locks or optimistic-locking; the DB is the source of truth and enforces idempotency and atomicity.

### Sequence diagrams

## GET /products

    participant Client
    participant Server
    participant DB
    Client->>Server: GET /products?country=Sweden
    Server->>DB: SELECT products WHERE country='Sweden'
    DB-->>Server: rows
    Server->>DB: SELECT product_discounts WHERE product_id IN (..)
    DB-->>Server: discount rows
    Server-->>Client: 200 OK [list of products + finalPrice]

## PUT /products/{id}/discount

    participant Client
    participant Server
    participant DB
    Client->>Server: PUT /products/p-sw-1/discount {discountId, percent}
    Server->>DB: SELECT 1 FROM products WHERE id='p-sw-1'  (verify exists)
    DB-->>Server: product exists
    Server->>DB: INSERT INTO product_discounts (...) ON CONFLICT DO NOTHING
    alt insert succeeded
    DB-->>Server: 1 row inserted
    Server-->>Client: 200 OK {status: applied}
    else conflict (already present)
    DB-->>Server: 0 rows changed
    Server-->>Client: 200 OK {status: already_applied}
    end

### Why DB-level enforcement?

It is simple, robust, and scalable across multiple app instances.
Using a database uniqueness constraint avoids race conditions that are hard to get right with only application-level locking.

# Notes, design choices & small tradeoffs

1. **Discount aggregation**: I implemented totalDiscount% as the **sum** of discount percents (additive). This matches the text `totalDiscount%` and is the simplest interpretation.

2. **Cap at 99.99%**: To prevent negative/zero final prices when discounts add to >=100%.

3. **Idempotent response**: `PUT /products/{id}/discount` returns HTTP 200 in both the "applied" and "already_applied" cases (no side effect).

4. **Test approach**: The provided test uses actual HTTP requests and assumes the app is running.

5. **Persistence requirement**: No in-memory maps are used. The DB is the single source of truth.
