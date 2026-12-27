# Modo Alerta — tablero Android de río y clima (16 bits)

**Nombre:** Modo Alerta  
**Tagline:** *No es una alarma. Es tu modo de estar atento.*  
**Fecha de actualización:** 27/12/2026  
**Estado:** documentación, spec y plan corregidos tras la auditoría; **sin código todavía**, a la espera de aprobación para iniciar M1.  
**Usuario inicial:** autor + 3–5 amigos cercanos (validación privada, sin contacto con desconocidos).  
**Presupuesto:** cero. **Distribución inicial:** APK directo, sin Play Store.  
**GitHub:** https://github.com/miravosqueinteresante · **repo previsto:** `modo-alerta` (https://github.com/miravosqueinteresante/modo-alerta)  
**Snapshot (previsto):** https://miravosqueinteresante.github.io/modo-alerta/snapshot.json

---

## Qué es

Una app Android nativa, liviana y con estética **16 bits**, que muestra de un vistazo, para seis ubicaciones de Paraguay:

- altura del río y estado oficial de 4 niveles (SIAGUAPY) donde existe; en las demás, “Sin dato” sin inferir,
- tendencia diaria del río con su propia fuente y fecha (DMH; respaldo SEN),
- clima actual y pronóstico de lluvia de las próximas horas (Open-Meteo; la app calcula las ventanas desde la serie horaria),
- titulares recientes de la crisis (RSS extractivo de medios locales, sin IA ni resumen generado),
- fuente y hora de cada dato,
- enlace a los avisos oficiales de DMH/SEN,
- últimos datos disponibles aunque no haya conexión (caché + respaldo embebido).

No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911. La v1 no envía notificaciones.

---

## Documentación

| Archivo | Para qué sirve |
|---|---|
| [`docs/00_contexto_y_decision.md`](docs/00_contexto_y_decision.md) | Por qué existe la app, decisiones de producto y criterios de validación |
| [`docs/01_fuentes_datos.md`](docs/01_fuentes_datos.md) | Matriz verificada de fuentes por ubicación, precedencia, formatos y licencias |
| [`docs/02_arquitectura_tecnica.md`](docs/02_arquitectura_tecnica.md) | Arquitectura Android, contrato del snapshot, pipeline fail-closed, publicación y seguridad |
| [`docs/03_identidad_visual_16bit.md`](docs/03_identidad_visual_16bit.md) | Identidad pixel art, paleta con contraste verificado, tipografía y componentes |
| [`docs/04_auditoria_proyecto.md`](docs/04_auditoria_proyecto.md) | Auditoría contra skills, hallazgos y registro de correcciones (M0) |
| [`docs/05_flujo_trabajo_github.md`](docs/05_flujo_trabajo_github.md) | Flujo profesional: ramas, issues, hitos, CI, Pages, releases y rollback |
| [`docs/06_release_y_distribucion.md`](docs/06_release_y_distribucion.md) | Firma release, instalación con amigos, actualización, checksum y rollback |
| [`docs/07_validacion_v1.md`](docs/07_validacion_v1.md) | Instrumento de validación privada: 3 preguntas y criterios go/no-go |
| [`docs/decisions/`](docs/decisions/README.md) | ADRs cortos de las decisiones arquitectónicas |
| [`docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md`](docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md) | Spec completo de la v1 (contrato vinculante) |
| [`docs/superpowers/plans/2026-12-27-modo-alerta-v1.md`](docs/superpowers/plans/2026-12-27-modo-alerta-v1.md) | Plan de implementación por hitos verticales |

---

## Estructura del proyecto

```text
Super Niño Paraguay/
├── README.md
├── .gitignore
├── docs/
│   ├── 00_contexto_y_decision.md
│   ├── 01_fuentes_datos.md
│   ├── 02_arquitectura_tecnica.md
│   ├── 03_identidad_visual_16bit.md
│   ├── 04_auditoria_proyecto.md
│   ├── 05_flujo_trabajo_github.md
│   ├── 06_release_y_distribucion.md
│   ├── 07_validacion_v1.md
│   ├── decisions/                  # ADRs
│   └── superpowers/
│       ├── specs/2026-12-27-modo-alerta-v1-design.md
│       └── plans/2026-12-27-modo-alerta-v1.md
├── app/                            # se crea en M1 (Kotlin + Jetpack Compose)
├── scripts/                        # se crea en M2 (pipeline Python → snapshot.json)
└── .github/workflows/              # se crea en M2/M4 (CI, snapshot, rollback)
```

---

## Restricciones vigentes

- Presupuesto cero; sin servidores pagos ni APIs pagas.
- El desarrollo se hace solo desde escritorio, sin entrevistas ni contacto con desconocidos. La validación final es con 3–5 amigos cercanos por WhatsApp y no bloquea el tag técnico `v1.0.0`.
- Android, en español; sin guaraní en v1.
- Sin cuentas, sin login, sin anuncios, sin analytics, sin notificaciones en v1.
- Datos oficiales/abiertos con atribución y fecha; nunca inventar datos.
- No emitir alertas oficiales ni pronósticos propios.

---

## Próximo paso

Revisar el spec y el plan actualizados (M0). Con la aprobación del autor se crea el repositorio público `modo-alerta`, se cargan los issues/hitos y comienza **M1.1** (bootstrap Android con versiones fijadas).
