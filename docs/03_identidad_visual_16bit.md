# Identidad visual 16 bits — Modo Alerta

**Fecha:** 27/12/2026  
**Objetivo:** que la app se sienta como una pequeña consola de 16 bits (SNES/GBA) sin sacrificar legibilidad, confianza ni accesibilidad.

---

## 1. Concepto

**“Estación fluvial pixelada en modo alerta.”** Una ventana pequeña a una escena de río al atardecer: cielo, agua, orilla, nubes y un carpincho explorador llamado **Capi**, en actitud atenta (con una baliza/linterna pixelada mirando el río, no asustado). La escena cambia con el clima y el estado del río. Los datos se leen como un panel de instrumentos retro: números grandes, etiquetas claras, fuente y hora por bloque.

**Marca:** **Modo Alerta** — *“No es una alarma. Es tu modo de estar atento.”*  
**Símbolo:** interruptor pixelado en posición ON + gota/onda de agua; colores de estado del interruptor según normal/alerta/crítico/desastre.

**Regla de oro:** el pixel art es la identidad; la claridad del dato manda.

---

## 2. Paleta (16 colores, tokens retocados para contraste)

| Token | Hex | Uso |
|---|---|---|
| `bg_deep` | `#0B132B` | Fondo principal |
| `bg_panel` | `#1C2541` | Paneles y tarjetas |
| `bg_panel_alt` | `#243B6B` | Panel secundario / chip seleccionado |
| `ink` | `#F4F1DE` | **Todo el texto principal** |
| `ink_muted` | `#A9B7D0` | Texto secundario |
| `sun` | `#FFD166` | Sol / acentos cálidos / borde de selección |
| `coral` | `#FF6B8A` | Énfasis decorativo (retocado; antes `#EF476F`) |
| `mint` | `#06D6A0` | Estado normal / positivo (icono, borde, relleno) |
| `water_light` | `#4CC9F0` | Agua clara / lluvia |
| `water_mid` | `#277DA1` | Agua media (solo decorativo) |
| `water_dark` | `#1B4965` | Agua profunda (solo decorativo) |
| `land_green` | `#2A9D8F` | Orilla / vegetación (decorativo) |
| `alert_yellow` | `#FFB703` | Estado alerta (icono, borde, relleno) |
| `alert_orange` | `#FB8500` | Estado crítico (icono, borde, relleno) |
| `alert_red` | `#FF6B6B` | Estado desastre (retocado; antes `#D62828`) |
| `shadow` | `#050A18` | Sombras duras |

**Reglas de contraste (verificadas con WCAG 2.x):**

- **Todo el texto** usa `ink` o `ink_muted` sobre `bg_deep`, `bg_panel` o `bg_panel_alt`. Ningún color de estado se usa como color de texto.
- Los **colores de estado** (`mint`, `alert_yellow`, `alert_orange`, `alert_red`) se usan solo en iconos, bordes, barras y rellenos no textuales, con contraste ≥ 3:1 contra los tres fondos.
- Los chips de estado son: fondo `bg_panel`, borde de 2 dp del color de estado, icono pixel del color de estado y etiqueta en `ink` (“Normal”, “Alerta”, “Crítico”, “Desastre”, “Sin dato”).
- El estado nunca se comunica solo por color: siempre icono + texto.

| Par | `bg_deep` | `bg_panel` | `bg_panel_alt` | Requisito |
|---|---:|---:|---:|---|
| `ink` (texto) | 16.18 | 13.29 | 9.66 | ≥ 4.5 ✅ |
| `ink_muted` (texto) | 9.08 | 7.46 | 5.42 | ≥ 4.5 ✅ |
| `mint` (estado, no texto) | 9.75 | 8.01 | 5.82 | ≥ 3.0 ✅ |
| `alert_yellow` (estado, no texto) | 10.53 | 8.65 | 6.29 | ≥ 3.0 ✅ |
| `alert_orange` (estado, no texto) | 7.40 | 6.08 | 4.42 | ≥ 3.0 ✅ |
| `alert_red` (estado, no texto) | 6.62 | 5.44 | 3.96 | ≥ 3.0 ✅ |
| `coral` (decorativo, no texto) | 6.76 | 5.55 | 4.04 | ≥ 3.0 ✅ |

- `ThemeContrastTest` (JUnit) calcula estos pares y falla si algún umbral no se cumple; se ejecuta en cada PR.
- `water_mid`, `water_dark`, `land_green` son decorativos: no se usan como indicadores ni texto.

---

## 3. Tipografía

| Uso | Fuente | Licencia |
|---|---|---|
| Títulos, etiquetas, números grandes | **Silkscreen** | SIL Open Font License |
| Texto corrido, fuentes/fechas | **Pixelify Sans** | SIL Open Font License |

- Incluir los `.ttf` en `app/src/main/res/font/` y la licencia OFL en `docs/licenses/` (y en `res/raw/` si se muestra dentro de la app).
- Tamaños mínimos: cuerpo 14 sp; etiquetas 12 sp; títulos 20–28 sp; número de nivel 36–48 sp.
- No usar más de 2 familias; no condensar ni estirar texto.
- Respetar el escalado de fuente del sistema; probar a 200 % sin truncar datos críticos (el layout debe poder hacer wrap/scroll).
- No usar texto pixelado sobre fondos con dithering.

---

## 4. Escena principal (héroe)

- Lienzo lógico de **64 × 32 píxeles** (o 80 × 40) escalado con vecino más cercano.
- Capas: cielo, sol/luna, nubes, cerro/árboles, río, orilla, Capi con baliza.
- Variantes por clima: `sunny`, `cloudy`, `rain`, `storm`.
- Variantes por estado del río: línea de agua que sube/baja; en `desastre` el agua cubre la orilla.
- Animación: 2–3 frames, opcional y sutil; respetar “reducir movimiento” del sistema.
- **Capi**: carpincho pixel original, 32×32, silueta legible; sin assets de juegos existentes.

---

## 5. Componentes

- **Marco pixel:** borde de 2 px en `ink` o `water_light`, esquinas rectas; sombra dura de 4 px.
- **Chips de ubicación:** rectangulares, 48 dp de alto mínimo; seleccionado con fondo `bg_panel_alt`, borde `sun` y texto `ink`.
- **Tarjeta de río (foco):** número de nivel enorme en `ink`, chip de estado (icono de color + etiqueta `ink`), tendencia con flecha pixel + texto en `ink`, y debajo las atribuciones separadas:
  - `Nivel/estado: SIAGUAPY · 27/12` (o `DMH`/`SEN` + `Estado: sin dato`)
  - `Tendencia: DMH · 24 h · 27/12` (o `Sin dato`)
- **Tarjeta de clima:** temperatura, icono pixel, lluvia 3 h / 24 h, máx/mín (calculadas de la serie horaria); `modeled_at`; si el pronóstico venció: “Pronóstico vencido” y “Sin dato” en lluvia/máx/mín.
- **Tarjeta “Titulares de la crisis”:** icono pixel de periódico/antena, hasta 3 titulares cortos con fuente y hace cuánto; botón “Ver más” solo si hay más de 3; si no hay items: “Sin noticias por ahora”.
- **Vista “Titulares de la crisis”:** lista simple de 0–8 noticias; cada fila: título (máx. 2 líneas), fuente + tiempo, chevron pixel; tap abre link; sin imágenes.
- **Diálogo “Fuentes”:** atribuciones, enlaces a DMH/SEN y aviso legal.
- **Banda de estado:** “Actualizado hace X” / “Datos desactualizados” / “Datos guardados” / “Datos de respaldo” / “Sin conexión”, con icono y texto (no solo color).
- **Pie:** “Fuentes: SIAGUAPY · DMH · SEN · Open-Meteo · medios” y enlace “Avisos oficiales DMH/SEN”; aviso “No es alerta oficial”.

### Wireframe textual de la pantalla principal

```text
┌──────────────────────────────┐
│  MODO ALERTA        [fuentes]│
│  [Asunción] [Concepción] ... │
├──────────────────────────────┤
│  ESCENA PIXEL (Capi + río)   │
│  cielo / nube / lluvia       │
├──────────────────────────────┤
│  RÍO PARAGUAY · Asunción     │
│       9,17 m                 │
│  [● DESASTRE]    ↑ +8 cm     │
│  Nivel/estado: SIAGUAPY 27/12│
│  Tendencia: DMH · 24 h 27/12 │
├──────────────────────────────┤
│  CLIMA              29,8 °C  │
│  Lluvia: 12 mm (3 h)         │
│  Lluvia: 35 mm (24 h)        │
│  Máx 33° · Mín 24°           │
├──────────────────────────────┤
│  TITULARES DE LA CRISIS [ver+]│
│  • Título de noticia 1       │
│    ABC · hace 2 h            │
│  • Título de noticia 2       │
│    La Nación · hace 4 h      │
├──────────────────────────────┤
│  Datos actualizados hace 2 h │
│  No es alerta oficial · DMH/SEN│
└──────────────────────────────┘
```

---

## 6. Movimiento

- Máximo una animación ambiental por pantalla (agua, lluvia o nube).
- Transiciones de estado con `animate*AsState`, 200–300 ms.
- Sin parpadeos fuertes ni flashes; evitar riesgo fotosensible.
- Respetar `Settings.Global.ANIMATOR_DURATION_SCALE` / preferencia de movimiento reducido.

---

## 7. Accesibilidad (criterios medibles)

- Contraste: `ThemeContrastTest` en verde (texto ≥ 4.5:1; estado no textual ≥ 3:1).
- Objetivos táctiles ≥ 48 × 48 dp (chips, botón de refresco, “Ver más”, filas de noticias, botón de fuentes).
- `contentDescription` en iconos, escena (“Carpincho junto al río crecido con baliza”) y banda de estado; decorativos con `contentDescription = null`.
- No depender solo del color; usar texto y forma/icono.
- Texto de fuentes y fechas legible; no reducirlo por debajo de 11–12 sp; soportar 200 % de escala sin cortar nivel, estado ni fuente.
- Navegación con TalkBack: orden de foco lógico (marca → ubicaciones → escena → río → clima → titulares → pie) y anuncio de estado de origen.
- Edge-to-edge: contenido dentro de `WindowInsets.safeDrawing`; nada bajo barras del sistema o gesto.
- Pruebas Compose (Robolectric) para estados con contenido, vacío y offline; checklist manual con TalkBack y 200 % en dispositivo real.

---

## 8. Reglas de producción de assets

- Pixel art a tamaño nativo, sin anti-aliasing ni rotaciones que no sean múltiplos de 90°.
- Escalado con vecino más cercano (`FilterQuality.None` en bitmaps).
- Una sola densidad de píxel en toda la app; no mezclar sprites de distinta resolución.
- Crear sprites e iconos originales; no copiar assets de Nintendo u otros juegos.
- Guardar fuentes editables (Aseprite/PNG) en `design/` y exportar a `res/drawable-nodpi/`.
- En v1 se permite dibujar la escena y los iconos con `Canvas` en Compose si simplifica; mantener grilla y colores de la paleta.
- Incluir `docs/licenses/OFL-Silkscreen.txt` y `docs/licenses/OFL-PixelifySans.txt` antes de M1.6.

---

## 9. Lo que NO queremos

- Estética “Material genérica” con un solo color de acento.
- Emojis como iconos.
- Gradientes, glassmorphism, sombras difusas.
- Pixel art ilegible o decorativo que tape datos.
- Colores de estado que se confundan entre sí o texto de estado con contraste insuficiente.
- Animaciones constantes que gasten batería.
