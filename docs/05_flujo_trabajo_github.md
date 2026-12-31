# Flujo de trabajo profesional y GitHub — Modo Alerta

**Fecha:** 27/12/2026  
**Cuenta GitHub:** https://github.com/miravosqueinteresante  
**Repositorio:** https://github.com/miravosqueinteresante/modo-alerta (público)  
**Snapshot (GitHub Pages):** https://miravosqueinteresante.github.io/modo-alerta/snapshot.json  
**Visibilidad:** pública (datos y código sin secretos; habilita GitHub Pages/Actions gratuitos).

---

## 1. Principio de trabajo

**Primero se cierra el contrato; después se codifica.** El orden es:

1. Corregir los hallazgos de `docs/04_auditoria_proyecto.md` en docs, spec y plan. ✅ (M0, 27/12/2026)
2. Aprobar el spec y el plan actualizados.
3. Crear el repositorio `modo-alerta`, registrar issues/hitos y activar protección de `main`.
4. Implementar por incrementos verticales con PR, tests y checkpoints (M1 → M4).
5. Publicar snapshot y APK; validar con amigos; tag `v1.0.0`.

No se escribe código de producción mientras el spec o el plan tengan contradicciones abiertas.

---

## 2. Estructura de trabajo en GitHub

- **Rama principal:** `main`, protegida: requiere PR y checks de CI en verde; sin force-push ni borrado. No se exige aprobación externa porque el proyecto es unipersonal (el autor revisa su propio PR y deja registro del check verde); si en el futuro se suma otra persona, activar “Require approvals”.
- **Ramas cortas:** `docs/...`, `feat/...`, `fix/...`, `chore/...`; una por issue/tarea. Una rama puede cubrir una tarea del plan (M1.1, M2.3, …).
- **Issues:** cada tarea del plan y cada hallazgo de auditoría relevante se convierte en issue con etiquetas:
  - `type:docs`, `type:spec`, `type:android`, `type:data`, `type:news`, `type:release`, `type:ci`
  - `priority:critical`, `priority:high`, `priority:medium`, `priority:low`
  - `area:android`, `area:pipeline`, `area:ui`, `area:security`, `area:ci`
- **Milestones (hitos):**
  - `M0 · Auditoría y contrato` — corregir docs/spec/plan (completado en docs; issue de cierre al crear el repo).
  - `M1 · App instalable con datos de muestra` — bootstrap, modelos/parser, repositorio con respaldo, tema visual (actualizado a NERV-9 en v1.1.0), ViewModel, pantalla principal, build.
  - `M2 · Datos reales de río y clima + publicación + caché/offline` — pipeline SIAGUAPY/DMH/SEN/Open-Meteo, compuerta fail-closed, OkHttp, caché, GitHub Pages, rollback.
  - `M3 · Titulares de la crisis` — RSS seguro, filtro/dedupe, integración en snapshot, UI de titulares.
  - `M4 · Release y validación` — accesibilidad/edge-to-edge, CI, APK release firmado, instrumento de validación, tag `v1.0.0`.
- **PRs:** pequeños, un tema por PR; descripción con qué cambia, por qué, cómo se verificó y “Closes #N”. No merge directo a `main`.
- **Commits:** atómicos y descriptivos (Conventional Commits: `feat:`, `fix:`, `docs:`, `test:`, `chore:`, `ci:`). Cada tarea del plan deja al menos un commit.
- **Checkpoints:** al final de cada hito y después de cada bloque de 2–3 tareas: tests verdes, build OK, revisión humana antes de seguir.

---

## 3. CI/CD y publicación (cero costo)

### 3.1 CI — `.github/workflows/ci.yml`

- Disparadores: `pull_request` y `push` a `main`.
- Jobs:
  - **Python:** checkout, Python 3.12, `pip install -r scripts/requirements.txt`, `python -m pytest scripts/tests -q`, `python scripts/check_docs_links.py`.
  - **Android:** checkout, JDK 21 (Temurin), `chmod +x gradlew` (Linux), `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; cache de Gradle con `gradle/actions/setup-gradle`.
  - **Web:** checkout, Node 24 (`actions/setup-node@v7`, cache npm sobre `web/package-lock.json`), en `web/`: `npm ci`, `npm run test`, `npm run build`, `npx playwright install --with-deps chromium webkit firefox`, `npm run test:e2e`; desde la raíz `git diff --exit-code -- web/dist` para exigir que el build versionado coincida con el código.
- Sin secretos. El APK debug se sube como artefacto de CI (retención corta), no se commitea; `web/dist` sí se versiona (necesario para publicar la web sin Node en el workflow horario).

### 3.2 Snapshot + web — `.github/workflows/snapshot.yml`

- Disparadores: `schedule` (`cron: '7,22,37,52 * * * *'`, **cada 15 minutos**, desfasado del inicio de hora UTC para mitigar el throttling de GitHub Actions), `workflow_dispatch` y `push` a `main` con cambios en `web/dist/**` (publica la web al mergear sin esperar el cron).
- Permisos: `contents: read`, `pages: write`, `id-token: write`.
- Concurrencia: `group: pages`, `cancel-in-progress: false`.
- Job **build (sin Node/npm):** checkout; Python 3.12; instalar requirements; `python -m pytest scripts/tests -q`; `python scripts/curate_shelters.py --out scripts/data/shelters.json` (**best-effort**, `continue-on-error: true`; mínimo 100 refugios, escritura atómica; si falla se conserva el JSON anterior); `python scripts/build_snapshot.py --out build/pages/snapshot.json` (compuerta fail-closed); `cp -R web/dist/. build/pages/`; subir Pages artifact (`actions/upload-pages-artifact`, path `build/pages`) y artefacto de rollback `snapshot-${{ github.run_id }}` (solo `snapshot.json`, retención 30 días). Así una falla de npm/tests web o del portal de refugios no bloquea los datos de Android.
- Job **deploy:** `environment: github-pages`; `actions/deploy-pages`.
- Job **verify:** descarga el artefacto de la corrida y hace `GET` a `snapshot.json?v=${{ github.run_id }}` (reintentos hasta 2 min) y lo valida con `snapshot_gate.py`; además ejecuta `python scripts/verify_web_deployed.py --root-url https://miravosqueinteresante.github.io/modo-alerta/ --version <run_id>` para comprobar HTML (`#app`, CSP, script module, manifest), `manifest.webmanifest` (nombre, start_url, 3 iconos) y `sw.js`. Si algo no coincide, falla el job.
- Jobs **alert / resolve** (`issues: write`): si la corrida falla, abren o actualizan el issue `Pipeline snapshot Modo Alerta: corrida fallida`; cuando vuelve a estar verde, lo cierran.
- Si la compuerta Python falla, **no se publica** y el sitio anterior queda intacto. Una sección curada vencida (refugios) no bloquea el snapshot principal: la app la oculta fail-closed.
- **Healthcheck `.github/workflows/healthcheck.yml`:** cron cada 30 min (`11,41 * * * *`) y `workflow_dispatch`; valida que el snapshot publicado tenga ≤60 min y que el pronóstico DMH no esté vencido; abre/cierra un issue propio si falla/recupera.
- Pages se configura una vez con origen “GitHub Actions” (Settings → Pages → Source: GitHub Actions). La raíz sirve la PWA; `/snapshot.json` sigue igual para Android.
- **Cron de GitHub poco confiable (observado 29/12/2026):** con `cron: '17 * * * *'` GitHub solo ejecutó ~5 corridas programadas en 24 h (retrasos/omisiones bajo carga), por lo que el snapshot superó las 3 h y la app mostró `DESACTUALIZADO`. Por eso el cron pasó a cada 15 min (`7,22,37,52`): aumenta las chances de una corrida saludable sin costo en repo público. Si el snapshot publicado supera las 3 h, la app avisa `DESACTUALIZADO` aunque siga mostrando los últimos datos oficiales; una corrida manual `gh workflow run snapshot.yml` lo actualiza de inmediato.
- **Disparador externo opcional (garantía real de frecuencia):** para no depender del scheduler de GitHub, un cron externo puede invocar `workflow_dispatch` con un token guardado **fuera del repo**:
  1. Crear un **fine-grained PAT** (GitHub → Settings → Developer settings → Fine-grained tokens): acceso solo al repositorio `miravosqueinteresante/modo-alerta`, permiso **Actions: Read and write** (mínimo), con vencimiento y rotación.
  2. Guardarlo como secreto del scheduler externo (por ejemplo `GITHUB_TOKEN` en Cloudflare Workers Secrets o cabecera de `cron-job.org`). **Nunca** commitearlo, exponerlo en Pages, en la PWA ni en el APK.
  3. Llamar cada 15–30 min al endpoint de dispatch (responde `204 No Content`):
     ```bash
     curl -X POST \
       -H "Accept: application/vnd.github+json" \
       -H "Authorization: Bearer $GITHUB_TOKEN" \
       -H "X-GitHub-Api-Version: 2022-11-28" \
       https://api.github.com/repos/miravosqueinteresante/modo-alerta/actions/workflows/snapshot.yml/dispatches \
       -d '{"ref":"main"}'
     ```
  4. Ejemplo mínimo con Cloudflare Worker Cron Trigger:
     ```js
     export default {
       async scheduled(_event, env) {
         const res = await fetch(
           'https://api.github.com/repos/miravosqueinteresante/modo-alerta/actions/workflows/snapshot.yml/dispatches',
           {
             method: 'POST',
             headers: {
               Authorization: `Bearer ${env.GITHUB_TOKEN}`,
               Accept: 'application/vnd.github+json',
               'X-GitHub-Api-Version': '2022-11-28',
               'Content-Type': 'application/json',
             },
             body: JSON.stringify({ ref: 'main' }),
           },
         )
         if (!res.ok) console.error('dispatch failed', res.status)
       },
     }
     ```
     con `triggers.crons = ["7,22,37,52 * * * *"]` en `wrangler.toml` o la frecuencia deseada.
  5. Monitorear `gh run list --repo miravosqueinteresante/modo-alerta --workflow snapshot.yml --limit 5`; si el token filtra, revocarlo y rotarlo. El cron de GitHub puede quedar como respaldo; las compuertas fail-closed, verificación y rollback no cambian.

### 3.3 Rollback — `.github/workflows/rollback.yml`

- `workflow_dispatch` con input `run_id` (corrida exitosa anterior, retención 30 días).
- Descarga su artefacto `snapshot-<run_id>`, lo revalida con `snapshot_gate.py` (frescura ajustada al `generated_at` del artefacto), arma `build/rollback/pages` con `web/dist` actual (checkout de `main`) + `snapshot.json` antiguo, lo publica en Pages y verifica snapshot y web.
- **Rollback de web:** git revert del commit que cambió `web/` + `web/dist/` (el push resultante dispara `snapshot.yml` y republica con snapshot fresco); no requiere tocar el APK.
- Documentar en el README de operaciones/release el run ID usado.

### 3.4 Web/PWA y Releases

- La web v1.0.0 no crea GitHub Release: se publica por Pages desde `main`. El botón `DESCARGAR APK` apunta a `releases/latest/download/app-release.apk`; **el último Release debe seguir siendo Android** (`v1.3.3`) para que ese enlace no devuelva 404.
- Cambios web: editar `web/`, correr `npm ci && npm run test && npm run build && npm run test:e2e`, commitear `web/` y `web/dist/`, mergear a `main` con CI verde; el push de `web/dist` dispara el deploy.
- Releases Android: ver [`06_release_y_distribucion.md`](06_release_y_distribucion.md).

### 3.5 APK y Releases

- El APK release firmado se construye localmente (keystore fuera del repo; ver [`06_release_y_distribucion.md`](06_release_y_distribucion.md)) y se adjunta a **GitHub Releases** con el tag de la versión (por ejemplo `v1.3.3`); no se commitea binario al repo.
- En cada Release: APK, SHA-256, notas de cambios y pasos de instalación.
- **Secretos:** ninguno en v1 (noticias sin IA, Open-Meteo sin key, Pages sin token manual). Si en el futuro se firma en CI, el keystore va en GitHub Secrets y nunca en el repo. `.env`, `keystore.properties`, `*.jks`, `*.keystore` y `local.properties` están en `.gitignore`.

---

## 4. Orden inmediato (qué hacer ahora)

1. ✅ **M0 (docs)** — Matriz de fuentes, contrato del snapshot, publicación fail-closed, spec completo, plan por hitos, paleta/seguridad/versionado documentados (27/12/2026).
2. **Aprobación humana** del spec y del plan actualizados.
3. **Crear repo** `modo-alerta` en `miravosqueinteresante`, commit inicial de docs en `main`, configurar Pages (GitHub Actions), activar protección de `main`, crear issues/milestones M0–M4.
4. **M1.1** — bootstrap Android con Gradle wrapper y versiones fijadas.
5. Implementar M1 → M2 → M3 → M4 con PRs y checkpoints.

---

## 5. Definición de “terminado” por incremento

- Tests nuevos pasan; tests previos siguen pasando.
- Build compila; lint sin errores nuevos.
- Criterios de aceptación del issue cumplidos.
- Cambio documentado (README/spec/ADR según corresponda).
- Sin secretos, sin datos privados, sin permisos innecesarios.
- PR revisado y aprobado antes de mergear a `main`.
- Checkpoint del hito registrado antes de avanzar.

---

## 6. Gestión de riesgos y decisiones

- Decisiones arquitectónicas relevantes se registran como ADR corto en [`docs/decisions/`](decisions/README.md) (snapshot estático vs backend; noticias RSS sin IA; sin notificaciones; publicación Pages fail-closed; matriz de fuentes de río; navegación booleana; toolchain Android).
- Si una fuente automática requerida (río, clima, noticias) cambia o falla de forma persistente, el pipeline **no publica** un snapshot degradado; la app muestra caché/respaldo con antigüedad. Las fuentes automáticas se reintentan (3 intentos, backoff exponencial) y las secciones curadas opcionales degradadas se marcan/ocultan en la app sin bloquear el resto (ADR-014).
- Si una ubicación no tiene estado oficial de 4 niveles, se muestra “Sin dato” (Encarnación y Ciudad del Este) o se retira de la v1; no se infiere.
- **Rollback de snapshot:** workflow `rollback.yml` con el `run_id` anterior.
- **Rollback de app:** release anterior permanece en GitHub Releases; para instalar una versión anterior puede requerirse desinstalar (Android no permite downgrade normal), sin pérdida de datos personales porque no hay cuentas.
