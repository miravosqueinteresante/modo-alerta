# ADR-012 — UX del Centro de Crisis: pestañas, acciones primero y texto progresivo (v1.3.1)

**Fecha:** 28/12/2026 · **Estado:** Aceptado · **Implementado en:** v1.3.1

## Contexto
La v1.3.0 dejó el Centro de Crisis funcional y completo, pero en una sola columna larga: pronóstico, teléfonos, alertas, 173 refugios con tarjetas extensas, rutas, guía, lluvia y contexto nacional apilados con párrafos y avisos repetidos. En el dispositivo, llegar a “Qué hacer”, a un refugio concreto o a los teléfonos exigía varios desplazamientos; a 200 % el encabezado fijo con el pronóstico dejaba poco área útil; y los umbrales en tres columnas con texto largo se partían en muchas líneas. No se cambiaron datos, fuentes ni reglas fail-closed: el problema era de jerarquía, densidad y navegación.

## Decisión
1. **Acceso directo en inicio:** el panel `CRISIS//AYUDA` con descripción + botón se reemplaza por una fila compacta `CENTRO DE CRISIS · Albergues · guía · rutas · ABRIR` debajo de las ubicaciones, visible temprano sin empujar el nivel del río fuera de la primera pantalla. La franja fija 911/132/141 se mantiene.
2. **Hub con pestañas:** `ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS`. En fuente normal se muestran en `FlowRow` (dos filas, todas visibles, sin pestañas ocultas); con `fontScale > 1,4` pasan a scroll horizontal para no comerse la pantalla. La pestaña `ALERTAS` lleva un punto amarillo y `contentDescription` “aviso vigente” cuando hay aviso DMH activo.
3. **Pronóstico dentro del contenido desplazable:** el resumen DMH (`DMH · rango`, pico/incertidumbre/emisión, `VER`) queda al inicio de cada pestaña y se desplaza con el contenido; solo el título, `VOLVER` y las pestañas quedan fijos. Al cambiar de pestaña el scroll vuelve arriba. Esto libera área útil a 200 % y en pantallas chicas.
4. **Albergues eficientes:** cabecera con conteo (`173`), corte/verificación en una línea y un único aviso “Sin dato oficial de ocupación. Confirmá con el COE antes de ir.”. Búsqueda con `BasicTextField` que ignora mayúsculas y acentos (`canadon` encuentra `Cañadon Chaqueño`), botón `X` para limpiar y contador de resultados. Se muestran 6 filas (5 a >140 %) con nombre, zona, `Cap./Fam.` y `MAPA`; “Ver todos (N)” expande. El bloque de búsqueda/resultados se auto-desplaza con `BringIntoViewRequester` al enfocar o escribir, y el `Scaffold` (`safeDrawing`) ya gestiona el IME: no se aplica `imePadding()` para evitar doble descuento.
5. **Guía plegable:** `DURANTE` es la etapa por defecto (es la situación de emergencia); cada tema muestra título + primera oración y `VER MÁS`; al tocar se expande el texto completo y se cierra el anterior (un tema abierto por etapa). La atribución y el disclaimer quedan al pie.
6. **Rutas, alertas, lluvia y teléfonos compactos:** filas de enlace con `ABRIR` y nota de frescura/limitación visible (hasta 3 líneas); aviso DMH o estado “Sin aviso DMH vigente” en una tarjeta breve; dos cuencas con tres métricas cada una; teléfonos con número + `LLAMAR`/`WHATSAPP` + `Fuente` en la misma fila (apilado a >140 %), primero “Tu ciudad”, luego institucionales y otros municipios plegables.
7. **Umbrales en inicio:** tres fichas (`ALERTA`, `CRÍTICO`, `DESASTRE`) con valor y relación corta (`4,73 m sobre`, `faltan 0,13 m`), y una línea `BANDA ACTUAL: DESASTRE`; a >130 % se apilan a ancho completo.
8. **Clima:** los dos acumulados de lluvia (3 h y 24 h) pasan a una fila de dos columnas, sin quitar métricas.

## Consecuencias
- Menos scroll y texto repetido; las acciones principales (buscar refugio, ver qué hacer, llamar) están a uno o dos toques.
- La búsqueda de refugios funciona con teclado abierto y sin acentos; el listado sigue fallando cerrado al vencer.
- No se modificó el snapshot, el pipeline ni los datos: los cambios son de UI y tests; la app sigue siendo compatible con snapshots con o sin `crisis`.
- Costo: más estado de UI (pestaña, búsqueda, acordeón) cubierto por tests Robolectric; el mantenimiento de copy debe cuidar no volver a introducir párrafos duplicados.
