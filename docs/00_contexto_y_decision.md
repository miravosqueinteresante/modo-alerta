# Contexto y decisiones — Modo Alerta

**Fecha:** 27/12/2026  
**Estado:** decisiones de producto v1 cerradas; documentación corregida tras auditoría (M0). Sin código todavía.

---

## 1. Contexto

Paraguay está atravesando la emergencia hidrológica por El Niño 2026-27: río Paraguay en niveles de desastre, lluvias intensas, anegamientos y riesgo de sequía/calor si en la segunda mitad de 2027 se instala La Niña.

Las apps disponibles en Paraguay cubren solo una parte:

- **SATSEN** (oficial): avisos y alertas por departamento/geolocalización, boletines y pronóstico.
- **Kapi Alerta** (independiente): avisos de tormentas, radar/satélite y pronóstico; es web/PWA.
- **Clima Paraguay** y similares: clima genérico, con anuncios y sin foco local en ríos.
- **Windy / RainViewer / Granizo**: radar y tormentas.

No hay una app local, simple y con identidad propia que junte en una pantalla **altura del río + estado oficial + tendencia + clima + lluvia + titulares de la crisis + fuentes**, pensada para consulta rápida desde el teléfono.

---

## 2. Decisión

**La app es para el autor y 3–5 amigos cercanos, como MVP privado de validación.** No es un lanzamiento público ni un producto comercial en esta etapa.

**Nombre:** **Modo Alerta** — *“No es una alarma. Es tu modo de estar atento.”*  
**Repositorio:** `modo-alerta` · **Paquete Android:** `com.modoalerta.app` · **Snapshot:** `https://miravosqueinteresante.github.io/modo-alerta/snapshot.json`

**Usuario principal:** una persona que vive en una zona ribereña o sigue la crecida del río (Asunción, Concepción, Villeta, Pilar, Encarnación, Ciudad del Este) y quiere responder rápido:

1. ¿Cuál es el nivel del río y en qué estado oficial está?
2. ¿El río sube o baja? ¿Con qué fuente y fecha?
3. ¿Cómo está el clima y va a llover?
4. ¿De dónde salió el dato y cuándo se actualizó?

**Alcance aprobado:** Opción 1 “consulta rápida”.  
**Notificaciones automáticas:** fuera de la v1; se evaluarán en la v2.  
**Noticias:** “Titulares de la crisis”, RSS extractivo sin IA (títulos, extracto corto y link).

---

## 3. Restricciones obligatorias

- Presupuesto cero; sin Play Store por ahora; sin backend pago.
- Distribución privada por APK (WhatsApp/Drive/GitHub Releases).
- El desarrollo se hace solo desde escritorio, sin entrevistas ni contacto con desconocidos. La validación final es con 3–5 amigos cercanos por WhatsApp y **no bloquea** el tag técnico `v1.0.0`.
- Android nativo, en español; sin guaraní en v1.
- Sin cuentas, sin login, sin anuncios, sin analytics, sin notificaciones.
- Datos de fuentes oficiales/abiertas, con fuente y hora visibles por bloque.
- No inventar datos ni avisos; si falta un dato, mostrar “Sin dato”. No inferir estado oficial donde la fuente no lo publica.
- No emitir alertas oficiales; la app enlaza a DMH/SEN.

---

## 4. Qué entra en la v1

- **6 ubicaciones:** Asunción, Concepción, Villeta, Pilar, Encarnación y Ciudad del Este.
  - Las 4 primeras tienen **nivel + estado oficial de 4 niveles** desde SIAGUAPY.
  - Encarnación y Ciudad del Este tienen **nivel, tendencia e hitos históricos** desde DMH (tabla Río Paraná; respaldo SEN), verificados y consistentes en ambas fuentes; **no** tienen clasificación oficial de alerta de 4 niveles (SIAGUAPY no las cubre): el chip dice `SIN CLASIFICACIÓN DE ALERTA`, la nota aclara “Nivel y tendencia oficiales: DMH/SEN. SIAGUAPY no publica clasificación de alerta para el Río Paraná.” y no se infiere. Se rotula `Río Paraná` y se indica el rezago si el dato es del día anterior.
- **Identidad visual cyberpunk NERV-9** (reemplaza la estética 16 bits desde v1.1.0): HUD táctico legible, paneles biselados, Rajdhani + IBM Plex, gráfica de hitos de altura del río (ver `docs/03_identidad_visual_cyberpunk.md` y ADR-008).
- **Selector simple de ubicación** (tabs/nodos HUD).
- **Pantalla principal** con:
  - panel héroe `SYS//RÍO` con **gráfica de evolución 24 h** (línea cronológica `AYER → HOY`, hoy a la derecha, escala auto-escalada y estado actual destacado) y **referencias históricas** en tarjetas (`MÍN HISTÓRICO` / `MÁX HISTÓRICO` con valor y fecha, o `HOY = MÁX HISTÓRICO` cuando corresponde); desde v1.2.1 reemplaza al riel “rango histórico”,
  - panel de río: nivel, estado (si existe), tendencia con fuente/fecha propias, hora/fuente y aviso de rezago,
  - panel de clima orientado a lluvia (v1.2.0): temperatura, condición WMO detallada, estado “lloviendo ahora”, humedad, nubosidad, probabilidad de lluvia 3 h/24 h (pico horario), lluvia acumulada 3 h/24 h, máx/mín, sensación térmica y viento, con aviso si el pronóstico venció,
  - panel “Titulares de la crisis”: hasta 3 titulares con fuente, hora y link; botón “Abrir feed” si hay más de 3,
  - estado de datos: chip de header (`LIVE` / `DESACTUALIZADO` / `CACHÉ` / `RESPALDO` / `SYNC…`) y banda de frescura (actualizado / datos guardados / datos desactualizados / datos de respaldo / sin dato),
  - pie con fuentes y enlace a DMH/SEN, y aviso “No es alerta oficial”.
- **Vista “Titulares de la crisis”:** lista simple de 0–8 noticias; estado vacío `SIN TITULARES`.
- **Navegación:** un solo Activity; `HomeScreen` ↔ vista de titulares mediante estado booleano `showNews` + `BackHandler`; diálogo “Fuentes” superpuesto. Sin Navigation Compose.
- **Caché local** del último snapshot válido y **snapshot de respaldo** incluido en la app.
- **Actualización al abrir** y **pull-to-refresh obligatorio** (además de botón de refresco accesible).
- **Snapshot publicado** en GitHub Pages cada 15 min (cron escalonado; GitHub puede retrasar/omitir, ver `docs/05` §3.2) mediante workflow con compuerta fail-closed.

## 5. Qué queda fuera de la v1

- Notificaciones push o alertas configurables.
- Mapas, radar, satélite.
- Historial largo (la gráfica de hitos usa solo mínimo/máximo histórico, ayer y actual).
- Cuentas, favoritos avanzados, widgets.
- Pronóstico propio o modelos hidrológicos.
- iOS, web, Play Store.
- Guaraní.
- Resumen de noticias generado con IA (v1 usa solo titulares y extractos de RSS).
- Scraping de avisos no estructurados de DMH/SEN.
- Observación local EMAS (documentada, no implementada en v1).

---

## 6. Criterios de validación con amigos

La validación es **no bloqueante** para el tag técnico `v1.0.0`; sirve para decidir mejoras de v1.1. Instrumento completo en [`07_validacion_v1.md`](07_validacion_v1.md).

- **Participantes:** 3–5 amigos cercanos, invitados por WhatsApp. Sin desconocidos, sin entrevistas, sin analytics.
- **Instalación:** se comparte el APK release firmado + checksum + pasos de instalación.
- **3 preguntas cerradas** (respuestas manuales en tabla):
  1. En una escala de 1 a 5, ¿qué tan claro te resultó el estado del río (nivel, tendencia y estado oficial)? (1 = nada claro, 5 = muy claro)
  2. Viendo la fuente y la hora de cada dato, ¿confiarías en la información? (Sí / No / No estoy seguro)
  3. ¿La abrirías durante una crecida o temporada de lluvias? (Sí / No / Tal vez)
- **Éxito de validación (objetivo, no bloqueante):**
  - al menos 3 de 5 instalan el APK sin ayuda;
  - al menos 2 responden 4–5 en la pregunta 1;
  - al menos 2 responden “Sí” en la pregunta 2;
  - al menos 2 responden “Sí” en la pregunta 3;
  - al menos 2 responden las 3 preguntas.
- **Si no se alcanza:** se registra el resultado en `docs/07_validacion_v1.md` y se define una lista corta de mejoras para v1.1; no se borra ni oculta el resultado.

---

## 7. Relación con etapas anteriores

Los enfoques anteriores (agro, pasto, Radar de Condiciones, Nyando, servicios financieros y seguros) quedan descartados y fuera de este proyecto. La documentación de finanzas se archivó/eliminó para no confundir el foco.
