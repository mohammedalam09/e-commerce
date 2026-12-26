# e-commerce

## High-level data flow

![High-level architecture and data flow](docs/architecture/high-level-data-flow.svg)

## Run the local services

Copy `.env.example` to `.env` and set the example passwords to local values. PostgreSQL uses three
separate roles: `POSTGRES_ADMIN_USER` for administration, `USER_SERVICE_DB_USER` for user-service,
and `INVENTORY_DB_USER` for inventory-service. Keep their usernames distinct. MySQL uses
`MYSQL_ADMIN_USER` and `MYSQL_ADMIN_PASSWORD` for administration and separate `PAYMENT_DB_USER`,
`SHIPPING_DB_USER`, and `NOTIFICATION_DB_USER` accounts for their services; all four usernames must
be distinct. Keep
`MYSQL_ROOT_PASSWORD` as a separate bootstrap credential used only during first-time initialization;
the initialization script locks the built-in root account, and the health check uses
`MYSQL_ADMIN_USER`. Set
`INVENTORY_SERVICE_TOKEN` to a random value with at least 32 characters (for example,
`openssl rand -hex 32`), and set `JWT_SECRET` to the output of `openssl rand -base64 32`.
Set `GRAFANA_ADMIN_PASSWORD` to a strong local password. When updating an existing `.env`, add the
new database credentials and tracing settings without replacing local secrets. Rename old MySQL
`PAYMENT_DB_ADMIN`, `SHIPPING_DB_ADMIN`, and `NOTIFICATION_DB_ADMIN` keys to their corresponding
`*_DB_USER` keys, and add `MYSQL_ROOT_PASSWORD`, `MYSQL_ADMIN_USER`, and `MYSQL_ADMIN_PASSWORD`.
For an existing
PostgreSQL volume, keep `POSTGRES_ADMIN_USER` and `POSTGRES_ADMIN_PASSWORD` equal to the existing
volume's initialized administrator credentials (previously `USER_DB_ADMIN` and `USER_DB_PASSWORD`),
so the startup script can connect and create the two service roles. Existing user table ownership is
transferred to the new user-service role automatically.
Then start the services from the repository root:

```bash
docker compose up --build --remove-orphans
```

This starts one PostgreSQL container/server that ensures the separate user and inventory databases
are present during startup, and one MySQL server with separate payment, shipping, and notification
databases, plus MongoDB, Cassandra, Kafka, Debezium Connect, Redis, the Eureka registry, the user,
order, cart, product, inventory, payment, shipping, and notification services, API Gateway, and the
observability stack. Open the Eureka dashboard at
`http://localhost:8761`; use API Gateway at `http://localhost:8080` as the application entry
point. The user API console is at
`http://localhost:8080/Users/login`.
The centralized API catalog is at `http://localhost:8080/api-docs`. Sign in or create an account
with the form on the page; successful authentication loads the service specifications. The JWT is
held in browser memory for the current page session only and is cleared when the page is refreshed
or logged out. The catalog and Swagger UI assets are served by API Gateway. After login, the
gateway merges the authorized service specifications into one document at `/api/openapi`; service
groups are collapsed by default, and groups without operations are omitted. Users see the
user-facing service APIs, while admins see Inventory APIs. The JWT is used for the aggregate
document and protected API operations. Direct JSON access is available through
`/v3/api-docs/{service}`, where `service` is `user`, `product`, `inventory`, `cart`, `order`,
`payment`, `shipping`, or `notification`; those routes require the same JWT and role access.
Inventory's internal reservation/release/fulfillment endpoints are intentionally omitted;
discovery, observability, and management endpoints are not application API specifications and are
not included.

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
and `384M` heap. Zipkin has a `512M` cap and `256M` Java heap. The MySQL server has a `512M`
cap, with its InnoDB buffer pool reduced to `64M`, a 20-connection limit, and Performance Schema
disabled. Java service heap settings are percentage-based; Debezium's heap is also reduced. These
limits are intentionally aggressive and may still cause services to fail during startup or be
OOM-killed. If that happens, raise the affected service's `mem_limit` and heap settings together.
User-service and inventory-service use separate databases and service credentials on the same
PostgreSQL server at `localhost:5433`; the databases are configured by `USER_DB_NAME` and
`INVENTORY_DB_NAME`. Applications use `USER_SERVICE_DB_USER` or `INVENTORY_DB_USER`, never the
PostgreSQL administrator account.
Product-service uses MongoDB at `localhost:27017`; order-service uses Cassandra
at `localhost:9042`. Payment, shipping, and notification use separate MySQL databases on the same
server at `localhost:3307`, with distinct service credentials and one shared persistent volume.
Add the database credentials from `.env.example` to an existing `.env` without replacing local
secrets. Ensure `MYSQL_ADMIN_USER`, `PAYMENT_DB_USER`, `SHIPPING_DB_USER`, and
`NOTIFICATION_DB_USER` are distinct.
Connect to the user database with:

```bash
psql -h localhost -p 5433 -U <POSTGRES_ADMIN_USER> -d <USER_DB_NAME>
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
psql -h localhost -p 5433 -U <POSTGRES_ADMIN_USER> -d <INVENTORY_DB_NAME>
```

The existing user PostgreSQL volume is reused; the PostgreSQL container ensures the inventory
database and login exist at each server startup, including with an already initialized volume. MySQL
uses a new shared volume. The old inventory and MySQL volumes are left untouched and are not imported
automatically. If they contain data to retain, export it from the old databases before switching and
restore it into the corresponding new databases. The old database containers are removed by
`--remove-orphans`, but their volumes are not deleted.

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
stock changes. The feed supports optional `brand`, `color`, `productSize`, and `availableOnly`
filters, plus standard page/size parameters, for example
`GET /api/products?brand=Acme&color=Blue&productSize=M&availableOnly=true&page=0&size=20`. User-interest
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

Checkout is an asynchronous, orchestrated Kafka saga. `POST /api/orders` (or
`POST /api/cart/checkout`) requires product IDs and positive quantities, a `paymentMethod`
(`CREDIT_CARD`, `DEBIT_CARD`, `UPI`, `NET_BANKING`, or `WALLET`), and a complete
`shippingDestination` (`recipientName`, `phoneNumber`, `addressLine1`, `city`, `state`, `country`,
and `postalCode`). Prices are never accepted from the caller. Example checkout fields:

```json
{
  "items": [{"productId": "00000000-0000-0000-0000-000000000001", "quantity": 2}],
  "paymentMethod": "UPI",
  "shippingDestination": {
    "recipientName": "Buyer", "phoneNumber": "1234567890",
    "addressLine1": "1 Main Street", "city": "Pune", "state": "MH",
    "country": "India", "postalCode": "411001"
  }
}
```

Checkout requires a UUID `Idempotency-Key`; the order service stores the request and its current
saga stage in both Cassandra order views, then returns HTTP `202` with the order ID. Inventory
reserves stock first and snapshots authoritative SKU, unit price, and currency. The order
orchestrator persists the snapshot, asks Payment Service to authorize and capture, asks Inventory
Service to fulfill, and asks Shipping Service to persist a shipment from the supplied destination.
Only after these steps succeed does the order become `CONFIRMED`. A simulated payment decline or
terminal participant rejection starts compensation: shipment cancellation, payment void/refund,
and inventory release/restock as appropriate. Participant operations are idempotent by order ID;
persisted saga stages and scheduled recovery retry ambiguous/transient outcomes without replaying
the checkout from scratch. Saga consumers retry and route exhausted Kafka messages to their service
DLTs.

Payment Service's authorization/capture/void/refund states are a local simulation persisted in its
own database; no card/bank credentials are accepted and no payment provider is called. To exercise
the decline compensation path locally, set the optional `PAYMENT_SIMULATED_DECLINE_METHOD` to one
of the payment method names (for example `UPI`) before starting the service; leave it unset for the
default approval simulation. Shipping persists the destination and a shipment record only; no
carrier or delivery integration is configured. After confirmation, Notification Service persists an
idempotent `ORDER_CONFIRMED` notification in `PENDING`; delivery is intentionally disabled. Order
recovery independently retries notification enqueueing, and notification records remain pending
until a delivery worker is configured. Notification failures never cancel or refund a confirmed
order.

The cart version accompanies the order event so a confirmed order cannot clear cart items added
after checkout began. Cancelling a confirmed order runs a persisted compensation flow: cancel an
eligible shipment, void/refund payment, and release/restock inventory. `GET /api/orders/{orderId}`
reads the authenticated customer's current order, checkout details, and item snapshots. Cart
checkout returns HTTP `202` too and keeps the cart until it consumes a `CONFIRMED` order event.
Inventory-service's internal reserve, release, fulfill, and restock operations are protected by the
shared service token and are not public APIs. If cancellation participants are temporarily
unavailable, `PATCH /api/orders/{orderId}/cancel` returns HTTP `202` while its persisted
cancellation steps are retried; the order remains `CONFIRMED` until compensation finishes.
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
positive quantities in the request. The initial response is `202 Accepted` with `PENDING` status;
poll `GET /api/orders/{orderId}` for the final `CONFIRMED` or `FAILED` status and, on success, the
inventory-authoritative SKU/price/currency snapshot per item. `PATCH /api/orders/{orderId}/cancel`
is available for confirmed orders and releases the reservation. Cassandra stores a
customer/time-ordered history view and an order-ID lookup view; `GET /api/orders` returns at most
the customer's latest 50 orders. Cart-service is registered with Eureka, independently protects
its routes, and is available through the `/api/cart/**` gateway route; asynchronous checkout retains
the cart until the order confirmation event is consumed.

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