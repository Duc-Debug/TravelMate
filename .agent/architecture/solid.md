# SOLID rules

Apply SOLID as a design test, not as a reason to create unnecessary abstractions. Prefer the smallest design that keeps business code understandable, testable, and extensible.

| Principle | TravelMate rule |
| --- | --- |
| Single Responsibility | A controller translates HTTP, a use case coordinates one business outcome, a domain type protects one cohesive set of invariants, and an adapter handles one external concern. |
| Open/Closed | Extend behaviour through a new port implementation, strategy, or focused domain policy rather than editing a growing conditional chain. |
| Liskov Substitution | Every adapter implementation honours its port contract, including errors, nullability, ordering, and side effects. Do not implement unsupported methods that fail at runtime. |
| Interface Segregation | Define small ports for the consuming use case. Do not expose a broad repository or client interface when a focused capability is sufficient. |
| Dependency Inversion | Application services depend on input/output port abstractions; Spring configuration and adapters supply concrete implementations. |

## Review checklist

- Does each class have one clear reason to change?
- Would adding a new storage, AI, or provider implementation avoid modifying the domain use case?
- Can every implementation safely replace its port type?
- Does a consumer depend only on methods it uses?
- Is the dependency direction still adapter to application to domain?

Reference: [CodelyTV Java SOLID examples](https://github.com/CodelyTV/java-solid-examples).
