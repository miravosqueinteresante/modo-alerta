# Modo Alerta v1.3.2 — Ícono propio y alertas en el inicio

**Fecha:** 29/12/2026  
**Tag:** `v1.3.2`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 8 · **versionName:** 1.3.2  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

### Ícono de app propio
- Nuevo ícono **Ola + marcador de nivel** (concepto 1): cresta cian que sube hacia el marcador naranja con baliza, segunda ola teal y retícula tenue sobre fondo oscuro. Sin texto ni degradados, legible desde 32 px.
- Android: ícono adaptativo (`ic_launcher` / `ic_launcher_round`) con foreground, background y capa **monochrome** para iconos temáticos; glifo centrado en la zona segura.
- Web/PWA: SVG maestro + PNG 192/512/maskable (zona segura al 86 %) y `apple-touch-icon` 180 px; `DESCARGAR APK` sigue apuntando al último Release.

### Alertas en el inicio
- El acceso del inicio pasa de `CENTRO DE CRISIS` a **`ALERTA Y CENTRO DE CRISIS`**, con subtítulo `Alertas · albergues · guía · rutas`.
- Resumen compacto del estado oficial de alertas en el propio botón:
  - **Aviso DMH vigente:** punto amarillo, `AVISO DMH VIGENTE · dd/MM/yyyy` y fenómeno.
  - **Sin aviso vigente:** `Sin aviso DMH vigente · consultado dd/MM HH:mm`.
  - **Sin datos:** `Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.`
- TalkBack lee el resumen completo en Android; en la web se enlaza con `aria-describedby`. Sin truncado a 200 % de escala de fuente.
- El botón sigue abriendo el Centro de Crisis en `ALBERGUES`; el hub y sus pestañas no cambian.

### Web/PWA v1.0.0
- La PWA sigue disponible en `https://miravosqueinteresante.github.io/modo-alerta/` con paridad funcional salvo notificaciones, offline tras la primera carga, instalación progresiva, botón `DESCARGAR APK` y los mismos datos oficiales. Incluye el ícono nuevo y el resumen de alertas en inicio.

### Frescura de datos
- Snapshot programado **cada 15 minutos** (`cron: '7,22,37,52 * * * *'`) para mitigar los retrasos/omisiones de GitHub Actions; si aun así pasan más de 3 h, la app sigue mostrando el aviso `DESACTUALIZADO`.

## Compatibilidad

- Misma firma y mismo keystore: se instala **encima de v1.3.1** (`versionCode 7`) conservando ubicación seleccionada y caché.
- Contrato de snapshot sin cambios (`schema_version = 1`): apps anteriores siguen funcionando.
- Sin permisos nuevos: solo `INTERNET`.
- La app no envía notificaciones ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Calidad y verificación

- Pipeline Python: **118 tests** verdes; `check_docs_links.py` OK; `pip-audit` sin vulnerabilidades conocidas.
- Web/PWA: **84 tests** Vitest + **12 E2E** Playwright verdes (1 skipped: offline solo Chromium); `npm audit` 0 vulnerabilidades; build de producción determinista en LF.
- Android: **118 tests** unitarios/Robolectric verdes; `lintDebug`, `lintRelease` y `assembleRelease` OK.
- APK release firmado verificado con `apksigner` (esquema v2, certificado `CN=Modo Alerta`, huella `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36`); `aapt2` confirma `versionCode 8`, `versionName 1.3.2`, `minSdk 26`, `targetSdk 37` y recursos `ic_launcher`/`ic_launcher_round`.
- Instalación/actualización verificada en dispositivo físico Android 16: `adb install -r app-release.apk` sobre `v1.3.1` → **Success**, mismo `firstInstallTime`, app `LIVE`, ícono nuevo en el launcher y `ALERTA Y CENTRO DE CRISIS` con el aviso DMH vigente.

## Limitaciones conocidas

Las mismas de v1.3.1: sin ocupación/cupos de refugios en tiempo real, pronóstico DMH curado con fecha, directorio de Asunción con vigencia 48 h, lluvia modelada en cuencas, rutas/cortes sin feed en tiempo real, sin notificaciones (v1.4). No es una alerta oficial ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256.
2. Si ya tenés v1.3.1 (o anterior) instalada, se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
B9A4A47F206323D753A7FB7A6642A4FEEFE60D29C3A79A9BCCA57670C57E3BC4  app-release.apk
```

Tamaño: 11 552 525 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
