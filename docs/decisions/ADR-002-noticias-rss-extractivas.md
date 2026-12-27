# ADR-002 — Noticias RSS extractivas sin IA

**Fecha:** 26/12/2026 · **Estado:** Aceptado (revisado 27/12/2026)

## Contexto
La app quiere dar contexto de la crisis con medios locales (ABC, La Nación, NPY, La Tribuna) sin API keys, sin costo y sin riesgo de alucinación.

## Decisión
Leer feeds RSS, extraer título, fuente, fecha, link y un extracto corto (≤200 caracteres) y filtrar por palabras clave de crisis con límites de palabra, dedupe y límites por fuente (máx. 2 por fuente, máx. 8 total, 0–8 permitido). Se llama “Titulares de la crisis”. No se genera resumen ni se scrapea el artículo completo. Sin IA.

## Alternativas
- **Resumen con LLM:** requiere API key/costo y riesgo de alucinación; además promete algo que el sistema no valida. Descartada para v1.
- **Google News RSS:** no verificado ni necesario; se usan feeds directos. Descartada.

## Consecuencias
- Solo títulos/extractos con atribución y link.
- Dependencia de la disponibilidad y términos de los feeds; si fallan los 4, no se publica snapshot que borre titulares previos.
- La UI aclara que no hay resumen generado.
