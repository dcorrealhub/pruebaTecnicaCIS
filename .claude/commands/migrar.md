---
description: Migra un programa RPG a Java en tres etapas (especificar, generar, revisar) y se detiene para pedir aprobación en cada una
argument-hint: <PROGRAMA> [especificar|generar|revisar]
disable-model-invocation: true
---

Argumentos: `$ARGUMENTS` (programa y, opcional, la etapa por la que empezar; por defecto, `especificar`).

Si falta el programa o no existe su fuente en `legacy/`, dilo y termina.

## Regla de parada

Ejecuta **una sola etapa por turno**. Al terminarla, muestra su resultado, pide la aprobación y **termina el turno**. No adelantes trabajo de la siguiente.

- Solo cuenta una aprobación explícita de la persona, y vale solo para la etapa siguiente. Una pregunta, una duda o un comentario no aprueban nada: responde y vuelve a esperar.
- Al recibirla, anótala en `AI_LOG.md` antes de empezar la etapa siguiente.
- Si se pide empezar por `generar` o `revisar`, comprueba que la aprobación anterior conste en `AI_LOG.md`. Si no consta, pregunta y termina el turno.
- Ninguna etapa hace commit ni cambia una regla de negocio.

## Etapa 1: especificar

- **Si ya existe la spec del programa:** no la edites ni crees otros archivos. Contrasta cada regla con el RPG, su DDS, el documento funcional y los casos dorados. Reporta lo que coincide, lo que no y lo que falta, con las líneas de cada fuente.
- **Si no existe:** escríbela en `spec/`, con reglas numeradas y citas al RPG, modelo de datos, códigos, casos borde, contradicciones, criterios en Gherkin y preguntas al negocio.

**Parada 1:** resultado del contraste, preguntas abiertas y "¿Apruebas la spec para generar?".

## Etapa 2: generar

1. Presenta la lista de archivos que vas a crear o cambiar y qué regla cubre cada uno.
2. Genera el código y sus pruebas según la spec y `CLAUDE.md`, en cambios pequeños.
3. Ejecuta las pruebas y la skill `paridad-rpg`. No ajustes una prueba para que pase.

**Parada 2:** archivos, resultado real de las pruebas, casos que coinciden y difieren, lo que quedó sin probar y "¿Apruebas pasar a revisión?".

## Etapa 3: revisar

1. Invoca al subagente `revisor-paridad`. Dale el alcance, los archivos, el diff y la ruta de la evidencia, sin adelantarle tu opinión ni los problemas que ya conozcas.
2. Muestra su informe completo, aunque no estés de acuerdo. Tu opinión va aparte.
3. No corrijas nada todavía.

**Parada 3:** hallazgos, correcciones y commits propuestos, y "¿Qué corregimos y qué commits apruebas?". Si se corrige algo, vuelve a la etapa 2.
