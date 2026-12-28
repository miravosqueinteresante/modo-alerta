# Modo Alerta v1.3 — Centro de crisis: refugios, emergencias, rutas, alertas, pronóstico y lluvia en cuencas

**Fecha:** 27/12/2026 · **Estado:** implementado en v1.3.0 (28/12/2026) y rediseñado en UX en v1.3.1 (pestañas/búsqueda/guía plegable, ver ADR-012); Fase 2 (notificaciones/mapa/parser PDF) pendiente.
**Base:** v1.2.2 NERV-9 publicada. Este documento planifica la ampliación funcional; no cambia aún la app.
**Investigación de apoyo:** `research_crisis_features/` (informe y hallazgos con URLs y verificación en vivo del 27/12/2026; copia local de trabajo).

---

## 0. Resumen y criterio rector

La app ya responde “¿cómo está el río y el clima?”. v1.3 debe responder **“¿qué hago y adónde voy?”** en una inundación o temporal, sin inventar información ni prometer tiempo real donde las fuentes no lo dan.

**Criterio rector:** *primero la verdad y la utilidad en crisis; después la automatización.* Cada dato operativo debe tener fuente, fecha del dato, fecha de verificación, vigencia y una salida honesta (“Sin dato oficial”, enlace oficial) cuando falte o esté vencido.

---

## 1. Hallazgos que condicionan el diseño (27/12/2026)

| Tema | Qué existe realmente | Qué no existe / riesgo | Decisión |
|---|---|---|---|
| **Pronóstico oficial del río** | DMH publica Pronóstico Hidrológico / Informe Hidrometeorológico (PDF del 21/12/2026, actualización semanal; próxima 28/12) y la Mesa Técnica del **23/12/2026** difundió picos entre 26/12 y 05/01: Asunción 9,50–9,70 m, Concepción 9,80 m, Pilar 9,70 m (replicado por HOY, La Nación, ABC). El PDF del 21/12 trae otra tabla (Asunción 9,84–9,97 m ±20 cm para 28/12–04/01). | No hay API; los números difunden por PDF/HTML/imagen y pueden variar entre documentos/fechas. | Mostrar **un solo documento oficial fechado** (organismo, emitido_en, fuente_url, estaciones/rangos/fechas de pico). No mezclar cifras de documentos distintos ni calcular pronósticos propios. |
| **Umbrales por estación** | SIAGUAPY publica umbrales por estación en `historico-datos/<id>/<slug>` (fuente ANNP/DMH-DINAC): Asunción alerta 4,5 / crítico 5,5 / desastre 8,0 m; Concepción 6,0 / 7,0 / 8,0 m; Villeta 5,5 / 7,5 / 8,0 m; Pilar 8,0 / 9,0 / 9,5 m. | Encarnación y Ciudad del Este no tienen umbrales SIAGUAPY (Río Paraná). | Incluir umbrales solo donde SIAGUAPY los publique; calcular “faltan X m” o “X m sobre” en la app; en Paraná mostrar “Sin umbrales oficiales publicados”. |
| **Teléfonos de emergencia** | **911** Policía/Sistema 911 (gratuito), **132** Bomberos Voluntarios (gratuito, 24 h), **141** SEME ambulancias (gratuito): verificados en fuentes oficiales. SEN: (0986) 111-001 / (0983) 235-331 (contacto institucional, no despacho 24 h). Encarnación: 0981 778 178 (emergencias COE, 14/12/2026). Pilar: WhatsApp Ciudadano (0975) 635 041 (plan 2026). Asunción/otras: contactos institucionales. | **131** es ambiguo (solo Poder Judicial; CBVP solo promociona 132) → no mostrar como bomberos. Números de 2021 de Encarnación y (021) 440-997/8 de SEN son históricos. No hay línea municipal de emergencia confirmada en Concepción, Villeta ni CDE. | Lista estática verificada y fechada. **911 / 132 / 141 siempre visibles sin desplazamiento**. Llamada con `ACTION_DIAL` (nunca marcación automática). Otros contactos separados por alcance/confianza. |
| **Albergues** | Asunción: portal municipal `/api/refugios` CSV con 168 filas (105 con coordenadas, 89 con capacidad prevista de 8.493 familias, columna diaria al 26/12 parcial; “Capacidad prevista (no ocupación)”; incluye contactos personales → excluir). Otras ciudades: solo referencias parciales (Pilar plan 2026; Encarnación Ex DIBEN 14/12; Villeta y CDE menciones de prensa 23–25/12; Concepción barrios/COE/16 refugios OPS al 17/12). Total nacional informado 230 albergues activos (Cecam vía La Nación 27/12) y 11.708 familias en Asunción. | No existe listado nacional nominal ni **ocupación/cupos en tiempo real** (OPS/OMS 20/12). El CSV de Asunción no tiene direcciones completas ni estado operativo confiable. | Snapshot curado con vencimiento (24–48 h): directorio Asunción sin PII, con zona, coordenadas válidas, capacidad prevista y familias reportadas con fecha; **Ocupación: sin dato oficial**; tarjetas por ciudad (solo referencias oficiales/COE) y enlaces. Total nacional como contexto etiquetado, no como directorio. |
| **Rutas/calles y cortes** | MOPC “Estado de las Rutas”: carpeta Drive con PDFs irregulares (último 24/12 13:00, >3 días al 27/12). ANDE bloqueado por Radware, sin API/RSS; solo trabajos programados y X. ESSAP: WordPress de noticias (REST OK), comunicados desactualizados; “Mapa de Emergencia” es ciudadano (398 zonas “normal” con sello 13/12, 6 reportes en 6 h). Asunción: cierres en notas/RSS en prosa. Encarnación: API ciudadana con 35/35 reportes `pending` y autoaprobación. Pilar desactualizado; Concepción/Villeta/CDE sin fuente. | No hay feed oficial confiable en tiempo real. Mostrar un estado vencido o ciudadano como oficial es peligroso. | **Enlaces oficiales con fecha + registro manual verificado y con caducidad**. Nunca inferir “habilitada/sin cortes”. Opcional: capa ciudadana Encarnación claramente etiquetada (“No verificado”), nunca como oficial. |
| **Alertas oficiales** | DMH publica aviso vigente en `meteorologia.gov.py/avisos` (HTML dinámico, sin RSS/JSON; emisión 27/12/2026 23:02). Boletín especial HTML/PDF. SEN/SATSEN: app piloto + SMS/dispositivos; sin API pública (web con desafío). SEN tiene RSS general e informe diario. | Parsear DMH `/avisos` es frágil (sin URL por aviso, sin severidad estructurada). SATSEN no es integrable. INA/INMET son contexto regional, no alertas paraguayas. | v1.3: enlaces oficiales + mostrar el aviso DMH vigente **solo si** un parser validado con fixtures de ambos estados lo extrae con emisión/fecha/extracto, aislado de la compuerta principal; si falla: “Consultá aviso oficial DMH” + enlace. Botón/enlace a SATSEN. |
| **Guía de acción** | MSPBS/DGVS: tormentas (10/06/2026) e inundaciones (20/10/2026); OPS/OMS; AFE Argentina. Incluye cortar luz solo si es seguro (sin agua), hervir 5 minutos o clorar, botas y guantes (leptospirosis), dengue, cables caídos, higiene, alimentos, refugio. | No hay manual único “antes/durante/después” de SEN verificado. | Contenido estático bundleado offline, en español claro, atribuido (MSPBS/DGVS + OPS + AFE), con “no reemplaza instrucciones oficiales”. |
| **Lluvia en cuencas** | Open-Meteo ya integrado (CC BY 4.0, no comercial) con `past_days` y `daily=precipitation_sum`. DMH publica boletines de precipitación/monitoreo de cuencas (PDF). Itaipú: Boletín Hidrológico diario; Yrato API con cuencas/estaciones, pero `precipitacioncuenca` devolvió `[]` y lecturas requieren auth. INMET/ANA/SENAMHI: APIs con distintos requisitos. | No hay agregado oficial de cuenca en formato máquina estable. Modelo ≠ observación. | **Lluvia modelada en cuencas** (Open-Meteo) en 4–6 puntos proxy, acumulados 7/14/30 días, rotulada “MODELADO · no es medición oficial ni alerta”; enlaces a DMH e Itaipú. Ingesta oficial de estaciones en fase posterior. |
| **Medios** | **HOY** (`https://www.hoy.com.py/feed`) RSS 2.0 activo (76 KB, ítems con links `www.hoy.com.py`), verificado 27/12/2026. | — | Sumar HOY como quinta fuente RSS (máx. 2 por fuente, 8 totales; allowlist `www.hoy.com.py`; pruebas de filtro/privacidad). |

---

## 2. Reglas de producto (no negociables)

1. **Trazabilidad visible:** cada dato → `fuente`, `fuente_url`, `fecha_dato`/`emitido_en`, `verificado_en` y, si es operativo, `vigencia_hasta`.
2. **Fail-closed:** si un dato operativo está vencido o la fuente falla, no se afirma el estado: se muestra “Dato no reciente / sin dato oficial” y el enlace a la fuente. Nunca “sin cortes”, “ruta habilitada”, “refugio disponible” por ausencia de datos.
3. **Confianza explícita:** tres niveles visualmente distintos: `Oficial verificado` / `Oficial no reciente o parcial` / `Ciudadano o prensa sin verificar`.
4. **Privacidad:** excluir nombres, teléfonos y contactos personales de la matriz de refugios; no publicar números no confirmados; no scrapear redes ni saltar bloqueos.
5. **Sin backend:** snapshot estático aditivo (`schema_version` sigue en 1; claves nuevas opcionales para no romper apps viejas) + respaldo embebido. Lo frágil se cura manualmente con revisión humana; la app no scrapea en tiempo de ejecución.
6. **Sin pronósticos propios:** solo se muestra el pronóstico oficial de DMH con su fecha y fuente.
7. **Accesibilidad NERV-9:** `ink`/`ink_muted`, estado con texto+color, 48 dp, 200 %, `contentDescription`, tono breve y claro; riesgo de vida siempre derivado a 911/132/141.

---

## 3. Arquitectura de datos propuesta (snapshot aditivo)

`schema_version = 1` se mantiene; las claves nuevas son opcionales para compatibilidad con la app v1.2.x (ignora claves desconocidas) y con snapshots viejos (la app nueva muestra u oculta secciones con estados vacíos honestos).

```json
{
  "schema_version": 1,
  "generated_at": "...",
  "locations": [
    {
      "id": "asuncion",
      "river": {
        "thresholds": {
          "alerta_m": 4.5, "critico_m": 5.5, "desastre_m": 8.0,
          "source": "SIAGUAPY", "source_url": "https://siaguapy.mades.gov.py/historico-datos/12/asuncion"
        }
      }
    }
  ],
  "news": { "items": [ ... ] },
  "crisis": {
    "forecast": {
      "organismo": "DMH",
      "titulo": "Pronóstico Hidrológico / Mesa Técnica Hidrometeorológica",
      "emitido_en": "2026-12-23",
      "valido_hasta": "2027-01-05",
      "fuente_url": "https://meteorologia.gov.py/2026/12/mesa-tecnica-hidrometeorologica",
      "nota": "Pronóstico oficial de DMH; no es alerta ni pronóstico propio.",
      "estaciones": [
        {"location_id": "asuncion", "min_m": 9.50, "max_m": 9.70, "pico_desde": "2026-12-26", "pico_hasta": "2027-01-05", "incertidumbre_m": 0.20},
        {"location_id": "concepcion", "min_m": 9.80, "max_m": 9.80, "pico_desde": "2026-12-26", "pico_hasta": "2027-01-05", "incertidumbre_m": 0.20},
        {"location_id": "pilar", "min_m": 9.70, "max_m": 9.70, "pico_desde": "2026-12-26", "pico_hasta": "2027-01-05", "incertidumbre_m": 0.20}
      ]
    },
    "emergency_contacts": {
      "generated_at": "...",
      "items": [
        {"id": "911", "label": "Policía Nacional · Sistema 911", "number": "911", "dial": "911", "kind": "short_code", "scope": "national", "cost": "free", "confidence": "verified", "verified_at": "2026-12-27", "source_url": "https://www.pj.gov.py/..."},
        {"id": "132", "label": "Bomberos Voluntarios", "number": "132", "dial": "132", "kind": "short_code", "scope": "national", "cost": "free", "confidence": "verified", "verified_at": "2026-12-27", "source_url": "https://www.bomberoscbvp.org.py/..."},
        {"id": "141", "label": "SEME · Ambulancias", "number": "141", "dial": "141", "kind": "short_code", "scope": "national", "cost": "free", "confidence": "verified", "verified_at": "2026-12-27", "source_url": "https://www.mspbs.gov.py/..."}
      ]
    },
    "shelters": {
      "generated_at": "...", "source_cutoff": "2026-12-26", "valid_until": "2026-12-29T00:00:00-03:00",
      "national_context": {"count": 230, "label": "Albergues activos informados por Cecam", "source": "La Nación", "source_url": "...", "fecha": "2026-12-27", "nota": "Total agregado; no es directorio ni ocupación."},
      "cities": {
        "asuncion": {
          "source_name": "Municipalidad de Asunción · Portal Municipal de Emergencia",
          "source_url": "https://emergencia.asuncion.gov.py/", "source_cutoff": "2026-12-26",
          "tipo": "oficial_municipal",
          "items": [
            {"id": "asu-005", "nombre": "EX COPACO", "zona": "Norte - Macropredio", "direccion": null, "lat": -25.244959, "lon": -57.580473, "capacidad_familias": 1100, "familias_reportadas": 1375, "familias_fecha": "2026-12-26", "ocupacion_actual": null, "estado_operativo": null}
          ]
        }
      }
    },
    "roads_services": {
      "updated_at": "...",
      "links": [
        {"id": "mopc_rutas", "label": "MOPC · Estado de las Rutas", "url": "https://mopc.gov.py/servicios/estado-de-las-rutas/", "kind": "rutas_nacionales"},
        {"id": "ande", "label": "ANDE · Trabajos programados / X oficial", "url": "https://www.ande.gov.py/noticias.php?tipo_nota=trabajo_programado", "kind": "energia"},
        {"id": "essap", "label": "ESSAP · Noticias y avisos", "url": "https://www.essap.com.py/", "kind": "agua"},
        {"id": "asu_emergencia", "label": "Asunción · Portal Municipal de Emergencia", "url": "https://emergencia.asuncion.gov.py/", "kind": "municipal"}
      ],
      "events": []
    },
    "official_alerts": {
      "fetched_at": "...",
      "dmh_aviso": {
        "fenomeno": "...", "emitido_en": "2026-12-27T23:02:46-03:00",
        "zona": "...", "departamentos": ["..."], "fuente_url": "https://www.meteorologia.gov.py/avisos"
      },
      "links": [
        {"label": "DMH · Avisos meteorológicos vigentes", "url": "https://www.meteorologia.gov.py/avisos"},
        {"label": "SEN · SATSEN (app oficial)", "url": "https://sen.gov.py/satsen"},
        {"label": "SEN · Lluvias y ríos", "url": "https://sen.gov.py/lluvias-y-rios/"}
      ]
    },
    "guidance": {"version": "2026-12-27", "source": "MSPBS/DGVS, OPS/OMS, AFE", "sections": [ "...ver §4.5..." ]},
    "basin_rain": {
      "modeled_at": "...", "provider": "Open-Meteo", "source_url": "https://open-meteo.com/",
      "label": "Lluvia modelada en cuencas aguas arriba (no es observación oficial ni alerta)",
      "basins": [
        {"id": "alto_paraguay", "name": "Cuenca alta del Río Paraguay (Pantanal)", "points": [
          {"name": "Cáceres", "lat": -16.07, "lon": -57.68, "daily": [{"date": "2026-11-27", "mm": 0.0}]}
        ]},
        {"id": "alto_parana", "name": "Cuenca alta del Río Paraná (Brasil/Itaipú)", "points": [ ... ]}
      ],
      "official_links": [
        {"label": "DMH · Publicaciones (precipitación diaria, monitoreo de cuencas, pronóstico hidrológico)", "url": "https://www.meteorologia.gov.py/publicaciones/"},
        {"label": "Itaipú · Hidrología y Boletín Hidrológico", "url": "https://www.itaipu.gov.py/energia/embalse/hidrologia"}
      ]
    }
  }
}
```

**Compuerta y parser:** validar rangos (umbrales crecientes y `[-5, 45]`; `min_m <= max_m`; fechas; URLs https; longitudes máximas; sin PII; allowlist de hosts para noticias incluyendo `www.hoy.com.py`; vocabulario de guía). `snapshot_gate` acepta snapshots sin `crisis`/`thresholds`; si están presentes, los valida. `SnapshotParser` sanitiza y descarta elementos inválidos sin crashear.

---

## 4. Qué se muestra (las 7 líneas + mejoras pedidas)

### 4.1 Pronóstico oficial del río (DMH) — prioridad máxima
- Panel `PRONÓSTICO//DMH` en la pantalla principal (debajo o dentro de `SYS//RÍO`, visible sin desplazarse si hay espacio; en el hub siempre).
- Texto por estación según el documento oficial vigente: `DMH proyecta Asunción 9,50–9,70 m (pico 26/12–05/01, ±20 cm)`; `Concepción 9,80 m`; `Pilar 9,70 m`.
- Cabecera con **emitido_en** (“Emitido 23/12/2026”) + enlace “Ver pronóstico oficial” + aviso “Pronóstico oficial de DMH. No es una alerta ni un pronóstico propio. Puede cambiar; consultá el boletín vigente.”.
- Si no hay pronóstico vigente/cargado: “Sin pronóstico oficial cargado — consultá DMH”.
- **Implementación inicial:** archivo curado `scripts/forecast_dmh.json` (o sección curada en el snapshot) con el documento oficial elegido (23/12/2026), validado por compuerta; no mezclar con la tabla del PDF del 21/12. Fase posterior: parser del PDF “Informe Hidrometeorológico Conjunto” con fixtures y revisión; el PDF del 21/12 tiene tabla extraíble (Asunción 9,84/9,97 ±20 cm; Concepción 9,75/9,89; Pilar 9,67/10,07) y se actualiza semanalmente.

### 4.2 Botones de emergencia siempre visibles
- Franja fija bajo el header en la pantalla principal: **`911 POLICÍA`**, **`132 BOMBEROS`**, **`141 AMBULANCIA`** (48 dp+, alto contraste, texto `ink`; borde/acento por jerarquía; no depende solo del color).
- Tap → `Intent.ACTION_DIAL` (`tel:911`, etc.) con confirmación visual; sin permiso `CALL_PHONE`; nunca llamada automática.
- A 200 %: los tres códigos siguen visibles en una fila (código grande + rol abreviado en dos líneas) o barra compacta equivalente; no se ocultan con scroll.
- Pantalla `CRISIS//AYUDA` → sección “Teléfonos”: nacionales fijos (911, 132, 141; 137/147 como oficiales citados con costo no verificado), SEN como contacto institucional (0986 111-001 / 0983 235-331; “no es despacho 24 h”), contactos por ciudad (Encarnación 0981 778 178; Pilar WhatsApp 0975 635 041; Asunción DGGRRD/PMT institucionales; Concepción/Villeta/CDE solo centrales municipales en “Otros contactos”). Cada fila: número, etiqueta, costo verificado, “Verificado 27/12/2026”, fuente y `contentDescription`. **No mostrar 131.**
- Aviso permanente: “Modo Alerta no reemplaza al 911. Si hay riesgo de vida, llamá al 911.”.

### 4.3 Umbrales por estación y cuánto falta/sobra
- Bajo el nivel del río, bloque `UMBRALES OFICIALES (SIAGUAPY)` con las tres líneas: `Alerta 4,50 m`, `Crítico 5,50 m`, `Desastre 8,00 m`; cada una con estado calculado en la app: `+1,17 m sobre` / `faltan 0,13 m` (o `nivel actual` si coincide).
- Resaltar la banda actual (texto + forma/color; nunca solo color). En una estación con `status` oficial, la coherencia se mantiene.
- Encarnación y Ciudad del Este: “Sin umbrales oficiales publicados para esta estación (SIAGUAPY no publica clasificación para el Río Paraná).”.
- Datos del pipeline (páginas oficiales SIAGUAPY; validar `alerta < critico < desastre`); si falla el parseo, se omite el bloque y se muestra “Sin dato de umbrales”.

### 4.4 Albergues y puntos de asistencia (offline)
- Nueva pantalla `ALBERGUES` dentro de `CRISIS//AYUDA`, con selector de ciudad (la ciudad elegida en inicio se preselecciona).
- **Asunción:** listado offline (snapshot + fallback) de los 168 registros curados: nombre, zona, capacidad prevista (solo si existe), familias reportadas con fecha, coordenadas válidas (105). Cada tarjeta: “Ocupación actual: sin dato oficial”, “Estado operativo: sin dato oficial” y enlace “Ver fuente / Cómo llegar” (`geo:` o Maps; dirección textual no inventada). Los 63 sin coordenadas se muestran sin pin (“zona aproximada”).
- **Mapa:** offline mediante mapa esquemático propio en Compose Canvas (puntos normalizados por bounding box de Asunción, sin tiles externos) para los 105 con coordenadas; al tocar un punto, ver tarjeta. Si se prefiere simplicidad en el primer corte: lista offline + botón “Cómo llegar” (abre app de mapas) y mapa esquemático en fase siguiente; el requisito “guardados para usar sin conexión” se cumple con el listado y coordenadas en el snapshot/respaldo.
- **Contexto nacional:** “230 albergues activos (Cecam vía La Nación, 27/12/2026)” como cifra agregada informativa, no como directorio ni ocupación; “11.708 familias en refugios de Asunción (Municipalidad, 27/12/2026)” si se incluye, con fuente/fecha.
- **Otras ciudades:** tarjetas de referencia, no directorios operativos: Pilar (Polideportivo Roberto Cabañas y Cruz Roja Filial Pilar, del Plan de Contingencia 2026 — “plan oficial, no estado actual”); Encarnación (Ex DIBEN habilitado según comunicado 14/12/2026, sin dirección pública); Concepción (COE Casa de la Cultura + 16 refugios OPS al 17/12, sin nombres); Villeta y CDE: solo enlaces al municipio/COE y nota de prensa citada con fecha (“sin listado oficial nominal verificado”). No publicar direcciones o cupos inventados.
- **Vencimiento:** el directorio de Asunción lleva `valid_until` (24–48 h). Si vence: banner “Listado vencido — no usar para decidir a dónde ir; consultá el portal oficial” y se colapsa el listado operativo (enlaces y guía siguen). Nunca semáforo de cupo ni “disponible”.
- **PII:** sanitizador explícito que descarta nombres/teléfonos/contactos/columnas internas; test de privacidad.

### 4.5 Qué hacer (guía offline)
- Nueva pantalla `QUÉ HACER` con pestañas/segmentos `ANTES`, `DURANTE`, `DESPUÉS`, y bloque destacado **“Si hay riesgo de vida: 911”**.
- Contenido estático bundleado (y en snapshot como versión), redactado en español claro, con citas breves y enlaces a MSPBS/DGVS, OPS y AFE; incluye explícitamente:
  - **Antes:** informate por DMH/SEN/MSPBS; kit de emergencia (documentos en bolsa impermeable, medicamentos crónicos, agua, alimentos, linterna, radio, batería, ropa seca, calzado cerrado, efectivo); identificá rutas de evacuación y refugio; limpiá desagües; asegurá objetos.
  - **Durante:** **no toques cables caídos, postes ni estructuras metálicas; alejate y avisá al 911**; **cortá la luz solo si es seguro y sin tocar agua**; no cruces calles anegadas ni correntadas; suspendé actividades al aire libre; no uses ascensores ni vehículos en zonas inundadas; resguardá mascotas.
  - **Después:** volvé solo cuando las autoridades habiliten; **herví el agua 5 minutos** (o desinfectá con lavandina apta: 2 gotas por litro, reposar 30 min); descartá alimentos contaminados; **usá botas y guantes por leptospirosis**; **dengue**: eliminá criaderos, usá repelente/mosquitero, no tomes aspirina ni ibuprofeno si sospechás dengue; lavate las manos; revisá instalación eléctrica seca antes de reconectar; consultá al médico ante fiebre/diarrea/dolores y no te automediques.
  - **Refugio:** llevá documentos, medicamentos, ropa seca, higiene, agua/alimentos y cargador; “estar en una lista no confirma cupo ni apertura”.
- Atribución visible: “Basado en recomendaciones oficiales de MSPBS/DGVS (10/06/2026 y 20/10/2026), OPS/OMS y AFE. No reemplaza instrucciones de SEN/DMH/MSPBS.”.

### 4.6 Rutas, calles y cortes de servicios (solo fuente confiable)
- Sección `RUTAS Y SERVICIOS` con:
  - **Enlaces oficiales fechados:** MOPC Estado de las Rutas (nota “último informe oficial puede tener días de atraso”); ANDE (trabajos programados + X oficial; aclarar que no es mapa de cortes en vivo); ESSAP (noticias/avisos; aclarar que su mapa de emergencia es ciudadano y no parte oficial); Asunción (portal de emergencia + RSS/notas de Costanera/Tránsito); municipios/COE.
  - **Eventos curados (opcional, estructura lista):** `{tipo, jurisdiccion, ubicacion, estado, descripcion, fuente_nombre, fuente_url, fecha_reporte_fuente, verificado_en, vigencia_hasta}`. Solo se muestran si están vigentes; al vencer → “No reciente — consultá fuente oficial”. Si `events` está vacío: “Sin datos oficiales recientes cargados. Consultá las fuentes oficiales.” (no “sin cortes”).
  - **Capa ciudadana Encarnación (opcional, fase 2):** si se integra, bajo rótulo “Reportes ciudadanos sin verificar (Encarnación Nos Cuida)” con 0 oficiales, fecha y enlace; nunca mezclada con oficiales ni usada para notificaciones.
- Sin scraping automático de MOPC Drive/ANDE/ESSAP mapa en runtime; posible monitor interno de noticias solo para curaduría humana (fuera de la app).

### 4.7 Alertas oficiales (DMH + SEN/SATSEN y enlaces)
- Panel `ALERTAS OFICIALES` en el hub y banner en inicio si hay aviso DMH vigente:
  - Aviso DMH vigente: “DMH · Aviso vigente — Lluvias con tormentas… · Emitido 27/12/2026 23:02 · Norte y este de la Región Oriental · Departamentos: …” + enlace “Ver aviso oficial”.
  - Boletín especial DMH (PDF) y enlace a **SEN/SATSEN** (app oficial) y **SEN · Lluvias y ríos**.
  - Si el parser DMH no está disponible o falla: no se afirma nada; se muestran enlaces “Consultá aviso vigente en DMH” y “SATSEN”. Nunca interpretar caché indexada como vigente.
- Sin promesa de “alertas SATSEN en tiempo real”: SATSEN no tiene API pública; solo botón/enlace.

### 4.8 HOY como nueva fuente de titulares
- Agregar `HOY` (`https://www.hoy.com.py/feed`) a `scripts/news_sources.json`, allowlist `www.hoy.com.py`, parser RSS existente; mantener 0–8 titulares y máx. 2 por fuente, filtro temático, sin IA, sin copiar notas completas; pruebas con fixture live, corpus y privacidad. Mostrar “HOY” como fuente en el feed.
- Revisar el límite de 8 ítems: con 5 fuentes, el orden por puntaje/recencia ya reparte; considerar 10 ítems si el producto lo requiere (decisión abierta, por defecto mantener 8).

### 4.9 Lluvia en cuencas aguas arriba (modelada + enlaces)
- Panel `LLUVIA//CUENCAS` (en inicio debajo de clima o en hub): dos zonas:
  - `Alta Paraguay (Pantanal)` — puntos proxy: Cáceres, Corumbá, Porto Murtinho (ajustar con criterio hidrológico).
  - `Alto Paraná (Brasil/Itaipú)` — puntos proxy: Foz do Iguaçu, Guaíra/Salto del Guairá, Porto Primavera (o los 3 más representativos).
- Pipeline consulta Open-Meteo con `past_days=31`, `daily=precipitation_sum` (y `forecast_days` para lluvia prevista 7 días opcional) para cada punto; guarda serie diaria; la app calcula **7/14/30 días** (mm) y promedio de zona; muestra “MODELADO Open-Meteo · no es observación oficial ni alerta” + fecha del modelo + enlaces a DMH Publicaciones (precipitación diaria, monitoreo de cuencas, pronóstico hidrológico) e Itaipú Hidrología/Boletín.
- Si un punto falla: se omite o se muestra sin dato; nunca inventar; caché con fecha.

---

## 5. Navegación y UI (NERV-9)

- **Pantalla principal:** header actual + **franja de emergencia fija** (911/132/141) + chip de datos + tabs de ubicación + panel río (nivel, umbrales, pronóstico DMH, evolución 24 h, referencias) + clima + **lluvia en cuencas (resumen)** + titulares (con HOY) + **botón/panel `CRISIS//AYUDA`** hacia el centro de crisis. Cuidar densidad: el pronóstico y umbrales deben quedar visibles temprano; las tarjetas históricas pueden plegarse si es necesario (sin ocultar información crítica).
- **`CrisisHubScreen`** (nueva, acceso desde botón `CRISIS` del header o panel `CRISIS//AYUDA`; navegación booleana + `BackHandler` como `NewsScreen`): secciones/tarjetas biseladas:
  1. `TELÉFONOS` (emergencias siempre arriba; por ciudad).
  2. `ALBERGUES` (selector de ciudad, mapa/lista offline, avisos de vencimiento y ocupación).
  3. `RUTAS Y SERVICIOS` (enlaces oficiales + eventos vigentes).
  4. `ALERTAS OFICIALES` (DMH + SATSEN enlaces).
  5. `LLUVIA//CUENCAS` (detalle 7/14/30 días).
  6. `QUÉ HACER` (antes/durante/después).
  7. `PRONÓSTICO DMH` y `UMBRALES` (pueden enlazar a la tarjeta del río o repetirse).
- Componentes reutilizan `HudPanel`, `HudButton`, `StatusChip`, tipografía y paleta NERV-9; nuevos: `CrisisHubScreen`, `EmergencyStrip`, `ForecastPanel`, `ThresholdList`, `ShelterList`, `ShelterMapCanvas` (si aplica), `GuidanceScreen`, `BasinRainPanel`, `LinkCard`, `TrustBadge` (Oficial/No reciente/Ciudadano). Todo con `weight`/apilado a 200 %, ≥48 dp y `contentDescription`.

---

## 6. Notificaciones (diseño, fase posterior)

**Pregunta:** ¿cómo avisar cuando cambie el estado del río o haya un pronóstico nuevo, sin backend y sin prometer tiempo real?

**Propuesta: notificaciones locales con WorkManager (sin servidor), opt-in y fail-closed.**

1. **Permiso y preferencias:** Android 13+ `POST_NOTIFICATIONS`; pantalla `AJUSTES → AVISOS` con toggles independientes: (a) cambio de estado oficial del río en mi ubicación; (b) nuevo pronóstico oficial DMH; (c) nuevo aviso oficial DMH/alerta; (d) opcional lluvia en cuencas. Por defecto apagadas hasta que el usuario las active; elegir ubicación favorita (la seleccionada).
2. **Motor de diferencias (`AlertDiffEngine`, testeable puro):** guardar en DataStore el último estado notificado: `{locationId: status}` + hash/`emitido_en` del pronóstico + ID/fecha del aviso. Al obtener un snapshot nuevo:
   - notificar si `status` oficial SIAGUAPY cambia (ej. `critico → desastre` o mejora `desastre → critico`, con texto claro);
   - notificar si cambia `forecast.emitido_en` (o hash de estaciones) → “Nuevo pronóstico oficial DMH: …”;
   - notificar si aparece aviso DMH nuevo (por `emitido_en`/texto normalizado) o alerta oficial nueva.
   - **Nunca** notificar por ausencia de datos, fallo de red, dato vencido o cambio solo de noticias; deduplicar para no repetir; no notificar cambios de snapshot sin relevancia.
3. **Ejecución en segundo plano:** `PeriodicWorkRequest` de WorkManager (mínimo Android 15 min; proponer **30–60 min** en crisis / 2–3 h normal, con `NetworkType.CONNECTED`, `ExistingPeriodicWorkPolicy.KEEP`, backoff exponencial, sin batería agresiva). Al abrir/refrescar la app también se evalúa el diff. **Límite real:** Doze/WorkManager pueden retrasar ejecuciones; no hay entrega instantánea con app cerrada. Si se necesita tiempo real real, haría falta FCM + backend (servidor) o usar la app oficial SATSEN (SMS/push); Modo Alerta debe decir esto claramente y derivar riesgo de vida a 911/132/141/SATSEN.
4. **Canales:** `Alertas críticas del río` (importance HIGH, sonido/vibración), `Pronóstico y avisos oficiales` (DEFAULT). Notificación con título corto, cuerpo con fuente/fecha, y `PendingIntent` que abra la pantalla correspondiente (inicio con ubicación o hub). Sin notificaciones de titulares ni de marketing.
5. **Respeto al usuario:** horario silencioso configurable (p. ej. 23:00–07:00) excepto si el cambio es a `desastre`/alerta oficial roja (opción); agrupar; sin sonidos repetidos. Todo local y privacy-friendly (no se envía nada a servidores).
6. **Pruebas:** `AlertDiffEngine` unitario (cambios, sin cambios, fallos, expirados, dedupe, multiubicación); WorkManager con `WorkManagerTestInitHelper`; canales/PendingIntent; prueba manual en dispositivo con snapshot simulado.
7. **Fases:** v1.3 puede incluir solo la base (preferencias, permisos, motor de diff) o posponerse a v1.4; la UI de avisos debe dejar claro “Avisos locales; pueden demorarse si el sistema limita el segundo plano. Para alertas oficiales instalá SATSEN.”.

---

## 7. Fases propuestas

### Fase 1 — v1.3.0 (MVP de crisis, alto valor / riesgo controlado)
1. HOY en pipeline de noticias (RSS, allowlist, tests).
2. Umbrales SIAGUAPY por estación (pipeline + snapshot + UI + “faltan/sobra”).
3. Pronóstico oficial DMH curado (snapshot + panel + fuente/fecha; sin mezclar documentos).
4. Franja de emergencia fija 911/132/141 + pantalla de teléfonos verificados (SEN/municipios).
5. Centro de crisis (`CrisisHubScreen`) con `QUÉ HACER` offline y enlaces oficiales de rutas/servicios/alertas.
6. Albergues Asunción (snapshot curado sin PII, offline, sin ocupación; vigencia 24–48 h) + tarjetas por ciudad + total nacional etiquetado.
7. Aviso DMH vigente (parser validado + fallback a enlace) y enlaces SATSEN/SEN.
8. Lluvia modelada en cuencas (Open-Meteo, 2 zonas, 7/14/30 días) + enlaces DMH/Itaipú.
9. Documentación, pruebas, verificación en dispositivo, release.

### Fase 2 — v1.4.0
- Notificaciones locales (WorkManager + diff engine + ajustes) con las limitaciones explicadas.
- Mapa offline esquemático de refugios de Asunción y mejoras de accesibilidad.
- Parser automático del PDF de pronóstico DMH con fixtures y validación humana; archivo de pronósticos.
- Monitor interno de noticias para curaduría de rutas/cortes (sin publicación automática); eventos curados con caducidad si el autor puede mantenerlos.

### Fase 3 — exploratoria
- Ingesta de estaciones INMET/SENAMHI/ANA o Yrato si se confirma permiso/estabilidad; capa ciudadana Encarnación etiquetada; datos abiertos SEN/municipios (solicitud formal); posibles notificaciones push con backend (evaluar costo/beneficio).

---

## 8. Criterios de aceptación (v1.3)

- [ ] Todo dato operativo tiene fuente, fecha, verificación y vigencia; fail-closed al vencer/fallar; sin PII.
- [ ] Pronóstico DMH visible con fecha/fuente y aviso de que no es pronóstico propio; no mezcla documentos.
- [ ] 911/132/141 visibles sin scroll, accesibles, `ACTION_DIAL`; 131 no aparece como bomberos.
- [ ] Umbrales oficiales por estación con “faltan/sobra” y estado; sin umbrales para Paraná.
- [ ] Refugios Asunción offline, sin ocupación inventada, con aviso de vencimiento; otras ciudades como referencias oficiales/enlaces.
- [ ] Guía offline con cortar luz solo sin agua, hervir 5 min, botas/leptospirosis, dengue y cables caídos.
- [ ] Rutas/cortes solo enlaces oficiales + eventos vigentes; nunca “sin cortes”.
- [ ] Alertas: aviso DMH validado o enlaces; SATSEN como enlace; sin scrapear SATSEN.
- [ ] Lluvia de cuencas etiquetada como modelada + enlaces oficiales.
- [ ] HOY integrado al feed (RSS, tests, allowlist).
- [ ] Tests Python/Android, lint, build, CI, verificación en dispositivo y 200 %.

---

## 9. Fuentes principales (consulta 27/12/2026)

- **Pronóstico:** https://meteorologia.gov.py/2026/12/mesa-tecnica-hidrometeorologica · https://www.meteorologia.gov.py/publicaciones/ · https://www.meteorologia.gov.py/wp-content/uploads/2026/12/Boletin_hidrologico_21dic2026-3.pdf · HOY https://hoy.com.py/nacionales/2026/12/23/los-numeros-que-dejarian-las-lluvias-pronosticadas-para-el-fin-de-semana · La Nación 21/12/2026 · ABC 23/12/2026.
- **Umbrales:** https://siaguapy.mades.gov.py/historico-datos/12/asuncion · /8/concepcion · /11/villeta · /16/pilar · https://www.meteorologia.gov.py/wp-content/uploads/2026/12/01_resumen_umbral_actualizado-1.pdf.
- **Teléfonos:** https://www.pj.gov.py/contenido/164-direccion-de-seguridad-y-asuntos-internos/259 · https://www.bomberoscbvp.org.py/132-central-de-comunicaciones-y-alarmas · https://www.mspbs.gov.py/portal/20093/caacupe-iquestque-numero-marcar-en-caso-de-emergencia.html · https://www.asuncion.gov.py/directorio-telefonico · https://municipalidadvilleta.gov.py/contacto/ · https://pilar.gov.py/plan-de-contingencia-municipal/ · https://encarnacion.gov.py/noticias/comunicado-urgente-alerta-por-lluvias-intensas-en-encarnacion/ · https://mcde.gov.py/post/directorio-telefonico · https://sen.gov.py/satsen.
- **Refugios:** https://emergencia.asuncion.gov.py/ · https://emergencia.asuncion.gov.py/api/refugios · https://paho.org/sites/default/files/2026/12/sitrep3el-ninodic201226.pdf · https://pilar.gov.py/plan-de-contingencia-municipal/ · https://encarnacion.gov.py/noticias/comunicado-urgente-alerta-por-lluvias-intensas-en-encarnacion/ · https://www.lanacion.com.py/pais/2026/12/27/la-sen-intensifica-asistencia-ante-inundaciones-que-afectan-a-casi-46000-familias · https://abc.com.py/nacionales/2026/12/25/villeta-registran-575-familias-afectadas-por-las-inundaciones-y-refuerzan-la-asistencia-municipal.
- **Rutas/servicios:** https://mopc.gov.py/servicios/estado-de-las-rutas/ · https://www.ande.gov.py/noticias.php?tipo_nota=trabajo_programado · https://www.essap.com.py/ · https://portal.essap.com.py/mapa-emergencia/ · https://www.asuncion.gov.py/feed/ · https://encarnacionnosune.com/api/emergencias/estadisticas.
- **Alertas:** https://www.meteorologia.gov.py/avisos · https://www.meteorologia.gov.py/boletin-especial/ · https://sen.gov.py/lluvias-y-rios/ · https://www.satsen.com.py/.
- **Guía:** https://dgvs.mspbs.gov.py/recomendaciones-ante-lluvias-y-tormentas-electricas · https://www.mspbs.gov.py/portal/36727/se-insta-a-reforzar-las-medidas-de-prevencion-ante-lluvias-intensas-e-inundaciones.html · https://www.paho.org/es/temas/preparacion-desastres-emergencias-salud · https://www.argentina.gob.ar/seguridad/emergencias/elnino.
- **Cuencas:** https://open-meteo.com/en/docs · https://www.meteorologia.gov.py/publicaciones/ · https://www.itaipu.gov.py/energia/embalse/hidrologia · https://hidroinformatica.itaipu.gov.py/docs/ · https://wis.senamhi.gob.bo/oapi/collections · https://portal.inmet.gov.br/servicos/esta%C3%A7%C3%B5es-autom%C3%A1ticas · https://dadosabertos.ana.gov.br/.
- **HOY:** https://www.hoy.com.py/feed.
