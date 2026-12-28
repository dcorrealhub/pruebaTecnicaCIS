# Instrucciones de GitHub Copilot

- Lee `AGENTS.md` antes de analizar o cambiar el repositorio; es la guía común para arquitectura, reglas del caso y seguridad.
- `spec/spec.md` es la especificación aprobada. Para caracterizar el comportamiento actual, contrasta con `legacy/RETCES01.rpgle` y `golden/casos.csv`; el CSV externo de festivos no reemplaza el calendario objetivo sin aprobación.
- Usa solo datos sintéticos. No incluyas credenciales, secretos, `.env` ni datos externos en respuestas, cambios o registros.
- Mantén las reglas de Reto 2 explícitas: Clean Architecture, CQRS, SOLID, dominio sin dependencias de framework, revisión humana y no commits/push sin autorización.
- No propongas cambiar resultados dorados sin identificar cada diferencia y su causa en `reports/paridad.md`.
- Para cambios en el servicio, recomienda `mvn -B -f service/pom.xml verify`; distingue siempre los comandos sugeridos de los ejecutados.
- Cuando revises, entrega hallazgos con severidad, ruta/línea, evidencia, impacto y corrección. No afirmes que corriste pruebas si no las ejecutaste.
