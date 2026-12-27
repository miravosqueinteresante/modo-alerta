# Modo Alerta v1.1.0 — Rediseño cyberpunk NERV-9

**Fecha:** 27/12/2026  
**Tag:** `v1.1.0`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 2 · **versionName:** 1.1.0  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

Rediseño **solo de diseño gráfico y estética**; todas las secciones y funcionalidades de v1.0.0 se mantienen.

- Nueva identidad **cyberpunk NERV-9**: negro grafito, naranja NERV, cian fósforo y amarillo de foco; paneles HUD biselados, retícula/scanline sutil y franjas de advertencia en estados críticos.
- **Tipografía legible**: Rajdhani (títulos/números), IBM Plex Sans (texto) e IBM Plex Mono (telemetría/fechas), todas OFL y empaquetadas localmente. Se eliminan Silkscreen, Pixelify Sans, la escena pixel con Capi y el barco.
- **Nuevo héroe: gráfica de hitos de altura del río** (`MÍN → AYER* → HOY → MÁX`) con fechas, línea cian, punto actual naranja pulsante y etiquetas de récord (`HOY = MÁX HISTÓRICO` / `HOY = NUEVO MÁX`).
- Datos: `river.milestones` opcional en el snapshot, construido desde mínimo/máximo histórico de DMH + nivel actual + ayer derivado solo si nivel y tendencia comparten fecha. Compatible con snapshots anteriores.
- Chip de estado de datos en el header (`LIVE`, `DESACTUALIZADO`, `CACHÉ`, `RESPALDO`, `SYNC…`) y banda de frescura rediseñada.
- Se mantienen: 6 ubicaciones, río, clima, titulares RSS (0–8, sin IA), “Abrir feed”, fuentes/avisos, enlaces seguros, caché, respaldo offline, refresco, manejo de errores y compuerta fail-closed.

## Calidad y verificación

- Pipeline Python: **75 tests** verdes (DMH con mín/máx histórico, merge de hitos, compuerta, fixtures reales, privacidad).
- App Android: **72 tests** unitarios/Robolectric verdes (contraste NERV-9, modelo/gráfica de hitos, chip de estado, UI, parser/repositorio, red).
- `lintDebug` y `assembleDebug` OK; CI en GitHub Actions.
- Release firmado con el mismo keystore local fuera del repositorio; `apksigner verify` OK; `versionCode 2`.
- Verificación visual y funcional en dispositivo Android 16 (ver `docs/07_validacion_v1.md`).

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256 publicado en las notas.
2. Si ya tenés v1.0.0 instalada, el APK se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## Limitaciones conocidas

- No envía notificaciones ni alertas automáticas en la v1.
- No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911.
- El pronóstico es modelado (Open-Meteo), no una observación; no usarlo para decisiones de seguridad.
- La gráfica de hitos usa mín/máx histórico publicado por DMH; si DMH no está disponible, muestra los hitos disponibles o `SIN HITOS HISTÓRICOS`.
- La validación con 3–5 amigos es informal y no bloqueante; resultados en `docs/07_validacion_v1.md`.

## SHA-256

```text
4116935367BFE38B50C848C7F8551EF5566BAE527511D56C017B51D274960389  app-release.apk
```

Tamaño: 11 387 873 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que v1.0.0).
