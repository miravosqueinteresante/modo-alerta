# Modo Alerta v1.3.3 — Inicio abre directo en Alertas

**Fecha:** 29/12/2026  
**Tag:** `v1.3.3`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 9 · **versionName:** 1.3.3  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

- El botón del inicio **`ALERTA Y CENTRO DE CRISIS`** ahora abre el Centro de Crisis directamente en la pestaña **`ALERTAS`**, en lugar de `ALBERGUES`.
- Al abrir se ve de inmediato el estado del aviso DMH vigente (`AVISO DMH VIGENTE`), sus enlaces oficiales y el pronóstico compacto; las demás pestañas (`ALBERGUES`, `QUÉ HACER`, `RUTAS`, `LLUVIA`, `TELÉFONOS`) siguen disponibles en la misma barra.
- Mismo cambio aplicado en la PWA (`https://miravosqueinteresante.github.io/modo-alerta/`).
- Sin cambios en datos, snapshot (`schema_version = 1`), permisos ni fuentes.

## Compatibilidad

- Misma firma y mismo keystore: se instala **encima de v1.3.2** (`versionCode 8`) conservando ubicación seleccionada y caché.
- Sin permisos nuevos: solo `INTERNET`.
- La app no envía notificaciones ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Calidad y verificación

- Pipeline Python: **118 tests** verdes; `check_docs_links.py` OK.
- Web/PWA: **84 tests** Vitest + **12 E2E** Playwright verdes (1 skipped: offline solo Chromium); build de producción determinista en LF.
- Android: **118 tests** unitarios/Robolectric verdes; `lintDebug`, `lintRelease` y `assembleRelease` OK.
- APK release firmado verificado con `apksigner` (esquema v2, certificado `CN=Modo Alerta`, huella `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`); `aapt2` confirma `versionCode 9`, `versionName 1.3.3`, `minSdk 26`, `targetSdk 37`.
- Instalación/actualización verificada en dispositivo físico Android 16: `adb install -r app-release.apk` sobre `v1.3.2` → **Success**, mismo `firstInstallTime`; al tocar `ALERTA Y CENTRO DE CRISIS` se abre el Centro de Crisis con **`ALERTAS` seleccionada** y el aviso DMH vigente visible; sin errores en `AndroidRuntime`.

## Limitaciones conocidas

Las mismas de v1.3.2: sin ocupación/cupos de refugios en tiempo real, pronóstico DMH curado con fecha, directorio de Asunción con vigencia 48 h, lluvia modelada en cuencas, rutas/cortes sin feed en tiempo real, sin notificaciones (v1.4). No es una alerta oficial ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256.
2. Si ya tenés v1.3.2 (o anterior) instalada, se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
7A04BFE7F109C4C8CF5007070EEECF0A8FB3583767DF8E444A4FA2244E87F012  app-release.apk
```

Tamaño: 11 552 525 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
