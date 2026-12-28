# Plan de implementación — Modo Alerta v1.3 “Centro de crisis”

**Spec:** [`docs/superpowers/specs/2026-12-27-modo-alerta-v1.3-crisis-design.md`](../specs/2026-12-27-modo-alerta-v1.3-crisis-design.md)
**Estado:** Fase 1 (v1.3.0) implementada y verificada; rediseño UX en v1.3.1 (ADR-012); Fases 2–3 pendientes. Base: v1.2.2.
**Investigación:** `research_crisis_features/` (local; hallazgos verificados al 27/12/2026).

## Fase 1 — v1.3.0 (MVP de crisis)

### Tarea 1 — HOY como quinta fuente de titulares
- `scripts/news_sources.json`: agregar `HOY` (`https://www.hoy.com.py/feed`, host `www.hoy.com.py`).
- `scripts/sources/news_rss.py`, `build_news.py`, `snapshot_gate.py`: allowlist `www.hoy.com.py`; mantener 0–8, máx. 2 por fuente, filtro temático y sin IA. Evaluar si el tope sube a 10 (decisión de producto; por defecto 8).
- Fixture `scripts/tests/fixtures/rss_hoy_2026-12-27.xml` (recorte real con links y fechas), tests de parseo/filtro/allowlist/privacidad; actualizar corpus si aporta titulares.
- App: sin cambios de código (ya muestra `source`); verificar que “HOY” aparezca en feed y en la lista de fuentes del diálogo.

### Tarea 2 — Umbrales oficiales por estación (SIAGUAPY)
- `scripts/sources/siaguapy.py` (o nuevo `siaguapy_umbrales.py`): obtener `https://siaguapy.mades.gov.py/historico-datos/<id>/<slug>` para Asunción (12), Concepción (8), Villeta (11), Pilar (16); parsear `Alerta: X m`, `Crítico: Y m`, `Desastre: Z m`; validar `alerta < critico < desastre` y rango `[-5,45]`; URL fuente.
- `scripts/sources/river_merge.py` / `build_snapshot.py`: agregar `river.thresholds` opcional `{alerta_m, critico_m, desastre_m, source:"SIAGUAPY", source_url}`; si falla el parseo de una estación, omitir umbrales de esa estación con aviso (sin romper el snapshot); Encarnación/CdE sin umbrales.
- `scripts/snapshot_gate.py`: validar umbrales si existen (numéricos finitos, orden creciente, rango, URL https).
- Fixtures con páginas HTML de las 4 estaciones; tests de parseo, orden inválido, ausencia.
- Android: `RiverThresholds` en `SnapshotModels.kt`; sanitizar en `SnapshotParser.kt`; `Formatters.kt` con función pura `thresholdRelation(level, thresholds)` → texto “X m sobre / faltan X m”; UI en `RiverHeroPanel` (`UMBRALES OFICIALES (SIAGUAPY)` con 3 filas, banda actual con texto+color); “Sin umbrales oficiales publicados” en Paraná; tests unitarios y Compose; 200 %.

### Tarea 3 — Pronóstico oficial DMH
- `scripts/forecast_dmh.json` (curado): `organismo`, `titulo`, `emitido_en`, `valido_hasta`, `fuente_url`, `nota`, `estaciones[]` con `location_id`, `min_m`, `max_m`, `pico_desde`, `pico_hasta`, `incertidumbre_m`. Cargar el documento oficial vigente (23/12/2026: Asunción 9,50–9,70; Concepción 9,80; Pilar 9,70; pico 26/12–05/01 ±20 cm) con enlace a DMH y fecha de verificación. **No** mezclar con la tabla del PDF del 21/12 (documentar ambas en el archivo si hace falta).
- `build_snapshot.py`: incluir `crisis.forecast`; `snapshot_gate.py`: validar fechas, rangos, `min<=max`, `location_id` válido, URL https, no futuro > tolerancia.
- Android: `ForecastInfo`/`ForecastStation` en models/parser; `ForecastPanel` en `HomeScreen` (debajo de tendencia o panel propio `PRONÓSTICO//DMH`): “DMH proyecta Asunción 9,50–9,70 m · pico 26/12–05/01 · ±20 cm”, “Emitido 23/12/2026”, enlace “Ver pronóstico oficial”, aviso “Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.”; si falta o está vencido: “Sin pronóstico oficial vigente — consultá DMH”. Tests modelo/parser/UI/vencimiento; 200 %.
- Fase posterior: parser del PDF “Informe Hidrometeorológico Conjunto” con fixtures de 2 ediciones y revisión humana; no en v1.3.0.

### Tarea 4 — Franja de emergencia fija y teléfonos verificados
- `app/src/main/res/raw` o `scripts/emergency_contacts.json` → snapshot `crisis.emergency_contacts` + fallback embebido. Nacionales: 911, 132, 141 (`verified`, `free`); SEN contacto institucional (0986 111-001 / 0983 235-331; `not_emergency_line`); Encarnación 0981 778 178 (COE, 14/12/2026); Pilar WhatsApp (0975) 635 041 (plan 2026, `whatsapp`); Asunción DGGRRD/PMT institucionales; Concepción/Villeta/CDE solo central en “Otros contactos”. **No** 131.
- `EmergencyStrip` en `HomeScreen` debajo del header, fuera del scroll (o en el encabezado fijo): 3 botones `911`, `132`, `141` (≥48 dp, accesibles, visibles a 200 %; código grande + rol).
- `util/Dialer.kt`: `Intent.ACTION_DIAL` con `tel:`; `DialerTest`; sin permiso `CALL_PHONE`; manejo de ausencia de app de teléfono.
- `CrisisHubScreen` → sección `TELÉFONOS`: lista completa agrupada (Nacionales / Tu ciudad / Otros contactos), con costo, confianza, `Verificado`, fuente; botones Llamar / WhatsApp; aviso “Si hay riesgo de vida, llamá al 911”.
- Gate/parser: validar números (`^[0-9+*#]{2,15}$`), `dial` seguro, URLs https, sin PII; tests.

### Tarea 5 — Centro de crisis y “Qué hacer” offline
- `HomeUiState.Content`: agregar `showCrisis: Boolean`, secciones internas (`CrisisSection` enum) o pantalla con scroll y anclas; `HomeViewModel`/`MainActivity` callbacks; `BackHandler`.
- Botón `CRISIS` en header (cuidar 200 %) o panel `CRISIS//AYUDA` en inicio; `CrisisHubScreen` con `HudPanel`s y `TrustBadge` (`Oficial`, `No reciente`, `Sin verificar`).
- `GuidanceScreen`/sección `QUÉ HACER`: contenido estático bundleado (y opcional en snapshot con `version`/fuente), segmentos Antes / Durante / Después; incluye explícitamente cortar luz solo sin agua, hervir 5 min / clorar, botas y guantes (leptospirosis), dengue (criaderos, repelente, no aspirina/ibuprofeno), cables caídos (alejarse, 911), kit, refugio; atribución MSPBS/DGVS, OPS/OMS, AFE; disclaimer.
- Tests Compose: secciones visibles, textos clave, 48 dp, 200 %, `contentDescription`; sin red.

### Tarea 6 — Albergues offline
- `scripts/build_shelters.py` (curaduría manual, no en runtime): descarga/lee el CSV oficial de Asunción (o copia local archivada), valida y **elimina PII** (nombres/teléfonos/contactos/columnas internas), conserva nombre, zona, capacidad prevista, familias reportadas + fecha, lat/lon válidas (rango Paraguay), `ocupacion_actual: null`, `estado_operativo: null`; genera `crisis.shelters` con `source_cutoff`, `valid_until` (24–48 h), `tipo: oficial_municipal`, `source_url`; `national_context` (230 albergues Cecam vía La Nación 27/12; 11.708 familias Asunción 27/12) etiquetado como agregado.
- Tarjetas por ciudad (Pilar plan 2026, Encarnación Ex DIBEN 14/12, Concepción COE/16 refugios OPS, Villeta/CDE sin listado oficial → enlace) como `references` sin pretender estado operativo.
- Gate/parser: validar estructura, coordenadas, fechas, `valid_until`, ausencia de campos PII; test de privacidad (`test_privacy.py` + test dedicado).
- Android: `ShelterInfo`, `ShelterCity`, sanitización; `SheltersSection` en hub con selector de ciudad (preselecciona ubicación), lista offline con búsqueda simple, tarjetas con “Ocupación actual: sin dato oficial” y “Estado operativo: sin dato oficial”; vencimiento → banner bloqueante y lista colapsada + enlaces; `geo:`/Maps “Cómo llegar” solo si hay coordenadas; opcional mapa esquemático Canvas (105 puntos) — si no entra en v1.3.0, lista offline + cómo llegar y mapa en v1.4.
- Tests: parser, PII, vencimiento, UI/200 %, fallback sin red.

### Tarea 7 — Rutas/servicios y alertas oficiales
- Snapshot `crisis.roads_services` con `links` oficiales (MOPC, ANDE, ESSAP, Asunción, Encarnación, SATSEN/SEN) y `events: []` (estructura para eventos curados con `vigencia_hasta`); gate valida; UI `LinksSection` con nota de frescura y “Sin datos oficiales recientes cargados — consultá fuentes oficiales”; nunca “sin cortes”.
- Snapshot `crisis.official_alerts`: `links` fijos (DMH avisos, DMH boletín especial, SEN Lluvias y ríos, SATSEN); `dmh_aviso` opcional parseado desde `https://www.meteorologia.gov.py/avisos` en pipeline con parser aislado:
  - Parsear `Fenómeno esperado`, `Fecha`, `Hora de emisión`, `Zona de cobertura`, `Departamentos afectados`; detectar “No hay aviso meteorológico vigente”.
  - Si el parseo falla o el HTML cambia: no publicar `dmh_aviso`; el snapshot sigue válido (no bloquear compuerta principal); registrar aviso interno. Fixtures: aviso activo (27/12/2026 23:02) y “sin aviso”.
  - Gate valida `dmh_aviso` si está presente (fechas, longitudes); app muestra banner/panel de aviso DMH con hora de emisión y enlace; si falta: “Consultá aviso vigente en DMH” + SATSEN.
- Tests Python (fixtures, fallo de parseo, snapshot viejo) y Android (secciones, banner, enlaces).

### Tarea 8 — Lluvia modelada en cuencas aguas arriba
- `scripts/sources/open_meteo.py` (o `basin_rain.py`): para 6 puntos proxy (Alta Paraguay/Pantanal: Cáceres, Corumbá, Porto Murtinho; Alto Paraná: Foz do Iguaçu, Guaíra, Porto Primavera) consultar Open-Meteo `daily=precipitation_sum&past_days=31&timezone=America/Asuncion`; guardar `{"date","mm"}`; si un punto falla, omitirlo (no inventar); `modeled_at`, `provider`, `label`.
- Gate: máximo 31 días por punto, valores `[0, 500]`, fechas ISO, al menos 2 puntos por zona; `crisis.basin_rain` opcional.
- Android: `BasinRain` models/parser; `BasinRainPanel` (inicio resumen + hub detalle): por zona, “últimos 7 / 14 / 30 días” (mm promedio de puntos o por punto; definir y documentar: promedio simple de puntos), etiqueta “LLUVIA MODELADA EN CUENCAS · Open-Meteo · no es observación oficial ni alerta”; enlaces DMH Publicaciones e Itaipú Hidrología; estado vacío/vencido; tests unitarios/UI/200 %.
- Documentar limitaciones (puntos proxy, modelo, no reemplaza boletines oficiales) en `docs/01_fuentes_datos.md`.

### Tarea 9 — Cierre v1.3.0
- Actualizar `docs/00`–`07`, README, ADR-011 (centro de crisis y fuentes), release notes `v1.3.0`, capturas, fallback snapshot.
- Bump `versionCode` (desde 5) / `versionName 1.3.0`; tests Python/Android, lint, builds, CI, verificación en dispositivo (online/offline/200 %) y publicación de release con SHA-256.

## Fase 2 — v1.4.0

### Tarea 10 — Notificaciones locales (WorkManager)
- `app/build.gradle.kts`: `androidx.work:work-runtime-ktx`; `AndroidManifest` permiso `POST_NOTIFICATIONS` (declarar; pedir en runtime desde Ajustes).
- `AlertDiffEngine` puro: entradas snapshot nuevo/anterior + preferencias + última notificación; salidas eventos (cambio de estado oficial, nuevo pronóstico DMH, nuevo aviso DMH); ignora fallos/vencimiento/sin cambios; dedupe por hash/fecha; tests unitarios exhaustivos.
- `SnapshotRefreshWorker` (CoroutineWorker): fetch snapshot (reutilizar `OkHttpSnapshotRemote`/parser o repositorio), evalúa diff, guarda snapshot/caché y último estado notificado en DataStore, publica notificación; `PeriodicWorkRequest` 30–60 min con red, backoff; reprogramación al cambiar preferencias; sin trabajo si avisos apagados.
- `Notifier`: canales `rio_alertas` (HIGH) y `pronostico_avisos` (DEFAULT); `PendingIntent` a inicio/hub; textos con fuente/fecha; respeto de horario silencioso; pruebas WorkManager (`WorkManagerTestInitHelper`) y Compose de Ajustes (`AJUSTES → AVISOS`), toggles por tipo y ubicación.
- UI de transparencia: “Avisos locales; Android puede demorarlos si la app está cerrada o en ahorro de batería. Para alertas oficiales instalá SATSEN. Si hay riesgo de vida, llamá al 911.”.
- Prueba manual en dispositivo: cambiar snapshot de prueba (estado y pronóstico) y verificar notificación/ dedupe.

### Tarea 11 — Mapa offline de refugios y mejoras
- `ShelterMapCanvas`: mapa esquemático offline con bounding box de Asunción, puntos seleccionables, zoom/pan básico o lista sincronizada; sin tiles externos ni licencias; 200 %; `contentDescription` por punto. Evaluar accesibilidad de mapa (alternativa lista siempre presente).
- Parser automático del PDF de Pronóstico Hidrológico DMH (tabla por estación/semana) con fixtures, validación y revisión humana; archivo histórico de pronósticos.
- Monitor interno de noticias (MOPC/ESSAP/Asunción/Encarnación) fuera de la app para curaduría de eventos; no publicación automática.

## Fase 3 — exploratoria (v1.5+)
- Ingesta de datos oficiales de cuenca (INMET/SENAMHI/ANA/Yrato) si se confirma licencia/estabilidad; capa ciudadana Encarnación etiquetada; solicitud formal de datos abiertos a SEN/municipios; evaluar backend/FCM solo si el costo y la operación se justifican.

## Riesgos y decisiones abiertas
- **Ocupación de refugios:** no hay fuente pública; confirmar que el producto acepta mostrar “Sin dato oficial” y no cupos.
- **Pronóstico DMH:** definir cuál documento oficial es la fuente de verdad cuando difieren PDF semanal y difusión de Mesa Técnica; el archivo curado debe guardar el elegido con fecha/enlace.
- **Albergues en otras ciudades:** decidir si se muestran menciones de prensa (hoy propuesto: solo enlaces oficiales/COE y referencias oficiales, sin direcciones de prensa).
- **Tope de noticias:** mantener 8 o subir a 10 al sumar HOY.
- **Licencias/ToS:** Asunción/ESSAP/MOPC no tienen licencia explícita; mantener curaduría manual y atribución, no redistribución masiva; revisar antes de automatizar.
- **Notificaciones:** WorkManager no garantiza tiempo real; validar expectativa del autor antes de implementar Fase 2.
