# Modo Alerta Web/PWA Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Publicar Modo Alerta como PWA en `https://miravosqueinteresante.github.io/modo-alerta/`, usable directo en el navegador, offline, con paridad funcional v1.3.1 y un botón `DESCARGAR APK` al último Release, sin cambiar el snapshot ni la app Android.

**Architecture:** Sitio estático `web/` (Vite + TypeScript + Preact + `vite-plugin-pwa`) que consume el mismo `snapshot.json` same-origin, con parser/sanitizador y formatters espejo de Android, caché en `localStorage` y respaldo embebido. `web/dist/` se versiona y verifica en CI; `snapshot.yml` publica en Pages `web/dist` + snapshot fresco sin ejecutar Node (snapshot independiente del build web). `rollback.yml` conserva la web actual y restaura el snapshot anterior.

**Tech Stack:** Node 24 LTS, npm 11, Vite 7.x, TypeScript 5.x, Preact 10.x, `vite-plugin-pwa` (Workbox), Vitest, Testing Library (Preact), jsdom, Playwright (Chromium + WebKit + smoke Firefox), Python 3.12 (scripts/workflows existentes).

**Spec:** `docs/superpowers/specs/2026-12-28-modo-alerta-pwa-web-design.md`

**Estado:** implementado y publicado (web v1.0.0, 28/12/2026); tareas 1–12 completadas.

## Global Constraints

- App URL raíz: `https://miravosqueinteresante.github.io/modo-alerta/` (`base: '/modo-alerta/'`). Snapshot sin cambios en `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`.
- `schema_version = 1`; no se modifica el pipeline Python, la compuerta, el snapshot ni la app Android por este trabajo.
- Botón APK: `https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk`; notas/SHA: `https://github.com/miravosqueinteresante/modo-alerta/releases/latest`. **Nunca crear un GitHub Release nuevo para la web** (rompería `releases/latest/download/app-release.apk`); el último Release debe seguir siendo `v1.3.1` con su APK.
- Navegadores: últimas versiones de Chrome/Edge/Firefox y Safari/iOS 16+; build target ES2020; sin polyfills pesados; PWA progresiva (si no hay service worker, la app sigue online).
- Paleta NERV-9 exacta: `#05080D`, `#0B121B`, `#111D2A`, `#274257`, `#173247`, `#E9F2F4`, `#93A8B8`, `#FF6B1A`, `#45E6FF`, `#FFD43B`, `#2EE6A6`, `#FF8A1F`, `#FF3B5C`; fuentes self-hosted Rajdhani, IBM Plex Sans, IBM Plex Mono (TTF desde `app/src/main/res/font/`). Sin CDNs, Google Fonts, analytics, cookies ni GitHub API en runtime.
- Seguridad: render solo con nodos/atributos Preact (nunca `innerHTML` con datos); URLs externas `https:` validadas; noticias solo allowlist `www.abc.com.py`, `www.lanacion.com.py`, `www.npy.com.py`, `www.latribuna.com.py`, `www.hoy.com.py`; `target="_blank" rel="noopener noreferrer"`; CSP estricta en producción; `localStorage` solo snapshot válido + ubicación; sin PII.
- Deploy: `snapshot.yml` **no ejecuta Node/npm**; copia `web/dist/` versionado + snapshot fresco y verifica ambos. `rollback.yml` copia `web/dist/` actual + snapshot antiguo. CI verifica que `web/dist/` commiteado coincida con `npm run build`. Git local con identidad noreply; sin merges web.
- Tests y builds deben pasar en cada tarea: `cd web; npm run test` y `npm run build`; al final `npm run test:e2e`, `pytest scripts/tests -q`, `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, y `python scripts/check_docs_links.py`.
- Copy de UI en español, mayúsculas HUD donde Android las usa (`LIVE`, `CACHÉ`, `RESPALDO`, `DESCARGAR APK`, `VOLVER`, `ABRIR`, `LLAMAR`, etc.); objetivos táctiles ≥48 px; foco visible; `aria-*`; `prefers-reduced-motion`.
- TDD: escribir el test que falla, correrlo para ver el fallo, implementar lo mínimo, correr y commitear por tarea.
- Trabajar en una rama local `feat/pwa-web` creada al inicio; merge local `--no-ff` a `main` solo con CI verde y sin merges web (identidad git noreply).

## Review Focus

1. **Service worker/snapshot:** `/snapshot.json` nunca debe devolverse como HTML ni quedar atrapado en un precache viejo; la app debe pedir JSON con `cache: 'no-store'` y validarlo. Test: E2E Task 10 (respuesta JSON, offline reload, SW scope).
2. **Snapshot hostil/corrupto:** títulos/URLs de noticias con HTML o esquemas peligrosos, números no finitos/fuera de rango, umbrales/refugios inválidos no deben ejecutar código ni romper la UI. Tests: parser/render Task 2 y Task 7.
3. **Almacenamiento no disponible o corrupto:** `localStorage` bloqueado, lleno o con JSON inválido debe degradar a respaldo sin crash ni pantalla en blanco. Tests: Tasks 4 y 5.
4. **Despliegue/rollback:** un build web fallido no debe bloquear el snapshot horario; un rollback no debe borrar la app web ni romper `/snapshot.json`; la raíz nunca debe quedar 404. Tests: workflow text tests + verify script Task 11; check en vivo Task 12.
5. **Móvil con teclado y texto al 200 %:** la franja 911/132/141, el botón APK, la búsqueda de refugios y sus resultados deben seguir visibles/usables sin desborde horizontal. Tests: E2E Task 10 (viewport 360×740, `font-size: 200%`, búsqueda) y ARIA/touch Task 5 y 8.

---

### Task 1: Scaffold web/PWA, tokens NERV-9, fuentes e iconos

**Files:**
- Create: `web/package.json`, `web/package-lock.json`, `web/tsconfig.json`, `web/vite.config.ts`, `web/index.html`, `web/src/vite-env.d.ts`
- Create: `web/src/main.tsx`, `web/src/app.tsx`, `web/src/app.test.tsx`, `web/src/test/setup.ts`
- Create: `web/src/styles/tokens.css`, `web/src/styles/app.css`
- Create: `web/public/fonts/*.ttf` (copiar los 9 TTF de `app/src/main/res/font/`)
- Create: `web/scripts/generate_icons.py`, `web/public/icons/icon.svg`, `icon-192.png`, `icon-512.png`, `maskable-512.png`
- Modify: `.gitignore` (agregar `web/node_modules/`, `web/coverage/`, `web/playwright-report/`, `web/test-results/`; **no** ignorar `web/dist/`)

**Interfaces:**
- Produces: `App` component exportado desde `web/src/app.tsx`; tokens CSS (`--bg-deep`, `--bg-panel`, `--bg-raised`, `--outline`, `--grid`, `--ink`, `--ink-muted`, `--orange`, `--cyan`, `--yellow`, `--mint`, `--orange-critical`, `--red`); build con `base: '/modo-alerta/'`, manifest, `sw.js` y CSP de producción.

- [ ] **Step 1: Escribir test de humo que falla**

`web/src/app.test.tsx`:
```tsx
import { render, screen } from '@testing-library/preact'
import { App } from './app'

it('renders app shell heading and loading placeholder', () => {
  render(<App />)
  expect(screen.getByRole('heading', { name: 'MODO ALERTA' })).toBeInTheDocument()
  expect(screen.getByText('INICIALIZANDO SNAPSHOT…')).toBeInTheDocument()
})
```

- [ ] **Step 2: Instalar dependencias y crear configuración base**

`web/package.json` con `"type":"module"`, `"version":"1.0.0"`, scripts exactos: `"dev":"vite"`, `"build":"tsc --noEmit && vite build"`, `"preview":"vite preview --strictPort"`, `"test":"vitest run"`, `"test:e2e":"npm run build && playwright test"`, `"icons":"python scripts/generate_icons.py"`. Dependencias: `preact`; dev: `@preact/preset-vite`, `vite`, `typescript`, `vite-plugin-pwa`, `vitest`, `jsdom`, `@testing-library/preact`, `@testing-library/jest-dom`, `@testing-library/user-event`, `@types/node`, `@playwright/test`. Instalar con `npm install` (lockfile commiteado, versiones fijadas).

`web/vite.config.ts`:
- `base: '/modo-alerta/'`; plugin `preact()`; `VitePWA({ registerType:'autoUpdate', injectRegister:'auto', includeAssets:['icons/*.png','icons/*.svg','fonts/*.ttf'], manifest:{ name:'Modo Alerta', short_name:'Modo Alerta', description:'Monitor fluvial y centro de crisis de Paraguay', lang:'es-PY', start_url:'/modo-alerta/', scope:'/modo-alerta/', display:'standalone', background_color:'#05080D', theme_color:'#05080D', icons:[192,512,maskable] }, workbox:{ globPatterns:['**/*.{js,css,html,png,svg,ttf,webmanifest}'], navigateFallback:'/modo-alerta/index.html', navigateFallbackDenylist:[/\/snapshot\.json$/] } })`.
- Plugin `transformIndexHtml` solo en `command === 'build'` que inyecta `<meta http-equiv="Content-Security-Policy" content="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; object-src 'none'; base-uri 'self'; form-action 'none'; frame-ancestors 'none'">`.
- `test: { environment:'jsdom', setupFiles:'./src/test/setup.ts', globals:true, css:true }`; `alias '@fallback'` apuntando a `../app/src/main/assets/fallback_snapshot.json`; `server.fs.allow: ['..']`.
- `tsconfig.json`: `strict`, `jsxImportSource: 'preact'`, `moduleResolution: 'bundler'`, `types: ['vitest/globals','@testing-library/jest-dom','node']`, `noEmit`.

`web/index.html`: `lang="es-PY"`, meta viewport `width=device-width, initial-scale=1, viewport-fit=cover`, `theme-color #05080D`, title `Modo Alerta`, `<div id="app"></div>`, `<script type="module" src="/src/main.tsx">`. `src/main.tsx` monta `<App />`; `src/test/setup.ts` importa `@testing-library/jest-dom/vitest` y hace cleanup en `afterEach`.

Copiar fuentes: `Copy-Item app\src\main\res\font\*.ttf web\public\fonts\`; `tokens.css` declara los `@font-face` (`Rajdhani` 500/600/700, `IBM Plex Sans` 400/500/600, `IBM Plex Mono` 400/500/600, `font-display: swap`) y variables de paleta; `app.css` define fondo `#05080D` y grilla HUD sutil.

Crear `web/scripts/generate_icons.py` (stdlib `zlib`/`struct`, sin dependencias) que genere `icon-192.png`, `icon-512.png`, `maskable-512.png` con fondo oscuro, borde naranja y marca geométrica cian/naranja; escribir `public/icons/icon.svg` a mano con la misma marca. Ejecutar `cd web; npm run icons`.

- [ ] **Step 3: Implementar `App` mínimo y verificar fallo/paso**

`app.tsx` devuelve `<h1>MODO ALERTA</h1>` y `<p>INICIALIZANDO SNAPSHOT…</p>`; correr `npm run test` (debe pasar) y `npm run build` (debe generar `dist/index.html`, `dist/manifest.webmanifest`, `dist/sw.js`). Verificar además que `dist/index.html` contiene el meta CSP.

- [ ] **Step 4: Commit**

```bash
git add .gitignore web
git commit -m "feat(web): scaffold Vite Preact PWA shell with NERV-9 tokens"
```

---

### Task 2: Contrato de datos, URLs seguras y parser/sanitizador TypeScript

**Files:**
- Create: `web/src/data/types.ts`, `web/src/data/parser.ts`, `web/src/data/urls.ts`, `web/src/data/parser.test.ts`, `web/src/data/urls.test.ts`, `web/src/test/fixtures.ts`

**Interfaces:**
- Produce: `parseSnapshot(raw: unknown): Snapshot`; `class SnapshotParseError extends Error`; `NEWS_ALLOWED_HOSTS: ReadonlySet<string>`; `isSafeHttpsUrl(raw: string): boolean`; `isSafeNewsUrl(raw: string): boolean`; `isSafeDial(number: string): boolean`; `telHref(dial: string): string | null`; `whatsAppUrl(dial: string): string | null`.
- Tipos camelCase espejo de `app/src/main/java/com/modoalerta/app/data/SnapshotModels.kt`: `Snapshot { schemaVersion; generatedAt; timezone; locations: LocationSnapshot[]; news: NewsInfo|null; crisis: CrisisInfo|null }`, `LocationSnapshot { id; name; department; latitude; longitude; riverName; river: RiverInfo|null; weather: WeatherInfo|null }`, `RiverInfo { station; level; trend; thresholds; milestones }`, `RiverLevel { valueM; status; observedAt; source; sourceUrl }`, `RiverTrend { changeCm; period; observedAt; source; sourceUrl }`, `RiverThresholds { alertaM; criticoM; desastreM; source; sourceUrl }`, `RiverMilestone`, `WeatherInfo`, `HourlyWeather`, `NewsInfo`, `NewsItem`, `CrisisInfo`, `ForecastInfo`, `ForecastStation`, `EmergencyContactsInfo`, `EmergencyContact`, `SheltersInfo`, `NationalShelterContext`, `ShelterCity`, `ShelterItem` (incluye `ocupacionActual: null`, `estadoOperativo: null` siempre), `ShelterReference`, `RoadsServicesInfo`, `RoadEvent`, `CrisisLink`, `OfficialAlertsInfo`, `DmhAviso`, `GuidanceInfo`, `GuidanceSections`, `GuidanceItem`, `BasinRainInfo`, `RainBasin`, `RainPoint`, `DailyRain`.
- Tests helper `web/src/test/fixtures.ts`: `readRepoJson(relPath: string): unknown` con `readFileSync(new URL('../../../' + relPath, import.meta.url), 'utf8')`; `readSnapshotFixtureRaw()`, `readFallbackRaw()`, `FIXTURE_NOW_MS = Date.parse('2026-12-27T19:30:00-03:00')`.

- [ ] **Step 1: Escribir tests de URLs y parser que fallan**

`urls.test.ts`:
```ts
expect(isSafeNewsUrl('https://www.abc.com.py/1')).toBe(true)
expect(isSafeNewsUrl('https://www.hoy.com.py/')).toBe(true)
for (const bad of ['http://www.abc.com.py/1','https://evil.com/x','https://user@www.abc.com.py/x','https://www.abc.com.py:8443/x','javascript:alert(1)',' https://www.abc.com.py/1','x'.repeat(2049)]) expect(isSafeNewsUrl(bad)).toBe(false)
expect(isSafeHttpsUrl('https://wa.me/595975635041')).toBe(true); expect(isSafeHttpsUrl('http://x.com')).toBe(false)
expect(isSafeDial('0213269566')).toBe(true); expect(isSafeDial('javascript:alert(1)')).toBe(false)
expect(telHref('0213269566')).toBe('tel:0213269566'); expect(telHref('abc')).toBeNull()
expect(whatsAppUrl('595975635041')).toBe('https://wa.me/595975635041'); expect(whatsAppUrl('123')).toBeNull()
```

`parser.test.ts` (casos clave):
```ts
const raw = readSnapshotFixtureRaw()
it('parses the shared fixture with six locations and crisis data', () => {
  const s = parseSnapshot(raw)
  expect(s.locations.map((l) => l.id)).toEqual(['asuncion','concepcion','villeta','pilar','encarnacion','ciudad_del_este'])
  const a = s.locations[0]
  expect(a.river?.level).toMatchObject({ valueM: 9.17, status: 'desastre', observedAt: '2026-12-27', source: 'SIAGUAPY' })
  expect(a.river?.thresholds).toMatchObject({ alertaM: 4.5, criticoM: 5.5, desastreM: 8 })
  expect(s.crisis?.forecast?.emitidoEn).toBe('2026-12-23')
  expect(s.crisis?.forecast?.estaciones?.[0]).toMatchObject({ locationId: 'asuncion', minM: 9.5, maxM: 9.7 })
  expect(s.crisis?.shelters?.asuncion?.items).toHaveLength(3)
  expect(s.crisis?.shelters?.asuncion?.items?.[0]).toMatchObject({ nombre: 'Cañadon Chaqueño', ocupacionActual: null, estadoOperativo: null })
  expect(s.crisis?.emergencyContacts?.items).toHaveLength(11)
  expect(s.crisis?.basinRain?.basins).toHaveLength(2)
})

it('tolerates snapshots without crisis, thresholds or river_name', () => {
  const minimal = { ...raw, crisis: undefined, locations: (raw as any).locations.map((l: any) => ({ ...l, river: { ...l.river, thresholds: undefined }, river_name: undefined })) }
  const s = parseSnapshot(minimal)
  expect(s.crisis).toBeNull()
  expect(s.locations[0].river?.thresholds).toBeNull()
  expect(s.locations[4].riverName).toBeNull()
})

it('rejects invalid JSON shape, schema_version and missing locations', () => {
  expect(() => parseSnapshot(null)).toThrow(SnapshotParseError)
  expect(() => parseSnapshot({ ...(raw as object), schema_version: 2 })).toThrow(SnapshotParseError)
  expect(() => parseSnapshot({ ...(raw as object), locations: [] })).toThrow(SnapshotParseError)
})

it('sanitizes bad numbers/enums, unsafe news and invalid thresholds', () => {
  // clonar raw: level value_m=999/status="raro" → valueM=null/status="sin_dato";
  // news item con url="javascript:alert(1)" se descarta; url con host permitido se conserva;
  // thresholds desordenados se descartan (null); shelter con ocupacion_actual="lleno" queda null;
  // forecast con valido_hasta inválido se conserva con validoHasta=null.
})

it('parses the embedded fallback snapshot and includes HOY news', () => {
  const s = parseSnapshot(readFallbackRaw())
  expect(s.locations).toHaveLength(6)
  expect(s.news?.items.some((i) => i.source === 'HOY')).toBe(true)
})
```
Agregar casos de `NaN`/Infinity, fechas inválidas, hourly 0/26 entradas, `weather_code` fuera de rango, `milestones` inválidos, `guidance` ausente, `shelters.valid_until` inválido, y PII desconocida ignorada.

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/data/parser.test.ts src/data/urls.test.ts`
Expected: FAIL (módulos `./parser`/`./urls` inexistentes).

- [ ] **Step 3: Implementar URLs y tipos/parser**

`urls.ts`: allowlist exacta de hosts, rechazo de URL >2048 o con espacios extremos, esquema `https`, sin `userInfo`, puerto `-1` o `443`, host no vacío; `isSafeDial` con `^[0-9+*#]{2,20}$`; `telHref` devuelve `tel:${dial.trim()}` si es seguro; `whatsAppUrl` solo `^[0-9]{8,15}$` → `https://wa.me/${dial}`.

Portar `SnapshotModels.kt`/`SnapshotParser.kt` a camelCase. Reglas: estructural lanza `SnapshotParseError`; sanitización nunca lanza; `level.valueM` finito `[-5,45]`, `trend.changeCm` finito `[-500,500]`, `status` en `{normal,alerta,critico,desastre,sin_dato}` si no `sin_dato`; clima con rangos del contrato docs/02; `hourly` 1–25; `weather_code` entero `0..99`; `thresholds` solo si `alerta < critico < desastre`; noticias solo con `isSafeNewsUrl`; títulos/snippets sin caracteres de control y snippet ≤200; `crisis` y subsecciones opcionales; `ocupacionActual`/`estadoOperativo` siempre `null`; nunca copiar campos desconocidos/PII.

- [ ] **Step 4: Correr tests y build**

Run: `cd web && npm run test && npm run build`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add web/src/data web/src/test/fixtures.ts
git commit -m "feat(web): add snapshot types, parser, sanitizer and URL safety"
```

---

### Task 3: Formatters, búsqueda y estado de datos

**Files:**
- Create: `web/src/data/formatters.ts`, `web/src/data/status.ts`, `web/src/data/formatters.test.ts`, `web/src/data/status.test.ts`

**Interfaces:**
- Produce: `formatLevel(valueM: number|null): string`, `formatTrend(changeCm: number|null): string`, `statusLabel(status: RiverStatus): string`, `conditionLabel(condition: WeatherCondition): string`, `weatherCodeLabel(code: number|null): string|null`, `weatherConditionLabel(weather: WeatherInfo|null): string`, `rainNowLabel(weather: WeatherInfo|null): string|null`, `rainNext3h(weather, nowMs)`, `rainNext24h`, `rainProbabilityNext3h`, `rainProbabilityNext24h`, `tempMax24h`, `tempMin24h`, `formatTemp`, `formatPercent`, `formatWind`, `formatMm`, `formatDate`, `formatDateFull`, `formatDateTime`, `formatAge`, `formatRelativeTime`, `thresholdRelation`, `formatMeterRange`, `formatPeakWindow`, `formatUncertainty`, `formatCount`, `isForecastExpired`, `isOfficialForecastExpired`, `isShelterDirectoryExpired`, `basinAverageLastDays`, `normalizeSearch(s: string): string`, `filterShelters(items: ShelterItem[], query: string): ShelterItem[]`, `firstSentence(text: string): string`; `status.ts`: `STALE_AFTER_MS`, `DataChipState`, `dataChipState`, `dataChipLabel`.

- [ ] **Step 1: Escribir tests que fallan**

```ts
// formatters.test.ts
expect(formatLevel(9.17)).toBe('9,17 m'); expect(formatLevel(null)).toBe('Sin dato')
expect(formatTrend(14)).toBe('+14 cm'); expect(formatTrend(-118)).toBe('-118 cm'); expect(formatTrend(0)).toBe('0 cm')
expect(statusLabel('critico')).toBe('Crítico'); expect(statusLabel('otro' as any)).toBe('Sin dato')
expect(weatherCodeLabel(99)).toBe('Tormenta con granizo'); expect(weatherCodeLabel(51)).toBe('Llovizna')
expect(rainNowLabel({ ...weatherFixture, precipitationMm: 0.4 })).toBe('Lloviendo ahora · 0,4 mm')
expect(formatTemp(29.8)).toBe('29,8 °C'); expect(formatWind(11.4)).toBe('11,4 km/h'); expect(formatPercent(65.6)).toBe('66 %'); expect(formatMm(12.46)).toBe('12,5 mm')
expect(formatDate('2026-12-27')).toBe('27/12'); expect(formatDateFull('2026-12-27')).toBe('27/12/2026')
expect(formatDateTime('2026-12-27T17:30:00-03:00')).toBe('27/12 17:30')
expect(thresholdRelation(9.17, 8)).toBe('1,17 m sobre'); expect(thresholdRelation(9.37, 9.5)).toBe('faltan 0,13 m')
expect(formatMeterRange(9.5, 9.7)).toBe('9,50–9,70 m'); expect(formatMeterRange(9.7, 9.7)).toBe('9,70 m')
expect(formatPeakWindow('2026-12-26','2027-01-05')).toBe('26/12–05/01'); expect(formatUncertainty(0.2)).toBe('±0,20 m')
expect(formatCount(1100)).toBe('1.100')
expect(isOfficialForecastExpired(forecast, FIXTURE_NOW_MS)).toBe(false)
expect(isShelterDirectoryExpired(shelters, FIXTURE_NOW_MS)).toBe(false)
expect(basinAverageLastDays(basin, 7)).toBeCloseTo(10.5)
expect(filterShelters(items, 'canadon').map(i => i.nombre)).toEqual(['Cañadon Chaqueño'])
expect(firstSentence('Cortá la luz. Si entra agua, no uses ascensores.')).toBe('Cortá la luz.')
// rainNext3h/24h, rainProbability*, tempMax/Min, weatherConditionLabel, rain labels y vencimiento con reloj fijo como en Android.

// status.test.ts
expect(dataChipLabel(dataChipState('remote', 60_000, false))).toBe('LIVE')
expect(dataChipLabel(dataChipState('remote', 4 * 60 * 60 * 1000, false))).toBe('DESACTUALIZADO')
expect(dataChipLabel(dataChipState('cache', 60_000, false))).toBe('CACHÉ')
expect(dataChipLabel(dataChipState('bundled', 60_000, false))).toBe('RESPALDO')
expect(dataChipLabel(dataChipState('remote', 60_000, true))).toBe('SYNC…')
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/data/formatters.test.ts src/data/status.test.ts`
Expected: FAIL.

- [ ] **Step 3: Implementar**

Portar `Formatters.kt` (`Format`, `DataStatus.kt`) con las firmas del spec. Fechas siempre con zona `America/Asuncion` vía `Intl.DateTimeFormat('es-PY', { timeZone:'America/Asuncion', ... })`; no depender de la zona del entorno. `formatDateTime` devuelve `dd/MM HH:mm`; `formatAge` `"recién"`, `"hace N min"`, `"hace N h"`, `"hace N d"`; `formatRelativeTime` usa la misma lógica. `formatLevel`/`formatMeterRange`/`formatUncertainty` usan coma decimal y `formatCount` miles con punto.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src/data web/src/test
git commit -m "feat(web): port formatters, search and data status"
```

---

### Task 4: Repositorio: fetch same-origin, calidad, caché y respaldo

**Files:**
- Create: `web/src/data/fallback.ts`, `web/src/data/repository.ts`, `web/src/data/repository.test.ts`, `web/src/test/helpers.ts`

**Interfaces:**
- `fallback.ts`: `export const FALLBACK_SNAPSHOT_RAW: unknown` (import JSON de `@fallback`).
- `repository.ts`:
```ts
export type SnapshotOrigin = 'remote' | 'cache' | 'bundled'
export interface LoadedSnapshot { snapshot: Snapshot; origin: SnapshotOrigin; loadedAt: number; generatedAtMs: number }
export interface SnapshotStorage { read(): string | null; write(raw: string): void }
export interface RemoteFetcher { fetchSnapshot(nowMs: number): Promise<string> }
export class SnapshotRefreshError extends Error {}
export class SnapshotUnavailableError extends Error {}
export function createHttpFetcher(url?: () => string, timeoutMs?: number, maxBytes?: number): RemoteFetcher
export function createBrowserRepository(now?: () => number): SnapshotRepository
export class SnapshotRepository {
  constructor(deps: { remote: RemoteFetcher; storage: SnapshotStorage; fallbackRaw: unknown; now: () => number })
  bootstrap(nowMs?: number): LoadedSnapshot
  async refresh(current: LoadedSnapshot | null, nowMs?: number): Promise<LoadedSnapshot>
}
```
- `helpers.ts`: `memoryStorage(initial?: Record<string,string>)` con `.data`, `testRepository(overrides)` usando fixture y respaldo real, `FIXTURE_NOW_MS`.

- [ ] **Step 1: Tests que fallan**

```ts
it('bootstrap falls back to embedded snapshot when no cache', () => {
  const repo = testRepository();
  const loaded = repo.bootstrap(FIXTURE_NOW_MS);
  expect(loaded.origin).toBe('bundled');
  expect(loaded.snapshot.locations).toHaveLength(6);
});
it('bootstrap uses valid cached raw and ignores corrupt cache', () => { /* storage con fixture → origin cache; storage basura → bundled */ });
it('refresh fetches, validates, saves raw and returns remote', async () => {
  const storage = memoryStorage();
  const repo = testRepository({ storage });
  const loaded = await repo.refresh(null, FIXTURE_NOW_MS);
  expect(loaded.origin).toBe('remote');
  expect(storage.data['modo-alerta.snapshot.v1']).toContain('"schema_version"');
});
it('refresh rejects older-than-cache, future >10min and low-quality snapshots without overwriting cache', async () => { /* variar raw; esperar SnapshotRefreshError; storage.data sin cambios */ });
it('storage write failure still returns remote snapshot', async () => { /* storage.write lanza QuotaExceededError */ });
it('browser fallback works when localStorage throws', () => { /* createBrowserRepository con localStorage getter que lanza → bootstrap bundled */ });
it('http fetcher rejects oversized body and aborts on timeout', async () => {
  // createHttpFetcher con fetch falso: Content-Length > 2_000_000 → rechaza; cuerpo arrayBuffer > 2MB → rechaza;
  // URL pedida termina en '/snapshot.json?v=123' y opciones incluyen cache:'no-store' y signal.
});
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/data/repository.test.ts`
Expected: FAIL.

- [ ] **Step 3: Implementar**

- `createHttpFetcher`: `fetch(`${url}?v=${nowMs}`, { cache:'no-store', signal, headers:{Accept:'application/json'} })`; `AbortController` con timeout 10 s; rechaza `!response.ok`, `Content-Length > 2_000_000`, cuerpo (`arrayBuffer().byteLength`) `> 2_000_000`; decodifica UTF-8; URL default `new URL('snapshot.json', document.baseURI).toString()`.
- `bootstrap`: lee `localStorage.getItem('modo-alerta.snapshot.v1')` (capturando excepción), `parseSnapshot(JSON.parse(raw))`; si falla o no hay, parsea `fallbackRaw`; si el respaldo tampoco parsea lanza `SnapshotUnavailableError`; `generatedAtMs = Date.parse(snapshot.generatedAt)`.
- `refresh`: `raw = await remote.fetchSnapshot(nowMs)`; `rawObj = JSON.parse(raw)`; `snapshot = parseSnapshot(rawObj)`; `generatedAtMs`; rechaza si `generatedAtMs > nowMs + 10*60*1000`, si `current && generatedAtMs < current.generatedAtMs`, o si no cumple calidad (6 IDs, ≥4 con `river.level`, ≥4 con `weather`); guarda `raw` en storage capturando excepciones; devuelve `origin:'remote'`.
- `createBrowserRepository`: usa `window.localStorage` envuelto en `try/catch` (`read`/`write` que pueden lanzar), `FALLBACK_SNAPSHOT_RAW`, `createHttpFetcher()`, `now ?? Date.now`.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src/data web/src/test
git commit -m "feat(web): add snapshot repository with cache, validation and fallback"
```

---

### Task 5: Shell de la app, estado, header, franja fija, ubicaciones, fuentes y botón APK

**Files:**
- Create: `web/src/ui/constants.ts`, `web/src/ui/SafeLink.tsx`, `web/src/ui/EmergencyStrip.tsx`, `web/src/ui/Header.tsx`, `web/src/ui/LocationTabs.tsx`, `web/src/ui/SourcesDialog.tsx`, `web/src/ui/StatusBanner.tsx`, `web/src/ui/SourceFooter.tsx`, `web/src/ui/useLargeText.ts`
- Modify: `web/src/app.tsx`, `web/src/styles/app.css`
- Create/modify tests: `web/src/app.test.tsx`, `web/src/ui/ui.test.tsx`

**Interfaces:**
- `constants.ts`: `APK_URL`, `RELEASES_URL`, `WEB_VERSION = '1.0.0'`.
- `SafeLink` props `{ url: string; kind: 'news' | 'https'; children: ComponentChildren; className?: string; ariaLabel?: string }`; si la URL no es segura no renderiza `<a>` (solo `<span>`), si es segura `<a href target="_blank" rel="noopener noreferrer">`.
- `App` props `{ repository?: SnapshotRepository; now?: () => number }`; estado de contenido/origen/edad/refresco/error + `selectedLocationId` (persistido en `localStorage` clave `modo-alerta.location`) + overlays `news`, `sources`, `crisis`; historial (`history.pushState` al abrir overlay, `popstate` cierra) y `Escape` cierra el overlay superior.
- `useLargeText(): boolean` observa `getComputedStyle(document.documentElement).fontSize > 20px` y resize; `EmergencyStrip` alterna roles completos vs `POL./BOMB./AMB.`.

- [ ] **Step 1: Reemplazar el test de humo por tests de shell que fallan**

```tsx
// app.test.tsx
it('shows fallback when remote fails and refreshes to LIVE on success', async () => {
  // repo con remote que primero rechaza y luego resuelve fixture; render <App repository={repo} now={() => FIXTURE_NOW_MS} />
  // findByText('RESPALDO'); expect text 'Datos de respaldo'; luego click 'ACTUALIZAR' → 'LIVE' y '9,17 m'
});
it('selects and persists location', async () => {
  // click botón 'Concepción' → expect localStorage.getItem('modo-alerta.location') === 'concepcion' y '9,62 m'
});
it('emergency strip is fixed and uses tel links', () => {
  // getByRole('link', {name:'Llamar al 911, Policía Nacional'}) href 'tel:911', idem 132/141; contenedor con clase fixed/sticky
});
it('header exposes APK download latest release and sources dialog', async () => {
  // link name /DESCARGAR APK/ href APK_URL, rel noopener, target _blank;
  // click 'FUENTES' → dialog role dialog visible; click 'CERRAR' → oculto; reabrir y Escape → oculto
});
it('abbreviates emergency roles when root font size is 200%', () => {
  // document.documentElement.style.fontSize = '200%'; render → text POL., BOMB., AMB.
});
it('shows SIN ENLACE with retry when fallback and cache are unavailable', () => { /* repo con fallbackRaw inválido y storage vacío */ });
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/app.test.tsx src/ui/ui.test.tsx`
Expected: FAIL.

- [ ] **Step 3: Implementar shell y componentes**

- `App`: bootstrap sincrónico; si `SnapshotUnavailableError` → estado error con `SIN ENLACE`, mensaje y `REINTENTAR`; si hay contenido, en `useEffect` ejecutar `refresh` (set `isRefreshing`), éxito reemplaza snapshot/origen a `remote`, fallo mantiene contenido y setea `refreshError = 'No se pudo actualizar'`; `online` listener reintenta refresh si origen no es remote; edad `ageMillis = max(0, now - Date.parse(snapshot.generatedAt))`.
- Layout: `<div class="app-shell">` con `<EmergencyStrip>` fijo arriba (`position: sticky/fixed` + `padding-top`), contenido `<main>` con `Header`, `LocationTabs`, y placeholder de paneles (se completan en Tasks 6–9); overlays `NewsScreen` (Task 7) y `CrisisHub` (Task 8) se conectan luego.
- `Header`: título `MODO ALERTA`, subtítulo `MONITOR FLUVIAL // PY`, chip de datos (`aria-live="polite"`, `aria-label="Estado de datos LIVE"`), `<button>FUENTES</button>`, `<a class="btn btn-apk" href={APK_URL} target="_blank" rel="noopener noreferrer">DESCARGAR APK</a>`. En `SourcesDialog`: texto de atribuciones con HOY, enlaces DMH/SEN, aviso legal, enlace `Notas y SHA-256` a `RELEASES_URL`, `WEB v1.0.0`, botón `CERRAR`; `role="dialog" aria-modal="true"`, foco inicial en cerrar, Escape/backdrop/cierre y devolución de foco.
- `LocationTabs`: botones con `aria-pressed`/`aria-current` y nombre accesible `Ubicación ${name}${selected?', seleccionada':''}`; contenedor scroll horizontal.
- `StatusBanner` y `SourceFooter` con copy de Android; `StatusBanner` botón `ACTUALIZAR` (≥48px). `SourceFooter`: `FUENTES: SIAGUAPY · DMH · SEN · OPEN-METEO · MEDIOS`, `NO ES ALERTA OFICIAL · DMH/SEN`, `WEB v1.0.0`.
- `app.css`: tokens, shell centrado (máx. 860px), tipografías, foco visible `:focus-visible` naranja, botones ≥48px, strip fijo con 3 columnas, responsive inicial; sin overflow horizontal global (`overflow-x: hidden` en body) pero tablas/tabs con scroll propio.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src
git commit -m "feat(web): add app shell, header, emergency strip, location state and APK button"
```

---

### Task 6: Panel del río, pronóstico DMH, umbrales y gráfica SVG

**Files:**
- Create: `web/src/ui/ForecastPanel.tsx`, `web/src/ui/ThresholdsBlock.tsx`, `web/src/ui/RiverChart.tsx`, `web/src/ui/chartModel.ts`, `web/src/ui/RiverHeroPanel.tsx`, tests `web/src/ui/river.test.tsx`, `web/src/ui/chartModel.test.ts`
- Modify: `web/src/app.tsx` (render `RiverHeroPanel` en MainContent), `web/src/styles/app.css`

**Interfaces:**
- `chartModel.ts`: `buildChartModel(river: RiverInfo): ChartModel` con puntos cronológicos `ayer→actual` (si `milestones` existe), escala con span mínimo 0.40 m, referencias `min_historico`/`max_historico`; `describeChart(locationName, model): string` para `aria-label`.
- Componentes props: `ForecastPanel({ forecast: ForecastInfo|null; locationId: string; nowMs: number })`, `ThresholdsBlock({ levelM: number|null; thresholds: RiverThresholds|null; officialStation: boolean })`, `RiverChart({ river: RiverInfo|null })`, `RiverHeroPanel({ location: LocationSnapshot; generatedAt: string|null; crisis: CrisisInfo|null; nowMs: number })`.

- [ ] **Step 1: Tests que fallan**

```tsx
// river.test.tsx (reloj FIXTURE_NOW_MS)
it('asuncion shows forecast, thresholds and active band', () => {
  renderRiver(snapshot, 'asuncion')
  expect(screen.getByText('DMH proyecta 9,50–9,70 m')).toBeInTheDocument()
  expect(screen.getByText('Pico 26/12–05/01 · ±0,20 m · Emitido 23/12/2026')).toBeInTheDocument()
  expect(screen.getByText('UMBRALES OFICIALES (SIAGUAPY)')).toBeInTheDocument()
  expect(screen.getByText('BANDA ACTUAL: DESASTRE')).toBeInTheDocument()
  expect(screen.getByText('8,00 m')).toBeInTheDocument()
  expect(screen.getByText('1,17 m sobre')).toBeInTheDocument()
  expect(screen.getByText('4,67 m sobre')).toBeInTheDocument()
});
it('pilar shows critical band, missing meters and single forecast value', () => {
  // 'BANDA ACTUAL: CRÍTICO', '0,37 m sobre', 'faltan 0,13 m', 'DMH proyecta 9,70 m'
});
it('encarnacion has no thresholds/forecast and shows parana caveat and lag', () => {
  // 'RÍO PARANÁ', 'SIN CLASIFICACIÓN DE ALERTA', 'Sin umbrales oficiales publicados para esta estación.',
  // 'Nivel y tendencia oficiales: DMH/SEN.', 'SIAGUAPY no publica clasificación de alerta para el Río Paraná.',
  // 'NIVEL: DMH · 26/12 · 1 DÍA DE REZAGO', 'TENDENCIA: DMH · 26/12 · 1 DÍA DE REZAGO'
});
it('concepcion chart exposes accessible chronological description and historical cards', () => {
  // aria-label exacto del test Android:
  // 'Evolución de Concepción: AYER* 9,69 m (26/12/26), derivado de variación 24 h; HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); MÍN histórico 0,34 m (07/01/68)'
  // textos 'AYER* · 26/12/26', 'HOY · 27/12/26', 'MÁX HISTÓRICO', 'MÍN HISTÓRICO', '9,70 m', '0,34 m', '25/12/2026', '07/01/1968'
});
it('expired forecast shows fallback message and stale weather links remain safe', () => { /* now > valido_hasta → 'Sin pronóstico oficial vigente — consultá DMH.' */ });
```
`chartModel.test.ts`: orden cronológico, span mínimo 0.40, `HOY = MÁX HISTÓRICO`, sin hitos → solo punto actual sin referencias históricas, fechas formateadas.

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/ui/river.test.tsx src/ui/chartModel.test.ts`
Expected: FAIL.

- [ ] **Step 3: Implementar**

Portar `RiverMilestoneChart` a **SVG accesible** (`role="img"`, `aria-label={describeChart(...)}`, `<title>`), línea cronológica ayer→hoy con hoy a la derecha, escala auto y tarjetas de referencias; sin riel "RANGO HISTÓRICO". `ForecastPanel` con `Ver pronóstico oficial` (SafeLink/https) y vencimiento fail-closed; `ThresholdsBlock` con tres fichas y `BANDA ACTUAL: …` (apiladas a >130 %/ancho chico vía CSS), textos exactos; `RiverHeroPanel` con nombre de río fallback por id, estación, `StatusChip` con `SIN CLASIFICACIÓN DE ALERTA`, nivel grande, tendencia `↑ +6 cm / 24 H`, pronóstico, umbrales, gráfica y atribuciones (`NIVEL: …`, `TENDENCIA: …`, rezago y nota Paraná). Integrar en `MainContent` de `app.tsx`.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src
git commit -m "feat(web): add river hero, DMH forecast, thresholds and SVG chart"
```

---

### Task 7: Clima, lluvia en cuencas, titulares de inicio y pantalla de noticias

**Files:**
- Create: `web/src/ui/WeatherPanel.tsx`, `web/src/ui/BasinRainPanel.tsx`, `web/src/ui/NewsPanel.tsx`, `web/src/ui/NewsScreen.tsx`, `web/src/ui/homePanels.test.tsx`
- Modify: `web/src/app.tsx`, `web/src/styles/app.css`

**Interfaces:**
- `WeatherPanel({ weather: WeatherInfo|null; nowMs: number })`, `BasinRainPanel({ info: BasinRainInfo|null })`, `NewsPanel({ items: NewsItem[]; nowMs: number; onOpenFeed: () => void })`, `NewsScreen({ items: NewsItem[]; nowMs: number; onBack: () => void })`.

- [ ] **Step 1: Tests que fallan**

```tsx
it('weather shows rain-focused metrics and current rain', () => {
  // con fixture enriquecido (30.2 sensación, 78 humedad, 92 nubosidad, hourly 25):
  // 'LLUVIA', 'Lloviendo ahora · 0,4 mm', 'HUMEDAD', '78 %', 'NUBOSIDAD', '92 %',
  // 'PROB. LLUVIA 3H', '80 %', 'PROB. LLUVIA 24H', '90 %', 'LLUVIA 3 H', '1,5 mm',
  // 'LLUVIA 24 H', '5,7 mm', 'MÁX', '30,0 °C', 'MÍN', '26,0 °C', 'SENSACIÓN', '30,2 °C', 'VIENTO', '12,5 km/h'
});
it('legacy weather without new fields shows Sin dato', () => { /* Concepción: SENSACIÓN/VIENTO existen y aparece 'Sin dato' */ });
it('basin rain shows modeled averages and disclaimer', () => {
  // 'Modelado 27/12 17:00 · Open-Meteo · no es observación oficial ni alerta'
  // dos cuencas; '7 días: 10,5 mm · 14 días: 21 mm · 30 días: 45 mm' aparece 2 veces
});
it('news panel shows empty state and three headlines limit', () => {
  // vacío → 'SIN TITULARES'; 5 items → Titular 1..3 visibles, Titular 4 no, botón 'ABRIR FEED'
});
it('news links are safe external anchors and NewsScreen shows all items with back', () => {
  // item URL abc.com.py → link con target _blank rel noopener noreferrer; URL javascript: → no hay <a>;
  // NewsScreen muestra Titular 5, botón 'VOLVER' y 'SIN RESUMEN GENERADO POR IA'
});
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/ui/homePanels.test.tsx`
Expected: FAIL.

- [ ] **Step 3: Implementar**

Portar métricas y cálculos de `Formatters.kt` (`rainNowLabel`, `rainNext3h/24h`, probabilidades, `weatherConditionLabel`, vencimiento con `PRONÓSTICO VENCIDO`); `BasinRainPanel` con etiqueta modelada y dos cuencas; `NewsPanel` con hasta 3 titulares y `ABRIR FEED` si hay >3; `NewsScreen` overlay con `VOLVER`, lista 0–8, sin imágenes ni resumen IA; todo link de noticia vía `SafeLink kind="news"`. Integrar en `MainContent` y conectar `showNews`/`NewsScreen` en `app.tsx` con historial/Escape.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src
git commit -m "feat(web): add weather, basin rain and news panels"
```

---

### Task 8: Centro de Crisis: acceso, pestañas, pronóstico, albergues, búsqueda y referencias

**Files:**
- Create: `web/src/ui/CrisisQuickRow.tsx`, `web/src/ui/CrisisHub.tsx`, `web/src/ui/SheltersTab.tsx`, `web/src/ui/crisisHub.test.tsx`
- Modify: `web/src/app.tsx`, `web/src/styles/app.css`

**Interfaces:**
- `CrisisQuickRow({ onOpen: () => void })`: botón/fila `aria-label="Abrir centro de crisis"` con texto `CENTRO DE CRISIS` y `ABRIR`.
- `CrisisHub({ crisis: CrisisInfo|null; location: LocationSnapshot|null; nowMs: number; onBack: () => void })`: título `CENTRO DE CRISIS`, botón `VOLVER`, pestañas (`role="tablist"`/`role="tab"`/`aria-selected`, nombres accesibles `Sección ${label}${selected?', seleccionada':''}${alertDot?', aviso vigente':''}`), panel activo; `ForecastCompactRow`, `SheltersTab` y (Task 9) el resto de pestañas.
- Tabs orden: `ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS`.

- [ ] **Step 1: Tests que fallan**

```tsx
it('quick row opens hub and hub starts on shelters with tabs and forecast', () => {
  // click 'Abrir centro de crisis' → heading 'CENTRO DE CRISIS', '911' visible
  // tab 'Sección ALBERGUES, seleccionada', tabs de las 6 secciones existen
  // 'DMH · 9,50–9,70 m', 'Pico 26/12–05/01 · ±0,20 m · emitido 23/12'
  // 'refugios en la matriz oficial', 'Corte y verificación: 28/12/2026'
  // 'Sin dato oficial de ocupación. Confirmá con el COE antes de ir.'
  // 'Cañadon Chaqueño', 'EX COPACO', '230 albergues en el país'
});
it('shelter search ignores accents, shows count and clears', () => {
  // input label 'Buscar refugio o zona' value 'canadon' → '1 resultado', 'Cañadon Chaqueño' visible, 'EX COPACO' no;
  // click 'Limpiar búsqueda' → 'EX COPACO' y 'Autocine' visibles
});
it('expired shelter directory is fail-closed', () => {
  // valid_until anterior a now → 'Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.' y sin 'Cañadon Chaqueño'
});
it('selected city reference appears first and others expand', () => {
  // Pilar: 'TU CIUDAD · PILAR', 'PILAR · Plan de Contingencia Municipal 2026 · albergues previstos',
  // otros ocultos; click 'Otras ciudades (4)' → 'ENCARNACIÓN · Albergue Ex DIBEN habilitado' y Villeta
});
it('hub tolerates snapshot without crisis section', () => { /* 'Sin directorio de refugios cargado. Consultá al COE o a la municipalidad.' */ });
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/ui/crisisHub.test.tsx`
Expected: FAIL.

- [ ] **Step 3: Implementar**

Pestañas en grid/flow (dos filas en 320–860 px; scroll horizontal a >140 % o ancho chico), con `aria-selected`, foco y teclado básico; punto amarillo en `ALERTAS` si `crisis.officialAlerts?.dmhAviso` existe; pronóstico compacto al inicio del contenido con `SafeLink`/https; `SheltersTab`: referencia de ciudad seleccionada primero, cabecera `173` (fixture 3), línea de corte/verificación, aviso único, búsqueda (`input` con `aria-label="Buscar refugio o zona"`, botón `Limpiar búsqueda`, contador singular/plural, 6 visibles/5 si root font ≥140 %), filas con nombre/zona/`Cap.`/`Fam.`/`MAPA`, `Ver todos (N)`/`Ver menos`, `Otras ciudades (N)` plegable, `Abrir matriz oficial` y contexto nacional; vencimiento oculta listado y muestra aviso; `scrollIntoView({ block:'nearest' })` al escribir/enfocar para teclado móvil. Integrar `CrisisQuickRow` en inicio y `showCrisis`/Escape/history en `app.tsx`.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src
git commit -m "feat(web): add crisis hub tabs, shelters search and references"
```

---

### Task 9: Centro de Crisis: guía plegable, rutas, alertas, lluvia y teléfonos

**Files:**
- Create: `web/src/ui/GuideTab.tsx`, `web/src/ui/RoutesTab.tsx`, `web/src/ui/AlertsTab.tsx`, `web/src/ui/RainTab.tsx`, `web/src/ui/ContactsTab.tsx`, tests `web/src/ui/crisisTabs.test.tsx`
- Modify: `web/src/ui/CrisisHub.tsx`, `web/src/styles/app.css`

**Interfaces:**
- Cada tab recibe su sección de `CrisisInfo` (`guidance`, `roadsServices`, `officialAlerts`, `basinRain`, `emergencyContacts`) + `nowMs`/`location`/`locationName` según corresponda; `ContactsTab` recibe `contacts`, `locationId`, `locationName`; `GuideTab` recibe `guidance`.

- [ ] **Step 1: Tests que fallan**

```tsx
it('contacts show city number, institutional lines and whatsapp', () => {
  // Asunción tab TELÉFONOS: 'TU CIUDAD · ASUNCIÓN', 'Asunción · DGGRRD (gestión de riesgo)',
  // link 'Llamar' href 'tel:0213269566'; 2 contactos SEN; 'Ver otros municipios (5)' expandible
  // Pilar: 'TU CIUDAD · PILAR', 'WhatsApp Ciudadano · COE Municipal', link WhatsApp href 'https://wa.me/595975635041'
});
it('alerts show active DMH aviso and fail open to links when absent', () => {
  // activo: 'AVISO DMH VIGENTE', 'Lluvias con tormentas', 'Ver aviso oficial de DMH',
  // 'DMH · Boletín meteorológico especial', 'SEN · Lluvias y ríos', 'SEN · SATSEN (app oficial de alertas tempranas)'
  // sin aviso: 'Sin aviso DMH vigente' + 'DMH · Avisos meteorológicos vigentes'
});
it('routes list official links and never invent events', () => {
  // 'MOPC · Estado de las Rutas', 'Sin eventos oficiales recientes cargados.', link seguro a la fuente
});
it('rain tab shows weighted modeled averages and official links', () => {
  // 'Open-Meteo · modelado 27/12 17:00', 'Promedio de 2 puntos proxy · no es observación oficial ni alerta',
  // cuencas Paraguay y Paraná, '7 DÍAS' x2, '10,5 mm' x2, '21 mm' x2, '45 mm' x2, links DMH Publicaciones e Itaipú
});
it('guide defaults to durante and expands one topic at a time', () => {
  // 'Etapa DURANTE, seleccionada'; 'Cables caídos'; 'No toques cables, postes ni estructuras metálicas caídas.'
  // click 'Luz, agua y gas' → texto completo con 'no uses ascensores'; 'OCULTAR';
  // click 'Etapa DESPUÉS' → click 'Agua segura' → 'Herví el agua 5 minutos';
  // click 'Botas y guantes (leptospirosis)' → 'No camines descalzo'; click 'Dengue' → 'aspirina'
});
```

- [ ] **Step 2: Correr y ver fallo**

Run: `cd web && npx vitest run src/ui/crisisTabs.test.tsx`
Expected: FAIL.

- [ ] **Step 3: Implementar**

`GuideTab`: `DURANTE` por defecto; botones de etapa `ANTES/DURANTE/DESPUÉS` con `aria-pressed`/nombres accesibles `Etapa X`; acordeón de un tema abierto por etapa, primera oración visible + botón/texto `VER MÁS`/`OCULTAR`, `aria-expanded`; atribución y disclaimer al pie. `RoutesTab`: nota de frescura y links vía `SafeLink kind="https"`; sin eventos → texto explícito; eventos vigentes con `vigencia_hasta` y vencidos ocultos con contador. `AlertsTab`: tarjeta DMH o estado sin aviso; links `SafeLink`; nota SATSEN. `RainTab`: dos tarjetas con métricas `7 DÍAS/14 DÍAS/30 DÍAS`, disclaimer y `officialLinks`. `ContactsTab`: `TU CIUDAD` primero, `INSTITUCIONALES`, `Otros municipios (N)`, cada contacto con `tel:` validado o `WhatsApp` (`wa.me`), `Fuente`, confianza/fecha/costo. Conectar las pestañas en `CrisisHub` conservando la pestaña activa al cambiar datos de ciudad.

- [ ] **Step 4: Correr y commit**

Run: `cd web && npm run test && npm run build` → PASS.
```bash
git add web/src
git commit -m "feat(web): add crisis guide, routes, alerts, rain and contacts tabs"
```

---

### Task 10: E2E Playwright, PWA offline, CSP, teclado móvil y 200 %

**Files:**
- Create: `web/playwright.config.ts`, `web/e2e/app.spec.ts`, `web/e2e/fixtures.ts`
- Modify: `web/package.json` si hace falta script `test:e2e` (`npm run build && playwright test`); `web/src/styles/app.css` ajustes que revelen los tests.

**Interfaces:**
- `web/e2e/fixtures.ts`: `mockSnapshot(page, raw)` con `page.route('**/snapshot.json*', route => route.fulfill({ contentType:'application/json', body: JSON.stringify(raw) }))`; `FIXED_TIME = new Date('2026-12-27T19:30:00-03:00')`; `collectConsoleErrors(page): string[]`.

- [ ] **Step 1: Configurar Playwright y escribir E2E que fallan**

`playwright.config.ts`: `testDir: './e2e'`, `webServer: { command: 'npm run preview -- --port 4173', url: 'http://127.0.0.1:4173/modo-alerta/', reuseExistingServer: !process.env.CI }`, `use: { baseURL: 'http://127.0.0.1:4173', timezoneId: 'America/Asuncion', locale: 'es-PY' }`; projects `chromium`, `webkit`, `firefox` con `testMatch: /smoke\.spec\.ts/` o smoke específico.

`app.spec.ts` casos:
```ts
test.beforeEach(async ({ page }) => {
  await page.clock.setFixedTime(FIXED_TIME)
  await mockSnapshot(page, readSnapshotFixtureRaw())
})
test('root loads app, dials, APK button, snapshot JSON and manifest', async ({ page }) => {
  await page.goto('/modo-alerta/')
  await expect(page.getByRole('heading', { name: 'MODO ALERTA' })).toBeVisible()
  await expect(page.getByText('LIVE')).toBeVisible()
  await expect(page.getByRole('link', { name: 'Llamar al 911, Policía Nacional' })).toHaveAttribute('href', 'tel:911')
  const apk = page.getByRole('link', { name: /DESCARGAR APK/ })
  await expect(apk).toHaveAttribute('href', 'https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk')
  await expect(apk).toHaveAttribute('target', '_blank')
  const snapshotResponse = await page.evaluate(async () => {
    const res = await fetch('/modo-alerta/snapshot.json?v=e2e')
    return { status: res.status, contentType: res.headers.get('content-type'), body: await res.json() }
  })
  expect(snapshotResponse.status).toBe(200)
  expect(snapshotResponse.contentType).toContain('application/json')
  expect(snapshotResponse.body.schema_version).toBe(1)
  expect(await page.locator('meta[http-equiv="Content-Security-Policy"]').count()).toBe(1)
})
test('mobile hub search and guide remain usable', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 })
  await page.goto('/modo-alerta/')
  await page.getByRole('button', { name: 'Abrir centro de crisis' }).click()
  await page.getByLabel('Buscar refugio o zona').fill('norte')
  await expect(page.getByText('2 resultados')).toBeVisible()
  await expect(page.getByText('EX COPACO')).toBeVisible()
  await page.getByRole('tab', { name: /QUÉ HACER/ }).click()
  await page.getByRole('button', { name: /Luz, agua y gas/ }).click()
  await expect(page.getByText(/no uses ascensores/)).toBeVisible()
  await expect(page.getByRole('link', { name: 'Llamar al 911, Policía Nacional' })).toBeVisible()
})
test('browser back closes the crisis hub', async ({ page }) => { /* open hub, page.goBack(), expect MODO ALERTA main y sin heading CENTRO DE CRISIS */ })
test('offline reload serves app shell and cached snapshot', async ({ page, context, browserName }) => {
  test.skip(browserName !== 'chromium', 'offline SW check on Chromium')
  // 1) load online con snapshot interceptado; esperar navigator.serviceWorker.ready y controller
  //    (si no hay controller, recargar online una vez para que el SW activo controle la página).
  // 2) page.unroute('**/snapshot.json*'); context.setOffline(true); page.reload();
  // 3) expect heading MODO ALERTA, 'CACHÉ', '9,17 m'; context.setOffline(false)
})
test('200 percent text keeps strip, APK button and search usable', async ({ page }) => {
  // addInitScript style fontSize='200%'; load; expect strip visible, APK link visible; open hub; search visible;
  // expect await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1)
})
```
`smoke.spec.ts` (Firefox): carga raíz, muestra `MODO ALERTA`, snapshot JSON y botón APK; sin errores de consola. Todos los tests fallan si hay `console.error`/`pageerror`/violación CSP.

- [ ] **Step 2: Correr y ver fallo/ajustes**

Run: `cd web && npx playwright install chromium webkit firefox && npm run test:e2e`
Expected: inicialmente falla (p. ej. `snapshot.json` de preview no existe si no se intercepta, selector/ARIA faltante). Corregir la app/estilos hasta PASS en los tres proyectos; no debilitar aserciones de seguridad.

- [ ] **Step 3: Verificar offline real y commit**

Run: `cd web && npm run test:e2e`
Expected: PASS. Confirmar que el precache no incluye `snapshot.json` (revisar `dist/sw.js`) y que `manifest.webmanifest` referencia los 3 iconos existentes.
```bash
git add web/e2e web/playwright.config.ts web/src web/package.json web/package-lock.json
git commit -m "test(web): add Playwright E2E for PWA, offline, mobile search and APK button"
```

---

### Task 11: CI, Pages atómico, rollback y verificación de la web desplegada

**Files:**
- Modify: `.github/workflows/ci.yml` (nuevo job `web`), `.github/workflows/snapshot.yml` (sin Node; copiar `web/dist`; trigger `push` en `web/dist/**`), `.github/workflows/rollback.yml` (copiar `web/dist` actual + snapshot viejo; verificar).
- Create: `scripts/verify_web_deployed.py`, `scripts/tests/test_verify_web_deployed.py`, `scripts/tests/test_workflows_web.py`
- Build: `web/dist/**` (generado por `cd web && npm run build`, commiteado)

**Interfaces:**
- `verify_web_deployed.py`: CLI `--root-url`, `--version`, `--attempts` (default 6), `--delay` (default 20); funciones `verify_web_html(html: str) -> list[str]` y `main(argv=None) -> int`; usa `requests` con `User-Agent`, `Cache-Control: no-cache`, query `?v=<version>`; comprueba HTML 200 con `id="app"`, meta CSP, `<script type="module"`, manifest; comprueba `manifest.webmanifest` 200 JSON con `name == "Modo Alerta"` y `start_url` `/modo-alerta/`; `sw.js` 200; reintentos.
- `ci.yml` job `web`: `actions/checkout@v7`, `actions/setup-node@v7` con `node-version: '24'`, `cache: npm`, `cache-dependency-path: web/package-lock.json`; `npm ci`, `npm run test`, `npm run build`, `npx playwright install --with-deps chromium webkit firefox`, `npm run test:e2e` con `working-directory: web`; paso final desde la raíz (`working-directory: .`) `git diff --exit-code -- web/dist` para verificar que el build commiteado coincide.
- `snapshot.yml`: trigger `push: branches:[main] paths:['web/dist/**']`; job build sin pasos Node; después de `build_snapshot.py`: `cp -R web/dist/. build/pages/`; artefacto de rollback sigue siendo solo `snapshot.json`; `verify` agrega `python scripts/verify_web_deployed.py --root-url "https://miravosqueinteresante.github.io/modo-alerta/" --version "${{ github.run_id }}"`.
- `rollback.yml`: descarga snapshot igual que hoy; valida; `mkdir -p build/rollback/pages`, `cp -R web/dist/. build/rollback/pages/`, `cp build/rollback/snapshot.json build/rollback/pages/snapshot.json`; upload path `build/rollback/pages`; deploy; verifica snapshot y web con `verify_web_deployed.py`.

- [ ] **Step 1: Tests Python que fallan**

```python
# scripts/tests/test_verify_web_deployed.py
from verify_web_deployed import verify_web_html
def test_good_html_passes(): assert verify_web_html('<div id="app"></div><meta http-equiv="Content-Security-Policy" content="x"><script type="module" src="/modo-alerta/assets/a.js"></script><link rel="manifest" href="/modo-alerta/manifest.webmanifest">') == []
def test_missing_app_and_csp_fail(): errs = verify_web_html('<html></html>'); assert any('app' in e for e in errs) and any('CSP' in e for e in errs)

# scripts/tests/test_workflows_web.py
def test_snapshot_workflow_is_independent_of_node():
    yml = Path('.github/workflows/snapshot.yml').read_text(encoding='utf-8')
    assert 'setup-node' not in yml and 'npm ' not in yml and 'npm ci' not in yml
    assert 'web/dist' in yml and 'verify_web_deployed.py' in yml
    assert 'web/dist/**' in yml
def test_ci_verifies_committed_dist_and_browsers():
    yml = Path('.github/workflows/ci.yml').read_text(encoding='utf-8')
    assert 'setup-node@v7' in yml and 'npm run test:e2e' in yml and 'git diff --exit-code -- web/dist' in yml
def test_rollback_keeps_current_web():
    yml = Path('.github/workflows/rollback.yml').read_text(encoding='utf-8')
    assert 'web/dist' in yml and 'verify_web_deployed.py' in yml
```

- [ ] **Step 2: Correr y ver fallo**

Run: `scripts\.venv\Scripts\python.exe -m pytest scripts\tests\test_verify_web_deployed.py scripts\tests\test_workflows_web.py -q`
Expected: FAIL.

- [ ] **Step 3: Implementar scripts y workflows**

Implementar `verify_web_deployed.py` con reintentos y mensajes de error claros (stdout OK, stderr ERROR); actualizar workflows según Interfaces; agregar `npm run build` en `web/` y commitear `web/dist` (verificar que `dist/index.html`, `manifest.webmanifest`, `sw.js` y `assets/*` estén presentes; `snapshot.json` no debe estar dentro de `web/dist`). Actualizar `.gitignore` si hace falta.

- [ ] **Step 4: Correr y commit**

Run: `scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q && scripts\.venv\Scripts\python.exe scripts\check_docs_links.py && cd web && npm run test && npm run build && git diff --exit-code -- dist`
Expected: PASS (sin diff en `dist`).
```bash
git add .github scripts web/dist
git commit -m "ci: deploy web and snapshot to Pages with independent snapshot pipeline"
```

---

### Task 12: Documentación, capturas, publicación y verificación en vivo

**Files:**
- Create: `docs/decisions/ADR-013-pwa-web-pages.md`, `docs/release_notes_web_v1.0.0.md`, `docs/screenshots/web-home.png`, `docs/screenshots/web-crisis.png`
- Modify: `README.md`, `docs/02_arquitectura_tecnica.md`, `docs/03_identidad_visual_cyberpunk.md`, `docs/05_flujo_trabajo_github.md`, `docs/06_release_y_distribucion.md`, `docs/07_validacion_v1.md`, `docs/superpowers/specs/2026-12-28-modo-alerta-pwa-web-design.md` (estado implementado), `docs/superpowers/plans/2026-12-28-modo-alerta-pwa-web.md` (estado)

- [ ] **Step 1: Documentar**

- README: URL web/PWA `https://miravosqueinteresante.github.io/modo-alerta/`, qué incluye, botón APK (aclarar que el último Release sigue siendo Android `v1.3.1`), capturas web, comandos `cd web; npm ci; npm run dev|test|build|test:e2e`, tabla de docs.
- ADR-013: decisión PWA + Pages unificado con snapshot independiente (`web/dist` versionado), seguridad/CSP, navegadores modernos, sin release nuevo para web.
- `docs/02`: arquitectura web (`web/`), flujo de datos/caché/offline, Pages artifact, rollback.
- `docs/03`: adaptación visual web NERV-9, responsive y accesibilidad.
- `docs/05`/`docs/06`: triggers, artefacto unificado, verificación, rollback web (git revert) y de snapshot; checkbox de release web.
- `docs/07` §14: verificación web (tests, CI, dispositivo/escritorio, offline, búsqueda con teclado, 200 %, botón APK, snapshot sigue sirviendo a Android).
- `docs/release_notes_web_v1.0.0.md`: resumen, URLs, pruebas, limitaciones (primera visita offline, instalación PWA según navegador). No crear GitHub Release.

- [ ] **Step 2: Capturas y verificación local completa**

Correr: `cd web && npm ci && npm run test && npm run build && npm run test:e2e`; luego `pytest scripts/tests -q`, `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, `python scripts/check_docs_links.py`. Generar capturas reales de la app web con Playwright (`chromium`, viewport móvil 390×844, deviceScaleFactor 2, `page.clock`/fixture o live) en `docs/screenshots/web-home.png` y `web-crisis.png`; verificar que se vean nítidas y correspondan a la UI actual.

- [ ] **Step 3: Commit, merge local y publicación**

```bash
# ya estamos en la rama feat/pwa-web creada al inicio
git add docs README.md
git commit -m "docs: document web/PWA v1.0.0 and Pages deployment"
git checkout main
git pull --ff-only origin main
git merge --no-ff feat/pwa-web -m "feat: publish Modo Alerta web/PWA on GitHub Pages"
git push origin main
```
Esperar CI (`ci.yml`) verde (jobs Python, Android, web). Verificar que el push con `web/dist` dispara `snapshot.yml`; si no, `gh workflow run snapshot.yml --repo miravosqueinteresante/modo-alerta`; esperar deploy+verify verdes. Verificar en vivo:
```powershell
Invoke-WebRequest https://miravosqueinteresante.github.io/modo-alerta/ -UseBasicParsing | Select-Object StatusCode
Invoke-WebRequest https://miravosqueinteresante.github.io/modo-alerta/manifest.webmanifest -UseBasicParsing | Select-Object StatusCode
Invoke-WebRequest https://miravosqueinteresante.github.io/modo-alerta/snapshot.json -UseBasicParsing | Select-Object StatusCode
```
Abrir la URL real con Playwright/dispositivo: carga `LIVE` o caché, centro de crisis, búsqueda, botón APK (verificar que resuelve a `app-release.apk`), modo offline tras primera carga, y que `/snapshot.json` sigue respondiendo JSON para Android. Actualizar `docs/07` §14 con fecha, run id de `snapshot.yml` y resultado; commit docs final y push. No crear tag/release nuevo de GitHub.

- [ ] **Step 4: Cierre**

Reportar: URL publicada, estado CI/deploy, tests (Vitest, Playwright, Python, Android), verificación manual y pendientes (p. ej. Safari iOS físico si no hubo dispositivo; notificaciones siguen en v1.4).
