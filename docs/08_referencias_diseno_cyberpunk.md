# Referencias de diseño cyberpunk — Modo Alerta NERV-9

**Fecha:** 27/12/2026  
**Uso:** documento de investigación que fundamenta la identidad visual [`03_identidad_visual_cyberpunk.md`](03_identidad_visual_cyberpunk.md) y el rediseño v1.1.0.

---

## 1. Pregunta de diseño

¿Cómo pasar de una estética pixel art 16 bits (poco legible y con una escena de mascota/barco que no aportaba al dato) a un HUD cyberpunk con personalidad, sin perder claridad ni convertir la pantalla en ruido visual?

Restricciones: app Android de consulta rápida, presupuesto cero, sin assets propietarios, fuentes OFL, contraste accesible, todas las secciones existentes se mantienen.

---

## 2. Hallazgos por referencia

### 2.1 Cyberpunk 2077 — Night City

- Identidad de HUD basada en tipografía técnica cuadrada (**Rajdhani**, con Orbitron/Blender como secundarias), amarillo ácido, cian y rojo sobre negro, paneles angulosos, scanlines y glitch.
- La crítica de UX señala un riesgo claro: **exceso de rojo y de elementos decorativos** que compiten con la información; el color debe tener un código consistente y la decoración quedar en segundo plano.
- Lección aplicada: usar la energía de Night City (cortes biselados, retícula, acento amarillo) pero **reservar el rojo para desastre/error** y no llenar la pantalla de adornos.

Fuentes: [Interface In Game — Cyberpunk 2077 UX/UI Critique](https://interfaceingame.com/articles/cyberpunk-2077-ux-ui-critique/), [Prototypr — UX Analysis of Cyberpunk 2077's HUD](https://prototypr.io/post/a-ux-analysis-of-cyberpunk-2077s-hud), [Fonts In Use — Cyberpunk 2077](https://fontsinuse.com/uses/60926/cyberpunk-2077-video-game), [Behance — Cyberpunk 2077 UI](https://www.behance.net/gallery/118663901/Cyberpunk-2077User-Interface-(Part-1)).

### 2.2 Neon Genesis Evangelion — NERV/MAGI

- HUD de comando con **naranja de peligro sobre negro**, tipografía condensada en mayúsculas (Neue Helvetica condensada + Eurostile extendida en paneles), etiquetas técnicas, retículas, franjas de advertencia y lecturas numéricas grandes.
- Fuerte carga de urgencia y autoridad sin depender de neón; la compresión mecánica de la tipografía es parte de la identidad.
- Lección aplicada: paneles rectangulares/biselados, naranja como acento de marca/actual, etiquetas mayúsculas cortas, franja de advertencia solo en estados críticos y número de nivel enorme.

Fuentes: [Peiran Tan — Neon Genesis Evangelion](https://peirantan.com/blog/neon-genesis-evangelion/), [Fonts In Use — Neon Genesis Evangelion](https://fontsinuse.com/uses/28760/neon-genesis-evangelion), [NERV/MAGI tactical design system](https://github.com/shocknawe/evangelion-mui-theme/blob/main/design-system.html).

### 2.3 Ghost in the Shell — Section 9

- Terminales color fósforo/cian sobre negro-verde, datos monoespaciados, líneas finas, retículas, ventanas translúcidas y overlays de diagnóstico.
- La crítica de interfaces advierte que un esquema de un solo color reduce la legibilidad; conviene separar datos vivos, alertas y estructura.
- Lección aplicada: **cian fósforo** para datos vivos/gráfica, IBM Plex Mono para telemetría y fuentes, retícula tenue y translucidez sutil; el resto de los estados usa tokens diferenciados.

Fuentes: [HUDS+GUIS — Ghost in the Shell FUI](https://www.hudsandguis.com/home/2017/4/17/ghostintheshell-fui), [HUDS+GUIS — Ghost in the Shell 2](https://www.hudsandguis.com/home/2011/10/17/ui-design-ghost-in-the-shell-2), [Sci-fi Interfaces — Report Card: Ghost in the Shell](https://scifiinterfaces.com/2013/08/26/report-card-ghost-in-the-shell/).

---

## 3. Síntesis NERV-9

| Dimensión | Decisión | Origen |
|---|---|---|
| Base | Negro grafito `#05080D`, paneles `#0B121B`/`#111D2A` | Night City + GitS |
| Acento de marca/actual | Naranja `#FF6B1A` | NERV |
| Dato vivo/gráfica | Cian `#45E6FF` | Ghost in the Shell |
| Foco/alerta | Amarillo `#FFD43B` | Cyberpunk 2077 |
| Estados | verde menta, amarillo, naranja crítico, rojo | Código semántico consistente |
| Display/números | Rajdhani (OFL) | Cyberpunk 2077 / HUD técnico |
| Texto | IBM Plex Sans (OFL) | legibilidad |
| Telemetría | IBM Plex Mono (OFL) | terminal GitS |
| Paneles | Bisel 12 dp, borde 1 dp, cabecera mono, índice, ticks | NERV + 2077 |
| Atmósfera | Retícula 36 dp, scanline 4 dp alpha bajo, glow radial leve | GitS + 2077 |
| Héroe | Gráfica de hitos de altura del río con actual destacado | propuesta del autor |

---

## 4. Anti-patrones evitados

- Rojo como color decorativo dominante (crítica al HUD de Cyberpunk 2077).
- Glitch/parpadeo constante y scanlines de alto contraste que dificulten leer.
- Un solo color para todo (crítica a interfaces monocromas de GitS).
- Párrafos en mayúsculas o tipografías display para texto corrido.
- Fuentes pixel, mascotas o escenas decorativas que no aportan al dato.
- Copiar logos, tipografías propietarias, sprites o assets de los juegos/animes.

---

## 5. Validación

- Contraste calculado en `ThemeContrastTest` (ver [`03_identidad_visual_cyberpunk.md`](03_identidad_visual_cyberpunk.md) §2).
- Pruebas Compose/Robolectric de los estados, gráfica y tamaños táctiles.
- Verificación visual y de fuente al 200 % en dispositivo Android 16 antes del release `v1.1.0`.
