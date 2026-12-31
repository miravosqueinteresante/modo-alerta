# Registro de decisiones de arquitectura (ADR) — Modo Alerta

Cada decisión relevante se registra con contexto, decisión, alternativas y consecuencias. Estado: Aceptado salvo indicación.

| ADR | Decisión |
|---|---|
| [ADR-001](ADR-001-snapshot-estatico.md) | Snapshot JSON estático + pipeline Python en lugar de backend |
| [ADR-002](ADR-002-noticias-rss-extractivas.md) | Noticias RSS extractivas sin IA |
| [ADR-003](ADR-003-sin-notificaciones-v1.md) | Sin notificaciones ni alertas propias en v1 |
| [ADR-004](ADR-004-publicacion-github-pages.md) | Publicación del snapshot en GitHub Pages con compuerta fail-closed |
| [ADR-005](ADR-005-matriz-fuentes-rio.md) | Matriz de fuentes de río para 6 ubicaciones y atribución separada nivel/tendencia |
| [ADR-006](ADR-006-navegacion-booleana.md) | Navegación por estado booleano + BackHandler (sin Navigation Compose) |
| [ADR-007](ADR-007-toolchain-android.md) | Toolchain Android fijado (AGP 9.5.3, Gradle 9.9.4, Kotlin 2.5.0, compileSdk 37.1) |
| [ADR-008](ADR-008-identidad-visual-cyberpunk.md) | Identidad visual Cyberpunk NERV-9 y gráfica de hitos del río (reemplaza 16 bits) |
| [ADR-009](ADR-009-grafica-riel-clima-lluvia.md) | Clima orientado a lluvia y procedencia explícita del río; gráfica riel+detalle (v1.2.0, gráfica reemplazada por ADR-010) |
| [ADR-010](ADR-010-evolucion-24h-y-referencias-historicas.md) | Gráfica de evolución 24 h cronológica + tarjetas de referencias históricas (v1.2.1) |
| [ADR-011](ADR-011-centro-crisis-v1.3.md) | Centro de crisis v1.3: pronóstico DMH, umbrales, teléfonos, refugios offline, alertas, guía, lluvia en cuencas y HOY |
| [ADR-012](ADR-012-ux-centro-crisis-v1.3.1.md) | UX del Centro de Crisis v1.3.1: pestañas, búsqueda de refugios, guía plegable y umbrales compactos |
| [ADR-013](ADR-013-pwa-web-pages.md) | Web/PWA en GitHub Pages (web v1.0.0): snapshot independiente, botón APK, CSP y offline |
| [ADR-014](ADR-014-pipeline-resiliente.md) | Pipeline resiliente: compuerta desacoplada de refugios vencidos, curación automática de refugios, reintentos HTTP y monitoreo con issues |
