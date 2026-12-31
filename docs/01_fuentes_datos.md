# Fuentes de datos — Modo Alerta

**Fecha de verificación en vivo:** 27/12/2026 (America/Asuncion)  
**Regla:** toda cifra visible en la app debe poder rastrearse a una fuente, una fecha/hora y una URL. Nivel/estado y tendencia se atribuyen por separado.

---

## 1. Resumen para la v1

| Dato | Fuente primaria | Respaldo | Notas |
|---|---|---|---|
| Nivel y estado oficial del río (4 ubicaciones) | **SIAGUAPY (MADES)** | DMH/SEN solo para nivel; estado queda `sin_dato` | SIAGUAPY no publica Encarnación ni Ciudad del Este ni tendencia |
| Nivel del río (6 ubicaciones) | SIAGUAPY (4) → **DMH convencional** (6) | SEN “Lluvias y ríos” (6) | DMH cubre las 6, incluidas Encarnación y Ciudad del Este |
| Tendencia diaria del río | **DMH convencional** (“Variación diaria”) | SEN “Desde ayer” | Nunca se deriva de SIAGUAPY |
| Clima actual y pronóstico de lluvia | **Open-Meteo** | — | Serie horaria; la app calcula próximas 3 h/24 h y máx/mín |
| Avisos oficiales | **Enlaces a DMH y SEN** | — | No se scrapean avisos no estructurados en v1 |
| Titulares de la crisis | **RSS: ABC Nacionales, La Nación, NPY, La Tribuna** | — | Extractivo, sin IA; 0–8 items |
| Contexto hidrológico regional | INA (Argentina) | — | Solo contexto; no se usa en v1 |
| Observación local EMAS | DMH EMAS JSON | — | Documentada, no implementada en v1 |

---

## 2. Matriz verificada de fuentes de río (27/12/2026)

### 2.1 SIAGUAPY (MADES) — nivel + estado oficial

- **URL:** https://siaguapy.mades.gov.py/alertas-hidrologicas
- **Qué se verificó en vivo:** dos tablas.
  - Cuenca del Tebicuary (`Estación | Fecha | Nivel | Caudal | Estado`): Villa Florida, Yuty — **no son ubicaciones v1**.
  - Río Paraguay (`Estación | Fecha | Nivel | Estado`): Bahía Negra, **Concepción**, **Villeta**, **Asunción**, Alberdi, **Pilar**.
- **Formato:** fecha `dd/mm/aa` (ej. `27/12/26`), nivel en metros con punto decimal (`9.17 mts`), estado textual (`Normal`, `Crítico`, `Desastre`, `Sin Inconvenientes`).
- **Cobertura de nuestras 6 ubicaciones:** **solo 4**: Asunción, Concepción, Villeta, Pilar. **No lista Encarnación ni Ciudad del Este** (son estaciones del Paraná).
- **Tendencia:** **no existe** columna de variación/tendencia. No debe fabricarse a partir de niveles.
- **Uso v1:** fuente primaria de **nivel + estado** para las 4 estaciones listadas. Si falta una de las 4, la compuerta de publicación falla (fail-closed).
- **Normalización de estado:** `Normal`/`Sin Inconvenientes` → `normal`; `Alerta` → `alerta`; `Crítico` → `critico`; `Desastre` → `desastre`; cualquier otro valor → `sin_dato` (no se infiere).
- **Riesgo:** HTML no estructurado; selectores congelados en fixtures reales; si cambia la maquetación, el parser falla y no se publica snapshot degradado.

### 2.2 DMH/DINAC — niveles de río (convencional)

- **URLs:**
  - https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php
  - https://www.meteorologia.gov.py/nivel-rio/indexautomatica.php (informativa; la v1 usa la convencional)
- **Qué se verificó en vivo (convencional):** 5 tablas por río (`LOCALIDAD | FECHA | NIVEL DEL DÍA | VARIACIÓN DIARIA | Mínimo Histórico - Fecha | Máximo Histórico - Fecha`).
  - Río Paraguay: incluye **Concepción**, **Villeta**, **Asunción**, **Pilar** (entre otras).
  - Río Paraná: incluye **Ciudad del Este** y **Encarnación** (entre otras).
  - Otras tablas: Pilcomayo, Tebicuary (valor con fecha vieja `28-02-2025`, no usar), Negro.
- **Formato:** fecha `dd-mm-yyyy`, nivel `9.17 m`, variación diaria `8 cm` / `-118 cm` (con signo, sin unidad explícita de período → se documenta como `period: "24h"`).
- **Cobertura:** **6/6 ubicaciones**. Da nivel y variación diaria.
- **Estado oficial de 4 niveles:** **no lo publica**. Por eso, cuando el nivel viene de DMH (Encarnación, Ciudad del Este o fallback), `status` es `sin_dato`.
- **Frescura observada:** el 27/12/2026, Encarnación y Ciudad del Este figuraban con fecha 26/12/2026 (un día de atraso) mientras el resto tenía 27/12/2026. Se acepta como dato del día anterior; la UI muestra la fecha de la fuente.
- **Uso v1:**
  - **fuente primaria de tendencia** para las 6 ubicaciones (`variación diaria`, `period = "24h"`);
  - **fuente primaria de nivel** para Encarnación y Ciudad del Este;
  - **respaldo de nivel** para las 4 estaciones SIAGUAPY si SIAGUAPY no está disponible (en ese caso el estado queda `sin_dato`).

### 2.3 SEN — Lluvias y ríos

- **URL:** https://sen.gov.py/lluvias-y-rios/
- **Qué se verificó en vivo:** una tabla diaria (`Estación | Nivel | Desde ayer | Tendencia`) agrupada por río; incluye las 6 ubicaciones. Ejemplos: Asunción `9,17` / `↑ +8 cm`; Concepción `9,62` / `↓ -7 cm`; Encarnación `10,28` / `· +2 cm`; Ciudad del Este `31,53` / `↓ -1,18 m`.
- **Formato:** coma decimal; variación en cm o m (`-1,18 m` → normalizar a `-118 cm`); sin fecha por fila (es el corte diario de la página).
- **Uso v1:** **respaldo** de nivel y tendencia si DMH falla. No aporta estado oficial de 4 niveles. `observed_at` = fecha del corte en America/Asuncion (fecha de generación/fetch) y se documenta que la fecha es del corte de SEN, no de una estación individual.
- **Riesgo:** HTML; corte diario.

### 2.4 DMH/DINAC — estaciones meteorológicas (EMAS)

- **URL:** https://www.meteorologia.gov.py/emas/data.json
- **Qué da:** JSON con ~97 estaciones y última observación (temperatura, humedad, precipitación, viento, etc.).
- **Límite:** solo última observación; estaciones atrasadas o inactivas; sin licencia explícita.
- **Uso v1:** **no se implementa**. Queda documentada como fuente opcional futura; la v1 usa Open-Meteo para clima.

### 2.5 Open-Meteo — clima y lluvia

- **URL base:** https://api.open-meteo.com/v1/forecast
- **Parámetros verificados (27/12/2026, ampliados en v1.2.0):** `latitude`, `longitude`, `current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,cloud_cover,wind_speed_10m`, `hourly=temperature_2m,precipitation,precipitation_probability`, `timezone=America/Asuncion`, `forecast_hours=25` (serie horaria desde la hora actual hasta +24 h). La respuesta trae `current.time` local sin offset y `utc_offset_seconds = -10800`.
- **Qué se guarda:** `modeled_at` (hora del modelo, NO “observado”), `valid_from`, `valid_until`, `temperature_c`, `apparent_temperature_c`, `relative_humidity_pct`, `cloud_cover_pct`, `precipitation_mm`, `weather_code`, `wind_speed_kmh`, `condition`, y `hourly[]` con `time`, `precipitation_mm`, `precipitation_probability_pct`, `temperature_c` (mínimo 12 horas futuras; ideal 25). Todos los campos nuevos son opcionales para snapshots viejos.
- **Cálculo en la app (no en el snapshot):**
  - `lluvia próximas 3 h` = suma de `precipitation_mm` de horas con `now <= time < now + 3 h`;
  - `lluvia próximas 24 h` = suma de horas con `now <= time < now + 24 h`;
  - `probabilidad de lluvia 3 h / 24 h` = **pico horario** (máximo) de `precipitation_probability_pct` en la ventana correspondiente; si falta algún valor de la ventana se muestra “Sin dato”;
  - `máx/mín` = máximo/mínimo de `temperature_c` en esas 24 h;
  - “Lloviendo ahora” = `precipitation_mm` actual > 0,05 mm; si no, “Sin precipitación ahora”;
  - si `now > valid_until` o faltan horas futuras suficientes → “Pronóstico vencido” / “Sin dato”, nunca mostrar una ventana vencida como “próximas 3 h”.
- **Mapeo WMO → `condition`:** `0–1` → `clear`; `2–3`, `45`, `48` → `cloudy`; `51–67`, `80–82` → `rain`; `95–99` → `storm`; resto → `unknown`. La app además traduce `weather_code` a una etiqueta detallada (`Despejado`, `Parcialmente nublado`, `Cubierto`, `Niebla`, `Llovizna`, `Lluvia débil`, `Lluvia`, `Lluvia fuerte`, `Chaparrones`, `Tormenta`, `Tormenta con granizo`, etc.).
- **Licencia:** datos **CC BY 4.0**; API gratuita para uso **no comercial**. La v1 es privada y gratuita. Si el proyecto se vuelve comercial, pasar a API paga o auto-hospedar Open-Meteo.
- **Nota:** es pronóstico, no observación; no usar para decisiones de seguridad.

### 2.6 INA / SMN (Argentina) — contexto

- **URL:** https://alerta.ina.gob.ar/pub/mapa
- **Uso:** contexto regional del Paraná/Pilcomayo; **no se usa en v1**.

### 2.7 Avisos oficiales DMH/SEN

- No hay una API JSON pública verificada de avisos meteorológicos.
- **Decisión v1:** no scrapear avisos no estructurados. La app muestra el estado oficial del río (SIAGUAPY, cuando existe) y **enlaces** a DMH y SEN para avisos vigentes. Si no hay dato: “Sin dato”.
- **No hacer:** presentar un aviso propio como si fuera oficial; inferir estado de 4 niveles donde la fuente no lo publica.

### 2.8 Titulares de la crisis (RSS, enfoque extractivo)

- **Feeds verificados en vivo (27/12/2026, HTTP 200):**

| Medio | URL | Items | Notas de formato |
|---|---|---|---|
| ABC Nacionales | `https://www.abc.com.py/arc/outboundfeeds/rss/nacionales/` | 100 | Respuesta ~1,6 MB; `description` puede venir vacío o con HTML; links `https://` |
| La Nación | `https://www.lanacion.com.py/arc/outboundfeeds/rss/?outputType=xml` | 100 | **Todos los links vienen `http://`** → se actualiza a `https://` solo si el host está en allowlist |
| NPY | `https://www.npy.com.py/index.rss` | 18 | `https://`; descripción con texto plano/HTML |
| La Tribuna | `https://www.latribuna.com.py/arc/outboundfeeds/rss/` | 14 | `https://`; incluye deportes (se filtra) |

- **Qué se toma:** `title`, `link`, `source`, `published_at` y `snippet` (máximo 200 caracteres, HTML eliminado y espacios colapsados). `id` = primeros 12 hex de SHA-1 de `source + "|" + url` normalizada.
- **Límites de seguridad del parser:**
  - HTTP con timeout (conexión 10 s, lectura 20 s), `User-Agent` identificable (`ModoAlerta/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)`), tamaño máximo de respuesta **3 MB** por feed;
  - XML con `defusedxml` (`forbid_dtd=True`, `forbid_entities=True`); XML inválido o con DTD/entidades se rechaza sin tumbar otros feeds;
  - URLs: solo `https`; si viene `http` y el host pertenece al allowlist del medio, se actualiza a `https`; se rechazan `javascript:`, `file:`, `data:`, userinfo (`user@host`) y hosts fuera del allowlist; longitud máxima 2048;
  - títulos: 1–200 caracteres tras limpiar HTML/controles; snippets: ≤200 caracteres tras limpiar HTML/controles; si el título queda vacío, se descarta el item.
- **Allowlist de hosts:** `www.abc.com.py`, `www.lanacion.com.py`, `www.npy.com.py`, `www.latribuna.com.py`.
- **Filtro temático (sin substring ingenuo):**
  - Normalizar texto: minúsculas, quitar tildes (NFKD), colapsar espacios y signos.
  - Coincidencia por **límite de palabra** (`\b`) sobre texto normalizado; frases con espacios flexibles. Así `SEN` **no** coincide con “senador” ni “presente”.
  - Palabras/frases de crisis (alta señal): `crecida`, `inundacion`, `inundaciones`, `anegamiento`, `anegamientos`, `evacuados`, `damnificados`, `albergue`, `albergues`, `desborde`, `desbordes`, `rio paraguay`, `rio parana`, `nivel del rio`, `lluvias intensas`, `temporal`, `tormenta`, `tormentas`, `emergencia hidrologica`, `el nino`, `la nina`, `sen`, `dmh`, `siaguapy`.
  - `sen`, `dmh`, `temporal`, `tormenta` solos puntúan poco: se exige al menos 1 coincidencia en título **o** al menos 2 palabras clave distintas entre título y snippet.
  - Excluir si el título/snippet o la ruta del link contiene términos/categorías de deportes, policial, boxeo, farándula o espectáculos (`futbol`, `deportes`, `boxeo`, `policial`, `policiales`, `homicidio`, `robo`, `asalto`, `farandula`, `espectaculos`; rutas `/deportes/`, `/policiales/`, `/farandula/`, `/espectaculos/`). “Política” no se excluye por categoría si la nota trata de crisis; se filtra por puntaje.
  - Puntaje = `2 × coincidencias en título + 1 × coincidencias en snippet + recencia` (≤24 h: +2; ≤72 h: +1). Se ordena por puntaje descendente y luego `published_at` descendente.
  - Ventana: solo notas publicadas en los últimos 7 días y no más de 1 h en el futuro (reloj del pipeline).
  - Dedupe: título normalizado idéntico o similitud Jaccard de tokens ≥ 0,75; se conserva el de mayor puntaje/más reciente.
  - Límites: máximo **2 por fuente**, máximo **8 en total**; puede haber **0 items** si no hay coincidencias.
  - Corpus de prueba: al menos 30 titulares reales etiquetados (positivos y negativos) en `scripts/tests/fixtures/corpus_titulares.json`, incluyendo “Senador…”, “presente”, “ruta”, “puerto”, boxeo y fútbol.
- **Sin IA:** no se genera resumen redactado; se muestran titulares y extractos. No hay API key ni riesgo de alucinación. No se incluye campo `summary`.
- **Atribución:** cada item muestra fuente, fecha y link al artículo original; no se copia la nota completa ni se almacenan imágenes. Si el proyecto deja de ser privado, revisar términos/robots de cada medio.
- **Actualización:** el pipeline de noticias corre junto con el snapshot (cron cada 15 min en Actions, sujeto a throttling de GitHub; mínimo diario si se ejecuta a mano). Si fallan los 4 feeds, la compuerta falla y **no se publica** un snapshot que borre los titulares anteriores; si falla 1–3 feeds, se usan los demás.

---

## 3. Ubicaciones iniciales (v1) y cobertura por fuente

Coordenadas obtenidas con Open-Meteo Geocoding API el 27/12/2026 (consulta por nombre y `countryCode=PY`).

| id | Nombre | Departamento | `river_name` | Estación de río | Latitud | Longitud | SIAGUAPY (nivel+estado) | DMH convencional (nivel+variación) | SEN (respaldo) |
|---|---|---|---|---|---:|---:|---|---|---|
| `asuncion` | Asunción | Capital | Río Paraguay | Asunción | -25.28646 | -57.64700 | Sí (tabla Río Paraguay) | Sí (Río Paraguay) | Sí |
| `concepcion` | Concepción | Concepción | Río Paraguay | Concepción | -23.39985 | -57.43236 | Sí (tabla Río Paraguay) | Sí (Río Paraguay) | Sí |
| `villeta` | Villeta | Central | Río Paraguay | Villeta | -25.50691 | -57.56633 | Sí (tabla Río Paraguay) | Sí (Río Paraguay) | Sí |
| `pilar` | Pilar | Ñeembucú | Río Paraguay | Pilar | -26.85874 | -58.30639 | Sí (tabla Río Paraguay) | Sí (Río Paraguay) | Sí |
| `encarnacion` | Encarnación | Itapúa | Río Paraná | Encarnación | -27.33176 | -55.86662 | **No** | Sí (Río Paraná) | Sí |
| `ciudad_del_este` | Ciudad del Este | Alto Paraná | Río Paraná | Ciudad del Este | -25.50360 | -54.65067 | **No** | Sí (Río Paraná) | Sí |

**Verificación de datos (27/12/2026):** Encarnación y Ciudad del Este tienen datos oficiales verdaderos y consistentes: DMH (tabla Río Paraná, corte 26-12-2026) y SEN publican los mismos valores (`10,28 m / +2 cm` y `31,53 m / -1,18 m`). Se mantienen ambas ubicaciones. La app rotula `Río Paraná`, muestra el chip **`SIN CLASIFICACIÓN DE ALERTA`** (no “Sin dato”: el nivel, la tendencia y los hitos existen y son oficiales; lo que SIAGUAPY no publica es la clasificación de alerta de 4 niveles, que no se infiere), indica `1 DÍA DE REZAGO` cuando la observación es anterior a la fecha del snapshot y muestra la nota “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”. Las alturas de distintas estaciones no son comparables entre sí por diferencias de datum.

**Coordenadas de clima:** las de la tabla, definidas en `scripts/locations.json`; no se geocodifica en tiempo de ejecución.

---

## 4. Precedencia, atribución y frescura

### 4.1 Nivel y estado (`river.level`)

1. **SIAGUAPY** si la estación está en su tabla, el nivel es parseable y la fecha es aceptable → `source="SIAGUAPY"`, `status` normalizado.
2. Si no, **DMH convencional** → `source="DMH"`, `status="sin_dato"` (nunca inferido).
3. Si no, **SEN** → `source="SEN"`, `status="sin_dato"`.
4. Si ninguno → `level = null`.

### 4.2 Tendencia (`river.trend`)

1. **DMH convencional** (`variación diaria`, `period="24h"`, `observed_at` = fecha de la fila).
2. Si no, **SEN** (`desde ayer`, normalizado a cm, `period="24h"`, `observed_at` = fecha del corte).
3. Si no → `trend = null` → la UI muestra “Sin dato”.

Nunca se calcula tendencia restando niveles de SIAGUAPY ni de dos snapshots.

### 4.3 Fechas y frescura

- Fechas diarias de río: `observed_at` en formato `YYYY-MM-DD` (America/Asuncion), tal como las publica la fuente.
- Fechas/horas de clima y snapshot: ISO-8601 con offset `-03:00`.
- **Río:** dato fresco si `observed_at` es hoy o ayer; aceptable hasta 2 días de antigüedad; la compuerta de publicación exige que las 4 estaciones SIAGUAPY y las 6 tendencias cumplan ≤2 días. La UI marca “dato de ayer”/“desactualizado” según corresponda y muestra siempre la fecha de la fuente.
- **Clima:** la app considera vencido el pronóstico si `now > weather.valid_until` o si no hay suficientes horas futuras; el snapshot global se marca desactualizado si `generated_at` tiene más de 3 h (cadencia horaria; tolera 3 corridas perdidas).
- **Noticias:** `news.generated_at`; la UI muestra antigüedad y “Sin noticias por ahora” si `items` está vacío. Snapshot desactualizado si `generated_at` > 3 h.

---

## 5. Políticas de datos y licencias

1. **Fuente y hora visibles por bloque**: nivel/estado, tendencia, clima y noticias muestran su propia fuente y fecha.
2. **Sin dato:** si una fuente falla o un campo es inválido, mostrar “Sin dato” y la fecha del último dato conocido si existe; nunca inventar, interpolar ni inferir estado.
3. **Actualización:** el pipeline genera `snapshot.json` cada 15 min en GitHub Actions (cron escalonado; puede retrasarse/omitirse, ver [`05_flujo_trabajo_github.md`](05_flujo_trabajo_github.md) §3.2) o manualmente; la app lo baja al abrir o al refrescar.
4. **Caché:** el último snapshot válido se guarda en el teléfono; si no hay red se muestra con aviso de origen/antigüedad. Un remoto inválido, futuro o más viejo que la caché no la reemplaza.
5. **Atribución:** Open-Meteo (CC BY 4.0), SIAGUAPY/MADES, DMH/DINAC, SEN, Armada/ANNP y los medios de cada noticia (con link).
6. **Licencias/términos:** Open-Meteo solo uso no comercial; DMH sin licencia explícita; medios solo titulares/extractos con link. Revisar antes de publicar en Play Store o monetizar.
7. **Noticias:** solo titulares/extractos con link; no almacenar ni mostrar el texto completo de los artículos; sin imágenes.
8. **Seguridad:** respuestas externas tratadas como no confiables (tamaño, esquema, host, HTML, XML); ver [`02_arquitectura_tecnica.md`](02_arquitectura_tecnica.md) §9.

---

## 6. Enlaces de verificación

- SIAGUAPY: https://siaguapy.mades.gov.py/alertas-hidrologicas
- SEN Lluvias y ríos: https://sen.gov.py/lluvias-y-rios/
- DMH niveles convencional: https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php
- DMH EMAS: https://www.meteorologia.gov.py/emas/data.json
- Open-Meteo docs: https://open-meteo.com/en/docs
- Open-Meteo licencia: https://open-meteo.com/en/license
- INA: https://alerta.ina.gob.ar/pub/mapa
- Feeds RSS: ver tabla en §2.8

> Verificación directa realizada el 27/12/2026. Las páginas y formatos pueden cambiar; el pipeline falla de forma visible (fail-closed) y conserva el último snapshot válido. Los selectores exactos quedan congelados en `scripts/tests/fixtures/` al implementar M2.

---

## 7. Fuentes del Centro de Crisis (v1.3.x, verificado 27–28/12/2026)

| Dato | Fuente | Formato / extracción | Frecuencia / vigencia | Notas |
|---|---|---|---|---|
| **Pronóstico oficial del río** | DMH · Mesa Técnica Hidrometeorológica (23/12/2026) · PDF “Informe Hidrometeorológico Conjunto” (21/12/2026, actualización semanal) | Curado en `scripts/data/forecast_dmh.json`; sin API | Documento fechado; `valido_hasta` 05/01/2027; `healthcheck.yml` avisa al vencer | Se muestra un solo documento oficial con fuente/fecha. El PDF del 21/12 trae otra tabla (Asunción 9,84–9,97 ±20 cm); no se mezclan cifras. |
| **Umbrales por estación** | SIAGUAPY `historico-datos/<id>/<slug>` (fuente ANNP/DMH-DINAC) | HTML parseado en `scripts/sources/siaguapy_thresholds.py` | Se consulta en cada snapshot | Asunción 4,5/5,5/8,0; Concepción 6,0/7,0/8,0; Villeta 5,5/7,5/8,0; Pilar 8,0/9,0/9,5 m. Encarnación/CdE no tienen. |
| **Teléfonos de emergencia** | Poder Judicial/MSPBS, CBVP, MSPBS, SEN, municipalidades | Lista estática curada `scripts/data/emergency_contacts.json` | Verificada 27/12/2026; revisar periódicamente | 911/132/141 gratuitos y verificados; 131 no se muestra (ambiguo). SEN institucional; Encarnación COE; Pilar WhatsApp; centrales municipales parciales. |
| **Refugios** | Municipalidad de Asunción · Portal Municipal de Emergencia `/api/refugios`; referencias Pilar/Encarnación/OPS; prensa para contexto | `scripts/curate_shelters.py` → `scripts/data/shelters.json` sin PII; el workflow lo ejecuta best-effort en cada snapshot (mín. 100 ítems, escritura atómica); no se ejecuta en runtime | Corte 31/12/2026; `valid_until` +48 h | 174 refugios, 3 con coordenadas; si la fuente falla se conserva el JSON anterior y la app lo oculta si venció. Ocupación/estado: sin dato oficial. |
| **Rutas y servicios** | MOPC Estado de las Rutas; ANDE; ESSAP; Asunción; Encarnación | Enlaces curados `scripts/data/crisis_links.json`; eventos manuales opcionales con vigencia | Sin feed confiable en tiempo real | MOPC: PDFs irregulares en Drive (último 24/12 al 27/12); ANDE bloqueado por Radware; ESSAP mapa ciudadano no oficial; Encarnación API ciudadana sin verificar. |
| **Alertas oficiales** | DMH `/avisos` (HTML dinámico), Boletín Especial, SEN Lluvias y ríos, SATSEN | Parser aislado `scripts/sources/dmh_aviso.py` (activo / sin aviso); enlaces fijos | Se consulta en cada snapshot; si falla no se publica aviso | SATSEN no tiene API pública (app/SMS); no se scrapea. |
| **Guía de acción** | MSPBS/DGVS (10/06/2026 y 20/10/2026), OPS/OMS, AFE | `scripts/data/guidance.json` (snapshot + respaldo) | Estática | Cortar luz solo sin tocar agua; hervir 5 min/clorar; botas y guantes; dengue; cables caídos. |
| **Lluvia en cuencas** | Open-Meteo `daily=precipitation_sum`, `past_days=31` en 6 puntos proxy (Cáceres, Corumbá, Porto Murtinho; Foz do Iguaçu, Guaíra, Porto Primavera) | `scripts/sources/basin_rain.py`; la app calcula 7/14/30 días (promedio de puntos) | Cada snapshot | Modelado, no observación oficial. Enlaces a DMH Publicaciones e Itaipú. Yrato/INMET/ANA/SENAMHI quedan para fase posterior. |
| **Medio HOY** | Portada `https://www.hoy.com.py/` + metadatos de nota | `scripts/sources/hoy_news.py` (máx. 6 candidatos); RSS y sitemap están congelados en 2023 | Cada snapshot | `robots.txt` permite `/`; allowlist `www.hoy.com.py`; se mantiene tope 8 titulares y 2 por fuente. |
