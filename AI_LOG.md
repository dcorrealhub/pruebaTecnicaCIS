# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R2 | El modo legado solo se puede activar desde las pruebas | Evitar que el modo legado, que aprueba retiros con embargos mayores al saldo, se pueda encender en producción |
| R2 | La skill `paridad-golden` se redactó con `anthropic-skills:skill-creator` (de Anthropic) como guía, sin correr sus evaluaciones ni copiar archivos suyos al repo | Dejar trazable la herramienta. Las evaluaciones no tenían contra qué correr: la prueba de paridad llega en R3 |
| R2 | Las skills `analisis-rpg` y `revision-diff` se redactaron con la misma herramienta y condiciones: `anthropic-skills:skill-creator` como guía, sin evaluaciones ni archivos copiados | Mantener el arnés autocontenido y trazable; quedan sin probar |
| R2 | El subagente `revisor-seguridad` solo tiene `Read`, `Grep` y `Glob`; el diff se lo entrega quien lo invoca | Con `Bash` podría modificar archivos; un revisor no debe editar lo que revisa |
| R2 | El subagente, el comando `/migrar-rpg` y el hook `guardia-git` se escribieron con el agente, sin skill de apoyo | Son piezas cortas con criterios ya definidos |
| R2 | `guardia-git` probado con 22 casos sobre un repo temporal. Falta probarlo dentro de una sesión de Claude Code | La sesión de trabajo se abrió en la carpeta superior y no carga el hook; la sesión sin interfaz falló por autenticación |
| R2 | Prueba en vivo de `guardia-git` el 22/12/2026: **falló**. No bloqueó el commit sin prefijo ni el commit con una llave falsa (ambos con `--dry-run`); `git push --dry-run` lo negó el sistema de permisos de Claude Code, no el hook. El hook sigue sin validarse dentro de una sesión | Causa probable, sin confirmar: la sesión se abrió en la carpeta superior y no cargó `.claude/settings.json`. Repetir en una sesión abierta en la raíz del repo |
| R2 | Primera prueba en la carpeta equivocada, segunda con la sesión en `pruebaTecnicaCIS`: **el hook bloqueó**. En vivo (`--dry-run`): commit sin prefijo y commit con una llave falsa de AWS en el índice. Solo por script: `git push`, porque las reglas de permisos de la sesión ya lo bloquean y no se probó en vivo contra el hook | Confirma la causa de la primera prueba: el hook solo carga si la carpeta de la sesión es la raíz del repo |
| R3 | `revisor-seguridad` (sobre `fc5e095`) encontró dos hallazgos medios en el código generado y los corregí: la antigüedad en `int` se desbordaba con fechas extremas y aprobaba en vez de dar `R02`; el dominio aceptaba saldo, embargos o matrícula negativos | Las pruebas y la paridad pasaban en verde y no los detectaban: el golden no tiene esos datos |
| R3 | Si la valoración cae fuera de los años con calendario, el `POST` responde `422` con mensaje fijo y no persiste | La petición está bien formada, pero no se puede calcular sin inventar una fecha |
| R3 | La consulta devuelve fecha, motivo, código, monto aprobado y fecha de valoración, sin saldo, embargos, matrícula ni monto solicitado | No exponer datos financieros que la consulta no necesita |
| R3 | La API solo acepta fechas con años de 1 a 9999 | Años mayores desbordan el cálculo de la fecha y la base de datos |
| R3 | De un error inesperado solo se registra el tipo de la excepción | Los mensajes de la base de datos pueden incluir los valores de la fila. Cuesta diagnóstico |
| R3 | `revisor-seguridad` (sobre `f093ef9`) rechazó la API y corregí sus dos hallazgos: un monto como `1e2147483647` burlaba `@Digits` y daba `500`; `motivo` admitía el carácter nulo, que PostgreSQL no guarda | Reproducidos con pruebas en rojo antes de corregir; las pruebas anteriores no cubrían esos extremos y H2 acepta el carácter nulo |
| R3 | El `422` por calendario sin cobertura aplica solo cuando hay que consultar el calendario (desde el día 26); el código no cambia | RN-12 fija "mismo día" hasta el 25, y exigir cobertura ahí cambiaría la regla y la paridad con el legado |
| R3 | Verificado contra PostgreSQL (corrido por el candidato): el `POST` del caso C003 dio `A00`, `1300000` y valoración `2025-02-08`; el `GET` devolvió el mismo resultado, sin saldos ni embargos | Las pruebas automáticas solo usan H2 |
| R3 | Límites conocidos que no se corrigen (revisión de `f988a73`, sin reproducir): una clave JSON repetida probablemente dé `500`, sin persistir; no hay autenticación ni límite de peticiones; con `DEBUG` o `TRACE` los montos podrían llegar a los logs; no hay tope para radicaciones muy antiguas o futuras; `1e3` podría verse distinto en el `POST` y en el `GET` | La spec no los pide. Antes de producción hay que definir quién autentica y fijar los niveles de log |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R2 | Un hook que bloqueara el commit cuando fallara `mvn -B verify` | Demora cada commit y en R3 puede impedir commits intermedios. Se cambió por prefijo de reto, `.env` o credenciales y `git push` | Decisión de diseño, sin ejecución |
| R4 | Marcar como bloqueante que la migración `V2` del PR chocaba con la nuestra | El PR parte de la V1; no choca | Decisión del candidato; la migración no se ejecutó |
| R4 | Sustentar la violación de capas del PR en que `ArquitecturaDominioTest` fallaría | Esa prueba no hace parte del PR; el hallazgo se sostiene por la dependencia entre capas | Los `import` del archivo del PR |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno | No hubo correcciones manuales: el código de producción y de pruebas lo escribió el agente | No aplica |

## Prompts o patrones que funcionaron

- Pedir el plan de clases y pruebas antes de escribir código, con puntos de parada explícitos para aprobar.
- "Si `mvn -B verify` falla o algo no coincide, detente y muéstrame la salida real".
- Fijar invariantes al pedir una corrección: la paridad sigue en 200/200 y 191/200 con las mismas 9
  diferencias; si cambia un caso, detenerse.
- Preguntar en qué línea del documento o de la spec está respaldada cada decisión.
- Pasar un subagente revisor de solo lectura con las pruebas ya en verde: encontró fallos que ellas no veían.
- Reproducir cada hallazgo con una prueba en rojo antes de corregirlo.

## Otras herramientas de IA

Consulté un segundo chat de IA para planear y evaluar. Su transcripción no se incluye.
