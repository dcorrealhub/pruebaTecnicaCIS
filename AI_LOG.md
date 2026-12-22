# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | El servicio replica el legado y sus defectos se reportan como deuda técnica en `reports/paridad.md` | Corregirlos es una decisión de negocio posterior a la migración (ADR 0001) |
| R1 | `R01` a `R04` responden 201 y se guardan; no son errores HTTP | El legado también los graba como resultado |
| R1 | El `POST` devuelve solo el `id`; el resultado se lee con el `GET` | Separación CQRS |
| R2 | El subagente revisor se enfoca solo en seguridad OWASP | Un foco claro da criterios de rechazo verificables; arquitectura y paridad se cubren con `CLAUDE.md` y la skill |
| R2 | El hook bloquea secretos y cambios en `golden/`, pero no ejecuta las pruebas | La compilación completa tardó casi 2 minutos; en cada commit invitaría a saltarse el hook. Las pruebas las exige el CI |
| R2 | El mismo control corre en Claude Code y en Git | Los commits también se hacen a mano desde la terminal |
| R3 | Pruebas primero: las reglas quedaron sin implementar hasta ver fallar las pruebas por esa razón | Demuestra que las pruebas detectan la ausencia de las reglas |
| R3 | La tabla de festivos se extrajo del RPG con un comando y una prueba la compara con el programa | Transcribir 36 fechas a mano invita a errores |
| R3 | Dominio y aplicación no usan anotaciones de Spring; se ensamblan en `SimulacionConfiguration` | `ArquitecturaTest` impide que entren dependencias externas |
| R4 | Pedir cambios en el PR de auditoría, sin rechazarlo de forma definitiva | La necesidad es válida, pero hay dos hallazgos críticos y no audita simulaciones (`reviews/pr-auditoria.md`) |
| R4 | Dos lecturas independientes del PR antes de compararlas | Evita que el revisor solo confirme lo que ya se pensaba |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| Arranque | Afirmó que el esqueleto no tenía clase principal y que `mvn verify` fallaría | Era falso: su búsqueda de archivos estaba limitada en profundidad | `mvn -B verify` pasó con 1 prueba en verde |
| R1 | Especificación con tres defectos corregidos (embargo, antigüedad y festivos), hecha a petición mía | Cambié de criterio: la migración no debe cambiar reglas de negocio; quedan como deuda técnica | Cruce de `golden/casos.csv`: las correcciones cambiaban 14 de los 200 casos |
| R3 | Validar los montos solo con `@Digits` | `revisor-seguridad` advirtió que `1E2147483647` evadía la validación | Una prueba nueva dio 500 en 5 casos; con `@DecimalMax` y `@DecimalMin` responde 400 |
| R4 | Tratar la prueba desactivada del PR como un hallazgo medio de seguridad | El problema de fondo es sumar dinero con `double`; se unió a ese hallazgo como alto | Lectura de `ConsultarAuditoriaHandlerTest`: la prueba falla por 0,1 + 0,2 |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno | No hubo correcciones manuales | Todo el código de producción y de pruebas salió de Claude Code |

En `sessions/` se corrigieron con Claude Code la ortografía de los mensajes y los títulos, sin cambiar decisiones.
Las transcripciones omiten las salidas de herramientas y los datos personales.

## Prompts o patrones que funcionaron

- Pedirle al revisor el alcance y no la opinión del autor: encontró un caso que las pruebas no cubrían.
- Convertir cada hallazgo de la IA en una prueba que falle antes de corregirlo.
