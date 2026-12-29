# AI_LOG — bitácora de trabajo con IA

## Diagnóstico final de CI — Detección de secretos

Después de publicar los entregables R1 a R4 en la rama
`entrega/keiver31`, el control de detección de secretos
de GitHub Actions continuó reportando fallos.

Para determinar si correspondían a mis cambios,
ejecuté:

gitleaks git . --log-opts="origin/main..HEAD" --config .gitleaks.toml --redact --verbose

Resultado:

| Validación | Resultado |
| --- | --- |
| Commits propios analizados | 8 |
| Información escaneada | 2,03 MB |
| Hallazgos | 0 |
| Código de salida | 0 |

La revisión de la ejecución 52419856442 de GitHub
Actions mostró hallazgos asociados al commit
histórico 6554d619, fuera del rango de commits
de mi entrega.

Verifiqué mediante git rev-list que dicho commit
no pertenece a los ocho commits analizados.

### Decisión

No modificar el historial compartido, eliminar
archivos ajenos ni desactivar los controles de
seguridad para conseguir un pipeline en verde.

Los commits de mi entrega pasan el escaneo local
de secretos dentro del alcance indicado.

El control remoto presenta hallazgos históricos
cuya gestión corresponde al responsable del
repositorio.

Se deja esta evidencia para conocimiento del
líder técnico.



## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Utilizar OpenCode con GPT-6 Luna en esfuerzo High. | Para realizar la ingeniería inversa y elaborar la especificación funcional. |
| R1 | Utilizar GitHub Copilot como revisor independiente. | Para contrastar la especificación con las fuentes originales e identificar posibles inconsistencias. |
| R1 | Realizar una segunda revisión después del refinamiento. | Para comprobar si se atendieron las observaciones de la primera revisión. |
| R1 | Registrar los puntos pendientes de validación. | Para evitar perder su trazabilidad durante la implementación del servicio. |


## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R4 | Considerar la migración V2 como duplicada en el PR. | La otra migración V2 pertenece a mi rama de entrega, no a la rama base del PR. | Comparé las migraciones de origin/main y HEAD mediante git ls-tree. |
| R2 | Mantener el escaneo de secretos mediante stdin. | El análisis de cambios preparados conserva el contexto de los archivos y evita considerar líneas eliminadas. | Se comprobó la detección de un canario sintético mediante gitleaks git --staged. |

## Correcciones manuales al código

No se realizaron correcciones manuales al código durante R1.

## Prompts o patrones que funcionaron

- Solicitar primero un plan de trabajo antes de generar archivos.
- Limitar el alcance de los cambios a la especificación.
- Revisar el resultado con un agente diferente.
- Solicitar evidencias y referencias a las fuentes originales.

## Pendientes identificados

- Ampliar la cobertura de pruebas del calendario.
- Precisar la justificación de prevalencia de las fuentes.
- Aclarar el alcance de las validaciones de entrada.

## Herramientas de apoyo

- OpenCode: análisis y generación de especificaciones.
- GitHub Copilot: revisión independiente.
- ChatGPT: orientación externa sobre el procedimiento y la documentación.
- Git: control de cambios.

## R2 — Arnés OpenCode y GitHub Copilot

| Decisión / validación | Resultado |
| --- | --- |
| Usar `AGENTS.md` como instrucciones compartidas y mantener perfiles nativos separados por herramienta. | OpenCode usa `.opencode/`; Copilot usa `.github/`. No se copió una configuración de terceros. |
| Priorizar revisión de paridad con un subagente OpenCode de solo lectura. | `parity-reviewer` niega edición, shell y grep. El acceso a `.env` y `.env.*` se deniega; `.env.example` conserva lectura permitida. |
| Añadir un comando por fases y skill reusable RPG → Java. | `/migrate-rpg` guía caracterización, generación aprobada, pruebas y revisión; excluye `.env*`, pasa el diff al subagente y pide leer fuentes nuevas; no ejecuta commits ni push. |
| Añadir hook local pre-commit para secretos y pruebas. | El hook bloquea cambios de `service/` que no coinciden con el índice y archivos de servicio sin seguimiento; usa `gitleaks git --staged --redact --config .gitleaks.toml` y `mvn verify`. `.gitleaks.toml` extiende las reglas default y agrega contraseñas comunes, con excepción exacta del placeholder en `.env.example`; CI usa la misma configuración. |
| Limitar la validación de Copilot a lo disponible en el entorno R2. | El CLI de Copilot no está instalado y la extensión GitHub Copilot no aparece en VS Code; por eso no se pudo ejecutar el perfil R2. Esto no permite concluir que Copilot no se usara en R1; el informe de revisión adjunto señala que sí se usó entonces. No se consultó otra sesión/archivo para esta corrección. |
| Documentar la divergencia con la rúbrica Claude Code. | El README exige `CLAUDE.md` y `.claude/`; el arnés R2 usa formatos nativos OpenCode/Copilot y no equivale a esos componentes. |

No se modificó código productivo ni de pruebas de `service/`; tampoco `legacy/`, `golden/` o `spec/spec.md`. No se realizaron commits ni push.

### Disposición de hallazgos de la revisión

| Hallazgo | Disposición | Evidencia |
| --- | --- | --- |
| A1 | Aceptado y corregido. | OpenCode denegó `read` sobre un `.env` sintético de prueba; `grep` quedó excluido del agente porque el permiso por ruta no impidió el acceso durante la prueba. `.env.example` permanece exceptuado para lectura. |
| A2 | Aceptado y corregido. | En un repositorio fixture, el hook bloqueó un cambio de `service/` no preparado y un archivo de servicio sin seguimiento antes de Maven; el camino limpio invocó un stub Maven. No se tocó el `service/` del proyecto. |
| A3 | Aceptado y corregido. | Gitleaks 8.30.1 default no detectaba cinco formas sintéticas; `gitleaks detect --config .gitleaks.toml` reportó las cinco líneas sintéticas y permitió solo el placeholder en `.env.example`. El hook encontró esas cinco más un AWS sintético (6 hallazgos) y devolvió exit 1. CI referencia la misma configuración; no se ejecutó en GitHub. |
| M1 | Aceptado y corregido en instrucciones. | `/migrate-rpg` obtiene staged/unstaged diff con pathspecs de exclusión `.env*`, omite esas rutas también de la lista de no seguimiento, incorpora el diff al prompt y señala que lea archivos nuevos. No se ejecutó una delegación completa tras el cambio. |
| M2 | Aceptado; corregido el diagnóstico previo. | `gitleaks git --staged` devolvió exit 1 para un AWS key sintético preparado; un reporte JSON de otro canario staged conservó `src/synthetic.yml` sin exponer el valor. `0 commits scanned` no prueba que el índice se ignore; el valor AWS de ejemplo anterior estaba allowlisted. Se retiró el pipe a `stdin`, que perdía contexto de ruta y podía escanear líneas eliminadas. |
| M3 | Aceptado y corregido. | `git ls-files --stage .githooks/pre-commit` informa modo `100755`; `bash -n` y la invocación por Git for Windows/Git Bash pasaron. Solo ese hook está staged para registrar el bit ejecutable; no hay commit. |
| M4 / M5 | No corregidos; fuera del alcance autorizado. | El comando sigue orientado a RETCES01 y no se añadió un comparador ejecutable de golden; no forman parte de A1/A2/A3/M1/M2/M3. |
| M6 | Descartado como afirmación general; limitación R2 mantenida. | El informe adjunto indica uso de Copilot en R1; no se consultó el archivo de esa sesión. En este entorno el CLI de Copilot no está instalado y la extensión no está disponible para probar R2. |
| A4 / C1 | Pendientes por alcance y restricción explícita. | `sessions/R2_validation.md` es un resumen, no transcripción completa. No se hicieron commits, aunque la revisión los pedía, por instrucción expresa del usuario. |
| Observaciones bajas | No abordadas; fuera del alcance autorizado. | No se modificó el diseño más allá de los seis hallazgos permitidos. |

### Limitaciones de esta corrección

- No se repitió Maven real porque escribe bajo `service/`; el flujo de hook se verificó con un ejecutable Maven simulado en un repo fixture. La prueba Maven real previa sigue registrada en `sessions/R2_validation.md`.
- No se creó un commit de prueba para comprobar la eliminación de un secreto ya presente en HEAD.
- Copilot runtime, CI de GitHub, generación completa con `/migrate-rpg` y transcripciones completas siguen pendientes.

### Cierre definitivo de R2

- GitHub Copilot realizó una segunda revisión y emitió APPROVE
  sobre los seis hallazgos priorizados.
- Se ejecutó nuevamente Maven de forma local, con BUILD SUCCESS.
- Se exportaron las transcripciones de OpenCode y Copilot.
- Se sanearon los valores sensibles detectados en las transcripciones,
  conservando las evidencias de las validaciones.
- R2 quedó versionado en el commit de44920.
- No se realizaron modificaciones manuales al código Java.

Las validaciones pendientes corresponden a la ejecución del
perfil personalizado de Copilot, la ejecución integral del
comando de migración y la CI remota.

## R3 — Microservicio y paridad RETCES01

| Decisión / validación | Resultado |
| --- | --- |
| Seguir `.opencode/commands/migrate-rpg.md` y la skill `.opencode/skills/rpg-java-parity/SKILL.md`. | Se caracterizaron README, spec, RPG, DDS, documento funcional, calendario y oráculo antes de generar código. |
| Mantener las reglas de paridad aprobadas. | Se implementaron prioridades RPG, `abs(saldo - embargos)`, truncamiento decimal, antigüedad año-mes y calendario embebido. `legacy/`, `golden/` y `spec/spec.md` no se modificaron. |
| Separar arquitectura y persistencia. | Dominio Java puro, command/query handlers, puertos separados, adaptadores REST/JDBC y esquema Flyway V2; se reutilizaron dependencias existentes. |
| Diferenciar errores estructurales y resultados de negocio. | Errores de contrato HTTP son `400 ENTRADA_INVALIDA`; solicitudes completas funcionalmente rechazadas se persisten como resultados RPG. La consulta de simulación inexistente es `404`. |
| Comparar el CSV directamente. | La prueba Maven leyó 200 filas y comparó código, monto y fecha: 200 coincidencias, 0 diferencias, 100 % en la ejecución final. Evidencia: `reports/paridad.md`. |
| Corregir el primer fallo de prueba. | Un fixture asumía que el día 24 debía pasar al siguiente hábil. Se corrigió el escenario para activar el calendario tras el corte; no se alteró una regla ni el oráculo. La segunda ejecución completa terminó `BUILD SUCCESS`. |
| Preservar sin inferir el contrato de R99 y de fecha rechazada. | El catálogo incluye R99; el POST recibe todos los datos y no simula búsqueda de un archivo externo. El contrato devuelve fecha nula en rechazos, como el CSV. Ambos límites quedan documentados en el reporte y el README del servicio. |
| Mantener activos los controles Gitleaks. | `gitleaks dir --config .gitleaks.toml --redact service/src` terminó sin hallazgos actuales en los fuentes. `gitleaks detect --source=service/src --config=.gitleaks.toml --redact` escaneó 210 commits y reportó 525 hallazgos históricos, sin imprimir valores; no se atribuyen a R3 ni se investigó el contenido histórico. No se modificó ni desactivó el control. |
| Registrar herramientas y limitaciones del entorno. | El código y las pruebas R3 fueron generados/editados por OpenCode con GPT-6 Luna, no por Claude Code. Esto no satisface literalmente la restricción de herramienta del README. Docker informó versión 27.5.1; `docker compose up -d` mostró PostgreSQL 16 como `Running`, pero Maven usó H2 y no se declara una prueba real de conexión al contenedor. |
| Invocar revisión independiente configurada en R2. | El subagente revisó el diff y archivos nuevos siguiendo `.opencode/agents/parity-reviewer.md`: no confirmó bloqueos. Registró cinco observaciones no bloqueantes/contractuales (redacción sobre calendario, longitud de `idSolicitud`, fecha nula en rechazos, alcance de R99 y PostgreSQL real no probado). Por la instrucción de corregir solo bloqueos confirmados, no se cambió código ni documentación por esas observaciones; se mantienen explícitas las limitaciones de contrato y PostgreSQL. El revisor no ejecutó pruebas y tomó el resultado Maven del contexto. |

### Archivos R3

- Servicio y migración: `service/src/main/java/**`, `service/src/main/resources/db/migration/V2__crear_simulaciones.sql`.
- Pruebas: `service/src/test/java/**`.
- Documentación: `service/README.md`, `reports/paridad.md`.

No se hicieron commits ni push. La compatibilidad literal con el requisito de generar código con Claude Code, la prueba de integración Spring contra PostgreSQL 16 y las decisiones contractuales pendientes de R99/centinela deben quedar visibles en la entrega.

## R3 — Correcciones HTTP posteriores

| Hallazgo / validación | Corrección o evidencia |
| --- | --- |
| Corrección inicial: entrada numérica extrema podía alcanzar persistencia. | En el primer ajuste se conservó `@Digits` con precisión DDS y se agregó una prueba de regresión que esperaba `400 ENTRADA_INVALIDA`. La sección posterior «R3 — Exponente numérico extremo» registra el reemplazo de esa validación al reproducirse el hallazgo con `1E+2147483647`. |
| Fecha inválida/fuera de rango podía escapar la validación del contrato. | Parseo ISO existente más validación explícita de años DDS 0001–9999. Se prueban fecha con formato incorrecto y año 10000; ambas reciben HTTP 400. |
| Campos de texto con NUL podían causar fallo en almacenamiento. | `idSolicitud` y `motivo` rechazan NUL con validación estructural. Pruebas MockMvc comprueban HTTP 400 en ambos casos. |
| Posible HTTP 500 ante entradas inválidas. | Los errores Jackson y Bean Validation se traducen a `400 ENTRADA_INVALIDA`; pruebas de regresión cubren los casos inválidos sin llegar a persistencia. |
| Aprobación RPG con monto cero/negativo tiene contrato pendiente. | Sin cambiar el dominio, el adaptador REST evalúa el resultado antes de persistir; si A00/A01 tiene monto no positivo, responde HTTP 422 `RESULTADO_CONTRATO_PENDIENTE`. **Decisión técnica provisional**, no aprobación de negocio. R04 permanece como rechazo funcional RPG. Prueba de integración confirma que no se guarda. |
| Verificación tras los cambios. | `mvn -B -f service/pom.xml verify`: BUILD SUCCESS, 17 pruebas, 0 fallos/errores; la prueba directa volvió a ejecutar los 200 dorados, 200 coincidencias y 0 diferencias. |
| Resultado externo PostgreSQL y smoke test manual. | El usuario informa que Copilot confirmó 200/200 por POST+GET contra PostgreSQL 16 y que realizó exitosamente POST+GET manuales. Se registran como evidencia informada, no reejecutada por OpenCode después de estas correcciones. Las pruebas de esta ejecución usan H2. |
| Pendientes. | Sin decisión de negocio para publicar/persistir A01 no positivo, centinela/null, R99 o normalización de `idSolicitud`; no se repitió E2E contra PG16 tras esta corrección. |

Cambios limitados a la validación HTTP, manejo provisional de aprobación no positiva, pruebas de regresión y documentación de esos hallazgos. No se modificaron `legacy/`, `golden/` ni `spec/spec.md`; no hubo commit ni push.

## R3 — Exponente numérico extremo

| Hallazgo / validación | Corrección o evidencia |
| --- | --- |
| Copilot reportó que `1E+2147483647` podía superar `@Digits` por desbordamiento en el conteo de enteros. | Se sustituyó `@Digits` en los cuatro campos REST (`saldoDisponible`, `valorEmbargos`, `valorMatricula`, `montoSolicitado`) por validación de escala DDS y conteo `precision - scale` usando `long`, evitando overflow antes de persistencia. El dominio no cambió. |
| Pruebas de regresión | MockMvc envía el valor exacto `1E+2147483647` en cada uno de los cuatro campos; cada solicitud obtiene HTTP 400 `ENTRADA_INVALIDA`. Se compara el conteo de filas antes/después para confirmar que ningún inválido se persiste. |
| Verificación final | `mvn -B -f service/pom.xml verify`: BUILD SUCCESS, 17 pruebas, 0 fallos/errores; la prueba del CSV ejecutó 200 casos, 200 coincidencias y 0 diferencias. |
| Alcance restante | La suite de API usa H2 en modo PostgreSQL; no se repitió una corrida E2E sobre PostgreSQL 16 tras este cambio. No se modificaron Gitleaks, hooks, workflow de CI, `legacy/`, `golden/` ni `spec/spec.md`; no hubo commits ni push. |


### Aprobación definitiva de R3

La revisión final de GitHub Copilot confirmó la
corrección del defecto de validación numérica extrema.

Se verificaron los cuatro campos numéricos con
el valor 1E+2147483647.

Todos respondieron HTTP 400 sin persistir registros
inválidos en PostgreSQL 16.

Resultados finales:

- Maven verify: BUILD SUCCESS.
- Pruebas automatizadas: 17/17 exitosas.
- Paridad del dominio: 200/200.
- Paridad mediante POST y GET contra PostgreSQL: 200/200.
- Revisión independiente de GitHub Copilot: APPROVE.

La decisión técnica provisional sobre aprobaciones
no positivas permanece documentada.

### Publicación y controles de seguridad de R3

La implementación y su corrección final quedaron
versionadas y publicadas en la rama entrega/keiver31.

El commit 59a057a contiene el cierre de la validación
numérica y la aprobación definitiva de paridad.

El pipeline de compilación y pruebas fue exitoso.

El pipeline de detección de secretos reportó hallazgos
en el historial compartido, incluyendo un commit
ajeno a mi entrega.

La validación limitada a mis seis commits anteriores
terminó sin hallazgos, con código de salida 0.

No modifiqué el historial de otros participantes ni
desactivé los controles de seguridad.



## R4 — Revisión del PR de auditoría

### Decisiones

- Utilicé OpenCode y el subagente parity-reviewer
  para la revisión inicial del PR #1.
- Utilicé GitHub Copilot para contrastar los hallazgos
  y obtener una segunda opinión.
- Decidí mantener la revisión como análisis estático,
  sin ejecutar ni modificar el código del PR.

### Validaciones humanas

- Comprobé la concatenación de parámetros en SQL.
- Confirmé el uso de DOUBLE PRECISION para los montos.
- Confirmé la presencia de una prueba deshabilitada.
- Comparé las migraciones de la rama base con las
  de mi implementación.

### Hallazgo de IA descartado

Descarté la duplicidad de Flyway como defecto
confirmado del PR, porque OpenCode tomó como
referencia una migración existente en mi rama R3,
pero no en la rama base del PR.

### Decisión final

REQUEST CHANGES.

Los riesgos de seguridad, integridad de datos y
cobertura insuficiente justifican solicitar cambios
antes de fusionar el PR.

### Cierre y limitaciones de R4

La revisión del PR #1 se realizó mediante análisis
estático, contrastando los hallazgos de OpenCode
con GitHub Copilot.

No se ejecutaron pruebas dinámicas del PR.
No se verificó si las credenciales encontradas
estaban activas ni se intentó utilizar sus valores.

La recomendación de solicitar cambios se sustentó
en evidencias del diff y comprobaciones humanas.

La consulta inicial del PR mostró accidentalmente
una revisión previa de otro participante. También
se produjo una exposición incidental a títulos de
commits ajenos durante consultas anteriores.
Estos incidentes se reconocen como limitaciones
de independencia del proceso.