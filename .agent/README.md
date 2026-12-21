# TravelMate agent playbook

This directory defines how AI agents work in TravelMate. It applies to every repository task unless a higher-priority user instruction or `AGENTS.md` rule conflicts. Preserve existing user changes and keep work inside the requested scope.

## Start here

1. Read `AGENTS.md`, then [governance.md](governance.md).
2. Read [roles.md](roles.md) before delegating or acting as a subagent.
3. Select the documents that match the change:
   - Backend: [backend/java-spring-maven.md](backend/java-spring-maven.md), [architecture/hexagonal.md](architecture/hexagonal.md), and [architecture/solid.md](architecture/solid.md).
   - Frontend: [frontend/react-vite-javascript.md](frontend/react-vite-javascript.md).
   - Any implementation or review: [quality/testing.md](quality/testing.md), [quality/api-contracts.md](quality/api-contracts.md), and [quality/security-and-secrets.md](quality/security-and-secrets.md).
   - Branch, commit, conflict, staging, PR, or GitHub issue: [git-workflow.md](git-workflow.md) and the `travelmate-issue-workflow` skill.
   - Feature delivery prompts: [prompts/feature-delivery.md](prompts/feature-delivery.md).

## Rule precedence

1. User instructions and system safety requirements.
2. `AGENTS.md` and the applicable skill.
3. This playbook.
4. Existing project conventions and the nearest scoped instruction file.

When rules conflict or requirements are ambiguous, stop the affected work and ask the user.

## Project map

| Area | Location | Stack |
| --- | --- | --- |
| API | `backend/` | Java 21, Spring Boot 4.1, Maven |
| Web app | `frontend/` | React 19, JavaScript, Vite 8 |
| Backend architecture | `backend/src/main/java/vn/travelmate/` | Hexagonal Architecture |

## Reference material

These repositories inform the rules but are not copied as project dependencies: [Java Spring AGENTS template](https://github.com/Taiizor/agents-md-cookbook/tree/main/templates/java-spring), [Bulletproof React](https://github.com/alan2207/bulletproof-react), [Hexagonal Architecture Template](https://github.com/kamilmazurek/hexagonal-architecture-template), and [Java SOLID examples](https://github.com/CodelyTV/java-solid-examples).
