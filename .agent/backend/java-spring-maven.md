# Backend: Java, Spring Boot, Maven

## Scope

These rules apply to `backend/`. Use Java 21, Spring Boot 4.1, and Maven as already configured in `backend/pom.xml`. Do not introduce a new framework, persistence technology, or dependency without approval.

## Implementation rules

- Keep the package layout defined in [../architecture/hexagonal.md](../architecture/hexagonal.md) (`domain.{model,validation,exception,policy}`, `application.{port.in,port.out,service,exception}`, `adapter.{in.web.{controller,dto,validation,exception},out.{sqlite,memory,security},config}`).
- Use constructor injection. Configuration creates or composes dependencies; domain and application services remain framework-free.
- Keep controllers thin in `adapter.in.web.controller`: delegate transport validation to `adapter.in.web.validation`, call one input port, and map the result to the documented response.
- Keep request/response DTOs in the inbound HTTP adapter (`adapter.in.web.dto` or nested in controllers). Never expose persistence entities or external SDK models as an API contract.
- Use descriptive names, immutable values where practical, and focused methods. Do not add code comments or commented-out code.
- Validate transport input at the inbound boundary (`adapter.in.web.validation`) and enforce domain invariants in `domain.model` / `domain.validation`.
- Map failures to a consistent HTTP error contract in `adapter.in.web.exception` as defined in [../quality/api-contracts.md](../quality/api-contracts.md).

## Verification

Run from `backend/`:

```text
mvn test
mvn package
```

Run the narrowest relevant test first, then the appropriate full check before handoff. If a command cannot run, report the command, its failure, and the impact.

## Persistence and integrations

Database access, AI clients, HTTP clients, clocks, queues, and file systems are outbound adapters. Add a narrow output port before adding an implementation. Database migrations, new connection settings, external service setup, or credentials require approval.
