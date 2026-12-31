# ADR-014 — Pipeline resiliente: desacoplar secciones curadas, automatizar refugios, reintentos y monitoreo

**Fecha:** 31/12/2026 · **Estado:** Aceptado

## Contexto
El 30/12/2026 el snapshot quedó bloqueado ~18 h porque `scripts/data/shelters.json` venció a las 48 h y la compuerta rechazaba el snapshot completo (`crisis.shelters.valid_until debe ser futuro`). Además, `curate_shelters.py` no se ejecutaba en ningún workflow, una falla transitoria de Open-Meteo (`ciudad_del_este`) abortó una corrida sin reintentos y no había aviso operativo al fallar.

## Decisión
1. **Desacoplar la compuerta:** `snapshot_gate.py` sigue validando la estructura de `crisis.shelters`, pero una vigencia vencida es una sección opcional degradada y **no** bloquea el snapshot principal. La app ya aplica fail-closed y oculta el listado con aviso explícito. Río, clima, noticias y avisos mantienen la compuerta estricta.
2. **Automatizar la curación de refugios:** `snapshot.yml` ejecuta `python scripts/curate_shelters.py --out scripts/data/shelters.json` antes de construir el snapshot, como paso **best-effort** (`continue-on-error: true`). El script valida mínimo 100 refugios, mantiene la lista sin PII y escribe atómico; si la fuente falla o viene incompleta no sobrescribe el archivo y el snapshot se publica con el directorio anterior (marcado vencido si corresponde).
3. **Reintentos HTTP:** helper `scripts/sources/http.py` con 3 intentos y backoff exponencial (0.5 s, 1 s) para errores de conexión/timeout y HTTP 429/5xx; se usa en todas las fuentes (SIAGUAPY, DMH, SEN, Open-Meteo, avisos, umbrales, RSS/HOY y curación de refugios).
4. **Monitoreo operativo:** si `snapshot.yml` falla, un job `alert` abre o actualiza un issue de GitHub; cuando se recupera, `resolve` lo cierra. El workflow `healthcheck.yml` corre cada 30 min, verifica que el snapshot publicado tenga ≤60 min y que el pronóstico DMH no esté vencido, y abre/cierra un issue propio.
5. **Pronóstico DMH:** sigue curado manualmente (no hay API oficial), pero su vencimiento se monitorea y no bloquea el snapshot principal. Queda pendiente un parser automático del boletín.

## Alternativas
- **Mantener el bloqueo total por refugios:** simple, pero tumba el servicio por una sección opcional; descartado.
- **Renovación manual periódica:** no escala ni avisa; descartado.
- **Scrapear el PDF DMH:** frágil y sin formato estable; diferido.

## Consecuencias
- El snapshot de río/clima/noticias sigue publicándose aunque el portal municipal de refugios falle o el directorio venza; la UI muestra el estado honesto de cada sección.
- Los fallos transitorios de red se absorben mejor; los fallos persistentes quedan visibles en GitHub Issues.
- Dependencia operativa de `gh` CLI y permisos `issues: write` del `GITHUB_TOKEN` en los workflows.
