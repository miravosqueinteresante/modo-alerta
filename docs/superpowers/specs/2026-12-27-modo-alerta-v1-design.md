# Modo Alerta — Spec v1 (consulta rápida)

**Fecha:** 27/12/2026  
**Estado:** spec corregido tras auditoría (M0); pendiente de aprobación humana para iniciar implementación.  
**Nombre:** Modo Alerta — *“No es una alarma. Es tu modo de estar atento.”*  
**Repo:** `https://github.com/miravosqueinteresante/modo-alerta` · **Paquete:** `com.modoalerta.app`  
**Snapshot:** `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`  
**Documentos relacionados:** [`00_contexto`](../../00_contexto_y_decision.md), [`01_fuentes`](../../01_fuentes_datos.md), [`02_arquitectura`](../../02_arquitectura_tecnica.md), [`03_identidad`](../../03_identidad_visual_cyberpunk.md), [`05_github`](../../05_flujo_trabajo_github.md), [`06_release`](../../06_release_y_distribucion.md), [`07_validacion`](../../07_validacion_v1.md), [`decisions/`](../../decisions/README.md).

---

## 1. Objective

**Problema:** durante la emergencia por El Niño 2026-27, una persona que vive cerca del río necesita saber rápido cuál es el nivel del río, en qué estado oficial está, si sube o baja, si va a llover y qué titulares hay de la crisis. La información existe en SIAGUAPY, DMH, SEN, Open-Meteo y medios locales, pero está dispersa y no hay una app local simple, linda y de consulta rápida que la reúna con fuentes claras.

**Propósito:** construir un MVP privado para el autor y 3–5 amigos cercanos que valide si un tablero Android con HUD cyberpunk NERV-9 (rediseño v1.1.0; identidad original 16 bits reemplazada) y datos oficiales/abiertos de río, clima y titulares es útil en el día a día.

**Usuario:** persona en zona ribereña (o que sigue la crecida) que quiere una respuesta clara en menos de 10 segundos.

**Éxito del producto:** el usuario entiende nivel, estado (cuando existe), tendencia, clima/lluvia, origen y hora de cada dato, y puede consultar titulares con link; la app funciona sin red con datos guardados o de respaldo y nunca inventa datos.

**No objetivos / anti-objetivos:** no emitir alertas oficiales ni pronósticos propios; no reemplazar a DMH, SEN, SIAGUAPY ni al 911; sin notificaciones en v1; sin mapas/radar/historial/cuentas; sin IA ni resúmenes generados; sin Play Store; sin guaraní; nunca mostrar dato sin fuente o desactualizado sin aviso; nunca inferir estado oficial donde la fuente no lo publica.

---

## 2. Scope (v1)

**Entra:**

- 6 ubicaciones: Asunción, Concepción, Villeta, Pilar, Encarnación, Ciudad del Este.
  - Asunción, Concepción, Villeta, Pilar: nivel + estado oficial SIAGUAPY.
  - Encarnación y Ciudad del Este: nivel + tendencia DMH/SEN; estado `Sin dato` (no se infiere).
- Selector de ubicación (chips); ubicación seleccionada persistida con DataStore.
- Pantalla principal: header HUD con chip de estado de datos, panel héroe de río con gráfica de hitos de altura, panel de clima, panel “Titulares de la crisis” (hasta 3), banda de estado, pie con fuentes/aviso.
- Vista “Titulares de la crisis”: lista 0–8 noticias con link externo; estado vacío.
- Diálogo “Fuentes”: atribuciones, enlaces DMH/SEN, aviso legal.
- Navegación por estado booleano (`showNews`, `showSources`) + `BackHandler`.
- Snapshot estático `schema_version = 1` en GitHub Pages; caché local; respaldo embebido; pull-to-refresh y refresco al abrir.
- Pipeline Python fail-closed con SIAGUAPY, DMH, SEN, Open-Meteo y RSS (ABC, La Nación, NPY, La Tribuna), sin IA.
- Release APK firmado, distribución privada, validación con 3–5 amigos (no bloqueante).

**No entra:** notificaciones push/locales, alertas configurables, mapas, radar, satélite, historial/gráficos, cuentas/login, favoritos avanzados, widgets, iOS/web, Play Store, guaraní, resumen IA, scraping de avisos DMH/SEN, EMAS, backend propio.

---

## 3. Tech Stack & Versions

Versiones verificadas contra documentación oficial y Maven/PyPI el 27/12/2026.

| Componente | Versión fijada | Notas / fuente |
|---|---|---|
| Android Gradle Plugin | **9.5.3** | Gradle mínimo 9.6.0; API máx. 37; JDK 17; build-tools 36.0.0 — https://developer.android.com/build/releases/gradle-plugin |
| Gradle wrapper | **9.9.4** | `distributionSha256Sum = b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`; fallback documentado a 9.6.0 si hay incompatibilidad |
| JDK | 17+ (local 21.0.13) | `compileOptions` source/target Java 17 |
| Kotlin | **2.5.0** | Kotlin integrado AGP 9 (sin `org.jetbrains.kotlin.android`); plugins `org.jetbrains.kotlin.plugin.compose` y `org.jetbrains.kotlin.plugin.serialization` 2.5.0 |
| compileSdk / targetSdk / minSdk | **37.1 / 37 / 26** | `compileSdk { version = release(37) { minorApiLevel = 1 } }`; API 37.1 requiere AGP ≥ 9.3.1 — https://developer.android.com/build/releases/about-agp |
| Compose BOM | **2026.12.00** | UI 1.13.1, Material3 1.5.0; requiere compileSdk 37.1 — https://developer.android.com/develop/ui/compose/compiler |
| activity-compose | 1.13.1 | |
| lifecycle-viewmodel-compose / lifecycle-runtime-compose | 2.11.1 | `collectAsStateWithLifecycle` |
| core-ktx | 1.20.0 | |
| datastore-preferences | 1.3.0 | |
| okhttp / mockwebserver3 | 5.5.1 | `MockWebServer` para tests de red |
| kotlinx-serialization-json | 1.13.0 | |
| kotlinx-coroutines-test | 1.11.0 | |
| junit | 4.13.2 | |
| robolectric | 4.18.1 | tests Compose en JVM |
| androidx.test.ext:junit | 1.3.0 | runner `AndroidJUnit4` |
| Compose UI Test | vía BOM | `ui-test-junit4` en test; `ui-test-manifest` en debug |
| Python | 3.10+ (local 3.10.7; CI 3.12) | `zoneinfo` + `tzdata` para Windows |
| requests / defusedxml / tzdata / pytest | 2.34.2 / 0.7.1 / 2026.6 / 9.2.0 | fijados en `scripts/requirements.txt`; HTML con `html.parser` de stdlib (`html_tables.py`), sin BeautifulSoup |

**BuildConfig:** `buildFeatures { compose = true; buildConfig = true }`; `buildConfigField("String", "SNAPSHOT_URL", "\"https://miravosqueinteresante.github.io/modo-alerta/snapshot.json\"")`; override opcional con `-PsnapshotUrl=...`; `buildTypes.release` firmado si existe `keystore.properties` (fuera de Git). `versionCode` con override local `-PversionCode=N` para prueba de actualización.

**Fuentes oficiales de referencia:** AGP/compatibilidad (arriba); Kotlin integrado: https://developer.android.com/build/migrate-to-built-in-kotlin; edge-to-edge: https://developer.android.com/develop/ui/views/layout/edge-to-edge; pull-to-refresh: https://developer.android.com/reference/kotlin/androidx/compose/material3/pulltorefresh/package-summary.

---

## 4. Commands

```powershell
# Android (Windows; en bash usar ./gradlew)
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Python (venv local dentro de scripts/)
python -m venv scripts\.venv
scripts\.venv\Scripts\python.exe -m pip install -r scripts\requirements.txt
scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q
scripts\.venv\Scripts\python.exe scripts\build_snapshot.py --out build\snapshot.json
scripts\.venv\Scripts\python.exe scripts\build_snapshot.py --out build\snapshot.json --fallback-out app\src\main\assets\fallback_snapshot.json
python scripts\check_docs_links.py
```

- **Bootstrap Gradle (M1.1, única vez):** descargar `gradle-9.9.4-bin.zip` de `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`, verificar SHA-256 `b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`, extraer en `%TEMP%`, ejecutar `gradle.bat wrapper --gradle-version 9.9.4 --distribution-type bin` y agregar `distributionSha256Sum` a `gradle/wrapper/gradle-wrapper.properties`.
- **Verificación de firma/checksum:** ver [`06_release_y_distribucion.md`](../../06_release_y_distribucion.md).

---

## 5. Project Structure

```text
modo-alerta/
├── README.md · .gitignore
├── settings.gradle.kts · build.gradle.kts · gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties (+ jar/scripts generados)
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/modoalerta/app/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/ (SnapshotModels, SnapshotParser, SnapshotRepository, SnapshotStorage, SnapshotRemote, SelectedLocationStore)
│       │   │   ├── ui/ (HomeUiState, HomeViewModel, HomeScreen, NewsScreen, Formatters, components/*, theme/*)
│       │   │   └── util/ (NewsUrl)
│       │   ├── res/ (font/, values/, xml/network_security_config.xml, drawable-nodpi/)
│       │   └── assets/fallback_snapshot.json
│       └── test/java/com/modoalerta/app/ (SnapshotParserTest, SnapshotRepositoryTest, HomeViewModelTest, FormattersTest, ThemeContrastTest, RiverChartModelTest, RiverMilestoneChartTest, DataStatusTest, HomeScreenTest, NewsUrlTest, OkHttpSnapshotRemoteTest)
│           └── resources/ (snapshot_valid.json, snapshot_partial.json, snapshot_invalid.json)
├── scripts/
│   ├── requirements.txt · locations.json · news_sources.json
│   ├── build_snapshot.py · snapshot_gate.py · build_news.py · check_docs_links.py
│   ├── sources/ (siaguapy, dmh, sen_rios, open_meteo, river_merge, news_rss)
│   └── tests/ (fixtures/ con HTML/JSON/XML reales + README; test_*.py; corpus_titulares.json)
├── .github/workflows/ (ci.yml, snapshot.yml, rollback.yml)
└── docs/ (00–07, decisions/, licenses/, superpowers/specs, superpowers/plans, release_notes_v1.0.0.md)
```

**Dónde va cada cosa:** código de app en `app/src/main/java/com/modoalerta/app/`; tests unitarios/UI JVM en `app/src/test/`; fixtures Kotlin en `app/src/test/resources/`; pipeline y tests en `scripts/`; documentación operativa en `docs/`; workflows en `.github/workflows/`. Sin submódulos ni módulos Gradle extra.

---

## 6. Code Style

**Convenciones:** Kotlin oficial (4 espacios, trailing commas, sin wildcard imports, `data class` inmutables, nullabilidad explícita, funciones top-level puras para formatters y mapeos); identificadores y nombres de archivo en inglés; textos visibles en español en `strings.xml` o literales solo en composables de UI; JSON del contrato en `snake_case` vía `@SerialName`; Python 3.10+ con type hints, `pathlib`, dataclasses cuando aporte, sin lógica de red en tests; commits Conventional Commits; ramas cortas.

**Ejemplo Kotlin (estilo esperado):**

```kotlin
@Serializable
data class RiverLevel(
    @SerialName("value_m") val valueM: Double? = null,
    val status: String = "sin_dato",
    @SerialName("observed_at") val observedAt: String? = null,
    val source: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

class SnapshotRepository(
    private val remote: SnapshotRemote,
    private val storage: SnapshotStorage,
    private val parser: SnapshotParser = SnapshotParser,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun load(): SnapshotLoadResult {
        val cached = storage.readCache()?.let(parser::parseOrNull)
        val remoteSnapshot = runCatching { remote.fetch() }.getOrNull()
            ?.let(parser::parseOrNull)
            ?.takeIf { qualityGate(it) && isNewerOrEqual(it, cached) }
        return when {
            remoteSnapshot != null -> saveAndReturnRemote(remoteSnapshot, cached)
            cached != null -> cachedResult(cached)
            else -> bundledResult()
        }
    }
}
```

**Ejemplo Python (estilo esperado):**

```python
@dataclass(frozen=True)
class RiverLevel:
    value_m: float
    status: str
    observed_at: date
    source: str
    source_url: str

def parse_siaguapy(html: str) -> dict[str, RiverLevel]:
    """Devuelve solo estaciones reconocidas; nunca inventa tendencia."""
    ...
```

**UI:** composables stateless que reciben `state` y callbacks; el estado y la lógica viven en `HomeViewModel`; sin lógica de negocio en `MainActivity`; `HomeScreen` testeable con Robolectric.

---

## 7. Product Design

### 7.1 Flujo principal

1. Abrir app → se muestra la ubicación guardada (o Asunción por defecto) con caché/respaldo inmediato.
2. La app refresca el snapshot remoto en segundo plano (HTTPS, cache-busting); si es válido y no más viejo, actualiza y guarda caché; si no, mantiene caché/respaldo y muestra banda de origen.
3. Chips de ubicación (6) cambian la vista; la selección se persiste (`Flow`/`suspend` DataStore).
4. Pull-to-refresh o botón de refresco repiten la descarga.
5. “Ver más” (solo si hay >3 titulares) abre la lista de titulares; `BackHandler` vuelve.
6. “Fuentes” abre diálogo con atribuciones, enlaces DMH/SEN y aviso legal.
7. Tocar un titular abre el link externo validado; si no hay navegador, mensaje.

### 7.2 Pantalla principal

- Marca “MODO ALERTA” + botón “Fuentes”.
- Fila de ubicaciones (chips, 48 dp).
- Panel héroe `SYS//RÍO` con número de nivel, estado y **gráfica de hitos de altura** (`MÍN → AYER* → HOY → MÁX`) con fechas y punto actual destacado; sin escena pixel ni mascota (rediseño NERV-9 v1.1.0).
- Tarjeta de río: nivel (`9,17 m` o “Sin dato”), chip de estado (icono color + texto `ink`; “Sin dato” si no hay estado oficial), tendencia (`↑ +8 cm`, `↓ -118 cm`, “Sin dato”), y atribuciones separadas `Nivel/estado: SIAGUAPY · 27/12` y `Tendencia: DMH · 24 h · 27/12`.
- Tarjeta de clima: temperatura actual, condición, lluvia próxima 3 h y 24 h, máx/mín (calculadas de `hourly`), `modeled_at`; “Pronóstico vencido” si `now > valid_until`.
- Tarjeta “Titulares de la crisis”: hasta 3 titulares con fuente y tiempo; “Sin noticias por ahora” si 0; botón “Ver más” si >3.
- Banda de origen/antigüedad: “Actualizado hace X” / “Datos desactualizados · hace X” / “Datos guardados · hace X” / “Datos de respaldo”.
- Pie: fuentes, “No es alerta oficial” y enlace “Avisos oficiales DMH/SEN”.

### 7.3 Vista “Titulares de la crisis”

- Lista simple de 0–8 items: título (máx. 2 líneas), fuente + hace cuánto, chevron; tap abre link; sin imágenes; sin scroll infinito; estado vacío “Sin noticias por ahora”; sin resumen generado por IA.

### 7.4 Estados

Cargando (`INICIALIZANDO SNAPSHOT…`) · contenido · refrescando (`isRefreshing`, chip `SYNC…`) · datos guardados (caché) · datos de respaldo · datos desactualizados (>3 h) · error total sin caché (`SIN ENLACE` + `REINTENTAR`) · sin dato parcial · sin titulares · pronóstico vencido.

### 7.5 Datos visibles y fuentes

Resumen; detalle vinculante en [`01_fuentes_datos.md`](../../01_fuentes_datos.md) y [`02_arquitectura_tecnica.md`](../../02_arquitectura_tecnica.md) §4:

- Nivel/estado: SIAGUAPY (4 estaciones) → DMH → SEN; estado solo SIAGUAPY, si no `sin_dato`.
- Tendencia: DMH (`24h`) → SEN; nunca derivada de SIAGUAPY.
- Clima: Open-Meteo; `modeled_at`/`valid_from`/`valid_until`; lluvia 3 h/24 h y máx/mín calculadas en app.
- Avisos: enlaces DMH/SEN; sin `alerts[]`.
- Noticias: 4 feeds RSS, allowlist HTTPS, extractivo, 0–8, máx. 2 por fuente, sin IA.

### 7.6 Validación

Ver [`07_validacion_v1.md`](../../07_validacion_v1.md): 3–5 amigos, 3 preguntas cerradas, registro manual por códigos, objetivo no bloqueante para `v1.0.0`.

---

## 8. Data Contract & Freshness

Contrato completo en [`02_arquitectura_tecnica.md`](../../02_arquitectura_tecnica.md) §4. Puntos vinculantes:

- `schema_version = 1`, `generated_at`, `timezone`, 6 `locations` con IDs/orden fijos, `river.level` y `river.trend` separados con `source`/`source_url`/`observed_at` propios, `weather` con `hourly` y ventanas, `news` 0–8; sin `alerts[]`; sin `summary`.
- Nullables con defaults; enums/rangos/fechas/URLs validados; valor inválido → `null`/`sin_dato`/`unknown` o item descartado; nunca crash.
- App rechaza remoto inválido, con <4 niveles de río o <4 bloques de clima, con `generated_at` >10 min futuro o más viejo que la caché; escritura de caché atómica.
- Frescura: snapshot >3 h → “desactualizado”; pronóstico vencido si `now > valid_until`; río aceptable ≤2 días en compuerta y marcado en UI; noticias con antigüedad visible.
- Compuerta fail-closed: 4/4 SIAGUAPY, 6/6 nivel+tendencia, 6/6 clima con ≥12 horas futuras, al menos 1 feed RSS OK (0 items válido), `generated_at` actual; escritura atómica; `--fallback-out` solo con compuerta verde.

---

## 9. Visual Identity & Accessibility

- Identidad vigente: **Cyberpunk NERV-9** (ver [`03_identidad_visual_cyberpunk.md`](../../03_identidad_visual_cyberpunk.md), [`08_referencias_diseno_cyberpunk.md`](../../08_referencias_diseno_cyberpunk.md), ADR-008 y spec del rediseño). Paleta negro grafito + naranja NERV + cian fósforo + amarillo de foco + rojo solo desastre/error.
- **Texto** siempre `ink`/`ink_muted`; **estado** solo icono/borde/relleno con contraste ≥4.5:1; nunca solo color; chips con etiqueta `ink`.
- Fuentes OFL: **Rajdhani** (títulos/números), **IBM Plex Sans** (texto), **IBM Plex Mono** (telemetría/fechas); licencias en `docs/licenses/`; se eliminaron Silkscreen/Pixelify.
- Paneles HUD biselados, retícula/scanline sutil, gráfica de hitos del río; sin escena pixel, mascota ni assets de juegos existentes.
- Accesibilidad medible: `ThemeContrastTest` (texto y señales ≥4.5:1), targets ≥48 dp, `contentDescription`, TalkBack, fuente 200 % sin truncar, edge-to-edge con insets `safeDrawing`.
- Movimiento sutil: pulso del punto actual de la gráfica, respetar reducir movimiento.

---

## 10. Testing Strategy

- **Frameworks:** JUnit4 + `kotlinx-coroutines-test` + Robolectric + Compose UI Test (JVM); `MockWebServer` para red; pytest + fixtures reales para Python; sin tests instrumentados obligatorios (checklist manual en dispositivo real).
- **Ubicación:** `app/src/test/java/com/modoalerta/app/` (y resources de test); `scripts/tests/` con `fixtures/` y `README.md` que documenta fecha/hora/origen de cada captura.
- **Niveles y foco:**
  - Parser: contrato, nulabilidad, enums/rangos, URLs/HTML maliciosos, schema incorrecto.
  - Repositorio: prioridad remoto→caché→respaldo, remoto inválido/viejo/futuro, escritura atómica, fallo de red, body >2 MB, HTTPS.
  - ViewModel/UI: carga inicial, selección persistida, refresco, error, `showNews`, empty state de noticias, “Ver más” condicional, offline.
  - Formatters: nivel con coma decimal, tendencia, estado, fechas, edades, lluvia 3 h/24 h, pronóstico vencido.
  - Tema: contraste NERV-9; gráfica: modelo de hitos/escala/etiquetas; chip de estado de datos; URL: allowlist/HTTPS/Intent seguro.
  - Python: parsers con fixtures reales (SIAGUAPY, DMH, SEN, Open-Meteo, RSS), precedencia nivel/tendencia, compuerta fail-closed, escritura atómica, filtro con corpus ≥30 titulares y casos “senador/presente/ruta/puerto/boxeo/fútbol”, dedupe, 0–8, XML con DTD/entidades, links http→https, snippets con HTML.
- **Cobertura:** no se fija un porcentaje arbitrario; todas las ramas críticas enumeradas arriba deben tener test ejecutable y verde antes de cerrar cada tarea. Los tests se escriben primero y se observa el fallo (TDD) cuando aplique.
- **Manual:** instalación limpia, actualización, modo avión, 6 ubicaciones, enlaces, TalkBack, 200 %, edge-to-edge; checklists en `06` y `07`.

---

## 11. Security & Privacy

- Solo permiso `INTERNET`; sin cuentas, analytics, anuncios, ubicación GPS, cámara, notificaciones. `allowBackup=false`.
- HTTPS obligatorio; `usesCleartextTraffic=false` + `network_security_config`; snapshot https, ≤2 MB; sin redirecciones a http.
- Respuestas externas no confiables: timeouts, límites de tamaño (HTML/XML 3 MB, JSON 512 KB), `defusedxml` con DTD/entidades prohibidas, limpieza de HTML/controles, recorte de longitudes, enums/rangos/fechas, allowlist de hosts de noticias, `http→https` solo en allowlist, rechazo de `javascript:`/`file:`/`data:`/userinfo.
- Links de noticias validados también en la app (`https` + allowlist) y abiertos con `Intent.ACTION_VIEW` en `try/catch`.
- Sin secretos en el repo; keystore release fuera del repo y `keystore.properties` ignorado; `pip-audit`/revisión de dependencias antes del release.
- Aviso legal visible: no es alerta oficial; enlaces a DMH/SEN.

---

## 12. Deployment & Operations

- **Snapshot:** GitHub Pages (Actions), URL fija; workflow horario (`cron: '17 * * * *'`) + `workflow_dispatch`; permisos mínimos; concurrencia `pages`; build → gate → deploy → verify; artefacto por corrida retenido 30 días; rollback por `workflow_dispatch` con `run_id`. Detalle en [`02_arquitectura`](../../02_arquitectura_tecnica.md) §7 y [`05_flujo_trabajo_github`](../../05_flujo_trabajo_github.md) §3.
- **App:** CI en PR/push (pytest, tests Android, lint, assembleDebug, links); release firmado local; GitHub Release con APK + SHA-256 + notas; procedimiento en [`06_release_y_distribucion.md`](../../06_release_y_distribucion.md).
- **Frecuencia:** snapshot cada hora; mínimo operativo diario si Actions falla y se ejecuta a mano; umbral de desactualizado 3 h; pronóstico vence en `valid_until`.

---

## 13. Boundaries

- **Always:** escribir tests antes de la implementación cuando aplique y correrlos; validar entradas externas en la frontera; mantener fuente/fecha por bloque; compuerta fail-closed; escritura atómica; HTTPS/cleartext off; actualizar docs/spec si cambia una decisión; commits atómicos con Conventional Commits; verificar build y lint antes de PR.
- **Ask First:** agregar o actualizar una dependencia fuera de las versiones fijadas; cambiar el contrato del snapshot (`schema_version`), la matriz de fuentes o el nombre/paquete; cambiar workflows/CI/Pages; rotar o mover el keystore; publicar un release o hacer merge a `main`; cualquier acción que publique o borre datos externos.
- **Never:** commitear secretos, keystore, `keystore.properties`, `.env` o APKs; inventar/interpolar datos o estados oficiales; mostrar alertas propias como oficiales; scrapear artículos completos o avisos no estructurados; usar IA para resumir noticias; agregar analytics/cuentas/permisos innecesarios; usar assets de juegos existentes; hacer merge directo a `main` sin PR/CI; editar fixtures “para que pase” el test en lugar de corregir el parser.

---

## 14. Assumptions (explícitas)

1. El repo será público bajo `miravosqueinteresante/modo-alerta`; GitHub Pages/Actions estándar son gratuitos para repos públicos.
2. El autor aprobará el contenido de los documentos y la creación del repo antes de M1.1.
3. Las fuentes mantienen su estructura el tiempo suficiente; si cambian, el pipeline falla cerrado y se actualizan fixtures/parsers en un PR.
4. El entorno local tiene (o puede descargar) JDK 17+, Android SDK platform 37.1, build-tools 36.0.0 y Python 3.10+ con `tzdata`; el wrapper Gradle 9.9.4 se descarga con checksum verificado.
5. Compose BOM 2026.12.00 y Robolectric 4.18.1 conviven en tests JVM; si Robolectric presenta fricción con Compose 1.13, se usa test instrumentado en emulador/dispositivo y se registra la decisión.
6. Los 3–5 amigos usan Android 8.0+ y pueden instalar APK fuera de Play Store; la validación es por WhatsApp y no bloquea el tag técnico.
7. La app se usa en Paraguay (zona `America/Asuncion`) y el teléfono tiene hora razonablemente correcta; se tolera hasta 10 min de desfase futuro.
8. Open-Meteo se usa en modo no comercial con atribución; no se usa para decisiones de seguridad.
9. El servicio de DMH/SEN/SIAGUAPY no garantiza disponibilidad; la compuerta prioriza no publicar datos degradados antes que publicar cada hora sí o sí.
10. No hay presupuesto para dominios, servidores, APIs pagas ni servicios de firma; todo corre local + GitHub gratuito.

---

## 15. Success Criteria (aceptación v1)

- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` y `pytest scripts/tests -q` verdes en CI.
- [ ] `pytest` incluye fixtures reales y compuerta fail-closed; un fallo de cobertura/frescura no sobrescribe el snapshot anterior.
- [ ] Snapshot publicado en `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`, verificado por workflow (6 ubicaciones, `schema_version: 1`), con `generated_at` reciente y fallback embebido actualizado.
- [ ] App instalable muestra las 6 ubicaciones y permite cambiar; Asunción/Concepción/Villeta/Pilar con estado oficial; Encarnación/Ciudad del Este con “Sin dato” en estado, nivel y tendencia DMH/SEN.
- [ ] Nivel/estado y tendencia muestran fuente y fecha propias; clima muestra lluvia 3 h/24 h y máx/mín calculadas, con “Pronóstico vencido” si corresponde.
- [ ] “Titulares de la crisis”: hasta 3 en inicio, “Ver más” solo con >3, lista 0–8, “Sin noticias por ahora” con 0, links externos seguros; sin resumen IA.
- [ ] Funciona sin red con caché o respaldo y banda de origen/antigüedad; remoto inválido/viejo/futuro no reemplaza la caché; pull-to-refresh y refresco al abrir funcionan.
- [ ] Accesibilidad: `ThemeContrastTest` verde, targets ≥48 dp, TalkBack, 200 % sin truncar, edge-to-edge con insets; sin permisos extra.
- [ ] Release APK firmado con keystore fuera del repo, `versionCode`/`versionName`, prueba de actualización, SHA-256, GitHub Release `v1.0.0`, rollback documentado.
- [ ] Aviso “No es alerta oficial” y enlaces DMH/SEN visibles; validación con amigos registrada en `docs/07_validacion_v1.md`.

---

## 16. Risks & Mitigations

| Riesgo | Impacto | Mitigación |
|---|---|---|
| Cambio de HTML de SIAGUAPY/DMH/SEN | Alto | Fixtures reales, parser estricto, compuerta fail-closed; última snapshot válida permanece |
| SIAGUAPY no lista una estación o cambia nombres | Alto | Matriz verificada; fallo de compuerta si falta una de las 4; no inferir estado |
| Fechas atrasadas (Encarnación/CdE) | Medio | Mostrar `observed_at` de fuente; límite ≤2 días en compuerta; aviso en UI |
| Snapshot viejo por Actions caído | Medio | Workflow horario + verify; app marca >3 h como desactualizado; ejecución manual documentada |
| Filtro RSS con falsos positivos/negativos | Medio | Límites de palabra, umbral, corpus real etiquetado, 0–8 permitido, revisión de resultados |
| Links http de La Nación | Medio | Upgrade a https solo con allowlist; validación en app |
| XML/HTML malicioso | Alto | `defusedxml`, límites de tamaño, limpieza, allowlist, timeouts |
| Contraste/legibilidad visual | Medio | Paleta NERV-9, texto ink, `ThemeContrastTest`, TalkBack/200 % en dispositivo |
| Incompatibilidad toolchain AGP 9.5.3/Gradle 9.9.4 | Medio | Versiones oficiales; fallback Gradle 9.6.0 documentado; compilar en M1.1 |
| Pérdida de keystore | Alto | Respaldos fuera del repo; documentado en `06` |
| Fuga de secretos | Alto | `.gitignore`, sin secretos en repo/CI v1, revisión en PR |
| Baja adopción con amigos | Bajo | Validación no bloqueante; feedback para v1.1 |

---

## 17. Open Questions

**Ninguna abierta para v1.** Decisiones previamente abiertas quedaron cerradas así: nombre/repo/paquete (Modo Alerta / `modo-alerta` / `com.modoalerta.app`); hosting (GitHub Pages + workflow); versiones (tabla §3); navegación (booleana + `BackHandler`); coordenadas (tabla en `01` §3); selectores HTML/XML (se congelan en fixtures reales en M2/M3); validación (no bloqueante, instrumento en `07`); paleta (retocada en `03` §2). Cualquier cambio futuro de contrato requiere PR + ADR + actualización de spec.
