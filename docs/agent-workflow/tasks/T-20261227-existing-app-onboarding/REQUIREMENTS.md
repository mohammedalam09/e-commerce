# Requirements
Task ID: T-20261227-existing-app-onboarding
User request: Analyze the existing repository and establish complete understanding of the application in PLAN mode. Do not modify application source code or introduce implementation changes.
Functional/non-functional requirements:
- Document business domain and implemented capabilities.
- Document architecture, module boundaries, technology versions, conventions and integrations.
- Review APIs, authentication, authorization, persistence, transactions, caching, async processing and configuration.
- Review observability, tests, deployment and CI/CD.
- Identify implemented capabilities and architectural inconsistencies.
- Identify technical debt, security risks, performance risks, missing tests, outdated dependencies and maintainability issues.
- Distinguish verified findings, assumptions and recommendations.
- Populate PROJECT.md and supporting architecture documentation.
- Prepare prioritized roadmap with mandatory versus recommended improvements.
Acceptance criteria:
1. Specialist evidence covers the repository areas named in the request.
2. Verified facts cite repository files and line evidence where applicable.
3. Assumptions are explicitly labeled and not presented as facts.
4. Existing application source code is unchanged.
5. Pre-existing worktree changes are preserved and identified.
6. Final report ends at NEEDS_APPROVAL and contains no implementation authorization.
Constraints and exclusions:
- No application source changes.
- No dependencies or architecture changes.
- No framework upgrades.
- No production access or external calls.
- Preserve backward compatibility and user changes.
Open questions:
- Is CI/CD implemented beyond the inspected repository files?
- Are runtime/test coverage numbers available through existing reports?
