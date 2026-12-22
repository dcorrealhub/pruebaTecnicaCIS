---
description: Migra un programa RPG en tres fases (especificación, generación y revisión) y se detiene a pedir aprobación después de la especificación.
argument-hint: <programa>
disable-model-invocation: true
---

Migra el programa `$ARGUMENTS`. Si está vacío o no existe en `legacy/`, pregunta cuál y no sigas.

Lee `CLAUDE.md` y ejecuta las fases en orden.

## Fase 1: especificar

1. Lee completos el programa legado, su definición de archivo, el documento funcional, los casos dorados y los ADR.
2. Si no hay spec, créala en `spec/` con estado `Borrador`: reglas numeradas, modelo de datos, códigos de resultado, casos borde, contradicciones entre fuentes y criterios en Gherkin.
3. Si ya existe, contrástala con las fuentes. Si está correcta, no la cambies. Si hay que cambiarla, vuelve a `Borrador`.
4. En esta fase no modifiques `service/`.

## Alto obligatorio

Presenta en pocas líneas:

- reglas y contradicciones principales;
- paridad esperada y diferencias aceptadas;
- preguntas pendientes del negocio;
- archivos que vas a crear o cambiar en `service/`.

Pregunta con AskUserQuestion si aprueba la spec. Hazlo siempre, aunque ya diga `Aprobado`. Si no tienes esa herramienta, pregunta en texto y termina el turno.

- **Aprueba:** deja la spec en `Aprobado` y pasa a la fase 2.
- **Pide cambios:** aplícalos y vuelve a este alto.
- **No aprueba, o la respuesta no es clara:** termina sin tocar `service/`.

## Fase 2: generar

1. Genera de adentro hacia afuera: dominio, aplicación, infraestructura. Respeta las capas de `CLAUDE.md`.
2. Escribe las pruebas de cada regla junto con la regla, usando los ejemplos del Gherkin.
3. Escribe la prueba de paridad. Ejecuta todos los casos dorados y guarda la salida en un CSV dentro de `service/target/`.
4. Si la spec no responde una duda, detente y pregunta. No inventes reglas.

## Fase 3: revisar

1. Ejecuta `mvn -B verify` en `service/`.
2. Usa la skill `verificar-paridad`.
3. Usa el subagente `revisor-seguridad` con la lista de archivos nuevos y modificados.
4. Si algo falla o el veredicto es `RECHAZADO`, corrige y repite la fase completa. Máximo 2 repeticiones; después detente e informa.

## Cierre

Informa pruebas, paridad, veredicto, hallazgos abiertos y archivos cambiados. Reporta los fallos tal como ocurrieron. No hagas commit ni push: pide visto bueno.
