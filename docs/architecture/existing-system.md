# Existing system architecture

## Scope
This document describes the verified repository state at onboarding. It is not an approved redesign and does not change existing behavior.

## System context
Clients use API Gateway on port 8080 for external APIs. Gateway routes to Eureka-discovered Spring services. Service-specific persistence is isolated behind each service module.

```text
Client -> API Gateway -> Eureka-discovered Spring services
                         |-> User (PostgreSQL)
                         |-> Cart (Redis)
                         |-> Product (MongoDB, inventory CDC)
                         |-> Order (Cassandra)
                         |-> Inventory (PostgreSQL)
                         |-> Payment (MySQL)
                         |-> Shipping (MySQL)
                         |-> Notification (MySQL)
```

## Module boundaries

| Module | Verified responsibility | Data |
| --- | --- | --- |
| API Gateway | JWT route protection and API/OpenAPI aggregation | None |
| Discovery | Eureka registry | None |
| User | Signup, login, profiles and addresses | PostgreSQL |
| Cart | Cart operations and checkout handoff | Redis |
| Product | Public product feed and CDC projection | MongoDB |
| Inventory | Catalog, stock, reservations and fulfillment | PostgreSQL |
| Order | Orders, order snapshots and saga orchestration | Cassandra |
| Payment | Payment simulation and persisted states | MySQL |
| Shipping | Shipment persistence and statuses | MySQL |
| Notification | Notification persistence and pending state | MySQL |

## Synchronous flows
- Gateway authenticates externally exposed routes and forwards verified identity.
- Cart reads Product Service and invokes Order Service for checkout.
- Order Service invokes inventory reservation/fulfillment/release and payment/shipping/notification participants during saga processing.
- Payment, shipping and notification expose authenticated public APIs and internal participant APIs.
- Inventory public admin APIs are JWT/role protected.

## Asynchronous flows
- Checkout stores pending state before saga work and returns HTTP 202.
- Kafka carries order saga commands/results and cart order-status events.
- Inventory CDC flows through Debezium and Kafka into the Product MongoDB projection.
- Scheduled recovery retries persisted saga and notification stages.
- Product feed freshness is eventually consistent with inventory writes.

## Identity and trust boundaries
- JWT subject identifies the customer. Gateway and downstream filters normalize or validate `X-User-Id`.
- Internal participant endpoints use shared service-token configuration.
- Inventory admin operations require `ADMIN`.
- Cross-customer resource ownership is intended for order, address, payment, shipment and notification reads but needs comprehensive negative-test review.

## Data ownership
- User owns users and addresses.
- Inventory owns catalog, inventory and reservation history.
- Product owns only the projected feed read model.
- Order owns Cassandra order/history views and snapshots.
- Cart owns Redis cart state.
- Payment, shipping and notification each own their MySQL databases.

## Consistency model
- Each service database is independently committed.
- Checkout and compensation are persisted saga flows, with Kafka and HTTP participant calls as external steps.
- Inventory CDC is asynchronous and restart/replay capable.
- Cassandra order and customer views are written separately.
- Cart confirmation clearing is version-aware through a Redis Lua operation.

## Operational stack
- Compose publishes the gateway, discovery and observability ports; several data/service ports are published for local use.
- Health/readiness is exposed on internal management port 9000.
- Metrics, structured logs and traces use Prometheus, Loki/Alloy and Zipkin.
- Data volumes and Kafka/Debezium state are persisted under `data/`.

## Verified risks
- High: JWT fallback key, shared service credential, payment/shipping order-ownership gaps, account-wide revocation gap.
- High: current user migration history and schema validation compatibility.
- High: cross-store consistency gaps and Cassandra/CDC recovery behavior.
- Medium: cart corruption handling, revocation uniformity, Kafka partition/replica topology and unpaginated histories.
- Medium: no CI/CD, no Maven wrapper, and no runtime coverage evidence.
- Performance: no measured baseline or SLO evidence.
