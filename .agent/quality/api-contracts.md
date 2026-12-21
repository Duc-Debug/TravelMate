# API contracts

## Contract ownership

The backend owns the HTTP contract. Controllers and their DTOs define its translation boundary; frontend code consumes the documented contract. A public endpoint, request field, response field, status code, or error-shape change requires prior approval.

## Rules

- Use resource-oriented paths under `/api` and the appropriate HTTP method.
- Validate malformed or missing external input at the HTTP boundary.
- Return consistent JSON media types, status codes, and error shape.
- Do not expose domain internals, persistence entities, stack traces, secrets, or vendor-specific SDK objects.
- Preserve backward compatibility unless an approved breaking change defines migration and frontend coordination.
- Add or update boundary tests whenever the contract changes.

## Error responses

Use one stable project error representation once introduced. It should identify the status, a machine-readable error code, a human-readable message safe for clients, and field-level validation details when relevant. Do not leak exception class names or internal implementation details.
