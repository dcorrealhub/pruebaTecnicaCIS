# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R2 | Opus dirige y delega: `explorador` y `verificador` en haiku, `implementador` y `revisor` en sonnet (modelo fijado en cada agente). | Reservar el contexto del modelo principal para planificar y revisar; el trabajo mecánico sale más barato en modelos menores. |
| R2 | Rama única de trabajo `candidato/alejandro-gomez`, commits con prefijo de reto; sin push hasta confirmar cómo se entrega. | El historial se evalúa; `main` queda intacto. |
| R2 | Hook de commits = secretos + prefijo `R1–R4` + sin `--no-verify`. No exige `mvn test`. | Rápido, sin depender de Maven; el CI cubre las pruebas. |
| R2 | Hook SessionEnd copia la transcripción a `sessions/`. | Entregable obligatorio fácil de olvidar. |
| R2 | Las transcripciones se sanean (`sanear.py`) antes de llegar a `sessions/`: correo, UUID de cuenta/organización, usuario del sistema, ramas de otros candidatos y cadenas con forma de secreto (aquí, solo las falsas de las pruebas del hook). El resto queda intacto. | La copia cruda de la sesión 1 traía esos datos y el remoto es compartido. |
| R2 | `paridad.py` escribe `reports/paridad-auto.md`, nunca `reports/paridad.md`. | `paridad.md` es entregable redactado a mano con cada diferencia explicada. |
| R2 | Se usó graphify (herramienta de terceros) solo para leer el repo; `graphify-out/` ignorado en git y fuera del arnés. | El arnés debe ser propio; graphify no forma parte de él. |
| R1 | Saltar festivos 2025–2027 aunque el legado no lo haga (tabla FES vencida en 2024): 195/200 fechas, 5 diferencias documentadas. | El código y el doc de negocio indican "día hábil, no festivo"; replicar la tabla vencida sería replicar un defecto. El README valora una diferencia explicada sobre una forzada. |
| R2 | Revisor con escala de severidad estricta y un hallazgo por defecto repetido. | Primera prueba contra el PR de auditoría marcó casi todo como "alta". Segunda prueba: 17 → 14 hallazgos (6 alta, 5 media, 3 baja); `double` agrupado en un solo hallazgo. |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R2 | Hook `pre-commit-guard.sh` (sonnet, 1.ª versión) leía el mensaje con `sed`. | Bloqueaba `git commit -am`, el uso de varios `-m` (validaba el último, no el asunto) y `--amend --no-edit`. | Probé cada comando contra el hook a mano; sonnet lo rehízo con `shlex` y repetí las pruebas. |
| R2 | `paridad.py` con `--out reports/paridad.md` por defecto y sin validar columnas. | Habría sobrescrito el entregable redactado a mano; con columnas erróneas imprimía `0/200` sin avisar. | Lo ejecuté contra el golden; ahora valida columnas (exit 2) y escribe `paridad-auto.md`. |
| R2 | Revisor (1.ª versión): 13 de 17 hallazgos con severidad "alta". | Infla la severidad y no deja priorizar. | Comprobé a mano los hallazgos graves en la rama del PR (SQL concatenado, credencial en `application-dev.yml`, PII en `log.info`, test `@Disabled`): eran reales; ajusté la escala. |
| R2 | haiku confirmó el esquema de hooks pero no leyó la sección de SessionEnd. | Campos de SessionEnd sin confirmar. | El hook de PreToolUse se disparó en vivo; SessionEnd se verifica al cerrar una sesión real. |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| — | Ninguna hasta ahora. Prompts y configuración de agentes (`.claude/agents/*.md`, `.claude/commands/migrar.md`, `CLAUDE.md`) sí se editaron a mano, lo que el README permite. | — |

## Prompts o patrones que funcionaron

- Pedir a cada subagente un reporte corto con resultados reales de pruebas, y re-ejecutar yo algunas para no fiarme del reporte.
- Probar el revisor contra el PR real antes de confiar en sus criterios.
- Fijar `model` en el frontmatter de cada agente en vez de depender de que el modelo principal lo recuerde.
