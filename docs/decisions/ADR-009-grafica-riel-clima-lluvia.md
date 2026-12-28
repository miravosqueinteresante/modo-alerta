# ADR-009 — Gráfica riel+detalle, clima orientado a lluvia y procedencia explícita del río

**Fecha:** 27/12/2026 · **Estado:** Aceptado · **Nota:** la parte de gráfica (riel+detalle) fue reemplazada por [ADR-010](ADR-010-evolucion-24h-y-referencias-historicas.md) en v1.2.1; el clima orientado a lluvia y la procedencia del río siguen vigentes.

## Contexto
- En la gráfica de hitos de v1.1.0, una escala lineal única desde el mínimo histórico hasta el máximo comprime los hitos recientes cuando el rango histórico es amplio. En Concepción (`MÍN 0,34` de 1968; `HOY 9,62`; `AYER* 9,69`; `MÁX 9,70`) los tres puntos recientes quedan a <1 % de la altura y las etiquetas se superponen.
- El panel de clima solo mostraba temperatura, condición amplia (4 categorías) y lluvia acumulada 3 h/24 h; el autor pidió orientarlo a lluvia (probabilidad, humedad, nubosidad, estado despejado/nublado/lloviendo).
- Los datos de Encarnación y Ciudad del Este fueron verificados contra DMH (tabla Río Paraná) y SEN: ambos coinciden (`10,28 m / +2 cm` y `31,53 m / -118 cm`, corte 26-12-2026). Son datos verdaderos; el problema era de presentación (río rotulado como Paraguay, chip `SIN DATO` ambiguo y rezago de 1 día no indicado).

## Decisión
1. **Mantener Encarnación y Ciudad del Este** con `river_name` en el snapshot (`Río Paraguay` / `Río Paraná`), chip `SIN ESTADO OFICIAL` (renombrado a **`SIN CLASIFICACIÓN DE ALERTA`** en v1.2.2 junto con la nota “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.”) cuando no hay cobertura SIAGUAPY y sufijo `N DÍA(S) DE REZAGO` cuando la observación es anterior a la fecha del snapshot.
2. **Gráfica riel + detalle:** si el detalle excluye hitos (regla: `ayer`/`actual` siempre; históricos si `|valor - actual| <= max(0,5 m, 25 % del rango)`), se muestra un riel “RANGO HISTÓRICO” con la posición real del nivel actual y una gráfica de detalle auto-escalada (`span >= 0,40 m`, margen 15 %). Etiquetas con detección de colisión y placas de fondo; a `fontScale > 1,3` las fechas pasan al resumen multilínea y el riel apila sus etiquetas.
3. **Clima ampliado en snapshot y app:** campos opcionales `apparent_temperature_c`, `relative_humidity_pct`, `cloud_cover_pct`, `precipitation_mm`, `weather_code`, `wind_speed_kmh` y `hourly[].precipitation_probability_pct`. Probabilidad 3 h/24 h = pico horario de la ventana. UI con condición WMO detallada, estado “Lloviendo ahora / Sin precipitación ahora”, humedad, nubosidad, probabilidades con barra, mm, sensación, viento y máx/mín; a `fontScale > 1,3` las métricas se apilan en una columna.

## Alternativas
- **Romper el eje Y en la gráfica:** muestra diferencias, pero distorsiona la pendiente y es fácil de malinterpretar en un tablero de inundaciones; descartado.
- **Escala logarítmica:** no aplica con niveles negativos y cruces por cero; descartado.
- **Eliminar Encarnación y Ciudad del Este:** se evaluó, pero ambas tienen nivel y tendencia oficiales coincidentes en DMH y SEN; eliminarlas ocultaría datos verdaderos. Se corrigen rótulos y contexto; descartado.
- **Mostrar solo lluvia acumulada:** insuficiente para “¿va a llover?”; se conservan mm y se agregan probabilidad, humedad, nubosidad y estado actual.

## Consecuencias
- Los snapshots anteriores siguen siendo válidos (campos nuevos opcionales; compuerta y parser toleran su ausencia y muestran “Sin dato”).
- `schema_version` permanece en 1; el cambio es aditivo y compatible.
- Nuevos tests de pipeline, parser, formatters, modelo de gráfica, gráfica Compose y pantalla.
- Release `v1.2.0` (`versionCode 3`).
