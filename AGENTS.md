# Guía de agentes — RETCES01

## Contexto y fuentes
- Este repositorio moderniza el programa ficticio `legacy/RETCES01.rpgle` como servicio Spring Boot 3 / Java 21.
- La especificación aprobada es `spec/spec.md`; léela antes de proponer o generar cambios.
- Para paridad actual, `golden/casos.csv` es el oráculo de 200 casos; el RPG explica cómo generalizarlo.
- `docs/reglas-negocio.md` y el CSV de festivos son referencias de intención, no sustituyen el comportamiento aprobado.
- Usa exclusivamente los datos sintéticos del repositorio.

## Arquitectura y estilo
- Aplica Clean Architecture, CQRS y SOLID. Mantén el dominio sin dependencias de Spring.
- Separa comandos y consultas; conserva puertos/adaptadores y las convenciones del esqueleto en `service/`.
- No añadas dependencias ni cambies contratos sin explicar necesidad e impacto.
- Mantén cálculos monetarios con precisión decimal explícita; no uses `double`/`float`.
- Usa nombres y comentarios en español cuando describan reglas de negocio.

## Reglas RETCES01 que no se deben cambiar por inferencia
- El objetivo predeterminado es reproducir RPG + casos dorados, incluidos truncamiento del 90%, diferencia año-mes para vivienda y calendario embebido.
- Conserva el orden de validación descrito en la especificación, los códigos del legado y la representación esperada por el CSV.
- No sustituyas automáticamente el saldo absoluto por saldo no negativo ni adoptes el calendario externo.
- Toda desviación de un caso dorado debe estar identificada y justificada en `reports/paridad.md`.
- Trata bordes no aprobados o pendientes de negocio como incertidumbre; no los presentes como política aprobada.

## Seguridad y límites
- No leas, copies, registres ni publiques secretos; usa variables de entorno y conserva `.env` fuera del control de versiones.
- No uses datos externos ni reales. No añadas credenciales, tokens ni valores sensibles a código, prompts o transcripciones.
- No cambies `legacy/`, `golden/` ni `spec/spec.md` sin autorización explícita.
- No hagas commits ni push salvo petición explícita.
- El código productivo y de pruebas de R3 debe generarse con la herramienta aprobada por la evaluación; documenta el uso de IA en `AI_LOG.md`.

## Verificación
- Desde la raíz del repo, ejecuta `mvn -B -f service/pom.xml verify`.
- Para revisar secretos preparados con Gitleaks, ejecuta `gitleaks git --staged --redact --config .gitleaks.toml`.
- Revisa `.github/workflows/ci.yml`; sus verificaciones son la referencia de CI.
- Para paridad, compara los 200 casos, informa total y detalla cada diferencia sin alterar el oráculo.
- Revisa los cambios con el subagente `parity-reviewer`; considera sus hallazgos, pero la decisión final es humana.
- Instrucciones de uso y limitaciones del arnés: `docs/agent-harness.md`.
