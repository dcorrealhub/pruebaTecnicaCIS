# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Partí del commit `d52eb24` | `main` ya incluía los retos 1 y 2 de otro participante |
| R1 | Usé Claude (chat) como tutor y para redactar prompts; Claude Code hizo el análisis y los documentos | Es mi primera vez con estas herramientas y quería entender el porqué de cada paso, no solo ejecutarlo |
| R1 | Mantener la paridad de forma provisional: mandan el RPG y los casos dorados ([ADR 0001](docs/adr/0001-fuente-de-verdad.md)) | Primero se migra el proceso como funciona hoy; los cambios de reglas los aprueba el dueño del proceso |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Un script de más de 300 líneas que editaba `spec/spec.md` y lo comprobaba a la vez | No podía revisarlo. Pedí ediciones visibles y comprobaciones cortas de solo lectura | Revisé las diferencias antes de aceptarlas y consulté con el chat las que me generaban dudas |
| R1 | Su primer script de comparación cargó 0 festivos del RPG | No la rechacé yo: Claude Code detectó el fallo y lo corrigió. Ningún caso dorado lo habría detectado | Claude Code repitió la prueba con los 36 festivos: 200 de 200 casos, igual que antes |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno (R1) | – | El Reto 1 no incluyó código |

## Prompts o patrones que funcionaron

Los prompts del Reto 1 se prepararon con apoyo de Claude (chat).

- R1: pedir primero el análisis solo del RPG y su DDS, y después contrastarlo con el documento y los casos dorados.
- R1: exigir números de línea y separar lo demostrado de lo supuesto. Así pude verificar a mano las líneas 116, 123 y 164-176 del RPG.
