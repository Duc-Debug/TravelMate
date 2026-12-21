# Testing and definition of done

## Test by boundary

- Domain: test business invariants and policies without Spring.
- Application: test use-case behaviour with fake or mocked output ports.
- Adapters: test HTTP mapping, persistence/integration behaviour, and configuration only where their boundary warrants it.
- Frontend: verify the changed user path, including loading and error behaviour when applicable.

## Rules

- Every behaviour change includes tests appropriate to its risk and boundary.
- Tests describe observable behaviour, not incidental implementation details.
- Keep tests deterministic: no real network, clock, random value, or shared mutable state unless explicitly controlled.
- Do not delete assertions, relax expectations, mark tests skipped, or lower coverage to force a pass.
- Run the narrowest useful check during development and the relevant package build before handoff.

## Definition of done

A task is ready for handoff only when its acceptance criteria are checked, affected tests/builds have passed or are explicitly reported as blocked, the diff contains no unrelated changes, API changes are synchronized across boundaries, and documentation/configuration changes are included where needed.
