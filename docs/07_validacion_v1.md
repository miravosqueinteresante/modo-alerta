# Validación privada v1 — Modo Alerta

**Fecha:** 27/12/2026  
**Naturaleza:** validación informal con 3-5 amigos cercanos. **No bloquea** los tags técnicos `v1.0.0` / `v1.1.0` / `v1.2.0` / `v1.2.1` / `v1.2.2` / `v1.3.0` / `v1.3.1`; sirve para decidir mejoras de v1.4.  
**Privacidad:** sin analytics, sin cuentas, sin datos personales en este documento; usar códigos A–E.

---

## 1. Preparación

1. Release candidate instalado y verificado según [`06_release_y_distribucion.md`](06_release_y_distribucion.md).
2. Snapshot publicado y app probada en un dispositivo propio (modo avión incluido).
3. Mensaje de invitación por WhatsApp con:
   - link al APK de GitHub Releases y SHA-256,
   - pasos de instalación (Android 8.0+, permitir apps desconocidas),
   - aviso “No es una alerta oficial; es un tablero personal de consulta”,
   - las 3 preguntas.

## 2. Checklist técnico previo (verificado en dispositivo el 27/12/2026)

Dispositivo real con Android 16 (API 36) (modelo no publicado por privacidad), APK release `v1.0.0` (`versionCode 1`).

- [x] Instalación limpia en dispositivo real Android 8.0+ (instalado en Android 16; falta probar versiones antiguas).
- [x] Se muestran las 6 ubicaciones; Asunción (9,17 m / Desastre / +8 cm), Concepción (9,62 m / Desastre / -7 cm), Villeta (9,09 m / Desastre / +9 cm) y Pilar (9,37 m / Crítico / +12 cm) con estado SIAGUAPY; Encarnación (10,28 m / Sin dato / +2 cm) y Ciudad del Este (31,53 m / Sin dato / -118 cm) con nivel y tendencia DMH.
- [x] Nivel/estado y tendencia muestran fuente y fecha propias (`SIAGUAPY · 27/12`, `DMH · 26/12`/`27/12`); Encarnación/Ciudad del Este muestran “Estado oficial de 4 niveles no publicado para esta estación”.
- [x] Clima muestra lluvia 3 h/24 h y máx/mín; la lógica de “Pronóstico vencido” está cubierta por tests unitarios (no se forzó el vencimiento en dispositivo).
- [x] Modo avión con caché: “Datos guardados · hace 5 min” conservando la ubicación seleccionada; primer arranque sin red tras instalación limpia: “Datos de respaldo · generado el 27/12 18:43”; sin crashes.
- [x] Botón de refresco funciona al recuperar red: “Actualizado hace 9 min” y datos de Open-Meteo actualizados; pull-to-refresh usa el mismo flujo (cubierto por implementación y tests).
- [x] “Titulares de la crisis”: 3 en inicio, “Ver más” visible con 8 items, lista de 8 (máx. 2 por fuente), “Volver” regresa; link abre Chrome y Back vuelve a Modo Alerta; estado vacío cubierto por test Compose.
- [x] Diálogo “Fuentes y avisos” abre y cierra; aviso “No es alerta oficial · DMH/SEN” y fuentes visibles en el pie.
- [~] TalkBack: `contentDescription` presente en el árbol de UI para chips (“Ubicación…, seleccionada”), gráfica de hitos (“Perfil de altura de…”), chip de estado de datos e indicador de estado; no se activó el servicio TalkBack para verificar el habla completa.
- [x] Fuente del sistema al 200 %: la app sigue funcionando y nivel, estado, fuentes y tarjetas permanecen dentro del ancho de pantalla; se restauró `font_scale=1.0`.
- [x] Objetivos táctiles ≥ 48 dp (tests Compose) y edge-to-edge: encabezado debajo de la barra de estado y pie encima de la barra de navegación en el dispositivo.
- [x] No pide ubicación, cuentas ni permisos distintos de Internet.

## 3. Preguntas para amigos (exactas)

Enviar por WhatsApp junto al APK:

1. **En una escala de 1 a 5, ¿qué tan claro te resultó el estado del río (nivel, tendencia y estado oficial)?** (1 = nada claro, 5 = muy claro)
2. **Viendo la fuente y la hora de cada dato, ¿confiarías en la información?** (Sí / No / No estoy seguro)
3. **¿La abrirías durante una crecida o temporada de lluvias?** (Sí / No / Tal vez)

Comentario abierto opcional: “¿Qué cambiarías o qué te faltó?”

## 4. Registro de respuestas

| Código | ¿Instaló sin ayuda? (Sí/No) | P1 (1–5) | P2 (Sí/No/No sé) | P3 (Sí/No/Tal vez) | Comentario breve |
|---|---|---:|---|---|---|
| A | | | | | |
| B | | | | | |
| C | | | | | |
| D | | | | | |
| E | | | | | |

No registrar nombres, teléfonos ni capturas con datos personales.

## 5. Criterios go/no-go

**Go técnico (bloqueante para `v1.0.0`):**

- [x] CI verde y release firmado con checklist de `06_release_y_distribucion.md` completo.
- [x] Snapshot publicado verificado y fallback embebido actualizado.
- [x] Checklist técnico de §2 completo o con defectos menores documentados (TalkBack por habla y versiones antiguas de Android quedan como verificación complementaria).

**Objetivo de validación (no bloqueante):**

- [ ] Al menos 3 de 5 instalaron sin ayuda.
- [ ] Al menos 2 respondieron 4–5 en P1.
- [ ] Al menos 2 respondieron “Sí” en P2.
- [ ] Al menos 2 respondieron “Sí” en P3.
- [ ] Al menos 2 respondieron las 3 preguntas.

## 6. Estado de verificación al 27/12/2026

**Automatizado / ejecutado:**

- [x] CI de GitHub Actions verde en `main` y PRs (`python` y `android`: tests, lint, assembleDebug, enlaces).
- [x] Pipeline Python: 63 tests verdes; `pip-audit -r scripts/requirements.txt` sin vulnerabilidades conocidas.
- [x] App Android: 58 tests unitarios/Robolectric verdes; `lintDebug` y `assembleDebug` OK.
- [x] Snapshot publicado en `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`; workflow `snapshot` verde; rollback real con `rollback.yml` revirtió `generated_at` al artefacto anterior.
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 1`, `versionName 1.0.0`; `-PversionCode=2` genera versionCode 2 con la misma firma.
- [x] `docs/07` y enlaces locales verificados con `scripts/check_docs_links.py`.

**Verificado en dispositivo físico (27/12/2026, Android 16 / API 36, `adb` autorizado):**

- [x] Instalación limpia del APK release `v1.0.0` (versionCode 1) y arranque correcto; hash del APK reconstruido coincide con el publicado (`064BE64F…C5431`).
- [x] Actualización real `versionCode 2` sobre `versionCode 1` con `adb install -r` y la misma firma: instala sin desinstalar y conserva la ubicación seleccionada (Pilar). Luego se desinstaló y reinstaló limpio `v1.0.0`.
- [x] 6 ubicaciones verificadas en pantalla, incluidas Encarnación y Ciudad del Este con estado “Sin dato” y atribución DMH.
- [x] Caché offline (“Datos guardados · hace 5 min”) y respaldo embebido en primer arranque sin red (“Datos de respaldo · generado el 27/12 18:43”).
- [x] Refresco manual con red (“Actualizado hace 9 min”), diálogo de fuentes, “Ver más” con lista de 8 titulares, “Volver”, link externo abre Chrome y Back regresa.
- [x] Fuente del sistema al 200 % sin crash y contenido dentro del ancho; restaurada a 100 %.
- [x] Sin crashes en `logcat`; sin contenido bajo barras del sistema (edge-to-edge por bounds de UI).

**Pendiente / complementario (no bloquea el release):**

- [ ] Verificación completa con TalkBack hablado (semántica `contentDescription` ya verificada en el árbol de UI).
- [ ] Prueba en dispositivos con Android 8–15 (solo se probó Android 16).
- [ ] Pull-to-refresh por gesto (el botón “Actualizar” se verificó; ambos usan el mismo `onRefresh`).
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.0.0`.

## 7. Cierre

- **Fecha de evaluación:** 27/12/2026
- **Versión evaluada (versionCode / versionName):** 1 / 1.0.0
- **Resultado técnico:** go técnico (release publicado y verificado en dispositivo Android 16; pendientes complementarios arriba)
- **Resultado de validación con amigos:** pendiente de respuestas (no bloqueante)
- **Resumen de respuestas:**
- **Mejoras propuestas para v1.1 (máximo 5):**
  1.
  2.
  3.

> Si no se alcanza el objetivo de validación, se registra igualmente el resultado y se priorizan mejoras; el MVP privado y su tag técnico no se borran.

## 8. Verificación del rediseño v1.1.0 NERV-9 (27/12/2026)

**Automatizado / ejecutado:**

- [x] CI de GitHub Actions verde en `main` (`ci`, commit del rediseño NERV-9).
- [x] Pipeline Python: 75 tests verdes (hitos DMH, merge, compuerta, privacidad).
- [x] App Android: 72 tests unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- [x] Snapshot publicado en GitHub Pages con `river.milestones` en las 6 ubicaciones; la primera corrida cayó a respaldo SEN por HTTP 502 de DMH y se relanzó el workflow hasta obtener mín/máx histórico.
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 2`, `versionName 1.1.0`.

**Verificado en dispositivo físico (Android 16 / API 36):**

- [x] `v1.1.0` (versionCode 2) instalado con `adb install -r` sobre `v1.0.0` con la misma firma: actualiza conservando datos.
- [x] Arranque limpio online: chip `LIVE`, header `MODO ALERTA` / `MONITOR FLUVIAL // PY`, paneles `SYS//RÍO`, `CLIMA//OPEN-METEO`, `CRISIS//FEED`; gráfica de Asunción con `MÍN -1,61 m (02/11/24)`, `AYER* 9,09 m (26/12/26)` y `HOY = MÁX HISTÓRICO 9,17 m (27/12/26)`.
- [x] Sin red (primer arranque con `pm clear` en modo avión): chip `RESPALDO`, banner “Datos de respaldo”, gráfica de Pilar con 4 hitos (`MÍN -0,49 (06/10/44) · AYER* 9,25 (26/12/26) · HOY 9,37 (27/12/26) · MÁX 10,05 (29/05/83)`) y `MÍN -0,49` en el resumen.
- [x] Titulares: `ABRIR FEED` visible con 8 noticias, vista `TITULARES DE LA CRISIS` con `VOLVER`, fuentes y tiempos en mono, disclaimer sin IA; Back regresa.
- [x] Fuente del sistema al 200 %: textos y nivel sin desbordar el ancho ni crashear; restaurada a 100 %.
- [x] Sin crashes en `logcat`; `contentDescription` de gráfica (`Perfil de altura de…`) y chip (`Estado de datos LIVE`) presentes en el árbol de UI; `FUENTES`, `ACTUALIZAR`, `ABRIR FEED`, `VOLVER` y `CERRAR` con altura ≥48 dp (tests Compose).

**Pendiente / complementario (no bloquea el release):**

- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Pull-to-refresh por gesto en dispositivo (el botón `ACTUALIZAR` y los tests cubren `onRefresh`).
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

## 9. Verificación v1.2.0 — datos verificados, gráfica riel+detalle y clima orientado a lluvia (27/12/2026)

> **Nota histórica:** la gráfica riel+detalle de esta sección fue reemplazada en v1.2.1 por la evolución 24 h + referencias históricas (ver §10). El resto de lo verificado sigue vigente.

**Datos verificados antes de publicar:**

- [x] DMH (tabla Río Paraná, corte 26-12-2026) y SEN coinciden: Encarnación `10,28 m / +2 cm`; Ciudad del Este `31,53 m / -118 cm`. Se mantienen ambas ubicaciones (no se eliminan datos verdaderos).
- [x] SIAGUAPY no cubre esas dos estaciones: se muestra `SIN ESTADO OFICIAL` (no se infiere) y el río correcto `RÍO PARANÁ`.
- [x] Open-Meteo devuelve en vivo los campos nuevos usados por la app (humedad, nubosidad, código WMO, precipitación, sensación, viento, probabilidad horaria).

**Automatizado / ejecutado:**

- [x] Pipeline Python: **79 tests** verdes; `check_docs_links.py` OK.
- [x] App Android: **90 tests** unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- [x] Snapshot en GitHub Pages con `river_name` y clima ampliado en las 6 ubicaciones (workflow `snapshot` con actions v5).
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 3`, `versionName 1.2.0`.

**Verificado en dispositivo físico (Android 16 / API 36):**

- [x] Actualización real `v1.1.0` (versionCode 2) → `v1.2.0` (versionCode 3) con `adb install -r` y la misma firma: conserva la ubicación seleccionada (Pilar) y muestra datos `LIVE`.
- [x] Online (`LIVE`): snapshot remoto con campos nuevos; gráfica de Concepción con riel `MÍN 0,34 (07/01/68)` / `MÁX 9,70 (25/12/26)` y detalle legible de `9,62 / 9,69 / 9,70`; Encarnación muestra `RÍO PARANÁ`, `SIN ESTADO OFICIAL`, `1 DÍA DE REZAGO` y sus 4 hitos.
- [x] Sin red (`pm clear` en modo avión): chip `RESPALDO`, respaldo embebido con campos nuevos, gráfica de Pilar/Concepción y clima completo; mismo comportamiento de `RÍO PARANÁ`/`SIN ESTADO OFICIAL` en Encarnación y Ciudad del Este.
- [x] Clima online y offline: condición detallada (`CUBIERTO`, `LLOVIZNA`, `LLUVIA`, etc.), `Lloviendo ahora · 0,2 mm` / `Sin precipitación ahora`, humedad, nubosidad, `PROB. LLUVIA 3 H` y `24 H`, lluvia 3 h/24 h, máx/mín, sensación y viento.
- [x] Fuente del sistema al 200 %: header y tarjeta de río sin cortes verticales, riel apilado, resumen de hitos multilínea, clima en una columna; restaurada a 100 %.
- [x] Sin crashes en `logcat`; capturas reales en `docs/screenshots/` (home, Concepción, clima).

**Pendiente / complementario (no bloquea el release):**

- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Pull-to-refresh por gesto en dispositivo (el botón `ACTUALIZAR` y los tests cubren `onRefresh`).
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.2.0`.

## 10. Verificación v1.2.1 — gráfica de evolución 24 h + referencias históricas (27/12/2026)

**Corrección respecto de v1.2.0:**

- [x] Eliminado el riel “RANGO HISTÓRICO” (línea recta sin significado) y el resumen inferior redundante.
- [x] Línea cronológica `AYER → HOY` con hoy a la derecha: Concepción baja de `9,69 (26/12/26)` a `9,62 (27/12/26)`, coherente con `↓ -7 cm / 24 H`; Asunción sube de `9,09` a `9,17`, coherente con `↑ +8 cm`.
- [x] Mínimo y máximo histórico como tarjetas `MÍN HISTÓRICO` / `MÁX HISTÓRICO` (valor + fecha completa) o `HOY = MÁX HISTÓRICO` / `HOY = NUEVO MÁX` cuando corresponde.
- [x] Leyenda de fechas en Compose y nota `* AYER derivado de la variación de 24 h (DMH).`
- [x] Clima: etiquetas `PROB. LLUVIA 3H` / `PROB. LLUVIA 24H` sin huérfanas en otra línea.

**Automatizado / ejecutado:**

- [x] Pipeline Python: **79 tests** verdes; `check_docs_links.py` OK.
- [x] App Android: **89 tests** unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 4`, `versionName 1.2.1`.

**Verificado en dispositivo físico (Android 16 / API 36):**

- [x] Actualización real `v1.2.0` (versionCode 3) → `v1.2.1` (versionCode 4) con `adb install -r` y la misma firma: conserva la ubicación seleccionada (Concepción) y muestra datos `LIVE`.
- [x] Concepción: línea descendente de izquierda (`9,69 m` AYER* 26/12/26) a derecha (`9,62 m` HOY 27/12/26), etiquetas sin solaparse, leyenda debajo, tarjetas `MÍN HISTÓRICO 0,34 m · 07/01/1968` y `MÁX HISTÓRICO 9,70 m · 25/12/2026`.
- [x] Asunción: `AYER* 9,09 → HOY = MÁX HISTÓRICO 9,17`, tarjeta destacada en naranja y `MÍN HISTÓRICO -1,61 m · 02/11/2024`.
- [x] Clima: `PROB. LLUVIA 3H` / `PROB. LLUVIA 24H` en una línea de etiqueta; resto de métricas sin cambios.
- [x] Fuente al 200 %: leyenda apilada, tarjetas en columna, gráfica y etiquetas sin cortes; restaurada a 100 %.
- [x] Sin crashes en `logcat`; capturas actualizadas en `docs/screenshots/` (home, Concepción, clima).

**Pendiente / complementario (no bloquea el release):**

- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Pull-to-refresh por gesto en dispositivo (el botón `ACTUALIZAR` y los tests cubren `onRefresh`).
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.2.1`.

## 11. Verificación v1.2.2 — chip `SIN CLASIFICACIÓN DE ALERTA` y nota del Río Paraná (27/12/2026)

**Cambio:**

- [x] Encarnación y Ciudad del Este muestran el chip `SIN CLASIFICACIÓN DE ALERTA` (antes `SIN ESTADO OFICIAL`) y la nota “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”.
- [x] Sin cambios en datos, snapshot, pipeline, gráfica ni clima.

**Automatizado / ejecutado:**

- [x] Pipeline Python: **79 tests** verdes; `check_docs_links.py` OK.
- [x] App Android: **89 tests** unitarios/Robolectric verdes (incluye chip, `contentDescription` y nota para Encarnación y Ciudad del Este); `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 5`, `versionName 1.2.2`.

**Verificado en dispositivo físico (Android 16 / API 36, tras autorizar `adb`):**

- [x] `v1.2.2` (versionCode 5) instalado con `adb install -r` sobre v1.2.1 (misma firma).
- [x] Encarnación: chip `SIN CLASIFICACIÓN DE ALERTA`, `contentDescription` “Indicador de estado Sin clasificación de alerta” y, al desplazar, “Nivel y tendencia oficiales: DMH/SEN.” + “SIAGUAPY no publica clasificación de alerta para el Río Paraná.” junto a `1 DÍA DE REZAGO`.
- [x] Sin crashes en `logcat`; cambio cubierto por tests Compose/Robolectric.

**Pendiente / complementario (no bloquea el release):**

- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Pull-to-refresh por gesto en dispositivo.
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.2.2`.

## 12. Verificación v1.3.0 — Centro de crisis (28/12/2026)

**Alcance implementado:**

- [x] Franja fija 911/132/141 visible sin desplazarse (inicio, titulares y hub), `ACTION_DIAL` vía `Dialer` sin permiso de llamadas; 131 excluido.
- [x] Pronóstico oficial DMH curado (Mesa Técnica 23/12/2026) con fecha, fuente, pico e incertidumbre; vencimiento → “Sin pronóstico oficial vigente — consultá DMH”.
- [x] Umbrales SIAGUAPY parseados por estación (Asunción 4,5/5,5/8,0; Concepción 6,0/7,0/8,0; Villeta 5,5/7,5/8,0; Pilar 8,0/9,0/9,5 m) con “X m sobre / faltan X m”; sin umbrales en Paraná.
- [x] Centro de crisis: teléfonos por alcance/confianza, alertas DMH + enlaces SATSEN/SEN, albergues Asunción offline sin PII ni ocupación inventada (173 refugios, 3 con coordenadas, 120 con Maps, corte 28/12/2026, vigencia 48 h), referencias por ciudad, enlaces de rutas/servicios, guía offline, lluvia modelada en 2 cuencas × 3 puntos proxy.
- [x] HOY integrado como quinta fuente de titulares (portada HTML ante RSS congelado en 2023), allowlist `www.hoy.com.py`, tope 8 titulares / 2 por fuente.

**Automatizado / ejecutado:**

- [x] Pipeline Python: **102 tests** verdes; `check_docs_links.py` OK.
- [x] App Android: **107 tests** unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- [x] Snapshot en GitHub Pages (2026-12-28T14:51:54-03:00) con `river.thresholds` en 4 estaciones y `crisis` completo (173 refugios de Asunción, 11 contactos, pronóstico de 3 estaciones, guía, 2 cuencas, 8 titulares incluyendo HOY); workflow `snapshot` verde.
- [x] Release firmado: `apksigner verify` OK; huella del certificado SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`; `versionCode 6`, `versionName 1.3.0`.

**Verificado en dispositivo físico (Android 16 / API 36):**

- [x] Instalación `adb install -r` de v1.3.0 sobre v1.2.2 (misma firma); arranque correcto.
- [x] Franja fija 911/132/141 visible en inicio y tras desplazar el contenido; centro de crisis conserva la franja.
- [x] Offline con respaldo embebido (`RESPALDO`): pronóstico visible (“DMH proyecta 9,50–9,70 m”, “Pico estimado: 26/12–05/01 · ±0,20 m”, “Emitido 23/12/2026 · Pronóstico oficial de DMH.”), umbrales y hub completo.
- [x] Online (`LIVE`) tras publicar el snapshot v1.3: pronóstico, umbrales, albergues (173), teléfonos, alertas (“Sin aviso meteorológico DMH vigente al momento de la consulta”), enlaces, guía y lluvia en cuencas.
- [x] Fuente al 200 %: franja fija con roles abreviados (`POL.`, `BOMB.`, `AMB.`), sin cortes; restaurada a 100 %.
- [x] Sin crashes en `logcat`; capturas actualizadas `docs/screenshots/home.png`, `concepcion.png`, `crisis.png`.

**Pendiente / complementario (no bloquea el release):**

- [ ] Notificaciones locales (WorkManager + diff, opt-in) y mapa esquemático offline de refugios: planificados para v1.4.
- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Pull-to-refresh por gesto en dispositivo.
- [ ] Actualización periódica del pronóstico DMH curado, refugios (48 h) y eventos curados; sin mantenedor humano, la app falla cerrada y muestra enlaces oficiales.
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.3.0`.

## 13. Verificación v1.3.1 — Rediseño UX del Centro de Crisis (28/12/2026)

**Objetivo:** reducir texto y desplazamientos en el Centro de Crisis sin cambiar datos, fuentes ni reglas fail-closed (ver ADR-012).

**Cambios verificados:**

- [x] Fila compacta `CENTRO DE CRISIS · Albergues · guía · rutas · ABRIR` en inicio; sin panel extenso; franja fija 911/132/141 intacta.
- [x] Hub con pestañas `ALBERGUES / QUÉ HACER / RUTAS / ALERTAS / LLUVIA / TELÉFONOS` en dos filas (`FlowRow`) visibles; scroll horizontal a >140 %; punto amarillo en `ALERTAS` con aviso vigente.
- [x] Pronóstico DMH compacto al inicio del contenido desplazable; solo título y pestañas fijos; scroll resetea al cambiar de pestaña.
- [x] Albergues: cabecera 173 refugios, corte/verificación 28/12/2026, aviso único de ocupación sin dato oficial; búsqueda sin acentos (test “canadon” → “Cañadon Chaqueño”), limpiar y contador; búsqueda “norte” en dispositivo con **41 resultados**; listado de 6 filas + “Ver todos”; teclado abierto con resultados visibles (sin doble IME); vencimiento fail-closed.
- [x] Guía: `DURANTE` por defecto; acordeón con primera oración visible y `VER MÁS`; texto completo al expandir (cortar luz, hervir 5 min, botas/leptospirosis, dengue, cables caídos); un abierto por etapa.
- [x] Rutas/alertas/lluvia/teléfonos: filas compactas con notas visibles, estado sin aviso/sin eventos, cuencas con 7/14/30 días, tarjetas de teléfono con `LLAMAR`/`WHATSAPP`/`Fuente`; `LLAMAR` abre el marcador de Google Dialer sin llamar (comprobado `topResumedActivity=com.google.android.dialer`); WhatsApp abre `wa.me`.
- [x] Inicio: umbrales en tres fichas con `BANDA ACTUAL: …` y relación corta (`X m sobre`/`faltan X m`), apiladas a >130 %; clima con lluvia 3 h/24 h en dos columnas; diálogo de fuentes incluye HOY.
- [x] Fuente 200 %: franja con `POL./BOMB./AMB.`, umbrales apilados, pestañas con scroll horizontal, pronóstico dentro del scroll; todo legible sin cortes; restaurado a 100 %.
- [x] Sin crashes en `logcat`; capturas actualizadas `docs/screenshots/home.png`, `concepcion.png`, `crisis.png`.

**Automatizado / build:**

- [x] Python: **102 tests** verdes (sin cambios de pipeline/datos).
- [x] Android: **115 tests** unitarios/Robolectric verdes (41 en `HomeScreenTest`: pestañas, búsqueda, guía plegable, alertas, rutas, lluvia, teléfonos, albergues vencidos, snapshot sin `crisis`, 200 % lógico); `lintDebug`, `assembleDebug` y `assembleRelease` OK (3 advertencias preexistentes: `DataExtractionRules`, `MissingApplicationIcon`, `UseKtx`).
- [x] Release firmado `v1.3.1`: `versionCode 7`, `versionName 1.3.1`, tamaño 11 548 997 bytes, SHA-256 `A96FA9C760B3356D7A305F9303C2C074913912C53A3BA9C6EFEC8EAC9C13FA86`; firma `CN=Modo Alerta` (SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`).
- [x] Instalación `adb install -r` sobre v1.3.0 (misma firma) conservando datos/caché; snapshot en vivo v1.3 consumido correctamente.

**Pendiente / complementario (no bloquea el release):**

- [ ] Notificaciones locales (v1.4), mapa esquemático offline de refugios y parser automático del PDF DMH.
- [ ] Verificación hablada con TalkBack y prueba en Android 8–15.
- [ ] Actualización periódica de pronóstico DMH curado, refugios (48 h) y eventos curados.
- [ ] Invitación por WhatsApp a 3–5 amigos y registro de respuestas.

> La validación con amigos es no bloqueante para el tag técnico `v1.3.1`.

## 14. Verificación web/PWA v1.0.0 (28/12/2026)

**Objetivo:** que Modo Alerta se use directo en el navegador desde `https://miravosqueinteresante.github.io/modo-alerta/`, con paridad v1.3.1 (salvo notificaciones), offline y botón `DESCARGAR APK` al último Release, sin cambiar el snapshot ni la app Android (ver ADR-013).

**Cambios verificados:**

- [x] Raíz de Pages sirve la PWA (sin landing intermedia); `/snapshot.json` sigue respondiendo JSON con `schema_version = 1` para Android.
- [x] Botón `DESCARGAR APK` en header con `href` a `releases/latest/download/app-release.apk`, `target="_blank"` y `rel="noopener noreferrer"`; enlace `Notas y SHA-256` a `releases/latest` en `FUENTES`.
- [x] Paridad funcional: 6 ubicaciones, río (nivel/tendencia/rezago/pronóstico DMH/umbrales/gráfica SVG con referencias), clima, cuencas, titulares, Centro de Crisis completo (pestañas, albergues con búsqueda sin acentos, guía plegable, rutas/eventos, alertas, lluvia, teléfonos con `tel:`/WhatsApp) y franja fija 911/132/141 (`tel:`).
- [x] Offline real (Chromium): primera carga online instala el service worker y guarda snapshot; recarga offline sirve app shell + `CACHÉ` + nivel; `snapshot.json` ausente del precache (20 entradas) y `navigateFallbackDenylist` configurado.
- [x] Búsqueda móvil: viewport 360×740; tras abrir el hub se ven título y pestañas; “norte” → “2 resultados” (fixture) y resultados visibles; al cambiar a `QUÉ HACER` las pestañas siguen visibles debajo de la franja fija (no se desplaza la página); guía abre `Luz, agua y gas` y muestra el texto completo; franja fija visible.
- [x] Navegador: botón Back cierra el Centro de Crisis y vuelve al inicio; `Escape` cierra overlays; CSP inyectada al inicio de `<head>` (antes de scripts/estilos) sin errores de consola en Chromium/WebKit/Firefox.
- [x] 200 %: viewport 360×740 y luego 320×640: `POL./BOMB./AMB.`, botón APK y búsqueda visibles; “norte” → “2 resultados” + `EX COPACO` en viewport; `documentElement.scrollWidth <= innerWidth + 1` sin desborde horizontal; en escritorio (1280×900) inicio en dos columnas (río a la izquierda, clima/cuencas/titulares a la derecha).
- [x] Snapshots sin `crisis`/umbrales, fechas vencidas, caché futura o de baja cobertura y datos corruptos se manejan fail-closed; `localStorage` bloqueado o lleno degrada a respaldo sin romper; la confianza de contacto sin dato no se rotula como “Verificado”.
- [x] CI con job `web` (Vitest, build, verificación de `web/dist`, Playwright) y workflows con snapshot independiente de Node; `rollback.yml` conserva `web/dist` actual + snapshot viejo y verifica ambos.
- [x] Capturas actualizadas `docs/screenshots/web-home.png` (390×844 @2x) y `docs/screenshots/web-crisis.png`.

**Automatizado / local:**

- [x] Vitest + Testing Library: **82 tests** verdes (12 archivos).
- [x] Playwright: **12 passed, 1 skipped** (offline WebKit) en Chromium, WebKit y smoke Firefox; `npm audit` con 0 vulnerabilidades.
- [x] Build: JS ~172 KB (~41,7 KB gzip), CSS ~24,8 KB (~4,4 KB gzip); precache de 20 entradas (~2,36 MB, incluye fuentes TTF); `web/dist` determinista (`git diff --exit-code -- web/dist` limpio).
- [x] Python: **110 tests** verdes (incluye `verify_web_deployed.py`, workflow tests); `check_docs_links.py` OK.
- [x] Android: **115 tests**, `lintDebug`, `assembleDebug` OK sin cambios en la app.

**Publicación en vivo (28/12/2026):**

- [x] Merge local `--no-ff` a `main` (`3cac8a0` + fixes de revisión `3e1f3eb`); push disparó CI **#52401415541** y `snapshot.yml` **#52401415506** (primera publicación) y luego CI **#52404347688** y `snapshot.yml` **#52404347622** (fixes de revisión), todos **success**.
- [x] Pages verificado: `https://miravosqueinteresante.github.io/modo-alerta/` responde 200 con HTML y CSP **antes** del script/estilos (`csp < script < css`); `manifest.webmanifest` 200; `sw.js` 200; `snapshot.json` 200 `application/json` (generado `2026-12-28T20:01:47-03:00`, 8 titulares con HOY, 173 refugios); `scripts/verify_web_deployed.py --version 52404347622` → `OK: web desplegada verificada`.
- [x] Verificación en vivo con Playwright (Chromium): móvil 360×740 al 200 % sin desborde (`scrollWidth <= innerWidth + 1`), búsqueda “norte” → **41 resultados** con `EX COPACO` en viewport, al cambiar a `QUÉ HACER` la pestaña activa queda **debajo** de la franja fija, escritorio 1280×900 en **dos columnas** (río izquierda, clima/derecha), nivel `9,23 m`, botón `DESCARGAR APK` con href correcto; service worker controlando la página y recarga offline → chip `CACHÉ` + nivel `9,23 m` (único error de consola esperado: `ERR_INTERNET_DISCONNECTED` al simular offline).
- [x] Revisión final independiente del branch: sin hallazgos críticos; 5 importantes corregidos en un pase (desborde 200 %/360 px, E2E móvil 200 % real, pestañas ocultas al cambiar, caché futura/baja calidad, layout de dos columnas) + CSP antes de scripts y confianza de contacto sin dato; tests/en vivo re-verificados.
- [x] `releases/latest` sigue siendo **v1.3.1**; `releases/latest/download/app-release.apk` responde 200 con 11 548 997 bytes (mismo APK firmado). No se creó ningún GitHub Release nuevo.

**Pendiente / complementario (no bloquea):**

- [ ] Safari/iOS físico y TalkBack; prueba en Android 8–15.
- [ ] Primera visita offline no puede cargar el app shell (limitación de PWA; documentada).
- [ ] Notificaciones locales (v1.4), mapa offline de refugios y parser automático del PDF DMH.

> La validación con amigos es no bloqueante para la web v1.0.0 y para el tag Android `v1.3.1`.

## 15. Incidente de frescura `DESACTUALIZADO` y cron cada 15 min (29/12/2026)

**Síntoma:** la app mostró `DESACTUALIZADO` porque el snapshot publicado tenía `generated_at = 2026-12-29T10:39:20-03:00` y ya habían pasado más de 3 h (`STALE_AFTER_MS`) a las 14:31 PY. No fue un fallo de datos ni de conexión: todas las corridas ejecutadas terminaron `success`.

**Causa:** el cron horario `'17 * * * *'` de GitHub Actions se retrasó/omitió bajo carga; en 24 h solo corrió en contadas ocasiones (28/12 22:37Z, 29/12 04:41Z y 13:38Z).

**Mitigación aplicada:**

- [x] Corrida manual `workflow_dispatch` (`snapshot.yml` run **#52575703129**) terminó `success` y publicó `generated_at = 2026-12-29T14:32:35-03:00`; `verify_deployed.py` y `verify_web_deployed.py` verdes.
- [x] Cron de `snapshot.yml` cambiado a `'7,22,37,52 * * * *'` (cada 15 min, desfasado del inicio de hora UTC) con test en `scripts/tests/test_workflows_web.py`; documentado en `docs/00`, `docs/01`, `docs/02`, `docs/05` §3.2 y `ADR-004`.
- [x] Esquema de disparador externo opcional (`workflow_dispatch` con PAT fine-grained `Actions: write` guardado fuera del repo, p. ej. Cloudflare Worker cron) documentado en `docs/05` §3.2, sin guardar tokens en el repo.
- [x] `pytest scripts/tests -q`: **111 tests** verdes.

**Pendiente de verificación:** confirmar en las próximas horas que el nuevo cron ejecuta el workflow con la frecuencia esperada; si GitHub sigue omitiendo corridas, configurar el disparador externo opcional. El umbral de `DESACTUALIZADO` (3 h) se mantiene sin cambios.

## 16. Ícono de app Android + PWA (29/12/2026)

**Objetivo:** reemplazar el ícono default de Android y el ícono geométrico viejo de la PWA por una marca propia, legible a 32–48 px y consistente con el HUD NERV-9. Se evaluaron 3 conceptos (ola + marcador, medidor de crecida, escudo + onda) y se aprobó el **concepto 1: Ola + marcador de nivel**.

**Cambios aplicados:**

- [x] Web/PWA: SVG maestro `icon.svg`/`favicon.svg` (1024×1024, retícula + ola cian + ola teal + marcador naranja con baliza y marca de nivel); PNG `icon-192.png`, `icon-512.png`, `maskable-512.png` (arte al 86 % para zona segura) y `apple-touch-icon.png` (180 px) generados con `web/scripts/generate_icons.py` (stdlib, sin dependencias); `web/index.html` incluye `apple-touch-icon`; `web/dist` regenerado.
- [x] Android: `AndroidManifest.xml` con `android:icon` y `android:roundIcon`; `mipmap-anydpi-v26/ic_launcher.xml` y `ic_launcher_round.xml`; foreground/background/monochrome vectoriales en `res/drawable/` (glifo centrado en zona segura con escala 0.76, pivote 477.5/465, traslación 34.5/47). `minSdk 26` no requiere mipmaps raster legacy.
- [x] Documentación: `docs/03` §9 y §12, `docs/02` §3 y §12, `README.md`, spec/plan en `docs/superpowers/`, captura `docs/screenshots/app-icon.png`. Sin cambios de versión Android (`1.3.1`) ni GitHub Release nuevo.

**Verificación local:**

- [x] `pytest scripts/tests/test_app_icons.py -q`: **6 tests** nuevos verdes (geometría SVG, dimensiones/colores PNG, referencias HTML/manifest, `web/dist/index.html` en LF con `apple-touch-icon` y manifest, manifest Android, recursos adaptativos/monochrome válidos).
- [x] `pytest scripts/tests -q`: **117 tests** verdes; `check_docs_links.py` OK.
- [x] `npm ci`, `npm test` (**82 tests** Vitest) y `npm run build` OK; `npm audit` 0 vulnerabilidades; `web/dist` actualizado con los íconos nuevos.
- [x] `./gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`: **BUILD SUCCESSFUL** (115 tests Android, lint y APK debug OK).
- [x] Revisión final del branch: detectó `web/dist/index.html` con finales de línea mixtos (rompía `git diff --exit-code -- web/dist` en Linux); corregido normalizando a LF, reconstruyendo `web/dist` y agregando el test de regresión `test_web_dist_index_is_lf_and_has_icon_links` (`131787e`).
- [x] Publicación: merge local `--no-ff` a `main` (`ae34a0f`); push disparó CI **#52583094141** (Android, web con `git diff --exit-code -- web/dist` y Python) y `snapshot.yml` **#52583094216** (deploy + verify), ambos **success**.
- [x] Pages verificado: HTML 200 con `apple-touch-icon` y `favicon`; manifest con `icons/icon-192.png`, `icon-512.png` y `maskable-512.png`; los 4 PNG (192/512/maskable/apple-touch) responden 200 y son byte-idénticos a `web/dist`; SVG normalizado coincide. `releases/latest` sigue en **v1.3.1** (APK 11 548 997 bytes), sin Release nuevo.

> El APK firmado del Release `v1.3.1` conserva el ícono anterior hasta el próximo release; el cambio queda en `main` y en la PWA publicada.

## 17. Inicio: Alerta y Centro de Crisis (29/12/2026)

**Objetivo:** dar un espacio visible a **Alertas** en el inicio y renombrar el acceso `CENTRO DE CRISIS` por **`ALERTA Y CENTRO DE CRISIS`**, en paridad Android + web/PWA, sin inventar alertas ni cambiar el hub.

**Cambios aplicados:**

- [x] Fila rápida de inicio renombrada a `ALERTA Y CENTRO DE CRISIS` con subtítulo `Alertas · albergues · guía · rutas` y resumen de `crisis.official_alerts`:
  - aviso DMH vigente: punto amarillo + `AVISO DMH VIGENTE · dd/MM/yyyy` + fenómeno;
  - sin aviso: `Sin aviso DMH vigente · consultado dd/MM HH:mm`;
  - sin datos: `Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.`
- [x] Accesibilidad: descripción `Abrir alerta y centro de crisis`; en web `aria-describedby="quick-alert-summary"`; el botón sigue abriendo el hub en su pestaña inicial `ALBERGUES`.
- [x] `.gitattributes` fija `eol=lf` para `web/index.html`, `web/dist/index.html`, `web/dist/sw.js`, `web/dist/manifest.webmanifest` y SVG de iconos (`web/public/icons/*.svg`, `web/dist/icons/*.svg`), evitando el CRLF mixto de builds Windows en CI Linux y hashes `sw.js` divergentes.
- [x] Revisión final: corregidos 1 crítico (revisiones CRLF de SVG en `sw.js`, con test de regresión `test_web_dist_sw_revisions_match_lf_icon_assets`) y 2 importantes (TalkBack ahora escucha el resumen de alerta en `contentDescription`; se quitó el truncado `maxLines=2` del resumen Android y se agregó test a 200 % de escala de fuente).
- [x] Documentación: `docs/03` §11–§12, `docs/02` §8 y §12, `README.md`, spec/plan en `docs/superpowers/`.

**Verificación local:**

- [x] Web: `npm test` **84 tests** Vitest verdes (2 nuevos de `CrisisQuickRow`: aviso activo y estados sin aviso/sin datos); `npm run build` y `npm run test:e2e` OK (**12 passed, 1 skipped**; Chromium/WebKit/Firefox, 200 %/360 px sin desborde).
- [x] Android: `./gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` **BUILD SUCCESSFUL** (**118 tests**, lint y APK debug OK; 3 tests nuevos: resumen/estados, sin datos y 200 % de fuente).
- [x] Python: `pytest scripts/tests -q` **118 tests** verdes; `check_docs_links.py` OK.
- [x] Publicación: commits `481bac1` + `fd50789`; merge local `--no-ff` a `main` (`84daf47`); push disparó CI **#52587147932** (Android, Python y web con `git diff --exit-code -- web/dist` en Linux) y `snapshot.yml` **#52587148265**, ambos **success**.
- [x] Pages verificado en vivo con Playwright: inicio muestra `ALERTA Y CENTRO DE CRISIS`, subtítulo `Alertas · albergues · guía · rutas` y el aviso DMH vigente (`AVISO DMH VIGENTE · 29/12/2026`, fenómeno completo) con el botón `ABRIR`; captura actualizada `docs/screenshots/web-home.png`. `releases/latest` sigue en **v1.3.1** sin Release nuevo.

> El APK firmado del Release `v1.3.1` todavía no incluye este cambio ni el ícono nuevo; ambos quedan en `main` y en la PWA publicada hasta el próximo release.

## 18. Release v1.3.2 (29/12/2026)

**Objetivo:** publicar el APK Android `v1.3.2` con el ícono propio, el inicio `ALERTA Y CENTRO DE CRISIS` con resumen del aviso DMH y el snapshot cada 15 min, manteniendo la regla de no crear GitHub Release para la web.

**Cambios incluidos (desde `v1.3.1`):**

- [x] Ícono adaptativo propio **Ola + marcador de nivel** (foreground/background/monochrome) y PNG/SVG de la PWA.
- [x] Inicio con **`ALERTA Y CENTRO DE CRISIS`**, subtítulo `Alertas · albergues · guía · rutas` y resumen de `crisis.official_alerts` (aviso DMH vigente / sin aviso con hora de consulta / sin datos), con TalkBack completo y sin truncado a 200 %.
- [x] Snapshot cada 15 min (`cron: '7,22,37,52 * * * *'`) y disparador externo opcional documentado.
- [x] Web/PWA v1.0.0 (ya publicada en Pages) con el ícono y el resumen de alertas.
- [x] `app/build.gradle.kts`: `versionCode 8`, `versionName 1.3.2`; `docs/release_notes_v1.3.2.md` con SHA-256 y tamaño.

**Verificación local:**

- [x] `.\gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`: **BUILD SUCCESSFUL**; **118 tests** Android, `lintDebug`, `lintRelease` y APK release firmado OK.
- [x] `apksigner verify --verbose --print-certs`: esquema v2 `true`, certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
- [x] `aapt2 dump badging`: `com.modoalerta.app`, `versionCode 8`, `versionName 1.3.2`, `minSdk 26`, `targetSdk 37`; recursos `drawable/ic_launcher_*`, `mipmap/ic_launcher` y `mipmap/ic_launcher_round` presentes.
- [x] APK: `app/build/outputs/apk/release/app-release.apk`, **11 552 525 bytes**, SHA-256 `B9A4A47F206323D753A7FB7A6642A4FEEFE60D29C3A79A9BCCA57670C57E3BC4`.
- [x] `pytest scripts/tests -q`: **118 tests** verdes; `check_docs_links.py` OK; `pip-audit -r scripts/requirements.txt`: sin vulnerabilidades conocidas.
- [x] Web: **84 tests** Vitest + **12 E2E** Playwright verdes (1 skipped esperado), `npm audit`: 0 vulnerabilidades; build y `web/dist` LF.
- [x] Instalación/actualización en dispositivo físico (Android 16, `HYZ57P8LCYAAWCOB`): `adb install -r app-release.apk` sobre `v1.3.1` → **Success**; `versionCode 8`/`versionName 1.3.2`, `firstInstallTime` conservado; la app abre `LIVE` con `ALERTA Y CENTRO DE CRISIS` y aviso DMH vigente; ícono nuevo visible en el launcher. Capturas `docs/screenshots/home.png`, `concepcion.png` y `crisis.png` actualizadas a `v1.3.2`.
- [x] Publicación: CI **#52589358024** verde (python/android/web); tag anotado `v1.3.2` en `cd7a3a9`; GitHub Release **https://github.com/miravosqueinteresante/modo-alerta/releases/tag/v1.3.2** (ID `502864172`) con `app-release.apk` de 11 552 525 bytes.
- [x] Release verificado: `releases/latest` es `v1.3.2`; `releases/latest/download/app-release.apk` responde 200 con el mismo tamaño y SHA-256 `B9A4A47F206323D753A7FB7A6642A4FEEFE60D29C3A79A9BCCA57670C57E3BC4`; el Release `v1.3.1` sigue disponible.

## 19. Inicio abre directo en Alertas (29/12/2026)

**Objetivo:** que el botón del inicio `ALERTA Y CENTRO DE CRISIS` abra el Centro de Crisis directamente en la pestaña **`ALERTAS`** (en lugar de `ALBERGUES`) en Android y web/PWA.

**Cambios aplicados:**

- [x] Web/PWA: `CrisisHub` acepta `initialTab?: CrisisTabId` (por defecto `shelters`); `App` le pasa `initialTab="alerts"`.
- [x] Android: `CrisisHubScreen` inicia `tabName` en `CrisisTab.ALERTS` y usa `ALERTS` como fallback.
- [x] Tests actualizados: integración de inicio exige `ALERTAS` seleccionada y aviso DMH visible; luego se navega a `ALBERGUES` para búsqueda/listado en Android, web y Playwright. Tests del hub directo conservan `ALBERGUES` por defecto.
- [x] Documentación: `README.md`, `docs/02`, `docs/03`, spec/plan en `docs/superpowers/`.

**Verificación local:**

- [x] Web: `npm test` **84 tests** Vitest verdes; `npm run build` OK; `npm run test:e2e` **12 passed, 1 skipped** (Chromium/WebKit/Firefox; se verifica que el botón abre en Alertas y que luego ALBERGUES sigue usable a 360 px y 200 %).
- [x] Android: `./gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` **BUILD SUCCESSFUL** (**118 tests**, lint y APK debug OK).
- [x] Python: `pytest scripts/tests -q` **118 tests** verdes; `check_docs_links.py` OK.
- [x] Publicación: merge local `--no-ff` a `main` (`ad9c61c`); push disparó CI **#52592964065** (android/python/web) y `snapshot.yml` **#52592964039** (deploy + verify), ambos **success**.
- [x] Pages verificado en vivo con Playwright: al tocar `Abrir alerta y centro de crisis`, la pestaña `ALERTAS` queda seleccionada (`aria-selected="true"`) y muestra `AVISO DMH VIGENTE`; luego `ALBERGUES` sigue accesible con su buscador. `releases/latest` sigue en **v1.3.2** (sin Release nuevo).

> El APK `v1.3.2` abría `ALBERGUES`; el release `v1.3.3` ya incluye este cambio (ver §20).

## 20. Release v1.3.3 (29/12/2026)

**Objetivo:** publicar el APK Android `v1.3.3` con el botón del inicio abriendo el Centro de Crisis directamente en **`ALERTAS`**, sin cambios de datos ni permisos.

**Cambios incluidos (desde `v1.3.2`):**

- [x] `CrisisHubScreen` inicia en `ALERTAS`; `CrisisHub` web recibe `initialTab="alerts"` desde `App`.
- [x] `app/build.gradle.kts`: `versionCode 9`, `versionName 1.3.3`; `docs/release_notes_v1.3.3.md` con SHA-256 y tamaño; captura `docs/screenshots/crisis.png` actualizada con la pestaña `ALERTAS` activa.

**Verificación local:**

- [x] `.\gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`: **BUILD SUCCESSFUL**; **118 tests** Android, `lintDebug`, `lintRelease` y APK release firmado OK.
- [x] `apksigner verify --verbose --print-certs`: esquema v2 `true`, certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`.
- [x] `aapt2 dump badging`: `com.modoalerta.app`, `versionCode 9`, `versionName 1.3.3`, `minSdk 26`, `targetSdk 37`.
- [x] APK: `app/build/outputs/apk/release/app-release.apk`, **11 552 525 bytes**, SHA-256 `7A04BFE7F109C4C8CF5007070EEECF0A8FB3583767DF8E444A4FA2244E87F012`.
- [x] `pytest scripts/tests -q`: **118 tests** verdes; `check_docs_links.py` OK.
- [x] Web: **84 tests** Vitest + **12 E2E** Playwright verdes (1 skipped esperado); build y `web/dist` LF.
- [x] Instalación/actualización en dispositivo físico (Android 16, `HYZ57P8LCYAAWCOB`): `adb install -r app-release.apk` sobre `v1.3.2` → **Success**; `versionCode 9`/`versionName 1.3.3`, `firstInstallTime` conservado; al tocar `ALERTA Y CENTRO DE CRISIS` se abre `CENTRO DE CRISIS` con **`ALERTAS` seleccionada** y `AVISO DMH VIGENTE` visible; sin errores en `AndroidRuntime`.
- [x] Publicación: CI **#52594660932** verde (android/python/web); tag anotado `v1.3.3` en `5151121`; GitHub Release **https://github.com/miravosqueinteresante/modo-alerta/releases/tag/v1.3.3** con `app-release.apk` de 11 552 525 bytes.
- [x] Release verificado: `releases/latest` es `v1.3.3`; `releases/latest/download/app-release.apk` responde 200 con SHA-256 `7A04BFE7F109C4C8CF5007070EEECF0A8FB3583767DF8E444A4FA2244E87F012`; el Release `v1.3.2` sigue disponible; el dispositivo quedó actualizado con `v1.3.3`.

## 21. Pipeline resiliente: refugios automáticos, compuerta desacoplada y monitoreo (31/12/2026)

**Contexto:** el snapshot quedó bloqueado ~18 h porque `crisis.shelters.valid_until` venció y la compuerta rechazaba el snapshot completo; además `curate_shelters.py` no se ejecutaba en CI, una falla transitoria de Open-Meteo abortó una corrida sin reintentos y no había aviso operativo (ADR-014).

**Cambios aplicados:**

- [x] **Compuerta desacoplada (`snapshot_gate.py`):** `crisis.shelters` vencido es sección opcional degradada y no bloquea el snapshot principal; la app lo oculta fail-closed. Se sigue validando estructura/privacidad. Test: `test_expired_curated_shelters_do_not_block_core_snapshot`.
- [x] **Refugios automáticos (`snapshot.yml` + `curate_shelters.py`):** el workflow ejecuta la curación best-effort antes de `build_snapshot.py`; el script exige mínimo 100 ítems, escribe atómico y no sobrescribe si la fuente falla/viene incompleta. `scripts/data/shelters.json` actualizado (174 refugios, corte 31/12/2026, vigente hasta 02/01/2027 23:59:59).
- [x] **Reintentos HTTP (`scripts/sources/http.py`):** 3 intentos con backoff exponencial (0.5 s/1 s) para conexión/timeout/429/5xx, aplicado a SIAGUAPY, DMH, SEN, Open-Meteo, umbrales, avisos, RSS/HOY y curación de refugios.
- [x] **Monitoreo:** `snapshot.yml` abre/actualiza un issue si falla y lo cierra al recuperarse; `healthcheck.yml` cada 30 min verifica snapshot publicado ≤60 min y pronóstico DMH no vencido, con issue propio.
- [x] Documentación: ADR-014, `docs/decisions/README`, `docs/01`, `docs/02`, `docs/05`, `README`.

**Verificación local:**

- [x] `pytest scripts/tests -q`: **129 tests** verdes (nuevos: compuerta con refugios vencidos, reintentos HTTP, curación con mínimo/atomicidad, healthcheck, invariantes de workflows); `check_docs_links.py` OK.
- [x] `python scripts/build_snapshot.py --out build/test_snapshot.json`: snapshot local generado con 6 ubicaciones, 8 noticias, refugios nuevos (`valid_until 2027-01-02T23:59:59-03:00`), pese a timeout real de SEN (fallback DMH/SEN según contrato).
- [x] `python scripts/check_published_health.py` contra el snapshot aún viejo devolvió exit 1 con `snapshot desactualizado` y aviso de refugios vencidos (el monitoreo detecta el incidente).
- [x] Publicación: merge local `--no-ff` a `main` (`ea88183`); CI **#52971451681** verde; `snapshot.yml` **#52971470818** verde (build con curación automática de refugios, deploy, verify y job `resolve`; `alert` omitido por éxito).
- [x] En vivo: snapshot publicado `generated_at 2026-12-31T10:17:11-03:00`, 174 refugios con `valid_until 2027-01-02T23:59:59-03:00`, pronóstico DMH `2027-01-05`, clima vigente hasta `2027-01-01T10:00:00-03:00`; `check_published_health.py` local → `OK`; workflow `healthcheck.yml` **#52971749327** verde.
