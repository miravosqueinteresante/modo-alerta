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

## 5. Gráfica de evolución 24 h y referencias históricas (`RiverMilestoneChart`)

- Sustituye a la escena pixel como héroe de la pantalla.
- Datos: `river.milestones` (opcional en snapshot v1): `min_historico`, `ayer` (derivado de variación 24 h, marcado `*`), `actual`, `max_historico`; cada uno con `value_m`, `observed_at`, `source`. Si `actual >= max_historico` el pipeline omite el máximo y marca `record = "max_equal" | "new_max"`.
- **Gráfica de evolución 24 h + referencias históricas (v1.2.1, ADR-010):** la línea muestra solo la evolución reciente en orden cronológico **AYER → HOY** (hoy siempre a la derecha; la pendiente coincide con la tendencia: Concepción baja de `9,69` a `9,62`, Asunción sube de `9,09` a `9,17`). El mínimo y el máximo histórico **no** se conectan en la línea: se muestran como tarjetas de referencia con valor y fecha. Se eliminó el riel “RANGO HISTÓRICO” de v1.2.0 (era una línea recta sin significado) y el resumen inferior redundante.
- Escala Y: auto-escalada a los valores recientes (`span >= 0,40 m`, margen 15 %), con retícula y ticks en metros (IBM Plex Mono); el ancho del eje reserva el tick más largo.
- Lienzo: 170 dp a escala normal (122 dp de área de trazo); línea cian 2 dp con glow suave; AYER en punto cian; **HOY** en naranja con halo pulsante (1,4 s, se desactiva si el sistema tiene animaciones en 0) y anillo del color de estado; valores arriba de cada punto con detección de colisión y placa `bg_panel`.
- Leyenda de fechas debajo del lienzo en Compose (`AYER* · 26/12/26` a la izquierda, `HOY · 27/12/26` a la derecha); nota `* AYER derivado de la variación de 24 h (DMH).` cuando corresponde.
- **Referencias históricas:** sección `REFERENCIAS HISTÓRICAS` con tarjetas `MÍN HISTÓRICO` (valor + `dd/MM/yyyy`) y `MÁX HISTÓRICO` (valor + fecha). Si HOY iguala el máximo, la tarjeta derecha dice `HOY = MÁX HISTÓRICO` con borde naranja; si lo supera, `HOY = NUEVO MÁX`. Si el snapshot no trae hitos, la sección no se muestra y queda solo el punto actual.
- Estados: sin `ayer` pero con nivel → título `NIVEL ACTUAL` y un único punto `HOY · fecha`; sin hitos ni nivel → `SIN HITOS HISTÓRICOS`. La app no deriva `ayer` si el snapshot no lo trae.
- **A 200 % (`fontScale > 1,3`):** la leyenda se apila en columna, las tarjetas pasan a una columna, el eje reserva más ancho y el lienzo crece manteniendo 122 dp de área de trazo.
- Accesibilidad: `contentDescription` completo (`Evolución de Pilar: AYER* 9,25 m (26/12/26), derivado de variación 24 h; HOY 9,37 m (27/12/26). Referencias: MÁX histórico 10,05 m (29/05/83); MÍN histórico -0,49 m (06/10/44)`); leyenda y tarjetas son texto Compose real.

---

## 6. Componentes de pantalla

- **Header HUD:** `MODO ALERTA` + subtítulo `MONITOR FLUVIAL // PY`, botón `FUENTES` y **chip de estado de datos** derivado de `origin`/`ageMillis`/`isRefreshing`: `● LIVE` (remoto ≤3 h, cian), `◌ DESACTUALIZADO` (remoto >3 h, amarillo), `◌ CACHÉ` (`ink_muted`), `◌ RESPALDO` (naranja), `◌ SYNC…` (refrescando). Nunca muestra `LIVE` con datos no remotos o vencidos.
- **Selector de ubicación:** tabs/nodos horizontales con forma biselada, 48 dp de alto, seleccionado con borde naranja, cuadrito naranja y fondo `bg_panel_raised`.
- **Panel `SYS//RÍO` (01, naranja):** nombre de río según ubicación (`RÍO PARAGUAY` / `RÍO PARANÁ`), estación en mayúsculas, `StatusChip` (`DESASTRE`, etc.; **`SIN CLASIFICACIÓN DE ALERTA`** cuando no hay cobertura SIAGUAPY, en lugar de `SIN DATO`), nivel enorme, tendencia (`↑ +8 cm / 24 H`), gráfica de evolución 24 h con referencias históricas, atribuciones `NIVEL: ...` / `TENDENCIA: ...` con ` · N DÍA(S) DE REZAGO` si la observación es anterior al snapshot, y en Encarnación/Ciudad del Este las notas “Nivel y tendencia oficiales: DMH/SEN.” y “SIAGUAPY no publica clasificación de alerta para el Río Paraná.”; franja de advertencia en crítico/desastre.
- **Panel `CLIMA//OPEN-METEO` (02, cian):** temperatura grande + condición WMO detallada (`DESPEJADO`, `PARCIALMENTE NUBLADO`, `CUBIERTO`, `LLOVIZNA`, `LLUVIA`, `TORMENTA`, etc.), estado actual `Lloviendo ahora · 0,4 mm` o `Sin precipitación ahora`, aviso `PRONÓSTICO VENCIDO`, métricas con barra al 0–100 % (**HUMEDAD**, **NUBOSIDAD**, **PROB. LLUVIA 3H**, **PROB. LLUVIA 24H**), lluvia acumulada 3 h/24 h (mm) con barra, **MÁX/MÍN**, **SENSACIÓN**, **VIENTO**, `MODELADO ... · OPEN-METEO`. A `fontScale > 1,3` el bloque de temperatura/condición y las parejas de métricas se apilan en una columna para evitar cortes.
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
- **Ícono de app (29/12/2026):** concepto aprobado **“Ola + marcador de nivel”**: cresta cian (`#45E6FF`) que sube hacia el marcador vertical naranja (`#FF6B1A`) con baliza y marca de nivel, segunda ola teal (`#1B7F96`), retícula `#0E1B28` sobre `#05080D` y detalle `#E9F2F4`; sin texto ni degradados, legible desde 32 px. Fuente vectorial en `web/public/icons/icon.svg` y `favicon.svg`; PNG 192/512/maskable (zona segura, arte al 86 %)/apple-touch 180 generados con `web/scripts/generate_icons.py` (biblioteca estándar de Python). Android: `mipmap-anydpi-v26/ic_launcher.xml` y `ic_launcher_round.xml` con foreground/background/monochrome vectoriales; el glifo se centra en la zona segura con `<group>` escala `0.76`, pivote `(477.5, 465)` y traslación `(34.5, 47)`. Captura en [`docs/screenshots/app-icon.png`](screenshots/app-icon.png).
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

---

## 11. Centro de crisis (v1.3.0; rediseño UX v1.3.1)

- **Franja fija de emergencia:** tres botones biselados (`911 POLICÍA`, `132 BOMBEROS`, `141 AMBULANCIA`) bajo el header, fuera del scroll, 56 dp de alto, borde naranja, código en Rajdhani Bold `ink` y rol en mono `ink_muted`; `contentDescription` “Llamar al 911, Policía Nacional”, etc.; a 200 % los roles se abrevian (`POL.`, `BOMB.`, `AMB.`) para que los tres sigan visibles en una fila.
- **Acceso en inicio (29/12/2026):** fila `ALERTA Y CENTRO DE CRISIS · Alertas · albergues · guía · rutas · ABRIR` (borde amarillo, 52 dp mínimo) bajo las ubicaciones; incluye un resumen de `crisis.official_alerts`: **aviso DMH vigente** con punto amarillo, fenómeno y fecha (`AVISO DMH VIGENTE · dd/MM/yyyy`), **sin aviso DMH vigente** con hora de consulta (`Sin aviso DMH vigente · consultado dd/MM HH:mm`) o **sin alertas cargadas** (`Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.`). El botón abre el hub directamente en la pestaña **`ALERTAS`** y mantiene el nivel del río visible en la primera pantalla.
- **Pronóstico DMH en inicio:** `PRONÓSTICO//DMH` (cian) con rango, pico/incertidumbre y emisión; nota “Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.” y enlace `Ver pronóstico oficial` (48 dp). Vencido: “Sin pronóstico oficial vigente — consultá DMH”. En el hub se resume en una fila `DMH · rango` con `VER` al inicio del contenido desplazable.
- **Umbrales:** bloque `UMBRALES OFICIALES (SIAGUAPY)` con `BANDA ACTUAL: …` como texto y tres fichas (`ALERTA`, `CRÍTICO`, `DESASTRE`) con valor y relación (`4,73 m sobre` / `faltan 0,13 m`); la ficha actual se marca con borde naranja y texto (no solo color). A >130 % las fichas se apilan a ancho completo. Sin umbrales en Paraná: texto explícito.
- **Hub con pestañas:** `ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS` en `FlowRow` (dos filas visibles) y scroll horizontal a >140 %; `ALERTAS` lleva punto amarillo si hay aviso DMH vigente. Título + `VOLVER` y pestañas fijos; el contenido (con el pronóstico compacto arriba) se desplaza y vuelve al inicio al cambiar de pestaña. Tarjetas con borde `outline`, forma biselada, texto `ink`/`ink_muted`; enlaces/filas con `ABRIR` y altura ≥48 dp.
- **Albergues:** cabecera con conteo grande, `Corte y verificación` y aviso único “Sin dato oficial de ocupación. Confirmá con el COE antes de ir.”; búsqueda sin mayúsculas/acentos con `X` para limpiar y contador de resultados; 6 filas visibles (5 a >140 %) con nombre, zona, `Cap./Fam.` y `MAPA`; “Ver todos (N)”; referencia de la ciudad seleccionada primero, “Otras ciudades (N)” plegable; matriz oficial y contexto nacional al pie. Al enfocar/escribir, el bloque se acomoda sobre el teclado. Vencido: aviso “Listado vencido — no usar para decidir a dónde ir…” y listado oculto.
- **Guía `QUÉ HACER`:** etapa `DURANTE` por defecto; `ANTES` / `DURANTE` / `DESPUÉS` en tres botones; tarjetas plegables con título + primera oración y `VER MÁS`/`OCULTAR` (un tema abierto por etapa); atribución y disclaimer al pie.
- **Rutas y alertas:** filas de enlace con nota de frescura/limitación visible (hasta 3 líneas); sin eventos: “Sin eventos oficiales recientes cargados.”; alerta DMH en tarjeta breve o “Sin aviso DMH vigente” con hora de consulta.
- **Teléfonos:** tarjeta compacta con nombre, número, `LLAMAR`/`WHATSAPP` y `Fuente`; “Tu ciudad” primero, “Institucionales” y “Otros municipios (N)” plegable.
- **Lluvia en cuencas:** en el hub, dos tarjetas de cuenca con `7 DÍAS / 14 DÍAS / 30 DÍAS`, nota de promedio de puntos proxy y “no es observación oficial ni alerta”; en inicio, panel `LLUVIA//CUENCAS` compacto.
- **Regla de confianza:** los estados de confianza y frescura son siempre texto explícito; nunca se usan colores de estado como texto ni se muestran datos vencidos como vigentes.

---

## 12. Web/PWA NERV-9 (web v1.0.0)

- **Misma identidad:** paleta exacta de `ModoAlertaColors` como variables CSS, Rajdhani + IBM Plex Sans/Mono self-hosted en `web/public/fonts/` (`@font-face` con `font-display: swap`), fondo `#05080D` con grilla HUD sutil, paneles biselados con `clip-path` (corte de 8–12 px), borde `outline` y acento por panel (`orange`/`cyan`/`yellow`); sin CDNs ni fuentes externas.
- **Iconos PWA:** SVG maestro `web/public/icons/icon.svg`/`favicon.svg` + PNG `icon-192.png`, `icon-512.png`, `maskable-512.png` (arte al 86 % dentro de la zona segura) y `apple-touch-icon.png` (180 px) referenciado en `web/index.html`; manifest con los 3 iconos PWA (Web v1.0.0).
- **Shell:** `.app-shell` centrado con ancho máximo 860 px y padding lateral 16 px; franja fija `sticky` de emergencia (tres columnas, 56 px, borde naranja) fuera del scroll; header con título, chip de datos (`aria-live`), `FUENTES` y `DESCARGAR APK` (borde amarillo). En móvil los botones del header pueden ocupar una fila propia; a 200 % los roles se abrevian a `POL./BOMB./AMB.` y los umbrales/métricas se apilan (`useLargeText` al detectar raíz >20 px + evento `resize`).
- **Paneles:** río con nivel display grande, chip de estado, pronóstico DMH (cian), fichas de umbrales con `BANDA ACTUAL: …` en texto, gráfica SVG accesible (`role="img"`, `<title>`, línea cian y punto actual naranja, tarjetas de referencias biseladas); clima con métricas y barras cian; cuencas y titulares compactos; botón `ABRIR FEED` amarillo.
- **Acceso en inicio:** botón `ALERTA Y CENTRO DE CRISIS` con subtítulo `Alertas · albergues · guía · rutas` y resumen de `officialAlerts` (aviso DMH vigente / sin aviso con hora de consulta / sin datos), `aria-describedby` al resumen y descripción accesible `Abrir alerta y centro de crisis`; abre el hub directamente en la pestaña **`ALERTAS`** (`initialTab="alerts"`).
- **Centro de Crisis:** pestañas en grilla de 3 columnas × 2 filas (48 px, activa con borde naranja y punto), scroll horizontal a texto grande; pronóstico compacto al inicio; albergues con cabecera de conteo, búsqueda con botón `X` de 48 px, filas biseladas y `MAPA` a la derecha; guía plegable; filas de enlaces con `ABRIR`; tarjetas de aviso DMH (borde amarillo) y de contacto con acciones `Llamar`/`WhatsApp` y `Fuente`.
- **Responsive/accesibilidad:** mobile-first hasta 860 px; en escritorio ≥1000 px el inicio se organiza en dos columnas (río/pronóstico/gráfica a la izquierda; clima/cuencas/titulares a la derecha) manteniendo el orden del DOM; sin desborde horizontal global a 320–360 px y 200 % (verificado por E2E); foco visible `:focus-visible` naranja; `role="tablist"/"tab"/"tabpanel"`, `aria-selected`, `aria-expanded`, `aria-label` en enlaces, iconos y formularios; objetivos táctiles ≥48 px; textos de estado siempre explícitos; animaciones mínimas (sin animaciones constantes). Al cambiar de pestaña del hub no se desplaza la página, por lo que las pestañas siguen visibles bajo la franja fija.
