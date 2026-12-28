# Prioritized improvement roadmap

Status: PLAN only. No roadmap item is approved for implementation.

## Mandatory before production-like use

1. **Eliminate fallback signing credentials and require managed JWT configuration.**
   - Require startup failure if the signing key is absent.
   - Revoke/rotate fallback keys if used in any deployed environment.
   - Add audience and operation-scope validation.

2. **Establish service identity and least-privilege internal authorization.**
   - Replace or narrow the shared internal service token.
   - Constrain internal APIs to their participant operations.
   - Enforce resource ownership for payment and shipment creation.

3. **Resolve migration compatibility before applying user-service configuration changes.**
   - Compare the old V1/V2/V3 migration history with the new V1 replacement.
   - Use an approved isolated-database compatibility plan.
   - Verify existing database data, ownership and rollback.

4. **Make cross-store and saga recovery behavior explicit and testable.**
   - Cover crash windows between Cassandra view writes and Kafka/HTTP effects.
   - Validate retries, idempotency, duplicate effects, DLT replay and compensation.
   - Test real isolated databases and broker behavior.

5. **Establish executable build and test gates.**
   - Supply Maven in CI or a Maven wrapper.
   - Run focused and cross-service tests with isolated dependencies.
   - Add cart and notification test suites.

6. **Implement production readiness controls.**
   - Define backup/restore, disaster recovery and Debezium slot monitoring.
   - Set alerting and persistent trace retention.
   - Remove unintended direct/local trust exposures from deployed topology.

## Recommended improvements

1. **Improve cart corruption handling and concurrent update semantics.**
   - Distinguish missing Redis keys from deserialization failures.
   - Use atomic compare-and-set or a suitable Redis transaction model for concurrent mutations.

2. **Reduce Cassandra recovery and data-scan risk.**
   - Replace `ALLOW FILTERING` scans with designed indexes or partitioned recovery tables.
   - Limit/partition scheduled recovery work.
   - Remove or manage process-local lock state.

3. **Improve Kafka throughput and resilience configuration.**
   - Evaluate partitioning and replication factor for topic workload.
   - Configure explicit timeouts and bounded synchronous waits.
   - Add lag/DLT monitoring and replay runbooks.

4. **Paginate service histories and add database indexes.**
   - Add pagination to payment, shipping and notification history APIs.
   - Evaluate MongoDB indexes for brand, color and size filters.
   - Replace regex filtering if collection size warrants it.

5. **Improve build and release reproducibility.**
   - Consider a Maven parent or shared BOM for version/plugin management.
   - Use pinned, non-root multi-stage runtime images.
   - Add CI build/test/security gates and artifact rollback.

6. **Establish a performance baseline.**
   - Record endpoint P50/P95/P99, pool saturation, GC, Kafka lag and database latency.
   - Load-test checkout, CDC, product feed, cart and recovery scenarios.
   - Set capacity and availability targets before scaling changes.

7. **Add contract and negative integration tests.**
   - Cart-to-order checkout payload contracts.
   - Cross-customer authorization.
   - Revoked/expired/wrong-audience JWT behavior.
   - CDC replay and dead-letter recovery.

## Explicitly not required by this onboarding
- Dependency/framework upgrade.
- New architecture or service introduction.
- Live payment, carrier or notification provider integration.
- Application source change.
- Production access or deployment.
