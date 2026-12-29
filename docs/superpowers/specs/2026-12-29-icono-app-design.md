# Ícono de app Modo Alerta — diseño aprobado

**Fecha:** 29/12/2026 · **Estado:** aprobado por el usuario (concepto 1 de 3)

## Intención

Reemplazar el ícono default de Android y el ícono geométrico viejo de la PWA por una marca propia, legible a 32–48 px y consistente con la estética HUD NERV-9.

## Concepto elegido

**Ola + marcador de nivel:** una cresta cian (`#45E6FF`) que sube hacia un marcador vertical naranja (`#FF6B1A`) con baliza y marca de nivel, sobre fondo `#05080D` con retícula tenue `#0E1B28` y una segunda ola teal (`#1B7F96`). Sin texto ni degradados.

## Aplicación

- **Web/PWA:** `web/public/icons/icon.svg` y `favicon.svg` como fuente vectorial; `web/scripts/generate_icons.py` genera `icon-192.png`, `icon-512.png`, `maskable-512.png` (zona segura, arte al 86 %) y `apple-touch-icon.png` (180 px) con biblioteca estándar de Python. El manifest y `web/dist` se reconstruyen.
- **Android:** icono adaptativo (`minSdk 26`) con `mipmap-anydpi-v26/ic_launcher.xml` y `ic_launcher_round.xml`, foreground vectorial con el glifo centrado en la zona segura (escala 0.76), background vectorial con retícula y capa `monochrome` para iconos temáticos; `AndroidManifest.xml` referencia ambos mipmaps.
- **Documentación:** identidad visual (`docs/03`), arquitectura (`docs/02`), validación (`docs/07` §16), README y captura `docs/screenshots/app-icon.png`.

## No objetivos

- No cambiar la paleta, tipografía ni el resto de la UI.
- No crear un GitHub Release ni cambiar `versionCode`/`versionName` en este cambio; el APK publicado se actualizará en el próximo release.
- No conservar los conceptos 2 y 3 descartados.
