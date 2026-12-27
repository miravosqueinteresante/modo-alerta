# ADR-006 — Navegación por estado booleano + BackHandler

**Fecha:** 27/12/2026 · **Estado:** Aceptado

## Contexto
La v1 tiene una pantalla principal, una lista simple de titulares y un diálogo de fuentes. La auditoría marcó contradicción entre “sin navegación multi-pantalla” y la existencia de `NewsScreen`.

## Decisión
Un solo `Activity` y un solo `NavHost` inexistente: `HomeUiState.Content` lleva `showNews: Boolean` y `showSources: Boolean`; `HomeScreen` muestra la lista de titulares o el diálogo según esos flags; `BackHandler(enabled = showNews || showSources)` cierra la vista/diálogo y vuelve a la pantalla principal. “Ver más” solo aparece con >3 titulares.

## Alternativas
- **Navigation Compose:** añade dependencia, rutas y back stack para 2 destinos; innecesario en v1.
- **Segundo Activity:** más plomería y estado compartido; descartado.

## Consecuencias
- Menos dependencias y pruebas más simples.
- Si en v2 crecen las pantallas (historial, mapa, configuración), se migra a Navigation Compose con un ADR nuevo.
