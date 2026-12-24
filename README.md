# e-commerce

## Run the local services

Copy `.env.example` to `.env`. Set `POSTGRES_PASSWORD` to a local database password and set
`JWT_SECRET` to the output of `openssl rand -base64 32`. Then start the services from the
repository root:

```bash
docker compose up --build
```

This starts PostgreSQL, Redis, MongoDB, Kafka, the Eureka registry, the user, inventory, shipping,
and notification services, and API Gateway. Open the Eureka dashboard at `http://localhost:8761`;
use API Gateway at `http://localhost:8080` as the application entry point. The user API console is
at `http://localhost:8080/Users/login`. Databases and Kafka stay inside the Compose network, with
data persisted in named volumes.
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