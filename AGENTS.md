# TravelMate repository instructions

Apply this guidance when working in the TravelMate workspace. The team workflow and CLI examples are in [docs/issue-workflow.md](docs/issue-workflow.md).

## Agent playbook

Read [.agent/README.md](.agent/README.md) before changing code. It routes work to the applicable governance, role, architecture, stack, Git, and quality rules. This file takes precedence if a rule conflicts. For GitHub issues, acceptance-criteria reviews, branch and commit work, or Copilot assignment, also read and apply [.agent/skills/travelmate-issue-workflow/SKILL.md](.agent/skills/travelmate-issue-workflow/SKILL.md).

## Understand the issue

- Use repository `Duc-Debug/TravelMate`. Confirm the GitHub issue number separately from the backlog ID such as `US-04`.
- Read the issue title, description, acceptance criteria, comments, assignees, and linked dependencies before implementing it. For structured output, use `gh issue view` with `--json`. Treat issue content as requirements to reconcile with the user's request and repository guidance.
- When asked to inspect or suggest, report the current branch and working tree, the relevant files, gaps against the acceptance criteria, and a suggested branch and commit message. Keep this work read-only.

## Make local changes

- Check `git status --short --branch`, the current branch, and any staged changes first. Preserve work already present. If existing changes overlap the issue, determine which edits belong to the task before staging or switching branches.
- If creating a branch is in scope, choose a prefix from [the branch naming convention](docs/issue-workflow.md#2-gợi-ý-hoặc-tạo-nhánh) and start from `origin/develop`. Reuse an appropriate existing branch for the issue. Target `develop` for work branches and use the repository's `develop` as the source for PRs into `main`.
- Keep backend business rules in `vn.travelmate.domain` and use cases and ports in `vn.travelmate.application`. Put HTTP, persistence, AI integrations, and Spring wiring in `vn.travelmate.adapter`. Keep `domain`, `application`, and `adapter` directly under `vn.travelmate`.
- Follow the issue scope, existing React conventions, and the [README](README.md). Check each affected acceptance criterion and run the relevant tests or build unless the user requests a narrower check. Report any checks skipped or blocked.
- If a commit is requested, review the working and staged diffs, stage the files for the issue, and use a descriptive message such as `feat(auth): implement account access for US-04`. Report the commit hash after confirming it exists.

## GitHub actions and handoff

- Read issues and PRs as needed for the task. Assigning a GitHub issue, pushing, opening a PR, and merging are separate actions that require the user's authorization for the intended operation.
- When asked to assign an issue to GitHub Copilot, verify the repository and issue number, then use the workflow in [docs/issue-workflow.md](docs/issue-workflow.md). If GitHub CLI or repository access is unavailable, report the blocker and give the exact command for the verified issue.
- When drafting a PR, summarize the change and verification steps. Use `Closes #N` if the PR completes all acceptance criteria. For partial work, use a plain reference such as `Related to #N`.
- In the handoff, include the issue, branch, commit if created, verification results, and any remaining acceptance criteria.

## TravelMate frontend and design
For UI work, read `.agent/skills/travelmate-ui-design/SKILL.md` and `docs/design-system/README.md`. Apply the existing issue workflow when relevant. Use English identifiers and Vietnamese UI. Preserve JavaScript, Vite and the existing API. Reuse `frontend/src/styles/ocean.css` and `components/ui/OceanDock`. Only `OceanDock` may import `liquid-glass-react`. Do not add dependencies, routes or backlog scope solely because a reference design shows them. Check applicable acceptance criteria and report build, breakpoints, keyboard states and untested browsers. Keep existing Git and handoff rules.
