# ADR-004 — Publicación del snapshot en GitHub Pages con compuerta fail-closed

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La auditoría detectó que no había host, URL ni proceso de actualización definidos. El snapshot debe estar disponible por HTTPS sin costo y sin servidor propio.

## Decisión
Repositorio público `miravosqueinteresante/modo-alerta`; GitHub Pages con origen “GitHub Actions”; URL `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`. Workflow `snapshot.yml` cada hora (`cron: '17 * * * *'`) y manual (`workflow_dispatch`): tests → build → compuerta fail-closed → deploy con `actions/deploy-pages` → verificación de `generated_at` publicado. Artefacto por corrida retenido 30 días para rollback (`rollback.yml`). La app agrega `?v=<clockMillis>` para evitar caché vieja.

**Actualización 29/12/2026:** el cron pasó de `'17 * * * *'` (cada hora) a `'7,22,37,52 * * * *'` (cada 15 min desfasado) porque GitHub Actions omitió/retrasó la mayoría de las corridas horarias y el snapshot superó las 3 h (`DESACTUALIZADO`). Se documenta además un disparador externo opcional por `workflow_dispatch` con token fuera del repo en [`05_flujo_trabajo_github.md`](../05_flujo_trabajo_github.md) §3.2; el resto de la decisión sigue vigente.

## Alternativas
- **Commitear `docs/snapshot.json` a `main`:** choca con rama protegida y ensucia el historial; descartado.
- **Host estático externo:** otra cuenta/servicio que mantener; descartado.
- **Solo ejecución manual local:** no garantiza frescura; se mantiene como comando de desarrollo, no como operación principal.

## Consecuencias
- Publicación horaria gratuita y reproducible.
- Si la compuerta falla, no se publica y queda el snapshot anterior; la app muestra caché/respaldo.
- El repo es público: no debe contener secretos (el keystore release es local y está ignorado).
