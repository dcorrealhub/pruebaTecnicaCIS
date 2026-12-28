---
description: Migra o cambia una regla de negocio de punta a punta (spec, prueba, código, paridad y revisión)
argument-hint: RN-XX | descripción del cambio
disable-model-invocation: true
---

Aplica este cambio: **$ARGUMENTS**

Estado del repositorio:

!`git status --short --branch`

Sigue los pasos en orden. No empieces uno sin terminar el anterior y anuncia cada paso en una línea.

## 0. Entender

- Si no se indicó ningún cambio, pide la regla y detente.
- Identifica las reglas RN y políticas afectadas en `spec/spec.md`. Di en una o dos líneas qué cambia y qué no.
- Si el cambio es ambiguo, haz **una** pregunta y espera. Si es claro, continúa.
- Si basta con cambiar el valor de una política existente, dilo: no hace falta código nuevo.

## 1. Spec

- Actualiza la regla, los criterios de aceptación y, si cambian, las divergencias de la sección 8.
- Una regla nueva toma el siguiente ID libre. Los ID no se reutilizan.
- Si cambia una decisión del ADR, actualiza también el ADR.

## 2. Prueba primero

- Escribe pruebas unitarias con `@Tag("RN-XX")`: caso normal, límite exacto y rechazo.
- Ejecútalas y **comprueba que fallan por el motivo esperado**. Si pasan sin haber cambiado el código, la prueba no demuestra nada: corrígela. Excepción: la regla ya estaba implementada y solo faltaba su prueba; dilo.

## 3. Implementación

- Empieza por `domain` y toca las demás capas solo si el cambio lo exige.
- Respeta las capas, CQRS y las políticas de `CLAUDE.md`. Haz el cambio mínimo.
- Cita el ID de la regla en el Javadoc y refléjala en `reglasAplicadas`.

## 4. Suite y paridad

- Ejecuta `mvn -B verify` en `service/`: pruebas unitarias, paridad con políticas por defecto y paridad en modo legado.
- Usa la skill `paridad-rpg` para clasificar cualquier diferencia. Una diferencia no declarada se corrige en el código.
- Actualiza `reports/paridad.md` si cambió el resultado.

## 5. Revisión

- Invoca al subagente `revisor-paridad-arquitectura` con el objetivo y la lista completa de archivos cambiados.
- **Si responde `RECHAZADO`, el cambio no se cierra.** Corrige, repite el paso 4 y vuelve a revisar.
- Tras dos rechazos seguidos, detente y muestra los hallazgos a la persona.
- Si descartas un hallazgo por incorrecto, explica por qué y pide confirmación. No lo omitas en silencio.

## 6. Cierre

Solo con pruebas en verde y veredicto `APROBADO`:

- Registra en `AI_LOG.md` las decisiones y los rechazos relevantes.
- Resume: regla, archivos, pruebas, paridad (`N en paridad y M divergencias`) y veredicto.
- Propón el mensaje de commit con el prefijo del reto. **No hagas commit sin confirmación.**
