# Inicio abre directo en Alertas — plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** que el botón del inicio abra el Centro de Crisis en la pestaña `ALERTAS` en Android y web/PWA.

**Tech Stack:** Compose, Preact/TypeScript, Vitest/Testing Library, Playwright, Robolectric.

## Global Constraints

- Mantener el resto de pestañas y comportamiento del hub; sin cambios de datos/permisos.
- `web/dist` versionado y en LF; sin cambios de versión ni Release en este cambio.

### Task 1: Tests y web/PWA

**Files:** `web/src/ui/crisisHub.test.tsx`, `web/e2e/app.spec.ts`, `web/src/ui/CrisisHub.tsx`, `web/src/app.tsx`.

- [x] Actualizar tests para exigir `ALERTAS` seleccionada al abrir desde inicio y luego navegar a `ALBERGUES`; agregar `initialTab` a `CrisisHub` y pasar `"alerts"` desde `App`.
- [x] Correr Vitest, build y Playwright.

### Task 2: Android

**Files:** `app/src/main/java/com/modoalerta/app/ui/CrisisScreen.kt`, `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`.

- [x] Actualizar tests para iniciar en `ALERTAS`, ajustar tests de albergues para navegar a `ALBERGUES`.
- [x] Cambiar el estado inicial de `CrisisHubScreen` a `CrisisTab.ALERTS`; correr tests/lint/assemble.

### Task 3: Documentación y publicación

**Files:** `README.md`, `docs/03`, `docs/02`, `docs/07`, `web/dist/**`.

- [x] Documentar el comportamiento y verificación; reconstruir `web/dist`; merge local `--no-ff`, push y verificar CI + Pages.
