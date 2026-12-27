# ADR-005 — Matriz de fuentes de río y atribución separada nivel/tendencia

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La verificación en vivo del 27/12/2026 mostró que SIAGUAPY solo lista Asunción, Concepción, Villeta y Pilar (río Paraguay), con nivel+estado oficial pero sin tendencia. Encarnación y Ciudad del Este son estaciones del Paraná y no figuran allí. DMH convencional y SEN listan las 6 con nivel y variación diaria; ninguno publica el estado oficial de 4 niveles.

## Decisión
Mantener 6 ubicaciones:
- `river.level`: SIAGUAPY (nivel+estado) para las 4 que cubre; DMH como nivel de Encarnación/CdE y respaldo; SEN como último respaldo. Si la fuente no es SIAGUAPY, `status = "sin_dato"`.
- `river.trend`: DMH (“variación diaria”, `period: "24h"`) primario; SEN (“desde ayer”) respaldo; nunca derivado de SIAGUAPY.
- Cada bloque (`level`, `trend`) tiene su propio `source`, `source_url` y `observed_at`.

## Alternativas
- **Reducir a 4 ubicaciones:** más simple y con estado oficial completo, pero pierde Encarnación y Ciudad del Este, muy relevantes para el autor/amigos. Descartada.
- **Inferir estado para Encarnación/CdE:** inaceptable; no hay fuente oficial de 4 niveles para esas estaciones.
- **Un solo `source` para todo el bloque río:** ya demostró ser incorrecto (la tendencia no existe en SIAGUAPY). Descartado.

## Consecuencias
- La UI debe mostrar dos atribuciones separadas y explicar “Sin dato” en estado para Encarnación/CdE.
- La compuerta exige 4/4 estaciones SIAGUAPY y 6/6 nivel+tendencia para publicar.
- Si SIAGUAPY falla, no se publica un snapshot degradado que reemplace el último bueno.
