# TravelMate Agent Playbook

This directory defines how AI agents work in TravelMate. It applies to every repository task unless a higher-priority user instruction or `AGENTS.md` rule conflicts. Preserve existing user changes and keep work inside the requested scope.

## Start here

1. Read [AGENTS.md](../AGENTS.md), then [governance.md](governance.md).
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

| Area | Location | Stack & Structure |
| --- | --- | --- |
| API | `backend/` | Java 21, Spring Boot 4.1, Maven, SQLite |
| Backend Architecture | `backend/src/main/java/vn/travelmate/` | Hexagonal + DDD (`domain.{model,validation,exception,policy}`, `application.{port.in,port.out,service,exception}`, `adapter.{in.web.{controller,dto,validation,exception},out.{sqlite,memory,security},config}`) |
| Web App | `frontend/` | React 19, JavaScript, Vite 8 |
| Frontend Architecture | `frontend/src/` | Feature-based (`app/`, `features/{auth,trips,catalog,...}/`, `shared/{api,hooks,ui}/`, `styles/{tokens,base,layout,components}.css`) |
| Backlog & AC Source | `TravelMate_Scrum_Backlog_V2.xlsx` | Scrum backlog, tasks, business rules (BR), acceptance criteria (AC), and 20-case evaluation matrix |

## Reference material (adapted to TravelMate)

These repositories inform TravelMate's architecture, multi-agent workflow, and UI/UX conventions without being added as runtime dependencies:

- **Hexagonal & DDD (Java/Spring):**
  - [Hexagonal Architecture Template](https://github.com/kamilmazurek/hexagonal-architecture-template)
  - [Designing Hexagonal Architecture with Java Spring Boot](https://github.com/educostadev/Designing-Hexagonal-Architecture-with-Java-SpringBoot)
  - [Java Spring AGENTS template](https://github.com/Taiizor/agents-md-cookbook/tree/main/templates/java-spring)
- **SOLID & Clean Code:**
  - [Java SOLID examples](https://github.com/CodelyTV/java-solid-examples)
- **Multi-agent Roles & `AGENTS.md`:**
  - [Awesome Claude Code Subagents](https://github.com/VoltAgent/awesome-claude-code-subagents)
  - [Awesome AGENTS.md](https://github.com/Ischca/awesome-agents-md)
- **Frontend Architecture & Ocean Glass UI/UX:**
  - [TravelMate Ocean Glass Design System](../../docs/design-system/README.md)
  - [TravelMate Ocean Glass QA Checklist](../../docs/design-system/QA.md)
  - [Bulletproof React](https://github.com/alan2207/bulletproof-react)
  - [rdev/liquid-glass-react](https://github.com/rdev/liquid-glass-react)
  - [Apple: Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass)
