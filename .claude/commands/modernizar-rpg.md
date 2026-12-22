---
description: Encadena especificación, generación de código y revisión de paridad para modernizar un programa RPG legado a un microservicio Java (Clean Architecture + CQRS), dejando evidencia en spec/, service/ y reports/.
argument-hint: [nombre-programa-legado] (opcional, por defecto RETCES01)
---

Vas a ejecutar el ciclo completo de modernización RPG → Java para el programa
`$ARGUMENTS` (si no se indica, usa `RETCES01`). Sigue estas fases en orden; no saltes
ninguna ni la des por completada sin el entregable correspondiente.

## Fase 1 — Especificar

1. Lee el programa legado en `legacy/` completo, el documento funcional en `docs/`, y
   el archivo de casos dorados en `golden/`.
2. Si `spec/spec.md` no existe o quedó desactualizado frente al código actual, créalo o
   actualízalo con: reglas numeradas, modelo de datos, códigos de resultado, casos borde
   y criterios de aceptación en Gherkin.
3. Marca explícitamente cualquier contradicción entre el RPG, el documento funcional y los
   casos dorados, indicando cuál fuente manda (por defecto: comportamiento real del legado
   > evidencia de casos dorados > documento funcional) y por qué.
4. Si encuentras una ambigüedad que no puedes resolver con las fuentes disponibles,
   pregúntame antes de asumir — no inventes una regla de negocio.

## Fase 2 — Generar

5. Implementa o actualiza el microservicio en `service/` siguiendo estrictamente
   `CLAUDE.md`: dominio sin dependencias de framework, separación CQRS entre
   `application/command` y `application/query`, puertos en `domain/port` con sus
   adaptadores en `infrastructure/`.
6. Genera las pruebas unitarias correspondientes a la lógica nueva o modificada.
7. No toques el archivo de casos dorados (`golden/casos.csv`) bajo ninguna circunstancia.

## Fase 3 — Verificar paridad

8. Usa la skill `verificar-paridad-rpg` para ejecutar los 200 casos dorados contra el
   servicio y generar o actualizar `reports/paridad.md` con el resultado real de la
   ejecución (no un resumen aproximado).

## Fase 4 — Revisar

9. Invoca al subagente `revisor-paridad` para que audite la implementación y el reporte
   de paridad con sus criterios explícitos de rechazo.
10. Si el subagente encuentra hallazgos, corrígelos y vuelve a ejecutar la Fase 3 antes
    de darlo por cerrado.
11. Cierra con un resumen breve: qué fase quedó pendiente (si alguna), el porcentaje de
    paridad final, y el veredicto del subagente revisor.
