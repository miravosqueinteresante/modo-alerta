# ADR-001 — Snapshot JSON estático + pipeline Python

**Fecha:** 26/12/2026 · **Estado:** Aceptado (revisado 27/12/2026)

## Contexto
App privada para 3–5 amigos, presupuesto cero, sin backend ni mantenimiento 24/7. Las fuentes son HTML/JSON/RSS públicos que cambian de formato.

## Decisión
Un pipeline Python (`scripts/build_snapshot.py`) lee las fuentes, valida y genera `snapshot.json` estático. La app Android lo descarga por HTTPS, lo cachea y usa un respaldo embebido. El host es GitHub Pages (ADR-004).

## Alternativas
- **App llamando directo a las fuentes:** parseo frágil en Kotlin y actualizaciones de app ante cada cambio. Descartada.
- **Backend propio 24/7:** más infraestructura y mantenimiento sin beneficio para 3–5 usuarios. Descartada.

## Consecuencias
- Correcciones de fuentes sin publicar APK.
- Dependencia de GitHub Pages/Actions y de la compuerta fail-closed.
- Datos con latencia de hasta ~1 hora (cadencia del workflow).
