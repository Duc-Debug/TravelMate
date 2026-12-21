# Frontend: React, JavaScript, Vite & Liquid Glass UI

## Scope

These rules apply to `frontend/`. The supported stack is React 19, JavaScript, and Vite 8. Keep source files as `.js` or `.jsx`; do not migrate to TypeScript, add a UI library, router, state library, or test framework without approval.

## Architecture (Feature-based)

Organize `frontend/src/` into four clear layers inspired by Bulletproof React:

- `app/` — App shell (`App.jsx`, `AppHeader.jsx`), top-level layout, and lightweight session-based path handling (`window.history`).
- `features/<feature>/` — Domain-aligned modules (`auth`, `trips`, `catalog`, `planner`, ...), each containing its own `api/`, `hooks/`, and `components/`.
- `shared/` — Cross-feature primitives: `api/httpClient.js` (`ApiError`, `request()`, `X-TravelMate-Request`), `hooks/useAsyncResource.js`, and reusable `ui/` components (`AsyncState`, `FormField`, etc.).
- `styles/` — Global design tokens and layered CSS (`tokens.css`, `base.css`, `layout.css`, `components.css`) plus optional CSS Modules (`*.module.css`) for feature-specific styles.

## Apple Liquid Glass UI/UX conventions (CSS-first)

Adapt Apple-style Liquid Glass principles (`open-glass-ui`, `nikdelvin/liquid-glass`) using pure CSS (no runtime dependencies):

- **Layered translucency:** Use `backdrop-filter: blur(...) saturate(...)` with subtle semi-transparent surfaces (`rgba(...)` / `color-mix(...)`) and crisp specular top-edge border highlights on floating headers, toolbars, modals, and elevated panels.
- **Warm Editorial Base + Contrast:** Preserve TravelMate's warm paper canvas (`#f8f6ef`) and deep forest ink (`#192b24` / `#1b4b38`). Never sacrifice WCAG AA text contrast for transparency; keep body text and form inputs on high-contrast surfaces.
- **Motion & Accessibility:** Respect `@media (prefers-reduced-motion: reduce)`, keep interactive touch targets $\ge 44\text{px}$ (`2.75rem`), maintain visible `:focus-visible` outlines, and use `tabular-nums` for VND currency, durations, and dates.

## Implementation rules

- Build small, focused components with explicit inputs and clear names.
- Keep reusable UI in `shared/ui/`, user-interaction state in components or focused hooks, and HTTP communication in `shared/api/httpClient.js` + `features/*/api/` rather than scattered `fetch` calls.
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
