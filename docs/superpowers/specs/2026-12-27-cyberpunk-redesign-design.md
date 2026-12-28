# Modo Alerta — Rediseño visual Cyberpunk “NERV-9” (v1.1.0)

**Fecha:** 27/12/2026  
**Estado:** documento de diseño para aprobación; enfoque **A (NERV-9)** elegido por el autor.  
**Alcance:** cambio de **diseño gráfico, estética y tipografía**. No es un pivot funcional: se mantienen todas las secciones, fuentes, caché, offline, noticias, avisos, validación y flujos existentes.

> **Actualización v1.2.0 (27/12/2026):** la gráfica de hitos y el panel de clima fueron reemplazados por el diseño riel+detalle y el clima orientado a lluvia descritos en [`2026-12-27-v1.2-datos-lluvia-grafica-design.md`](2026-12-27-v1.2-datos-lluvia-grafica-design.md) y ADR-009. Las secciones §5 y §6 de este documento quedan como referencia histórica de v1.1.0.

---

## 1. Intención

Reemplazar la identidad 16 bits/pixel art (paleta, tipografías pixel, escena de Capi/baliza) por una identidad **cyberpunk de HUD táctico**, legible y con jerarquía clara, inspirada en:

- **Neon Genesis Evangelion (NERV/MAGI):** paneles de comando, naranja de peligro sobre negro, etiquetas técnicas condensadas, franjas de advertencia, lecturas numéricas grandes, retículas.
- **Ghost in the Shell (Section 9):** terminal fósforo/cian, líneas finas, retículas, datos monoespaciados, translucidez sutil.
- **Cyberpunk 2077 (Night City):** energía de neón contenida, paneles con cortes diagonales, scanlines/glitch muy sutiles, amarillo ácido solo como acento de foco.

**Regla de oro:** el HUD es la identidad; la legibilidad y el dato mandan. Nada decorativo compite con nivel, estado, fuente u hora.

**Qué recuerda el usuario:** un tablero de monitoreo fluvial de noche, con un **perfil de altura del río** que muestra dónde está hoy respecto de sus hitos históricos, con el estado actual encendido en naranja/cian.

---

## 2. Objetivos y no objetivos

**Objetivos**

1. Reemplazar toda la estética 16 bits por el sistema visual NERV-9 (tokens, tipografía, paneles, iconografía, fondos, movimiento).
2. Reemplazar la escena pixel/Capi por una **gráfica de líneas de hitos de altura del río** con fechas y énfasis en el estado actual.
3. Mejorar la legibilidad: fuentes sans/mono profesionales, tamaños mínimos, contraste ≥4.5:1 en texto, escalado 200 %.
4. Mantener intactas todas las secciones y comportamientos: ubicaciones, río, clima, titulares, fuentes, avisos, caché, respaldo offline, pull-to-refresh, estados de error/vacío, validación.
5. Actualizar documentación, assets de fuentes OFL y release `v1.1.0`.

**No objetivos**

- No agregar notificaciones, mapas, historial navegable, cuentas, analytics ni nuevas fuentes.
- No cambiar las reglas de negocio, la compuerta fail-closed, los feeds ni el contrato de noticias/clima.
- No rediseñar flujos de navegación ni renombrar la app (sigue **Modo Alerta**).
- No usar assets, logos ni fuentes propietarias de los juegos/animes de referencia.

**Cambio de datos mínimo e imprescindible para la gráfica**

Se agrega al snapshot un bloque **opcional** `river.milestones` (compatible hacia atrás) con los hitos históricos que DMH ya publica en su tabla (mínimo y máximo histórico con fecha). No es una sección nueva ni un cambio de fuentes; es el dato que alimenta la gráfica aprobada. Toda la derivación (incluido `ayer`) vive en el pipeline; si un snapshot viejo no trae `milestones`, la app **no deriva nada**: dibuja solo el punto `actual` si hay `river.level` (sin línea) o muestra `SIN HITOS HISTÓRICOS` si no hay nivel.

---

## 3. Enfoques considerados

| Enfoque | Veredicto |
|---|---|
| **A. NERV-9 · Protocolo Crítico** | **Elegido.** Naranja de peligro NERV + cian fósforo GitS + negro grafito; paneles técnicos con esquinas recortadas; tipografía Rajdhani/IBM Plex; máximo contraste y urgencia sin saturación. |
| **B. Night City · Señal Nocturna** | Descartado: amarillo ácido + magenta + glitch/neón; más reconocible como Cyberpunk 2077 pero con riesgo de ruido y sobrecarga visual (el propio HUD del juego es criticado por eso). |
| **C. Section 9 · Terminal Fantasma** | Descartado como dirección principal: negro-verde fósforo + terminal minimalista; muy legible pero menos energético para “alerta”; su paleta de datos se incorpora como acento cian. |

**Referencias de investigación:** [Cyberpunk 2077 UX/UI Critique](https://interfaceingame.com/articles/cyberpunk-2077-ux-ui-critique/), [Fonts In Use — Cyberpunk 2077](https://fontsinuse.com/uses/60926/cyberpunk-2077-video-game), [UX Analysis of Cyberpunk 2077's HUD](https://prototypr.io/post/a-ux-analysis-of-cyberpunk-2077s-hud), [Peiran Tan — Neon Genesis Evangelion](https://peirantan.com/blog/neon-genesis-evangelion/), [HUDS+GUIS — Ghost in the Shell](https://www.hudsandguis.com/home/2017/4/17/ghostintheshell-fui), [Sci-fi Interfaces — Ghost in the Shell](https://scifiinterfaces.com/2013/08/26/report-card-ghost-in-the-shell/).

---

## 4. Dirección visual NERV-9

### 4.1 Paleta (tokens)

| Token | Hex | Uso |
|---|---|---|
| `bg_deep` | `#05080D` | Fondo base |
| `bg_panel` | `#0B121B` | Paneles |
| `bg_panel_raised` | `#111D2A` | Panel elevado / selección / modal |
| `outline` | `#274257` | Bordes estructurales (no texto) |
| `grid` | `#173247` | Retícula/scanline de fondo (decorativo) |
| `ink` | `#E9F2F4` | Todo el texto principal |
| `ink_muted` | `#93A8B8` | Texto secundario, fuentes, fechas |
| `orange` | `#FF6B1A` | Acento de marca/actual: ticks, etiqueta de sección, halo del punto actual, CTA primaria |
| `cyan` | `#45E6FF` | Dato vivo: línea de la gráfica, valores en vivo, foco |
| `yellow` | `#FFD43B` | Foco/selección y estado alerta |
| `mint` | `#2EE6A6` | Estado normal |
| `orange_critical` | `#FF8A1F` | Estado crítico (siempre con icono + etiqueta `ink`) |
| `red` | `#FF3B5C` | Estado desastre / error |
| `muted_status` | `#93A8B8` | Estado `sin_dato` |

**Semántica de color (no negociable):**

- **Texto** siempre `ink` o `ink_muted`; nunca texto en color de estado.
- Los colores de estado se usan en borde/icono/barra y siempre acompañados de etiqueta textual (`Normal`, `Alerta`, `Crítico`, `Desastre`, `Sin dato`).
- `red` se reserva para desastre/error; `orange` es marca/actual; `cyan` es dato/gráfica; `yellow` es foco/alerta.
- No se usan degradados sobre texto; los glows solo existen detrás de la gráfica/punto actual y con opacidad baja.
- Contraste verificado: `ink` 17.64/16.54/14.98 y `ink_muted` 8.15/7.64/6.92 sobre `bg_deep`/`bg_panel`/`bg_panel_raised`; tokens de estado ≥4.8:1 sobre los tres fondos. `outline` y `grid` son decorativos (no texto).

### 4.2 Tipografía (reemplaza Silkscreen y Pixelify Sans)

| Rol | Familia | Pesos | Archivos (`res/font/`) |
|---|---|---|---|
| Display, títulos, etiquetas, números grandes | **Rajdhani** (OFL) | Medium 500, SemiBold 600, Bold 700 | `rajdhani_medium.ttf`, `rajdhani_semibold.ttf`, `rajdhani_bold.ttf` |
| Texto corrido, noticias, descripciones | **IBM Plex Sans** (OFL) | Regular 400, Medium 500, SemiBold 600 | `ibm_plex_sans_regular.ttf`, `ibm_plex_sans_medium.ttf`, `ibm_plex_sans_semibold.ttf` |
| Telemetría, fuentes, fechas, ejes, etiquetas técnicas | **IBM Plex Mono** (OFL) | Regular 400, Medium 500, SemiBold 600 | `ibm_plex_mono_regular.ttf`, `ibm_plex_mono_medium.ttf`, `ibm_plex_mono_semibold.ttf` |

- Licencias OFL en `docs/licenses/` (se eliminan las licencias de Silkscreen/Pixelify y sus TTF).
- **Escala mínima:** número héroe 56–64 sp; título de panel 16–20 sp; cuerpo 15–16 sp; etiquetas 12–13 sp; fuentes/fechas 12 sp. Nada de párrafos en mayúsculas; mayúsculas solo en etiquetas técnicas cortas (`SYS//RÍO`, `CLIMA`, `CRISIS//FEED`).
- Números con `fontFeatureSettings = "tnum"` donde aplique.
- Interlineado ≥1.25; probar 200 % de escala sin truncar nivel, estado ni fuente.

### 4.3 Formas, paneles y atmósfera

- **Panel HUD (`HudPanel`):** rectángulo con **esquina superior derecha y esquina inferior izquierda recortadas** (bisel de 10–12 dp, `GenericShape`), borde de 1 dp `outline`, fondo `bg_panel` con leve translucidez, línea de acento superior de 2 dp (color según rol: `orange` para río/héroe, `cyan` para clima/datos, `yellow` para crisis).
- **Cabecera de panel:** etiqueta monoespaciada a la izquierda (`SYS//RÍO`, `CLIMA//OPEN-METEO`, `CRISIS//FEED`), código/índice a la derecha (`01`, `02`, `03`) y ticks de esquina; opcional franja de advertencia diagonal solo cuando el estado es crítico/desastre.
- **Fondo:** `bg_deep` con retícula tenue (líneas cada 32 dp, alpha ~8 %) y scanlines horizontales muy suaves (alpha ~4–6 %); una viñeta/glow radial apenas perceptible detrás del héroe. Nada de animación de fondo.
- **Firma visual:** hero con número enorme + gráfica de línea cian con punto actual naranja pulsante; cabeceras monoespaciadas; paneles biselados; sin mascota, sin barco, sin pixel art.
- **Iconografía:** glifos geométricos propios simples (triángulos, barras, retícula) dibujados en Compose/Canvas o vectores propios; sin emojis ni iconos Material genéricos como lenguaje principal.
- **Movimiento:** una sola animación orquestada: trazado de la línea de la gráfica + pulso lento del punto actual (1.2–1.8 s), y transición corta al cambiar de ubicación (200–250 ms). Respetar escala de animación del sistema/reducir movimiento.

### 4.4 Estructura de la pantalla principal (secciones existentes, orden mantenido)

1. **Header HUD:** `MODO ALERTA` + subtítulo `MONITOR FLUVIAL // PY` + chip de estado de datos + botón `FUENTES` (48 dp). El chip **nunca** dice `LIVE` si los datos no son remotos y frescos; se deriva del estado existente (`origin`, `ageMillis`, `isRefreshing`):
   - `REMOTE` con edad ≤3 h y sin refresco en curso → `● LIVE` (punto cian).
   - `REMOTE` con edad >3 h → `◌ DESACTUALIZADO` (punto amarillo).
   - `CACHE` → `◌ CACHÉ` (punto `ink_muted`).
   - `BUNDLED` → `◌ RESPALDO` (punto naranja).
   - `isRefreshing = true` (cualquier origen) → `◌ SYNC…` (punto cian), vuelve al estado que corresponda al terminar.
   El chip es solo estado visual: no cambia la lógica de frescura ni la banda de origen existente.
2. **Selector de ubicación:** tabs/nodos horizontales monoespaciados; seleccionado con borde naranja, corchetes `[ ]` y fondo `bg_panel_raised`; 48 dp de alto.
3. **Panel héroe — `SYS//RÍO`:** reemplaza la escena pixel.
   - Cabecera: estación + río, chip de estado.
   - Nivel actual enorme (Rajdhani Bold, `ink`), flecha/tendencia (`▲ +8 cm / 24 H`) y estado en chip con icono+borde+texto.
   - **Gráfica `RiverMilestoneChart`** (ver §5).
   - Atribuciones separadas: `NIVEL: SIAGUAPY · 27/12` y `TENDENCIA: DMH · 27/12`; nota “Estado oficial de 4 niveles no publicado” cuando aplica.
4. **Panel `CLIMA//OPEN-METEO`:** temperatura grande, condición, lluvia 3 h/24 h en barras/medidores HUD, máx/mín, `MODELADO 27/12 19:00` y aviso `PRONÓSTICO VENCIDO` si corresponde.
5. **Panel `CRISIS//FEED`:** hasta 3 titulares con fuente + hace cuánto, botón `ABRIR FEED` solo si hay >3; estado vacío `SIN TITULARES`.
6. **Banda de frescura/estado:** `ACTUALIZADO HACE X` / `DATOS GUARDADOS` / `DATOS DE RESPALDO` / `DESACTUALIZADO` + botón `ACTUALIZAR` (48 dp).
7. **Pie:** fuentes y `NO ES ALERTA OFICIAL · DMH/SEN`.

Las pantallas **Titulares** y **Fuentes** mantienen su contenido y comportamiento; se restilan con el mismo lenguaje (lista terminal, modal HUD). Estados Loading/Error se rediseñan como `INICIALIZANDO SNAPSHOT…` / `SIN ENLACE` con botón `REINTENTAR`.

---

## 5. Gráfica de hitos del río (`RiverMilestoneChart`)

### 5.1 Datos

Se agrega al snapshot (schema v1, campo **opcional** para compatibilidad):

```json
"river": {
  "station": "Pilar",
  "level": { "...": "sin cambios" },
  "trend": { "...": "sin cambios" },
  "milestones": [
    {"kind": "min_historico", "value_m": -0.49, "observed_at": "1944-10-06", "source": "DMH"},
    {"kind": "ayer", "value_m": 9.25, "observed_at": "2026-12-26", "source": "DMH", "derived": true},
    {"kind": "actual", "value_m": 9.37, "observed_at": "2026-12-27", "source": "SIAGUAPY"},
    {"kind": "max_historico", "value_m": 10.05, "observed_at": "1983-05-29", "source": "DMH"}
  ]
}
```

- `kind` ∈ `{min_historico, ayer, actual, max_historico}`. Campos comunes: `value_m`, `observed_at` (ISO), `source`; opcionales: `derived` (solo `ayer`) y `record` (solo `actual`).
- **`min_historico` / `max_historico`:** se parsean de las columnas `Mínimo Histórico - Fecha` y `Máximo Histórico - Fecha` de DMH convencional (valor en metros + fecha ISO).
- **`actual`:** `level.value_m` + `level.observed_at` + `level.source`. Si `actual` **iguala o supera** el `max_historico` de DMH (tolerancia 0,005 m para comparar), el pipeline **omite** `max_historico` y agrega `"record": "max_equal"` (igual) o `"record": "new_max"` (supera). Así el perfil nunca muestra “HOY” por encima de “MÁX HISTÓRICO”. Si `max_historico` tiene la misma fecha que `actual` pero un valor mayor, se conservan ambos puntos (son lecturas válidas de fuentes distintas, cada una con su fecha).
- **`ayer` (derivado):** solo se genera si `level` y `trend` existen **y `level.observed_at == trend.observed_at`** (misma fecha de observación). Valor = `level.value_m - trend.change_cm / 100`; fecha = `level.observed_at - 1 día`; `source` = fuente de tendencia (DMH/SEN); `derived: true`. Si las fechas no coinciden o falta alguno, se omite (no se inventa “ayer” con fechas mezcladas). Se etiqueta en la UI como `AYER*` con nota `*según variación 24 h`.
- **Orden:** el pipeline entrega los hitos y la app los ordena por **altura ascendente** para dibujar un perfil `mín → ayer → actual → máx`; cada punto lleva su fecha. El punto `actual` siempre se enfatiza y su etiqueta depende de `record`: `HOY` (normal), `HOY = MÁX HISTÓRICO` (`max_equal`) o `HOY = NUEVO MÁX` (`new_max`).
- Si `milestones` falta: la app no deriva nada; si existe `river.level`, dibuja solo el punto actual sin línea; si no, muestra `SIN HITOS HISTÓRICOS`. Si viene con 1 punto, mismo criterio: punto único o mensaje. Nunca se inventan valores.
- La compuerta valida si `milestones` está presente: lista 1–6, `kind` permitido, sin `kind` duplicados (excepto ninguno), `value_m` finito en `[-5, 45]`, fecha ISO, `actual` coherente con `level.value_m` y `level.observed_at`, `derived` booleano solo en `ayer`, `record` ∈ `{max_equal, new_max}` solo en `actual`, y que si hay `record` no exista `max_historico`. Si `milestones` está ausente no falla (compatibilidad con snapshots viejos).

### 5.2 Visualización

- Lienzo Compose `Canvas` de ~190–220 dp de alto, fondo `bg_panel`, retícula horizontal tenue en `grid` (4–5 líneas) y etiquetas de eje Y en IBM Plex Mono 11–12 sp (`ink_muted`), con unidad `m`.
- Escala Y: `min - padding` a `max + padding` (padding 15 % del rango; rango mínimo 1 m para evitar líneas planas).
- Puntos equidistantes en X (categorías, no tiempo proporcional) para que fechas de 1944 y 2026 sean legibles; cada punto: círculo/rombo cian, etiqueta de valor + fecha debajo/arriba alternada para evitar solapamientos.
- **Punto actual:** halo naranja pulsante (radio animado 1.2–1.8 s), núcleo `orange`, etiqueta grande `9,37 m · HOY 27/12` (o `HOY = MÁX HISTÓRICO` / `HOY = NUEVO MÁX` según `record`) en `ink`/`orange`; anillo exterior con color de estado. Si hay `record`, el punto `max_historico` no se dibuja (el pipeline ya lo omitió).
- Línea: `cyan` 2.5 dp con glow suave (segundo trazo alpha 20 % 6 dp); segmento hasta el actual más brillante; sin relleno o relleno vertical muy sutil (alpha 8 %).
- **Accesibilidad:** `contentDescription` completa, p. ej. `Perfil de altura de Pilar: mínimo histórico -0,49 m el 06/10/1944; ayer 9,25 m; hoy 9,37 m; máximo histórico 10,05 m el 29/05/1983`; los textos de ejes/etiquetas son legibles por TalkBack; no depender solo del color.
- Si el pronóstico/estado está vencido o no hay datos, mantener la gráfica con lo disponible y marcar `SIN DATO` donde corresponda.

### 5.3 Pruebas de la gráfica

- Unitarias JVM: armado/orden de hitos, `record = max_equal` y `record = new_max`, omisión de `ayer` cuando las fechas de nivel y tendencia no coinciden, rango Y y posiciones; contenido de accesibilidad.
- Robolectric/Compose: render con 4 hitos, con 2 hitos, con 1 punto, sin `milestones`, con `HOY = MÁX HISTÓRICO` y con `HOY = NUEVO MÁX`; chip de header en `LIVE`, `CACHÉ`, `RESPALDO`, `DESACTUALIZADO` y `SYNC…`; textos `HOY`, `AYER*`, fechas presentes.
- Pipeline: parser DMH lee mín/máx histórico real de los 6 fixtures; merge arma `milestones` con reglas de `record` y `ayer`; compuerta acepta/valida y rechaza `record` junto a `max_historico`; snapshot real de prueba contiene hitos.

---

## 6. Alcance de archivos y documentación

**App Android**

- `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` (nuevos tokens NERV-9, tipografías Rajdhani/IBM Plex, `Shapes`, `CompositionLocal`/objeto de tokens extendidos).
- `ui/components/HudPanel.kt`, `HudBackground.kt`, `StatusChip.kt`, `SectionHeader.kt`, `RiverMilestoneChart.kt` (nuevos).
- `ui/HomeScreen.kt`, `ui/NewsScreen.kt`, `ui/Formatters.kt` (solo textos visuales que cambien; se mantiene la lógica), `MainActivity.kt` (tema/fondo).
- Eliminar `ui/components/PixelScene.kt` y `util/PixelSprites.kt`; eliminar TTF Silkscreen/Pixelify y sus licencias; agregar TTF y licencias OFL de Rajdhani/IBM Plex.
- `data/SnapshotModels.kt`, `SnapshotParser.kt` (campo opcional `milestones`); tests de parser/repositorio/UI actualizados y nuevos tests de gráfica/contraste.

**Pipeline Python**

- `sources/dmh.py`: parsear `min_historical`/`max_historical` (valor + fecha) de las columnas históricas.
- `sources/river_merge.py`: armar `milestones` (min, ayer derivado, actual, max) preservando fuentes/fechas; no inventar si faltan datos.
- `snapshot_gate.py`: validar `milestones` opcional.
- Tests con fixtures reales; no cambian URLs, feeds, reglas de noticias, clima ni compuerta general.

**Documentación**

- Renombrar `docs/03_identidad_visual_16bit.md` → `docs/03_identidad_visual_cyberpunk.md` y reescribir identidad, paleta, tipografía, paneles, accesibilidad, assets.
- Nuevo `docs/08_referencias_diseno_cyberpunk.md` con investigación, paleta, tipografía y reglas de uso (resumen de este documento + enlaces).
- Actualizar `README.md`, `docs/00`, `docs/02`, `docs/04`, `docs/07`, `docs/release_notes_v1.0.0.md` solo donde mencione 16 bits/pixel/Capi/escena/tipografías viejas; crear `docs/release_notes_v1.1.0.md`.
- Actualizar spec/plan vivos; ADR nuevo `ADR-008-identidad-visual-cyberpunk.md` (reemplaza la identidad 16 bits; no cambia arquitectura ni alcance).
- Enlaces internos verificados con `scripts/check_docs_links.py`.

---

## 7. Restricciones y accesibilidad

- Mantener exactamente las funcionalidades y secciones actuales; no eliminar tests de comportamiento existentes (solo actualizar textos visuales/etiquetas si cambian).
- Sin nuevos permisos; sin librerías nuevas de UI salvo fuentes locales; sin assets propietarios.
- Contraste: texto ≥4.5:1, estado/iconos ≥3:1; `ThemeContrastTest` actualizado con la nueva paleta; estados siempre con texto además de color.
- Objetivos táctiles ≥48 dp; `contentDescription` en gráfica, iconos, chips y escena reemplazada; fuente 200 % sin truncar datos críticos.
- Animaciones sutiles y respetando reducir movimiento; sin flashes fuertes.
- No romper el pipeline offline/caché ni la compuerta fail-closed.

---

## 8. Decisiones y supuestos

1. **Selección del autor:** enfoque A (NERV-9). B/C descartados como dirección principal.
2. **Sin pivot funcional:** las secciones y flujos actuales se mantienen; el único cambio de datos es `river.milestones` opcional para la gráfica.
3. **Hitos ordenados por altura** (no por tiempo) para enfatizar la posición del nivel actual dentro del rango histórico; cada hito muestra su fecha. **Decisión del builder check:** la app no deriva `ayer` si falta `milestones`; un snapshot viejo muestra solo el punto actual o `SIN HITOS HISTÓRICOS`.
4. **Ayer derivado** de la variación de 24 h, marcado visualmente como derivado; solo si `level.observed_at == trend.observed_at`; si no, se omite. **Decisión del builder check:** `actual >= max_historico` se representa con `record: max_equal | new_max` y se omite `max_historico`.
5. **Fuentes OFL** Rajdhani + IBM Plex Sans/Mono, empaquetadas localmente; se eliminan las fuentes pixel de toda la app.
6. **Se elimina la escena pixel/Capi** y toda referencia a “16 bits” en la interfaz y documentación activa; se conserva la marca **Modo Alerta**.
7. **Release:** `v1.1.0`, `versionCode 2`, mismo keystore local; APK y snapshot verificados en el teléfono conectado antes de publicar.
8. **Chip de estado del header** (`LIVE` / `DESACTUALIZADO` / `CACHÉ` / `RESPALDO` / `SYNC…`) derivado de `origin`, `ageMillis` e `isRefreshing`; nunca muestra `LIVE` con datos no remotos o vencidos (**decisión del builder check**).
9. **Sin cambios** en fuentes de datos, noticias, clima, caché, respaldo, permisos, CI/CD ni reglas de negocio más allá de lo indicado en §5.1.

---

## 9. Criterios de aceptación

- [ ] No queda ninguna referencia visual a 16 bits, pixel art, Capi, barco ni fuentes Silkscreen/Pixelify en la app ni en la documentación activa.
- [ ] Tema NERV-9 aplicado a todas las pantallas/estados; contraste y touch targets verdes en tests.
- [ ] Panel héroe muestra nivel, estado, tendencia y **gráfica de hitos** con fechas y punto actual enfatizado; funciona con 4 hitos, 2 hitos y fallback sin hitos.
- [ ] Snapshot real contiene `river.milestones` para las 6 ubicaciones; `snapshot_gate.py` y tests Python verdes.
- [ ] Todas las secciones existentes funcionan igual: 6 ubicaciones, clima, titulares/Ver más, fuentes/diálogo, offline/caché, respaldo, refresco y links.
- [ ] `PIB`/`CI` en verde (`pytest`, `testDebugUnitTest`, `lintDebug`, `assembleDebug`, `check_docs_links.py`).
- [ ] Release `v1.1.0` firmado, instalado y verificado en dispositivo Android 16; documentación y enlaces actualizados.
