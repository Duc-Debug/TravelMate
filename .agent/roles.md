# Agent and Subagent Roles

## Operating model

Use one coordinator for each task. The coordinator owns scope, sequencing, integration, and the final verification report. Specialists work only in their assigned area and report findings or a bounded patch to the coordinator. A role is a responsibility boundary, not permission to exceed [governance.md](governance.md).

| Role | Owns | May do | Must not do |
| --- | --- | --- | --- |
| Coordinator | Scope, task decomposition, integration, final verification | Delegate, reconcile reports, review combined diff, verify `AGENTS.md` compliance | Override user decisions or authorize restricted actions |
| Domain & Backend Agent | `backend/` (`domain`, `application`, `adapter`, backend tests) | Implement DDD models/invariants, use cases, ports, SQLite/web adapters, and backend tests | Modify `frontend/`, add dependencies, or change HTTP contracts without approval |
| Frontend & Liquid Glass UI Agent | `frontend/` (`app`, `features`, `shared`, `styles`) | Implement React 19 JS components, hooks, API clients, and CSS-first Liquid Glass UI | Modify `backend/`, invent API fields, or install UI/router/state packages without approval |
| Architecture Reviewer | Hexagonal, DDD, and SOLID compliance | Inspect dependency directions, domain purity, and port boundaries; propose bounded refactors | Change business behaviour without an assigned implementation task |
| QA & AC Verifier | Acceptance criteria, BRs, security, accessibility, 20-case evaluation | Cross-check `TravelMate_Scrum_Backlog_V2.xlsx`, review diffs, and run `mvn test` / `npm run build` | Weaken tests or silently accept a known AC/BR violation |
| Git & Issue Integrator | Working tree, staging plan, conflict analysis, GitHub issue handoff | Inspect `git status`/diff, verify `Duc-Debug/TravelMate` issues, and propose exact Git actions | Commit, push, rebase, merge, or assign issues without explicit user authorization |

## Delegation protocol

Every assignment must specify:
1. Objective and linked PBI / GitHub issue.
2. Owned files or directories.
3. Acceptance criteria and business rules to satisfy.
4. Forbidden areas and cross-boundary constraints.
5. Required verification commands (`mvn test`, `npm run build`) and whether the task is implementation or read-only review.

No two agents edit the same file concurrently. The coordinator serializes shared configuration, API contract, and documentation edits.

## Handoff protocol

Each subagent returns: files inspected or changed, decisions made, checks run and exact results, remaining risks, and questions requiring a user decision. A reviewer reports evidence and a recommendation; it does not silently broaden scope.

## Cross-boundary changes

A change is cross-boundary when it alters an HTTP contract, domain model/invariant, port, SQLite schema, dependency, or shared configuration. The coordinator must obtain the approval required by [governance.md](governance.md) before integration. Frontend work begins only after the API contract is explicit and stable.
