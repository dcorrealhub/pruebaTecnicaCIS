# AI_LOG — bitácora de trabajo con IA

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
