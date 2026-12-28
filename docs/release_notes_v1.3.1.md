# Modo Alerta v1.3.1 — Centro de crisis más claro y directo

**Fecha:** 28/12/2026  
**Tag:** `v1.3.1`  
**Paquete:** `com.modoalerta.app` · **versionCode:** 7 · **versionName:** 1.3.1  
**Requisitos:** Android 8.0 o superior (API 26+), conexión a Internet opcional (funciona con caché/respaldo).

## Qué cambia

Rediseño de experiencia del **Centro de Crisis** para reducir texto y desplazamientos, sin cambiar datos ni fuentes:

- **Acceso directo en inicio:** fila compacta `CENTRO DE CRISIS · Albergues · guía · rutas · ABRIR` debajo de las ubicaciones; se elimina el panel extenso. La franja fija **911 / 132 / 141** sigue siempre visible.
- **Centro de crisis con pestañas:** `ALBERGUES`, `QUÉ HACER`, `RUTAS`, `ALERTAS`, `LLUVIA`, `TELÉFONOS`, todas visibles en dos filas (scroll horizontal solo con fuente > 140 %). `ALERTAS` marca con punto amarillo cuando hay aviso DMH vigente.
- **Pronóstico DMH compacto:** una fila `DMH · rango` con pico, incertidumbre y fecha de emisión; se desplaza con el contenido para dejar más espacio útil (especialmente al 200 %).
- **Albergues:** cabecera con conteo, corte/verificación y un único aviso de ocupación sin dato oficial; **búsqueda sin acentos** (`canadon` encuentra `Cañadon Chaqueño`), botón para limpiar, contador de resultados y 6 refugios visibles con “Ver todos (N)”. Los resultados se acomodan por encima del teclado al escribir.
- **Qué hacer:** `DURANTE` por defecto; temas plegables con la primera oración visible y `VER MÁS` para leer la instrucción completa (cortar luz solo sin tocar agua, hervir 5 minutos, botas/leptospirosis, dengue, cables caídos).
- **Rutas, alertas y lluvia:** filas de enlace breves con nota de frescura visible; estado explícito cuando no hay eventos cargados o aviso DMH vigente; cuencas con 7/14/30 días y aviso de modelado.
- **Teléfonos:** tarjetas compactas con número, `LLAMAR`/`WHATSAPP` y `Fuente`; tu ciudad primero, institucionales y otros municipios plegables.
- **Umbrales en inicio:** tres fichas por estación con valor y relación (`X m sobre` / `faltan X m`) y `BANDA ACTUAL: …`; se apilan a fuente grande.
- **Clima:** lluvia 3 h y 24 h en una sola fila de dos columnas.
- **Fuentes:** el diálogo ahora menciona también a HOY; se actualiza el contacto institucional y se mantiene todo lo anterior (snapshot aditivo, fail-closed, albergues sin PII, sin scraping de SATSEN).

## Calidad y verificación

- Pipeline Python: **102 tests** verdes (sin cambios de datos).
- App Android: **115 tests** unitarios/Robolectric verdes (incluye 41 de pantalla: pestañas, búsqueda sin acentos, acordeón de guía, albergues vencidos, alertas sin aviso, teléfonos/WhatsApp, lluvia, snapshot sin `crisis`).
- `lintDebug`, `assembleDebug` y `assembleRelease` OK.
- Verificación en dispositivo Android 16: instalación sobre v1.3.0, pestañas en dos filas, búsqueda “norte” con 41 resultados y teclado visible, guía expandida, `LLAMAR` abre el marcador, 200 % sin cortes, sin crashes.

## Limitaciones conocidas

Las mismas de v1.3.0: sin ocupación/cupos en tiempo real, pronóstico DMH curado con fecha (actualizar `scripts/data/forecast_dmh.json`), directorio de Asunción con vigencia 48 h, lluvia modelada, rutas/cortes sin feed en tiempo real, sin notificaciones (v1.4). No es una alerta oficial ni reemplaza a DMH, SEN, SATSEN, SIAGUAPY ni al 911.

## Instalación / actualización

1. Descargar `app-release.apk` desde este Release y verificar el SHA-256.
2. Si ya tenés v1.3.0 (o anterior) instalada, se instala encima conservando ubicación y caché (misma firma).
3. Si venías de un build debug, desinstalarlo antes (firma distinta).

## SHA-256

```text
A96FA9C760B3356D7A305F9303C2C074913912C53A3BA9C6EFEC8EAC9C13FA86  app-release.apk
```

Tamaño: 11 548 997 bytes. Firma: certificado `CN=Modo Alerta` con huella SHA-256 `2bd860cc0b87483605fb1c3c8e0cb27cfc24700dbae03b4de6dff26538a63e36` (misma que versiones anteriores).
