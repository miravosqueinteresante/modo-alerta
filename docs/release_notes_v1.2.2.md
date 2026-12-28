# Modo Alerta v1.2.2 — Aclaración de la clasificación de alerta para el Río Paraná

**Fecha:** 27/12/2026  
**Tag:** `v1.2.2`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 5 · **versionName:** 1.2.2  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

- **Etiqueta más clara para Encarnación y Ciudad del Este:** el chip pasa de `SIN ESTADO OFICIAL` a **`SIN CLASIFICACIÓN DE ALERTA`**, para no sugerir que no hay datos oficiales.
- **Nota explícita en la tarjeta de río:** ahora dice “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”.
- **Sin cambios en datos ni pipeline:** nivel, tendencia, rezago, hitos históricos, gráfica de evolución 24 h, clima, titulares y compuerta se mantienen igual que en v1.2.1.

## Por qué

- DMH y SEN publican nivel, variación diaria y mín/máx histórico para Encarnación y Ciudad del Este (Río Paraná), y ambas fuentes coinciden.
- SIAGUAPY publica la clasificación de alerta de 4 niveles (`Normal`, `Alerta`, `Crítico`, `Desastre`) solo para estaciones del Río Paraguay; no incluye esas dos estaciones ni el Río Paraná.
- `SIN ESTADO OFICIAL` era ambiguo; `SIN CLASIFICACIÓN DE ALERTA` describe exactamente lo que falta sin negar los datos oficiales de DMH/SEN.

## Calidad y verificación

- Pipeline Python: **79 tests** verdes.
- App Android: **89 tests** unitarios/Robolectric verdes (incluye nuevas expectativas de chip, contenido y nota para Encarnación y Ciudad del Este); `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- Release firmado con el mismo keystore local; `versionCode 5`.
- Verificación manual en dispositivo Android 16: chip `SIN CLASIFICACIÓN DE ALERTA`, `contentDescription` y notas de DMH/SEN + SIAGUAPY verificados en Encarnación; el cambio no altera lógica de datos.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256 publicado.
2. Si ya tenés v1.2.1 instalada, el APK se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
AB876229F1B6C773577B37910FC0B1D9EF611B3ED5FF8D7CD76499522DACF863  app-release.apk
```

Tamaño: 11 405 013 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
