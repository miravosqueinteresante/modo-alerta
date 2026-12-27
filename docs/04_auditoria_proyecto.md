# Auditoría del proyecto — Modo Alerta v1

**Fecha:** 26/12/2026 · **Correcciones M0:** 27/12/2026  
**Alcance:** documentación, foco de producto, arquitectura, plan de implementación y entorno técnico. Sin código todavía.  
**Skills revisadas (carpeta local de skills del proyecto):** `spec-driven-development`, `planning-and-task-breakdown`, `incremental-implementation`, `test-driven-development`, `source-driven-development`, `security-and-hardening`, `api-and-interface-design`, `documentation-and-adrs`, `shipping-and-launch`, `doubt-driven-development`.

---

## 1. Veredicto

> **Nota (27/12/2026, v1.1.0):** esta auditoría es histórica de M0/v1.0.0. La identidad visual fue reemplazada por el rediseño cyberpunk **NERV-9** (ver `docs/03_identidad_visual_cyberpunk.md` y ADR-008); las menciones a “16 bits/pixel art/Capi” en este documento describen el estado auditado en esa fecha.

**El foco del proyecto es correcto.** Es una app privada para autor + amigos, con alcance acotado, presupuesto cero, sin contacto con personas, datos abiertos, sin IA en noticias y una arquitectura simple (app + snapshot estático). La combinación río + clima + titulares de crisis con identidad visual propia (originalmente 16 bits; actualmente cyberpunk NERV-9) tiene sentido y respeta las restricciones.

**La base técnica es razonable, pero el proyecto todavía no está listo para implementar sin retrabajo.** Hay cuatro bloqueantes principales:

1. No está resuelto **dónde se publica** el `snapshot.json` ni **quién lo actualiza** con qué frecuencia.
2. El **spec** no cubre los seis bloques mínimos de `spec-driven-development` (comandos, estructura, estilo, testing, boundaries y supuestos).
3. El **plan** es horizontal y tiene tareas demasiado grandes para `planning-and-task-breakdown`; faltan checkpoints, criterios de aceptación por tarea y una tarea de publicación/programación.
4. Hay **decisiones técnicas abiertas** (versiones exactas, hosting, coordenadas, selectores) y una inconsistencia de secuencia: el snapshot de respaldo no existe hasta la Task 8, pero la UI se prueba antes.

---

## 2. Lo que está bien (no tocar)

- **Foco y restricciones:** usuario inicial, no objetivos, anti-objetivos y criterios de privacidad están claros.
- **Elección de arquitectura:** snapshot JSON estático + caché + respaldo embebido evita backend y reduce costo/mantenimiento.
- **Fuentes:** SIAGUAPY como fuente primaria de río y Open-Meteo para clima/lluvia es coherente; los avisos oficiales se enlazan sin scrapear.
- **Noticias Opción A:** RSS extractivo, sin IA, sin API key, sin copiar artículos completos; reduce riesgo de alucinación.
- **Identidad visual:** paleta definida, reglas de accesibilidad, sin assets de juegos existentes.
- **Testing:** las tareas de modelos/parser/repositorio/noticias tienen enfoque TDD con fixtures.
- **Documentación:** hay README, contexto, fuentes, arquitectura, identidad, spec y plan; los enlaces locales están completos.

---

## 3. Hallazgos priorizados

### 🔴 Crítico / Alto

#### A1 — No hay decisión de hosting ni proceso de actualización del snapshot
**Dónde:** `docs/02_arquitectura_tecnica.md` §6, `spec` §11, plan Task 10.  
**Problema:** se dice “GitHub Pages o host estático” y `BuildConfig.SNAPSHOT_URL` “apuntando al publicado”, pero no hay URL, repo, workflow ni frecuencia definidos. Sin eso, la app vive del snapshot de respaldo y nunca muestra datos nuevos.  
**Mejora:** decidir antes de codificar: repo público de GitHub + GitHub Pages (publicar `docs/snapshot.json`), o alternativa equivalente. Agregar tarea explícita de publicación y programación (aunque v1 sea manual: comando único + frecuencia mínima diaria). Definir cadencia: noticias/clima cada 30–60 min si hay automatización; mínimo diario.

#### A2 — El spec no cumple los seis bloques de `spec-driven-development`
**Dónde:** `spec` completo.  
**Problema:** faltan secciones explícitas de **Commands** (build/test/lint), **Code Style** (ejemplo y convenciones), **Testing Strategy** (frameworks/rutas/cobertura), **Boundaries** (Always / Ask First / Never) y **Assumptions**. El spec delega en otros documentos, pero no es autosuficiente y deja decisiones abiertas en §11.  
**Mejora:** agregar esas secciones al spec antes de implementar. Resolver o asignar explícitamente las decisiones abiertas: versiones exactas, coordenadas, selectores HTML (se fijan en Task 8 con fixtures) y host.

#### A3 — El plan no sigue `planning-and-task-breakdown` ni `incremental-implementation`
**Dónde:** plan Tasks 1–10.  
**Problema:**
- Es un corte horizontal por capas (modelos → repositorio → tema → ViewModel → UI → pipeline), no slices verticales.
- Tareas demasiado grandes: Task 1 toca 8+ archivos; Task 6 toca 8+; Task 8 toca 10+; Task 9 toca 7+. El límite recomendado es ~5 archivos por tarea.
- No hay checkpoints después de 2–3 tareas.
- No hay bloque explícito de **Acceptance criteria / Dependencies / Estimated scope** por tarea (solo tests y commits).
**Mejora:** reorganizar en 4 hitos verticales con checkpoint:
1. **Hito 1 — App instalable con datos de muestra:** bootstrap + modelos + repositorio con asset de respaldo + tema + UI mínima + build.
2. **Hito 2 — Datos reales de río y clima:** pipeline SIAGUAPY/Open-Meteo + integración snapshot.
3. **Hito 3 — Pulso de la crisis:** pipeline RSS + UI de noticias.
4. **Hito 4 — Cierre:** publicación, offline, accesibilidad, APK y validación.
Dividir Tasks 1, 6, 8 y 9 en subtareas de ≤5 archivos.

#### A4 — El snapshot de respaldo llega tarde y hay una duplicación en el plan
**Dónde:** plan Task 2/3/6/8/10.  
**Problema:** `SnapshotRepository` (Task 3) y `HomeScreen` (Task 6) dependen de `assets/fallback_snapshot.json`, pero ese asset recién se genera en Task 8. La app compila pero no muestra contenido hasta Task 8. Además, Task 10 dice “Implementar SnapshotCache en SnapshotRepository” cuando ya se implementa en Task 3.  
**Mejora:** crear un `fallback_snapshot.json` mínimo en Task 2/3 (puede ser un fixture con los campos completos); reemplazarlo por el real en Task 8. Eliminar la frase duplicada de Task 10.

#### A5 — Versiones y configuración Android sin fijar
**Dónde:** plan Global Constraints/Task 1/10, spec §11.  
**Problema:** el plan dice “targetSdk/compileSdk = última estable instalada”, sin versiones exactas de AGP, Kotlin, Compose BOM, OkHttp, serialization y DataStore. `source-driven-development` exige detectar versiones y basar las APIs en documentación oficial. Además Task 1 no menciona `buildFeatures { buildConfig = true }` ni dependencias de test (`kotlinx-coroutines-test`). El entorno tiene SDK 36 y 37.1, build-tools 36.0.0, Java 21, adb 37.0.1; Gradle no está en PATH.  
**Mejora:** fijar versiones estables y compatibles en `gradle/libs.versions.toml`, verificar documentación oficial de AGP/Kotlin/Compose, habilitar `buildConfig`, declarar deps de test en Task 1, y registrar el resultado del build en Task 1.

#### A6 — Las noticias son “titulares”, no un “resumen”: riesgo de promesa confusa y filtro sin validar
**Dónde:** `spec` §2/§7.2, `docs/00`, `docs/03`, plan Task 6/9.  
**Problema:** la Opción A no redacta un resumen; muestra títulos y extractos. Llamar a la sección “Pulso de la crisis” con un supuesto “resumen” puede generar expectativa incorrecta. Además, los 4 feeds RSS se tomaron de `muchotexto.net`; falta verificar en vivo que sigan disponibles y que el filtro de palabras clave no traiga deportes/policial ni duplicados.  
**Mejora:** en la UI llamarlo “Titulares de la crisis” (o “Pulso de la crisis · titulares”) y aclarar “sin resumen generado”. En Task 9, antes de implementar, congelar fixtures reales de los 4 feeds y probar falsos positivos/negativos con al menos 30 titulares.

---

### 🟠 Medio

#### M1 — Seguridad: validar URLs externas, snippets y transporte
**Dónde:** plan Task 2/9/10; `docs/02` §9.  
**Problema:** los títulos/snippets/URLs vienen de fuentes externas no confiables (`api-and-interface-design`: tratar respuestas de terceros como no confiables; `security-and-hardening`: validar en la frontera). El plan no exige validar que las URLs de noticias sean `http/https` antes de abrirlas, ni limpiar HTML de snippets, ni forzar HTTPS/cleartext off. Tampoco hay auditoría de dependencias antes de generar el APK.  
**Mejora:** agregar pruebas para `url` segura (`http/https`, sin `javascript:`/`file:`), `snippet` sin HTML y límite de longitud; configurar `network_security_config`/`usesCleartextTraffic=false`; incluir revisión de dependencias antes de cerrar Task 10.

#### M2 — Faltan checkpoints y criterios de aceptación verificables por tarea
**Dónde:** plan completo.  
**Problema:** los tests y commits están bien, pero no hay “Acceptance criteria” explícitos ni checkpoints formales; los criterios de éxito de validación con amigos son informales (“≥2 dicen que lo usarían”).  
**Mejora:** agregar a cada tarea: acceptance, verification, dependencies, scope; agregar checkpoints después de Hito 1, 2 y 3. Definir las 3 preguntas exactas de feedback y un criterio go/no-go escrito.

#### M3 — Validación con amigos poco operativa
**Dónde:** `docs/00` §6, `spec` §7.5.  
**Problema:** “al menos 2 dicen que lo usarían” no define cómo se recoge; el `validacion_v1.md` aparece recién en Task 10. Para un MVP privado no necesitamos analytics, pero sí un instrumento simple y consistente.  
**Mejora:** definir 3 preguntas cerradas (p. ej. claridad, confianza en la fuente, utilidad percibida en la última crecida) + canal (WhatsApp), y registrar respuestas manualmente en una tabla.

#### M4 — Faltan ADRs y registro de decisiones abiertas
**Dónde:** `docs/` (no existe `docs/decisions/`).  
**Problema:** `documentation-and-adrs` pide registrar decisiones arquitectónicas relevantes con contexto y alternativas. Las decisiones están dispersas en narrativa; el hosting, versiones y liberación siguen abiertos.  
**Mejora:** agregar ADRs cortos: ADR-001 snapshot estático vs backend; ADR-002 noticias RSS extractivas sin IA; ADR-003 sin notificaciones en v1; ADR-004 hosting público del snapshot. Mantenerlos actualizados.

#### M5 — Pruebas de UI/accesibilidad insuficientes
**Dónde:** plan Task 6/7/10; `docs/03` §7.  
**Problema:** hay tests unitarios de formatters y mapeo, pero no pruebas de UI Compose ni criterios medibles de accesibilidad. El spec dice “identidad legible y accesible” sin métricas.  
**Mejora:** agregar 2–3 pruebas Compose (estado con contenido, `news.items` vacío → “Sin noticias por ahora”, estado offline/caché), y checklist medible: contraste 4.5:1, targets ≥48dp, `contentDescription`, texto no truncado a fuente grande.

#### M6 — Validación de datos del snapshot incompleta
**Dónde:** plan Task 2/3/8/9, `docs/02` §4.  
**Problema:** el parser valida `schema_version` y JSON, pero no rangos/valores de `status`, `condition`, niveles negativos/improbables, URLs, fechas; un valor externo corrupto podría mostrarse tal cual.  
**Mejora:** validar en el parser: `status` en enum permitido, `condition` en enum, nivel numérico finito y rango razonable, URL `http/https`, fechas parseables; valor inválido → `null`/“Sin dato”, nunca crash.

#### M7 — Frecuencia de actualización y frescura no definidas
**Dónde:** `docs/02` §5/§6, plan Task 8/10.  
**Problema:** la UI usa `generated_at` para antigüedad, pero no hay acuerdo de cada cuánto se regenera el snapshot ni cómo se garantiza. El umbral de 6 h es arbitrario sin cadencia.  
**Mejora:** definir política: snapshot cada 60 min en GitHub Actions o ejecución manual diaria documentada; mostrar `observed_at` de cada fuente además de `generated_at`; ajustar umbral a la cadencia.

#### M8 — Navegación y estado de “Ver más” sin definir
**Dónde:** plan Task 6, `spec` §7.2.  
**Problema:** se menciona `NewsScreen` pero no cómo se navega (no hay librería de navegación en el stack); puede llevar a sobreingeniería o a una implementación improvisada.  
**Mejora:** decidir explícitamente: estado booleano en `HomeScreen` (`showNews`) + `BackHandler`, o Navigation Compose; para v1, estado booleano simple y documentado.

#### M9 — Fuentes de noticias y atribución/licencias
**Dónde:** `docs/01` §2.8, `spec` §7.3.  
**Problema:** se asume que los 4 feeds RSS son accesibles y utilizables; no se verificó en esta ronda el estado en vivo ni términos de cada medio; el uso de titulares + extracto corto + link es razonable pero requiere atribución visible y no copiar contenido.  
**Mejora:** verificar HTTP 200 y estructura RSS de los 4 feeds antes de Task 9 (fixture); documentar atribución y política de no almacenar contenido completo; revisar términos si el proyecto deja de ser privado.

---

### 🟡 Bajo

- **B1 — Git no inicializado:** el plan asume commits en Task 1; inicializar repo y remoto antes de implementar.
- **B2 — `docs/snapshot.json` generado:** decidir si se versiona (necesario si GitHub Pages sirve desde `docs/`); el `.gitignore` actual no lo excluye, ok.
- **B3 — `README` y docs:** enlaces locales verificados (0 roto). Mantener índice al añadir ADRs/validación.
- **B4 — Assets de pixel art:** definir carpeta `design/` y licencia de fuentes en `docs/licenses/` antes de Task 7. *(Cumplido en v1.0.0; reemplazado en v1.1.0 por fuentes OFL Rajdhani/IBM Plex y HUD NERV-9, ver ADR-008.)*
- **B5 — Release APK:** documentar firma debug vs release y cómo instalar en teléfonos de amigos (orígenes desconocidos); no hay Play Store.

---

## 3.bis Adenda — revisión adversarial de contexto fresco (doubt-driven)

Una segunda revisión, con contexto fresco y sesgo a desaprobar, encontró estos bloqueantes adicionales. Se listan aparte porque cambian la prioridad: **no hay que empezar a codificar hasta resolverlos.**

| Severidad | Hallazgo | Evidencia / problema | Corrección concreta |
|---|---|---|---|
| **Crítico** | **Cobertura de río incorrecta para 2 de 6 ubicaciones** | La página de SIAGUAPY (26/12) lista Asunción, Concepción, Villeta y Pilar en el río Paraguay; **no lista Encarnación ni Ciudad del Este** (son estaciones del Paraná). `docs/01` §3 mapea las 6 a SIAGUAPY; el plan solo implementa parser SIAGUAPY/SEN y no un parser DMH real. | Construir una matriz verificada por ubicación: estación, fuente, datum/unidades y fecha. Implementar parser DMH y precedencia entre fuentes. Si una estación no tiene estado oficial de 4 niveles, mostrar `sin_dato`; no inferir. Evaluar dejar 4 ubicaciones si no hay fuente confiable para las otras 2. |
| **Crítico** | **La tendencia del río no se puede producir ni atribuir con el esquema actual** | El parser SIAGUAPY planeado devuelve station/level/status/date/source, **no tendencia**; SIAGUAPY no trae columna de variación. La tendencia solo está en DMH/SEN y el esquema tiene un único `source`/`observed_at` para todo el bloque `river`. | Separar `level/status` y `trend` como bloques con su propio `value`, `source`, `source_url`, `observed_at`; o `sources[]` documentado. Mostrar variación DMH/SEN solo con su fecha y fuente; si no, “Sin dato”. Agregar tests de fuentes/fechas mixtas. |
| **Crítico** | **Un scrape roto puede sobrescribir el último snapshot válido y la caché** | `docs/01` exige preservar el último snapshot válido, pero el plan captura fallos, escribe `null` y publica igual. La app solo valida `schema_version` y locations no vacío, así que aceptaría un snapshot degradado. Task 8 puede sobrescribir el fallback con una corrida fallida. | Agregar **compuerta fail-closed**: validar 6 IDs, frescura y cobertura mínima antes de publicar; escritura atómica; si falla, salir con error y conservar el snapshot anterior. No regenerar el asset embebido desde corridas fallidas. La app debe rechazar snapshots remotos degradados o más viejos que la caché. |
| **Alto** | **Ventanas de pronóstico y frescura engañosas** | `rain_next_3h_mm`/`24h` son totales estáticos calculados al generar; a las 2 h ya no son “las próximas 3 h”. `observed_at` de Open-Meteo es modelado, no observado. La antigüedad se calcula solo con `generated_at`, así que un snapshot nuevo con río de ayer aparece como “Actualizado hace minutos”. | Guardar ventana explícita (`valid_from`/`valid_until`) o serie horaria y calcular próximas 3 h/24 h en la app. Renombrar `observed_at` a `modeled_at` donde corresponda; expirar/reetiquetar pronósticos vencidos. Frescura por sección con su propia fecha. |
| **Alto** | **Contraste de la paleta falla el estándar propio (4.5:1)** | `alert_red` sobre `bg_panel` ≈ 3.02:1 y sobre `bg_panel_alt` ≈ 2.19:1; `coral` sobre `bg_panel` ≈ 4.17:1 (cálculo de la revisión). `alert_red` es el estado “Desastre”. | Rehacer chips de estado con texto `ink` sobre panel oscuro + color en icono/borde, o retunear tokens. Test unitario de pares de contraste y verificación TalkBack/200% font scale. |
| **Alto** | **El plan no compila como está escrito** | Task 3 usa `BuildConfig.SNAPSHOT_URL` definido recién en Task 10; falta `buildFeatures { buildConfig = true }`. Task 6 usa `SampleLocation` inexistente; no hay factory/DI para `SnapshotRepository`/DataStore/`HomeViewModel`; `SelectedLocationStore` es síncrono aunque DataStore es Flow/suspend; Task 10 repite `SnapshotCache` ya hecho en Task 3. | Definir `BuildConfig` y URL en Task 1/3; reemplazar `SampleLocation`; documentar wiring manual/factory en `MainActivity`; hacer el store `suspend`/Flow; eliminar el paso duplicado de Task 10. Compilar tras cada tarea. |
| **Alto** | **Pruebas del plan son mayormente placeholders** | Muchos “tests” son comentarios o nombres de función; `readResource` no está definido; Task 6 solo prueba formatters, no pantalla, estados offline, links ni accesibilidad. El Self-Review afirma cobertura de riesgos que no existe. | Hacer tests ejecutables: MockWebServer para repositorio/red; Compose/Robolectric o instrumentados para UI crítica; tests de parser con fixtures reales; checklist de dispositivo real. |
| **Alto** | **Falta publicación/actualización real** | No hay host elegido, workflow, cron, permisos, cache-busting, validación post-deploy ni rollback. `--publish-dir docs` no publica nada por sí solo. | Decidir repo público + GitHub Pages (o alternativa) y agregar tarea de deploy: Actions con `schedule`/`workflow_dispatch`, permisos mínimos, concurrencia, publicación atómica, validación del JSON desplegado, rollback y prueba desde instalación limpia. |
| **Alto** | **Especificación incompleta y supuestos sin resolver** | Spec sin Commands/Code Style/Testing Strategy/Boundaries/Assumptions; §11 deja versiones, selectores, coordenadas y hosting al implementador. Criterios como “identidad legible y accesible” no son medibles. | Completar spec antes de codificar; resolver hosting, matriz de versiones y contrato de fuentes; hacer aceptación medible (6 IDs, matriz offline/caché, contraste, TalkBack, permisos, frescura). |
| **Alto** | **Contradicciones de alcance/navegación** | `docs/02` §3 dice “una pantalla y un diálogo”; §7 dice “Pantalla Pulso de la crisis”; plan global dice “sin navegación multi-pantalla” pero Task 6 crea `NewsScreen`. `docs/00` y spec tienen criterios de validación distintos (“sin contacto” vs instalar con amigos). Pull-to-refresh es obligatorio en alcance y “opcional” en Task 6; “5–8 noticias” es fijo aunque el pipeline admita 0–8. | Elegir un modelo de navegación (pantalla de detalle simple o estado booleano) y reflejarlo en todos los docs. Alinear validación con amigos como prueba no bloqueante. Hacer pull-to-refresh obligatorio y noticias condicionales (0–8). |
| **Alto** | **Fronteras de datos externos sin hardening** | Parser solo valida schema/lista; sin límites de tamaño, longitud, rangos, enums, fechas. Links de noticias se abren sin validar esquema/host; XML sin protección DTD/entidades; sin límite de respuesta HTTP. | Limitar tamaño HTTP; usar `defusedxml` o rechazar DTD; limpiar HTML/control chars; limitar títulos/snippets; validar coordenadas, niveles, fechas y enums; aceptar solo HTTPS en allowlist de hosts; `ACTION_VIEW` con try/catch. Tests de inputs maliciosos. |
| **Medio** | **Modelos Kotlin contradicen el contrato de nulabilidad** | Schema dice que river/weather/alerts y campos pueden faltar o ser null; modelos hacen no-null `RiverInfo.station`, `status`, `NewsInfo.generatedAt`, `NewsItem.title/url`. Un `status: null` tira todo el snapshot. | Hacer opcionales los campos semánticamente opcionales con defaults; tests de `null` explícito; separar validación estructural de decodificación; política de evolución de schema. |
| **Medio** | **Caché puede retroceder a un snapshot más viejo** | Cualquier respuesta remota válida reemplaza la caché; no compara `generated_at` con la caché. | Rechazar snapshots con fecha futura y no reemplazar caché con `generated_at` más viejo; escritura atómica temp+rename; tests de remoto viejo/fallido. |
| **Medio** | **Filtro RSS y licencias de noticias subespecificados** | Coincidencia por substring de `SEN` matchea “senador”, “presente”; `ruta`, `puerto`, `temporal`, `emergencia` traen ruido. Sin umbral de similitud ni corpus de prueba. La Nación puede emitir links `http://`; términos/robots de medios sin verificar. | Matching con límites de palabra y sin tildes/frases; definir similitud y score; probar con corpus real de falsos positivos; aceptar 0–8; verificar términos y usar allowlist/upgrade HTTPS. |
| **Medio** | **Solo APK debug; sin firma release ni actualización** | Task 10 habla de APK debug/release pero solo ensambla debug. Sin keystore, `versionCode`, SHA-256 ni prueba de actualización. | Tarea de release: keystore fuera del repo, credenciales no versionadas, build release firmado, instalar sobre versión anterior, publicar checksum e instrucciones de instalación/rollback. |
| **Medio** | **Toolchain/Gradle/edge-to-edge** | Versiones sin fijar; Gradle no instalado y sin instrucciones de bootstrap/checksum; `targetSdk >= 35` exige edge-to-edge y no hay `enableEdgeToEdge()`/insets; Python sin `tzdata` para Windows. | Fijar matriz AGP/Kotlin/Compose con wrapper y checksum; elegir compile/targetSdk (36 o 37.1) con AGP compatible; agregar edge-to-edge/insets y verificación en dispositivo; fijar `tzdata`. |

---

## 4. Plan de mejora recomendado (ordenado)

1. **Congelar la matriz de fuentes por ubicación (nuevo crítico).** Verificar estación, fuente, datum/unidades y fecha para las 6 ubicaciones; sumar parser DMH o reducir ubicaciones sin fuente confiable; definir precedencia SIAGUAPY → SEN → DMH y `sin_dato` cuando no haya estado oficial.
2. **Corregir el contrato del snapshot (nuevo crítico).** Separar nivel/estado y tendencia con fuente/fecha/URL propias; agregar ventanas de pronóstico/frescura; definir validación, nulabilidad y evolución del schema.
3. **Agregar compuerta fail-closed y publicación real (crítico/alto).** Validar cobertura/frescura antes de publicar; escritura atómica; no sobrescribir el último snapshot bueno; decidir host (GitHub Pages u otro) + workflow/cron o proceso manual documentado; validar post-deploy y rollback.
4. **Completar el spec y resolver decisiones abiertas.** Commands, Code Style, Testing Strategy, Boundaries, Assumptions; versiones exactas, hosting, navegación, selectores y coordenadas.
5. **Reestructurar el plan en hitos verticales (riesgo primero).** Validar fuentes reales y fixturas primero; un flujo completo para una ubicación; luego 6 ubicaciones; noticias; cierre. Dividir Tasks 1/6/8/9, agregar acceptance/verify/dependencies/scope y checkpoints; hacer tests ejecutables (no placeholders) y corregir interfaces que no compilan.
6. **Reforzar seguridad, noticias y accesibilidad.** Validación de URLs/snippets/XML/tamaños; filtro RSS con límites de palabra y corpus real; contraste de paleta corregido y testeado; TalkBack/200%; edge-to-edge/insets.
7. **Cerrar release y validación.** APK release firmado (keystore fuera del repo), `versionCode`, checksum, actualización/rollback; 3 preguntas exactas y criterios go/no-go alineados entre docs.
8. **Recién después:** ejecutar Task 1 (bootstrap) e implementar por hitos.

---

## 5. Respuesta directa a las preguntas

**¿Estamos enfocando el proyecto y la parte técnica de la forma correcta?**  
**Sí en dirección y arquitectura; todavía no en preparación para ejecutar.** El foco es correcto y simple; la arquitectura estática es adecuada para 3–5 amigos; las fuentes y la Opción A de noticias son sensatas. Pero antes de codificar hay que cerrar hosting/actualización, completar el spec y reordenar el plan.

**¿Qué podemos mejorar?**  
Cerrar las decisiones abiertas, convertir el plan en hitos verticales con checkpoints, agregar publicación/programación, fijar versiones, crear el snapshot de respaldo temprano y endurecer validación/seguridad de noticias y datos.

**Siguiente paso:** aplicar estas mejoras a `docs/superpowers/specs/...design.md` y `docs/superpowers/plans/...md` y recién entonces aprobar el inicio de la implementación.

---

## 6. Estado de correcciones — M0 (27/12/2026)

**Nombre confirmado:** Modo Alerta · repo `modo-alerta` · paquete `com.modoalerta.app`.  
**Spec:** `docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md` · **Plan:** `docs/superpowers/plans/2026-12-27-modo-alerta-v1.md`.

### 6.1 Hallazgos originales

| ID | Estado | Dónde quedó resuelto |
|---|---|---|
| A1 Hosting/actualización | ✅ Resuelto | `docs/02` §7, `docs/05` §3, plan M2.9 (Pages + workflow horario + verify + rollback) |
| A2 Spec incompleto | ✅ Resuelto | Spec §2–§8: Commands, Project Structure, Code Style, Testing Strategy, Boundaries, Assumptions; decisiones abiertas cerradas |
| A3 Plan horizontal/tareas grandes | ✅ Resuelto | Plan por hitos verticales M1–M4, tareas ≤5–6 archivos, acceptance/verify/dependencies/scope, checkpoints cada 2–3 tareas |
| A4 Fallback tardío/duplicado | ✅ Resuelto | Plan M1.4 crea `fallback_snapshot.json`; M2.7/M3.3 lo actualizan solo desde corrida válida; sin paso duplicado |
| A5 Versiones sin fijar | ✅ Resuelto | `docs/02` §2, spec §3, plan M1.1: AGP 9.5.3, Gradle 9.9.4 (SHA-256), Kotlin 2.5.0, Compose BOM 2026.12.00, compileSdk 37.1, targetSdk 37, minSdk 26, buildConfig=true, deps de test |
| A6 Noticias “resumen”/filtro | ✅ Resuelto | “Titulares de la crisis” en docs/00, 01, 03 y spec; filtro con límites de palabra y corpus real en M3.1–M3.3 |
| M1 Seguridad URLs/snippets/transporte | ✅ Resuelto | `docs/02` §9, `docs/01` §2.8, plan M1.3/M2.8/M3.1/M3.4/M4.3 (HTTPS, allowlist, `defusedxml`, límites 2 MB/3 MB, limpieza HTML, Intent try/catch) |
| M2 Checkpoints/acceptance | ✅ Resuelto | Plan con Acceptance, Verification, Dependencies, Estimated scope y checkpoints C1–C4 |
| M3 Validación con amigos | ✅ Resuelto | `docs/00` §3 y §6, `docs/07` (3 preguntas cerradas, tabla, go/no-go, no bloqueante) |
| M4 ADRs | ✅ Resuelto | `docs/decisions/` ADR-001 a ADR-007 |
| M5 Tests UI/accesibilidad | ✅ Resuelto | `docs/03` §7, `docs/02` §10, plan M1.8/M3.4/M4.1 (Compose/Robolectric, contraste, TalkBack, 200 %, 48 dp, insets) |
| M6 Validación de snapshot | ✅ Resuelto | `docs/02` §4 (rangos/enums/fechas/URLs/nullables), plan M1.3 y M2.7 |
| M7 Cadencia/frescura | ✅ Resuelto | `docs/01` §4.3, `docs/02` §5/§7 (cadencia horaria, frescura por bloque, vencimiento de pronóstico) |
| M8 Navegación | ✅ Resuelto | `docs/00` §4, `docs/02` §3, spec §7.2: `showNews` booleano + `BackHandler`, diálogo Fuentes; sin Navigation Compose |
| M9 Feeds/atribución | ✅ Resuelto | `docs/01` §2.8: 4 feeds verificados HTTP 200 el 27/12/2026, allowlist, atribución, sin texto completo |
| B1 Git no inicializado | ⏳ Pendiente de aprobación | Paso inmediato tras aprobar M0: crear repo `modo-alerta` y commit inicial de docs |
| B2 `docs/snapshot.json` | ✅ Resuelto | No se versiona: Pages publica artefacto; fallback embebido se actualiza por PR explícito |
| B3 Enlaces de docs | ✅ Verificado | `scripts/check_docs_links.py` en CI (M4.2); verificación local 27/12/2026 sin enlaces rotos |
| B4 Assets/fuentes | ✅ Resuelto | Plan M1.6 añade fuentes OFL y `docs/licenses/`; carpeta `design/` para editables |
| B5 Release APK | ✅ Resuelto | `docs/06_release_y_distribucion.md`, plan M4.3 (keystore fuera del repo, versionCode, SHA-256, instalación, rollback) |

### 6.2 Adenda adversarial (doubt-driven)

| Hallazgo | Estado | Resolución |
|---|---|---|
| Cobertura de río 2/6 incorrecta | ✅ Resuelto | `docs/01` §2–§3: SIAGUAPY solo 4 estaciones (nivel+estado); DMH cubre 6 (nivel+variación); SEN respaldo; Encarnación/CdE con `status=sin_dato`, sin inferir |
| Tendencia no atribuible | ✅ Resuelto | Schema separa `river.level` y `river.trend` con `source`, `source_url`, `observed_at` propios (`docs/02` §4, `docs/01` §4) |
| Scrape roto sobrescribe snapshot/caché | ✅ Resuelto | Compuerta fail-closed + escritura atómica (`docs/02` §6), app rechaza remoto inválido/futuro/más viejo (`docs/02` §4–§5) |
| Pronóstico estático/frescura engañosa | ✅ Resuelto | `weather.hourly` + `modeled_at`/`valid_from`/`valid_until`; app calcula 3 h/24 h y máx/mín; “Pronóstico vencido” (`docs/01` §2.5, `docs/02` §4–§5) |
| Contraste de paleta | ✅ Resuelto | `coral` → `#FF6B8A`, `alert_red` → `#FF6B6B`; texto siempre `ink`/`ink_muted`; estado = icono/borde ≥3:1; `ThemeContrastTest` (`docs/03` §2) |
| Plan no compila | ✅ Resuelto | Spec/plan con interfaces consistentes, `BuildConfig` desde M1.2, sin `SampleLocation`, wiring manual en `MainActivity`, `SelectedLocationStore` Flow/suspend, sin duplicados |
| Tests placeholder | ✅ Resuelto | Plan con tests ejecutables (JUnit, MockWebServer, Robolectric, pytest) y código de test inicial; se escriben antes de implementar |
| Publicación irreal | ✅ Resuelto | `docs/02` §7, `docs/05` §3, plan M2.9: workflow, permisos, concurrencia, artefacto, verify, rollback |
| Spec incompleto/supuestos | ✅ Resuelto | Spec completo §1–§15 con Assumptions y decisiones cerradas |
| Contradicciones alcance/navegación | ✅ Resuelto | `docs/00` §4–§6, `docs/02` §3/§8, spec §7: una pantalla + vista titulares booleana; pull-to-refresh obligatorio; 0–8 noticias; validación no bloqueante |
| Fronteras de datos sin hardening | ✅ Resuelto | `docs/02` §9, `docs/01` §2.8, plan M1.3/M2.8/M3.1/M3.4 |
| Modelos Kotlin no-null | ✅ Resuelto | Modelos nullables con defaults; sanitización y validación estructural separadas (`docs/02` §4) |
| Caché retrocede | ✅ Resuelto | Rechazo de remoto con `generated_at` futuro (>10 min) o menor que caché; escritura atómica (`docs/02` §5) |
| Filtro RSS y licencias | ✅ Resuelto | `docs/01` §2.8: normalización, `\b`, lista acotada, umbral, corpus de 30+, allowlist, 0–8, atribución |
| Solo APK debug | ✅ Resuelto | `docs/06`, plan M4.3: release firmado, keystore fuera del repo, SHA-256, prueba de actualización y rollback |
| Toolchain/Gradle/edge-to-edge | ✅ Resuelto | `docs/02` §2 y §8, plan M1.1/M1.2/M4.1: versiones fijadas, wrapper con SHA-256, `tzdata`, `enableEdgeToEdge()` + insets |

**Conclusión M0:** los bloqueantes documentales quedaron cerrados. Queda pendiente la aprobación humana del spec/plan y la creación del repositorio público `modo-alerta` para iniciar M1.1.
