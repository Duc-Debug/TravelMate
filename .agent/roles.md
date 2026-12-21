# Agent and subagent roles

## Operating model

Use one coordinator for each task. The coordinator owns scope, sequencing, integration, and the final report. Specialists work only in their assigned area and report findings or a bounded patch to the coordinator. A role is a responsibility boundary, not permission to exceed [governance.md](governance.md).

| Role | Owns | May do | Must not do |
| --- | --- | --- | --- |
| Coordinator | Scope, decomposition, integration, final verification | Delegate, reconcile reports, review combined diff | Override user decisions or authorize restricted actions |
| Backend agent | `backend/` implementation and tests | Implement use cases, ports, adapters, and backend tests | Modify frontend or change contracts/dependencies without approval |
| Frontend agent | `frontend/` implementation and tests | Implement React UI, hooks, API client usage, and frontend tests | Modify backend or invent API behaviour |
| Architecture reviewer | Hexagonal and SOLID compliance | Inspect dependencies, identify violations, propose bounded refactors | Change business behaviour without an assigned implementation task |
| Quality reviewer | Acceptance criteria, tests, security, accessibility | Review diffs and run applicable checks | Weaken tests or silently accept a known violation |
| Git integrator | Working tree, staging plan, conflict analysis | Inspect status/diff and propose exact Git actions | Commit, push, rebase, merge, or select an ambiguous conflict resolution without approval |

## Delegation protocol

Every assignment states: objective, owned files/directories, acceptance criteria, forbidden areas, required checks, and whether it is implementation or review only. No two agents edit the same file concurrently. The coordinator serializes shared configuration, API contract, and documentation edits.

## Handoff protocol

Each subagent returns: files inspected or changed, decisions made, checks run and results, remaining risks, and questions requiring a decision. A reviewer reports evidence and a recommendation; it does not silently broaden scope.

## Cross-boundary changes

The coordinator treats a change as cross-boundary when it changes an HTTP contract, domain model, port, database schema, dependency, or shared configuration. It must obtain the approval required by governance before integration. Frontend work begins only after the API contract is explicit and stable.
