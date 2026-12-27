# Modo Alerta v1 — Plan de implementación

> **Nota histórica (27/12/2026):** este plan corresponde a la implementación inicial `v1.0.0` con identidad 16 bits. El rediseño visual **v1.1.0 (Cyberpunk NERV-9)** reemplazó toda la estética 16 bits/pixel art y la escena Capi por el HUD NERV-9 y la gráfica de hitos del río; ver `docs/superpowers/specs/2026-12-27-cyberpunk-redesign-design.md` y `docs/superpowers/plans/2026-12-27-cyberpunk-redesign.md`. Las tareas M1.5/M1.6/M1.9 y las menciones a Silkscreen, Pixelify o Capi quedan como registro histórico.

> **Para agentes:** ejecutar con `executing-plans` (inline) o `subagent-driven-development`. TDD obligatorio; cada tarea deja el sistema compilando y con tests verdes. Marcar `- [ ]` al completar.

**Goal:** app Android privada (autor + 3–5 amigos) que muestra nivel/estado/tendencia del río, clima/lluvia, titulares de la crisis y fuentes, con identidad visual propia (actualizada a Cyberpunk NERV-9 en v1.1.0), caché/offline y snapshot publicado por un pipeline fail-closed.

**Architecture:** pipeline Python (`scripts/`) → `snapshot.json` validado → GitHub Pages → app Kotlin/Compose que descarga por HTTPS, cachea y usa respaldo embebido. Sin backend ni base de datos.

**Tech Stack (fijado):** AGP 9.5.3 · Gradle 9.9.4 · Kotlin 2.5.0 (built-in Kotlin AGP 9 + plugins compose/serialization 2.5.0) · compileSdk 37.1 · targetSdk 37 · minSdk 26 · Compose BOM 2026.12.00 · OkHttp 5.5.1 · kotlinx-serialization-json 1.13.0 · DataStore 1.3.0 · JUnit4 · Robolectric 4.18.1 · MockWebServer3 5.5.1 · Python 3.10+ (CI 3.12) · requests 2.34.2 · defusedxml 0.7.1 · tzdata 2026.6 · pytest 9.2.0 · HTML con `html.parser` de stdlib (`sources/html_tables.py`).

**Spec (autoridad vinculante):** `docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md`  
**Docs de apoyo:** `docs/01_fuentes_datos.md`, `docs/02_arquitectura_tecnica.md`, `docs/03_identidad_visual_cyberpunk.md`, `docs/05_flujo_trabajo_github.md`, `docs/06_release_y_distribucion.md`, `docs/07_validacion_v1.md`, `docs/decisions/`.

## Global Constraints

- Paquete/`applicationId`: `com.modoalerta.app`; repo `miravosqueinteresante/modo-alerta`; snapshot `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`.
- Un solo módulo `app`; sin Hilt, sin Room, sin Navigation Compose; navegación `showNews`/`showSources` + `BackHandler`.
- Solo permiso `INTERNET`; `allowBackup=false`; `usesCleartextTraffic=false` + `network_security_config`; solo HTTPS.
- No usar `org.jetbrains.kotlin.android` (AGP 9 built-in Kotlin); `compileSdk { version = release(37) { minorApiLevel = 1 } }`; `buildFeatures { compose = true; buildConfig = true }`.
- UI en español; estética visual propia (16 bits en v1.0.0, reemplazada por Cyberpunk NERV-9 en v1.1.0); fuentes OFL con licencia; sin assets de juegos existentes.
- Snapshot `schema_version = 1`; 6 IDs fijos en orden (`asuncion`, `concepcion`, `villeta`, `pilar`, `encarnacion`, `ciudad_del_este`); nivel/estado y tendencia con fuente/fecha/URL propias; `status` solo de SIAGUAPY; Encarnación/CdE → `sin_dato`.
- Noticias: “Titulares de la crisis”; RSS extractivo; sin IA; 0–8 items; máx. 2 por fuente; URLs https con allowlist; sin campo `summary`.
- Compuerta fail-closed: 4/4 SIAGUAPY, 6/6 nivel+tendencia, 6/6 clima con ≥12 horas futuras, ≥1 feed RSS OK, `generated_at` actual (±5 min); escritura atómica; nunca sobrescribir `--out`/`--fallback-out` si falla.
- Sin secretos en el repo; keystore release fuera del repo; `.env`, `keystore.properties`, `*.jks`, `*.keystore`, `*.apk` ignorados.
- Tests se escriben primero y se observa el fallo; commits atómicos Conventional Commits; no merge directo a `main`.

## Review Focus (riesgos que el revisor debe verificar explícitamente)

- Snapshot remoto inválido, vacío, con `schema_version != 1`, con <4 niveles de río o <4 bloques de clima, con `generated_at` futuro (>10 min) o más viejo que la caché: no reemplaza caché ni crashea.
- Un scrape roto o cobertura insuficiente no sobrescribe `snapshot.json` publicado ni el fallback embebido; escritura atómica.
- Atribución mixta: Asunción nivel SIAGUAPY + tendencia DMH con fechas propias; Encarnación/CdE nivel+tendencia DMH/SEN y estado `sin_dato`; nunca inferir estado.
- Pronóstico vencido o `hourly` insuficiente: lluvia/máx/mín “Sin dato”/“Pronóstico vencido”; nunca mostrar ventana vencida como próximas horas.
- Noticias: `SEN` no matchea “senador”/“presente”; La Nación `http://` se actualiza a `https://` solo con allowlist; XML con DTD/entidades rechazado; HTML de snippets limpiado; 0–8 items; “Ver más” solo con >3.
- Seguridad: URLs `javascript:`/`file:`/`data:`/host ajeno/userinfo rechazadas; límites de tamaño (snapshot 2 MB, RSS/HTML 3 MB, JSON 512 KB); `Intent.ACTION_VIEW` con try/catch; cleartext off.
- Toolchain: sin plugin `org.jetbrains.kotlin.android`; `compileSdk 37.1`; `buildConfig = true`; edge-to-edge con insets; contraste `ThemeContrastTest`; fuente 200 % y TalkBack.
- Release: APK firmado, `versionCode` monotónico, prueba de actualización, SHA-256, keystore fuera de Git, rollback documentado.

---

## Estado de M0 (completado en documentación, 27/12/2026)

- [x] Matriz de fuentes verificada en vivo (SIAGUAPY 4 estaciones; DMH/SEN 6; Open-Meteo; 4 RSS 200).
- [x] Contrato de snapshot, compuerta fail-closed, publicación GitHub Pages, paleta retocada, versiones fijadas, ADRs, spec y este plan.
- [ ] **Aprobación humana + creación del repo `modo-alerta` + commit inicial de docs + Pages (GitHub Actions) + protección de `main` + issues/milestones.** (Bloqueante para M1.1)

---

## Hito M1 — App instalable con datos de muestra

### Task M1.1: Gradle wrapper + catálogo de versiones

**Description:** crear la raíz Gradle con versiones fijadas y wrapper 9.9.4 verificado; sin módulo `app` todavía.

**Acceptance criteria:**
- [ ] `gradlew --version` reporta Gradle 9.9.4 y JVM 21; `gradlew help` termina `BUILD SUCCESSFUL`.
- [ ] `gradle/wrapper/gradle-wrapper.properties` incluye `distributionSha256Sum=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`.
- [ ] `gradle/libs.versions.toml` fija todas las versiones del spec §3; no existe plugin `org.jetbrains.kotlin.android`.

**Verification:**
- [ ] `.\gradlew.bat --version` → Gradle 9.9.4.
- [ ] `.\gradlew.bat help` → `BUILD SUCCESSFUL`.

**Dependencies:** aprobación M0.  
**Files likely touched:** `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties` (+ `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` generados).  
**Estimated scope:** Medium (config; wrapper generado).

**Interfaces:**
- Produce: catálogo `libs.plugins.android.application`, `libs.plugins.kotlin.compose`, `libs.plugins.kotlin.serialization`; librerías `androidx-core-ktx`, `androidx-activity-compose`, `androidx-lifecycle-viewmodel-compose`, `androidx-lifecycle-runtime-compose`, `androidx-datastore-preferences`, `compose-bom`, `compose-ui`, `compose-ui-tooling-preview`, `compose-material3`, `compose-ui-tooling`, `compose-ui-test-junit4`, `compose-ui-test-manifest`, `okhttp`, `mockwebserver3`, `kotlinx-serialization-json`, `kotlinx-coroutines-test`, `junit`, `robolectric`, `androidx-test-ext-junit`.

**Steps:**
- [ ] **Step 1:** descargar `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip` a `%TEMP%`, verificar SHA-256, extraer, ejecutar `gradle.bat wrapper --gradle-version 9.9.4 --distribution-type bin`; agregar `distributionSha256Sum` y `networkTimeout=10000` al properties.
- [ ] **Step 2:** escribir `settings.gradle.kts` (repos google/mavenCentral/gradlePluginPortal, `rootProject.name = "modo-alerta"`, **sin** `include(":app")` aún), `build.gradle.kts` (plugins `apply false`), `gradle.properties` (`org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8`, `android.useAndroidX=true`, `kotlin.code.style=official`), `gradle/libs.versions.toml` con versiones del spec §3.
- [ ] **Step 3:** `.\gradlew.bat --version` y `.\gradlew.bat help`; Expected: Gradle 9.9.4 / `BUILD SUCCESSFUL`.
- [ ] **Step 4:** commit `chore: bootstrap Gradle wrapper and version catalog`.

---

### Task M1.2: Módulo app + MainActivity mínima + recursos

**Description:** crear el módulo `app` compilable con manifest, `BuildConfig.SNAPSHOT_URL`, tema base y `MainActivity` edge-to-edge que muestra “Modo Alerta”.

**Acceptance criteria:**
- [ ] `namespace`/`applicationId` = `com.modoalerta.app`; minSdk 26; compileSdk 37.1; targetSdk 37; versionCode 1 (override `-PversionCode`), versionName `1.0.0`.
- [ ] `buildFeatures { compose = true; buildConfig = true }`; `BuildConfig.SNAPSHOT_URL` por defecto `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json` y override `-PsnapshotUrl=...`.
- [ ] Manifest: solo `INTERNET`, `allowBackup=false`, `usesCleartextTraffic=false`, launcher `MainActivity`.
- [ ] APK debug compila.

**Verification:**
- [ ] `.\gradlew.bat :app:assembleDebug` → `BUILD SUCCESSFUL`; existe `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] `.\gradlew.bat :app:testDebugUnitTest` → `BUILD SUCCESSFUL`.

**Dependencies:** M1.1.  
**Files likely touched:** `settings.gradle.kts` (include `:app`), `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/modoalerta/app/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`.  
**Estimated scope:** Medium (6 archivos).

**Interfaces:**
- Produce: `MainActivity` con `enableEdgeToEdge()` y `setContent { MaterialTheme { Surface { Text("Modo Alerta") } } }`; `BuildConfig.SNAPSHOT_URL`.

**Steps:**
- [ ] **Step 1:** crear archivos con dependencias del catálogo (BOM Compose, ui, tooling-preview, material3, activity-compose, lifecycle viewmodel/runtime compose, core-ktx, datastore, okhttp, serialization-json; test: junit, coroutines-test, mockwebserver3, robolectric, test-ext-junit, compose ui-test-junit4 + BOM; debug: ui-tooling, ui-test-manifest). `testOptions { unitTests.isIncludeAndroidResources = true }`.
- [ ] **Step 2:** `app/build.gradle.kts` con `signingConfigs` vacío por ahora (se completa en M4.3), `buildTypes.release { isMinifyEnabled = false }`.
- [ ] **Step 3:** compilar e instalar si hay dispositivo: `adb install -r app\build\outputs\apk\debug\app-debug.apk`; Expected: abre y muestra “Modo Alerta”.
- [ ] **Step 4:** commit `chore: add Android app module and minimal activity`.

**Checkpoint C1 (tras M1.1–M1.2):** `gradlew help`, `assembleDebug` verdes; APK instala y muestra “Modo Alerta”; revisar con el humano antes de seguir si hay dudas de toolchain.

---

### Task M1.3: Modelos y parser de snapshot

**Description:** modelos `@Serializable` nullables + `SnapshotParser` con validación estructural y sanitización; tests con fixtures.

**Acceptance criteria:**
- [ ] Parse válido con 6 ubicaciones, nivel/estado/tendencia, clima `hourly` y noticias.
- [ ] `river`/`weather`/`news` nulos o ausentes no crashean; enums/rangos inválidos se sanitizan (`sin_dato`/`unknown`/`null`); URL de noticia no https se descarta.
- [ ] JSON inválido, `schema_version != 1`, `generated_at` no parseable o falta un ID esperado → `SnapshotParseException`.
- [ ] Claves desconocidas se ignoran.

**Verification:**
- [ ] `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.SnapshotParserTest"` → PASS.

**Dependencies:** M1.2.  
**Files likely touched:** `app/src/main/java/com/modoalerta/app/data/SnapshotModels.kt`, `data/SnapshotParser.kt`, `app/src/test/java/com/modoalerta/app/SnapshotParserTest.kt`, `app/src/test/resources/snapshot_valid.json`, `snapshot_partial.json`.  
**Estimated scope:** Medium (5 archivos).

**Interfaces:**
```kotlin
@Serializable data class Snapshot(@SerialName("schema_version") val schemaVersion: Int, @SerialName("generated_at") val generatedAt: String? = null, val timezone: String? = null, val locations: List<LocationSnapshot> = emptyList(), val news: NewsInfo? = null)
@Serializable data class LocationSnapshot(val id: String = "", val name: String = "", val department: String? = null, val latitude: Double? = null, val longitude: Double? = null, val river: RiverInfo? = null, val weather: WeatherInfo? = null)
@Serializable data class RiverInfo(val station: String? = null, val level: RiverLevel? = null, val trend: RiverTrend? = null)
@Serializable data class RiverLevel(@SerialName("value_m") val valueM: Double? = null, val status: String = "sin_dato", @SerialName("observed_at") val observedAt: String? = null, val source: String? = null, @SerialName("source_url") val sourceUrl: String? = null)
@Serializable data class RiverTrend(@SerialName("change_cm") val changeCm: Double? = null, val period: String? = null, @SerialName("observed_at") val observedAt: String? = null, val source: String? = null, @SerialName("source_url") val sourceUrl: String? = null)
@Serializable data class WeatherInfo(@SerialName("modeled_at") val modeledAt: String? = null, @SerialName("valid_from") val validFrom: String? = null, @SerialName("valid_until") val validUntil: String? = null, @SerialName("temperature_c") val temperatureC: Double? = null, val condition: String = "unknown", val hourly: List<HourlyWeather> = emptyList(), val source: String? = null, @SerialName("source_url") val sourceUrl: String? = null)
@Serializable data class HourlyWeather(val time: String? = null, @SerialName("precipitation_mm") val precipitationMm: Double? = null, @SerialName("temperature_c") val temperatureC: Double? = null)
@Serializable data class NewsInfo(@SerialName("generated_at") val generatedAt: String? = null, val items: List<NewsItem> = emptyList())
@Serializable data class NewsItem(val id: String = "", val title: String = "", val source: String? = null, val url: String? = null, @SerialName("published_at") val publishedAt: String? = null, val snippet: String? = null)
class SnapshotParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
object SnapshotParser {
    val EXPECTED_IDS = listOf("asuncion", "concepcion", "villeta", "pilar", "encarnacion", "ciudad_del_este")
    fun parse(raw: String): Snapshot
}
```

**Steps (TDD):**
- [ ] **Step 1:** escribir fixtures `snapshot_valid.json` (6 ubicaciones; Asunción: `level {9.17, desastre, SIAGUAPY, 2026-12-27}`, `trend {8.0, 24h, DMH, 2026-12-27}`, `weather {modeled_at, valid_from, valid_until, 29.8, cloudy, hourly[3], Open-Meteo}`, `news` con 2 items) y `snapshot_partial.json` (`river: null`, `weather: null`, `news: null`). Escribir `SnapshotParserTest`:

```kotlin
class SnapshotParserTest {
    private fun readResource(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream(name)).bufferedReader().use { it.readText() }

    @Test fun `parses valid snapshot`() {
        val s = SnapshotParser.parse(readResource("snapshot_valid.json"))
        assertEquals(1, s.schemaVersion)
        assertEquals(SnapshotParser.EXPECTED_IDS, s.locations.map { it.id })
        val a = s.locations.first()
        assertEquals(9.17, a.river?.level?.valueM)
        assertEquals("desastre", a.river?.level?.status)
        assertEquals("SIAGUAPY", a.river?.level?.source)
        assertEquals(8.0, a.river?.trend?.changeCm)
        assertEquals("DMH", a.river?.trend?.source)
        assertEquals("cloudy", a.weather?.condition)
        assertEquals("https://www.abc.com.py/x", s.news?.items?.first()?.url)
    }

    @Test fun `missing blocks and news stay null or empty`() {
        val s = SnapshotParser.parse(readResource("snapshot_partial.json"))
        assertNull(s.locations.first().river); assertNull(s.locations.first().weather); assertNull(s.news)
    }

    @Test fun `invalid enums ranges and urls are sanitized or dropped`() {
        val raw = readResource("snapshot_valid.json")
            .replace("\"desastre\"", "\"inundado\"")
            .replace("9.17", "999.0")
            .replace("https://www.abc.com.py/x", "javascript:alert(1)")
        val s = SnapshotParser.parse(raw)
        assertEquals("sin_dato", s.locations.first().river?.level?.status)
        assertNull(s.locations.first().river?.level?.valueM)
        assertEquals(1, s.news?.items?.size) // se descarta el item con URL inválida
    }

    @Test fun `malformed json schema two and missing id throw`() {
        assertThrows(SnapshotParseException::class.java) { SnapshotParser.parse("{") }
        assertThrows(SnapshotParseException::class.java) {
            SnapshotParser.parse(readResource("snapshot_valid.json").replace("\"schema_version\": 1", "\"schema_version\": 2"))
        }
        assertThrows(SnapshotParseException::class.java) {
            SnapshotParser.parse(readResource("snapshot_valid.json").replace("\"id\": \"pilar\"", "\"id\": \"otro\""))
        }
    }
}
```
- [ ] **Step 2:** correr test → FAIL (clases no existen).
- [ ] **Step 3:** implementar modelos y `SnapshotParser`: `Json { ignoreUnknownKeys = true; isLenient = false }`; validar schema/generated_at/IDs; sanitizar status ∈ `{normal, alerta, critico, desastre, sin_dato}`, condition ∈ `{clear, cloudy, rain, storm, unknown}`, rangos (`level [-5,45]`, `trend [-500,500]`, `temp [-10,50]`, `precip [0,500]`), fechas ISO, URLs noticias `https://` con host; limpiar controles/recortar título ≤200 y snippet ≤200; descartar items con título vacío o URL inválida.
- [ ] **Step 4:** test PASS; commit `feat: add snapshot models and parser`.

---

### Task M1.4: Repositorio, caché y respaldo embebido

**Description:** `SnapshotRepository` con prioridad remoto→caché→respaldo, reglas de frescura/calidad y escritura de caché; asset de respaldo válido.

**Acceptance criteria:**
- [ ] Remoto válido y aceptable → `REMOTE`, guarda caché y calcula `ageMillis`.
- [ ] Remoto inválido, con <4 niveles de río o <4 bloques de clima, con `generated_at` >10 min futuro o más viejo que la caché → se rechaza; devuelve `CACHE` sin sobrescribir caché.
- [ ] Sin remoto/caché válida → `BUNDLED`; si todo falla → `SnapshotParseException`.
- [ ] `fallback_snapshot.json` es un snapshot válido con 6 ubicaciones y pasa `SnapshotParser`.

**Verification:**
- [ ] `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.SnapshotRepositoryTest"` → PASS.

**Dependencies:** M1.3.  
**Files likely touched:** `data/SnapshotLoadResult.kt`, `data/SnapshotStorage.kt`, `data/SnapshotRepository.kt`, `app/src/test/java/com/modoalerta/app/SnapshotRepositoryTest.kt`, `app/src/main/assets/fallback_snapshot.json`.  
**Estimated scope:** Medium (5 archivos).

**Interfaces:**
```kotlin
enum class SnapshotOrigin { REMOTE, CACHE, BUNDLED }
data class SnapshotLoadResult(val snapshot: Snapshot, val origin: SnapshotOrigin, val ageMillis: Long?)
fun interface SnapshotRemote { suspend fun fetch(): String }
interface SnapshotStorage { fun readCache(): String?; fun writeCache(raw: String); fun readBundled(): String? }
class AndroidSnapshotStorage(context: Context) : SnapshotStorage // filesDir/snapshot_cache.json (tmp + renameTo); assets/fallback_snapshot.json
class SnapshotRepository(
    private val remote: SnapshotRemote,
    private val storage: SnapshotStorage,
    private val parser: SnapshotParser = SnapshotParser,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun load(): SnapshotLoadResult
}
```

**Steps (TDD):**
- [ ] **Step 1:** escribir `SnapshotRepositoryTest` con `FakeStorage` (campos `cache`, `bundled`, `writeCount`) y `SnapshotRemote { ... }`; reloj fijo `1_800_000_000_000L`. Tests concretos:
```kotlin
@Test fun `remote success returns remote and writes cache`() = runTest { /* remote=valid; origin REMOTE; storage.cache==valid; ageMillis==expected */ }
@Test fun `invalid remote falls back to cache without overwriting`() = runTest { /* remote="{" ; cache=valid; origin CACHE; storage.cache==valid; writeCount==0 */ }
@Test fun `older remote than cache is rejected`() = runTest { /* cache generated_at 2026-12-27T18:00-03:00; remote 17:00; origin CACHE */ }
@Test fun `future remote over ten minutes is rejected`() = runTest { /* remote generated_at = now+11min; origin CACHE/BUNDLED */ }
@Test fun `remote with low coverage is rejected`() = runTest { /* solo 1 location con river.level; origin CACHE */ }
@Test fun `failure without cache returns bundled`() = runTest { /* remote throws; cache=null; bundled=valid; origin BUNDLED */ }
@Test fun `invalid cache falls back to bundled`() = runTest { /* remote throws; cache="{"; origin BUNDLED */ }
@Test fun `all invalid throws SnapshotParseException`() = runTest { /* remote throws; cache=null; bundled=null; assertThrows */ }
```
- [ ] **Step 2:** correr → FAIL.
- [ ] **Step 3:** implementar storage/repository. Calidad: `river?.level != null` ≥4, `weather != null` ≥4, `generatedAt` parseable, no futuro >10 min, `remoteInstant >= cachedInstant`; `ageMillis = (clock() - generatedInstant).coerceAtLeast(0)` o null si fecha inválida. `fallback_snapshot.json`: 6 ubicaciones con datos de ejemplo reales del 27/12/2026 (Asunción nivel 9.17/desastre/SIAGUAPY, trend 8/DMH; etc.; Encarnación/CdE status `sin_dato`) y `news` con 2–3 items de ejemplo o vacío.
- [ ] **Step 4:** test PASS; commit `feat: add snapshot repository with cache and bundled fallback`.

**Checkpoint C2 (tras M1.3–M1.4):** parser y repositorio verdes; fallback parsea; revisar cobertura de casos inválidos.

---

### Task M1.5: Tema 16 bits — tokens y contraste

**Description:** tokens de paleta retocada, `ModoAlertaTheme` y test WCAG.

**Acceptance criteria:**
- [ ] Tokens exactos de `docs/03` §2 (`coral #FF6B8A`, `alert_red #FF6B6B`).
- [ ] `ThemeContrastTest`: `ink`/`ink_muted` ≥4.5 sobre los 3 fondos; `mint`/`alert_yellow`/`alert_orange`/`alert_red` ≥3.0 sobre los 3 fondos.
- [ ] `ModoAlertaTheme` aplica `darkColorScheme` con fondos/textos de la paleta y `ModoAlertaTypography`.

**Verification:**
- [ ] `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.ThemeContrastTest"` → PASS.
- [ ] `.\gradlew.bat :app:assembleDebug` → `BUILD SUCCESSFUL`.

**Dependencies:** M1.2.  
**Files likely touched:** `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `app/src/test/java/com/modoalerta/app/ThemeContrastTest.kt`.  
**Estimated scope:** Medium (4 archivos).

**Steps (TDD):**
- [ ] **Step 1:** escribir `ThemeContrastTest` con función de luminancia WCAG sobre `ModoAlertaPalette` (constantes `Long` ARGB en `Color.kt`):
```kotlin
private fun ratio(fg: Long, bg: Long): Double { /* sRGB -> linear -> (L1+0.05)/(L2+0.05) */ }
@Test fun `text tokens meet 45 on all backgrounds`() {
    for (fg in listOf(BgDeep, Ink, InkMuted)) { /* Ink, InkMuted vs BgDeep, BgPanel, BgPanelAlt >= 4.5 */ }
}
@Test fun `status tokens meet 3 on all backgrounds for non text`() {
    // Mint, AlertYellow, AlertOrange, AlertRed vs BgDeep, BgPanel, BgPanelAlt >= 3.0
}
```
- [ ] **Step 2:** correr → FAIL; **Step 3:** implementar `Color.kt` (paleta + `ModoAlertaColors`), `Type.kt` (tipografía provisional con `FontFamily.Default`), `Theme.kt` (`ModoAlertaTheme`); **Step 4:** PASS; commit `feat: add 16-bit theme tokens and contrast test`.

---

### Task M1.6: Fuentes OFL y tipografía

**Description:** agregar Silkscreen y Pixelify Sans con licencias OFL y aplicarlas en `ModoAlertaTypography`.

**Acceptance criteria:**
- [ ] TTF en `app/src/main/res/font/` con nombres válidos (`silkscreen_regular.ttf`, `pixelify_sans_regular.ttf`).
- [ ] `docs/licenses/OFL-Silkscreen.txt` y `OFL-PixelifySans.txt` presentes; fuentes descargadas de la fuente oficial OFL/Google Fonts.
- [ ] `Type.kt` usa Silkscreen para títulos/etiquetas/números y Pixelify Sans para cuerpo; escalas del spec; build y tests verdes.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` → PASS/BUILD SUCCESSFUL.  
**Dependencies:** M1.5.  
**Files likely touched:** `res/font/silkscreen_regular.ttf`, `res/font/pixelify_sans_regular.ttf`, `docs/licenses/OFL-Silkscreen.txt`, `docs/licenses/OFL-PixelifySans.txt`, `ui/theme/Type.kt`.  
**Estimated scope:** Medium (assets + 1 código).

**Steps:** descargar fuentes OFL; copiar licencias; actualizar `Type.kt` con `FontFamily(Font(R.font.silkscreen_regular))` y `FontFamily(Font(R.font.pixelify_sans_regular))`; compilar; commit `feat: add OFL pixel fonts and typography`.

**Checkpoint C3 (tras M1.5–M1.6):** `ThemeContrastTest` verde; fuentes compilan; revisar legibilidad en preview/dispositivo.

---

### Task M1.7: HomeUiState, HomeViewModel y persistencia de ubicación

**Description:** estado de UI, ViewModel con load/refresh/selectLocation/showNews/showSources y store DataStore con Flow/suspend.

**Acceptance criteria:**
- [ ] `HomeUiState` sealed: `Loading`, `Content(snapshot, selectedLocationId, origin, ageMillis, isRefreshing, showNews, showSources)`, `Error(message)`.
- [ ] Carga inicial elige ubicación guardada si existe en el snapshot, si no la primera; seleccionar persiste vía `suspend fun set(id)`; refrescar mantiene contenido y actualiza origen/edad; error sin datos → `Error`.
- [ ] `SelectedLocationStore` expone `Flow<String?>` y `suspend fun set(id)`; implementación DataStore real.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.HomeViewModelTest"` → PASS.  
**Dependencies:** M1.4.  
**Files likely touched:** `ui/HomeUiState.kt`, `ui/HomeViewModel.kt`, `data/SelectedLocationStore.kt`, `app/src/test/java/com/modoalerta/app/HomeViewModelTest.kt`.  
**Estimated scope:** Medium (4 archivos).

**Interfaces:**
```kotlin
interface SelectedLocationStore { val selectedId: Flow<String?>; suspend fun set(id: String) }
class DataStoreSelectedLocationStore(context: Context) : SelectedLocationStore
class HomeViewModel(private val repository: SnapshotRepository, private val selectedStore: SelectedLocationStore) : ViewModel() {
    val state: StateFlow<HomeUiState>
    fun load(); fun refresh(); fun selectLocation(id: String)
    fun setShowNews(show: Boolean); fun setShowSources(show: Boolean)
}
```

**Steps (TDD):**
- [ ] **Step 1:** tests con `Dispatchers.setMain(StandardTestDispatcher())`, `FakeSelectedLocationStore(initial)` y repositorio real con storage/remote fake:
  - `initial load picks saved location` (saved `"pilar"` → Content con `selectedLocationId=="pilar"`, origin REMOTE).
  - `unknown saved id falls back to first location`.
  - `selectLocation updates state and persists` (assert store flow value).
  - `refresh keeps content and updates origin` (remote cambia a fallo → origin CACHE/BUNDLED, isRefreshing false, mismo selected id).
  - `all sources failing exposes Error` (remote throw, storage nulls).
  - `showNews and showSources toggle flags`.
- [ ] **Step 2:** FAIL; **Step 3:** implementar; **Step 4:** PASS; commit `feat: add home view model and location persistence`.

---

### Task M1.8: Formatters + HomeScreen + wiring con datos de muestra

**Description:** formatters puros, pantalla principal con todas las tarjetas/estados/banda/pie, navegación booleana, pull-to-refresh, `MainActivity` con repositorio real usando respaldo (remoto “no configurado” hasta M2.8) y tests Compose con Robolectric.

**Acceptance criteria:**
- [ ] Formatters: `formatLevel(9.01)→"9,01 m"`, `formatLevel(null)→"Sin dato"`, `formatTrend(14.0)→"+14 cm"`, `formatTrend(-118.0)→"-118 cm"`, `statusLabel("critico")→"Crítico"`, `statusLabel("otro")→"Sin dato"`, `formatAge`, `formatDate`, lluvia 3 h/24 h y máx/mín desde `hourly`, `isForecastExpired`.
- [ ] `HomeScreen` renderiza Loading/Error/Content; chips de 6 ubicaciones; tarjeta río con atribuciones separadas; clima con “Pronóstico vencido”; “Titulares de la crisis” con 3 o “Sin noticias por ahora”; “Ver más” solo con >3; lista simple con `BackHandler`; diálogo Fuentes; banda de origen; aviso “No es alerta oficial”; `PullToRefreshBox` + botón de refresco.
- [ ] `MainActivity` crea `AndroidSnapshotStorage`, `DataStoreSelectedLocationStore`, `SnapshotRepository` (remote temporal que lanza `IOException`) y `HomeViewModel` con factory manual; `ModoAlertaTheme`; `collectAsStateWithLifecycle()`.
- [ ] Tests Compose (Robolectric) verdes.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` → PASS/BUILD SUCCESSFUL.  
**Dependencies:** M1.4, M1.6, M1.7.  
**Files likely touched:** `ui/Formatters.kt`, `ui/HomeScreen.kt`, `MainActivity.kt`, `app/src/test/java/com/modoalerta/app/FormattersTest.kt`, `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`.  
**Estimated scope:** Large (5 archivos, UI extensa).

**Steps (TDD):**
- [ ] **Step 1:** `FormattersTest` con los casos anteriores, incluida ventana de lluvia:
```kotlin
// hourly 17:00..20:00 con precipitación 1,2,3,4 y now=17:30 => 3h = 18:00+19:00+20:00 (<20:30) = 2+3+4 = 9.0
// now=2026-12-28T17:00-03:00 con valid_until=17:00 => expired=true
```
- [ ] **Step 2:** `HomeScreenTest` (Robolectric + `createComposeRule`): estado Content con `news` vacío → “Sin noticias por ahora”; 5 items → “Ver más” visible y solo 3 títulos en inicio; estado CACHE → “Datos guardados” en banda; estado Error → “Reintentar”; `showNews=true` → lista completa; `showSources=true` → diálogo con “Fuentes”.
- [ ] **Step 3:** correr tests → FAIL; implementar formatters + `HomeScreen.kt` (composables privados: selector, tarjeta río, clima, titulares, banda, pie, diálogo; placeholder de escena por ahora); wiring en `MainActivity`.
- [ ] **Step 4:** tests PASS + `assembleDebug`; commit `feat: add home screen with river weather and sample data`.

---

### Task M1.9: Escena pixel original y mapeo visual

**Description:** escena pixel con Capi y baliza, variantes por clima/estado, mapeo testeable y respeto a movimiento reducido.

**Acceptance criteria:**
- [ ] `sceneKindFor("clear")=SUNNY`, `"cloudy"/null=CLOUDY`, `"rain"=RAIN`, `"storm"=STORM`.
- [ ] `waterOffsetFor(10.0,"desastre") > waterOffsetFor(10.0,"normal")`.
- [ ] `PixelScene` dibuja con Canvas usando paleta; `contentDescription` no vacío; una animación ambiental sutil o estática si animaciones desactivadas; reemplaza el placeholder en `HomeScreen`.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` → PASS/BUILD SUCCESSFUL.  
**Dependencies:** M1.8.  
**Files likely touched:** `util/PixelSprites.kt`, `ui/components/PixelScene.kt`, `ui/HomeScreen.kt`, `app/src/test/java/com/modoalerta/app/PixelSceneMappingTest.kt`.  
**Estimated scope:** Medium (4 archivos).

**Steps:** tests de mapeo → FAIL; implementar `sceneKindFor`, `waterOffsetFor`, `PixelScene` (cielo, sol/luna, nubes, cerro, río, orilla, Capi con baliza; grilla 64×32; `FilterQuality.None` si bitmap); integrar en HomeScreen; tests PASS; commit `feat: add original pixel art scene`.

**Checkpoint C4 — Hito 1:** `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` verdes; instalar APK en dispositivo/emulador: muestra respaldo con 6 ubicaciones, cambia ubicación, tarjetas y escena legibles; revisar con el humano antes de M2.

---

## Hito M2 — Datos reales de río y clima + publicación + caché/offline

### Task M2.1: Base del pipeline Python, ubicaciones y fixtures

**Description:** entorno reproducible, `locations.json` con coordenadas verificadas, `conftest.py` y test de ubicaciones.

**Acceptance criteria:**
- [ ] `scripts/requirements.txt` con versiones exactas del spec §3.
- [ ] `scripts/locations.json` con las 6 ubicaciones, coordenadas de `docs/01` §3, `station` y `siaguapy_station` (4 nombres; `null` para Encarnación/CdE).
- [ ] `pytest scripts/tests/test_locations.py -q` verde.

**Verification:** `python -m venv scripts\.venv`; `scripts\.venv\Scripts\python.exe -m pip install -r scripts\requirements.txt`; `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_locations.py -q` → PASS.  
**Dependencies:** M1.2 (repo con app compilando; pipeline independiente).  
**Files likely touched:** `scripts/requirements.txt`, `scripts/locations.json`, `scripts/sources/__init__.py`, `scripts/tests/conftest.py`, `scripts/tests/test_locations.py`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium (config + test; 6 archivos pequeños).

**Steps:** crear `conftest.py` que agregue `scripts/` a `sys.path`; `locations.json`:
```json
[
  {"id":"asuncion","name":"Asunción","department":"Capital","latitude":-25.28646,"longitude":-57.64700,"station":"Asunción","siaguapy_station":"Asunción"},
  {"id":"concepcion","name":"Concepción","department":"Concepción","latitude":-23.39985,"longitude":-57.43236,"station":"Concepción","siaguapy_station":"Concepción"},
  {"id":"villeta","name":"Villeta","department":"Central","latitude":-25.50691,"longitude":-57.56633,"station":"Villeta","siaguapy_station":"Villeta"},
  {"id":"pilar","name":"Pilar","department":"Ñeembucú","latitude":-26.85874,"longitude":-58.30639,"station":"Pilar","siaguapy_station":"Pilar"},
  {"id":"encarnacion","name":"Encarnación","department":"Itapúa","latitude":-27.33176,"longitude":-55.86662,"station":"Encarnación","siaguapy_station":null},
  {"id":"ciudad_del_este","name":"Ciudad del Este","department":"Alto Paraná","latitude":-25.50360,"longitude":-54.65067,"station":"Ciudad del Este","siaguapy_station":null}
]
```
Test: 6 IDs en orden, coordenadas dentro de Paraguay (`lat -28..-19`, `lon -63..-54`), 4 `siaguapy_station` no nulos, 2 nulos; commit `chore: add Python pipeline base and locations`.

---

### Task M2.2: Parser SIAGUAPY (nivel + estado)

**Description:** parsear la tabla Río Paraguay de SIAGUAPY con fixture real; sin tendencia.

**Acceptance criteria:**
- [ ] Fixture real `siaguapy_alertas_2026-12-27.html` capturado y documentado en `fixtures/README.md`.
- [ ] `parse_siaguapy(html)` devuelve Asunción 9.17/desastre/2026-12-27, Concepción 9.62/desastre, Villeta 9.09/desastre, Pilar 9.37/critico; ignora tabla Tebicuary (Villa Florida/Yuty); no devuelve clave `trend`.
- [ ] Normaliza coma decimal, fechas `dd/mm/aa` y estados desconocidos → `sin_dato`; HTML sin tabla → `SourceParseError`.
- [ ] `fetch_siaguapy(session)` usa timeout 15 s, User-Agent identificable y la URL oficial.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_siaguapy.py -q` → PASS.  
**Dependencies:** M2.1.  
**Files likely touched:** `scripts/sources/siaguapy.py`, `scripts/tests/test_siaguapy.py`, `scripts/tests/fixtures/siaguapy_alertas_2026-12-27.html`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium (fixture + parser + tests).

**Interfaces:**
```python
class SourceParseError(Exception): ...
SIAGUAPY_URL = "https://siaguapy.mades.gov.py/alertas-hidrologicas"
def fetch_siaguapy(session: requests.Session) -> str: ...
def parse_siaguapy(html: str) -> dict[str, dict]:  # {station: {station, value_m, status, observed_at, source, source_url}}
```
**Steps (TDD):** capturar fixture con `requests.get(SIAGUAPY_URL, headers=...)` y guardar bytes; tests con los valores anteriores y casos inline (coma decimal `9,17`, estado `"Inundación"` → `sin_dato`, HTML vacío → `SourceParseError`); implementar parser con `HTMLParser` de stdlib (`sources/html_tables.py`), seleccionando tabla cuyo encabezado sea `Estación|Fecha|Nivel|Estado` (4 columnas); fecha con `datetime.strptime(s, "%d/%m/%y").date().isoformat()`; niveles con `float(text.replace(",", "."))`; commit `feat: add SIAGUAPY river level parser`.

---

### Task M2.3: Parser DMH convencional (nivel + variación diaria)

**Description:** parsear tablas del Río Paraguay y Paraná de DMH convencional con fixture real.

**Acceptance criteria:**
- [ ] Fixture `dmh_convencional_2026-12-27.html` capturado y documentado.
- [ ] `parse_dmh(html)` devuelve las 6: Asunción 9.17/+8, Concepción 9.62/-7, Villeta 9.09/+9, Pilar 9.37/+12, Encarnación 10.28/+2 (fecha 2026-12-26), Ciudad del Este 31.53/-118 (fecha 2026-12-26).
- [ ] Normaliza `dd-mm-yyyy`, coma decimal, variación en cm o m (`-1,18 m` → -118.0); ignora filas de otros ríos; sin tablas → `SourceParseError`.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_dmh.py -q` → PASS.  
**Dependencies:** M2.1.  
**Files likely touched:** `scripts/sources/dmh.py`, `scripts/tests/test_dmh.py`, `scripts/tests/fixtures/dmh_convencional_2026-12-27.html`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium.

**Interfaces:**
```python
DMH_URL = "https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php"
def fetch_dmh(session: requests.Session) -> str: ...
def parse_dmh(html: str) -> dict[str, dict]:  # {station: {station, value_m, change_cm, observed_at, source, source_url}}
```
**Steps (TDD):** tests de los 6 valores + casos inline de variación en metros y encabezado faltante; implementar iterando todas las tablas con encabezado `LOCALIDAD|FECHA|NIVEL DEL DÍA|VARIACIÓN DIARIA`; commit `feat: add DMH conventional river parser`.

---

### Task M2.4: Parser SEN (respaldo nivel + tendencia)

**Description:** parsear tabla única de SEN “Lluvias y ríos” con fixture real.

**Acceptance criteria:**
- [ ] Fixture `sen_lluvias_2026-12-27.html` capturado y documentado.
- [ ] `parse_sen(html, cut_date)` devuelve las 6 con nivel y `change_cm` (Asunción +8, Concepción -7, Villeta +9, Pilar +12, Encarnación +2, Ciudad del Este -118), `observed_at=cut_date`.
- [ ] Normaliza `↑/↓/·`, `+8 cm`, `-1,18 m` → cm; ignora filas de sección y estaciones ajenas; sin tabla → `SourceParseError`.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_sen_rios.py -q` → PASS.  
**Dependencies:** M2.1.  
**Files likely touched:** `scripts/sources/sen_rios.py`, `scripts/tests/test_sen_rios.py`, `scripts/tests/fixtures/sen_lluvias_2026-12-27.html`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium.

**Interfaces:**
```python
SEN_URL = "https://sen.gov.py/lluvias-y-rios/"
def fetch_sen(session: requests.Session) -> str: ...
def parse_sen(html: str, cut_date: date) -> dict[str, dict]:  # {station: {station, value_m, change_cm, observed_at, source, source_url}}
```
**Steps (TDD):** tests de los 6 + normalización de metros; implementar; commit `feat: add SEN river fallback parser`.

---

### Task M2.5: Parser Open-Meteo (clima + serie horaria)

**Description:** parsear respuesta de Open-Meteo a bloque `weather` con `hourly` y zonas horarias.

**Acceptance criteria:**
- [ ] Fixture real `open_meteo_asuncion_2026-12-27.json` (parámetros: `current=temperature_2m,weather_code`, `hourly=temperature_2m,precipitation`, `timezone=America/Asuncion`, `forecast_hours=25`).
- [ ] `parse_open_meteo(payload, today=None)` devuelve `modeled_at`, `valid_from`, `valid_until` ISO con `-03:00`, `temperature_c`, `condition`, `hourly[]`, `source="Open-Meteo"`, `source_url`; sin `observed_at`.
- [ ] Mapeo WMO: `0→clear`, `2/3/45/48→cloudy`, `51..67/80..82→rain`, `95..99→storm`, resto `unknown`; claves faltantes → `SourceParseError`.
- [ ] `fetch_weather(session, lat, lon, now=None)` arma los parámetros correctos y usa timeout 15 s.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_open_meteo.py -q` → PASS.  
**Dependencies:** M2.1.  
**Files likely touched:** `scripts/sources/open_meteo.py`, `scripts/tests/test_open_meteo.py`, `scripts/tests/fixtures/open_meteo_asuncion_2026-12-27.json`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium.

**Interfaces:**
```python
OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"
def fetch_weather(session: requests.Session, lat: float, lon: float, now: datetime | None = None) -> dict: ...
def parse_open_meteo(payload: dict) -> dict: ...
```
**Steps (TDD):** congelar fixture con `requests.get(OPEN_METEO_URL, params={...})`; tests de timestamps `-03:00`, mapeo de códigos, `len(hourly)` y claves; implementar usando `ZoneInfo("America/Asuncion")` (adjuntar tz a strings naive y `.isoformat()`); commit `feat: add Open-Meteo parser with hourly series`.

---

### Task M2.6: Merge de río — precedencia y atribución separada

**Description:** función pura que arma `river` por ubicación con precedencia SIAGUAPY→DMH→SEN para nivel/estado y DMH→SEN para tendencia, con fechas propias.

**Acceptance criteria:**
- [ ] Asunción: `level` SIAGUAPY (9.17, desastre, 2026-12-27) y `trend` DMH (8.0, 24h, 2026-12-27).
- [ ] Encarnación: `level` DMH (10.28, `sin_dato`) y `trend` DMH (2.0); nunca consulta SIAGUAPY para esa estación.
- [ ] Si SIAGUAPY falta o está vencido (>2 días) para una de las 4 → nivel DMH con `status="sin_dato"`.
- [ ] Si DMH falta o está vencido → `trend` SEN; si todo falta → `river=None`; entradas no se mutan.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_river_merge.py -q` → PASS.  
**Dependencies:** M2.2–M2.4.  
**Files likely touched:** `scripts/sources/river_merge.py`, `scripts/tests/test_river_merge.py`.  
**Estimated scope:** Small (2 archivos).

**Interfaces:**
```python
def build_river(location: dict, siaguapy: dict[str, dict], dmh: dict[str, dict], sen: dict[str, dict], today: date) -> dict | None
def build_all_rivers(locations: list[dict], siaguapy: dict[str, dict], dmh: dict[str, dict], sen: dict[str, dict], today: date) -> dict[str, dict | None]
```
**Steps (TDD):** tests de precedencia, fechas mixtas, estado desconocido, fuentes faltantes/vencidas; implementar; commit `feat: add river merge with separate level and trend attribution`.

---

### Task M2.7: Constructor de snapshot + compuerta fail-closed + escritura atómica

**Description:** `build_snapshot.py` y `snapshot_gate.py`: construir snapshot schema 1 con 6 ubicaciones, validar cobertura/frescura, escribir atómicamente solo si la compuerta pasa.

**Acceptance criteria:**
- [ ] `validate_snapshot(snapshot, reference_time)` rechaza: esquema/IDs incorrectos, falta SIAGUAPY en las 4, falta nivel o tendencia en las 6, fechas de río >2 días, clima con <12 horas futuras o `valid_until <= generated_at`, enums/rangos inválidos, `NaN`/`Infinity`, noticias >8 o URL no https, `news` ausente. `validate_snapshot` usa `reference_time` para frescura (para verificar artefactos publicados).
- [ ] `build_now()`/CLI exige `generated_at` real ±5 min y falla si no.
- [ ] Si la compuerta falla: exit 1, stderr con errores, **no** se modifica `--out` ni `--fallback-out`; si pasa: JSON escrito atómicamente (`tmp` + `fsync` + `os.replace`) y `--fallback-out` solo se escribe si se pidió explícitamente.
- [ ] `snapshot_gate.py` CLI: `--file PATH --reference {now|generated_at}` → exit 0/1.
- [ ] `main()` en M2 arma `news = {"generated_at": generated_at, "items": []}` (M3.3 lo reemplaza por feeds reales).

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_snapshot_gate.py scripts\tests\test_build_snapshot.py -q` → PASS.  
**Dependencies:** M2.2–M2.6.  
**Files likely touched:** `scripts/snapshot_gate.py`, `scripts/build_snapshot.py`, `scripts/tests/test_snapshot_gate.py`, `scripts/tests/test_build_snapshot.py`, `scripts/tests/conftest.py` (helpers/fixtures si hace falta).  
**Estimated scope:** Medium-Large (4–5 archivos).

**Interfaces:**
```python
# snapshot_gate.py
class GateError(Exception): ...
def validate_snapshot(snapshot: dict, reference_time: datetime) -> list[str]: ...
def assert_valid(snapshot: dict, reference_time: datetime) -> None: ...
# build_snapshot.py
def build(locations: list[dict], rivers: dict[str, dict | None], weather_by_id: dict[str, dict | None], news: dict, generated_at: datetime) -> dict: ...
def write_atomic(path: Path, text: str) -> None: ...
def main(argv: list[str] | None = None) -> int: ...  # --out, --fallback-out
```
**Steps (TDD):** tests de gate (todos los rechazos anteriores + snapshot válido mínimo), test de `main` con fuentes monkeypatcheadas: éxito escribe `--out` y `--fallback-out`; fallo de cobertura no cambia archivos existentes; test de `write_atomic` no deja `.tmp`; implementar; commit `feat: add fail-closed snapshot builder and gate`.

---

### Task M2.8: Red Android (OkHttp) + seguridad de transporte + wiring real

**Description:** `OkHttpSnapshotRemote` con HTTPS obligatorio, límite 2 MB, timeouts, cache-busting; `network_security_config`; `MainActivity` usando `BuildConfig.SNAPSHOT_URL`; tests con MockWebServer.

**Acceptance criteria:**
- [ ] URL base `http://` rechazada por defecto (`IllegalArgumentException`); URL https con `?v=<clock>` y header `Cache-Control: no-cache`; respuesta >2 MB o no-2xx → `IOException`; timeout → `IOException`; redirección final a http rechazada.
- [ ] `network_security_config.xml` con `cleartextTrafficPermitted="false"`; manifest referencia el archivo.
- [ ] `MainActivity` usa `OkHttpSnapshotRemote(BuildConfig.SNAPSHOT_URL)`; si el remoto falla, la app muestra respaldo/caché (manual).
- [ ] Test-only `requireHttps=false` permite MockWebServer http local sin debilitar producción.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.OkHttpSnapshotRemoteTest" :app:assembleDebug` → PASS/BUILD SUCCESSFUL.  
**Dependencies:** M1.4, M1.8, M1.9.  
**Files likely touched:** `data/OkHttpSnapshotRemote.kt`, `res/xml/network_security_config.xml`, `AndroidManifest.xml`, `MainActivity.kt`, `app/src/test/java/com/modoalerta/app/OkHttpSnapshotRemoteTest.kt`.  
**Estimated scope:** Medium (5 archivos).

**Interfaces:**
```kotlin
class OkHttpSnapshotRemote(
    private val baseUrl: String,
    private val client: OkHttpClient = defaultClient(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val requireHttps: Boolean = true,
) : SnapshotRemote
```
**Steps (TDD):** tests con MockWebServer (`requireHttps=false`): 200 válido, URL solicitada con `v=123`, header no-cache, 404, body 2 MB + 1, timeout con client de 100 ms, base URL http rechazada con `requireHttps=true`; implementar; wiring; commit `feat: fetch remote snapshot over HTTPS with limits`.

---

### Task M2.9: Publicación fail-closed en GitHub Pages + rollback

**Description:** workflows `snapshot.yml` y `rollback.yml` + script de verificación post-deploy; activar Pages (GitHub Actions).

**Acceptance criteria:**
- [ ] `snapshot.yml`: cron `'17 * * * *'` + `workflow_dispatch`; permisos `contents: read`, `pages: write`, `id-token: write`; concurrencia `pages` sin cancelar; jobs build (pytest → build_snapshot → upload-pages-artifact + artifact `snapshot-<run_id>` 30 días) → deploy (`environment: github-pages`) → verify (GET con `?v=<run_id>` + revalidación + comparación de `generated_at`).
- [ ] `rollback.yml`: `workflow_dispatch` con `run_id`; descarga artifact, revalida con `snapshot_gate.py --reference generated_at`, publica en Pages y verifica.
- [ ] `verify_deployed.py --url ... --artifact ... --version ...` con reintentos (6 × 20 s) sale 0 solo si el JSON publicado valida y su `generated_at` coincide con el artefacto.
- [ ] Primer `workflow_dispatch` publica en `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json` y el job verify queda verde; rollback probado con la corrida anterior.

**Verification:** `gh workflow run snapshot.yml`; `gh run watch`; `curl -fsS "https://miravosqueinteresante.github.io/modo-alerta/snapshot.json?v=test"`; ejecutar rollback con el `run_id` previo y verificar.  
**Dependencies:** M2.7, M2.8, repo y Pages configurados.  
**Files likely touched:** `.github/workflows/snapshot.yml`, `.github/workflows/rollback.yml`, `scripts/verify_deployed.py`.  
**Estimated scope:** Medium (3 archivos).

**Steps:**
- [ ] Habilitar Pages: `gh api -X POST repos/miravosqueinteresante/modo-alerta/pages -f build_type=workflow` (o Settings → Pages → Source: GitHub Actions).
- [ ] Crear los 3 archivos; `verify_deployed.py` usa `snapshot_gate.validate_snapshot` con `reference_time = parse(artifact.generated_at)` y compara `generated_at` exacto; reintenta ante 404/caché.
- [ ] Correr workflow y rollback; commit `ci: publish snapshot to GitHub Pages with verification and rollback`.

**Checkpoint C5 — Hito 2:** pytest + Android tests + build verdes; app en dispositivo obtiene snapshot remoto, funciona en modo avión con caché, y con remoto manipulado (inválido/viejo) no reemplaza caché; URL pública verificada y rollback probado; revisión humana antes de M3.

---

## Hito M3 — Titulares de la crisis

### Task M3.1: Parser RSS seguro + allowlist HTTPS + fixtures

**Description:** parseo RSS con `defusedxml`, limpieza de HTML/controles, URLs https con allowlist y upgrade http→https; fixtures reales de ABC y La Nación.

**Acceptance criteria:**
- [ ] `news_sources.json` con los 4 feeds, `allowed_hosts` exactos (`www.abc.com.py`, `www.lanacion.com.py`, `www.npy.com.py`, `www.latribuna.com.py`), keywords/excluidas/categorías.
- [ ] `parse_feed(xml_text, source)` extrae `id` (sha1 12 hex de `source|url`), `title`, `source`, `url` https, `published_at` ISO `-03:00`, `snippet` ≤200 limpio.
- [ ] XML con DTD/entidades → `FeedParseError`; XML malformado → `FeedParseError`; URL `javascript:`/`file:`/`data:`/userinfo/host ajeno/>2048 se descarta; `http://www.lanacion.com.py/...` → `https://...`; snippet con `<script>`/HTML se limpia.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_news_rss_parse.py -q` → PASS.  
**Dependencies:** M2.1.  
**Files likely touched:** `scripts/news_sources.json`, `scripts/sources/news_rss.py`, `scripts/tests/test_news_rss_parse.py`, `scripts/tests/fixtures/rss_abc_2026-12-27.xml`, `scripts/tests/fixtures/rss_lanacion_2026-12-27.xml`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium (fixtures + parser).

**Interfaces:**
```python
class FeedParseError(Exception): ...
def normalize_news_url(raw: str | None, allowed_hosts: set[str]) -> str | None: ...
def sanitize_text(raw: str | None, max_len: int) -> str | None: ...
def parse_feed(xml_text: str, source: dict) -> list[dict]: ...
```
**Steps (TDD):** capturar fixtures reales con `requests.get` (timeout 20 s, UA ModoAlerta); tests de parseo, upgrade https, URLs maliciosas, snippet HTML/script, entidad XML, truncado; implementar con `defusedxml.ElementTree.fromstring(xml_text, forbid_dtd=True, forbid_entities=True)` y extractor `HTMLParser` de stdlib (ignorar contenido de `script`/`style`); commit `feat: add secure RSS feed parser`.

---

### Task M3.2: Filtro temático, puntaje, dedupe y corpus real

**Description:** `select_crisis_items` con normalización sin tildes, coincidencia por límite de palabra, exclusiones, puntaje, dedupe y topes; fixtures NPY/La Tribuna y corpus ≥30 titulares reales.

**Acceptance criteria:**
- [ ] `SEN`/`sen` no matchea “senador”, “presente”; “ruta”/“puerto” solos no alcanzan; boxeo/fútbol/deportes/policial excluidos; crisis reales (“crecida del río”, “lluvias intensas”, “emergencia hidrológica”, “El Niño”, “evacuados”) aceptadas.
- [ ] Acepta si hay ≥1 keyword en título o ≥2 keywords distintas en título+snippet; puntaje `2*título + 1*snippet + recencia` (≤24 h +2, ≤72 h +1); orden score desc, `published_at` desc.
- [ ] Ventana 7 días (no futuro >1 h); dedupe Jaccard ≥0.75; máx. 2 por fuente; máx. 8 total; devuelve 0–8; `corpus_titulares.json` con ≥30 titulares etiquetados y test que los verifica.
- [ ] `parse_feed` funciona con fixtures NPY y La Tribuna.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_news_rss_filter.py -q` → PASS.  
**Dependencies:** M3.1.  
**Files likely touched:** `scripts/sources/news_rss.py`, `scripts/tests/test_news_rss_filter.py`, `scripts/tests/fixtures/corpus_titulares.json`, `scripts/tests/fixtures/rss_npy_2026-12-27.xml`, `scripts/tests/fixtures/rss_latribuna_2026-12-27.xml`, `scripts/tests/fixtures/README.md`.  
**Estimated scope:** Medium-Large (lógica + corpus).

**Interfaces:**
```python
def normalize_text(text: str) -> str: ...
def select_crisis_items(items: list[dict], keywords: list[str], excluded: list[str], excluded_paths: list[str], now: datetime, max_items: int = 8, max_per_source: int = 2) -> list[dict]: ...
```
**Steps (TDD):**
- [ ] Capturar fixtures NPY/La Tribuna; construir `corpus_titulares.json` con ≥30 titulares reales de los 4 feeds etiquetados `{"title","snippet","source","published_at","crisis": true|false}` (incluir explícitamente “Senador presenta…”, “El presente…”, “Ruta 2…”, “Puerto de Asunción…”, boxeo, fútbol, y notas reales de crecida/lluvias).
- [ ] Tests: corpus (cada `crisis=false` no seleccionado; ≥80 % de `crisis=true` seleccionados con los datos del corpus), regresiones de substring, dedupe, topes, ventana, orden, 0 items.
- [ ] Implementar regex con `\b`, normalización NFKD, Jaccard sobre tokens; commit `feat: filter and rank crisis headlines`.

---

### Task M3.3: Orquestación de noticias e integración en snapshot

**Description:** `build_news.py` con fetch por feed, tolerancia a fallos parciales y fallo total; integrar en `build_snapshot.py` y compuerta.

**Acceptance criteria:**
- [ ] `build_news(feeds, now, session=None)` lee cada feed (timeout, UA, máx. 3 MB), tolera 1–3 fallos, devuelve `{generated_at, items}` con 0–8 items, sin `summary`, ids estables.
- [ ] Si los 4 feeds fallan → `AllFeedsFailedError`; `build_snapshot.main` sale 1 y no sobrescribe `--out` ni `--fallback-out`.
- [ ] Compuerta valida `news` presente, 0–8 items, `generated_at`, URLs https y longitudes; snapshot real con feeds vivos guarda 0–8 items.

**Verification:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_build_news.py scripts\tests\test_build_snapshot.py scripts\tests\test_snapshot_gate.py -q` → PASS.  
**Dependencies:** M2.7, M3.1, M3.2.  
**Files likely touched:** `scripts/build_news.py`, `scripts/build_snapshot.py`, `scripts/snapshot_gate.py`, `scripts/tests/test_build_news.py`, `scripts/tests/test_build_snapshot.py`.  
**Estimated scope:** Medium (5 archivos).

**Interfaces:**
```python
class AllFeedsFailedError(Exception): ...
def fetch_news(now: datetime, session: requests.Session | None = None) -> dict: ...  # {generated_at, items}
def build_news_from_texts(feeds_xml: dict[str, str], sources: list[dict], now: datetime) -> dict: ...
```
**Steps (TDD):** tests con fixtures (4 feeds, 1 feed caído, todos caídos); integrar `fetch_news` en `main()`; actualizar gate y tests; commit `feat: integrate extractive news into snapshot pipeline`.

---

### Task M3.4: UI de titulares en la app + URLs seguras

**Description:** `NewsScreen`, tarjeta de titulares con “Ver más” condicional, estado vacío, validación/allowlist de URLs en la app y apertura segura de links; tests Compose y JUnit.

**Acceptance criteria:**
- [ ] `NewsUrl.isSafeNewsUrl`: true solo para `https` + host allowlist + sin userinfo + ≤2048; false para http, javascript, file, data, host ajeno, null.
- [ ] `NewsUrl.openNewsUrl(context, url)` valida y abre `Intent.ACTION_VIEW` en try/catch; devuelve false si no es segura o no hay navegador.
- [ ] Inicio muestra hasta 3 titulares; “Ver más” solo si `items.size > 3`; `NewsScreen` lista 0–8 o “Sin noticias por ahora”; `BackHandler` cierra lista/diálogo; click abre link seguro.
- [ ] Tests `NewsUrlTest` y `HomeScreenTest` (Robolectric) verdes.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` → PASS/BUILD SUCCESSFUL.  
**Dependencies:** M1.8, M3.3.  
**Files likely touched:** `util/NewsUrl.kt`, `ui/NewsScreen.kt`, `ui/HomeScreen.kt`, `MainActivity.kt`, `app/src/test/java/com/modoalerta/app/NewsUrlTest.kt`, `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`.  
**Estimated scope:** Medium-Large (6 archivos).

**Interfaces:**
```kotlin
object NewsUrl {
    val ALLOWED_HOSTS = setOf("www.abc.com.py", "www.lanacion.com.py", "www.npy.com.py", "www.latribuna.com.py")
    fun isSafeNewsUrl(url: String?): Boolean
    fun openNewsUrl(context: Context, url: String?): Boolean
}
@Composable fun NewsScreen(items: List<NewsItem>, onBack: () -> Unit, onOpenUrl: (String) -> Unit)
```
**Steps (TDD):** `NewsUrlTest` (todos los esquemas/hosts/userinfo/longitud); actualizar/extender `HomeScreenTest` (vacío, 5 items → “Ver más” y solo 3 en inicio, `showNews=true` lista completa, click llama callback con URL segura y no con insegura); implementar `NewsUrl`, `NewsScreen`, recortar `HomeScreen`; wiring en `MainActivity`; tests PASS; commit `feat: add crisis headlines screen with safe link handling`.

**Checkpoint C6 — Hito 3:** pipeline completo con noticias reales; `workflow_dispatch` publica snapshot con `news.items` 0–8 y verify verde; app muestra 3 titulares, lista, vacío y links; todos los tests verdes; revisión humana antes de M4.

---

## Hito M4 — Cierre: accesibilidad, CI, release y validación

### Task M4.1: Accesibilidad, edge-to-edge y pulido de UI

**Description:** revisar insets, descripciones, tamaños táctiles, 200 % de fuente y tests de semántica.

**Acceptance criteria:**
- [ ] Contenido dentro de `WindowInsets.safeDrawing`; sin solapamiento con barras/gestos en dispositivo real (targetSdk 37 fuerza edge-to-edge).
- [ ] Chips, botones de refresco/fuentes/“Ver más”/filas de noticias con altura ≥48 dp; `contentDescription` en iconos/escena/estado; decorativos con `null`.
- [ ] Fuente 200 %: nivel, estado, fuente y botones no se cortan (wrap/scroll).
- [ ] Tests de semántica/altura mínima en `HomeScreenTest`; lint sin errores nuevos.

**Verification:** `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → PASS/BUILD SUCCESSFUL; checklist manual TalkBack/200 %.  
**Dependencies:** M3.4.  
**Files likely touched:** `MainActivity.kt`, `ui/HomeScreen.kt`, `ui/NewsScreen.kt`, `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`.  
**Estimated scope:** Medium (4 archivos).

**Steps:** inspeccionar/ajustar padding/insets y semántica; agregar tests `onNodeWithContentDescription(...).assertExists()` y `assertHeightIsAtLeast(48.dp)` para chip y botón “Ver más”; correr lint/tests; probar en dispositivo; commit `fix: improve accessibility and edge-to-edge layout`.

---

### Task M4.2: CI de GitHub Actions + verificador de enlaces de docs

**Description:** workflow de CI para PR/push y script de enlaces locales.

**Acceptance criteria:**
- [ ] `.github/workflows/ci.yml`: en `pull_request` y `push` a `main`; job Python 3.12 (`pip install -r scripts/requirements.txt`, `python -m pytest scripts/tests -q`, `python scripts/check_docs_links.py`); job Android (JDK 21 Temurin, `chmod +x gradlew`, `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`); `gradle/actions/setup-gradle` cache; sin secretos.
- [ ] `check_docs_links.py` verifica enlaces relativos en README y docs (ignora http/mailto/anclas) y falla con lista si falta un archivo; test unitario pasa.
- [ ] CI verde en un PR de prueba.

**Verification:** `python scripts/check_docs_links.py`; `python -m pytest scripts/tests/test_check_docs_links.py -q`; `gh pr checks` verde.  
**Dependencies:** M1.1, M2.1, M3.3, repo creado.  
**Files likely touched:** `.github/workflows/ci.yml`, `scripts/check_docs_links.py`, `scripts/tests/test_check_docs_links.py`.  
**Estimated scope:** Small-Medium (3 archivos).

**Steps:** implementar link checker + test (temp dir con link roto/válido); workflow; abrir PR de prueba y verificar checks; commit `ci: add Android and Python checks plus docs link validation`.

---

### Task M4.3: Release firmado, versionado y notas

**Description:** signing config desde `keystore.properties` (ignorado), build release firmado, verificación de firma/checksum, prueba de actualización y notas de release.

**Acceptance criteria:**
- [ ] `app/build.gradle.kts` lee `keystore.properties` si existe y crea `signingConfigs.release`; `versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1`; `versionName = "1.0.0"`; sin secretos en el repo (`git status` limpio de keystore/properties).
- [ ] `assembleRelease` produce APK firmado; `apksigner verify --print-certs` OK; SHA-256 calculado.
- [ ] Prueba de actualización: instalar release candidate (versionCode 1), construir `-PversionCode=2` con la misma firma, `adb install -r` conserva datos/ubicación.
- [ ] Auditoría de dependencias ejecutada; `docs/release_notes_v1.0.0.md` creado (sin hash; el hash se agrega al cuerpo del GitHub Release).

**Verification:** comandos de `docs/06_release_y_distribucion.md` §3–§4; `apksigner verify --verbose --print-certs ...` → `Verifies`; `git check-ignore keystore.properties` → ignorado.  
**Dependencies:** M1.2, M4.2.  
**Files likely touched:** `app/build.gradle.kts`, `docs/release_notes_v1.0.0.md`, `README.md`.  
**Estimated scope:** Medium (config + docs).

**Steps:** generar keystore local fuera del repo (si no existe) y `keystore.properties`; configurar signing/versionCode; compilar release; verificar firma/hash; prueba de actualización; `pip-audit`/dependencias; escribir notas; commit `chore: configure signed release build`.

---

### Task M4.4: Validación privada, tag v1.0.0 y cierre

**Description:** completar checklist técnico, invitar a 3–5 amigos con el instrumento de `docs/07`, publicar GitHub Release `v1.0.0` con APK + SHA-256, registrar resultados.

**Acceptance criteria:**
- [ ] Checklist técnico de `docs/07_validacion_v1.md` §2 completo en dispositivo real (6 ubicaciones, estados, offline, refresco, titulares, links, TalkBack, 200 %, edge-to-edge, sin permisos extra).
- [ ] Tag anotado `v1.0.0` en `main` y GitHub Release con APK firmado, SHA-256 en el cuerpo, notas y pasos de instalación.
- [ ] `docs/07_validacion_v1.md` con fecha/versión y respuestas registradas por códigos (pueden llegar después del tag; el tag no se bloquea).
- [ ] README actualizado con URL de Release y snapshot; enlace de docs verificado.

**Verification:** `python scripts/check_docs_links.py`; `gh release view v1.0.0`; `curl -fsS https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`; checklist manual firmado en docs/07.  
**Dependencies:** M4.1–M4.3.  
**Files likely touched:** `README.md`, `docs/07_validacion_v1.md`.  
**Estimated scope:** Small (2 docs + operación).

**Steps:** unir PRs de M4; correr CI en `main`; crear tag y Release:
```bash
git tag -a v1.0.0 -m "Modo Alerta v1.0.0"
git push origin v1.0.0
sha=$(sha256sum app/build/outputs/apk/release/app-release.apk | cut -d' ' -f1) # PowerShell: Get-FileHash
gh release create v1.0.0 app/build/outputs/apk/release/app-release.apk \
  --title "Modo Alerta v1.0.0" \
  --notes "$(cat docs/release_notes_v1.0.0.md)\n\nSHA-256: $sha"
```
Enviar invitación y registrar respuestas; commit `docs: record v1.0.0 validation and release`.

---

## Matriz de trazabilidad (spec → tareas)

| Requisito del spec | Tareas |
|---|---|
| Bootstrap/versiones/edge-to-edge base | M1.1, M1.2, M4.1 |
| Contrato snapshot, nulabilidad, sanitización | M1.3, M1.4, M2.7, M2.8 |
| Tema, contraste, fuentes OFL | M1.5, M1.6 |
| ViewModel, selección persistente, navegación booleana, UI | M1.7, M1.8, M1.9, M3.4 |
| Fuentes río SIAGUAPY/DMH/SEN, precedencia y atribución | M2.2, M2.3, M2.4, M2.6 |
| Clima Open-Meteo y ventanas | M2.5, M1.8 |
| Compuerta fail-closed y escritura atómica | M2.7, M3.3 |
| Publicación GitHub Pages, verify, rollback | M2.9 |
| Seguridad red Android | M2.8 |
| RSS seguro, filtro, dedupe, corpus | M3.1, M3.2, M3.3 |
| UI titulares y links seguros | M3.4 |
| Accesibilidad, CI, links | M4.1, M4.2 |
| Release firmado, checksum, actualización | M4.3 |
| Validación amigos, tag, docs | M4.4 |

## Riesgos y mitigaciones (resumen)

| Riesgo | Mitigación |
|---|---|
| Scrape roto publica datos malos | Compuerta fail-closed + escritura atómica + tests de no sobrescritura |
| HTML cambia | Fixtures reales; parser estricto; fallo visible; actualizar parser/fixture en PR |
| Noticias con ruido | Límites de palabra, umbral, corpus real, 0–8, allowlist |
| Snapshot viejo | Workflow horario + verify + banner >3 h + vencimiento de pronóstico |
| Toolchain AGP 9/Kotlin built-in | Versiones oficiales fijadas; fallback Gradle 9.6.0; compilar desde M1.1 |
| Pérdida de keystore | Respaldo fuera del repo; documentado en `06` |
| Baja adopción | Validación no bloqueante; mejoras para v1.1 |
