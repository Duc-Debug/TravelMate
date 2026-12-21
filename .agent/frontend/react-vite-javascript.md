# Frontend: React, JavaScript, Vite & Ocean Glass UI

## Scope

These rules apply to `frontend/`. The supported stack is React 19, JavaScript, and Vite 8. Keep source files as `.js` or `.jsx`; do not migrate to TypeScript, add a UI library, router, state library, or test framework without approval.

For all UI design, tokens, component contracts, and QA checklists, read:
- [.agent/skills/travelmate-ui-design/SKILL.md](../skills/travelmate-ui-design/SKILL.md)
- [docs/design-system/README.md](../../docs/design-system/README.md)
- [docs/design-system/QA.md](../../docs/design-system/QA.md)

## Architecture (Feature-based)

Organize `frontend/src/` into clear layers inspired by Bulletproof React and Ocean Glass conventions:

- `app/` — App shell (`App.jsx`, `AppHeader.jsx`), top-level layout, and lightweight session-based path handling (`window.history`).
- `features/<feature>/` — Domain-aligned modules (`auth`, `trips`, `catalog`, `planner`, `recommendations`, ...), each containing its own `api/`, `hooks/`, `components/`, and `model/`.
- `components/ui/` — Shared Ocean Glass UI primitives (`OceanDock`, etc.).
- `shared/` — Cross-feature primitives: `api/httpClient.js` (`ApiError`, `request()`, `X-TravelMate-Request`), `hooks/useAsyncResource.js`, and reusable `ui/` components (`AsyncState`, `FormField`, etc.).
- `styles/` — Ocean Glass tokens (`ocean.css`) and layered CSS (`tokens.css`, `base.css`, `layout.css`, `components.css`) plus CSS Modules (`*.module.css`) using `--tm-*` variables.

## Ocean Glass UI/UX conventions

Follow [docs/design-system/README.md](../../docs/design-system/README.md):

- **Design Tokens (`frontend/src/styles/ocean.css`):** Define colors, spacing, radii, shadows, typography (`Be Vietnam Pro` 400/600/700), and gradients via `--tm-*` variables. Prefer Cloud White (`--tm-bg`), white cards (`--tm-paper`), Ink text (`--tm-ink`), Ocean Blue (`--tm-primary`), Deep Ocean (`--tm-hover`), Turquoise (`--tm-teal`), and Sunset (`--tm-sunset`).
- **Material & Liquid Glass (`components/ui/OceanDock`):**
  - Only `OceanDock` may import `liquid-glass-react`.
  - Use `mode="css"` by default, `mode="liquid"` only on floating navigation over patterned/image backgrounds, and `mode="solid"` for fallback, reduced-transparency, or forced-colors.
  - Never use glass on admin tables, form inputs, alerts, currency amounts, or timelines.
  - Do not stack filters or attach navigation to the decorative glass layer.
- **Accessibility & Contrast:** Keep touch targets $\ge 44\text{px}$, visible `:focus-visible` outlines (`3px solid var(--tm-focus)`, offset `2px`), `tabular-nums` for VND currency, durations, and dates, and respect `prefers-reduced-motion` / `prefers-reduced-transparency`.

## Implementation rules

- Build small, focused components with explicit inputs and clear names (English identifiers, Vietnamese UI text).
- Keep reusable UI in `components/ui/` or `shared/ui/`, user-interaction state in components or focused hooks, and HTTP communication in `shared/api/httpClient.js` + `features/*/api/` rather than scattered `fetch` calls.
- Use `/api` through the Vite proxy and keep server URLs/configuration in the approved environment-variable boundary.
- Render loading, empty, error, and success states (`LoadingState`, `EmptyState`, `ErrorState`, `AsyncState`). Keep business errors visible after toasts dismiss.
- Use semantic HTML, associated labels, keyboard-accessible controls, meaningful button names, and visible focus states.
- Keep presentation logic out of backend contracts. Do not duplicate domain rules that the backend must enforce.
- Do not add code comments, JSX comments, TODOs, or dead commented-out code.

## Verification

Run from `frontend/`:

```text
npm run build
```

Verify the checklist in [docs/design-system/QA.md](../../docs/design-system/QA.md). If changing `OceanDock`, also verify `/ocean.html` in Vite dev. Do not modify `package-lock.json` unless an approved dependency change requires it.

## Backend coordination

Treat the documented HTTP contract as the source of truth. If a screen needs an endpoint or response field that does not exist, report the requirement to the coordinator; do not fabricate a client-side contract.
