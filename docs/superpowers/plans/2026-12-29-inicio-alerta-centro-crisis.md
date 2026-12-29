# Inicio: Alerta y Centro de Crisis — plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** mostrar un resumen de Alertas en el botón del inicio y renombrarlo `ALERTA Y CENTRO DE CRISIS` en Android y web/PWA.

**Tech Stack:** Compose/Material 3, Preact/TypeScript, Vitest/Testing Library, Compose UI tests, Playwright.

## Global Constraints

- Sin inventar alertas: usar solo `crisis.official_alerts`; estados vacío/sin aviso explícitos.
- Mantener paridad de textos Android/web y accesibilidad ≥48 px.
- `web/dist` versionado debe coincidir con el build; sin cambios de versión/Release.

### Task 1: Web/PWA (tests primero)

**Files:** `web/src/ui/CrisisQuickRow.tsx`, `web/src/app.tsx`, `web/src/styles/app.css`, tests `web/src/ui/homePanels.test.tsx`, `web/src/ui/crisisHub.test.tsx`, `web/e2e/app.spec.ts`.

- [ ] Escribir tests que fallen: título `ALERTA Y CENTRO DE CRISIS`, subtítulo con `Alertas`, resumen de aviso DMH activo, sin aviso y sin datos; botón `Abrir alerta y centro de crisis`; E2E actualizado.
- [ ] Implementar `CrisisQuickRow` con prop `alerts: OfficialAlertsInfo | null`, estilos del resumen y `aria-describedby`; pasar `officialAlerts` desde `App`.
- [ ] Correr Vitest, build y Playwright.

### Task 2: Android

**Files:** `app/src/main/java/com/modoalerta/app/ui/HomeScreen.kt`, test `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`.

- [ ] Actualizar tests que fallen: título nuevo, subtítulo, resumen de aviso DMH activo, sin aviso y sin datos; descripción `Abrir alerta y centro de crisis`.
- [ ] Implementar `CrisisQuickRow(alerts, onShowCrisis)` con el mismo contenido/estados y pasar `officialAlerts` desde `MainContent`.
- [ ] Correr `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.

### Task 3: Documentación y publicación

**Files:** `docs/03_identidad_visual_cyberpunk.md` §11, `docs/02_arquitectura_tecnica.md` §12, `docs/07_validacion_v1.md`, `README.md`, `web/dist/**`.

- [ ] Actualizar docs y regenerar `web/dist`; correr suite Python, enlaces, Vitest/Playwright, Android y verificar `web/dist` en LF.
- [ ] Commit en rama local, merge local `--no-ff`, push y verificar CI/deploy; sin Release.
