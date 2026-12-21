# Feature delivery prompts

Use these prompts as templates for one User Story. Replace every bracketed placeholder before sending. `US-NN` is a backlog identifier and `#NNN` is a GitHub issue number; always confirm both when both exist.

Run the phases in order. Do not combine the first two phases with implementation: the agent must stop after the plan and wait for approval. The prompts supplement `AGENTS.md` and this playbook; they do not override either.

## Feature brief

Complete this brief before starting a task:

```text
User Story: US-NN
GitHub issue: #NNN
User objective: [one to three sentences]
Acceptance criteria:
1. [criterion]
2. [criterion]
3. [criterion]
In scope: [explicit behaviour and surfaces]
Out of scope: [explicit exclusions]
Known API or UI impact: [or "unknown"]
Constraints: [deadline, compatibility, migration, or other constraint]
```

## 1. Discovery and implementation plan

```text
Handle User Story [US-NN], GitHub issue [#NNN].

Feature brief:
[paste completed Feature brief]

Read AGENTS.md and every applicable .agent document before acting. Read the travelmate-issue-workflow skill because this task includes issue, branch, and commit planning.

Act as Coordinator. Delegate only when ownership is independent. Every subagent assignment must state objective, owned files, acceptance criteria, forbidden areas, and required checks. Do not allow concurrent edits to the same file.

This phase is discovery and planning only.

Required investigation:
1. Run git status and inspect the current branch, staged changes, and unrelated user work.
2. Read the GitHub issue title, description, acceptance criteria, comments, assignees, linked work, and dependencies. Confirm the relationship between the issue number and User Story ID.
3. Inspect relevant backend, frontend, tests, API behaviour, build configuration, and existing conventions.
4. Map each acceptance criterion to the current state and evidence.
5. Identify domain rules, application use cases/ports, inbound adapters, outbound adapters, frontend screens, and API contract changes.
6. Assess effects on database/schema, security, environment variables, dependencies, accessibility, backward compatibility, and existing tests.
7. Produce an ordered implementation plan with a specific verification step for every changed behaviour.

Do not edit files, create a branch, stage, commit, push, open a PR, merge, install dependencies, or make an external change. Do not guess missing product requirements.

Stop after this report and wait for my approval:

## Current state
## Acceptance-criteria mapping
| Criterion | Current evidence | Required change | Verification |
## Scope
- In scope:
- Out of scope:
## Proposed design
- Domain:
- Application:
- Inbound adapters:
- Outbound adapters:
- Frontend:
- API contract:
## Files expected to change
| File | Purpose | Owner role |
## Risks, assumptions, and decisions requiring confirmation
## Ordered implementation plan
## Test and verification plan
## Suggested branch and commit message
```

## 2. Implementation after plan approval

```text
The implementation plan for [US-NN] / [#NNN] is approved. Implement only the approved plan and the accepted clarifications below.

Approved clarifications:
[paste decisions, or "none"]

Read AGENTS.md and applicable .agent documents again before editing. Act as Coordinator and keep subagent ownership non-overlapping.

Implementation rules:
- Preserve unrelated working-tree changes.
- Keep Hexagonal dependency direction: adapter -> application -> domain.
- Apply SOLID without unnecessary abstraction.
- Keep backend Java 21/Spring Boot/Maven and frontend React/JavaScript/Vite.
- Do not add code comments, Javadoc, TODOs, JSX comments, or commented-out code.
- Do not add/upgrade dependencies, change a public API, schema/migration, CORS/auth/security setting, environment contract, CI/CD, or deployment without asking again.
- Update tests and directly affected documentation with the implementation.
- Do not create/switch a branch, stage, commit, push, open a PR, or merge unless I explicitly authorize that exact Git action.

If implementation exposes a missing requirement or invalidates the approved plan, stop the affected work and report the decision needed.

Run the relevant backend and/or frontend verification. Then self-review the diff before returning this report:

## Delivered changes
| File | Change | Acceptance criterion |
## Acceptance-criteria result
| Criterion | Result | Evidence |
## Verification
| Command or check | Result |
## Self-review findings and fixes applied
## Remaining risks, blockers, or follow-up work
## Git status
```

## 3. Independent self-review

```text
Perform an independent Senior Engineer self-review of the current implementation for [US-NN] / [#NNN].

Read the issue, acceptance criteria, current diff, AGENTS.md, and applicable .agent documents. Act as Architecture Reviewer and Quality Reviewer. Do not edit files, stage, commit, push, comment on GitHub, approve, or merge.

Review for:
1. Each acceptance criterion is fully satisfied.
2. Hexagonal dependency direction and package responsibilities remain correct.
3. SOLID violations, unnecessary coupling, broad interfaces, or leaked framework types.
4. API compatibility, input validation, error handling, security, secret exposure, and configuration safety.
5. Frontend loading, empty, error, and accessibility states when UI is affected.
6. Test quality, regression risk, and unverified changed behaviour.
7. Unrelated diff, generated files, code comments, TODOs, or commented-out code.

Report only evidence-backed findings in this format:

| Severity | File and location | Finding | Impact | Recommended action |

Use severity values: Blocker, High, Medium, Low, or Passed. Finish with one conclusion: Ready for PR review, Needs changes, or Needs clarification.
```

## 4. Pull-request review

```text
Review pull request #[PR_NUMBER] for User Story [US-NN] and GitHub issue [#NNN].

Read the issue, acceptance criteria, PR description, changed files, relevant tests, AGENTS.md, and applicable .agent documents. Act as Architecture Reviewer and Quality Reviewer.

Do not modify code, submit GitHub comments, approve, request changes, merge, or perform any Git write action unless I explicitly authorize it.

Evaluate:
1. Acceptance criteria and stated scope.
2. Hexagonal Architecture and SOLID compliance.
3. Public API compatibility, validation, error contract, security, and secrets.
4. Database/schema/dependency/configuration changes and their authorization.
5. Test coverage, test quality, and regression risk.
6. Frontend behaviour, accessibility, and backend/frontend contract alignment.
7. Unrelated changes, generated files, code comments, TODOs, and commented-out code.

Report only actionable, evidence-backed findings:

| Severity | File and location | Finding | Impact | Recommended action |

Finish with exactly one recommendation: Approve, Request changes, or Needs clarification. State which checks were inspected or could not be run.
```
