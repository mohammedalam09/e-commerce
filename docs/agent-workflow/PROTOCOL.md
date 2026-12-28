# Collaboration protocol v1

## Authority
The human owns decisions, source scope and permissions. Orchestrator is single writer of task journal. Specialists do not silently authorize work, overwrite state, or invoke other roles; they send results to the parent. Files persist context, not authority. Never copy tokens/secrets to task records. A handoff is not a grant for elevated privileges.

## Task folder
Create docs/agent-workflow/tasks/T-YYYYMMDD-short-slug/ (increment suffix if already present). Copy templates, fill them in, preserve prior reports and plan revisions. Use one active task ID per feature. If independent chats share the same worktree, coordinate; never allow concurrent edits to the same files. For truly parallel implementation use separate worktrees with human-approved merge, or sequence changes.

Files: REQUIREMENTS.md, DESIGN.md, PLAN.md, STATE.md, EVIDENCE.md, REPORT.md; append named worker reports under reports/ (coordinator writes them). Existing project architecture/ADRs may be linked rather than duplicated.

## Task envelope (include in every native delegation or manual handoff)
- Task ID, stage, role, mode and plan revision
- Requirement and exact acceptance criteria
- Relevant file paths / decision references and current baseline
- Dependencies, upstream report paths and their essential conclusions
- Allowed paths and whether edit or execute is authorized (read-only by default)
- Explicitly excluded changes, local environment limitations
- Validation expected and exact result format
- Do not change decisions or expand scope; return BLOCKED when necessary

## Worker result
Task ID / role / plan revision / status; findings with file and line; files changed; commands actually run, exit code/output summary or NOT RUN; risks; next recommendation. Separate fact, inference and suggestion. When delegated, return to parent; top-level handoff can offer next role.

## Stage transitions
NEW -> PLANNING -> NEEDS_APPROVAL (when required) -> IMPLEMENTING -> TESTING -> REVIEWING -> READY_FOR_HUMAN_REVIEW.
Any stage -> BLOCKED; reviewer findings -> IMPLEMENTING with max 2 repair rounds after approval and revalidation. PLAN ends at NEEDS_APPROVAL or a plan report; REVIEW stays read-only. Store skipped roles and rationale. No auto merge/deploy.

High-risk gates: new service, API or schema incompatibility, security/auth, dependency introduction, data consistency changes, costly infrastructure, real data, permissions, destructive changes. Require explicit human approval of plan revision and scope; if user gives new requirements, increment revision and reevaluate approval. Record approval verbatim or concise attributable quote, timestamp if known, and scope. Never fabricate approval; stale/unclear approval means ask. Human review of final diff is separate from merge/deploy.

## Communication examples
Native: Orchestrator calls named Architect, receives design, persists report; invokes Planner with design; after approval calls Backend, then QA, then Reviewer; returns findings to Backend only for approved repair. No agents self-loop.
Manual: Architect offers Developer-role handoff (Backend here), but ideally returns to Orchestrator for state recording. When switching manually, include task envelope and ask Orchestrator to consolidate each report. The active chat can carry conversation history; task files are needed for separate chats.

## Evidence and cost
Keep delegation bounded; default RAPID, only specialists relevant to risk, no recursion or redundant calls. Native delegation can consume additional model credits; inspect actual subagent timeline and current account usage. Do not claim any worker ran without seeing the call/result. Instructions and scope are guidance, not sandbox controls.
