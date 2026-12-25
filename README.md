# e-commerce

## Run the local services

Copy `.env.example` to `.env`. Generate `JWT_SECRET` with `openssl rand -base64 32` and replace
each `replace-with-...` value with a different random value. For passwords and
`INVENTORY_SERVICE_TOKEN`, `openssl rand -hex 24` produces safe local values. Then start the
services from the repository root:

```bash
docker compose up --build
```

This starts PostgreSQL, Redis, MongoDB, Kafka, the Eureka registry, the user, inventory, shipping,
and notification services, and API Gateway. Open the Eureka dashboard at `http://localhost:8761`;
use API Gateway at `http://localhost:8080` as the application entry point. The user API console is
at `http://localhost:8080/Users/login`. Databases and Kafka stay inside the Compose network, with
data persisted in named volumes.
This starts the services in `docker-compose.yml`, including PostgreSQL, Redis, the Eureka registry,
the user service, and API Gateway. On first startup, PostgreSQL provisions the service roles and
databases, and Flyway creates the user schema before applying the address migrations. Open the
Eureka dashboard at `http://localhost:8761`; use API Gateway at `http://localhost:8080` as the
application entry point. The user API console is at `http://localhost:8080/Users/login`.
PostgreSQL and Redis stay inside the Compose network, with data persisted in named volumes.
PostgreSQL is also available from your host at `localhost:5433`. Connect from the host with:

```bash
psql -h localhost -p 5433 -U ecommerce -d ecommerce_users
```

The user service exposes signup and login at `/api/auth/signup` and `/api/auth/login`, authenticated
profile and account deletion endpoints at `/api/users`, and authenticated address create/list
endpoints at `/api/user/address`, with partial updates via `PATCH` and delete at
`/api/user/address/{addressId}`.

Inventory, shipping, and notification register with Eureka automatically and listen on host ports
8082, 8083, and 8084 respectively.

## Inventory CDC

The Inventory database starts with PostgreSQL logical WAL enabled. Compose provisions
`ecommerce_inventory.public.inventory_products`, and Debezium streams its row changes to Kafka topic
`ecommerce.inventory.public.inventory_products`. The existing Product Service CDC listener consumes
the Debezium envelopes and projects active products into MongoDB; inactive or deleted source rows
are removed from the product feed. The Inventory Service maintains the source table from stock write
operations. `InventoryRequest` may include `sku`, `brand`, `color`, `size`, `price`, `currency`, and
`active`; omitted catalog fields default to `SKU-<productId>`, `0`, `USD`, and `active=true`. The
`available_quantity` projection is recalculated across seller and warehouse inventory rows after each
stock mutation. The Product Service remains read-only.