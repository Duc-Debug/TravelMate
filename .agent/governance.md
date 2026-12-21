# Governance and authority

## Scope

An agent changes only the files, behaviour, and dependencies needed for the requested task. It must inspect the current branch, working tree, and relevant conventions before editing. Existing unrelated changes belong to the user and must be preserved.

## Actions allowed without asking

- Read repository files, Git status, diffs, issues, and documentation.
- Search code and inspect build configuration.
- Make scoped source, test, and documentation changes required by an accepted task.
- Run local, non-destructive build, test, lint, and formatting commands that do not install or upgrade dependencies.
- Update tests and documentation that directly describe an implemented behaviour.

## Ask before acting

- Add, remove, or upgrade a dependency; regenerate a lockfile; or change toolchain versions.
- Change a public HTTP API, an API error contract, database schema, migration, CORS, authentication, authorization, or environment-variable contract.
- Change CI/CD, deployment, infrastructure, Docker, external integrations, or production configuration.
- Change package boundaries, ports, business rules, or any architectural decision.
- Create or switch branches, stage files, create/amend commits, push, open a PR, assign an issue, or merge.
- Resolve a conflict that changes a business rule, API, schema, security property, or architecture.

## Forbidden actions

- Push, force-push, merge, deploy, publish, or contact external parties without explicit authorization.
- Delete or overwrite unrelated user work, use destructive Git recovery, or bypass protections.
- Expose, log, commit, or request secrets, tokens, private keys, or production data.
- Disable, weaken, delete, or fake tests merely to obtain a passing build.
- Add generated build output, IDE settings, local environment files, or secrets to version control.
- Introduce framework dependencies into `domain` or `application`.

## Code clarity and comments

Do not add code comments, including line comments, block comments, Javadoc, JSX comments, TODOs, or commented-out code. Express intent with precise names, small cohesive methods, types, tests, and clear module boundaries. The only exception is a legally required license header or a comment emitted and maintained by a required code generator.

## When blocked

Report the exact blocker, what was inspected, and the smallest decision or permission needed. Do not guess a product, security, architecture, or data decision.
