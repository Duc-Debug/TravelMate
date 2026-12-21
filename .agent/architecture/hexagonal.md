# Hexagonal Architecture

TravelMate uses Ports and Adapters. The dependency direction is `adapter -> application -> domain`.

## Package boundaries

| Package | Responsibility | May depend on |
| --- | --- | --- |
| `vn.travelmate.domain` | Business concepts, invariants, and policies | Java standard library only |
| `vn.travelmate.application.port.in` | Use-case contracts | Domain |
| `vn.travelmate.application.port.out` | Required external capabilities | Domain and application types |
| `vn.travelmate.application.service` | Use-case orchestration | Domain and application ports |
| `vn.travelmate.adapter.in` | HTTP and other incoming delivery | Application input ports |
| `vn.travelmate.adapter.out` | Persistence, AI, and external implementations | Application output ports and external libraries |
| `vn.travelmate.adapter.config` | Spring composition and wiring | All layers, without business rules |

## Rules

- Keep business rules and invariants in `domain`; do not place them in controllers, entities, configurations, or React components.
- Introduce an input port for each use case. An inbound adapter invokes the input port and maps transport data at the boundary.
- Introduce an output port when application logic needs persistence, AI, time, messaging, or another external capability. An outbound adapter implements it.
- Keep Spring annotations, HTTP types, JPA types, SQL, JSON, and SDK types out of `domain` and `application`.
- Wire implementations in `adapter.config`; application services receive ports through constructors.
- Replace an adapter by implementing the same port and preserving its documented contract.

## Adding a capability

Define the domain rule first, define or extend the input use case, introduce a narrow output port only when needed, implement it in an adapter, wire it in configuration, expose it through an inbound adapter, and test each boundary. Any new cross-layer dependency requires approval under governance.
