# Frontend: React, JavaScript, Vite

## Scope

These rules apply to `frontend/`. The supported stack is React 19, JavaScript, and Vite 8. Keep source files as `.js` or `.jsx`; do not migrate to TypeScript, add a UI library, router, state library, or test framework without approval.

## Implementation rules

- Build small, focused components with explicit inputs and clear names.
- Keep reusable UI in components, user-interaction state in components or focused hooks, and HTTP communication in a dedicated API layer rather than scattered `fetch` calls.
- Use `/api` through the Vite proxy and keep server URLs/configuration in the approved environment-variable boundary.
- Render loading, empty, error, and success states for asynchronous data.
- Use semantic HTML, associated labels, keyboard-accessible controls, meaningful button names, and visible focus states.
- Keep presentation logic out of backend contracts. Do not duplicate domain rules that the backend must enforce.
- Do not add code comments, JSX comments, TODOs, or dead commented-out code.

## Verification

Run from `frontend/`:

```text
npm run build
```

Run the dev server or browser checks only when needed for the changed behaviour. Do not modify `package-lock.json` unless an approved dependency change requires it.

## Backend coordination

Treat the documented HTTP contract as the source of truth. If a screen needs an endpoint or response field that does not exist, report the requirement to the coordinator; do not fabricate a client-side contract.
