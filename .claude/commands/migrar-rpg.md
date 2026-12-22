---
description: Migra un programa RPG IV encadenando análisis, especificación, generación, paridad y revisión de seguridad, con paradas de aprobación
argument-hint: <programa, p. ej. RETCES01>
---

Migra el programa RPG `$ARGUMENTS` siguiendo esta cadena. Si no se indicó programa, o no existe en `legacy/`,
pregunta y no sigas.

Reglas para toda la cadena: respeta `CLAUDE.md`; **⏸ significa detenerte y esperar aprobación explícita**;
ante un paso que falle, detente y muestra la salida real; nunca hagas push ni merge.

1. **Análisis** — usa la skill `analisis-rpg`, primero solo con el código.
   ⏸ Muestra reglas, supuestos y ambigüedades.
2. **Contraste y verificación** — misma skill: documento, datos de referencia y golden.
   ⏸ Muestra contradicciones, decisiones D-xx propuestas y preguntas al negocio. No decidas por el negocio.
3. **Especificación** — escribe o actualiza `spec/spec.md`. Si ya existe y está aprobada, propón solo las
   diferencias.
   ⏸ Aprobación de la spec y del commit.
4. **Generación** — código y pruebas en `service/`, solo lo que la spec pide. Incluye la prueba de paridad.
   ⏸ Antes de escribir, muestra el plan de clases y pruebas.
5. **Compilación y pruebas** — `cd service && mvn -B verify` con JDK 21. No sigas con pruebas en rojo.
6. **Paridad** — usa la skill `paridad-golden`. No sigas si hay defectos.
7. **Revisión** — delega en el subagente `revisor-seguridad`, entregándole el diff y la lista de archivos.
   Con `RECHAZADO`, muestra los hallazgos y detente; no los corrijas sin aprobación. Tras corregir, repite
   desde el paso 5.
8. **Cierre** — resume paridad por modo, veredicto y pendientes.
   ⏸ Aprobación antes de cada commit (prefijo `R1:` a `R4:`). Anota en `AI_LOG.md` lo que hayas rechazado o
   corregido.

Si parte del trabajo ya existe (spec aprobada, servicio generado), di desde qué paso continúas y por qué.
