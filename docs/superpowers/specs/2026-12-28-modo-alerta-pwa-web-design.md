# Modo Alerta Web/PWA — diseño de publicación en GitHub Pages

**Fecha:** 28/12/2026 · **Estado:** implementado en web v1.0.0 (28/12/2026)  
**Base:** repositorio `miravosqueinteresante/modo-alerta`, app Android v1.3.1, snapshot `schema_version = 1`.

---

## 1. Intención y por qué

Hoy la app es solo Android, se instala por APK desde GitHub Releases, y GitHub Pages únicamente publica `snapshot.json`; la raíz del sitio devuelve 404. Se quiere que cualquier persona pueda **usar Modo Alerta directo en el navegador** desde `https://miravosqueinteresante.github.io/modo-alerta/`, sin instalar nada, y que quien prefiera el APK tenga un **botón de descarga** visible que apunte al último Release.

La versión web debe sentirse como la app: misma estética NERV-9, mismos datos oficiales, mismas reglas de honestidad y fail-closed, útil con una mano en el teléfono y también en escritorio, y capaz de seguir mostrando el último snapshot válido si se corta Internet. No reemplaza a la app Android: convive con ella y comparte el mismo `snapshot.json`.

## 2. Objetivos

1. La raíz de Pages sirve la app web/PWA de Modo Alerta (no una landing intermedia).
2. Paridad funcional con Android v1.3.1 salvo lo específico de Android (notificaciones locales quedan para v1.4; no existen todavía):
   - 6 ubicaciones; río, estado oficial, tendencia, atribuciones y rezago; evolución 24 h + referencias históricas; pronóstico DMH; umbrales SIAGUAPY en fichas; clima orientado a lluvia; lluvia en cuencas; titulares; fuentes.
   - **Centro de Crisis** con pestañas, búsqueda de refugios sin acentos, guía plegable, alertas DMH, rutas/servicios, lluvia en cuencas y teléfonos (con `LLAMAR`/`WHATSAPP`/`Fuente`).
   - **Franja fija 911 / 132 / 141** visible sin desplazarse en inicio, titulares y hub; en web usa enlaces `tel:` (en escritorio el navegador decide si abre un manejador).
3. **Botón `DESCARGAR APK`** visible y accesible que descarga el último `app-release.apk` desde GitHub Releases, más enlace secundario a la página del Release (notas y SHA-256).
4. Consumir el mismo `snapshot.json` y el mismo contrato `schema_version = 1`, sin backend ni cambios en el pipeline Python.
5. Funcionar online y offline: app shell precacheado, último snapshot válido en almacenamiento local y respaldo embebido; estados de origen (`LIVE`, `CACHÉ`, `RESPALDO`, `SYNC…`, desactualizado) y validación equivalentes a Android.
6. Instalable como PWA en navegadores compatibles (manifest, iconos, service worker), sin bloquear el uso normal si el navegador no la instala o no soporta service worker.
7. Despliegue atómico de web + snapshot en Pages, con verificación posterior; el snapshot horario **no depende del build web** y el rollback de snapshot no borra ni rompe la web.
8. Seguridad y privacidad equivalentes: sin cuentas, analytics, cookies, publicidad ni CDN externos; snapshot tratado como dato no confiable; sin PII.
9. Línea base de navegadores moderna: últimas versiones de Chrome/Edge, Firefox y Safari/iOS 16+; sin polyfills pesados; degradación explícita si no hay service worker o instalación PWA.

## 3. No objetivos

- No se cambia la app Android ni su versión por este trabajo (el snapshot y su URL siguen iguales).
- No se agregan notificaciones push/locales, geolocalización, cuentas, favoritos, backend, Play Store ni wrapper nativo.
- No se agregan fuentes nuevas ni se modifica el pipeline de datos/compuerta Python.
- No se hace una landing separada: la app es la raíz; el botón de APK vive dentro de la app.
- No se busca SEO/SSR ni indexación avanzada; es una app de consulta.
- No se reemplaza ni se renombra `snapshot.json`; su ruta y formato quedan intactos.

## 4. Anti-objetivos (cómo se vería un mal resultado)

- Que la web invente datos, mezcle fuentes o muestre como vigente un pronóstico/refugio vencido.
- Que un snapshot malicioso o corrupto ejecute HTML/JS (XSS) o rompa la app.
- Que un deploy de web borre el snapshot, o que un rollback deje la raíz sin app.
- Que la app dependa de CDNs/fuentes externas o de GitHub API en tiempo de ejecución.
- Que el service worker sirva `index.html` para `/snapshot.json` o quede una versión vieja mezclada con assets nuevos.
- Que el botón de APK apunte a un asset que no existe o a una URL que haya que actualizar a mano en cada release.
- Que en móvil el contenido esencial quede tapado por el teclado o que los botones midan menos de 48 px.

## 5. Enfoques considerados

### A. PWA estática con Vite + TypeScript + Preact — **elegido**
- `web/` separado, build estático; consume el snapshot por HTTPS same-origin.
- Componentes chicos y testeables, tipos TypeScript para el contrato, service worker y manifest.
- Bundle liviano (Preact), control total de CSP, offline y accesibilidad; tests con Vitest/Testing Library y Playwright.
- Costo: pipeline Node nuevo en CI y lógica de parseo/sanitización portada a TypeScript (se mitiga con vectores de prueba y fixtures compartidos).

### B. Kotlin/Compose Multiplatform Web — descartado
- Compartiría modelos/UI con Android, pero el bundle Wasm/JS pesa varios MB, el arranque en datos móviles es lento, la accesibilidad/SEO y el control de service worker/offline son limitados, y suma un target Gradle complejo. Para una app de crisis que debe abrir rápido, el costo supera el beneficio.

### C. Web mínima sin PWA (HTML + JS vanilla) — descartado
- Más rápida de arrancar, pero sin app shell offline ni instalación, y más frágil de mantener/testear al crecer. El caso de uso (corte de luz/red durante la crecida) justifica el service worker desde el inicio.

## 6. Arquitectura y estructura

```text
web/
├── package.json · package-lock.json · tsconfig.json
├── vite.config.ts · index.html · playwright.config.ts
├── public/
│   ├── fonts/                 # Rajdhani + IBM Plex Mono/Sans self-hosted (mismos TTF que Android)
│   └── icons/                 # icon-192.png, icon-512.png, maskable-512.png + favicon
├── src/
│   ├── main.tsx · app.tsx
│   ├── styles/                # tokens NERV-9 (CSS vars) + estilos responsive
│   ├── data/
│   │   ├── types.ts           # contrato Snapshot/crisis (espejo de SnapshotModels.kt)
│   │   ├── parser.ts          # validación estructural + sanitización (espejo de SnapshotParser.kt)
│   │   ├── formatters.ts      # niveles, fechas, clima, lluvia, umbrales, pronóstico, búsqueda
│   │   ├── repository.ts      # fetch same-origin, validación de calidad, caché y respaldo
│   │   ├── urls.ts            # HTTPS, allowlist de noticias, tel:/WhatsApp
│   │   └── fallback.ts        # importa app/src/main/assets/fallback_snapshot.json (fuente única)
│   ├── ui/                    # componentes Preact (header, strip, río, chart SVG, clima, hub, etc.)
│   └── sw/                    # registro/service worker (vite-plugin-pwa)
├── src/**/*.test.ts(x)        # Vitest + Testing Library
└── e2e/                       # Playwright (Chromium)
```

- **Stack fijado:** Node 24 LTS, npm 11, Vite 7.x, TypeScript 5.x, Preact 10.x, `vite-plugin-pwa` (Workbox), Vitest, `@testing-library/preact`, jsdom, Playwright (Chromium + WebKit en CI). Versiones exactas en `package.json`/`package-lock.json`.
- **Línea base de navegadores:** últimas versiones de Chrome/Edge (escritorio y Android), Firefox y Safari 16+ (macOS/iOS). Build target ES2020; se usan APIs estándar (`fetch`, `AbortController`, `Intl` con `timeZone: 'America/Asuncion'`, `URL`, `localStorage` con fallback). Sin polyfills pesados. E2E obligatorio en Chromium y WebKit; Firefox se verifica como mínimo en CI con un smoke test. La instalación PWA es progresiva: Chrome/Edge ofrecen instalación; iOS Safari usa “Añadir a pantalla de inicio”; si el navegador no soporta service worker, la app sigue funcionando online con respaldo embebido.
- **Rutas:** app en la raíz de Pages bajo `/modo-alerta/`; `vite.config.ts` con `base: '/modo-alerta/'`. `snapshot.json` se pide con `new URL('snapshot.json', document.baseURI)` (mismo origen, `cache: 'no-store'` y `?v=<Date.now()>`). En desarrollo local se puede sobrescribir con `VITE_SNAPSHOT_URL` o servir el respaldo; la URL de producción no depende de una variable de entorno.
- **Estado:** sin router externo; estado de UI en Preact (ubicación seleccionada persistida en `localStorage`, pestaña del hub, búsqueda, acordeón, diálogo de fuentes, vista de titulares). Navegación por estado + `Escape`/back del navegador para cerrar vistas (equivalente al `BackHandler`).
- **Respaldo embebido:** se importa directamente `app/src/main/assets/fallback_snapshot.json` (Vite permite el import JSON; única fuente de verdad, sin copia duplicada). Si el build lo impide, se copia en `prebuild` y un test verifica igualdad byte a byte; se elige la primera opción si es viable.
- **Fuentes:** TTF self-hosted copiados a `web/public/fonts/` con `@font-face` y `font-display: swap`; sin Google Fonts ni CDNs.
- **Iconos:** un SVG fuente NERV-9 y PNG 192/512/maskable generados una vez y versionados; `theme_color`/`background_color` de la paleta NERV-9.

## 7. Datos: contrato, sanitización y seguridad

- El snapshot **no cambia**: `schema_version = 1`, mismas claves, mismos rangos, misma compuerta Python. La web tolera snapshots viejos sin `crisis`, `thresholds`, `river_name`, `milestones` o campos nuevos de clima, igual que Android.
- **Parser TypeScript** espejo de `SnapshotParser.kt`:
  - Estructural: JSON inválido, `schema_version != 1`, `generated_at` inválido, `locations` vacío o sin los 6 IDs esperados → rechazo del candidato.
  - Calidad remota: 6 IDs; ≥4 ubicaciones con `river.level` y ≥4 con `weather`; `generated_at` no más de 10 min futuro; si hay caché, no más viejo que la caché. Si falla, no se reemplaza la caché.
  - Sanitización sin lanzar: enums inválidos a `sin_dato`/`unknown`; números no finitos o fuera de rango a `null`; fechas inválidas a `null`; noticias sin título o URL segura se descartan; snippet recortado a 200; enums de alerta/refugios/guías saneados; `ocupacion_actual`/`estado_operativo` siempre null; nunca se leen ni muestran campos de PII.
  - Fechas/horas: mismas reglas de `America/Asuncion` y offsets que Android (`Intl`/parseo explícito, sin depender de la zona del dispositivo para cálculos de frescura/vencimiento).
- **Red:** timeout de conexión/lectura 10 s con `AbortController`, máximo 2 MB (rechazar `Content-Length` o cuerpo mayor), solo same-origin HTTPS en producción, sin redirecciones a otro origen para el snapshot; `?v=` cache-busting.
- **Almacenamiento:** `localStorage` con clave versionada para el último snapshot válido (JSON + metadatos de origen/hora) y la ubicación seleccionada; escritura atómica lógica (solo se guarda si pasó validación). Fallback embebido si no hay caché válida. No se guardan datos personales.
- **Render seguro:** nunca `innerHTML`/`dangerouslySetInnerHTML` con texto del snapshot; solo nodos/atributos de Preact. Enlaces externos: `target="_blank" rel="noopener noreferrer"`; `https:` obligatorio (sin `http:`, `javascript:`, `data:`), noticias solo con hosts allowlist (ABC Color, La Nación, NPY, La Tribuna, HOY); crisis/alertas solo `https:`; teléfonos solo dígitos (`tel:`); WhatsApp solo por `Dialer`/`wa.me` con número saneado.
- **CSP y privacidad:** meta CSP en producción (`default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; object-src 'none'; base-uri 'self'; form-action 'none'`), sin cookies/analytics/secretos. Si el dev server de Vite necesita websocket/estilos, la CSP estricta se emite solo en el build de producción. **Nota de implementación:** `frame-ancestors` se quitó de la meta porque los navegadores ignoran esa directiva en `<meta>` y registraban error de consola; GitHub Pages no permite cabeceras HTTP propias, por lo que no hay protección de clickjacking por header (app estática sin autenticación; riesgo bajo).
- **Mensajes y estados:** mismos textos que Android en español (`LIVE`, `CACHÉ`, `RESPALDO`, `SYNC…`, `SIN ENLACE`, `SIN TITULARES`, `Sin dato`, avisos de pronóstico/refugios vencidos, `NO ES ALERTA OFICIAL · DMH/SEN`).

## 8. Alcance funcional (paridad con Android v1.3.1)

- **Franja fija de emergencia** (fuera del scroll, arriba): `911 / 132 / 141` con `href="tel:..."`, `aria-label` “Llamar al 911, Policía Nacional” etc.; a tamaño de fuente grande (media query/`rem` ≥ 140 %) roles abreviados `POL./BOMB./AMB.` para que sigan entrando.
- **Header:** `MODO ALERTA`, `MONITOR FLUVIAL // PY`, chip de estado de datos (`LIVE`/`SYNC…`/`CACHÉ`/`RESPALDO`), botón `FUENTES` y botón `DESCARGAR APK`; en móvil pueden envolver en dos filas, en escritorio en una.
- **Selector de 6 ubicaciones** con estado seleccionado y `aria-current`/`aria-pressed`.
- **Inicio:** fila `CENTRO DE CRISIS · Albergues · guía · rutas · ABRIR`; panel río (nombre del río/estación, chip de estado con `SIN CLASIFICACIÓN DE ALERTA` y nota DMH/SEN para Paraná, nivel, tendencia, rezago, pronóstico DMH `OfficialForecastPanel` con vencimiento, umbrales en fichas con `BANDA ACTUAL: …` y relación `X m sobre`/`faltan X m`, gráfica SVG de evolución 24 h con referencias históricas, atribuciones); clima con las mismas métricas y estados de vencimiento; `LLUVIA//CUENCAS`; `CRISIS//FEED` (3 titulares + `ABRIR FEED` si hay más); `StatusBanner` con `Actualizar`; pie de fuentes/aviso legal.
- **Titulares:** lista 0–8, sin imágenes, abrir link validado; estado vacío.
- **Centro de Crisis:** mismas 6 pestañas (`ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS`), pestañas en grid/flow (scroll horizontal a fuente grande), indicador de aviso vigente en `ALERTAS`, pronóstico compacto al inicio del contenido, búsqueda de refugios sin mayúsculas/acentos (`canadon` → `Cañadon Chaqueño`) con limpiar y contador, 6 visibles + `Ver todos (N)`, referencia de ciudad y “Otras ciudades (N)”, vencimiento fail-closed de refugios, guía `DURANTE` por defecto con `VER MÁS`/`OCULTAR` (un tema por etapa), rutas/alertas/lluvia/teléfonos compactos, `tel:`/WhatsApp/fuente, enlaces y textos de seguridad. Safe-area y teclado móvil: el bloque de búsqueda/resultados se mantiene visible al escribir (scroll into view + `visualViewport`/`scrollIntoView`).
- **Fuentes:** diálogo modal con atribuciones actualizadas (incluye HOY), enlaces DMH/SEN y aviso legal; cierre con botón, backdrop y `Escape`, foco atrapado y devuelto.
- **APK:** botón `DESCARGAR APK` con `href="https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk"` (descarga directa de GitHub Releases; siempre el último release), `rel="noopener"`; junto a él o en el diálogo/pie, enlace `Notas y SHA-256` a `https://github.com/miravosqueinteresante/modo-alerta/releases/latest`. Sin llamadas a la API de GitHub en runtime.
- **Sin notificaciones** (igual que v1.3.1); sin permisos del navegador.

## 9. UI/UX NERV-9, responsive y accesibilidad

- Paleta y tipografía equivalentes a `ModoAlertaColors`/`Theme.kt` (fondo profundo, paneles biselados, `ink`, `ink_muted`, naranja/cian/amarillo/rojo de estado con texto explícito; nunca solo color). Tokens en CSS custom properties; componentes con formas biseladas equivalentes.
- Mobile-first: contenido centrado con ancho máximo ~860 px; en escritorio (≥1000 px) inicio en dos columnas (río/pronóstico/gráfica a la izquierda; clima/cuencas/titulares a la derecha) manteniendo el orden lógico en el DOM. El hub usa una columna centrada. En 320 px y con texto al 200 % (zoom del navegador o `font-size` raíz duplicado) nada se corta ni queda inaccesible.
- Objetivos táctiles ≥48×48 px; foco visible de alto contraste; HTML semántico (`header`, `main`, `nav`, `section`, `button`, `a`), `aria-label`/`aria-expanded`/`aria-selected`/`aria-live` para estado de datos, gráfica SVG con `role="img"` y descripción textual equivalente a la app, `prefers-reduced-motion` respetado (transiciones mínimas).
- Estados de carga/error/refresco/offline con texto visible; sin diálogos nativos `alert()`.

## 10. PWA, offline y actualización

- `manifest.webmanifest` (nombre, short_name, descripción en español, `start_url`/`scope` `/modo-alerta/`, `display: standalone`, colores, iconos 192/512/maskable, `lang: es-PY`).
- Service worker con `vite-plugin-pwa`/Workbox: precache de app shell (HTML, JS/CSS hasheados, fuentes, iconos, manifest) y navegación offline a `index.html`. **Excepción obligatoria:** `snapshot.json` no se sirve desde el precache ni se redirige a `index.html` (`navigateFallbackDenylist`/ruta NetworkOnly); lo gestiona la app con `no-store`, validación y caché en `localStorage`.
- `registerType: 'autoUpdate'` (o estrategia equivalente) para que una nueva versión reemplace assets viejos de forma consistente; el registro del SW nunca bloquea el render si falla. En próxima apertura/recarga se toma la versión nueva.
- Primera visita online: instala SW y guarda snapshot; siguientes visitas sin red: app shell + último snapshot válido (`CACHÉ`) o respaldo embebido (`RESPALDO`). Si es la primera visita sin red y sin SW, el navegador mostrará su error (limitación normal de PWA, documentada).
- Botón `Actualizar`/`Refrescar` y carga inicial repiten el fetch con cache-busting; al recuperar conexión (`online`) se reintenta si se estaba en respaldo/caché.
- `localStorage` puede no estar disponible (modo privado/cuota): la app sigue funcionando online con respaldo embebido, sin romper.

## 11. Despliegue, CI y rollback

- **Pages actual:** build_type `workflow`, URL `https://miravosqueinteresante.github.io/modo-alerta/`; `snapshot.yml` (cron cada hora :17 UTC + `workflow_dispatch`) publica `build/pages/snapshot.json`; `rollback.yml` publica solo un snapshot anterior; `verify_deployed.py` valida el snapshot público. La raíz hoy da 404.
- **Snapshot independiente del build web (decisión):** el workflow horario de snapshot **no ejecuta Node/npm**; publica el snapshot recién validado junto con el build web ya construido y versionado en `web/dist/` (salida estática de `npm run build`), que se commitea en `main` junto con el código fuente. Así una falla de npm, de un test web o del registro no retrasa los datos de la app Android; el snapshot sigue fallando cerrado solo por sus propias reglas Python.
  - **Artefacto de Pages unificado:** cada deploy contiene la web (`web/dist` en la raíz) **y** `snapshot.json`. La raíz sirve la app y `/snapshot.json` sigue siendo el mismo contrato para Android.
  - `snapshot.yml` `build`: sin pasos Node. Checkout (trae `web/dist`), Python 3.12, tests Python, `python scripts/build_snapshot.py --out build/pages/snapshot.json`, copiar `web/dist/*` a `build/pages/`, subir `build/pages` como Pages y `build/pages/snapshot.json` como artefacto `snapshot-<run_id>` (se mantiene el contrato de rollback). Disparadores: cron horario, `workflow_dispatch` y `push` a `main` con cambios en `web/dist/**` (para publicar la web apenas se mergea un cambio verificado por CI). Si la compuerta Python falla, no se publica nada (igual que hoy) y se reintenta en la próxima corrida.
  - `rollback.yml`: descarga `snapshot-<run_id>`, valida con la compuerta, copia `web/dist/*` actual (del checkout de `main`) + snapshot viejo a `build/rollback/pages`, sube Pages, despliega y verifica el snapshot. El rollback conserva la web actual; el rollback de web es git revert del commit de `web/` + `web/dist/` (dispara `snapshot.yml` por el push y se publica con snapshot fresco).
  - `verify` de `snapshot.yml`: sigue validando snapshot (gate + `?v=run_id`) y agrega verificación liviana de que la raíz responde 200 con el HTML de la app, `manifest.webmanifest`/`sw.js` responden 200 y el snapshot público coincide. Se implementa en `scripts/verify_deployed.py`/script nuevo con tests.
- **CI (`.github/workflows/ci.yml`):** se agrega job `web` con Node 24: `npm ci`, `npm run test`, `npm run build`, verificación de que `web/dist/` commiteado coincide con el build (`git status --porcelain -- web/dist` vacío; si el build no fuera determinista se resuelve con `--outDir` y verificación de hashes), `npx playwright install --with-deps chromium webkit` y `npm run test:e2e` (Chromium + WebKit + smoke Firefox si el tiempo lo permite). Python/Android existentes no se tocan; `check_docs_links.py` sigue. El flujo de trabajo local solo mergea a `main` con CI verde y `web/dist` actualizado.
- **Bootstrap:** el primer merge de la web incluye `web/dist` y dispara `snapshot.yml`; si por alguna razón no se dispara, se ejecuta `workflow_dispatch`.
- **URLs:** app `https://miravosqueinteresante.github.io/modo-alerta/`; snapshot sin cambios; APK `.../releases/latest/download/app-release.apk`; notas `.../releases/latest`.
- **Versionado web:** versión propia en `web/package.json` (`1.0.0`), inyectada en el pie/fuentes (`WEB v1.0.0`); no requiere nuevo APK ni release de Android. La publicación web se hace al mergear a `main` y despachar `snapshot.yml`; se documenta en `docs/06`, `docs/05`, `docs/02`, README y ADR-013 (PWA y deploy atómico).

## 12. Pruebas y calidad

- **Vitest (unidad):** parser/sanitización con snapshots válidos, parciales, corruptos y hostiles (mismos vectores que Android, incluyendo `snapshot_valid.json` y fallback real), formatters (`faltan/sobre`, fechas, clima, lluvia), calidad/frescura/caché, allowlist de URLs, búsqueda de refugios sin acentos, vencimiento de pronóstico/refugios, `tel:`/WhatsApp, enlaces del botón APK.
- **Testing Library (componentes):** inicio con datos, 6 ubicaciones, Encarnación/CdE (`RÍO PARANÁ`, `SIN CLASIFICACIÓN DE ALERTA`, rezago), Concepción (gráfica/referencias), forecast/umbrales, clima legacy (`Sin dato`), titulares vacíos/lleno, hub (pestañas, búsqueda, guía plegable, alertas sin aviso, refugios vencidos, snapshot sin `crisis`), diálogo de fuentes, estados offline/error/sync.
- **Playwright (E2E build de producción):** Chromium y WebKit (motor Safari/iOS), más smoke en Firefox; interceptar `/snapshot.json` con fixtures/live; verificar render raíz, cambio de ubicación, hub (búsqueda + guía), `DESCARGAR APK` con href correcto y visible, manifest/SW registrados y offline reload con caché o respaldo, sin errores de consola/CSP; viewport móvil 360×740 y desktop.
- **Build/CI:** `npm run test`, `npm run build`, verificación de `web/dist` commiteado, `npm run test:e2e`; `scripts/verify_deployed.py` con tests Python; `lintDebug`/tests Android/Python sin cambios. Sin vulnerabilidades conocidas en `npm audit` (revisar y fijar versiones).
- **Verificación manual:** abrir la URL publicada en Android Chrome, Safari iOS/macOS (si está disponible) y escritorio; usar app, recargar, modo avión tras primera carga, búsqueda con teclado, 200 %, botón APK descarga el `app-release.apk` correcto y el snapshot sigue funcionando para la app Android; Lighthouse/PWA básico (instalable, sin errores de consola). Verificar que un snapshot nuevo se publique aunque el job web de CI esté rojo (snapshot independiente).

## 13. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| Service worker sirve `index.html` para `snapshot.json` | Ruta NetworkOnly + `navigateFallbackDenylist` + test E2E que valida JSON y snapshot. |
| Rollback deja la raíz sin web | Rollback reconstruye web actual + snapshot viejo; verify comprueba ambos. |
| Divergencia parser web vs Android | Vectores/fixtures compartidos y tests espejo; contrato congelado en docs/02. |
| XSS por noticias/snapshot | Render con nodos de Preact, sin HTML crudo, validación de esquemas/URLs, CSP estricta. |
| Falla de npm/build web bloquea snapshot | Snapshot workflow no usa Node; publica `web/dist` versionado y verificado por CI; snapshot independiente y reintento horario propio. |
| Bundle pesado o fuentes lentas | Preact, sin UI kits externos, fuentes locales con `swap`, presupuesto inicial JS+CSS gzip <150 KB (sin fuentes). |
| Confusión de versiones con APK | Botón apunta a `releases/latest`; web muestra su versión propia; notas del release Android no cambian. |

## 14. Decisiones tomadas (para revisar)

1. Stack: Vite + TypeScript + Preact + `vite-plugin-pwa`; Node 24/npm 11; tests Vitest + Testing Library + Playwright (Chromium + WebKit, smoke Firefox).
2. Raíz de Pages = app; sin landing separada; botón APK en header (y enlace a notas/SHA en el Release).
3. Sin cambios en el pipeline Python, snapshot ni APK Android; fallback web usa el mismo archivo de `app/src/main/assets`.
4. Deploy unificado web + snapshot en `snapshot.yml` y `rollback.yml`; **snapshot independiente del build web**: `web/dist` se commitea y verifica en CI, y el workflow horario no ejecuta Node/npm. Rollback conserva la web actual.
5. Línea base moderna: Chrome/Edge/Firefox actuales + Safari/iOS 16+; sin polyfills pesados; instalación PWA progresiva.
5. Fuentes self-hosted; sin CDNs, analytics ni GitHub API en runtime.
6. CSP estricta en producción, render seguro sin HTML crudo; `localStorage` para snapshot/ubicación, con degradación si no está disponible.
7. Paridad funcional con v1.3.1 salvo notificaciones; diseño responsive mobile-first con dos columnas en escritorio.
8. La web se versiona como `web 1.0.0`; su publicación es continua desde `main` (sin release de Android nuevo).

## 15. Pendiente para el plan de implementación

- Orden de tareas, estimación y criterios de aceptación por fase.
- Nombres definitivos de componentes/archivos y detalles de CSS/íconos.
- Estrategia exacta para generar iconos PNG y para el import del fallback desde `app/`.
- Tests y checklist de verificación final en Pages publicada.
