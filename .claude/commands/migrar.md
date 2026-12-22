---
description: Encadena especificación, construcción, paridad y revisión de un programa RPG, con una pausa para aprobar en cada etapa
argument-hint: <programa.rpgle | RN-nn | descripción del cambio>
---

Trabaja sobre: **$ARGUMENTS**

Si no hay argumento, pregunta qué programa o cambio se va a trabajar y no hagas nada más.

Sigue las etapas en orden. En cada **pausa**, muestra el resultado y espera un "adelante". No hagas commits si la persona no los pide.

## 1. Especificar

Usa la skill `especificar-rpg`. Si ya existe `spec/spec.md`, actualiza solo lo que cambia.

Si hay que elegir entre alternativas, regístralas en un ADR en `docs/adr/` con estado "propuesto". Solo la persona las acepta.

Lanza el agente `revisor-negocio` para contrastar la especificación con las fuentes y evaluar las preguntas abiertas. Comprueba sus hallazgos antes de aceptarlos.

**Pausa:** reglas nuevas o modificadas, contradicciones, preguntas, supuestos y decisiones por aceptar.

## 2. Construir

Usa la skill `construir-servicio` sobre las reglas aprobadas. Las pruebas van primero.

Continúa solo si la verificación completa de `CLAUDE.md` está en verde. Si falla, informa el error; no relajes la prueba.

## 3. Verificar paridad

Usa la skill `verificar-paridad` y actualiza `reports/paridad.md`.

**Pausa:** coincidencias por campo y explicación de cada diferencia.

## 4. Revisar

Lanza en paralelo los agentes `revisor-paridad-arquitectura` y `revisor-seguridad` sobre los cambios frente a `main`, incluidos los que no tienen commit. Dales el alcance, no tus conclusiones.

Comprueba cada hallazgo en su línea antes de aceptarlo. Con un `RECHAZAR` confirmado, corrige y repite desde la etapa 2. Tras dos rechazos seguidos, detente y consulta.

**Pausa:** veredictos, hallazgos aceptados y hallazgos descartados con su motivo.

## 5. Cerrar

- Registra la petición en `AI_LOG.md`.
- Propón los commits, pequeños y con el formato de `CLAUDE.md`.
- Resume qué quedó verificado y qué no.
