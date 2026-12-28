# Definition of done

Mark PASS, FAIL, NOT RUN or N/A (with rationale) for each applicable criterion. No mandatory FAIL or NOT RUN can be labeled ready without explicitly describing the gap for human decision.

- Requirements and acceptance criteria covered; explicit scope followed.
- Architectural decision and API/event/schema compatibility reviewed.
- Authn/authz, resource ownership, validation, secrets and log redaction reviewed.
- Transaction and concurrency invariants, retry safety, idempotency, error handling checked when applicable.
- Unit/integration/contract/negative tests actually run, or missing checks documented.
- Build and relevant static checks run; no disabled tests or unexplained new dependencies.
- Observability, runtime configuration, migrations and operational rollback considered.
- Independent reviewer findings triaged; critical/high findings block readiness.
- Diff inspected, user work preserved, docs updated, no unapproved operations.
- Evidence includes commands, outputs, scope and remaining limitations. Human receives final report; merge/deploy separately authorized.
