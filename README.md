# e-commerce

## High-level data flow

![High-level architecture and data flow](docs/architecture/high-level-data-flow.svg)

## Run the local services

Copy `.env.example` to `.env`. Set `USER_DB_PASSWORD`, `PRODUCT_DB_PASSWORD`, and
`INVENTORY_DB_PASSWORD` to local database passwords, set `INVENTORY_SERVICE_TOKEN` to a
random value with at least 32 characters (for example, `openssl rand -hex 32`), and set
`JWT_SECRET` to the output of
`openssl rand -base64 32`. Set `GRAFANA_ADMIN_PASSWORD` to a strong local password. When updating an
existing `.env`, add the new Grafana and tracing settings from `.env.example` without replacing
local secrets. Then start the services from the repository root:

```bash
docker compose up --build
```

This starts PostgreSQL, MongoDB, Cassandra, Kafka, Debezium Connect, three MySQL databases, Redis,
the Eureka registry, the user, order, cart, product, inventory, payment, shipping, and notification
services, API Gateway, and the observability stack. Open the Eureka dashboard at
`http://localhost:8761`; use API Gateway at `http://localhost:8080` as the application entry
point. The user API console is at
`http://localhost:8080/Users/login`.
Open Grafana at `http://localhost:3000` (credentials from `.env`), Zipkin at
`http://localhost:9411`, and Prometheus at `http://localhost:9090`. Grafana is provisioned with
Prometheus metrics, Loki logs, and Zipkin traces. Each Spring service exposes its health and
Prometheus endpoints on the internal-only management port `9000`; those endpoints are not published
to the host or routed through API Gateway. HTTP traces propagate from API Gateway through
participating instrumented Spring services. Container stdout logs are collected into Loki with trace
IDs for correlation. Product Service
Kafka listener spans are enabled; Debezium CDC events start independent traces because the connector
does not propagate the originating inventory request's trace context. Zipkin uses its default
in-memory storage, so traces are lost when its container restarts. Docker socket access is required
by Alloy to collect container logs. `TRACING_SAMPLING_PROBABILITY` defaults to `1.0` in the local
Compose environment; lower it for higher-volume deployments.
Compose currently caps most service containers at `100M` for a local low-memory experiment.
Cassandra has a `2G` cap, a `512M` heap, and a `512M` direct-memory cap; Kafka has a `768M` cap
and `384M` heap. Zipkin has a `512M` cap and `256M` Java heap. Each MySQL container has a `512M`
cap, with its InnoDB buffer pool reduced to `64M`, a 20-connection limit, and Performance Schema
disabled. Java service heap settings are percentage-based; Debezium's heap is also reduced. These
limits are intentionally aggressive and may still cause services to fail during startup or be
OOM-killed. If that happens, raise the affected service's `mem_limit` and heap settings together.
User-service and inventory-service use separate PostgreSQL containers at `localhost:5433` and
`localhost:5436`. Product-service uses MongoDB at `localhost:27017`; order-service uses Cassandra
at `localhost:9042`. Payment, shipping, and notification each use their own MySQL database at
`localhost:3307`, `localhost:3308`, and `localhost:3309`. These databases have separate persistent
volumes. Add the new database credentials from `.env.example` to an existing `.env` without
replacing your local secrets.
Connect to the user database with:

```bash
psql -h localhost -p 5433 -U ecommerce -d ecommerce_users
```

Connect to MongoDB with the credentials and database configured in `.env`:

```bash
mongosh "mongodb://<PRODUCT_DB_ADMIN>:<PRODUCT_DB_PASSWORD>@localhost:27017/<PRODUCT_DB_NAME>?authSource=admin&uuidRepresentation=standard"
```

Connect to Cassandra with:

```bash
cqlsh localhost 9042
```

Connect to the inventory database with:

```bash
psql -h localhost -p 5436 -U ecommerce -d ecommerce_inventory
```

The existing PostgreSQL volumes are not deleted or migrated by this change. Cassandra and MongoDB
start with new empty volumes; existing PostgreSQL order/product records remain in their old volumes
and are not copied automatically.

The user service exposes public signup and login at `/api/auth/signup` and `/api/auth/login`,
authenticated profile and account deletion endpoints at `/api/users`, and authenticated address
create/list endpoints at `/api/user/address`, with partial updates via `PATCH` and delete at
`/api/user/address/{addressId}`. Signup and login issue 15-minute JWTs with the user UUID as the
subject and email as a claim. API Gateway validates protected-route JWTs and replaces any
caller-supplied `X-User-Id` with the verified subject. User, order, cart, and inventory services
independently validate JWTs; user, order, and inventory also validate forwarded identity where
applicable. Set `JWT_SECRET` in the ignored
root `.env`; the identity service, gateway, and downstream services must use the same Base64 key.
Product-service provides public, read-only product-feed APIs; inventory-service owns catalog and
stock changes. The feed supports optional `brand`, `color`, `size`, and `availableOnly` filters,
plus standard page/size parameters, for example
`GET /api/products?brand=Acme&color=Blue&size=M&availableOnly=true&page=0&size=20`. User-interest
personalization requires interest data and is not implemented yet.

Inventory-service admin endpoints (via `http://localhost:8080`) require an `ADMIN` JWT:

| Method | Path | Access |
| --- | --- | --- |
| `GET` | `/api/inventory/products` | `ADMIN` |
| `GET` | `/api/inventory/products/{productId}` | `ADMIN` |
| `POST` | `/api/inventory/products` | `ADMIN` |
| `PUT` | `/api/inventory/products/{productId}` | `ADMIN` |
| `PATCH` | `/api/inventory/products/{productId}/stock` | `ADMIN` |
| `DELETE` | `/api/inventory/products/{productId}` | `ADMIN` |

Create accepts SKU, name, description, brand, color, size, price, currency, and `initialQuantity`.
Update changes product details only. Stock adjustments apply a non-zero `quantityDelta` and save
the required reason in adjustment history. Deletes deactivate products rather than erasing records.
User-service includes the user's role in new JWTs; to provision an administrator, update that user's `role` to
`ADMIN` in the user database and log in again to issue a token with the new role. For example, in the
`ecommerce_users` database:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Order placement asks inventory-service to reserve stock before saving the order; cancelling an
order releases its reservation. These internal reservation endpoints are protected by a
service-to-service token, are not exposed through API Gateway, and support idempotent retries.
Inventory-service also has an internal fulfillment operation for the later shipping workflow.
Inventory PostgreSQL runs with logical WAL replication. Debezium captures the
`public.inventory_products` table, publishes its initial snapshot and subsequent changes to Kafka,
and Product Service projects those events into its MongoDB read model. Product Service includes
SKU, price, currency, active/sellable state, available quantity, and the brand, color, and size
attributes used by feed filters. Product names and descriptions, `reserved_quantity`, and internal
adjustment and reservation tables are excluded from the CDC stream. Images, videos, and other
presentation media remain outside inventory CDC and should be served by the CDN. Product Service
does not yet resolve CDN content because no CDN URL or manifest contract is configured. Changes are
asynchronous; a successful inventory write may take a short time to appear in the product feed.
Kafka offsets, connector
configuration, and Inventory PostgreSQL data are persisted in their respective volumes. The
events that still fail after retries are sent to the
`product-service-inventory-cdc.DLT` Kafka topic for inspection and replay. The existing
`inventory/` project is unchanged; the running service is the new
`inventory-service/`.
Order-service accepts authenticated order placement at `POST /api/orders`; include product IDs and
positive quantities in the request. Inventory reservations check stock before the order is saved.
Orders can be cancelled while pending with `PATCH /api/orders/{orderId}/cancel`, which releases the
reservation. Cassandra stores a customer/time-ordered history view and an order-ID lookup view;
`GET /api/orders` returns at most the customer's latest 50 orders.
Cart-service is registered with Eureka, independently protects its routes, and is available through
the `/api/cart/**` gateway route; its domain APIs are not implemented yet.

The new `payment-service/`, `shipping-service/`, and `notification-service/` modules are independent
Spring Boot services and use MySQL with Flyway-managed schemas. Their APIs require a valid user JWT:

| Service | API | Behavior |
| --- | --- | --- |
| Payment | `POST /api/payments` | Records a payment initiation; optional `Idempotency-Key` |
| Payment | `GET /api/payments` and `/api/payments/{paymentId}` | Reads only the authenticated customer's payments |
| Shipping | `POST /api/shipping/shipments` | Creates a shipment for the authenticated customer |
| Shipping | `GET /api/shipping/shipments` and `/{shipmentId}` | Reads only the authenticated customer's shipments |
| Shipping | `PATCH /api/shipping/shipments/{shipmentId}/status` | Advances shipment status; requires `ADMIN` |
| Notification | `POST /api/notifications` | Queues an in-app or email notification as `PENDING` |
| Notification | `GET /api/notifications` and `/{notificationId}` | Reads only the authenticated customer's notifications |

These are persistence foundations, not payment-gateway, carrier, or email-provider integrations.
Payment initiation does not charge a payment method, shipments are not yet triggered from order
events, and queued notifications are not delivered. No card numbers or security codes are accepted.

```text
Admin UI --JWT/ADMIN--> API Gateway --> Inventory Service --> Inventory PostgreSQL
                                             ^                    |
                                             |                    +-- Debezium --> Kafka --> Product Service --> MongoDB
Customer --JWT-------> API Gateway --> Order Service --service token--> reservation lifecycle
Customer --------------------------------------public GET-----------> Product Service feed
```