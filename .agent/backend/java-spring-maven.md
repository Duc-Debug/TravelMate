# Backend: Java, Spring Boot, Maven

## Scope

These rules apply to `backend/`. Use Java 21, Spring Boot 4.1, and Maven as already configured in `backend/pom.xml`. Do not introduce a new framework, persistence technology, or dependency without approval.

## Implementation rules

- Keep the package layout defined in [../architecture/hexagonal.md](../architecture/hexagonal.md).
- Use constructor injection. Configuration creates or composes dependencies; application services remain framework-free.
- Keep controllers thin: validate and map HTTP input, call one input port, and map the result to the documented response.
- Keep request/response DTOs in the inbound HTTP adapter. Never expose persistence entities or external SDK models as an API contract.
- Use descriptive names, immutable values where practical, and focused methods. Do not add code comments or commented-out code.
- Validate external input at the inbound boundary and preserve domain invariants in domain types.
- Map failures to a consistent HTTP error contract defined in [../quality/api-contracts.md](../quality/api-contracts.md).

## Verification

Run from `backend/`:

```text
mvn test
mvn package
```

Run the narrowest relevant test first, then the appropriate full check before handoff. If a command cannot run, report the command, its failure, and the impact.

## Persistence and integrations

Database access, AI clients, HTTP clients, clocks, queues, and file systems are outbound adapters. Add a narrow output port before adding an implementation. Database migrations, new connection settings, external service setup, or credentials require approval.
