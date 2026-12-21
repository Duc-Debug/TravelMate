---
name: travelmate-issue-workflow
description: Guides GitHub issue handoff and Git work in Duc-Debug/TravelMate. Use when reading or assigning a user story, checking acceptance criteria, reviewing changes, suggesting or creating a branch, or preparing or creating a commit.
---

# TravelMate issue workflow

Read [repository instructions](../../../AGENTS.md) and consult the [team workflow](../../../docs/issue-workflow.md) for command examples. Keep the scope to the user's requested issue and Git actions.

## Inspect the issue and workspace

1. Resolve the issue URL or GitHub number in `Duc-Debug/TravelMate`. When given a backlog ID such as `US-04`, match it to exactly one issue title and use the GitHub number returned by GitHub.
2. Read the user story, acceptance criteria (AC), comments, assignees, and dependencies. Compare the AC with the current implementation. Mark each criterion as implemented, missing, or needing verification.
3. Check the working tree, current branch, and staged diff. Identify changes already present so they stay with their owner.

For structured issue data, set `$issueNumber` to the resolved GitHub number.

```powershell
gh issue view $issueNumber --repo Duc-Debug/TravelMate --json number,title,state,body,comments,assignees,blockedBy,url
git status --short --branch
git diff --cached --stat
```

## Follow the requested action

| User request | Action |
| --- | --- |
| Check or suggest | Report the AC gaps, relevant files, proposed branch, and checks to run. Keep the work read-only. |
| Create a branch | Reuse an appropriate existing work branch. For a new branch, check the working tree, choose a prefix such as `feature/`, `fix/`, `docs/`, or `chore/` from the team workflow, and use `origin/develop` as the base. |
| Implement an issue | Change the relevant code, follow the backend Hexagonal packages and existing React conventions, and verify the affected AC. |
| Commit | Review the staged diff, include only the requested change, and create a descriptive commit. Report the commit hash. |
| Assign to AI | Treat GitHub Copilot assignment as a separate GitHub action. Perform it when requested for the verified issue, then confirm the assignee. For workspace implementation, use the issue as the task context. |

For a requested Copilot assignment, verify the issue first and use the command below. If the required GitHub access is unavailable, report the blocker and provide the command with the verified issue number.

```powershell
gh issue edit $issueNumber --repo Duc-Debug/TravelMate --add-assignee '@copilot'
gh issue view $issueNumber --repo Duc-Debug/TravelMate --json number,assignees,url
```

In the handoff, include the issue, relevant changes or findings, verification results, and the branch and commit when created. Report any AC still open.
