# Ready-to-paste commands (select Copilot harness and indicated agent)

## Kick off an existing project — Orchestrator
Inspect this repository and fill PROJECT.md with verified project facts. Use PLAN mode. Identify gaps and propose next tasks; do not edit source. I will review before implementation.

## New project — Orchestrator
FULL mode. Design [project/domain]. Requirements: [requirements]. Constraints: [stack, scope]. Delegate Architect and Planner, persist task files, propose phased design, stop for approval before source edits.

## Everyday development — Orchestrator
RAPID mode. Implement [feature] in [module]. Acceptance criteria: [criteria]. I authorize local code/test edits within that scope only; delegate relevant specialist, QA and Reviewer; stop if high-risk or scope expansion needed.

## Approve scope — Orchestrator
I approve task [ID], plan revision [N], scoped local changes to [paths] and local verification commands from the plan. Do not deploy or push.

## Resume — Orchestrator
Resume task [ID] using its persistent state and actual repository diff. Confirm revision and scope; execute the next incomplete stage only if authorized.

## Debug — Debugger
Investigate [symptom] in [module]. Here are sanitized logs and expected behavior: [details]. Read-only initial diagnosis; suggest reproduction and a minimal fix.

## Security review — Security
Read-only review authn/authz in [module] with severity, evidence and tests; no production requests.

## Independent review — Orchestrator
REVIEW mode. Review changes in [module/base], delegate Reviewer and Security where appropriate; do not modify application files.

## Communication smoke test — Orchestrator
Delegate read-only Architect to propose API for an imaginary order service. Then delegate Planner with Architect's result and ask it to split the implementation into tasks. Return both actual reports and the subagent calls observed. No edits or commands. If delegation fails, say so.

## Skills
In Copilot Chat type / and choose a discovered skill (e.g. /feature-workflow, /jwt-oauth2-security, /production-readiness); select the required agent first. Skills supplement roles, do not select models or grant permissions. If unavailable, ask the agent to read the corresponding SKILL.md explicitly.
