# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

> Contexto: en este equipo no tengo Claude Code instalado. Trabajé con Claude (chat), le pasé el código y los archivos del repo, y ejecuté y verifiqué localmente todo lo que propuso.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Antes de escribir la spec, la IA modeló la lógica del RPG y la corrió contra los 200 casos dorados: 200/200 con el código y 167/200 con el documento funcional | Para saber qué fuente manda con evidencia y no por opinión |
| R1 | Código + casos dorados mandan; se corrigen solo `%abs` en embargos (C-01) y festivos vencidos (C-04) | El propio código muestra que no fueron decisiones de negocio: un parche contra la caída MCH1210 y una tabla que termina en 2024 |
| R1 | Se mantienen el truncamiento (C-02) y los meses de calendario (C-03), y se llevan como pregunta al panel | Es el comportamiento de producción; cambiarlo sin aval altera 26 resultados |
| R2 | Subagente enfocado en seguridad, no en paridad | La paridad ya la cubre una prueba automática (skill); la seguridad requiere criterio |
| R2 | Dos hooks: uno bloquea commits con secretos o pruebas en rojo y el otro bloquea ediciones a `legacy/`, `golden/` y `.env` | Si el agente "arregla" un caso dorado, la paridad deja de demostrar algo |
| R2 | Probé los hooks a mano con 4 casos (bloqueo de evidencia, bloqueo de secretos y dos permitidos) y validé el JSON de `settings.json` | Verificar que el arnés bloquea de verdad antes de confiar en él |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| | | | |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| `CLAUDE.md`, `.claude/` | Moví los archivos de la carpeta `reto2-arnes/` a la raíz del repo | Error mío al descomprimir; Claude Code solo lee `CLAUDE.md` y `.claude/` desde la raíz |

## Prompts o patrones que funcionaron

- Pedirle a la IA que **ejecute** la lógica legada contra los casos dorados, en vez de solo leer el código. Así salieron contradicciones que en el documento no se ven (truncamiento, `%abs`, festivos).
- Exigir para cada contradicción: casos afectados, qué fuente manda y por qué.
- Probar cada hook con un caso que debe bloquear y otro que debe permitir.



## Evidencias de ejecución (R3)

Servicio corriendo contra PostgreSQL 15 local, con las migraciones Flyway V1–V3 aplicadas.

**GET por id** (lado de consulta de CQRS, leyendo de la base de datos):
![GET por id](reports/evidencias/03-get-por-id.png)

![Health](reports/evidencias/04-health.png)

**Decisiones D-01 y D-02 en vivo**: C034 → R03 (el legado lo aprobaba con embargos > saldo) y C030 → valoración 2026-06-30 (el legado valoraba en el festivo del 29):
![C034 y C030](reports/evidencias/05-c034-c030.png)