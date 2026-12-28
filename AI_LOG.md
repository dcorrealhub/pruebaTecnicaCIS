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
| R2 | Excepción exacta en `.gitleaks.toml` para `interleaved-thinking-2025-05-14`. | Nombre público de una función de la API que aparece en las transcripciones; daba 71 falsos positivos y tumbaba el CI. El resto de reglas sigue activo. |
| R2 | `sanear.py` admite una lista local sin versionar (`.claude/hooks/sanear.local`). | Nombres de terceros y fragmentos de identificadores que ningún patrón puede adivinar, sin escribirlos en el repositorio. |
| R3 | La paridad se ejecuta dos veces: sin festivos (200/200) y con el calendario real (195/200 + 5 conocidas). | Demuestra que los festivos son la única causa de las diferencias, en vez de solo afirmarlo. |
| R3 | Año fuera del calendario → 422, sin calcular. | Calcular solo con fines de semana repetiría el defecto del legado: una tabla vencida que nadie nota. |
| R3 | No se persisten saldo ni embargos. | La consulta no los necesita; menos datos sensibles guardados. |
| R3 | Se aceptaron los 5 hallazgos del `revisor` (1 media, 4 bajas): modelo de lectura separado, prueba intermitente, POST que guardaba y respondía 406, fechas numéricas aceptadas y log de error 500 sin diagnóstico. | Todos demostrables; el primero es una regla de `CLAUDE.md`. |
| R3 | Un `implementador` (sonnet) por paso, en secuencia: dominio, persistencia, API. Opus revisó cada diff y repitió las pruebas antes de cada commit. | Cada commit queda en verde y revisable por separado. |
| R4 | Pedir cambios en el PR de auditoría, tras ejecutarlo en local con datos inventados. | Solo leer el diff no muestra que la inyección permite escribir, que no se audita ninguna simulación ni que la migración choca con R3. |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R2 | Hook `pre-commit-guard.sh` (sonnet, 1.ª versión) leía el mensaje con `sed`. | Bloqueaba `git commit -am`, el uso de varios `-m` (validaba el último, no el asunto) y `--amend --no-edit`. | Probé cada comando contra el hook a mano; sonnet lo rehízo con `shlex` y repetí las pruebas. |
| R2 | `paridad.py` con `--out reports/paridad.md` por defecto y sin validar columnas. | Habría sobrescrito el entregable redactado a mano; con columnas erróneas imprimía `0/200` sin avisar. | Lo ejecuté contra el golden; ahora valida columnas (exit 2) y escribe `paridad-auto.md`. |
| R2 | Revisor (1.ª versión): 13 de 17 hallazgos con severidad "alta". | Infla la severidad y no deja priorizar. | Comprobé a mano los hallazgos graves en la rama del PR (SQL concatenado, credencial en `application-dev.yml`, PII en `log.info`, test `@Disabled`): eran reales; ajusté la escala. |
| R2 | haiku confirmó el esquema de hooks pero no leyó la sección de SessionEnd. | Campos de SessionEnd sin confirmar. | El hook de PreToolUse se disparó en vivo; SessionEnd se verifica al cerrar una sesión real. |
| R2 | `sanear.py` (Opus) reemplazaba sobre el JSON crudo. | En `\ncorreo@…` se comía la `n` del escape, el JSON quedaba inválido y el hook no guardó la sesión 2. | Reproduje el fallo con esa sesión; ahora sanea los textos decodificados, con ese caso en `--test`. Residuos y gitleaks revisados antes de subirla. |
| R3 | El plan inicial (Opus) daba por hecho que el entorno compilaba y no preveía qué hacer al terminar el calendario en 2027. | Había Java 11, sin Maven; y calcular fuera del calendario habría dado fechas erróneas en silencio. | Replanteé el plan antes de generar código; instalé JDK 21 y Maven verificando checksums y añadí la regla R-11. |
| R3 | `implementador` cerró la persistencia probando solo en H2 y reportó que no había Docker. | Docker ya estaba disponible, y H2 no garantiza que la migración funcione en PostgreSQL. | Ejecuté la migración y las pruebas del repositorio sobre PostgreSQL 16.16, y después la API completa con curl. |
| R3 | El `revisor` propuso `@JsonFormat(lenient = FALSE)` para rechazar fechas que no fueran texto. | No bastaba: el arreglo `[2026,3,10]` seguía dando 201. | `implementador` lo probó antes de adoptarlo; quedó un deserializador que solo acepta `AAAA-MM-DD`, con 6 casos de prueba. |
| R4 | El `revisor` afirmó que `motivo = x' OR '1'='1` vuelca la tabla por el `POST`, y propuso `NUMERIC(18,2)`. | El `POST` responde 500 sin datos; el legado usa 13 dígitos sin decimales. | Ejecuté la petición: la inyección funciona por `orden` (incluso modifica datos) y por `/total/{motivo}`. El tipo sale de `RETCESPF.dds`. |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| — | Ninguna hasta ahora. Prompts y configuración de agentes (`.claude/agents/*.md`, `.claude/commands/migrar.md`, `CLAUDE.md`) sí se editaron a mano, lo que el README permite. | — |

## Prompts o patrones que funcionaron

- Pedir a cada subagente un reporte corto con resultados reales de pruebas, y re-ejecutar yo algunas para no fiarme del reporte.
- Probar el revisor contra el PR real antes de confiar en sus criterios.
- Fijar `model` en el frontmatter de cada agente en vez de depender de que el modelo principal lo recuerde.
