# Identidad visual Cyberpunk NERV-9 — Modo Alerta

**Fecha:** 27/12/2026  
**Estado:** implementada en v1.1.0; reemplaza la identidad 16 bits/pixel art de v1.0.0 (ver [ADR-008](decisions/ADR-008-identidad-visual-cyberpunk.md)).  
**Objetivo:** que la app se sienta como un **HUD táctico de monitoreo fluvial** (NERV/Evangelion + terminal Ghost in the Shell + energía Cyberpunk 2077 contenida), sin sacrificar legibilidad, confianza ni accesibilidad.

---

## 1. Concepto

**“Protocolo crítico de vigilancia fluvial.”** Un panel de comando nocturno: negro grafito, retícula tenue, paneles con esquinas biseladas, etiquetas monoespaciadas, números grandes en Rajdhani y una **gráfica de hitos de altura del río** que muestra el nivel actual frente al mínimo/máximo histórico y la variación diaria.

**Regla de oro:** el HUD es la identidad; la claridad del dato manda. Lo decorativo nunca compite con nivel, estado, fuente u hora.

**Referencias:** NERV/MAGI de *Neon Genesis Evangelion* (naranja de peligro, paneles de comando, franjas de advertencia, retículas), Section 9 de *Ghost in the Shell* (cian fósforo, terminal, datos monoespaciados) y Night City de *Cyberpunk 2077* (cortes biselados, scanline sutil, foco amarillo). Investigación y enlaces en [`08_referencias_diseno_cyberpunk.md`](08_referencias_diseno_cyberpunk.md).

**Lo que se elimina:** mascota Capi, escena pixel, barco, degradados pixelados y fuentes Silkscreen/Pixelify Sans.

---

## 2. Paleta NERV-9 y semántica

| Token | Hex | Uso |
|---|---|---|
| `bg_deep` | `#05080D` | Fondo base |
| `bg_panel` | `#0B121B` | Paneles HUD |
| `bg_panel_raised` | `#111D2A` | Panel elevado, chips, botones, selección |
| `outline` | `#274257` | Bordes estructurales (no texto) |
| `grid` | `#173247` | Retícula/scanline de fondo (decorativo) |
| `ink` | `#E9F2F4` | Todo el texto principal |
| `ink_muted` | `#93A8B8` | Texto secundario, fuentes, fechas |
| `orange` | `#FF6B1A` | Acento de marca/actual: ticks, punto actual, CTA |
| `cyan` | `#45E6FF` | Dato vivo: línea de gráfica, lluvia, foco |
| `yellow` | `#FFD43B` | Foco/selección y estado alerta |
| `mint` | `#2EE6A6` | Estado normal |
| `orange_critical` | `#FF8A1F` | Estado crítico |
| `red` | `#FF3B5C` | Estado desastre / error |
| `muted_status` | `#93A8B8` | Estado `sin_dato` (alias semántico de `ink_muted`) |

**Reglas no negociables:**

- **Todo el texto** usa `ink` o `ink_muted`; nunca color de estado como texto.
- Los colores de estado van en **borde/icono/barra** y siempre acompañados de etiqueta textual (`Normal`, `Alerta`, `Crítico`, `Desastre`, `Sin dato`).
- `red` solo desastre/error; `orange` marca/actual; `cyan` datos/gráfica; `yellow` foco/alerta.
- Sin degradados sobre texto; glow solo detrás de la línea/punto actual de la gráfica.
- Contraste verificado por `ThemeContrastTest`: `ink` 17.64/16.54/14.98 y `ink_muted` 8.15/7.64/6.92 sobre `bg_deep`/`bg_panel`/`bg_panel_raised`; tokens de señal ≥4.5:1 sobre los tres fondos. `outline` y `grid` son decorativos.

---

## 3. Tipografía (OFL, empaquetada localmente)

| Rol | Familia | Pesos | Archivos |
|---|---|---|---|
| Títulos, etiquetas, números grandes | **Rajdhani** | Medium 500, SemiBold 600, Bold 700 | `rajdhani_medium.ttf`, `rajdhani_semibold.ttf`, `rajdhani_bold.ttf` |
| Texto corrido, noticias, descripciones | **IBM Plex Sans** | Regular 400, Medium 500, SemiBold 600 | `ibm_plex_sans_regular.ttf`, `ibm_plex_sans_medium.ttf`, `ibm_plex_sans_semibold.ttf` |
| Telemetría, fuentes, fechas, ejes, etiquetas | **IBM Plex Mono** | Regular 400, Medium 500, SemiBold 600 | `ibm_plex_mono_regular.ttf`, `ibm_plex_mono_medium.ttf`, `ibm_plex_mono_semibold.ttf` |

- Licencias OFL en `docs/licenses/`: `OFL-Rajdhani.txt`, `OFL-IBMPlexSans.txt`, `OFL-IBMPlexMono.txt`. Se eliminaron Silkscreen, Pixelify Sans y sus licencias.
- Escala: número héroe `displayLarge` 60 sp (tabular `tnum`); temperatura `displayMedium` 44 sp; títulos 24/30 sp; cuerpo 15–16 sp; etiquetas 12–15 sp con tracking leve en mayúsculas cortas.
- **No** se usan párrafos en mayúsculas; mayúsculas solo en etiquetas técnicas cortas (`SYS//RÍO`, `CLIMA//OPEN-METEO`, `CRISIS//FEED`).
- Probar 200 % de escala del sistema sin truncar nivel, estado ni fuente.

---

## 4. Paneles, formas y atmósfera

- **`HudPanel`:** rectángulo con **esquina superior derecha y esquina inferior izquierda recortadas** (bisel 12 dp), borde de 1 dp `outline`, fondo `bg_panel` 96 % opaco, cabecera con cuadrito de acento + etiqueta monoespaciada en color de acento + índice (`01`, `02`, `03`) + ticks de esquina; línea divisoria de 1 dp.
- **Franja de advertencia (`HazardStripe`):** diagonal corta en la cabecera del panel de río solo cuando el estado es `critico` o `desastre`.
- **Botones HUD (`HudButton`):** `OutlinedButton` Material 3 reestilizado con forma biselada, borde de acento, fondo `bg_panel_raised`, texto `ink` en Rajdhani Bold mayúsculas, altura mínima 48 dp.
- **Chips de estado (`StatusChip`):** borde 1 dp del color de estado, fondo `bg_panel_raised`, cuadrado indicador + etiqueta `ink`.
- **Fondo (`HudBackground`):** gradiente vertical muy oscuro + retícula cada 36 dp + scanlines horizontales cada 4 dp con alpha ~2–3 % + glow radial naranja muy tenue arriba a la derecha. Sin animación de fondo.
- **Firma visual:** panel de río con número enorme, gráfica de línea cian y punto actual naranja pulsante; paneles biselados; cabeceras monoespaciadas; nada de mascota/barco/pixel art.

---

## 5. Gráfica de hitos del río (`RiverMilestoneChart`)

- Sustituye a la escena pixel como héroe de la pantalla.
- Datos: `river.milestones` (opcional en snapshot v1): `min_historico`, `ayer` (derivado de variación 24 h, marcado `*`), `actual`, `max_historico`; cada uno con `value_m`, `observed_at`, `source`. Si `actual >= max_historico` el pipeline omite el máximo y marca `record = "max_equal" | "new_max"`.
- Orden: altura ascendente (`MÍN → AYER* → HOY → MÁX`) para leer la posición del nivel actual dentro del rango histórico; cada punto muestra su fecha (`dd/MM/aa`) y su valor.
- Lienzo de 210 dp: retícula horizontal, eje Y en metros (IBM Plex Mono 12 sp `ink_muted`), línea cian 2 dp con glow suave, puntos cian y **punto actual** con halo naranja animado (1.4 s, se desactiva si el sistema tiene animaciones en 0), anillo exterior del color de estado.
- Etiquetas: valor arriba del punto (naranja para el actual), fecha abajo; debajo de la gráfica, una línea de resumen monoespaciada con todos los hitos (`MÍN -0,49 (06/10/44) · AYER* 9,25 (26/12/26) · HOY 9,37 (27/12/26) · MÁX 10,05 (29/05/83)`).
- Estados: `record=max_equal` → `HOY = MÁX HISTÓRICO`; `record=new_max` → `HOY = NUEVO MÁX`; sin `milestones` pero con nivel → punto actual único; sin hitos ni nivel → `SIN HITOS HISTÓRICOS`. La app no deriva `ayer` si el snapshot no lo trae.
- Accesibilidad: `contentDescription` completo (`Perfil de altura de Pilar: MÍN -0,49 m (06/10/44); AYER* 9,25 m (26/12/26), derivado de variación 24 h; HOY 9,37 m (27/12/26); MÁX 10,05 m (29/05/83)`); resumen visible como texto.

---

## 6. Componentes de pantalla

- **Header HUD:** `MODO ALERTA` + subtítulo `MONITOR FLUVIAL // PY`, botón `FUENTES` y **chip de estado de datos** derivado de `origin`/`ageMillis`/`isRefreshing`: `● LIVE` (remoto ≤3 h, cian), `◌ DESACTUALIZADO` (remoto >3 h, amarillo), `◌ CACHÉ` (`ink_muted`), `◌ RESPALDO` (naranja), `◌ SYNC…` (refrescando). Nunca muestra `LIVE` con datos no remotos o vencidos.
- **Selector de ubicación:** tabs/nodos horizontales con forma biselada, 48 dp de alto, seleccionado con borde naranja, cuadrito naranja y fondo `bg_panel_raised`.
- **Panel `SYS//RÍO` (01, naranja):** estación en mayúsculas, `StatusChip`, nivel enorme, tendencia (`↑ +8 cm / 24 H`), gráfica de hitos, atribuciones `NIVEL: ...` / `TENDENCIA: ...`, aviso de estado no publicado en Encarnación/Ciudad del Este, franja de advertencia en crítico/desastre.
- **Panel `CLIMA//OPEN-METEO` (02, cian):** temperatura grande, condición, aviso `PRONÓSTICO VENCIDO`, lluvia 3 h/24 h con barra HUD, máx/mín, `MODELADO ... · OPEN-METEO`.
- **Panel `CRISIS//FEED` (03, amarillo):** título “TITULARES DE LA CRISIS”, hasta 3 titulares, `SIN TITULARES` si vacío, botón `ABRIR FEED` solo con >3.
- **Vista Titulares:** cabecera `CRISIS//FEED`, botón `VOLVER`, lista 0–8 con título en IBM Plex Sans y fuente/tiempo en mono, links seguros igual que antes; disclaimer “SIN RESUMEN GENERADO POR IA…”.
- **Banda de frescura:** borde HUD, barra lateral cian/amarilla, texto (`Actualizado hace X`, `Datos desactualizados`, `Datos guardados`, `Datos de respaldo`) y botón `ACTUALIZAR` de 48 dp.
- **Diálogo `FUENTES Y AVISOS`:** `AlertDialog` oscuro con forma biselada, texto en IBM Plex Sans, botón `CERRAR`.
- **Cargando / Error:** `INICIALIZANDO SNAPSHOT…` con barra cian; `SIN ENLACE` + mensaje + `REINTENTAR`.
- **Pie:** `FUENTES: SIAGUAPY · DMH · SEN · OPEN-METEO · MEDIOS` y `NO ES ALERTA OFICIAL · DMH/SEN`.

---

## 7. Movimiento

- Una animación orquestada: pulso lento del halo del punto actual (1.4 s, reverso) en la gráfica; transiciones de estado cortas (≤250 ms) con `animate*AsState`.
- Sin parpadeos fuertes ni flashes; respetar escala de animación del sistema (si `ANIMATOR_DURATION_SCALE == 0`, halo estático).

---

## 8. Accesibilidad (criterios medibles)

- Contraste: `ThemeContrastTest` verde (texto ≥4.5:1; tokens de señal ≥4.5:1 sobre los tres fondos).
- Objetivos táctiles ≥48 × 48 dp (tabs, botones `FUENTES`, `ACTUALIZAR`, `ABRIR FEED`, `VOLVER`, `CERRAR`, filas de noticias, `REINTENTAR`).
- `contentDescription` en gráfica de hitos, indicador de estado, chip de datos y controles; texto visible como alternativa a la gráfica.
- No depender solo del color; siempre icono/forma + etiqueta textual.
- Escala de fuente 200 %: nivel, estado, fuentes y botones legibles sin cortes.
- Edge-to-edge con `WindowInsets.safeDrawing`; sin contenido bajo barras del sistema.
- Pruebas Compose/Robolectric: estados con contenido, vacío, caché, respaldo, refresco, error, carga, diálogo, gráfica con 4/2/1/0 hitos y récord histórico; TalkBack y 200 % en dispositivo real.

---

## 9. Assets y reglas de producción

- Fuentes TTF en `app/src/main/res/font/`; licencias OFL en `docs/licenses/`; sin fuentes propietarias.
- Sin assets de juegos/animes existentes: los motivos HUD (paneles, retícula, franjas, gráfica) se dibujan con Compose/Canvas.
- No usar emojis como iconos ni iconos Material genéricos como lenguaje principal.
- No introducir nuevos colores fuera de los tokens de §2.

---

## 10. Lo que NO queremos

- Estética genérica Material con un solo acento.
- Neón saturado en todas partes, glitch agresivo o scanlines que dificulten leer.
- Texto en colores de estado o mayúsculas en párrafos largos.
- Pixel art, mascotas, barcos o fuentes ilegibles.
- Animaciones constantes que distraigan o gasten batería.
