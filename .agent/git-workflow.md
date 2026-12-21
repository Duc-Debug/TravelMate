# Git workflow

Follow this document together with `AGENTS.md`, `docs/issue-workflow.md`, and the `travelmate-issue-workflow` skill whenever Git, issues, branches, commits, or PRs are in scope.

## Before editing

1. Run `git status --short --branch` and inspect staged changes.
2. Identify the GitHub issue number separately from its backlog ID, read its requirements and acceptance criteria, and inspect linked dependencies.
3. Preserve unrelated work. If existing edits overlap, determine ownership before changing or staging anything.

## Branches and commits

Only create or switch a branch after user authorization. For a fresh story branch use `feature/us-NN-short-name`; for a fix use `fix/us-NN-short-name`; base a new branch on `origin/main` after confirming it is appropriate. Prefer the existing branch for the same issue.

Only commit after authorization. Review both `git diff` and `git diff --staged`, stage only task files, and use a Conventional Commit-style message:

```text
feat(planning): implement itinerary use case for US-08
fix(catalog): validate attraction duration for US-06
docs(agent): add project agent playbook
```

One commit contains one coherent, verified change. Do not amend, squash, rebase, push, open a PR, or merge without explicit authorization. Never add agent attribution trailers.

## Conflict handling

1. Stop and list every conflicted file plus the competing intent.
2. Read the surrounding code, issue requirements, tests, and both sides of the conflict.
3. Resolve only mechanical or clearly equivalent conflicts within the assigned scope.
4. For a conflict affecting behaviour, API, schema, security, dependency, or architecture, ask before choosing a side.
5. After a permitted resolution, remove all conflict markers, inspect the combined diff, and run affected checks.

Never use `--ours` or `--theirs` blindly, force push, discard changes, or reset shared history to resolve a conflict.

## Handoff

State the issue, branch, files staged if any, commit hash if created, checks run, and remaining acceptance criteria. Do not claim a Git action occurred until it is verified.
