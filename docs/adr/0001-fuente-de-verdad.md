# ADR 0001: Fuente de verdad para migrar RETCES01

- **Estado:** aceptada, provisional hasta que responda el dueño del proceso
- **Fecha:** 2026-12-26

## Contexto

El RPG y los 200 casos dorados coinciden entre sí, pero contradicen al documento funcional o al calendario de festivos en cuatro puntos: embargos mayores que el saldo, festivos, redondeo y antigüedad. Los casos contienen la salida actual del legado, así que demuestran paridad, no que las reglas sean correctas.

## Decisión

1. En las cuatro contradicciones mandan, de forma provisional, el RPG y los casos dorados. Primero se migra el proceso como funciona hoy (AS-IS).
2. Los cambios de reglas los aprueba el dueño del proceso.
3. `golden/` y `legacy/` no se modifican. Si se aprueba un cambio, la diferencia se documenta con los IDs afectados.
4. La fecha de valoración de un rechazo es `null`, no `0001-01-01`.

## Alternativas descartadas

- **Que mande el documento funcional.** Cambiaría reglas sin aprobación. Además, su última revisión es de 2016 y omite `R04` y `R99`.
- **Decidir cada contradicción por separado ahora.** Mezclaría la migración con cambios de negocio y dificultaría saber el origen de cada diferencia.
- **Corregir los casos dorados.** Se perdería la evidencia de cómo funciona hoy el legado.

## Consecuencias

- La meta de paridad es 200 de 200 casos.
- Se conservan a sabiendas comportamientos que parecen defectos, como valorar en un festivo de 2025 o posterior.
- Una regla aprobada más adelante dejará diferencias esperadas frente a los casos dorados.

> **Riesgo conocido: no apto para producción.** El sistema aprueba dinero cuando los embargos superan el saldo (C034, C061, C170 y C188) y también cuando el saldo es negativo (sin caso dorado). Se reproduce solo por paridad. El servicio no debe salir a producción sin respuesta del negocio a la pregunta P1 de la [especificación](../../spec/spec.md#9-preguntas-al-negocio).
