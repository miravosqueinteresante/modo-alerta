# ADR-003 — Sin notificaciones ni alertas propias en v1

**Fecha:** 26/12/2026 · **Estado:** Aceptado (revisado 27/12/2026)

## Contexto
“Modo Alerta” puede generar expectativa de alarma automática o de servicio oficial. La v1 es un tablero de consulta rápida para autor y amigos.

## Decisión
No hay notificaciones push/locales, ni botones que simulen activar alertas, ni emisión de avisos propios. La app muestra el estado oficial del río donde la fuente lo publica (SIAGUAPY, 4 ubicaciones), enlaza a DMH/SEN y muestra un aviso visible: “No es una alerta oficial”.

## Alternativas
- **Notificaciones locales por umbral:** requiere trabajo de background, permisos (Android 13+), pruebas de batería y define expectativas de exactitud. Se evalúa en v2.
- **Push desde backend:** descartado por costo/complejidad.

## Consecuencias
- Alcance acotado y menor riesgo de que se interprete como servicio oficial.
- Si el usuario quiere avisos oficiales, la app lo deriva a DMH/SEN.
