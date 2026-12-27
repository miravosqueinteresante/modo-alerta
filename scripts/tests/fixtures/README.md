# Fixtures reales del pipeline

Regla: **no inventar fixtures**. Cada archivo se captura desde la fuente pública en la fecha indicada y se documenta aquí (URL, fecha/hora America/Asuncion, notas). Si una fuente cambia, se actualiza el fixture y el parser en un PR; no se edita el fixture para “hacer pasar” un test.

**Privacidad:** los correos electrónicos y teléfonos de contacto que aparecían en el HTML/XML crudo se reemplazaron por `redaccion@example.invalid` y `(0000) 000-000` antes de versionar el fixture. El resto de la captura es real; el test `test_privacy.py` verifica que no queden correos sin redactar.

| Archivo | Fuente / URL | Capturado | Notas |
|---|---|---|---|
| `siaguapy_alertas_2026-12-27.html` | https://siaguapy.mades.gov.py/alertas-hidrologicas | 27/12/2026 | Tabla Río Paraguay: Concepción, Villeta, Asunción, Pilar (nivel + estado); tabla Tebicuary aparte. |
| `dmh_convencional_2026-12-27.html` | https://www.meteorologia.gov.py/nivel-rio/indexconvencional.php | 27/12/2026 | Tablas por río; Encarnación y Ciudad del Este con fecha 26/12/2026. |
| `sen_lluvias_2026-12-27.html` | https://sen.gov.py/lluvias-y-rios/ | 27/12/2026 | Corte diario; tabla única por ríos. |
| `open_meteo_asuncion_2026-12-27.json` | https://api.open-meteo.com/v1/forecast | 27/12/2026 | Asunción; `current=temperature_2m,weather_code`, `hourly=temperature_2m,precipitation`, `timezone=America/Asuncion`, `forecast_hours=25`. |
| `rss_abc_2026-12-27.xml` | https://www.abc.com.py/arc/outboundfeeds/rss/nacionales/ | 27/12/2026 | 100 items; respuesta ~1,6 MB. |
| `rss_lanacion_2026-12-27.xml` | https://www.lanacion.com.py/arc/outboundfeeds/rss/?outputType=xml | 27/12/2026 | Links `http://` que deben normalizarse a `https://` con allowlist. |
| `rss_npy_2026-12-27.xml` | https://www.npy.com.py/index.rss | 27/12/2026 | Incluye notas de crecida. |
| `rss_latribuna_2026-12-27.xml` | https://www.latribuna.com.py/arc/outboundfeeds/rss/ | 27/12/2026 | Incluye deportes (deben filtrarse). |
| `corpus_titulares.json` | Extraído de los 4 feeds anteriores | 27/12/2026 | ≥30 titulares reales etiquetados `crisis: true/false`. |
