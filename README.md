# Modo Alerta — tablero Android y web/PWA de río, lluvia y crisis (cyberpunk NERV-9)

**Nombre:** Modo Alerta  
**Tagline:** *No es una alarma. Es tu modo de estar atento.*  
**Versión Android:** `v1.3.3` (29/12/2026) — el inicio `ALERTA Y CENTRO DE CRISIS` abre directo en la pestaña Alertas; incluye ícono propio, resumen del aviso DMH y snapshot cada 15 min  
**Versión web/PWA:** `1.0.0` (28/12/2026) — Modo Alerta usable directo en el navegador, instalable como PWA, offline y con botón de descarga del APK  
**Estado:** releases técnicos publicados (APK Android v1.3.3 + web v1.0.0); validación con 3–5 amigos en curso (no bloqueante).  
**Usuario inicial:** autor + 3–5 amigos cercanos (validación privada, sin contacto con desconocidos).  
**Presupuesto:** cero. **Distribución:** APK directo por GitHub Releases + PWA en GitHub Pages, sin Play Store.  
**GitHub:** https://github.com/miravosqueinteresante/modo-alerta  
**Web/PWA:** https://miravosqueinteresante.github.io/modo-alerta/  
**Release Android:** https://github.com/miravosqueinteresante/modo-alerta/releases/tag/v1.3.3  
**Snapshot en vivo:** https://miravosqueinteresante.github.io/modo-alerta/snapshot.json  
**CI:** GitHub Actions (`ci`, `snapshot`, `rollback`).

---

## Qué es

Una app Android nativa **y una PWA web** livianas, con estética **cyberpunk NERV-9** (HUD táctico legible, paneles biselados, tipografía Rajdhani + IBM Plex), que muestran de un vistazo, para seis ubicaciones de Paraguay:

- altura del río y clasificación oficial de alerta de 4 niveles (SIAGUAPY) donde existe; en las demás, `SIN CLASIFICACIÓN DE ALERTA` sin inferir,
- **gráfica de evolución 24 h**: línea cronológica `AYER → HOY` (hoy siempre a la derecha, la pendiente coincide con la tendencia), escala auto-escalada, fechas bajo la gráfica y énfasis en el nivel actual; el mínimo y el máximo histórico se muestran como **tarjetas de referencia** con valor y fecha (`MÍN HISTÓRICO` / `MÁX HISTÓRICO`, o `HOY = MÁX HISTÓRICO` cuando corresponde), sin mezclarlos en la línea,
- tendencia diaria del río con su propia fuente y fecha (DMH; respaldo SEN), con aviso de rezago si la observación es del día anterior,
- **clima orientado a lluvia** (Open-Meteo): temperatura, condición detallada del cielo (`Despejado`, `Parcialmente nublado`, `Cubierto`, `Llovizna`, `Lluvia`, `Tormenta`, etc.), si está lloviendo ahora, **humedad**, **nubosidad**, **probabilidad de lluvia 3 h y 24 h** (pico horario), lluvia acumulada 3 h/24 h, sensación térmica, viento y máx/mín calculados en la app desde la serie horaria,
- **centro de crisis con pestañas** (`ALBERGUES · QUÉ HACER · RUTAS · ALERTAS · LLUVIA · TELÉFONOS`): acceso directo desde inicio con botón **`ALERTA Y CENTRO DE CRISIS`** (abre directo en la pestaña **Alertas**), resumen del aviso DMH vigente (o “Sin aviso DMH vigente” con hora de consulta) y franja fija **911 / 132 / 141** visible sin desplazarse; **albergues de Asunción offline** con búsqueda sin acentos y sin inventar ocupación; **qué hacer** plegable (antes/durante/después); **pronóstico oficial DMH** (rango, pico y fecha), **umbrales SIAGUAPY** en fichas con “X m sobre / faltan X m”, teléfonos verificados por ciudad, aviso DMH vigente + enlaces SATSEN/SEN, enlaces oficiales de rutas/cortes y **lluvia modelada en cuencas aguas arriba** (Open-Meteo, 7/14/30 días),
- titulares recientes de la crisis (RSS extractivo de ABC Color, La Nación, NPY, La Tribuna y **HOY** —su RSS está congelado en 2023, por lo que se lee su portada HTML—; sin IA ni resumen generado),
- fuente y hora de cada dato por bloque, y enlace a los avisos oficiales de DMH/SEN,
- últimos datos disponibles sin conexión (caché + respaldo embebido),
- **web/PWA** en `https://miravosqueinteresante.github.io/modo-alerta/`: mismo snapshot y funciones que Android (salvo notificaciones), funciona offline tras la primera carga, se puede instalar como PWA y tiene botón **`DESCARGAR APK`** al último Release; no requiere instalar nada para usarla en el navegador.
- **ícono propio** (ola cian + marcador naranja de nivel con baliza) en Android adaptativo (incluye capa `monochrome`) y PWA (192/512/maskable/apple-touch), con SVG maestro y generador Python sin dependencias (ver [Capturas](#capturas)).

**Procedencia del río:** las 4 estaciones del Río Paraguay tienen nivel + clasificación oficial de alerta de SIAGUAPY. Encarnación y Ciudad del Este están sobre el **Río Paraná** y tienen nivel, tendencia e hitos históricos oficiales de DMH/SEN (verificados y coincidentes), pero SIAGUAPY no publica clasificación de alerta de 4 niveles para ellas; la app lo aclara con el chip `SIN CLASIFICACIÓN DE ALERTA` y la nota “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”. Las alturas no son comparables entre estaciones por diferencias de datum.

No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911. La v1 no envía notificaciones.

---

## Capturas

| Inicio (Asunción) | Concepción: evolución 24 h | Centro de crisis |
|---|---|---|
| ![Inicio](docs/screenshots/home.png) | ![Concepción](docs/screenshots/concepcion.png) | ![Centro de crisis](docs/screenshots/crisis.png) |

Capturas reales en un dispositivo Android 16 (720 × 1650), tras actualizar conservando la firma y los datos; la captura del Centro de Crisis corresponde a `v1.3.3` con **Alertas** como pestaña inicial.

| Web/PWA: inicio (Asunción) | Web/PWA: Centro de Crisis |
|---|---|
| ![Web inicio](docs/screenshots/web-home.png) | ![Web crisis](docs/screenshots/web-crisis.png) |

Capturas reales de la PWA `v1.0.0` en Chromium móvil (390 × 844 @2x), contra el snapshot en vivo.

| Ícono de app (Android + PWA) |
|---|
| ![Ícono de Modo Alerta](docs/screenshots/app-icon.png) |

Ícono propio aprobado el 29/12/2026: **Ola + marcador de nivel** (concepto 1), aplicado en Android adaptativo y PWA.

---

## Comandos útiles

```powershell
# Android
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease          # requiere keystore.properties local (ignorado por Git)
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Pipeline Python
python -m venv scripts\.venv
scripts\.venv\Scripts\python.exe -m pip install -r scripts\requirements.txt
scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q
scripts\.venv\Scripts\python.exe scripts\build_snapshot.py --out build\snapshot.json
scripts\.venv\Scripts\python.exe scripts\check_docs_links.py

# Web/PWA (Node 24)
cd web
npm ci
npm run dev                 # desarrollo local en /modo-alerta/
npm run test                # Vitest + Testing Library
npm run icons               # regenera iconos PWA desde el SVG maestro (Python stdlib)
npm run build               # genera web/dist/ (se versiona y verifica en CI)
npx playwright install chromium webkit firefox
npm run test:e2e            # Playwright: Chromium, WebKit y smoke Firefox
```

Instalación, firma, checksum, actualización y rollback: [`docs/06_release_y_distribucion.md`](docs/06_release_y_distribucion.md).  
Publicación web + snapshot y rollback: [`docs/05_flujo_trabajo_github.md`](docs/05_flujo_trabajo_github.md) y [`docs/decisions/ADR-013-pwa-web-pages.md`](docs/decisions/ADR-013-pwa-web-pages.md).

---

## Documentación

| Archivo | Para qué sirve |
|---|---|
| [`docs/00_contexto_y_decision.md`](docs/00_contexto_y_decision.md) | Por qué existe la app, decisiones de producto y criterios de validación |
| [`docs/01_fuentes_datos.md`](docs/01_fuentes_datos.md) | Matriz verificada de fuentes por ubicación, precedencia, formatos y licencias |
| [`docs/02_arquitectura_tecnica.md`](docs/02_arquitectura_tecnica.md) | Arquitectura Android y web/PWA, contrato del snapshot (incluye `river_name`, `milestones` y clima ampliado), pipeline fail-closed, publicación, caché/offline y seguridad |
| [`docs/03_identidad_visual_cyberpunk.md`](docs/03_identidad_visual_cyberpunk.md) | Identidad visual NERV-9: paleta, tipografía, paneles HUD, gráfica de evolución 24 h + referencias históricas, clima y accesibilidad |
| [`docs/04_auditoria_proyecto.md`](docs/04_auditoria_proyecto.md) | Auditoría contra skills, hallazgos y registro de correcciones (M0) |
| [`docs/05_flujo_trabajo_github.md`](docs/05_flujo_trabajo_github.md) | Flujo profesional: ramas, issues, hitos, CI, Pages, releases y rollback |
| [`docs/06_release_y_distribucion.md`](docs/06_release_y_distribucion.md) | Firma release, instalación con amigos, actualización, checksum y rollback |
| [`docs/07_validacion_v1.md`](docs/07_validacion_v1.md) | Instrumento de validación privada: 3 preguntas, checklist y go/no-go |
| [`docs/08_referencias_diseno_cyberpunk.md`](docs/08_referencias_diseno_cyberpunk.md) | Investigación y referencias de diseño (Evangelion, Ghost in the Shell, Cyberpunk 2077) |
| [`docs/release_notes_web_v1.0.0.md`](docs/release_notes_web_v1.0.0.md) | Notas de la publicación web/PWA v1.0.0 (no crea GitHub Release) |
| [`docs/release_notes_v1.3.3.md`](docs/release_notes_v1.3.3.md) | Notas del release v1.3.3 (inicio abre directo en Alertas) |
| [`docs/release_notes_v1.3.2.md`](docs/release_notes_v1.3.2.md) | Notas del release v1.3.2 (ícono propio y alertas en el inicio) |
| [`docs/release_notes_v1.3.1.md`](docs/release_notes_v1.3.1.md) | Notas del release v1.3.1 (rediseño UX del Centro de Crisis) |
| [`docs/release_notes_v1.3.0.md`](docs/release_notes_v1.3.0.md) | Notas del release v1.3.0 (Centro de crisis) |
| [`docs/release_notes_v1.2.2.md`](docs/release_notes_v1.2.2.md) | Notas del release v1.2.2 (chip `SIN CLASIFICACIÓN DE ALERTA` y nota para el Río Paraná) |
| [`docs/release_notes_v1.2.1.md`](docs/release_notes_v1.2.1.md) | Notas del release v1.2.1 (gráfica de evolución 24 h y referencias históricas) |
| [`docs/release_notes_v1.2.0.md`](docs/release_notes_v1.2.0.md) | Notas del release v1.2.0 (datos verificados, clima y primera gráfica) |
| [`docs/release_notes_v1.1.0.md`](docs/release_notes_v1.1.0.md) | Notas del rediseño NERV-9 (v1.1.0) |
| [`docs/release_notes_v1.0.0.md`](docs/release_notes_v1.0.0.md) | Notas históricas de v1.0.0 |
| [`docs/decisions/`](docs/decisions/README.md) | ADRs cortos de las decisiones arquitectónicas (incluye ADR-008 NERV-9, ADR-009 v1.2.0, ADR-010 v1.2.1, ADR-011 v1.3.0, ADR-012 v1.3.1, ADR-013 web/PWA y ADR-014 pipeline resiliente) |
| [`docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md`](docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md) | Spec base de la v1 (identidad y secciones actualizadas por rediseños posteriores) |
| [`docs/superpowers/specs/2026-12-27-cyberpunk-redesign-design.md`](docs/superpowers/specs/2026-12-27-cyberpunk-redesign-design.md) | Spec del rediseño visual cyberpunk NERV-9 (v1.1.0) |
| [`docs/superpowers/specs/2026-12-27-v1.2-datos-lluvia-grafica-design.md`](docs/superpowers/specs/2026-12-27-v1.2-datos-lluvia-grafica-design.md) | Spec v1.2.0: datos verificados y clima orientado a lluvia (gráfica reemplazada por v1.2.1) |
| [`docs/superpowers/specs/2026-12-27-v1.2.1-grafica-evolucion-design.md`](docs/superpowers/specs/2026-12-27-v1.2.1-grafica-evolucion-design.md) | Spec v1.2.1: gráfica de evolución 24 h cronológica + referencias históricas |
| [`docs/superpowers/plans/2026-12-27-v1.2-datos-lluvia-grafica.md`](docs/superpowers/plans/2026-12-27-v1.2-datos-lluvia-grafica.md) | Plan de implementación v1.2.0 |
| [`docs/superpowers/plans/2026-12-27-v1.2.1-grafica-evolucion.md`](docs/superpowers/plans/2026-12-27-v1.2.1-grafica-evolucion.md) | Plan de implementación v1.2.1 |
| [`docs/superpowers/specs/2026-12-27-modo-alerta-v1.3-crisis-design.md`](docs/superpowers/specs/2026-12-27-modo-alerta-v1.3-crisis-design.md) | Propuesta v1.3: centro de crisis (pronóstico DMH, umbrales, teléfonos, refugios offline, rutas/servicios, alertas, guía, lluvia en cuencas, notificaciones) |
| [`docs/superpowers/plans/2026-12-27-modo-alerta-v1.3-crisis.md`](docs/superpowers/plans/2026-12-27-modo-alerta-v1.3-crisis.md) | Plan de implementación v1.3 (fases 1–3) |
| [`docs/superpowers/specs/2026-12-28-modo-alerta-pwa-web-design.md`](docs/superpowers/specs/2026-12-28-modo-alerta-pwa-web-design.md) | Diseño web/PWA v1.0.0: alcance, contrato, offline, seguridad, Pages y rollback |
| [`docs/superpowers/plans/2026-12-28-modo-alerta-pwa-web.md`](docs/superpowers/plans/2026-12-28-modo-alerta-pwa-web.md) | Plan de implementación web/PWA v1.0.0 (12 tareas) |
| [`docs/superpowers/specs/2026-12-29-icono-app-design.md`](docs/superpowers/specs/2026-12-29-icono-app-design.md) | Spec del ícono de app aprobado (ola + marcador de nivel) |
| [`docs/superpowers/plans/2026-12-29-icono-app.md`](docs/superpowers/plans/2026-12-29-icono-app.md) | Plan de implementación del ícono en Android y PWA |
| [`docs/superpowers/specs/2026-12-29-inicio-alerta-centro-crisis-design.md`](docs/superpowers/specs/2026-12-29-inicio-alerta-centro-crisis-design.md) | Spec del acceso `ALERTA Y CENTRO DE CRISIS` con resumen de alertas en inicio |
| [`docs/superpowers/plans/2026-12-29-inicio-alerta-centro-crisis.md`](docs/superpowers/plans/2026-12-29-inicio-alerta-centro-crisis.md) | Plan de implementación del resumen de alertas en inicio |
| [`docs/superpowers/specs/2026-12-29-inicio-abre-alertas-design.md`](docs/superpowers/specs/2026-12-29-inicio-abre-alertas-design.md) | Spec: el botón del inicio abre directo en la pestaña Alertas |
| [`docs/superpowers/plans/2026-12-29-inicio-abre-alertas.md`](docs/superpowers/plans/2026-12-29-inicio-abre-alertas.md) | Plan de implementación de apertura directa en Alertas |

---

## Estructura del proyecto

```text
modo-alerta/
├── README.md · .gitignore
├── settings.gradle.kts · build.gradle.kts · gradle.properties
├── gradle/ (libs.versions.toml, wrapper 9.9.4)
├── app/                      # Android Kotlin + Jetpack Compose (HUD cyberpunk NERV-9)
├── web/                      # PWA Vite + TypeScript + Preact (fuentes, iconos, tests, e2e, dist versionado)
├── scripts/                  # pipeline Python, compuerta fail-closed, hitos DMH, clima ampliado, verificación web, tests y fixtures
├── .github/workflows/        # ci.yml (Python/Android/web), snapshot.yml (Pages web+snapshot), rollback.yml
└── docs/                     # 00–08, decisions/, licenses/, screenshots/, superpowers/, release notes
```

---

## Restricciones vigentes

- Presupuesto cero; sin servidores pagos ni APIs pagas.
- El desarrollo se hace solo desde escritorio, sin entrevistas ni contacto con desconocidos. La validación final es con 3–5 amigos cercanos por WhatsApp y **no bloquea** el tag técnico `v1.3.3`.
- Android y web/PWA, en español; sin guaraní en v1. La web soporta navegadores modernos (Chrome/Edge/Firefox actuales, Safari/iOS 16+); la instalación PWA es progresiva.
- Sin cuentas, sin login, sin anuncios, sin analytics, sin cookies ni notificaciones en v1 (la web no usa CDNs ni la API de GitHub en runtime).
- Datos oficiales/abiertos con atribución y fecha; nunca inventar datos.
- No emitir alertas oficiales ni pronósticos propios.

---

## Verificación al 29/12/2026

- Pipeline Python: **129 tests** verdes (hitos DMH, clima, `river_name`, umbrales SIAGUAPY, pronóstico curado, contactos, refugios sin PII, guía, lluvia en cuencas, aviso DMH, HOY, compuerta fail-closed compatible con snapshots viejos, **compuerta que permite refugios vencidos**, **reintentos HTTP**, **curación de refugios**, **healthcheck** y monitoreo de workflows, privacidad, verificación web desplegada, workflows e íconos Android/PWA); `pip-audit` sin vulnerabilidades conocidas.
- Web/PWA: **84 tests** Vitest/Testing Library verdes + **12 E2E** Playwright verdes (1 skipped: offline solo Chromium) en Chromium, WebKit y smoke Firefox; `npm audit` con 0 vulnerabilidades; build de producción con precache de 20 entradas sin `snapshot.json`; iconos 192/512/maskable/apple-touch regenerables con `npm run icons`; inicio con botón `ALERTA Y CENTRO DE CRISIS` y resumen del aviso DMH.
- App Android: **118 tests** unitarios/Robolectric verdes (tema/contraste NERV-9, evolución 24 h + referencias, parser y sanitización de `crisis`/umbrales, forecast, umbrales con “faltan/sobra”, franja 911/132/141, hub con pestañas, búsqueda sin acentos, guía plegable, albergues offline/vencimiento, alertas, lluvia en cuencas, teléfonos/WhatsApp, HOY allowlist, 200 % lógico, red); `lintDebug`, `lintRelease` y `assembleRelease` OK. Ícono adaptativo propio y acceso `ALERTA Y CENTRO DE CRISIS` con resumen de alerta incluidos en el APK `v1.3.3`, que abre directo en `ALERTAS`.
- Snapshot publicado en GitHub Pages con `river_name`, clima ampliado y sección `crisis`; rollback real probado. La raíz de Pages sirve la PWA y `/snapshot.json` sigue respondiendo igual para Android.
- Release Android `v1.3.3` firmado (`versionCode 9`, `versionName 1.3.3`), mismo keystore local; SHA-256 en el GitHub Release y en [`docs/release_notes_v1.3.3.md`](docs/release_notes_v1.3.3.md). La web v1.0.0 se publica con `snapshot.yml` sin crear un GitHub Release nuevo.
- Verificación manual en dispositivo Android 16 (actualización `v1.3.2` → `v1.3.3` con `adb install -r`, mismo `firstInstallTime`; al tocar el botón del inicio abre `ALERTAS` con el aviso DMH vigente; captura `crisis.png` actualizada) y en Chromium/WebKit/Firefox (web): offline con caché, búsqueda con teclado, 200 % sin desborde, botón APK resuelto al último `app-release.apk`; detalle en [`docs/07_validacion_v1.md`](docs/07_validacion_v1.md).

---

## Privacidad, licencia y atribución

Este repositorio es **público** para hospedar el snapshot en GitHub Pages, ejecutar CI y permitir la descarga del APK. Contiene solo código, documentación, datos públicos y fixtures de fuentes públicas con datos de contacto redactados. **No incluye** claves, contraseñas, keystore, `keystore.properties`, datos personales del autor ni de amigos. El keystore de firma y sus credenciales viven fuera del repositorio y están ignorados por Git.

- **Código y APK:** públicos para transparencia y descarga directa; no se otorga una licencia open-source sobre el código de la app.
- **Tipografías:** Rajdhani, IBM Plex Sans e IBM Plex Mono bajo SIL Open Font License; textos en [`docs/licenses/`](docs/licenses/).
- **Datos:** río y alertas de SIAGUAPY (MADES), DMH/DINAC y SEN; clima de Open-Meteo (CC BY 4.0, uso no comercial); titulares enlazan a los medios originales (ABC Color, La Nación, NPY, La Tribuna y HOY) sin copiar la nota completa. La PWA no usa cookies, analytics ni CDNs y guarda solo el último snapshot y la ubicación en `localStorage`.
- **Sin datos personales** en el repositorio; ver `scripts/tests/test_privacy.py`.
