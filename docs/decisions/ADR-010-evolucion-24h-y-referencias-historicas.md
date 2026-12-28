# ADR-010 — Gráfica de evolución 24 h y referencias históricas (reemplaza riel+detalle)

**Fecha:** 27/12/2026 · **Estado:** Aceptado · **Reemplaza parcialmente a [ADR-009](ADR-009-grafica-riel-clima-lluvia.md)** (solo la sección de gráfica; el clima orientado a lluvia y la procedencia del río se mantienen).

## Contexto
La gráfica riel+detalle de v1.2.0 tenía dos defectos señalados por el autor:
1. El riel “RANGO HISTÓRICO” era una línea recta de mínimo a máximo; parecía una serie de datos pero solo indicaba una posición relativa, sin significado visual claro.
2. La línea de detalle ordenaba los hitos por altura, no por fecha. En Concepción quedaba `HOY (27/12)` a la izquierda, `AYER* (26/12)` al medio y `MÁX (25/12)` a la derecha: fechas al revés, contradiciendo la tendencia `↓ -7 cm / 24 H`.

## Decisión
- **Gráfica de evolución 24 h:** X cronológica `AYER → HOY` (hoy a la derecha), Y auto-escalada a los valores recientes (`span >= 0,40 m`), línea cian, HOY destacado en naranja, leyenda de fechas en Compose debajo del lienzo y nota si `AYER` es derivado.
- **Referencias históricas:** tarjetas `MÍN HISTÓRICO` y `MÁX HISTÓRICO` con valor y fecha completa; si HOY iguala o supera el máximo, la tarjeta muestra `HOY = MÁX HISTÓRICO` / `HOY = NUEVO MÁX` con borde naranja. Si no hay hitos, no se muestra la sección.
- Se elimina el riel y el resumen inferior redundante.

## Alternativas
- **Mantener el riel como barra de rango:** se descartó por pedido explícito del autor; las tarjetas comunican mejor el dato histórico con fecha.
- **Graficar los 4 hitos en un eje de tiempo:** las fechas históricas (1944, 1968, 1983, 2021, 2023, 2024, 2026) no forman una serie reciente; mezclarlas con ayer/hoy distorsiona la escala y la lectura. Se separan evolución reciente y referencias.
- **Ordenar por altura:** es lo que produjo la línea invertida; descartado.

## Consecuencias
- La pendiente de la línea coincide siempre con el signo de la tendencia (`+` sube, `-` baja).
- Concepción se lee: ayer 9,69 (26/12) → hoy 9,62 (27/12), con `MÁX HISTÓRICO 9,70 (25/12/2026)` y `MÍN HISTÓRICO 0,34 (07/01/1968)` como referencias.
- Cambio solo de app y documentación; snapshot y pipeline sin cambios. Release `v1.2.1` (`versionCode 4`).
