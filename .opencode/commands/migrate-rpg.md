---
description: Caracteriza, genera y revisa una migración RPG a Java con paridad
agent: build
---

Ejecuta el flujo RPG → Java solicitado por el usuario: $ARGUMENTS

Carga y sigue la skill `rpg-java-parity`. Trabaja solo en el alcance autorizado. No hagas commits ni push.

1. **Caracterización y especificación:** lee `AGENTS.md`, `spec/spec.md` y fuentes primarias pertinentes. Resume reglas y decisiones no resueltas antes de generar cambios. Si falta aprobación para una decisión de negocio, pregunta y detente en ese punto.
2. **Generación:** solo después de confirmar el alcance, modifica el código productivo/de pruebas autorizado. Mantén la arquitectura y genera pruebas que cubran reglas, bordes y casos dorados. No cambies `legacy/`, `golden/` ni la especificación aprobada.
3. **Verificación:** ejecuta `mvn -B -f service/pom.xml verify` cuando el cambio corresponda al servicio. Para paridad, compara todas las filas de `golden/casos.csv`; registra cada discrepancia en `reports/paridad.md`.
4. **Revisión:** antes de delegar, recoge el diff de cambios preparados y no preparados con `git diff HEAD --no-ext-diff --unified=60 -- . ':!.env' ':!.env.*' ':!**/.env' ':!**/.env.*'`. Recoge también los archivos sin seguimiento con `git ls-files --others --exclude-standard -- . ':!.env' ':!.env.*' ':!**/.env' ':!**/.env.*'`; no incluyas rutas `.env`/`.env.*` ni su contenido. Si el diff contiene cualquier otro valor sensible, redáctalo y avisa al revisor. Incluye el diff pertinente en el prompt del subagente `parity-reviewer`; pide que lea los archivos nuevos mediante sus herramientas de lectura. Si el diff es muy grande, entrégalo por grupos de rutas. Resume por separado hallazgos aceptados, descartados y pendientes; no escondas diferencias ni bloqueos.

Si una fase no puede completarse, informa qué quedó pendiente y la evidencia disponible; no declares éxito parcial como validación completa.
