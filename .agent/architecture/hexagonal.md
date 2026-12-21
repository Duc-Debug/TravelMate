# Hexagonal Architecture & Domain-Driven Design

TravelMate uses Ports and Adapters (Hexagonal Architecture) combined with tactical Domain-Driven Design (DDD) in the domain layer. The strict dependency direction is `adapter -> application -> domain`.

## Package boundaries

| Package | Responsibility | May depend on |
| --- | --- | --- |
| `vn.travelmate.domain.model` | Aggregates, entities, value objects, domain enums, and invariants | Java standard library and `domain.exception` / `domain.validation` |
| `vn.travelmate.domain.validation` | Pure domain invariant guards and value-object validation helpers | Java standard library and `domain.exception` |
| `vn.travelmate.domain.exception` | Domain-level business rule and invariant exceptions | Java standard library only |
| `vn.travelmate.domain.policy` | Stateless domain services / policies spanning multiple domain types | `domain.model`, `domain.validation`, `domain.exception` |
| `vn.travelmate.application.port.in` | Use-case input contracts | Domain |
| `vn.travelmate.application.port.out` | Required external capabilities (persistence, AI, clock, security) | Domain and application types |
| `vn.travelmate.application.service` | Use-case / application service orchestration | Domain, `application.port.*`, `application.exception` |
| `vn.travelmate.application.exception` | Use-case orchestration exceptions (e.g., unauthorized, not found) | Java standard library and domain |
| `vn.travelmate.adapter.in.web.controller` | Thin HTTP REST controllers | `application.port.in`, `adapter.in.web.{dto,validation,exception}` |
| `vn.travelmate.adapter.in.web.dto` | HTTP request/response DTOs (when shared outside a controller) | Java standard library and domain read models if mapped |
| `vn.travelmate.adapter.in.web.validation` | Transport/HTTP input & header format validation | `adapter.in.web.exception` and Java standard library |
| `vn.travelmate.adapter.in.web.exception` | HTTP exceptions and `@RestControllerAdvice` error mapping | Spring Web and `application.exception` / `domain.exception` |
| `vn.travelmate.adapter.out.sqlite` | SQLite persistence adapters, mappers, and hashing utilities | `application.port.out`, domain, SQLite/JDBC |
| `vn.travelmate.adapter.out.memory` | In-memory adapters for sample or non-persistent data | `application.port.out`, domain |
| `vn.travelmate.adapter.out.security` | Servlet/HTTP session and security adapters | `application.port.out`, domain, Servlet API |
| `vn.travelmate.adapter.config` | Spring composition and dependency wiring | All layers, without business rules |

## DDD rules for Domain

- Model core concepts as **Entities** (identity-based), **Value Objects** (immutable, self-validating), and **Aggregate Roots** (consistency boundaries) under `vn.travelmate.domain.model`.
- Protect invariants at construction/mutation time using `domain.validation` guards and throw `domain.exception` types on violations.
- Keep `domain` 100% free of Spring, Jakarta/Servlet, Jackson, SQL, or external SDK annotations and imports.
- Keep business rules in `domain`; do not place them in controllers, persistence adapters, configurations, or React components.

## Hexagonal & Adapter rules

- Introduce an input port (`application.port.in`) for each use case. An inbound controller invokes the input port and maps transport data at the boundary.
- Introduce a narrow output port (`application.port.out`) when application logic needs persistence, AI, time, messaging, or another external capability.
- Keep transport validation (format, required headers, payload syntax) in `adapter.in.web.validation` and HTTP error mapping in `adapter.in.web.exception`.
- Wire implementations in `adapter.config`; application services receive ports through constructors.
- Replace an adapter by implementing the same port and preserving its documented contract.

## Adding a capability

Define the domain model, invariants, and domain exception first; define or extend the input use case; introduce a narrow output port only when needed; implement it in an adapter (`adapter.out.*`); wire it in `adapter.config`; expose it through a controller + validation/exception mapping in `adapter.in.web`; and test each boundary. Any new cross-layer dependency requires approval under governance.
