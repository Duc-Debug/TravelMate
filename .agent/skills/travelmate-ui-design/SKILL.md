---
name: travelmate-ui-design
description: Build or review Vietnamese TravelMate React interfaces, Liquid Glass navigation, responsive forms, trip timelines and admin views.
---

# UI workflow
1. Read root AGENTS.md and docs/design-system/README.md. Identify the issue, story, AC and BR from the sprint backlog or issue. Report missing requirements explicitly. Do not invent endpoints.
2. Inspect src under frontend, including existing styles.css, App.jsx and adjacent tests. Map each requested change to an existing component or one narrowly scoped new component. Preserve loading, empty, failure, retry and keyboard paths.
3. Use CSS Modules and --tm-* variables. For navigation, import OceanDock. Pass real links or buttons as children. Do not attach navigation to the decorative layer. For a new non-navigation glass surface use CSS tokens on a semantic element. Do not stack filters.
4. Keep dates, costs, errors and editable data on readable surfaces. Do not hide business errors behind a toast. Treat backend validation and authorization as authoritative.
5. Run npm run build from frontend. Run available tests and verify the checklist in docs/design-system/QA.md. If changing the dock, open /ocean.html in Vite dev and test the integrated screen too.
6. Report changed files, AC coverage, commands and results, gaps and remaining device checks. Never report a check as passed without running it.
