---
description: Implementa una regla de la spec de punta a punta (spec → prueba → código → verify → paridad → revisión de seguridad)
argument-hint: <id de regla o caso borde, por ejemplo RN-05 o CB-09>
---

Implementa **$ARGUMENTS** siguiendo este flujo. No te saltes pasos y detente donde se indica.

1. **Especificación**
   - Lee `spec/spec.md` y extrae literalmente la regla $ARGUMENTS, las contradicciones relacionadas (C-xx) y los casos dorados que la ejercitan.
   - Si la regla es ambigua o choca con el código legado (`legacy/RETCES01.rpgle`), **detente** y muéstrame la duda antes de seguir.

2. **Plan**
   - Lista los archivos que vas a crear o modificar y en qué capa (domain / application / infrastructure).
   - Si son más de 3 archivos o hay una migración Flyway nueva, espera mi confirmación.

3. **Prueba primero**
   - Escribe pruebas unitarias de dominio nombradas con el id (`rnXX_...`), incluyendo los casos borde de la spec.
   - Ejecuta `cd service && mvn -B -q test` y confirma que **fallan por la razón correcta**.

4. **Implementación**
   - Implementa lo mínimo para que pasen, respetando `CLAUDE.md` (dominio sin framework, BigDecimal, Clock, SQL parametrizado).

5. **Verificación**
   - `cd service && mvn -B verify` en verde.
   - Usa la skill `paridad-golden` y revisa `reports/paridad.md`: no debe haber diferencias `NUEVA` ni `DEFECTO`.

6. **Revisión**
   - Invoca el subagente `revisor-seguridad` sobre los cambios. Si el veredicto es PEDIR CAMBIOS, corrige y repite desde el paso 5.

7. **Cierre**
   - Agrega a `AI_LOG.md` las decisiones tomadas y cualquier propuesta que se haya descartado.
   - Propón un mensaje de commit con prefijo `R3:` y **no hagas commit** hasta que yo lo apruebe.
