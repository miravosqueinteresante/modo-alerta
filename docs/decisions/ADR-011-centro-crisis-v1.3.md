# ADR-011 — Centro de crisis v1.3: fuentes verificadas, curaduría y fail-closed

**Fecha:** 28/12/2026 · **Estado:** Aceptado · **Implementado en:** v1.3.0

## Contexto
La app ya cubría río y clima. La investigación del 27–28/12/2026 mostró que, para emergencias, la mayoría de las fuentes oficiales paraguayas no tienen feeds estructurados estables: SEN no publica listado nominal de refugios ni ocupación en tiempo real; MOPC publica PDFs irregulares en Drive (con días de atraso); ANDE bloquea bots y no tiene API; el mapa de ESSAP es ciudadano; SATSEN no tiene API pública; DMH publica un único aviso vigente en HTML; HOY tiene su RSS y sitemap congelados en 2023.

## Decisión
1. **Snapshot aditivo (schema_version 1)** con sección opcional `crisis` (pronóstico DMH, teléfonos, refugios, enlaces de rutas/servicios, alertas oficiales, guía, lluvia en cuencas) y `river.thresholds` opcional. La app vieja ignora claves desconocidas; la nueva tolera snapshots sin `crisis`.
2. **Teléfonos:** lista estática verificada (911/132/141 gratis y verificados; SEN institucional; Encarnación COE; Pilar WhatsApp; centrales municipales parciales). **No se muestra 131**. Franja fija 911/132/141 sobre el contenido (siempre visible, `ACTION_DIAL`, sin permiso de llamadas).
3. **Umbrales:** se parsean de las páginas oficiales de SIAGUAPY (Asunción 4,5/5,5/8,0; Concepción 6,0/7,0/8,0; Villeta 5,5/7,5/8,0; Pilar 8,0/9,0/9,5 m); la app muestra “X m sobre” o “faltan X m”. Encarnación/CdE: sin umbrales oficiales publicados.
4. **Pronóstico DMH:** archivo curado `scripts/data/forecast_dmh.json` con el documento oficial elegido (Mesa Técnica 23/12/2026: Asunción 9,50–9,70; Concepción 9,80; Pilar 9,70; pico 26/12–05/01 ±20 cm) y su fuente/fecha; no se mezcla con la tabla del PDF del 21/12 ni se generan pronósticos propios. Si vence, la app muestra “Sin pronóstico oficial vigente — consultá DMH”.
5. **Refugios:** `scripts/curate_shelters.py` lee la matriz oficial de Asunción y genera `scripts/data/shelters.json` **sin PII** (sin contactos/teléfonos/responsables) con corte, verificación y `valid_until` (48 h). El 28/12 la matriz tenía 173 refugios, 3 con coordenadas, 89 con capacidad prevista y 166 con familias reportadas al 28/12; 120 con enlace de Maps. Se muestra capacidad prevista y familias reportadas con fecha; **ocupación actual y estado operativo siempre “sin dato oficial”**. Al vencer, el listado se bloquea y quedan enlaces oficiales. Otras ciudades: tarjetas de referencia oficial (Pilar, Encarnación) o “sin listado oficial verificado” (Villeta, CDE; Concepción referencia OPS/COE). Total nacional 230 (Cecam vía La Nación 27/12) solo como contexto.
6. **Rutas/servicios:** solo enlaces oficiales + estructura de eventos curados con `vigencia_hasta`; si no hay eventos: “Sin eventos oficiales recientes cargados”; nunca inferir “sin cortes”. No scraping de MOPC/ANDE/ESSAP.
7. **Alertas:** enlaces DMH (avisos, boletín especial), SEN Lluvias y ríos y SATSEN; parser DMH `/avisos` aislado que devuelve `dmh_aviso` o `None` y, si falla, no publica aviso (fallback a enlace). Sin scraping de SATSEN.
8. **Guía “Qué hacer”** estática en snapshot/fallback, atribuida a MSPBS/DGVS, OPS/OMS y AFE; incluye cortar luz solo sin tocar agua, hervir 5 minutos/clorar, botas y guantes (leptospirosis), dengue, cables caídos, kit y refugio.
9. **Lluvia en cuencas:** Open-Meteo modelado en 6 puntos proxy (Alta Paraguay/Pantanal y Alto Paraná/Brasil-Itaipú), 31 días diarios para calcular 7/14/30 días; rotulado “modelado, no observación oficial ni alerta”; enlaces a DMH Publicaciones e Itaipú. No se usa Yrato/INMET/ANA/SENAMHI en v1.3.
10. **HOY:** su RSS (`/feed`) y sitemap están congelados en 2023; se usa la portada HTML (robots permite `/`) con filtro temático, máximo 6 candidatos y metadatos (`article:published_time`, descripción) de cada nota. Allowlist `www.hoy.com.py`; tope de 8 titulares y 2 por fuente se mantiene. Se agregó sanitizador de XML para comentarios/scripts tras `</rss>`.
11. **Notificaciones:** pospuestas a v1.4 (WorkManager + diff local, opt-in, sin garantía de tiempo real; ver plan).

## Consecuencias
- La app es útil offline para teléfonos, guía, refugios (mientras el snapshot esté vigente) y enlaces.
- Si una fuente falla o un dato vence, la app lo dice; no inventa ocupación, rutas habilitadas ni alertas.
- Mantenimiento humano necesario para pronóstico DMH, refugios y eventos curados; el vencimiento fail-closed evita mostrar datos viejos como vigentes.
- Riesgo de licencias/ToS: se mantiene curaduría manual con atribución, sin redistribuir datos personales ni scraping agresivo.
