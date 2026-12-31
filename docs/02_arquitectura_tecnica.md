# Arquitectura técnica — Modo Alerta v1

**Fecha:** 27/12/2026  
**Estado:** decisión de arquitectura v1 corregida tras auditoría (M0); sin código todavía.

---

## 1. Enfoque elegido

**App Android nativa + snapshot JSON estático generado por un pipeline Python y publicado en GitHub Pages.**

```text
Fuentes públicas (SIAGUAPY, DMH, SEN, Open-Meteo, RSS)
        │
        ▼
scripts/build_snapshot.py  (Python 3.10+; local o GitHub Actions)
        │  valida compuerta fail-closed + escritura atómica
        ▼
snapshot.json  → GitHub Pages (https://miravosqueinteresante.github.io/modo-alerta/snapshot.json)
        │  HTTPS, sin secretos
        ▼
App Android (Kotlin + Jetpack Compose, HUD cyberpunk NERV-9)
  ├── caché local del último snapshot válido (archivo interno)
  ├── snapshot de respaldo en assets/fallback_snapshot.json
  └── UI: río + clima + titulares de la crisis + fuentes
```

**Por qué:** centraliza el parseo frágil de HTML/XML en Python, permite corregir fuentes sin publicar una nueva APK, no requiere servidor ni base de datos, y cuesta cero. La compuerta fail-closed y la publicación en Pages hacen que el snapshot sea operativo de verdad, no una promesa.

**Alternativas descartadas:**

- *App llamando directo a cada fuente:* parsear HTML desde Kotlin y actualizar la app ante cada cambio de fuente.
- *Backend propio 24/7:* más infraestructura y mantenimiento sin beneficio para 3–5 amigos.
- *Alertas push desde el inicio:* permisos, background y servidor; se deja para v2.

---

## 2. Stack y versiones fijadas

Verificadas contra documentación oficial y repositorios Maven el 27/12/2026. El detalle de la fuente de cada versión está en el spec §3.

| Capa | Tecnología / versión |
|---|---|
| Build Android | **AGP 9.5.3**, **Gradle 9.9.4** (mínimo AGP 9.5: 9.6.0), JDK 17+ (local: Temurin 21.0.13) |
| Kotlin | **2.5.0** vía plugin Compose Compiler `org.jetbrains.kotlin.plugin.compose` y `org.jetbrains.kotlin.plugin.serialization`; Kotlin integrado de AGP 9 (sin `org.jetbrains.kotlin.android`) |
| SDK | `compileSdk 37.1` (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), `targetSdk 37`, `minSdk 26`, build-tools 36.0.0 |
| UI | Jetpack Compose **BOM 2026.12.00** (UI 1.13.1, Material3 1.5.0), `activity-compose 1.13.1`, `lifecycle-viewmodel-compose` y `lifecycle-runtime-compose 2.11.1`, `core-ktx 1.20.0` |
| Estado | ViewModel + `StateFlow`; navegación por estado booleano + `BackHandler` |
| Red | OkHttp **5.5.1** (timeouts, HTTPS, `Cache-Control: no-cache`) |
| JSON | `kotlinx-serialization-json 1.13.0` |
| Preferencias | DataStore Preferences **1.3.0** (ubicación seleccionada) |
| Caché | Archivo `snapshot_cache.json` en almacenamiento interno; escritura atómica |
| Respaldo inicial | `assets/fallback_snapshot.json` (snapshot válido generado por el pipeline) |
| Tests Android | JUnit 4.13.2, `kotlinx-coroutines-test 1.11.0`, `mockwebserver3 5.5.1`, Robolectric 4.18.1 + Compose UI Test (BOM) |
| Pipeline | Python 3.10+ (local 3.10.7; CI 3.12), `requests 2.34.2`, `defusedxml 0.7.1`, `tzdata 2026.6`, `pytest 9.2.0`; HTML con `html.parser` de stdlib (`sources/html_tables.py`) |
| Hosting snapshot | GitHub Pages (Actions), URL fija en `BuildConfig.SNAPSHOT_URL` |
| Distribución | APK release firmado localmente; keystore fuera del repo; GitHub Releases |

**Entorno local detectado (27/12/2026):** Java 21.0.13, Python 3.10.7 (con `tzdata` instalado), `adb` 1.0.41 (37.0.1), `ANDROID_HOME` configurado con `platforms/android-36`, `platforms/android-37.1` y `build-tools/36.0.0`. Gradle no está en PATH: M1.1 agrega el wrapper 9.9.4 con `distributionSha256Sum` verificado.

**Fuentes oficiales consultadas:**
- AGP 9.5 compatibilidad (Gradle 9.6.0 mínimo, API máxima 37, JDK 17, build-tools 36.0.0): https://developer.android.com/build/releases/gradle-plugin
- API 37.1 requiere AGP ≥ 9.3.1; 37.2 requiere ≥ 9.4.0: https://developer.android.com/build/releases/about-agp
- Compose Compiler plugin Kotlin 2.5.0 / BOM 2026.12.00 / `compileSdk 37.1`: https://developer.android.com/develop/ui/compose/compiler
- Kotlin integrado en AGP 9 (no aplicar `org.jetbrains.kotlin.android`): https://developer.android.com/build/migrate-to-built-in-kotlin
- Edge-to-edge obligatorio desde targetSdk 35: https://developer.android.com/develop/ui/views/layout/edge-to-edge
- Pull-to-refresh Material3 (`PullToRefreshBox`): https://developer.android.com/reference/kotlin/androidx/compose/material3/pulltorefresh/package-summary

---

## 3. Estructura Android prevista

```text
app/src/main/java/com/modoalerta/app/
├── MainActivity.kt                 # enableEdgeToEdge(); wiring manual (sin Hilt)
├── data/
│   ├── SnapshotModels.kt           # data classes serializables, nullables con defaults
│   ├── SnapshotParser.kt           # Json + validación estructural + sanitización
│   ├── SnapshotRepository.kt       # remoto → caché → respaldo; reglas de frescura
│   ├── SnapshotStorage.kt          # interfaz + implementación archivo/assets
│   ├── SnapshotRemote.kt           # interfaz + OkHttpSnapshotRemote
│   └── SelectedLocationStore.kt    # interfaz Flow/suspend + DataStore
├── ui/
│   ├── HomeUiState.kt              # Loading / Content / Error
│   ├── HomeViewModel.kt            # load, refresh, selectLocation, toggleNews, toggleSources
│   ├── HomeScreen.kt               # pantalla principal + estados
│   ├── NewsScreen.kt               # lista "Titulares de la crisis" (0–8)
│   ├── Formatters.kt               # niveles, tendencia, fechas, edades, clima detallado, probabilidad de lluvia
│   ├── chart/                      # RiverChartModel.kt (evolución cronológica ayer→hoy, referencias históricas, escala)
│   ├── components/                 # HudComponents.kt (HudPanel, HudButton, StatusChip, HudBackground), RiverMilestoneChart.kt
│   └── theme/                      # Color.kt (NERV-9), Type.kt (Rajdhani/IBM Plex), Theme.kt
├── DataStatus.kt                   # chip LIVE/DESACTUALIZADO/CACHÉ/RESPALDO/SYNC
└── util/
    └── NewsUrl.kt                  # validación https + allowlist + Intent seguro
app/src/main/res/
  font/ (Rajdhani, IBM Plex Sans, IBM Plex Mono + OFL en docs/licenses/)
  drawable/ic_launcher_background.xml, ic_launcher_foreground.xml, ic_launcher_monochrome.xml
  mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml   # ícono adaptativo (minSdk 26)
  values/strings.xml, values/themes.xml
  xml/network_security_config.xml   # cleartext false
app/src/main/assets/fallback_snapshot.json
```

**Navegación:** un solo `Activity`. `HomeUiState.Content` incluye `showNews: Boolean` y `showSources: Boolean`. En `HomeScreen`, `BackHandler(enabled = showNews || showSources)` cierra primero el diálogo o vuelve de la lista de titulares. No se usa Navigation Compose en v1. “Ver más” solo aparece si `news.items.size > 3`; la lista muestra todos los items disponibles (0–8).

**Sin Hilt, sin Room, sin base de datos.** Un permiso: `INTERNET`. `android:usesCleartextTraffic="false"` y `network_security_config` sin cleartext. `AndroidManifest.xml` declara `android:icon="@mipmap/ic_launcher"` y `android:roundIcon="@mipmap/ic_launcher_round"`; el ícono adaptativo usa foreground/background/monochrome vectoriales derivados del concepto aprobado (ver `docs/03` §9 y `docs/superpowers/specs/2026-12-29-icono-app-design.md`).

---

## 4. Contrato de `snapshot.json` (schema_version = 1)

```json
{
  "schema_version": 1,
  "generated_at": "2026-12-27T17:30:00-03:00",
  "timezone": "America/Asuncion",
  "locations": [
    {
      "id": "asuncion",
      "name": "Asunción",
      "department": "Capital",
      "river_name": "Río Paraguay",
      "latitude": -25.28646,
      "longitude": -57.64700,
      "river": {
        "station": "Asunción",
        "level": {
          "value_m": 9.17,
          "status": "desastre",
          "observed_at": "2026-12-27",
          "source": "SIAGUAPY",
          "source_url": "https://siaguapy.mades.gov.py/alertas-hidrologicas"
        },
        "trend": {
          "change_cm": 8.0,
          "period": "24h",
          "observed_at": "2026-12-27",
          "source": "DMH",
          "source_url": "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"
        },
        "milestones": [
          {
            "kind": "min_historico",
            "value_m": -1.61,
            "observed_at": "2024-11-02",
            "source": "DMH"
          },
          {
            "kind": "ayer",
            "value_m": 9.09,
            "observed_at": "2026-12-26",
            "source": "DMH",
            "derived": true
          },
          {
            "kind": "actual",
            "value_m": 9.17,
            "observed_at": "2026-12-27",
            "source": "SIAGUAPY",
            "record": "max_equal"
          }
        ]
      },
      "weather": {
        "modeled_at": "2026-12-27T17:00:00-03:00",
        "valid_from": "2026-12-27T17:00:00-03:00",
        "valid_until": "2026-12-28T17:00:00-03:00",
        "temperature_c": 29.8,
        "apparent_temperature_c": 34.2,
        "relative_humidity_pct": 78.0,
        "cloud_cover_pct": 92.0,
        "precipitation_mm": 0.4,
        "weather_code": 63,
        "wind_speed_kmh": 12.5,
        "condition": "cloudy",
        "hourly": [
          {
            "time": "2026-12-27T17:00:00-03:00",
            "precipitation_mm": 0.0,
            "precipitation_probability_pct": 40.0,
            "temperature_c": 29.8
          }
        ],
        "source": "Open-Meteo",
        "source_url": "https://open-meteo.com/"
      }
    }
  ],
  "news": {
    "generated_at": "2026-12-27T17:30:00-03:00",
    "items": [
      {
        "id": "a1b2c3d4e5f6",
        "title": "Título de la noticia sobre la crecida",
        "source": "ABC Color",
        "url": "https://www.abc.com.py/...",
        "published_at": "2026-12-27T09:00:00-03:00",
        "snippet": "Extracto corto de la noticia (máximo 200 caracteres)."
      }
    ]
  }
}
```

**Reglas del contrato:**

- `schema_version` = 1. `generated_at`, `timezone` y `locations` son obligatorios. El parser ignora claves desconocidas (`ignoreUnknownKeys = true`, `isLenient = false`).
- **6 ubicaciones exactas**, en este orden: `asuncion`, `concepcion`, `villeta`, `pilar`, `encarnacion`, `ciudad_del_este`. Cada una con `name`, `department`, `latitude`, `longitude`; `river_name` opcional (`Río Paraguay` / `Río Paraná`) para no hardcodear la geografía en la app (si falta, la app usa un mapa de respaldo por `id`).
- `river`, `weather`, `news` y sus campos pueden faltar o ser `null`; los modelos Kotlin usan nullables con defaults. Nunca un `null` debe tirar el snapshot completo.
- `river.station`: string o null. `river.level`: `{ value_m, status, observed_at, source, source_url }` o null. `river.trend`: `{ change_cm, period, observed_at, source, source_url }` o null. **Nivel/estado y tendencia tienen fuente, fecha y URL propias.**
- `level.status` ∈ `{normal, alerta, critico, desastre, sin_dato}`. Si el nivel viene de DMH/SEN o la estación no está en SIAGUAPY → `sin_dato`. No se infiere.
- `level.value_m`: número finito, rango de sanidad `[-5, 45]`; fuera de rango → se descarta el bloque (`null`) y se registra error. `trend.change_cm`: finito en `[-500, 500]`; `period` = `"24h"`.
- `level.observed_at` y `trend.observed_at`: fecha `YYYY-MM-DD` (America/Asuncion), la de la fuente. `source` ∈ `{SIAGUAPY, DMH, SEN}`; `source_url` HTTPS de la fuente.
- `weather`: `modeled_at`, `valid_from`, `valid_until` ISO-8601 con offset; `temperature_c` finito en `[-10, 50]`; `condition` ∈ `{clear, cloudy, rain, storm, unknown}`; `hourly` con 1–25 entradas `{time, precipitation_mm, temperature_c}` (precipitación finita `[0, 500]`, temperatura `[-10, 50]`); `source="Open-Meteo"`, `source_url`. **Campos opcionales v1.2 (compatibles con snapshots viejos):** `apparent_temperature_c` (`[-10, 50]`), `relative_humidity_pct` (`[0, 100]`), `cloud_cover_pct` (`[0, 100]`), `precipitation_mm` (`[0, 500]`), `weather_code` (entero `0..99`), `wind_speed_kmh` (`[0, 300]`) y en cada hora `precipitation_probability_pct` (`[0, 100]`). La app calcula lluvia 3 h/24 h, probabilidad 3 h/24 h (pico horario de la ventana), máx/mín, condición detallada y estado “lloviendo ahora”; no se guardan totales estáticos.
- `news`: `generated_at` ISO-8601; `items` 0–8. Cada item: `id` (12 hex), `title` (1–200, limpio), `source` (nombre del medio), `url` HTTPS con host en allowlist (≤2048), `published_at` ISO-8601, `snippet` opcional ≤200 limpio. Sin campo `summary`.
- `river.milestones` es **opcional** (compatible con snapshots viejos): lista de 1–6 hitos `{kind, value_m, observed_at, source}` con `kind` ∈ `{min_historico, ayer, actual, max_historico}`, `derived: true` solo en `ayer` y `record` ∈ `{max_equal, new_max}` solo en `actual` cuando iguala/supera el máximo histórico (en ese caso se omite `max_historico`). `ayer` solo se genera si `level.observed_at == trend.observed_at`. La app no deriva `ayer` si el campo falta: dibuja el punto actual o `SIN HITOS HISTÓRICOS`.
- `river.thresholds` es **opcional** (v1.3): `{alerta_m, critico_m, desastre_m, source:"SIAGUAPY", source_url}` solo en estaciones SIAGUAPY, con `alerta < critico < desastre`. Se parsea de las páginas oficiales de SIAGUAPY; si falla una estación, se omite.
- `crisis` es **opcional** (v1.3, aditivo; `schema_version` sigue en 1): `forecast` (DMH curado con `emitido_en`, `valido_hasta`, `fuente_url`, `estaciones[]`), `emergency_contacts` (911/132/141 obligatorios verificados/gratuitos), `shelters` (metadatos, `national_context`, `asuncion.items[]` sin PII y con `ocupacion_actual`/`estado_operativo` obligatoriamente null, `references[]`), `roads_services` (links oficiales + `events[]` con `vigencia_hasta`), `official_alerts` (`links` + `dmh_aviso` opcional), `guidance` (antes/durante/después), `basin_rain` (Open-Meteo modelado, 2–4 cuencas, 2–4 puntos, 30–31 días diarios, `official_links`). La compuerta valida la sección si está presente; el parser la sanitiza y descarta ítems inválidos.
- No existe `alerts[]` en el schema v1: los avisos oficiales son enlaces a DMH/SEN y, en v1.3, el `crisis.official_alerts.dmh_aviso` opcional.
- `generated_at` se genera con zona `America/Asuncion` usando `zoneinfo` + `tzdata`.

**Validación en la app (`SnapshotParser`):**

- Estructural (lanza `SnapshotParseException` → se rechaza el candidato): JSON inválido, `schema_version != 1`, `generated_at` no parseable, o faltan IDs esperados / `locations` vacío.
- Calidad mínima de snapshot remoto (en `SnapshotRepository`): contiene los 6 IDs; al menos 4 ubicaciones con `river.level` no nulo y al menos 4 con `weather` no nulo; `generated_at` no es más de 10 minutos futuro; si hay caché válida, `generated_at` remoto ≥ `generated_at` de la caché. Si no cumple, se rechaza el remoto y **no** se reemplaza la caché.
- Sanitización (no lanza): enums inválidos → `status="sin_dato"` / `condition="unknown"`; números no finitos o fuera de rango → `null`; fechas inválidas → `null`; items de noticias con URL inválida o título vacío se descartan; `snippet` se limpia y recorta a 200. Un valor corrupto nunca crashea.

---

## 5. Flujo de datos en la app

1. Al abrir: leer caché local; si es válida, mostrarla inmediatamente; si no, leer `assets/fallback_snapshot.json`.
2. En paralelo, pedir `snapshot.json` remoto: `BuildConfig.SNAPSHOT_URL` + `?v=<clockMillis>` (cache-busting), header `Cache-Control: no-cache`, HTTPS obligatorio, timeout de conexión/lectura 10 s, call timeout 15 s, máximo 2 MB, sin redirecciones a `http`. Si la URL remota no es HTTPS o el cuerpo excede 2 MB → error.
3. Si responde y pasa validación estructural + calidad + frescura + “no más viejo que la caché”: actualizar UI con origen `REMOTE` y guardar caché con escritura atómica (archivo temporal en `filesDir` + `renameTo`).
4. Si falla y hay caché válida: mostrar caché con banda “Datos guardados · hace X” (y “No se pudo actualizar” si hubo error de red).
5. Si falla y no hay caché: usar `assets/fallback_snapshot.json` con banda “Datos de respaldo”.
6. Pull-to-refresh (`PullToRefreshBox`) y botón de refresco repiten el paso 2 manteniendo el contenido visible (`isRefreshing = true`).
7. Cada tarjeta muestra fuente y fecha propias. Si un campo es null: “Sin dato”.

**Origen y antigüedad en UI:**

- `REMOTE` con `generated_at` ≤ 3 h: “Actualizado hace X”.
- `REMOTE` con `generated_at` > 3 h: “Datos desactualizados · hace X” (aviso suave, no bloquea).
- `CACHE`: “Datos guardados · hace X”.
- `BUNDLED`: “Datos de respaldo · generado el DD/MM/AAAA”.
- La tarjeta de río muestra por separado “Nivel/estado: SIAGUAPY · 27/12” y “Tendencia: DMH · 27/12”; la de clima muestra `modeled_at` y, si `now > valid_until`, “Pronóstico vencido” con lluvia/máx/mín en “Sin dato”.

---

## 6. Pipeline Python y compuerta fail-closed

```text
scripts/
├── requirements.txt          # versiones exactas
├── locations.json            # 6 ubicaciones: id, name, department, lat, lon, station, siaguapy_station
├── news_sources.json         # feeds, allowlist, keywords, excluidas
├── build_snapshot.py         # CLI: fetch → merge → valida → escribe atómico
├── snapshot_gate.py          # validación de contrato, cobertura y frescura
├── build_news.py             # RSS → filtro/ranking → news{}
├── sources/
│   ├── __init__.py
│   ├── html_tables.py        # extracción de tablas HTML con stdlib HTMLParser
│   ├── siaguapy.py           # nivel + estado (4 estaciones)
│   ├── dmh.py                # nivel + variación diaria + fechas (6)
│   ├── sen_rios.py           # respaldo nivel + desde ayer (6)
│   ├── open_meteo.py         # clima actual + serie horaria
│   ├── river_merge.py        # precedencia nivel/estado vs tendencia
│   └── news_rss.py           # parseo seguro + filtro/dedupe/ranking
└── tests/
    ├── fixtures/             # respuestas reales congeladas + README con fecha/hora
    └── test_*.py
```

**Ejecución CLI:**

```bash
python scripts/build_snapshot.py --out build/snapshot.json
python scripts/build_snapshot.py --out build/snapshot.json --fallback-out app/src/main/assets/fallback_snapshot.json
```

- `--out` es obligatorio. Sin `--fallback-out`, el pipeline **nunca** toca `app/src/main/assets/fallback_snapshot.json`.
- Salida 0 solo si la compuerta pasa; si falla, escribe diagnóstico a stderr, sale con código 1 y **no modifica** `--out` ni `--fallback-out`.
- Sin credenciales ni IA. `User-Agent` identificable. HTTP con timeouts y **reintentos** (`scripts/sources/http.py`: 3 intentos, backoff exponencial 0.5 s/1 s para conexión, timeout, 429 y 5xx); tamaños máximos: HTML/XML 3 MB, JSON 512 KB; respuestas externas tratadas como no confiables.

**Compuerta fail-closed (`snapshot_gate.py`) — debe pasar todo antes de escribir:**

1. Contrato: `schema_version == 1`, `generated_at` ISO-8601 con offset, `timezone == "America/Asuncion"`, 6 IDs exactos en orden, tipos/rangos/enums válidos, URLs HTTPS, sin `NaN`/`Infinity`.
2. Cobertura de río:
   - las 4 estaciones SIAGUAPY (`asuncion`, `concepcion`, `villeta`, `pilar`) tienen `river.level` con `source == "SIAGUAPY"` y `status` en `{normal, alerta, critico, desastre}`;
   - las 6 ubicaciones tienen `river.level` (cualquier fuente) y `river.trend` (DMH o SEN), con `change_cm` finito;
   - `observed_at` de nivel y tendencia ≤ 2 días de antigüedad respecto de `generated_at` (America/Asuncion) y no más de 1 día en el futuro.
3. Cobertura de clima: las 6 ubicaciones tienen `weather` con `hourly` de al menos 12 entradas futuras respecto de `generated_at`, `valid_until > generated_at`, `modeled_at` no futuro (> 10 min) y `condition` válido.
4. Noticias: `news` presente con `generated_at`; `items` 0–8 válidos. Si el proveedor de noticias no pudo leer **ningún** feed (4/4 fallaron), lanza error → compuerta falla. Leer 1–3 feeds es suficiente; 0 items es válido si los feeds respondieron pero no hubo coincidencias.
5. `generated_at` = ahora en America/Asuncion (±5 min).

**Escritura atómica:** serializar a `*.tmp` en el mismo directorio, `flush` + `os.fsync`, `os.replace(tmp, final)`. Si la compuerta falla no se crea/renombra nada; el último snapshot publicado y el fallback embebido quedan intactos.

**Fallo parcial de fuentes:** si falla un feed RSS (1–3 de 4), se usan los demás. Si falla cualquier requisito de río/clima de la compuerta, se aborta la publicación completa (no se publica snapshot degradado); la app sigue mostrando el último snapshot válido o la caché. Las secciones curadas (`shelters`) pueden viajar **vencidas** en un snapshot sano: la app las oculta fail-closed y muestran su aviso; no bloquean río/clima/noticias (ADR-014).

**Selección de noticias:** ver reglas completas en [`01_fuentes_datos.md`](01_fuentes_datos.md) §2.8.

---

## 7. Publicación y programación (concreto)

- **Repo:** público `miravosqueinteresante/modo-alerta`. **Pages** configurado con origen “GitHub Actions”.
- **URL del snapshot:** `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`
- **Workflow `.github/workflows/snapshot.yml`:**
  - Disparadores: `schedule: - cron: '7,22,37,52 * * * *'` (cada 15 min, desfasado del inicio de hora UTC) y `workflow_dispatch`; GitHub puede retrasar u omitir ejecuciones programadas, por lo que se admite un disparador externo opcional con token fuera del repo (ver [`05_flujo_trabajo_github.md`](05_flujo_trabajo_github.md) §3.2).
  - Permisos: `contents: read`, `pages: write`, `id-token: write`.
  - Concurrencia: `group: pages`, `cancel-in-progress: false`.
  - Job `build`: checkout; Python 3.12; `pip install -r scripts/requirements.txt`; `pytest scripts/tests -q`; `python scripts/curate_shelters.py --out scripts/data/shelters.json` (**best-effort**, `continue-on-error: true`; valida mínimo 100 ítems y escribe atómico); `python scripts/build_snapshot.py --out build/pages/snapshot.json`; subir artefacto de Pages (`actions/upload-pages-artifact`, path `build/pages`, nombre `github-pages`) y artefacto de rollback `snapshot-${{ github.run_id }}` (retención 30 días).
  - Job `deploy`: `environment: github-pages`; `actions/deploy-pages`.
  - Job `verify`: descarga el artefacto `snapshot-${{ github.run_id }}`, hace `GET` a la URL pública con `?v=${{ github.run_id }}` (reintentos hasta 2 min) y valida con `snapshot_gate.py` que el `generated_at` publicado coincide con el artefacto. Si falla, el workflow queda rojo.
  - Jobs `alert` / `resolve` (`issues: write`): si la corrida falla, abren o actualizan un issue `Pipeline snapshot Modo Alerta: corrida fallida`; si se recupera, lo cierran con el run exitoso.
- **Healthcheck `.github/workflows/healthcheck.yml`:** cron cada 30 min (`11,41 * * * *`) y `workflow_dispatch`; ejecuta `scripts/check_published_health.py` sobre el snapshot publicado (edad ≤60 min; pronóstico DMH no vencido) y abre/cierra un issue propio si falla/recupera.
- **Rollback `.github/workflows/rollback.yml`:** `workflow_dispatch` con input `run_id` de una corrida exitosa anterior; descarga su artefacto `snapshot-<run_id>`, revalida, lo publica en Pages y verifica. Documentado en [`05_flujo_trabajo_github.md`](05_flujo_trabajo_github.md).
- **Cache-busting:** la app agrega `?v=<clockMillis>`; `verify` usa `?v=<run_id>`. GitHub Pages cachea por ~10 min; el query parameter evita leer una copia vieja al refrescar.
- **Local/manual:** `python scripts/build_snapshot.py --out build/snapshot.json` para pruebas; para actualizar el fallback embebido, correr con `--fallback-out app/src/main/assets/fallback_snapshot.json` y abrir PR (solo con compuerta verde).
- **CI `.github/workflows/ci.yml`:** en `pull_request` y `push` a `main`: pytest, `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, verificación de enlaces de documentación. Sin secretos.

---

## 8. UI y estados

- **Pantalla principal** (`HomeScreen`): header HUD con título, botón `FUENTES` y chip de estado de datos; selector de ubicación en tabs/nodos; panel héroe `SYS//RÍO` con nombre de río por ubicación, estación, chip de estado (`SIN CLASIFICACIÓN DE ALERTA` cuando no hay cobertura SIAGUAPY; nota “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”), nivel, tendencia, atribuciones con rezago (`N DÍA(S) DE REZAGO`) y **gráfica de evolución 24 h** (`RiverMilestoneChart`: línea cronológica AYER → HOY con hoy a la derecha, escala auto-escalada y tarjetas `MÍN HISTÓRICO` / `MÁX HISTÓRICO` o `HOY = MÁX HISTÓRICO`; sin riel); panel `CLIMA//OPEN-METEO` orientado a lluvia (condición WMO detallada, llovizna/lluvia ahora, humedad, nubosidad, `PROB. LLUVIA 3H`/`24H`, mm 3 h/24 h, máx/mín, sensación, viento); panel `CRISIS//FEED` (hasta 3 titulares, `ABRIR FEED` con >3); banda de frescura con `ACTUALIZAR`; pie con fuentes y aviso “NO ES ALERTA OFICIAL”. Sin escena pixel ni mascota. A `fontScale > 1,3` las métricas del clima se apilan, la leyenda y las tarjetas de la gráfica se apilan en columna y el eje reserva más ancho.
- **Franja de emergencia fija (v1.3):** `EmergencyStrip` con `911`, `132` y `141` visible sin desplazarse en inicio, titulares y centro de crisis; `ACTION_DIAL` sin permiso `CALL_PHONE`; a `fontScale > 1,4` usa roles abreviados.
- **Centro de crisis (v1.3, rediseño v1.3.1):** `CrisisHubScreen` (estado `showCrisis`, `BackHandler`) con pestañas `ALBERGUES / QUÉ HACER / RUTAS / ALERTAS / LLUVIA / TELÉFONOS` (`FlowRow` y, a >140 %, scroll horizontal), pronóstico DMH compacto al inicio del scroll compartido, búsqueda de refugios insensible a acentos con `BringIntoViewRequester` (el `Scaffold` ya aplica `safeDrawing`, incluido IME; no se suma `imePadding()`), guía plegable, teléfonos compactos, alertas DMH + enlaces, albergues offline con vencimiento fail-closed y referencias por ciudad, enlaces de rutas/servicios y `BasinRainPanel` (7/14/30 días). `OfficialForecastPanel`, `ThresholdsBlock` (fichas compactas) y `EmergencyStrip` viven en inicio. `Dialer`/`ExternalLinks` validan destinos; `NewsUrl` incluye `www.hoy.com.py`.
- **Vista “Titulares de la crisis”** (`NewsScreen`): lista simple de 0–8 noticias con título (máx. 2 líneas), fuente y tiempo; tap abre el link externo; sin imágenes ni scroll infinito; estado vacío `SIN TITULARES`.
- **UI de crisis (v1.3.1; acceso actualizado 29/12/2026):** el acceso en inicio es una fila compacta `ALERTA Y CENTRO DE CRISIS · Alertas · albergues · guía · rutas · ABRIR` (`Abrir alerta y centro de crisis`) con resumen de `crisis.official_alerts` (aviso DMH vigente con punto amarillo, sin aviso con hora de consulta o sin datos) que abre el hub directamente en la pestaña **`ALERTAS`**; la franja 911/132/141 permanece fija fuera del scroll en inicio, titulares y hub; el hub conserva solo título/pestañas fijos y el pronóstico se desplaza con la pestaña activa.
- **Diálogo “Fuentes”:** atribuciones, enlaces a DMH/SEN y aviso legal.
- **Estados:** cargando (`INICIALIZANDO SNAPSHOT…`), contenido, refrescando (chip `SYNC…`), datos guardados, datos de respaldo, datos desactualizados, error total sin caché (`SIN ENLACE` + `REINTENTAR`), sin dato parcial, sin titulares, pronóstico vencido.
- **Pull-to-refresh obligatorio** con `PullToRefreshBox` de Material3 (más botón de refresco accesible de 48 dp).
- **Edge-to-edge:** `enableEdgeToEdge()` en `MainActivity.onCreate` antes de `setContent`; `Scaffold` con `contentWindowInsets` / `WindowInsets.safeDrawing` para que chips, tarjetas y pie no queden bajo barras del sistema ni gestos. Probar en dispositivo real.
- **Permisos:** solo `INTERNET`. Sin ubicación GPS, cámara, notificaciones ni cuentas.

---

## 9. Privacidad y seguridad

- Sin datos personales, cuentas, analytics ni publicidad. `allowBackup=false` para no respaldar caché innecesaria.
- Solo HTTPS; `usesCleartextTraffic=false` + `network_security_config` sin cleartext; la URL del snapshot debe ser `https://`; se rechazan cuerpos > 2 MB.
- Datos externos no confiables: tamaño máximo, timeouts, enums/rangos/fechas, XML con `defusedxml` (DTD/entidades prohibidas), limpieza de HTML/controles en títulos/snippets, allowlist de hosts y `https` obligatorio para noticias.
- Apertura de links: validar en la app (`NewsUrl.isSafe`) esquema `https` y host en allowlist; `Intent.ACTION_VIEW` dentro de `try/catch` (`ActivityNotFoundException` u otra excepción → mensaje “No se pudo abrir el enlace”).
- Sin claves ni secretos en la app ni en el repo; keystore release fuera del repo (`docs/06_release_y_distribucion.md`).
- La app no afirma ser alerta oficial; aviso visible y enlaces a DMH/SEN.
- Revisión de dependencias antes del release: `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` y `pip-audit -r scripts/requirements.txt` (herramienta local, no dependencia del proyecto).

---

## 10. Pruebas y calidad

- **Kotlin unitarias (JUnit4):** parser (válido, parcial, inválido, enums/rangos/URLs maliciosas, `schema_version`, `river_name`, campos nuevos de clima y su ausencia), repositorio (remoto OK, remoto inválido, remoto viejo, remoto futuro, fallo de red, caché inválida → respaldo, escritura atómica), `HomeViewModel` (carga inicial, selección persistida, refresco, error, showNews), formatters (nivel, tendencia, estado, fechas, lluvia 3 h/24 h, probabilidad 3 h/24 h, condición WMO detallada, llovizna/lluvia actual, viento, pronóstico vencido), contraste de paleta NERV-9, modelo de gráfica (evolución cronológica ayer→hoy, Concepción/Asunción/Pilar, escala mínima y referencias históricas), gráfica de evolución y tarjetas, chip de estado de datos, seguridad de URL.
- **Red Android:** `OkHttpSnapshotRemoteTest` con `MockWebServer` (200 válido, 404/500, body > 2 MB, URL http rechazada, timeout, cache-busting).
- **UI Compose (Robolectric):** contenido con datos, clima nuevo y clima legacy (`Sin dato`), Encarnación/CdE (`RÍO PARANÁ`, `SIN CLASIFICACIÓN DE ALERTA`, nota DMH/SEN y rezago), Concepción (evolución ayer→hoy + referencias históricas), `news.items` vacío → `SIN TITULARES`, estado offline/caché, botón `ABRIR FEED` solo con >3 items, estado de error.
- **Python (pytest):** fixtures de SIAGUAPY, DMH, SEN, Open-Meteo y RSS; precedencia y atribución separada; `river_name`; campos nuevos de clima y validación de rangos; compuerta fail-closed (cobertura, frescura, fallos) compatible con snapshots viejos; escritura atómica/no sobrescritura; parser RSS seguro (DTD, entidades, URLs, HTML); filtro con corpus real de ≥30 titulares; 0–8 items; dedupe y límite por fuente.
- **Manual en dispositivo real:** instalación limpia, actualización sobre versión anterior, modo avión (caché y respaldo), refresco, 6 ubicaciones (Encarnación/CdE con `RÍO PARANÁ`, `SIN CLASIFICACIÓN DE ALERTA` y rezago), gráfica de Concepción, clima con lluvia/probabilidad/humedad, enlaces, TalkBack, fuente al 200 %, contraste, edge-to-edge. Checklist en `docs/07_validacion_v1.md` y `docs/06_release_y_distribucion.md`.

---

## 11. Futuro (no v1)

- Notificaciones locales cuando el río cruza un umbral elegido (v1.4).
- Historial y gráficos; mapa de estaciones; mapa esquemático offline de refugios.
- Widget de pantalla de inicio.
- Más ubicaciones y fuentes (INTA, INA, EMAS, etc.).
- Play Store; guaraní.

---

## 12. Cliente web/PWA (web v1.0.0)

- **Ubicación:** `web/` (Vite 7 + TypeScript + Preact + `vite-plugin-pwa`/Workbox, Node 24 LTS). La app se sirve en la raíz de Pages `https://miravosqueinteresante.github.io/modo-alerta/` (`base: '/modo-alerta/'`); el snapshot sigue en la misma URL de siempre.
- **Datos y sanitización:** `web/src/data/parser.ts` y `formatters.ts` son espejo de `SnapshotParser.kt`/`Formatters.kt` (mismos rangos, enums, fechas America/Asuncion, umbrales ordenados, refugios sin PII/ocupación nula, URLs HTTPS y allowlist de noticias). `fallback.ts` importa el mismo `app/src/main/assets/fallback_snapshot.json`. El repositorio web pide `snapshot.json?v=<now>` same-origin con `cache: 'no-store'`, timeout 10 s, máximo 2 MB, valida estructura/calidad/futuro >10 min y comparación de frescura contra la caché (no contra el respaldo embebido, igual que Android); guarda el último snapshot válido en `localStorage` (clave `modo-alerta.snapshot.v1`) con tolerancia a cuota/almacenamiento bloqueado.
- **Offline/PWA:** manifest (`name: Modo Alerta`, `start_url/scope: /modo-alerta/`, display standalone, iconos 192/512/maskable) y service worker Workbox (`autoUpdate`, `skipWaiting`/`clientsClaim`) que precachea solo el app shell; `snapshot.json` queda fuera del precache y de la navegación fallback (`navigateFallbackDenylist`), se gestiona en la app. Primera visita requiere red; luego funciona con caché o respaldo. Iconos propios (ola + marcador de nivel): SVG maestro en `web/public/icons/icon.svg`/`favicon.svg`, PNG 192/512/maskable-512/apple-touch-180 generados con `web/scripts/generate_icons.py` (stdlib); `web/index.html` incluye `apple-touch-icon`.
- **Seguridad:** CSP en `<meta>` solo en build de producción (`default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; object-src 'none'; base-uri 'self'; form-action 'none'`). No se incluye `frame-ancestors` porque los navegadores lo ignoran en meta y Pages no permite cabeceras propias. Render solo con nodos Preact; `SafeLink` valida `https:` y allowlist de noticias; teléfonos/WhatsApp con regex y `tel:`/`wa.me`; sin cookies, analytics, CDN ni API de GitHub en runtime; fuentes TTF self-hosted en `web/public/fonts/`.
- **Botón APK:** `APK_URL = https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk`; `RELEASES_URL = .../releases/latest` para notas/SHA-256. **No se publica un GitHub Release para la web** (el último Release sigue siendo Android, actualmente `v1.3.3`) para no romper `releases/latest/download/app-release.apk`.
- **Publicación (artefacto unificado con snapshot independiente):** `web/dist/` se versiona en `main`; CI (`job web` en `ci.yml`) corre `npm ci`, Vitest, build, verifica `git diff --exit-code -- web/dist`, instala Playwright Chromium/WebKit/Firefox y corre E2E. `snapshot.yml` no ejecuta Node/npm: copia `web/dist/` a `build/pages/` junto al `snapshot.json` fresco, sube Pages y el artefacto de rollback (solo snapshot), despliega y verifica snapshot + `verify_web_deployed.py` (HTML con `#app`, CSP, script module, manifest, `manifest.webmanifest` con nombre/start_url/3 iconos, `sw.js`). Se dispara por cron, `workflow_dispatch` y `push` en `main` con cambios en `web/dist/**`. `rollback.yml` arma `build/rollback/pages` con `web/dist` actual + snapshot antiguo, publica y verifica ambos; el rollback web es git revert de `web/` + `web/dist/`.
- **UI:** misma identidad NERV-9 y textos que Android; botón de inicio `ALERTA Y CENTRO DE CRISIS` con resumen de `officialAlerts`, `aria-describedby` y apertura directa en la pestaña `ALERTAS` (`initialTab="alerts"`); centro de crisis con pestañas en grilla (scroll horizontal a texto grande), búsqueda de refugios sin acentos, guía plegable, teléfonos; el contenido se centra a 860 px y en escritorio (≥1000 px) el inicio usa dos columnas (río/pronóstico/gráfica a la izquierda; clima/cuencas/titulares a la derecha) manteniendo el orden DOM. `useLargeText` (>20 px de raíz) abrevia roles de emergencia y apila métricas/umbrales. Navegación por estado con `history.pushState`/`popstate` + `Escape` (back del navegador cierra hub/feed/fuentes); al cambiar de pestaña no se desplaza la página (las pestañas quedan visibles bajo la franja fija).
- **Pruebas:** Vitest + Testing Library (84 tests) y Playwright E2E (12 passed, 1 skipped offline WebKit; Chromium + WebKit + smoke Firefox, incluido 360×740 al 200 %, 320×640 y dos columnas en escritorio); Python `verify_web_deployed.py` y tests de invariantes de workflows; ver `docs/07_validacion_v1.md` §14 y §17.
