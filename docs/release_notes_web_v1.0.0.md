# Modo Alerta Web/PWA v1.0.0 — Modo Alerta en el navegador + botón de APK

**Fecha:** 28/12/2026  
**URL:** https://miravosqueinteresante.github.io/modo-alerta/  
**Versión web:** `1.0.0` (independiente del APK Android; el último GitHub Release sigue siendo `v1.3.1`)  
**Tipo:** publicación web/PWA en GitHub Pages; **no** crea un GitHub Release nuevo (para no romper `releases/latest/download/app-release.apk`).

## Qué incluye

- **Modo Alerta directo en el navegador** en la raíz de GitHub Pages: sin landing intermedia ni instalación obligatoria.
- **Botón `DESCARGAR APK`** en el header que apunta al último `app-release.apk` del Release (`.../releases/latest/download/app-release.apk`) y enlace secundario a notas/SHA-256 en el diálogo `FUENTES`.
- **Paridad funcional con Android v1.3.1** salvo notificaciones:
  - 6 ubicaciones, río, estado oficial, tendencia, rezago, pronóstico DMH, umbrales en fichas y gráfica SVG accesible con referencias históricas.
  - Clima orientado a lluvia, lluvia modelada en cuencas, titulares (incluye HOY) y pantalla de feed.
  - Centro de Crisis con pestañas (`ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS`), búsqueda de refugios sin acentos, filtro/contador, `Ver todos (N)`, vencimiento fail-closed, referencias por ciudad, guía plegable, aviso DMH, rutas/eventos, cuencas y teléfonos (`tel:`/WhatsApp/Fuente).
  - Franja fija **911 / 132 / 141** visible sin desplazarse, con roles abreviados a texto grande.
- **PWA/offline:** manifest con iconos 192/512/maskable, service worker que precachea el app shell (sin `snapshot.json`), último snapshot válido en `localStorage`, respaldo embebido compartido con Android y estados `LIVE / CACHÉ / RESPALDO / SYNC… / DESACTUALIZADO`.
- **Seguridad/privacidad:** CSP estricta en producción, solo HTTPS validado y allowlist de noticias, render sin HTML crudo, sin CDN/Google Fonts/analytics/cookies ni llamadas a la API de GitHub en runtime; fuentes self-hosted.
- **Accesibilidad:** HTML semántico, roles/ARIA, foco visible, objetivos ≥48 px, soporte 200 % sin desborde horizontal.

## Despliegue

- `snapshot.yml` publica en el mismo artefacto de Pages `web/dist/` (versionado y verificado en CI) + `snapshot.json` fresco; **no ejecuta Node/npm**, así una falla web no bloquea los datos de Android. Se dispara por cron, `workflow_dispatch` y push con cambios en `web/dist/**`.
- `rollback.yml` conserva la web actual y restaura el snapshot anterior; verifica snapshot y web con `scripts/verify_deployed.py` y `scripts/verify_web_deployed.py`.
- Rollback de la web: revertir el commit de `web/` + `web/dist/` y volver a desplegar (dispara `snapshot.yml`).

## Pruebas

- **Vitest/Testing Library:** 82 tests verdes (12 archivos): parser/sanitizador, formatters, URLs, repositorio/caché/fallback (incluye caché futura/baja calidad), shell, río/gráfica, clima/cuencas/noticias, centro de crisis completo, estados y confianza de contactos.
- **Playwright:** 12 E2E verdes + 1 skipped (verificación offline Chromium-only) en Chromium, WebKit y smoke Firefox: raíz, APK, manifest/iconos, CSP (antes de scripts), búsqueda móvil, guía, back del navegador, offline reload con caché, 360×740 al 200 %, 320×640 y dos columnas en escritorio.
- **Python:** 110 tests verdes (incluye `verify_web_deployed.py` y tests de invariantes de workflows); `npm audit`: 0 vulnerabilidades.
- **Android:** 115 tests verdes, lint y `assembleDebug` OK; sin cambios en la app ni en el pipeline de datos.

## Limitaciones conocidas

- La primera visita sin conexión no puede cargar el app shell (el service worker necesita una primera carga online); después funciona offline con caché/respaldo.
- La instalación PWA depende del navegador: Chrome/Edge ofrecen instalación; en iOS Safari se usa “Añadir a pantalla de inicio”; no hay notificaciones push/locales.
- `frame-ancestors` no se aplica por `<meta>` y GitHub Pages no permite cabeceras HTTP propias; no hay protección de clickjacking por header (app estática sin login).
- Safari/iOS físico y TalkBack quedan como verificación manual pendiente; los tests cubren WebKit de escritorio.
- Los datos siguen siendo los mismos del snapshot y mantienen las limitaciones de v1.3.1 (refugios de Asunción con vigencia 48 h, pronóstico DMH curado, sin ocupación en tiempo real).
- No es una alerta oficial ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.
