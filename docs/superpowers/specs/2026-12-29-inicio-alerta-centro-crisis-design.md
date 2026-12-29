# Inicio: Alerta y Centro de Crisis — diseño

**Fecha:** 29/12/2026 · **Estado:** pedido explícito del usuario

## Intención

La sección **ALERTAS** del Centro de Crisis debe tener presencia en el inicio, no solo dentro del hub. El botón actual `CENTRO DE CRISIS` se renombra a **`ALERTA Y CENTRO DE CRISIS`**.

## Decisión

- Reutilizar el botón/fila rápida del inicio (sin agregar un panel extra al grid) y ampliarlo con un resumen compacto de `crisis.official_alerts`:
  - **Aviso DMH vigente:** etiqueta `AVISO DMH VIGENTE · dd/MM/yyyy` con punto amarillo y el fenómeno (p. ej. `Lluvias con tormentas`).
  - **Sin aviso DMH vigente:** texto explícito con fecha/hora de consulta (`Sin aviso DMH vigente · consultado dd/MM HH:mm`).
  - **Sin datos de alertas:** `Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.`
- Título visible: `ALERTA Y CENTRO DE CRISIS`; subtítulo: `Alertas · albergues · guía · rutas`.
- El botón sigue abriendo el Centro de Crisis en la pestaña inicial actual (`ALBERGUES`); no se cambia el hub ni el contrato del snapshot.
- Paridad Android + web/PWA, accesibilidad (`aria-describedby`/texto visible, descripción `Abrir alerta y centro de crisis`) y estado vacío honesto sin inventar alertas.

## Fuera de alcance

- No cambiar el orden ni el contenido de las pestañas del hub.
- No agregar notificaciones ni nuevos datos al snapshot.
- No crear Release ni cambiar versión Android en este cambio.
