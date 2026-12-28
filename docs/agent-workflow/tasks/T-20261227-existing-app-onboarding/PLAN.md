# Plan
Task ID / revision: T-20261227-existing-app-onboarding / 1
Risk / mode: HIGH / FULL
Implementation scope:
- Execute the prioritized roadmap in the approved PLAN.md revision.
- Preserve backward compatibility and existing user changes.
- Source, migration, configuration and test changes require staged specialist implementation and review.
Steps, role, acceptance criteria, allowed paths, dependencies:
1. Architect: map modules, boundaries and architecture. Read-only.
2. Backend: inspect implementation patterns and capabilities. Read-only.
3. Database: inspect schemas, migrations and persistence. Read-only.
4. Security: inspect JWT, RBAC, identity propagation and service secrets. Read-only.
5. QA: inspect tests and run only relevant local checks. Read-only source; no production.
6. DevOps: inspect Docker Compose, Dockerfiles and CI/CD files. Read-only.
7. Performance: inspect synchronous and async bottlenecks, cache and resource settings. Read-only.
8. Reviewer: consolidate code quality, debt and maintainability findings. Read-only.
9. Orchestrator: consolidate evidence, update PROJECT.md and architecture docs, and present roadmap.
Verification commands (local):
- Git status/diff.
- Maven build or focused test commands as determined by relevant evidence.
Out of scope:
- Source changes, dependency updates, migrations, production access, merge or deployment.
Rollback/recovery:
- Documentation-only files can be reverted if the user requests; no application source rollback is needed.
Human approval required? Why?
- No implementation is authorized. Final stage is NEEDS_APPROVAL for future work.
