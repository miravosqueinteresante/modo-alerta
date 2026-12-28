# Modo Alerta v1.2.1 — Gráfica de evolución 24 h y referencias históricas

**Fecha:** 27/12/2026  
**Tag:** `v1.2.1`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 4 · **versionName:** 1.2.1  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Correcciones respecto a v1.2.0

- **Se eliminó el riel “RANGO HISTÓRICO”:** era una línea recta de mínimo a máximo que parecía una serie de datos pero solo indicaba una posición; no aportaba lectura real.
- **La línea ya no está invertida en el tiempo:** antes los hitos se ordenaban por altura y en Concepción quedaba `HOY 9,62 (27/12)` → `AYER* 9,69 (26/12)` → `MÁX 9,70 (25/12)`, con las fechas al revés. Ahora la gráfica es **evolución 24 h cronológica `AYER → HOY`** (hoy siempre a la derecha) y la pendiente coincide con la tendencia (`↓ -7 cm / 24 H` en Concepción: baja de 9,69 a 9,62; `↑ +8 cm` en Asunción: sube de 9,09 a 9,17).
- **Mínimo y máximo histórico como referencias, no como puntos de la línea:** se muestran en la sección `REFERENCIAS HISTÓRICAS` con dos tarjetas (`MÍN HISTÓRICO` y `MÁX HISTÓRICO`, valor y fecha completa). Si HOY iguala el máximo, la tarjeta dice `HOY = MÁX HISTÓRICO` con borde naranja; si lo supera, `HOY = NUEVO MÁX`.
- **Leyenda y nota más claras:** debajo del lienzo, `AYER* · 26/12/26` a la izquierda y `HOY · 27/12/26` a la derecha; nota `* AYER derivado de la variación de 24 h (DMH).` cuando corresponde. Se quitó el resumen inferior que duplicaba datos.
- **Escala enfocada en los valores recientes:** `span >= 0,40 m` con margen 15 %, ticks en metros y eje con ancho reservado al tick más largo.
- **Clima:** las etiquetas pasan a `PROB. LLUVIA 3H` / `PROB. LLUVIA 24H` para evitar que la “H” quede sola en otra línea a 100 %.
- **Accesibilidad:** `contentDescription` ahora describe la evolución cronológica y las referencias (`Evolución de Concepción: AYER* 9,69 m (26/12/26), derivado de variación 24 h; HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); MÍN histórico 0,34 m (07/01/68)`). Leyenda y tarjetas son texto Compose real; a 200 % se apilan en columna.
- **Sin cambios en el snapshot ni en el pipeline:** los datos de río, clima y titulares de v1.2.0 se mantienen (incluidos `RÍO PARANÁ` y `SIN ESTADO OFICIAL` para Encarnación y Ciudad del Este).

## Calidad y verificación

- Pipeline Python: **79 tests** verdes.
- App Android: **89 tests** unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- Release firmado con el mismo keystore local fuera del repositorio; `versionCode 4`.
- Verificación en dispositivo Android 16: actualización desde `v1.2.0` conservando la ubicación; Concepción con línea descendente ayer→hoy y tarjetas de referencias; Asunción con `HOY = MÁX HISTÓRICO`; fuente al 200 %; sin crashes.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256 publicado.
2. Si ya tenés v1.2.0 instalada, el APK se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
DC2265BFA356B280A2921F7E8D8391304916837D24C74DA46C81C89EBBD60DA9  app-release.apk
```

Tamaño: 11 405 017 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
