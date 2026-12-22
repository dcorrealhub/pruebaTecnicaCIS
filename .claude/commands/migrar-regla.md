---
description: Migra una regla del RPG a Java encadenando especificación, pruebas, código, paridad y revisión de seguridad
argument-hint: "<regla o funcionalidad, por ejemplo: RN-05 antigüedad en vivienda>"
---

Migra o modifica esta regla: **$ARGUMENTS**

Si no se indicó ninguna, muestra las reglas de `spec/spec.md` que aún no tienen implementación y pregunta cuál. Sigue las fases en orden y no avances si la condición de salida no se cumple.

## 1. Especificación

1. Lee la regla en `spec/spec.md`, su origen en `legacy/`, `docs/reglas-negocio.md` y los casos dorados que la ejercitan.
2. Si falta o cambió, actualiza la especificación: regla, casos borde y criterio Gherkin.
3. Si aparece una contradicción sin decisión, mide su impacto en casos dorados, presenta las opciones con una recomendación y **detente hasta que la persona decida**.

Salida: la regla está especificada y no tiene contradicciones abiertas.

## 2. Pruebas

Usa la skill `paridad-rpg-java` para diseñar las pruebas unitarias: particiones, fronteras, precedencia y huecos del dorado. Ejecútalas y comprueba que fallan por la razón correcta.

Salida: pruebas en rojo que describen la regla.

## 3. Código

Escribe lo mínimo para pasarlas, respetando la arquitectura de `CLAUDE.md`: el dominio primero, luego la aplicación y al final la infraestructura. Refactoriza con las pruebas en verde.

Salida: `mvn -B verify` en verde desde `service/`.

## 4. Paridad

Ejecuta el comparador de la skill `paridad-rpg-java`. Una diferencia no documentada devuelve a la fase 3 si es un defecto, o a la fase 1 si requiere una decisión. Nunca edites `golden/` ni declares diferencias por tu cuenta.

Salida: el comparador termina con 0 y `reports/paridad.md` está actualizado. Si la prueba de paridad completa aún no es posible porque faltan reglas, dilo e informa solo los casos que ya aplican.

## 5. Revisión

Lanza el subagente `revisor-seguridad` sobre el diff. Dale el alcance, no tus conclusiones. Verifica cada hallazgo, corrige los válidos y repite las fases 3 y 4. Si tras dos rondas sigue en RECHAZAR, detente y pide ayuda.

Salida: el veredicto no es RECHAZAR.

## 6. Cierre

Resume qué cambió, pruebas y paridad con números reales, hallazgos corregidos y descartados, y preguntas abiertas. Registra en `AI_LOG.md` las decisiones y las salidas rechazadas.

Propón commits pequeños con el prefijo del reto y espera aprobación antes de crearlos.
