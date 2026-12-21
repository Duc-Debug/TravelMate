# Security, configuration, and dependencies

## Secrets and configuration

- Never commit secrets, tokens, private keys, passwords, connection strings containing credentials, or production data.
- Use environment variables or approved secret management for sensitive configuration. Keep `.env.example` limited to safe placeholders.
- Do not print sensitive values in logs, errors, tests, issue comments, commits, or handoffs.
- Treat auth, authorization, CORS, cookies, headers, rate limiting, and external service configuration as security-sensitive changes requiring approval.

## Dependencies

- Prefer the standard library and existing dependencies.
- Before proposing a new or upgraded dependency, identify purpose, maintenance status, license compatibility, security implications, alternatives, and affected lockfiles/build configuration.
- Do not run install, upgrade, or generated lockfile changes without approval.

## Input and output

- Validate untrusted input at each external boundary.
- Use parameterized persistence APIs; never construct queries from unchecked input.
- Encode output through the framework and avoid rendering untrusted HTML.
- Return safe error messages and keep diagnostic details in controlled logs only.
