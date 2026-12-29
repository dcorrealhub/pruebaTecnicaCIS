---
description: Migra una o varias reglas del legado encadenando especificación, generación, paridad y revisión
argument-hint: RN-05 | RN-04 a RN-08
---

Migra al microservicio estas reglas de `spec/spec.md`: **$ARGUMENTS**

Si no se indicó ninguna regla o alguna no existe en la especificación, muestra las disponibles y detente.

Cada fase tiene una condición de salida. Si no se cumple, detente y explica el motivo: no pases a la siguiente.

## 1. Especificación

- Lee la regla, sus casos borde (sección 7), sus criterios Gherkin (sección 9) y las líneas citadas del RPG.
- Confirma que la especificación describe lo que hace el RPG. Si difieren, propón corregir la especificación y espera la respuesta.
- Consulta el catálogo de mejoras de la skill `paridad-rpg` e indica cuáles afectan a estas reglas. No vuelvas a analizarlas.
- **Salida:** un resumen de entradas, resultado, límites, casos borde y mejoras relacionadas de cada regla.

## 2. Generación

- Aplica la skill `paridad-rpg` y las reglas de arquitectura de `CLAUDE.md`.
- Escribe primero las pruebas unitarias, con el identificador de la regla, y comprueba que fallan. Después escribe el código mínimo que las hace pasar.
- No agregues comportamiento que la especificación no pida, ni implementes las mejoras M1 a M6: márcalas en el código con `MEJORA Mx` y fija el comportamiento actual con una prueba `mejora-Mx`.
- Si el cambio toca un endpoint, aplica los permisos de la sección 11 de la especificación y prueba también los perfiles que deben ser rechazados.
- **Salida:** `cd service && mvn -B verify` termina sin errores.

## 3. Paridad

- Si el flujo completo ya está implementado, ejecuta la prueba de paridad y el comparador de la skill.
- Si todavía faltan reglas, indica cuáles e identifica los casos dorados que ya se pueden comprobar.
- **Salida:** 200 de 200, o la lista de reglas que impiden medirlo.

## 4. Revisión

- Lanza en paralelo los subagentes `revisor-paridad` y `revisor-seguridad` sobre el cambio.
- Corrige los hallazgos bloqueantes y altos que confirmes, y repite las fases 2 a 4. Máximo dos rondas; si persisten, detente y consulta.
- Si descartas un hallazgo, explica la razón con evidencia.
- **Salida:** ambos veredictos en APROBADO.

## 5. Cierre

- Registra en `AI_LOG.md` las decisiones y los hallazgos descartados.
- Muestra archivos modificados, pruebas ejecutadas, paridad y veredictos.
- Propón el commit con prefijo `R3:` y espera autorización. No hagas push.
