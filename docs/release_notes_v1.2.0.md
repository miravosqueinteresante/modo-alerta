# Modo Alerta v1.2.0 — Datos verificados, gráfica legible y clima orientado a lluvia

> **Nota histórica:** la gráfica riel+detalle descrita aquí fue reemplazada en `v1.2.1` por la gráfica de evolución 24 h cronológica y las tarjetas de referencias históricas (ADR-010, `docs/release_notes_v1.2.1.md`). El resto (datos verificados, `RÍO PARANÁ`, `SIN ESTADO OFICIAL`, rezago y clima orientado a lluvia) sigue vigente.

**Fecha:** 27/12/2026  
**Tag:** `v1.2.0`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 3 · **versionName:** 1.2.0  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

- **Datos verificados y procedencia explícita del río**
  - Encarnación y Ciudad del Este se mantienen: DMH (tabla Río Paraná) y SEN publican los mismos valores oficiales (corte 26-12-2026). Ahora la app las rotula correctamente como **Río Paraná** (antes decía Río Paraguay).
  - Donde SIAGUAPY no publica estado oficial de 4 niveles, el chip dice **`SIN ESTADO OFICIAL`** en lugar de `SIN DATO`, con la nota explicativa correspondiente.
  - Si el nivel o la tendencia son de un día anterior, se muestra **`1 DÍA DE REZAGO`** (o `N DÍAS DE REZAGO`) junto a la fuente y fecha.
- **Gráfica de hitos legible en todos los casos**
  - Nuevo **riel “RANGO HISTÓRICO”** (mínimo a máximo histórico con la posición real del nivel actual) cuando el rango histórico es mucho más amplio que los valores recientes.
  - La **gráfica de detalle** se auto-escala (`span >= 0,40 m`) para que la variación diaria y la proximidad al máximo se lean con claridad; etiquetas con detección de colisión y fondo para no perderse sobre la línea.
  - Resuelve el caso Concepción (`MÍN 0,34` de 1968; `HOY 9,62`; `AYER* 9,69`; `MÁX 9,70`), que antes amontonaba tres puntos y fechas.
- **Clima orientado a lluvia** (panel `CLIMA//OPEN-METEO`)
  - Condición detallada del cielo: `Despejado`, `Mayormente despejado`, `Parcialmente nublado`, `Cubierto`, `Niebla`, `Llovizna`, `Lluvia débil`, `Lluvia`, `Lluvia fuerte`, `Chaparrones`, `Tormenta`, `Tormenta con granizo`, etc.
  - Estado actual: `Lloviendo ahora · 0,4 mm` o `Sin precipitación ahora`.
  - Métricas con barra: **humedad**, **nubosidad**, **probabilidad de lluvia 3 h** y **24 h** (pico horario de la ventana).
  - Se mantiene la lluvia acumulada 3 h/24 h (mm) y se agregan **sensación térmica** y **viento**.
  - Campos nuevos opcionales en el snapshot (`weather_code`, `relative_humidity_pct`, `cloud_cover_pct`, `precipitation_mm`, `apparent_temperature_c`, `wind_speed_kmh`, `hourly[].precipitation_probability_pct`); snapshots viejos siguen funcionando y muestran `Sin dato` donde falte.
- **Accesibilidad y 200 %**
  - Tarjeta de río, riel, gráfica y panel de clima se adaptan a fuente 200 % sin cortes ni solapamientos (métricas apiladas, etiquetas legibles, fechas en el resumen).
- **Documentación y repositorio**
  - ADR-009, spec/plan v1.2, docs 00/01/02/03/06/07, README con capturas reales y sección de licencia/atribución.
- **Se mantiene todo lo anterior:** 6 ubicaciones, río, clima, titulares RSS 0–8 sin IA, “Abrir feed”, fuentes/avisos, enlaces seguros, caché, respaldo offline, refresco, compuerta fail-closed y publicación en GitHub Pages.

## Calidad y verificación

- Pipeline Python: **79 tests** verdes (incluye nuevos campos de clima, `river_name`, compuerta y compatibilidad con snapshots viejos).
- App Android: **90 tests** unitarios/Robolectric verdes (contraste, gráfica riel+detalle, modelo de foco, parser, formatters, pantalla).
- `lintDebug`, `assembleDebug` y `assembleRelease` OK; CI en GitHub Actions.
- Release firmado con el mismo keystore local fuera del repositorio; `versionCode 3`.
- Verificación en dispositivo Android 16: online y offline, Concepción, Encarnación y Ciudad del Este, clima, fuente 200 %; detalle en `docs/07_validacion_v1.md`.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256 publicado.
2. Si ya tenés v1.1.0 instalada, el APK se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## Limitaciones conocidas

- La probabilidad de lluvia es el pico horario de la ventana (3 h / 24 h) según Open-Meteo; el clima es modelado, no una observación.
- Encarnación y Ciudad del Este usan la tabla Río Paraná de DMH, que puede actualizarse con un día de rezago; la app lo indica explícitamente. Las alturas no son comparables entre estaciones por diferencias de datum.
- No envía notificaciones ni alertas automáticas. No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911.
- La validación con 3–5 amigos es informal y no bloqueante.

## SHA-256

```text
61256096F344F3C846489BEBA8304B90EE87FDE06C10D0070B6B7A2495CB9023  app-release.apk
```

Tamaño: 11 405 013 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que v1.0.0 y v1.1.0).
