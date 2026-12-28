# Modo Alerta v1.3.0 — Centro de crisis

**Fecha:** 28/12/2026  
**Tag:** `v1.3.0`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 6 · **versionName:** 1.3.0  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

### Emergencias siempre a mano
- **Franja fija 911 / 132 / 141** visible sin desplazarse en inicio, titulares y centro de crisis. Abre el marcador con `ACTION_DIAL` (nunca llama automáticamente), sin permiso de llamadas.
- **Centro de crisis** (`CRISIS//AYUDA`) con teléfonos nacionales e institucionales, SEN, y contactos municipales verificados (Encarnación COE, Pilar WhatsApp, centrales municipales). **No se muestra 131** (ambiguo).

### Pronóstico oficial del río y umbrales
- **Pronóstico oficial DMH** en la tarjeta del río y en el centro de crisis: “DMH proyecta Asunción 9,50–9,70 m · pico 26/12–05/01 · ±20 cm · Emitido 23/12/2026”, con enlace a la fuente y aviso de que no es alerta ni pronóstico propio. Si vence: “Sin pronóstico oficial vigente — consultá DMH”.
- **Umbrales oficiales SIAGUAPY por estación** (Asunción 4,5/5,5/8,0 m; Concepción 6,0/7,0/8,0 m; Villeta 5,5/7,5/8,0 m; Pilar 8,0/9,0/9,5 m) con “X m sobre” o “faltan X m” y banda actual. Encarnación y Ciudad del Este: “Sin umbrales oficiales publicados para esta estación.”.

### Albergues offline (sin inventar ocupación)
- Directorio curado de **Asunción** desde la matriz oficial (corte 28/12/2026: 173 refugios, 3 con coordenadas, 89 con capacidad prevista, 166 con familias reportadas, 120 con enlace de Maps), **sin datos personales**, guardado en snapshot + respaldo.
- Se muestra capacidad prevista y familias reportadas con fecha; **“Ocupación actual y estado operativo: sin dato oficial”** (no existe fuente pública de cupos en tiempo real).
- Vigencia de 48 h: al vencer se bloquea el listado operativo y quedan enlaces oficiales. Referencias por ciudad (Pilar, Encarnación, Concepción, Villeta, CDE) y total nacional de contexto (230 albergues, Cecam vía La Nación 27/12).
- “Abrir ubicación en Maps” cuando la fuente lo provee; el listado y las referencias funcionan sin conexión.

### Alertas oficiales, rutas y cortes
- **Aviso meteorológico vigente de DMH** (parser aislado de `/avisos`, con fallback a enlace oficial), enlaces a Boletín Especial DMH, SEN Lluvias y ríos y **SEN/SATSEN** (app oficial; no tiene feed público).
- **Rutas y servicios:** enlaces oficiales fechados de MOPC, ANDE, ESSAP, Asunción y Encarnación, con notas de frescura y “Sin eventos oficiales recientes cargados”. Sin scraping de MOPC/ANDE/ESSAP; nunca se infiere “sin cortes”.

### Qué hacer, lluvia en cuencas y HOY
- **Guía offline “Qué hacer”** (Antes / Durante / Después) basada en MSPBS/DGVS, OPS/OMS y AFE: cortar la luz solo si es seguro y sin tocar agua; hervir el agua 5 minutos o clorar; botas y guantes por leptospirosis; dengue; cables caídos; kit y refugio.
- **Lluvia modelada en cuencas aguas arriba** (Open-Meteo): Alta Paraguay/Pantanal y Alto Paraná/Brasil-Itaipú, 3 puntos proxy por zona, acumulados 7/14/30 días, rotulada “no es observación oficial ni alerta”, con enlaces a DMH Publicaciones e Itaipú.
- **HOY** sumado como quinta fuente de titulares: su RSS y sitemap están congelados en 2023, así que se lee su portada HTML (permitida por `robots.txt`) con filtro temático y metadatos de hasta 6 notas recientes; allowlist `www.hoy.com.py`. Se mantiene el tope de 8 titulares y 2 por fuente.

### Compatibilidad
- Snapshot aditivo (`schema_version` sigue en 1): apps viejas ignoran `crisis`/`thresholds`; la app nueva tolera snapshots viejos sin esos campos.
- Se mantiene todo lo anterior: 6 ubicaciones, río, clima orientado a lluvia, evolución 24 h + referencias, `RÍO PARANÁ`/`SIN CLASIFICACIÓN DE ALERTA`, rezago, titulares, caché, offline y compuerta fail-closed.

## Calidad y verificación

- Pipeline Python: **102 tests** verdes.
- App Android: **107 tests** unitarios/Robolectric verdes; `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- Release firmado con el mismo keystore local; `versionCode 6`.
- Verificación en dispositivo Android 16: actualización sobre v1.2.2, franja fija, pronóstico, umbrales, centro de crisis, albergues, guía, lluvia en cuencas, 200 %; detalle en `docs/07_validacion_v1.md`.

## Limitaciones conocidas

- No hay ocupación/cupos de refugios en tiempo real ni listado nominal nacional; se muestra solo lo publicado y se deriva a COE/municipio.
- El pronóstico DMH es un documento oficial fechado (23/12/2026); si hay una edición más nueva, actualizar `scripts/data/forecast_dmh.json`.
- El directorio de Asunción vence a las 48 h; si no se actualiza, la app lo bloquea (fail-closed).
- La lluvia en cuencas es modelada (Open-Meteo), no una medición oficial.
- Rutas/calles y cortes de ANDE/ESSAP no tienen feed oficial confiable en tiempo real; se ofrecen enlaces oficiales y estructura para eventos curados.
- Sin notificaciones todavía (planificadas para v1.4).
- No es una alerta oficial ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256.
2. Si ya tenés v1.2.2 instalada, se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
56AE22E049522FB8B3015469559A104F2098AF989170B9B9A12729282389F8CE  app-release.apk
```

Tamaño: 11 516 113 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
