# ADR-004 — Publicación del snapshot en GitHub Pages con compuerta fail-closed

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La auditoría detectó que no había host, URL ni proceso de actualización definidos. El snapshot debe estar disponible por HTTPS sin costo y sin servidor propio.

## Decisión
Repositorio público `miravosqueinteresante/modo-alerta`; GitHub Pages con origen “GitHub Actions”; URL `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`. Workflow `snapshot.yml` cada hora (`cron: '17 * * * *'`) y manual (`workflow_dispatch`): tests → build → compuerta fail-closed → deploy con `actions/deploy-pages` → verificación de `generated_at` publicado. Artefacto por corrida retenido 30 días para rollback (`rollback.yml`). La app agrega `?v=<clockMillis>` para evitar caché vieja.

## Alternativas
- **Commitear `docs/snapshot.json` a `main`:** choca con rama protegida y ensucia el historial; descartado.
- **Host estático externo:** otra cuenta/servicio que mantener; descartado.
- **Solo ejecución manual local:** no garantiza frescura; se mantiene como comando de desarrollo, no como operación principal.

## Consecuencias
- Publicación horaria gratuita y reproducible.
- Si la compuerta falla, no se publica y queda el snapshot anterior; la app muestra caché/respaldo.
- El repo es público: no debe contener secretos (el keystore release es local y está ignorado).
