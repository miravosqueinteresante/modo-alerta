# Release y distribución — Modo Alerta

**Fecha:** 27/12/2026  
**Alcance:** cómo firmar, verificar, publicar e instalar el APK privado de la v1 y cómo publicar la web/PWA en GitHub Pages. Sin Play Store.

---

## 1. Principios

- **Keystore fuera del repo y respaldado.** Si se pierde, no se pueden publicar actualizaciones que instalen sobre la app existente.
- **Ningún secreto en Git.** `keystore.properties`, `*.jks`, `*.keystore`, `*.env` están en `.gitignore`.
- **Un solo keystore para todas las versiones.** Debug y release tienen firmas distintas: si un amigo instaló un APK debug, debe desinstalarlo antes de instalar el release (y viceversa).
- **Versionado monotónico:** `versionCode` entero creciente; `versionName` semántico (`1.0.0`, `1.1.0`, …).
- **Cada release se publica con checksum SHA-256** y notas de cambios.

---

## 2. Preparación de la clave (una sola vez, local)

Requisitos: JDK 17+ (`keytool` y `apksigner` disponibles en el JDK/build-tools).

```powershell
# Guardar el keystore FUERA del repositorio
New-Item -ItemType Directory -Force "$env:USERPROFILE\.modo-alerta" | Out-Null
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\.modo-alerta\release.keystore" `
  -alias modo-alerta `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -dname "CN=Modo Alerta, OU=Privado, O=Modo Alerta, L=Asuncion, C=PY"
```

- Guardar las contraseñas en un gestor de contraseñas.
- Hacer **dos copias de respaldo** del keystore y las contraseñas en lugares seguros fuera del repo y de la nube pública.
- Crear `keystore.properties` en la raíz del repo (ignorado por Git):

```properties
storeFile=C:/Users/<usuario>/.modo-alerta/release.keystore
storePassword=...
keyAlias=modo-alerta
keyPassword=...
```

`app/build.gradle.kts` lee `keystore.properties` solo si existe y configura `signingConfigs.release`; si no existe, `assembleRelease` produce un APK sin firmar y el release no se publica.

---

## 3. Construcción y verificación

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

- APK: `app\build\outputs\apk\release\app-release.apk`
- Verificar firma:

```powershell
& "$env:ANDROID_HOME\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
```

- Checksum:

```powershell
Get-FileHash -Algorithm SHA256 app\build\outputs\apk\release\app-release.apk
```

- Auditoría de dependencias antes de publicar:
  - `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath` (revisar que no haya dependencias inesperadas).
  - `python -m pip install pip-audit` (herramienta local, no va en requirements) y `pip-audit -r scripts\requirements.txt`.

---

## 4. Prueba de actualización (misma firma)

El build acepta `-PversionCode=N` para pruebas locales; el valor comprometido en el repo es el del release.

```powershell
# 1) Instalar release candidate actual (v1.3.2, versionCode 8) sobre la versión anterior (v1.3.1, versionCode 7)
adb install -r app\build\outputs\apk\release\app-release.apk

# 2) Construir un "update" temporal con versionCode 9, misma firma (opcional, para probar el salto)
.\gradlew.bat :app:assembleRelease -PversionCode=9
adb install -r app\build\outputs\apk\release\app-release.apk
```

Verificar: la app actualiza sin desinstalar, conserva la ubicación seleccionada y la caché, y muestra datos. Luego, en el dispositivo de prueba, desinstalar el build temporal (`adb uninstall com.modoalerta.app`) antes de instalar el APK final `v1.3.2` (versionCode 8 comprometido) si se quiere probar instalación limpia.

---

## 5. Publicación del release

1. Mergear el PR de release a `main` con CI en verde.
2. Crear tag anotado y push:
   ```bash
   git tag -a v1.3.2 -m "Modo Alerta v1.3.2"
   git push origin v1.3.2
   ```
3. Crear GitHub Release `v1.3.2`:
   ```bash
   gh release create v1.3.2 app/build/outputs/apk/release/app-release.apk `
     --title "Modo Alerta v1.3.2 — Ícono propio y alertas en el inicio" `
     --notes-file docs/release_notes_v1.3.2.md
   ```
4. Incluir en las notas: SHA-256, cambios principales, requisitos (Android 8.0+), pasos de instalación, aviso “No es una alerta oficial”.

---

## 6. Instalación con amigos (Android)

1. Compartir por WhatsApp/Drive el APK de GitHub Releases y el SHA-256; verificar el hash si es posible.
2. En el teléfono: Permitir instalar apps desconocidas para la app de archivos/navegador usado (Configuración → Aplicaciones → Acceso especial → Instalar apps desconocidas).
3. Abrir el APK → Instalar. Si había un build debug previo, desinstalarlo primero por diferencia de firma.
4. Abrir **Modo Alerta**, permitir solo el permiso de Internet si el sistema lo muestra (la app no pide ubicación ni cuentas).
5. Confirmar que aparece “No es alerta oficial” y el enlace a DMH/SEN.
6. Enviar por WhatsApp las 3 preguntas de [`07_validacion_v1.md`](07_validacion_v1.md).

---

## 7. Rollback

- **App:** el APK de la release anterior permanece en GitHub Releases. Si una versión nueva falla, indicar desinstalar y reinstalar la anterior (Android no permite downgrade normal; no hay cuentas ni datos personales que se pierdan, solo caché y ubicación seleccionada).
- **Snapshot:** usar `.github/workflows/rollback.yml` con el `run_id` de la última corrida buena (ver [`05_flujo_trabajo_github.md`](05_flujo_trabajo_github.md) §3.3). El workflow conserva la web actual (`web/dist` de `main`) y verifica snapshot + web.
- **Web/PWA:** revertir el commit que modificó `web/` + `web/dist/` en `main` y pushear (dispara `snapshot.yml` y republica la web anterior con snapshot fresco); no hay APK ni Release involucrado. Ver [`release_notes_web_v1.0.0.md`](release_notes_web_v1.0.0.md).
- **Clave:** si se sospecha filtración, rotar keystore y publicar nueva app con nuevo `applicationId` o pedir desinstalación; documentar el incidente.

---

## 8. Publicación web/PWA (web v1.0.0, sin GitHub Release)

La web se publica en **GitHub Pages** (`https://miravosqueinteresante.github.io/modo-alerta/`) junto con el snapshot; **no** se crea tag ni GitHub Release para la web (el último Release debe seguir siendo Android, actualmente `v1.3.2`, para que `releases/latest/download/app-release.apk` funcione).

Checklist web:

- [ ] `cd web && npm ci && npm audit` sin vulnerabilidades.
- [ ] `npm run test` (Vitest) y `npm run test:e2e` (Chromium + WebKit + smoke Firefox, offline y 200 %) verdes.
- [ ] `npm run build` y `git diff --exit-code -- web/dist` sin cambios (el build versionado coincide).
- [ ] `pytest scripts/tests -q` y `python scripts/check_docs_links.py` verdes; workflows `ci.yml`/`snapshot.yml`/`rollback.yml` con los invariantes de `test_workflows_web.py`.
- [ ] Merge local `--no-ff` a `main` con CI verde; push; `snapshot.yml` se dispara por `web/dist/**` (o `workflow_dispatch`); deploy y verify verdes.
- [ ] Verificar en vivo: `/` 200 con la PWA, `manifest.webmanifest` 200, `sw.js` 200, `snapshot.json` 200 JSON; botón `DESCARGAR APK` resuelve al último `app-release.apk`; offline tras primera carga; `docs/07` §14 actualizado.
- [ ] No crear GitHub Release nuevo para la web; no bumpear `versionCode`/`versionName` de Android por cambios web.

---

## 9. Checklist de release (repetir en cada versión; aplicado por primera vez en v1.0.0)

- [ ] `main` con CI verde (pytest, tests Android, lint, assembleDebug, links).
- [ ] Snapshot publicado y verificado en Pages (`generated_at` coincide, 6 ubicaciones).
- [ ] Fallback embebido actualizado desde una corrida válida del pipeline.
- [ ] `versionCode`/`versionName` correctos; `keystore.properties` fuera de Git.
- [ ] `assembleRelease` firmado; `apksigner verify` OK; SHA-256 calculado.
- [ ] Instalación limpia y prueba de actualización OK.
- [ ] Checklist manual: 6 ubicaciones, offline, refresco, enlaces, TalkBack, 200 % fuente, edge-to-edge.
- [ ] Dependencias auditadas.
- [ ] Tag `v1.0.0` y GitHub Release con APK + SHA-256 + notas.
- [ ] `docs/07_validacion_v1.md` preparado; invitación enviada a 3–5 amigos.
- [ ] Aviso visible “No es alerta oficial” verificado.
