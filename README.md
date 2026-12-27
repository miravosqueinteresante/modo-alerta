# Modo Alerta — tablero Android de río y clima (16 bits)

**Nombre:** Modo Alerta  
**Tagline:** *No es una alarma. Es tu modo de estar atento.*  
**Versión:** `v1.0.0` (27/12/2026)  
**Estado:** release técnico publicado; validación con 3–5 amigos en curso (no bloqueante).  
**Usuario inicial:** autor + 3–5 amigos cercanos (validación privada, sin contacto con desconocidos).  
**Presupuesto:** cero. **Distribución:** APK directo, sin Play Store.  
**GitHub:** https://github.com/miravosqueinteresante/modo-alerta  
**Release:** https://github.com/miravosqueinteresante/modo-alerta/releases/tag/v1.0.0  
**Snapshot en vivo:** https://miravosqueinteresante.github.io/modo-alerta/snapshot.json  
**CI:** GitHub Actions (`ci`, `snapshot`, `rollback`).

---

## Qué es

Una app Android nativa, liviana y con estética **16 bits**, que muestra de un vistazo, para seis ubicaciones de Paraguay:

- altura del río y estado oficial de 4 niveles (SIAGUAPY) donde existe; en las demás, “Sin dato” sin inferir,
- tendencia diaria del río con su propia fuente y fecha (DMH; respaldo SEN),
- clima actual y pronóstico de lluvia de las próximas horas (Open-Meteo; la app calcula las ventanas desde la serie horaria),
- titulares recientes de la crisis (RSS extractivo de ABC Color, La Nación, NPY y La Tribuna; sin IA ni resumen generado),
- fuente y hora de cada dato por bloque,
- enlace a los avisos oficiales de DMH/SEN,
- últimos datos disponibles sin conexión (caché + respaldo embebido).

No es una alerta oficial ni reemplaza a DMH, SEN, SIAGUAPY ni al 911. La v1 no envía notificaciones.

---

## Comandos útiles

```powershell
# Android
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease          # requiere keystore.properties local (ignorado por Git)
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Pipeline Python
python -m venv scripts\.venv
scripts\.venv\Scripts\python.exe -m pip install -r scripts\requirements.txt
scripts\.venv\Scripts\python.exe -m pytest scripts\tests -q
scripts\.venv\Scripts\python.exe scripts\build_snapshot.py --out build\snapshot.json
scripts\.venv\Scripts\python.exe scripts\check_docs_links.py
```

Instalación, firma, checksum, actualización y rollback: [`docs/06_release_y_distribucion.md`](docs/06_release_y_distribucion.md).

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
| [`docs/07_validacion_v1.md`](docs/07_validacion_v1.md) | Instrumento de validación privada: 3 preguntas, checklist y go/no-go |
| [`docs/release_notes_v1.0.0.md`](docs/release_notes_v1.0.0.md) | Notas del release v1.0.0 |
| [`docs/decisions/`](docs/decisions/README.md) | ADRs cortos de las decisiones arquitectónicas |
| [`docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md`](docs/superpowers/specs/2026-12-27-modo-alerta-v1-design.md) | Spec completo de la v1 |
| [`docs/superpowers/plans/2026-12-27-modo-alerta-v1.md`](docs/superpowers/plans/2026-12-27-modo-alerta-v1.md) | Plan de implementación por hitos verticales |

---

## Estructura del proyecto

```text
modo-alerta/
├── README.md · .gitignore
├── settings.gradle.kts · build.gradle.kts · gradle.properties
├── gradle/ (libs.versions.toml, wrapper 9.9.4)
├── app/                      # Android Kotlin + Jetpack Compose (16 bits)
├── scripts/                  # pipeline Python, compuerta fail-closed, tests y fixtures reales
├── .github/workflows/        # ci.yml, snapshot.yml, rollback.yml
└── docs/                     # 00–07, decisions/, licenses/, superpowers/, release notes
```

---

## Restricciones vigentes

- Presupuesto cero; sin servidores pagos ni APIs pagas.
- El desarrollo se hace solo desde escritorio, sin entrevistas ni contacto con desconocidos. La validación final es con 3–5 amigos cercanos por WhatsApp y **no bloquea** el tag técnico `v1.0.0`.
- Android, en español; sin guaraní en v1.
- Sin cuentas, sin login, sin anuncios, sin analytics, sin notificaciones en v1.
- Datos oficiales/abiertos con atribución y fecha; nunca inventar datos.
- No emitir alertas oficiales ni pronósticos propios.

---

## Verificación al 27/12/2026

- Pipeline Python: **63 tests** verdes; `pip-audit` sin vulnerabilidades conocidas; HTML con parser de stdlib.
- App Android: **58 tests** unitarios/Robolectric verdes; `lintDebug` y `assembleDebug` OK en local y CI.
- Snapshot publicado y verificado en GitHub Pages; **rollback real** probado con `run_id` anterior.
- APK release firmado (`apksigner verify` OK), `versionCode 1`, `versionName 1.0.0`; hash SHA-256 en el GitHub Release (`064BE64F…C5431`).
- Dispositivo real Android 16 (API 36): instalación limpia, actualización `versionCode 1 → 2` conservando datos, 6 ubicaciones, caché offline, respaldo embebido sin red, refresco, “Ver más”, links en Chrome y fuente al 200 % verificados. Detalle y pendientes complementarios (TalkBack hablado, Android 8–15, amigos) en [`docs/07_validacion_v1.md`](docs/07_validacion_v1.md).

---

## Privacidad y alcance del repositorio

Este repositorio es **público** para hospedar el snapshot en GitHub Pages, ejecutar CI y permitir la descarga del APK. Contiene solo código, documentación, datos públicos y fixtures de fuentes públicas con datos de contacto redactados. **No incluye** claves, contraseñas, keystore, `keystore.properties`, datos personales del autor ni de amigos. El keystore de firma y sus credenciales viven fuera del repositorio y están ignorados por Git. La app es de distribución privada para el autor y sus amigos; el código y el APK son públicos para transparencia y descarga directa.
