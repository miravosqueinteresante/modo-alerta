# ADR-008 — Identidad visual Cyberpunk NERV-9

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La identidad 16 bits/pixel art de v1.0.0 (paleta oscura, Silkscreen/Pixelify Sans, escena pixel con Capi y baliza) resultó poco legible para el autor y no representaba el tono deseado. El autor pidió un rediseño gráfico cyberpunk inspirado en Cyberpunk 2077, Neon Genesis Evangelion y Ghost in the Shell, manteniendo todas las secciones y funcionalidades existentes (sin pivot funcional).

## Decisión
Adoptar el sistema visual **NERV-9**:
- Paleta negro grafito con naranja NERV como acento de marca/actual, cian fósforo para datos/gráfica, amarillo para foco/alerta y rojo solo para desastre/error.
- Tipografías OFL locales: **Rajdhani** (títulos/números), **IBM Plex Sans** (texto) e **IBM Plex Mono** (telemetría/fechas); se eliminan Silkscreen y Pixelify Sans.
- Paneles HUD biselados (`HudPanel`), fondo con retícula/scanline sutil, chips de estado con etiqueta textual y botones HUD de 48 dp.
- Reemplazar la escena pixel/Capi por una **gráfica de hitos de altura del río** (`RiverMilestoneChart`) alimentada por `river.milestones` opcional en el snapshot (mín/máx histórico DMH, actual y ayer derivado solo si nivel y tendencia comparten fecha).
- Chip de estado de datos en el header derivado de `origin`/`ageMillis`/`isRefreshing` (`LIVE`, `DESACTUALIZADO`, `CACHÉ`, `RESPALDO`, `SYNC…`).

## Alternativas
- **Night City (amarillo/magenta/glitch):** más reconocible como Cyberpunk 2077, pero con riesgo de ruido y sobrecarga visual; descartado como dirección principal.
- **Section 9 (monocromo verde fósforo):** muy legible pero menos energético para “alerta”; su paleta cian se incorpora como acento.

## Consecuencias
- La app y la documentación activa dejan de usar pixel art/16 bits; los snapshots viejos sin `milestones` siguen funcionando (muestran el punto actual o `SIN HITOS HISTÓRICOS`).
- El pipeline DMH parsea mínimo/máximo histórico y la compuerta valida `milestones` cuando está presente.
- Se mantienen intactas las secciones, fuentes de datos, compuerta fail-closed, noticias, clima, caché y flujos; el release pasa a `v1.1.0`.
