# Inicio abre directo en Alertas — diseño

**Fecha:** 29/12/2026 · **Estado:** pedido explícito del usuario

## Intención

El botón del inicio `ALERTA Y CENTRO DE CRISIS` debe abrir el Centro de Crisis directamente en la pestaña **ALERTAS**, no en `ALBERGUES`.

## Decisión

- **Web/PWA:** `CrisisHub` recibe `initialTab?: CrisisTabId` (por defecto `shelters` para uso directo/pruebas); `App` pasa `initialTab="alerts"`.
- **Android:** `CrisisHubScreen` inicia su pestaña guardada en `CrisisTab.ALERTS` (y usa `ALERTS` como fallback); el resto de las pestañas y su navegación no cambian.
- Las pruebas de integración del inicio validan que el hub abre con `ALERTAS` seleccionada y luego permiten navegar a `ALBERGUES` y demás pestañas.
- Sin cambios de datos, snapshot, API ni permisos.

## Fuera de alcance

- No reordenar pestañas ni cambiar el diseño del hub.
- No bumpear versión ni crear Release en este cambio; la PWA se actualiza al publicar `main` y el APK `v1.3.2` conserva el comportamiento anterior hasta el próximo release.
