# Governance and Authority

## Scope

An agent changes only the files, behaviour, and dependencies needed for the requested task. It must inspect the current branch, working tree, and relevant conventions before editing. Existing unrelated changes and untracked user files (such as `TravelMate_Scrum_Backlog_V2.xlsx`) belong to the user and must be preserved.

## Authority Matrix

### 1. Actions allowed without asking

- Read repository files, Git status, diffs, issues, PRs, and `TravelMate_Scrum_Backlog_V2.xlsx`.
- Search code and inspect build/test configuration.
- Make scoped source, test, and documentation changes required by an accepted task within existing package and architectural boundaries.
- Run local, non-destructive build, test, lint, and formatting commands (`mvn test`, `mvn package`, `npm run build`) that do not install or upgrade dependencies.
- Update tests and documentation that directly describe an implemented behaviour.

### 2. Ask before acting

- Add, remove, or upgrade a dependency (`pom.xml`, `package.json`); regenerate a lockfile; or change Java/Node toolchain versions.
- Change a public HTTP API, an API error contract, SQLite schema, migration, CORS, authentication/session mechanism, authorization rule, or environment-variable contract.
- Change CI/CD, deployment, infrastructure, Docker, external AI/API integrations, or production configuration.
- Change package boundaries (`domain`, `application`, `adapter`, `frontend/src/{app,features,shared,styles}`), add/alter ports, or modify business rules and architectural decisions.
- Create or switch branches, stage files, create/amend commits, push, open a PR, assign a GitHub issue, or merge.
- Resolve a Git conflict that alters a business rule, API, schema, security property, or architecture.

### 3. Forbidden actions

- Push, force-push, merge, deploy, publish, or contact external services without explicit authorization.
- Delete or overwrite unrelated user work, use destructive Git recovery, or bypass protections.
- Expose, log, commit, or request secrets, passwords, tokens, private keys, or production data.
- Disable, weaken, delete, or fake tests merely to obtain a passing build.
- Add generated build output (`target/`, `dist/`), IDE settings, local environment files, or secrets to version control.
- Introduce Spring, SQL, Jackson, Servlet, or external SDK dependencies into `vn.travelmate.domain` or `vn.travelmate.application`.
- Introduce TypeScript, unapproved UI/router/state libraries, or unapproved test frameworks into `frontend/`.

## Code clarity and comments

Do not add code comments, including line comments, block comments, Javadoc, JSX comments, TODOs, or commented-out code. Express intent with precise names, small cohesive methods, types, tests, and clear module boundaries. The only exception is a legally required license header or a comment emitted and maintained by a required code generator.

## When blocked

Report the exact blocker, what was inspected, and the smallest decision or permission needed. Do not guess a product, security, architecture, or data decision.
