---
name: especificar-rpg
description: Extrae de un programa RPG (.rpgle, .dds) una especificación con reglas numeradas y trazadas a su línea, y la contrasta con documentos y casos dorados. Úsala antes de migrar un programa AS400 o cuando su especificación esté incompleta.
---

# Especificar un programa RPG

Produce o actualiza `spec/spec.md`. No escribe código de producción.

## Pasos

1. **Lee completo** el programa, sus archivos DDS, el documento funcional y los casos dorados. Los comentarios son pistas, no pruebas: el código manda sobre ellos.
2. **Sigue el flujo principal en orden** y anota cada salida posible. El orden de las validaciones es una regla.
3. **Revisa la lista de trampas** de abajo.
4. **Numera las reglas** (`RN-01`), cada una comprobable y con su origen (`RPG:123`).
5. **Contrasta con los casos dorados.** Simula las reglas contra todos los casos con un script temporal, fuera del repositorio. Luego cambia una regla a la vez por la versión del documento y anota qué casos se rompen.
6. **Marca lo que los casos dorados no cubren.** Es lectura de código, no comportamiento observado.
7. **Registra las contradicciones**: qué dice cada fuente, cuál manda y por qué.
8. **Prioriza las preguntas de negocio.** Una pregunta sirve si ninguna fuente la responde y su respuesta cambia lo que se construye.
9. **Lleva los defectos a un ADR.** Compara replicar y corregir, con los casos que rompe cada opción. Queda "propuesto" hasta que una persona lo acepte.

## Trampas de RPG

| Buscar | Por qué importa |
| --- | --- |
| Asignación a un campo `packed` con menos decimales | Trunca, salvo `eval(h)` o `%dech`, que redondean |
| Tamaño de campos intermedios | Puede perder decimales o desbordar antes del resultado final |
| `%abs`, `%rem`, `%div` | Cambian el signo o fallan con negativos |
| `%subdt` frente a `%diff` | Contar meses por partes de la fecha ignora el día |
| `<` frente a `<=` | Define si el borde entra o no |
| `**CTDATA` | Tablas dentro del programa que se desactualizan |
| `exsr` a una rutina con `return` | Termina el programa, no solo la rutina |
| Variables globales, `*inlr` | Con `*inlr = *off` conservan valores entre llamadas |
| Subrutinas sin invocar | Código muerto: se documenta, no se migra |
| `d'0001-01-01'`, `*loval`, blancos | Suelen significar "sin valor" |
| `monitor`, `%error`, indicadores | Muestran qué errores se controlan y cuáles tumban el programa |

## Resultado

`spec/spec.md` con alcance, precedencia de fuentes, reglas, modelo de datos, códigos y contrato, casos borde, contradicciones, criterios en Gherkin, preguntas y supuestos.

Termina resumiendo contradicciones, huecos y preguntas, y **espera la aprobación** antes de construir.
