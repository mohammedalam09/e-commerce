# Project context

Status: VERIFIED FROM REPOSITORY / PLAN-ONBOARDING

## Product and domain
- E-commerce platform supporting signup/login, user profiles and addresses, product browsing, inventory and stock administration, cart, order checkout, payment simulation, shipment persistence, and notification persistence.
- Implemented checkout is an orchestrated asynchronous saga. Inventory reserves first, then payment authorization/capture, shipping creation, and notification enqueueing precede order confirmation.
- Confirmed cancellation and participant failures use persisted compensation/recovery flows.
- Payment, carrier and external delivery integrations are foundations/simulations, not live integrations.
- Assumption: no production SLO or deployment target is established by repository evidence.

## Repository ownership
- Standalone Maven modules: `api-gateway`, `discovery-service`, `user-service`, `cart-service`, `product-service`, `inventory-service`, `order-service`, `payment-service`, `shipping-service`, and `notification-service`.
- No root Maven aggregator POM was found. Each module builds independently.
- Eureka discovery provides service registration; API Gateway is the external application entry point.
- Supporting local infrastructure is Docker Compose plus PostgreSQL, MySQL, MongoDB, Cassandra, Redis, Kafka, Debezium, Prometheus, Loki, Alloy, Grafana and Zipkin.

## Technology versions
- Java 25.
- Spring Boot 4.2.0 in every module POM inspected.
- Spring Cloud BOM 2026.0.0.
- Springdoc 3.3.0 in application POMs inspected except discovery.
- Lombok 1.18.48 where declared.
- Kafka 4.1.1, PostgreSQL 18, Cassandra 5.0, MongoDB 8, MySQL 8.4 in Compose.
- Prometheus v3.5.0, Loki 3.5.0, Grafana 11.6.0, Alloy v1.8.3 and Zipkin 3.5 in Compose.
- Resolved transitive dependency versions and vulnerability status are unverified.

## Build and local commands
- Maven executable and Maven wrapper were not found. Existing source POMs support standard `mvn ...` commands per module.
- Docker Compose start: `docker compose up --build --remove-orphans`.
- Local Compose builds skip tests in inline Dockerfiles.
- Maven test/build, coverage and Compose runtime validation were not run during onboarding.
- External CI/CD is not present in the inspected repository; no `.github/workflows` directory was found.

## APIs and external integrations
- External routes are primarily under `/api/**` through port 8080.
- Public: signup/login and product feed. Authenticated: user, address, cart, order, payment, shipping and notification routes.
- Inventory admin routes require `ADMIN`; internal inventory reservation/stock operations use a service token.
- API Gateway exposes aggregate and per-service OpenAPI routes.
- Kafka: order saga commands/results/events, cart confirmation events and inventory CDC projection.
- Debezium: PostgreSQL logical replication CDC for `inventory_products` into Kafka and MongoDB.
- Payment, shipping and notification are simulated/persistence foundations; no live provider, carrier or email integration is implemented.

## Authentication and authorization
- User Service issues 15-minute JWTs with subject and role claims.
- API Gateway validates JWTs and replaces caller-supplied `X-User-Id` with the verified subject.
- Downstream services independently validate JWT/forwarded identity.
- Redis-backed logout/token revocation is implemented in several services.
- Separate service-token filters protect internal participant endpoints.
- Audience claims are not present in issued JWTs. No uniform audience or operation-scope model was verified.

## Persistence and transactions
- PostgreSQL/JPA/Flyway: user and inventory databases.
- MySQL/JPA/Flyway: payment, shipping and notification databases.
- MongoDB: product feed projection.
- Cassandra: order-by-ID and customer/time order views.
- Redis: carts and token revocation.
- Service-entry transaction boundaries use JPA/Spring transaction conventions.
- Inventory uses pessimistic locking and a transactional reservation lifecycle.
- Cassandra dual-view writes and database/Kafka effects are separate; no demonstrated atomic cross-store commit.

## Caching and asynchronous processing
- Redis caches cart state and confirmation deduplication state.
- No general read-through caching was found for product or order reads.
- Kafka listeners implement saga and CDC processing with retries and DLT routing.
- Scheduled order recovery rescans persisted pending/confirmed states.
- The cart retains items until confirmed events consume the checkout cart version.

## Configuration and environment
- Application configuration is YAML under each service.
- Secrets and local infrastructure credentials come from root `.env` and environment variables.
- User and inventory are separate PostgreSQL databases and credentials on one server.
- Payment, shipping and notification are separate MySQL databases and credentials on one server.
- Management endpoints use internal port 9000 and expose health, info and Prometheus.
- OpenAPI server URLs are gateway-relative/configurable.

## Observability
- Prometheus metrics, Loki log collection, Grafana dashboards and Zipkin tracing are in Compose.
- Structured Logstash console logging is configured in services.
- Tracing is propagated over HTTP and enabled for product Kafka listeners.
- Zipkin uses in-memory storage; traces are lost on restart.
- Default application sampling is 0.1, while Compose overrides it to 1.0.
- No alert rules or persistent long-term trace storage were found.

## Testing
- Existing tests: 32 test methods across 12 Java test classes.
- Gateway, discovery, user, inventory, order, payment, shipping and product have test sources.
- Cart and notification have no test source files.
- Inventory/user tests use H2 and often disable Flyway/Kafka.
- No Testcontainers or coverage plugin/report was found.
- Existing Surefire reports are stale/unverified; an order report records prior startup errors.

## Deployment
- Local deployment is Docker Compose; no Kubernetes, Helm or Terraform configuration was found.
- Three services have explicit Dockerfiles; others use Compose inline Maven builds.
- No CI workflow or deployment pipeline was found.
- Production deployment, ownership, backup and restore procedures are unknown.

## Existing conventions
- Java uses constructor injection, validated DTOs and thin controllers.
- Spring services use constructor-injected service/repository dependencies and centralized exception handlers.
- Public contracts are DTO-based; internal DTOs are duplicated across saga participants.
- Database migrations use Flyway or JPA schema action depending on the service.
- SQL migration instructions prohibit editing applied migrations.
- Pre-existing worktree changes must be preserved. The onboarding baseline contains modified Compose/application YAML and user-migration deletions/additions.
