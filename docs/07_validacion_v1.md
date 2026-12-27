# Validación privada v1 — Modo Alerta

**Fecha:** 27/12/2026  
**Naturaleza:** validación informal con 3–5 amigos cercanos. **No bloquea** el tag técnico `v1.0.0`; sirve para decidir mejoras de v1.1.  
**Privacidad:** sin analytics, sin cuentas, sin datos personales en este documento; usar códigos A–E.

---

## 1. Preparación

1. Release candidate instalado y verificado según [`06_release_y_distribucion.md`](06_release_y_distribucion.md).
2. Snapshot publicado y app probada en un dispositivo propio (modo avión incluido).
3. Mensaje de invitación por WhatsApp con:
   - link al APK de GitHub Releases y SHA-256,
   - pasos de instalación (Android 8.0+, permitir apps desconocidas),
   - aviso “No es una alerta oficial; es un tablero personal de consulta”,
   - las 3 preguntas.

## 2. Checklist técnico previo (lo hace el autor)

- [ ] Instalación limpia en dispositivo real Android 8.0+.
- [ ] Se muestran las 6 ubicaciones; Asunción/Concepción/Villeta/Pilar con estado SIAGUAPY; Encarnación/Ciudad del Este con “Sin dato” en estado.
- [ ] Nivel/estado y tendencia muestran fuente y fecha propias.
- [ ] Clima muestra lluvia 3 h/24 h y máx/mín; si el pronóstico venció, muestra “Pronóstico vencido”.
- [ ] Modo avión: muestra caché o respaldo con banda de origen y antigüedad; no crashea.
- [ ] Pull-to-refresh y botón de refresco funcionan.
- [ ] “Titulares de la crisis”: hasta 3 en inicio, “Ver más” solo si hay >3, lista 0–8, links abren navegador; con 0 items muestra “Sin noticias por ahora”.
- [ ] Aviso “No es alerta oficial” y enlaces a DMH/SEN visibles.
- [ ] TalkBack: iconos y estados tienen descripción; foco lógico.
- [ ] Fuente del sistema al 200 %: no se cortan nivel, estado ni fuente.
- [ ] Contraste y objetivos táctiles ≥ 48 dp; edge-to-edge sin contenido tapado.
- [ ] No pide ubicación, cuentas ni permisos distintos de Internet.

## 3. Preguntas para amigos (exactas)

Enviar por WhatsApp junto al APK:

1. **En una escala de 1 a 5, ¿qué tan claro te resultó el estado del río (nivel, tendencia y estado oficial)?** (1 = nada claro, 5 = muy claro)
2. **Viendo la fuente y la hora de cada dato, ¿confiarías en la información?** (Sí / No / No estoy seguro)
3. **¿La abrirías durante una crecida o temporada de lluvias?** (Sí / No / Tal vez)

Comentario abierto opcional: “¿Qué cambiarías o qué te faltó?”

## 4. Registro de respuestas

| Código | ¿Instaló sin ayuda? (Sí/No) | P1 (1–5) | P2 (Sí/No/No sé) | P3 (Sí/No/Tal vez) | Comentario breve |
|---|---|---:|---|---|---|
| A | | | | | |
| B | | | | | |
| C | | | | | |
| D | | | | | |
| E | | | | | |

No registrar nombres, teléfonos ni capturas con datos personales.

## 5. Criterios go/no-go

**Go técnico (bloqueante para `v1.0.0`):**

- [ ] CI verde y release firmado con checklist de `06_release_y_distribucion.md` completo.
- [ ] Snapshot publicado verificado y fallback embebido actualizado.
- [ ] Checklist técnico de §2 completo o con defectos menores documentados.

**Objetivo de validación (no bloqueante):**

- [ ] Al menos 3 de 5 instalaron sin ayuda.
- [ ] Al menos 2 respondieron 4–5 en P1.
- [ ] Al menos 2 respondieron “Sí” en P2.
- [ ] Al menos 2 respondieron “Sí” en P3.
- [ ] Al menos 2 respondieron las 3 preguntas.

## 6. Cierre

- **Fecha de evaluación:**
- **Versión evaluada (versionCode / versionName):**
- **Resultado:** go / go con observaciones / no-go técnico
- **Resumen de respuestas:**
- **Mejoras propuestas para v1.1 (máximo 5):**
  1.
  2.
  3.

> Si no se alcanza el objetivo de validación, se registra igualmente el resultado y se priorizan mejoras; el MVP privado y su tag técnico no se borran.
