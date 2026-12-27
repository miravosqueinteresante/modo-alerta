# NERV-9 Cyberpunk Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reemplazar la identidad visual 16 bits por el sistema cyberpunk NERV-9 y la escena pixel por una gráfica de hitos de altura del río, manteniendo intactas todas las secciones y funcionalidades de Modo Alerta.

**Architecture:** Se cambia solo la capa visual (tema, fuentes, componentes HUD, pantalla) y se agrega un campo opcional `river.milestones` al snapshot (mín/máx histórico DMH + actual + ayer derivado). El pipeline Python lo calcula/valida; la app lo consume con fallback seguro. Todos los flujos existentes (ubicaciones, clima, titulares, fuentes, caché/respaldo, refresco, validación) se conservan.

**Tech Stack:** Kotlin + Jetpack Compose (BOM 2026.12.00), AGP 9.5.3, Gradle 9.9.4, fuentes OFL locales (Rajdhani, IBM Plex Sans, IBM Plex Mono), Python 3.10+ (stdlib HTML + pytest), Robolectric + Compose UI Test.

**Spec:** `docs/superpowers/specs/2026-12-27-cyberpunk-redesign-design.md`

## Global Constraints

- Cambio **solo de diseño gráfico/estética**; no es pivot funcional. Se mantienen: 6 ubicaciones, río, clima, titulares (0–8, máx. 2 por fuente), fuentes/diálogo, avisos, caché, respaldo, pull-to-refresh, estados, compuerta fail-closed y contrato de noticias/clima.
- Se elimina toda referencia visual a 16 bits, pixel art, Capi, barco, Silkscreen y Pixelify Sans (app y documentación activa).
- Paleta NERV-9: `bg_deep #05080D`, `bg_panel #0B121B`, `bg_panel_raised #111D2A`, `outline #274257`, `grid #173247`, `ink #E9F2F4`, `ink_muted #93A8B8`, `orange #FF6B1A`, `cyan #45E6FF`, `yellow #FFD43B`, `mint #2EE6A6`, `orange_critical #FF8A1F`, `red #FF3B5C`, `muted_status #93A8B8`.
- Todo texto usa `ink` o `ink_muted`; los colores de estado van en icono/borde y siempre con etiqueta textual. Contraste texto ≥4.5:1, estado ≥3:1. Targets ≥48 dp; `contentDescription`; fuente 200 % sin truncar datos críticos.
- Tipografía: **Rajdhani** (Medium/SemiBold/Bold), **IBM Plex Sans** (Regular/Medium/SemiBold), **IBM Plex Mono** (Regular/Medium/SemiBold), todas OFL, empaquetadas localmente; se eliminan TTF y licencias de Silkscreen/Pixelify.
- `river.milestones` es opcional y compatible hacia atrás: la app no deriva `ayer` si falta; `ayer` solo si `level.observed_at == trend.observed_at`; `actual >= max_historico - 0.005` omite `max_historico` y marca `record = "max_equal" | "new_max"`; el pipeline valida/ordena por altura ascendente.
- No tocar feeds, URLs, noticias, clima, caché, respaldo, permisos ni CI/CD más allá de lo necesario para el rediseño.
- Commits con correo local noreply; sin secretos; sin merges web de GitHub (para no exponer Gmail); release final `v1.1.0`, `versionCode 2`.

## Review Focus

- Snapshot viejo/sin `milestones` (p. ej. fallback embebido de v1.0.0): la app no crashea y muestra punto actual único o `SIN HITOS HISTÓRICOS`; nunca deriva `ayer` en Kotlin.
- `actual == max_historico` o `actual > max_historico`: se omite `max_historico`, etiqueta `HOY = MÁX HISTÓRICO` / `HOY = NUEVO MÁX`, sin que “HOY” quede debajo/encima de un “MÁX” contradictorio.
- Fechas de nivel y tendencia distintas: `ayer` se omite (no se etiqueta como ayer un valor mezclado).
- Chip del header nunca muestra `LIVE` con `CACHE`, `BUNDLED`, `REMOTE` >3 h o `isRefreshing`: `LIVE` / `DESACTUALIZADO` / `CACHÉ` / `RESPALDO` / `SYNC…`.
- Datos con 0/1/2/4 hitos y valores extremos (Ciudad del Este 2.71–33.33 m): escala Y con rango mínimo de 1 m, sin líneas NaN/Infinity ni etiquetas fuera del panel.
- Funcionalidad existente intacta: “Ver más/ABRIR FEED” solo con >3 noticias, empty state, links seguros, offline, retry, selector de 6 ubicaciones, 200 % de fuente y contraste.

---

### Task 1: Milestones en pipeline Python (DMH histórico + merge + gate)

**Files:**
- Modify: `scripts/sources/dmh.py`, `scripts/sources/river_merge.py`, `scripts/snapshot_gate.py`
- Test: `scripts/tests/test_dmh.py`, `scripts/tests/test_river_merge.py`, `scripts/tests/test_snapshot_gate.py`, `scripts/tests/test_build_snapshot.py`

**Interfaces:**
- `dmh.parse_dmh(html) -> dict[str, dict]`: cada estación agrega `min_historical` y `max_historical`, cada uno `{"value_m": float, "observed_at": "YYYY-MM-DD"}` o `None`.
- `river_merge.build_river(...) -> dict | None`: el bloque `river` incluye `"milestones": list[dict]` con ítems `{kind, value_m, observed_at, source}` + `derived` (solo `ayer`) y `record` (solo `actual`), ordenados por `value_m` ascendente.
- `snapshot_gate.validate_snapshot(snapshot, reference_time) -> list[str]`: valida `milestones` solo si está presente.

- [ ] **Step 1:** tests DMH: el fixture real debe devolver para Pilar `min_historical == {"value_m": -0.49, "observed_at": "1944-10-06"}` y `max_historical == {"value_m": 10.05, "observed_at": "1983-05-29"}`; para Asunción `max_historical.value_m == 9.17` y `observed_at == "2026-12-27"`; para Ciudad del Este `33.33 / 2026-12-23`; probar además `None` cuando la columna no matchea.
- [ ] **Step 2:** tests merge: Pilar 4 hitos ordenados `min(-0.49,1944), ayer(9.25,2026-12-26,derived), actual(9.37,2026-12-27,SIAGUAPY), max(10.05,1983)`; Asunción sin `max_historico` y `actual.record == "max_equal"`; un caso `actual > max` da `record == "new_max"`; si `level.observed_at != trend.observed_at` no hay `ayer`; si faltan históricos hay solo `actual`/`ayer`; Asunción `ayer.value_m == 9.09`.
- [ ] **Step 3:** tests gate: aceptar snapshot con milestones válidos; rechazar `record` junto a `max_historico`, `kind` duplicado, `ayer` sin `derived` o `record` en `ayer`, `actual` que no coincide con `level`, valor fuera de rango y lista >6; snapshot sin `milestones` sigue pasando.
- [ ] **Step 4:** actualizar `test_build_snapshot.py` para verificar que el snapshot real construido con fixtures contiene `milestones` en las 6 ubicaciones.
- [ ] **Step 5:** implementar parseo DMH (`([+-]?\d+(?:[.,]\d+)?)\s*m\s*-->\s*(\d{2}-\d{2}-\d{4})`), `_build_milestones(level, trend, dmh_row)` en `river_merge.py` y `_validate_milestones` en `snapshot_gate.py`.
- [ ] **Step 6:** `scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q` → PASS; commit `feat: add river milestones from DMH history`.

---

### Task 2: Modelos/parser Android de `milestones`

**Files:**
- Modify: `app/src/main/java/com/modoalerta/app/data/SnapshotModels.kt`, `SnapshotParser.kt`
- Test: `app/src/test/java/com/modoalerta/app/SnapshotParserTest.kt`, `app/src/test/resources/snapshot_valid.json`

**Interfaces:**
- `RiverInfo(station, level, trend, milestones: List<RiverMilestone> = emptyList())`
- `@Serializable data class RiverMilestone(val kind: String = "", @SerialName("value_m") val valueM: Double? = null, @SerialName("observed_at") val observedAt: String? = null, val source: String? = null, val derived: Boolean = false, val record: String? = null)`

- [ ] **Step 1:** actualizar `snapshot_valid.json` con `milestones` válidos para Asunción (ej. `ayer 9.09`, `actual 9.17 record max_equal`, `min -1.61 2024-11-02`) y test de parseo: `milestones.size == 3`, `kind`, `record`, `derived`.
- [ ] **Step 2:** tests de sanitización: kind inválido se descarta; `value_m` fuera de rango se descarta; `observed_at` inválida se descarta; `record` inválido → null; `derived` false en no-ayer; si `record` presente se elimina `max_historico`; snapshot sin `milestones` → lista vacía (compatibilidad).
- [ ] **Step 3:** implementar sanitización en `SnapshotParser.sanitizeRiver` (mantener orden de entrada; máximo 6; sin duplicados de `kind`), correr `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.SnapshotParserTest"` → PASS; commit `feat: parse optional river milestones`.

---

### Task 3: Tema NERV-9, fuentes OFL y contraste

**Files:**
- Modify: `app/src/main/java/com/modoalerta/app/ui/theme/Color.kt`, `Type.kt`, `Theme.kt`, `app/src/main/res/values/themes.xml`
- Delete: `app/src/main/res/font/silkscreen_regular.ttf`, `pixelify_sans_regular.ttf`, `docs/licenses/OFL-Silkscreen.txt`, `OFL-PixelifySans.txt`
- Create: `app/src/main/res/font/{rajdhani_medium,rajdhani_semibold,rajdhani_bold,ibm_plex_sans_regular,ibm_plex_sans_medium,ibm_plex_sans_semibold,ibm_plex_mono_regular,ibm_plex_mono_medium,ibm_plex_mono_semibold}.ttf`, `docs/licenses/OFL-Rajdhani.txt`, `OFL-IBMPlexSans.txt`, `OFL-IBMPlexMono.txt`
- Test: `app/src/test/java/com/modoalerta/app/ThemeContrastTest.kt`

**Interfaces:**
- `ModoAlertaPalette` / `ModoAlertaColors` con tokens del §4.1 del spec (BgDeep, BgPanel, BgPanelRaised, Outline, Grid, Ink, InkMuted, Orange, Cyan, Yellow, Mint, OrangeCritical, Red, MutedStatus).
- `ModoAlertaTypography` con Rajdhani (display/headline/title/labelLarge), IBM Plex Sans (body), IBM Plex Mono (labels/mono); `ModoAlertaShapes`; `ModoAlertaTheme` con `darkColorScheme` NERV-9.

- [ ] **Step 1:** escribir `ThemeContrastTest`: `ink`/`inkMuted` ≥4.5 sobre los 3 fondos; `orange/cyan/yellow/mint/orangeCritical/red/mutedStatus` ≥4.5 sobre los 3 fondos; paleta contiene 14 tokens únicos. Correr test → FAIL por tokens viejos.
- [ ] **Step 2:** descargar fuentes y licencias OFL (Rajdhani desde `google/fonts/ofl/rajdhani`, IBM Plex Sans desde `IBM/plex` estáticos, IBM Plex Mono desde `google/fonts/ofl/ibmplexmono`); borrar fuentes/licencias viejas; actualizar `themes.xml` a `#05080D`.
- [ ] **Step 3:** reescribir `Color.kt`, `Type.kt`, `Theme.kt`; compilar y correr `ThemeContrastTest` → PASS; commit `feat: replace 16-bit theme with NERV-9 palette and fonts`.

---

### Task 4: Modelo de gráfica, estado del header y componentes HUD

**Files:**
- Create: `app/src/main/java/com/modoalerta/app/ui/components/HudComponents.kt` (`HudPanel`, `HudButton`, `StatusChip`, `HudBackground`, `HazardStripe`, `HudPanelShape`)
- Create: `app/src/main/java/com/modoalerta/app/ui/chart/RiverChartModel.kt`
- Create: `app/src/main/java/com/modoalerta/app/ui/DataStatus.kt`
- Test: `app/src/test/java/com/modoalerta/app/RiverChartModelTest.kt`, `DataStatusTest.kt`

**Interfaces:**
- `enum class MilestoneKind { MIN_HISTORICO, AYER, ACTUAL, MAX_HISTORICO }`
- `data class RiverChartPoint(val kind: MilestoneKind, val valueM: Double, val observedAt: String, val dateLabel: String, val label: String, val isCurrent: Boolean, val isDerived: Boolean, val record: String?)`
- `data class RiverChartData(val points: List<RiverChartPoint>, val yMin: Double, val yMax: Double, val rangeM: Double)`
- `fun buildRiverChartData(milestones: List<RiverMilestone>, fallbackLevelM: Double? = null, fallbackObservedAt: String? = null): RiverChartData?`
- `enum class DataChipState { LIVE, STALE, CACHE, BUNDLED, SYNC }`; `fun dataChipState(origin: SnapshotOrigin?, ageMillis: Long?, isRefreshing: Boolean): DataChipState`; `fun dataChipLabel(state): String` (`LIVE`, `DESACTUALIZADO`, `CACHÉ`, `RESPALDO`, `SYNC…`).
- `@Composable fun HudPanel(label: String, index: String? = null, accent: Color = Orange, warningStripe: Boolean = false, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)`; `@Composable fun HudButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Color = Orange)`; `@Composable fun StatusChip(status: String?)`; `@Composable fun HudBackground(modifier: Modifier = Modifier)`.

- [ ] **Step 1:** tests `RiverChartModelTest`: ordena por altura; etiquetas `MÍN`, `AYER*`, `HOY`, `MÁX`; `record=max_equal` → `HOY = MÁX HISTÓRICO`; `record=new_max` → `HOY = NUEVO MÁX`; si hay `record` no aparece `max_historico`; sin milestones y con `fallbackLevelM=9.17` devuelve 1 punto `HOY`; sin nada devuelve null; rango Y mínimo 1 m + padding 15 %; fechas `dd/MM/yy`. Correr → FAIL.
- [ ] **Step 2:** tests `DataStatusTest`: REMOTE 1h→LIVE, REMOTE 4h→STALE, CACHE→CACHE, BUNDLED→BUNDLED, refreshing→SYNC; nunca LIVE con CACHE/BUNDLED/STALE. Correr → FAIL.
- [ ] **Step 3:** implementar `RiverChartModel.kt`, `DataStatus.kt`, `HudComponents.kt` (panel con `GenericShape` biselado, borde, línea de acento, cabecera mono, ticks; fondo con gradiente+retícula+scanlines; botón HUD con `heightIn(min=48.dp)`).
- [ ] **Step 4:** `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.RiverChartModelTest" --tests "com.modoalerta.app.DataStatusTest"` → PASS; commit `feat: add NERV-9 HUD components and chart model`.

---

### Task 5: `RiverMilestoneChart` en Compose

**Files:**
- Create: `app/src/main/java/com/modoalerta/app/ui/components/RiverMilestoneChart.kt`
- Test: `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt` (casos de gráfica) o `RiverMilestoneChartTest.kt`

**Interfaces:**
- `@Composable fun RiverMilestoneChart(river: RiverInfo?, modifier: Modifier = Modifier)`; si `river == null` no se llama; si no hay puntos dibuja `SIN HITOS HISTÓRICOS`.
- `contentDescription` comienza con `"Perfil de altura"` e incluye valores/fechas de todos los hitos.

- [ ] **Step 1:** escribir tests Robolectric/Compose: con 4 hitos aparece nodo con descripción `Perfil de altura` y texto `HOY`/`AYER*`/fechas; con `record=max_equal` descripción contiene `HOY = MÁX HISTÓRICO`; sin `milestones` y con nivel muestra `Perfil de altura` de 1 punto; sin nivel muestra `SIN HITOS HISTÓRICOS`. Correr → FAIL.
- [ ] **Step 2:** implementar Canvas: escala Y con `data.yMin/yMax`, grid + etiquetas Y mono, puntos equidistantes, línea cian con glow, punto actual con halo naranja animado (respetar animación del sistema/`ANIMATOR_DURATION_SCALE`; si está desactivada, halo estático), etiquetas valor+fecha, `drawText` con `TextMeasurer` o etiquetas Compose; semántica completa; `max` omitido si `record`.
- [ ] **Step 3:** `.\gradlew.bat :app:testDebugUnitTest --tests "com.modoalerta.app.*Chart*"` → PASS; commit `feat: add river milestone chart`.

---

### Task 6: Pantalla NERV-9, titulares, fuentes y limpieza pixel

**Files:**
- Modify: `app/src/main/java/com/modoalerta/app/ui/HomeScreen.kt`, `ui/NewsScreen.kt`, `MainActivity.kt`, `ui/Formatters.kt`
- Delete: `app/src/main/java/com/modoalerta/app/ui/components/PixelScene.kt`, `util/PixelSprites.kt`, `app/src/test/java/com/modoalerta/app/PixelSceneMappingTest.kt`
- Test: `app/src/test/java/com/modoalerta/app/HomeScreenTest.kt`, `FormattersTest.kt`

- [ ] **Step 1:** actualizar `HomeScreenTest` a los textos/estados NERV-9: `MODO ALERTA`, subtítulo, chip `LIVE`/`CACHÉ`, `SYS//RÍO`, nivel, `Desastre`, `NIVEL: SIAGUAPY`, `TENDENCIA: DMH`, `Perfil de altura`, `SIN TITULARES`, `ABRIR FEED` solo con >3, `TITULARES DE LA CRISIS`, `VOLVER`, `FUENTES Y AVISOS`, `CERRAR`, `SIN ENLACE`/`REINTENTAR`, `INICIALIZANDO SNAPSHOT…`, targets ≥48 dp y descripción de gráfica. Correr → FAIL.
- [ ] **Step 2:** reescribir `HomeScreen.kt` manteniendo exactamente callbacks, `BackHandler`, `PullToRefreshBox`, selector 6 ubicaciones, estados y diálogo; hero `HudPanel("SYS//RÍO", "01", Orange, warningStripe)` con `RiverMilestoneChart`; `CLIMA//OPEN-METEO` (02, Cyan) con lluvia/máx/mín; `CRISIS//FEED` (03, Yellow) con titulares; banda de frescura y pie; header con chip de estado (`DataStatus`); `HudBackground` + `Scaffold` transparente + `WindowInsets.safeDrawing`; loading/error rediseñados.
- [ ] **Step 3:** reescribir `NewsScreen.kt`/`NewsItemRow` al lenguaje NERV-9 (mono para fuente/tiempo, `VOLVER`, safe URL intacto); `MainActivity` usa tema y `HudBackground`; `Formatters` conserva lógica y agrega helpers visuales solo si hacen falta (no cambiar reglas de negocio).
- [ ] **Step 4:** borrar `PixelScene.kt`, `PixelSprites.kt` y `PixelSceneMappingTest.kt`; verificar que no queden referencias a `Pixel`, `Capi`, `16 bits`, `Silkscreen`, `Pixelify` en `app/`.
- [ ] **Step 5:** `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → PASS/BUILD SUCCESSFUL; commit `feat: redesign app screens with NERV-9 HUD`.

---

### Task 7: Documentación y assets

**Files:**
- Rename: `docs/03_identidad_visual_16bit.md` → `docs/03_identidad_visual_cyberpunk.md`
- Create: `docs/08_referencias_diseno_cyberpunk.md`, `docs/decisions/ADR-008-identidad-visual-cyberpunk.md`, `docs/release_notes_v1.1.0.md`
- Modify: `README.md`, `docs/00_contexto_y_decision.md`, `docs/01_fuentes_datos.md`, `docs/02_arquitectura_tecnica.md`, `docs/04_auditoria_proyecto.md`, `docs/05_flujo_trabajo_github.md`, `docs/07_validacion_v1.md`, `docs/decisions/README.md`, `docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md`, `docs/superpowers/plans/2026-12-27-modo-alerta-v1.md`, `docs/release_notes_v1.0.0.md`

- [ ] **Step 1:** reescribir `docs/03_identidad_visual_cyberpunk.md` con identidad NERV-9, paleta/contraste, tipografía, paneles, gráfica, accesibilidad, assets y reglas de producción; crear `docs/08_referencias_diseno_cyberpunk.md` con investigación/enlaces; ADR-008.
- [ ] **Step 2:** reemplazar referencias activas a 16 bits/pixel/Capi/tipografías viejas en README y docs; actualizar spec §9 y arquitectura (contrato `milestones`, fuentes, sin escena pixel); actualizar `docs/05`/`07` y release notes v1.1.0 (sin publicar aún hash).
- [ ] **Step 3:** `scripts\.venv\Scripts\python.exe scripts\check_docs_links.py` y `git grep` de términos viejos en docs activas → sin referencias activas (solo histórico de auditoría/release v1.0.0 si corresponde); commit `docs: reorient visual identity and docs to NERV-9`.

---

### Task 8: Verificación, snapshot con hitos y release v1.1.0

**Files:**
- Modify: `app/src/main/assets/fallback_snapshot.json`, `docs/release_notes_v1.1.0.md`, `docs/07_validacion_v1.md`, `README.md`
- Opcional: `scripts/tests/` ya cubierto.

- [ ] **Step 1:** correr pipeline en vivo `python scripts/build_snapshot.py --out build/snapshot.json --fallback-out app/src/main/assets/fallback_snapshot.json` (si Open-Meteo responde 429, reintentar más tarde y conservar snapshot previo; no forzar) y verificar `river.milestones` en 6 ubicaciones con `snapshot_gate.py`.
- [ ] **Step 2:** builds/tests completos: `pytest scripts/tests -q`, `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` (con `-PversionCode=2`, `versionName 1.1.0`); instalar en dispositivo Android 16 y verificar visualmente: tipografía legible, paneles HUD, gráfica de hitos, 6 ubicaciones, clima, titulares/“ABRIR FEED”, fuentes, offline/caché/respaldo, fuente 200 %, sin crashes.
- [ ] **Step 3:** actualizar `docs/07` con verificación del rediseño; `git commit`; abrir PR y verificar CI en verde; merge local con noreply y push a `main` (sin merge web para no exponer Gmail).
- [ ] **Step 4:** publicar release `v1.1.0` firmado con APK, SHA-256 y notas; push tag; actualizar README/docs con enlace al release; verificar snapshot en vivo, release asset y CI de `main`.

---

## Verificación final

- `scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q` → todos verdes.
- `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → PASS / BUILD SUCCESSFUL.
- `scripts\.venv\Scripts\python.exe scripts\check_docs_links.py` → OK.
- Snapshot en vivo con `milestones` y compuerta OK; APK `v1.1.0` firmado y verificado en teléfono.
