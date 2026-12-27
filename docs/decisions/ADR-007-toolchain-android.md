# ADR-007 — Toolchain Android fijado

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La auditoría señaló versiones sin fijar, riesgo de incompatibilidad con Kotlin/Compose y falta de edge-to-edge en targetSdk ≥ 35. El entorno local tiene JDK 21.0.13, SDK platforms `android-36` y `android-37.1`, build-tools 36.0.0, y no tiene Gradle en PATH.

## Decisión
- AGP **9.5.3**, Gradle wrapper **9.9.4** (SHA-256 `b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`; mínimo AGP 9.5 = 9.6.0).
- Kotlin **2.5.0** con Kotlin integrado de AGP 9 (sin plugin `org.jetbrains.kotlin.android`) + `org.jetbrains.kotlin.plugin.compose` 2.5.0 y `org.jetbrains.kotlin.plugin.serialization` 2.5.0.
- Compose **BOM 2026.12.00** (UI 1.13.1 / Material3 1.5.0) que exige `compileSdk 37.1`; se configura `compileSdk { version = release(37) { minorApiLevel = 1 } }`, `targetSdk = 37`, `minSdk = 26`, build-tools 36.0.0.
- `buildFeatures { compose = true; buildConfig = true }`; `BuildConfig.SNAPSHOT_URL` definido en `app/build.gradle.kts` con override por propiedad Gradle.
- Edge-to-edge con `enableEdgeToEdge()` + insets de `Scaffold`; pruebas en dispositivo real.
- Dependencias fijadas en `gradle/libs.versions.toml` (ver spec §3).

## Alternativas
- **AGP 8.x / Kotlin plugin clásico:** no aprovecha Kotlin integrado y queda desactualizado frente a Compose 1.13; descartado.
- **compileSdk 36:** incompatible con Compose 1.13.1 (exige 37.1); descartado.

## Consecuencias
- Build reproducible; requiere descargar Gradle 9.9.4 y plataforma 37.1 (ya instalada localmente).
- El proyecto no usa `org.jetbrains.kotlin.android`; aplicarlo rompería el build con AGP 9.
- Verificar en M1.1/M1.2 que el wrapper y el build funcionan en el entorno local; si Gradle 9.9.4 presenta un problema con AGP 9.5.3, bajar a 9.6.0 (mínimo oficial) y registrar la decisión.
