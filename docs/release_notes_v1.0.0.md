# Modo Alerta v1.0.0

> **Nota histórica:** v1.0.0 usó la identidad visual 16 bits (Silkscreen/Pixelify Sans, escena pixel con Capi). Fue reemplazada por el rediseño cyberpunk **NERV-9** en `v1.1.0` (ver `docs/release_notes_v1.1.0.md`).

**Fecha:** 27/12/2026  
**Tag:** `v1.0.0`  
**Paquete:** `com.modoalerta.app`  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué incluye

- Tablero privado en 16 bits para 6 ubicaciones: Asunción, Concepción, Villeta, Pilar, Encarnación y Ciudad del Este.
- Río: nivel y estado oficial SIAGUAPY para Asunción, Concepción, Villeta y Pilar; nivel y tendencia diaria DMH/SEN para las 6. En Encarnación y Ciudad del Este el estado oficial de 4 niveles se muestra como “Sin dato” (no se infiere).
- Clima: temperatura, condición, lluvia próximas 3 h/24 h y máx/mín calculadas en la app desde la serie horaria de Open-Meteo, con aviso de “Pronóstico vencido”.
- “Titulares de la crisis”: hasta 3 titulares en inicio y lista de 0–8 en “Ver más”; RSS extractivo de ABC Color, La Nación, NPY y La Tribuna; sin IA ni resumen generado.
- Fuentes, fechas y atribuciones por bloque; enlace a DMH/SEN; aviso visible “No es alerta oficial”.
- Caché local del último snapshot válido + snapshot de respaldo embebido; pull-to-refresh y refresco al abrir.
- Snapshot publicado en GitHub Pages cada hora mediante workflow fail-closed con verificación y rollback.
- Paleta 16 bits con contraste verificado (texto ≥ 4.5:1, estado no textual ≥ 3:1), fuentes OFL Silkscreen y Pixelify Sans, escena pixel original con Capi.

## Calidad y verificación

- Pipeline Python: 63 tests (fixtures reales de SIAGUAPY, DMH, SEN, Open-Meteo y RSS; compuerta fail-closed; corpus de 61 titulares reales; enlaces de documentación).
- App Android: 58 tests unitarios/Robolectric (parser, repositorio, ViewModel, formatters, contraste, escena, UI, URLs seguras, red con MockWebServer).
- `lintDebug` y `assembleDebug` sin errores; CI en GitHub Actions.
- Release firmado con keystore local fuera del repositorio; `apksigner verify` OK; `versionCode 1`, `versionName 1.0.0`.
- Auditoría de dependencias: `pip-audit` sin vulnerabilidades conocidas; sin BeautifulSoup/soupsieve (HTML con parser de stdlib).

## Instalación

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256 publicado en las notas.
2. En Android: permitir instalar apps desconocidas para el navegador/gestor de archivos usado.
3. Abrir el APK e instalar. Si había un build debug previo, desinstalarlo antes (firma distinta).
4. Abrir **Modo Alerta**. No requiere cuenta ni ubicación GPS; solo permiso de Internet.

## Limitaciones conocidas

- No envía notificaciones ni alertas automáticas en la v1.
- No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911.
- El pronóstico es modelado (Open-Meteo), no una observación; no usarlo para decisiones de seguridad.
- La validación con 3–5 amigos es informal y no bloqueante; resultados en `docs/07_validacion_v1.md`.
- Sin Play Store; distribución privada por APK.

## SHA-256

El hash SHA-256 del APK publicado se incluye en el cuerpo del GitHub Release y se calcula con:

```powershell
Get-FileHash -Algorithm SHA256 app\build\outputs\apk\release\app-release.apk
```
