# Walkthrough — create an order (illustrative, not executed)

1. Select Orchestrator. Say: "FULL mode. Create a POST /api/v1/orders endpoint in order-service. A logged-in customer can submit validated items; duplicate idempotency keys must not create duplicate orders. Use existing stack. Do not change other modules."
2. Orchestrator opens task T-... and delegates Architect with requirements, scope read-only, and request for contract, consistency and risks. Architect returns proposed database uniqueness strategy, ownership check and error semantics. Orchestrator persists DESIGN.md and report.
3. Orchestrator delegates Planner with the design path/revision, acceptance criteria and restrictions. Planner returns ordered steps and proposed file scope, local tests. Orchestrator saves PLAN.md, requests approval. Example: high-risk gate for a new API or schema/auth change.
4. Review the actual plan. Say "I approve task T-..., revision 1, scope [actual files/modules] and local tests. No remote actions." Do not reuse an approval from this example.
5. Orchestrator delegates Database only if a migration is needed, waits and records the result. Then Backend implements API/service changes within assigned paths. QA runs unit/integration tests in isolated dependencies. Reviewer reads the relevant diff and Security checks resource ownership. Orchestrator captures the actual calls/results in reports.
6. If review finds a race, orchestrator assigns a bounded repair, repeats relevant tests and independent review. After at most two rounds, unresolved blockers return to you.
7. Orchestrator gives the actual test outputs, diff summary and task ID. You approve or request changes; no automatic merge, push or deployment.

## Example envelope (replace placeholders with actual values)
Task: T-20261226-order-create; role: Backend; revision: 1; mode: FULL.
Goal: implement accepted order creation contract. Read task REQUIREMENTS.md, DESIGN.md and PLAN.md.
Acceptance: valid order persists and returns documented HTTP result; invalid and unauthorized requests rejected; repeated matching key has no duplicate side effects.
Allowed edit paths: [approved explicit module/files]. Execute: only [approved local test commands].
No unrelated changes, new dependencies or live data. Return status, evidence, changed files, test commands/results and risks. If schema or API must change outside plan, return BLOCKED.

## Example report shape (not actual results)
Task ID, role, revision, status: ...
Files: ...
Evidence: file:line — observed behavior...
Checks: command + exit code, or NOT RUN; explain why.
Risks and next action: ...
