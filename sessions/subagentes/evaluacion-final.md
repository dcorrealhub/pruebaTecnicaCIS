# Subagente: evaluación final de la entrega

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 10:58:04

> Eres un evaluador técnico senior que ve este trabajo por primera vez. Un candidato terminó una prueba técnica y te toca evaluarla con ojo crítico, como lo haría el panel: comparar lo que pide el enunciado con lo que hay, punto por punto, y encontrar qué quedó abierto, incompleto, incorrecto o débil. No te fíes de lo que los documentos dicen de sí mismos: compruébalo. Responde en español.
>
> Carpeta: ``, rama `candidato/jose-osorio`. El enunciado es `README.md`. El kit original es el commit `d52eb24`; el trabajo del candidato es `d52eb24..HEAD`.
>
> Pendientes que el candidato ya conoce, no los reportes como hallazgo: copiar las transcripciones a `sessions/`, subir la rama a GitHub y ver el CI en verde. Sí di si ves algo que haría fallar ese CI en Linux (lee `.github/workflows/ci.yml`).
>
> Límites:
> - Solo lectura en esa carpeta: no edites, no cambies la configuración de git, no hagas commit, push, fetch ni pull. No detengas ni uses el contenedor `retiros-db` ni leas `.env`.
> - Está prohibido por las reglas de la prueba ver trabajo de otros candidatos: no mires `main` remoto, otras ramas ni otros PR, ni los comentarios o revisiones del PR 1, con una sola excepción: la revisión propia del candidato, con `gh api repos/dcorrealhub/pruebaTecnicaCIS/pulls/1/reviews/6515541703` y su `/comments`. El código del PR está en local en `origin/feature/auditoria-simulaciones`.
> - No abras transcripciones, carpetas de notas ni scratchpads de sesiones de Claude. No publiques nada. No copies la contraseña que trae el PR: usa `<oculto>`.
> - Experimentos solo en `<ruta local>` (créala; copia ahí el proyecto con `git archive HEAD`). Si necesitas PostgreSQL, usa un contenedor desechable de `postgres:16` con otro nombre y puerto, y elimínalo al terminar.
> - Cada script debe terminar en alrededor de un minuto; lanza en paralelo lo independiente. Un hook del proyecto bloquea ciertos `git commit`; no los necesitas ni debes evitarlo.
>
> Qué evaluar:
> 1. Haz primero una lista de TODOS los requisitos del README (regla central, cada reto, entregables, reglas, defensa) y marca cada uno: cumplido, parcial o no cumplido, con la evidencia que tú comprobaste.
> 2. Reto 1: contrasta la spec con el RPG, el documento funcional y los casos dorados. ¿Faltan contradicciones, casos borde o reglas? ¿Las decisiones se justifican? ¿Alguna es discutible?
> 3. Reto 2: `CLAUDE.md`, skill, subagente, comando y hook. ¿Cumplen lo mínimo, son propios, reutilizables y funcionan? ¿Otra persona podría continuar el trabajo solo con el repositorio?
> 4. Reto 3: corre `mvn -B verify` y el comparador. Revisa arquitectura limpia, CQRS, SOLID, validación, códigos, pruebas y `reports/paridad.md`. Prueba el servicio real. Compara el código con la spec: ¿algo de la spec no está implementado o al revés?
> 5. Reto 4: ¿la revisión del PR es correcta, completa y bien justificada? ¿Se le escapó algo importante? ¿Coinciden `reviews/pr-auditoria.md` y lo publicado?
> 6. Consistencia entre documentos: cifras, estados, referencias, enlaces, textos vencidos o contradictorios.
> 7. Historial: prefijos, tamaño y orden de los commits, y mensajes.
> 8. `AI_LOG.md`: ¿es creíble, honesto y suficiente? ¿Qué preguntaría un panel escéptico?
> 9. Seguridad y privacidad para un repositorio público.
> 10. Defensa: qué cambio en vivo pedirías y si el proyecto lo soporta bien. Prueba uno en tu copia, por ejemplo redondear en vez de truncar, y cuenta qué archivos habría que tocar y qué se rompe.
>
> Distingue lo que comprobaste de lo que opinas. No fuerces hallazgos ni reportes estilo. Si algo está bien, dilo.
>
> Entrega:
> - Veredicto en una frase y una nota de 1 a 10 por reto, con su razón.
> - Tabla de requisitos del README con su estado.
> - Puntos abiertos por prioridad: Debe corregirse antes de entregar, Conviene, Opcional. Cada uno con archivo y línea, evidencia, por qué le importaría al panel y corrección concreta.
> - Las 8 preguntas más difíciles que harías en la defensa, con lo que esperarías oír.
> - Qué no pudiste verificar.

## Claude · 10:58:06

Empiezo por el enunciado y el estado del repositorio.

*Herramientas: Bash 7.*

Leo las partes truncadas directamente del repositorio.

*Herramientas: Read 2, Bash 6.*

Todo pasa en local (190 pruebas). Sigo con el PR, el resto de las pruebas, los commits intermedios y el cambio de redondeo.

*Herramientas: Bash 8.*

Todas las cifras de la spec se reproducen con mi simulador independiente. Pruebo ahora el servicio real contra un PostgreSQL desechable, gitleaks como en el CI y los hooks con fallas plantadas.

*Herramientas: Bash 8; 1 con error o bloqueadas.*

Falta confirmar qué pasa al arrancar el servicio sin variables, revisar enlaces y limpiar lo que creé.

*Herramientas: Bash 2.*

**Informe final:**

> # Evaluación independiente de la prueba CIS (`candidato/jose-osorio`, `c20e35b`)
>
> ## Veredicto
> Entrega sólida y honesta: no encontré ningún defecto que obligue a corregir antes de entregar, aparte de los pendientes ya conocidos. Lo más débil es que falta explicar cómo arrancar el servicio, y que en el Reto 4 hay poco criterio propio frente al de la IA.
>
> | Reto | Nota | Razón |
> | --- | --- | --- |
> | 1 | 9 | Reproduje todas sus cifras de paridad con un simulador propio. Resta que las preguntas no se enviaron |
> | 2 | 8,5 | Las cinco piezas existen y el hook bloquea de verdad. Falta cómo ejecutar el servicio, y la prueba de arquitectura tiene un hueco |
> | 3 | 9 | 190 pruebas en verde, y 191 + 9 también por HTTP con PostgreSQL. Commits de hasta 741 líneas |
> | 4 | 8 | Revisión correcta y completa. Solo 1 de 16 hallazgos es del candidato, y llegó después de ver los de la IA |
>
> ## Requisitos del README
>
> | Requisito | Estado | Evidencia que comprobé |
> | --- | --- | --- |
> | La IA escribe el código; correcciones manuales registradas | Cumplido según lo declarado | Commits con coautoría de Claude y tabla de correcciones vacía. No se puede verificar desde fuera |
> | R1: reglas, modelo, códigos, casos borde, Gherkin | Cumplido | RN-01 a RN-13, B1 a B17. Una prueba ejecuta 38 ejemplos leídos de la spec |
> | R1: contradicciones y qué fuente manda | Cumplido | X1 a X12. Coinciden las listas de casos de X1 a X4 |
> | R1: preguntas al dueño de negocio | Parcial | Hay 3 bien formuladas, pero no se enviaron. El README dice "puedes", así que no es un incumplimiento |
> | R2: `CLAUDE.md` de máximo 150 líneas | Cumplido | 101 líneas, con dominio, arquitectura, convenciones y prohibiciones |
> | R2: skill reutilizable | Cumplido | El comparador funciona y se adapta a otras columnas `esperado_X` |
> | R2: subagente con criterios de rechazo | Cumplido | Tabla de severidades; un hallazgo alto basta para rechazar. No lo ejecuté |
> | R2: comando que encadena | Cumplido | Especifica, se detiene, genera y revisa. Lo leí, no lo ejecuté |
> | R2: hook | Cumplido | Bloqueó `golden/`, una contraseña simple y una regla rota. Dejó pasar un cambio solo de `.md` |
> | R2: otra persona puede continuar | Parcial | Falta cómo arrancar el servicio |
> | R3: POST y GET separados (CQRS) | Cumplido | Controlador, handler y puerto propios en cada lado |
> | R3: dominio sin framework, validación, códigos | Cumplido | Leí todo el código y probé unas 20 peticiones límite. Ninguna dio `500` |
> | R3: pruebas y paridad de 200 casos | Cumplido | `mvn -B verify`: 190 pruebas, 0 fallos |
> | R3: `reports/paridad.md` | Cumplido | 191 coinciden, 9 explicadas, 0 sin explicar |
> | R4: comentarios en líneas y revisión de GitHub | Cumplido | `CHANGES_REQUESTED`, 16 comentarios en las líneas correctas |
> | R4: decisión y reparto agente, candidato y descartes | Cumplido | Coincide con lo publicado: 2 críticos, 8 altos, 4 medios, 2 bajos |
> | ADR y `AI_LOG.md` | Cumplido | Enlaces relativos de los `.md` revisados; ninguno roto |
> | Sin secretos, solo datos sintéticos | Cumplido | gitleaks sobre el historial de la rama: 0, con las reglas del CI y con las propias |
> | Arnés propio | Cumplido a la vista | No vi configuración de terceros |
> | Commits pequeños con prefijo | Parcial | Prefijos correctos. Tamaños de hasta 446 (R1), 715 y 741 líneas (R3) |
> | `sessions/`, push, CI en verde | Pendiente conocido | |
> | Defensa | Preparada | Un cambio en vivo completo funcionó en mi copia |
>
> ## Puntos abiertos
>
> ### Debe corregirse antes de entregar
> Ninguno, además de los pendientes conocidos.
>
> ### Conviene
> 1. **No se explica cómo arrancar el servicio.**
>    - **Lugar:** `CLAUDE.md:64-70`.
>    - **Evidencia:** los comandos levantan la base y corren pruebas, pero ningún documento trae `spring-boot:run` ni `java -jar`. `docker compose` lee `.env`; Spring no, porque `application.yml:5-7` espera variables de entorno.
>    - **Por qué importa:** la demo es "servicio corriendo" y el Reto 2 pide que otra persona pueda continuar.
>    - **Corrección:** agregar el comando para Bash y para PowerShell. En Bash me funcionó cargar `.env` con `set -a; . ./.env; set +a` y luego `java -jar`.
>
> 2. **"Por falta de tiempo" no cuadra con el historial.**
>    - **Lugar:** `AI_LOG.md:17` y `spec/spec.md:433`.
>    - **Evidencia:** los commits van de 09:02 a 10:51, menos de dos horas de las cuatro disponibles.
>    - **Por qué importa:** un panel escéptico lo verá enseguida.
>    - **Corrección:** el candidato debe escribir el motivo real, que solo él conoce, o quitar esa causa y dejar el hecho. Si aún puede enviarlas, mejor.
>
> 3. **`ArquitecturaTest` no ve los imports con comodín.**
>    - **Lugar:** `service/src/test/java/co/com/proteccion/cis/retiros/ArquitecturaTest.java:19-20`.
>    - **Evidencia:** puse `import org.springframework.stereotype.*;` y `@Component` en `SaldoNeto`, y la prueba pasó. Con el import explícito falla. El código actual está limpio; el hueco es de la prueba.
>    - **Corrección:** que la expresión también acepte `.*` al final, por ejemplo `\\.(?:[A-Z]\\w*|\\*)`. No probé esa corrección.
>
> 4. **Las transcripciones pueden poner el CI en rojo (opinión).**
>    - **Por qué:** el CI revisa todo el historial, y las transcripciones suelen traer cadenas largas que parecen claves. Borrarlas en otro commit no lo arregla.
>    - **Corrección:** antes del push, ejecutar `gitleaks detect --source=. --log-opts="HEAD" --redact`, que usa las reglas del CI.
>
> ### Opcional
> 5. **Texto vencido en `AI_LOG.md:16`:** dice en negrita "Esas fases quedaron sin probar", pero la línea 55 cuenta que `/migrar-rpg` ya se ejecutó completo en R3. Basta añadir "se probaron en R3".
> 6. **Evidencia que no está en el repositorio:** el simulador del RPG (`spec.md:247`, `paridad.md:57`) y la medición por HTTP (`paridad.md:17`). Reproduje ambas y son correctas, pero el panel no puede repetirlas. Convendría versionar los scripts o tenerlos a mano.
> 7. **Ningún caso dorado espera R03:** la spec no lo dice de forma explícita. Una frase en la sección 6 reforzaría X1.
> 8. **Tabla de correcciones manuales vacía (`AI_LOG.md:42-44`):** si no hubo ninguna, escribir "Ninguna".
> 9. **Correo personal en los commits:** es un Gmail y quedará público con el push. Es normal en Git, pero debe ser una decisión consciente.
>
> No recomiendo reescribir el historial por el tamaño de los commits. Es mejor explicarlo.
>
> ## Lo que está bien
> - **Spec:** coinciden 191, 170, 186 y 167, los 24 órdenes de validación, los 50 casos de B12 y los $15.220.000. También calculé los festivos de 2023 a 2027 y no falta ni sobra ninguno.
> - **Servicio real:** 200 respuestas `201`, y cada GET devolvió exactamente el cuerpo de su POST. Los errores salen como `problem+json` y sin datos internos.
> - **Código y spec:** no encontré reglas sin implementar ni comportamiento importante sin especificar.
> - **Historial:** los cinco commits de código de R3 pasan sus pruebas por separado. Las fuentes del kit no cambiaron.
> - **PR:** ejecuté su código y confirmé el borrado por `orden`, el total histórico de 5.100, el `500` con un usuario de 21 caracteres y el documento en el log. No vi ningún hallazgo importante que se escapara.
> - **CI en Linux:** no veo nada en el proyecto que lo haga fallar. El trabajo de secretos descarga todas las ramas, así que un secreto en una rama ajena podría ponerlo en rojo.
>
> ## Cambio en vivo: redondear en vez de truncar
> - **Producción:** una línea, `MaximoRetiro.java:10`.
> - **Se rompen 12 pruebas en 5 clases:** `EjemplosSpecTest` 3, `ParidadTest` 1, `ReglasMontoTest` 5, `SimuladorRetiroTest` 1 y `SimulacionesApiTest` 2. La paridad baja a 170, como predice la spec.
> - **Para volver a verde toqué 7 archivos:** esa clase, 4 de pruebas, 3 ejemplos de `spec/spec.md` y 21 filas nuevas en `spec/diferencias-aceptadas.csv`. Resultado: 190 en verde y 170 + 30 declaradas.
> - **Quedan textos por actualizar:** RN-05, X3, B3, sección 7 y P1 de la spec, `CLAUDE.md:23`, `ADR-0001:30` y `reports/paridad.md`.
> - **Atención:** "se cambia en un solo punto" vale para el código de producción, no para el cambio completo. El `191` está fijo en `ParidadTest.java:41`. Conviene ensayarlo y tener un modo de generar las 21 filas.
>
> ## Las 8 preguntas más difíciles
> 1. **El documento manda en los embargos, pero no en el redondeo, donde también es explícito. ¿No es elegir a conveniencia?** Espero: en embargos hay evidencia de un parche técnico (MCH1210); en redondeo no hay evidencia de defecto, y truncar nunca supera el 90%.
> 2. **¿Por qué no enviaron las 3 preguntas si el historial muestra menos de dos horas?** Espero el motivo real y qué cambia con cada respuesta.
> 3. **¿Qué encontró usted en el PR sin la IA?** Espero que reconozca que fue el 16, y que explique con sus palabras la inyección y por qué subió el 11 y el 15.
> 4. **La IA leyó el trabajo de otro candidato. ¿Cómo sé que no influyó, si esa misma sesión aplicó las correcciones de la spec?** Espero hechos: partir de `d52eb24`, redactar en una sesión nueva y qué correcciones se aplicaron.
> 5. **¿Qué demuestra el 95,5% y qué no?** Espero que cite lo que los casos dorados no cubren: el orden de validación, los 11 meses y que ninguno espera R03.
> 6. **Si negocio exige 200/200 mañana, ¿qué cambia?** Espero RN-04, RN-11, el CSV, las pruebas y el ADR, además del riesgo de aprobar sin saldo.
> 7. **¿Por qué un `422` si falta el calendario, cuando el legado respondía?** Espero: fallar a la vista es mejor que calcular con datos vencidos. También quién carga 2028, y por qué una radicación del 2022-12-30 falla.
> 8. **¿Por qué los commits de R3 están separados por segundos y uno tiene 741 líneas?** Espero que admita que los separó al final, por capas, y que cada uno pasa sus pruebas.
>
> ## Qué no pude verificar
> - **CI en Linux:** no tenía Java para Linux; es análisis de lectura.
> - **Intentos de saltarse el hook:** `guardia-claude.sh` bloqueó mi propio comando de prueba porque contenía esas opciones. Confirma que actúa, pero no lo evadí ni probé sus demás variantes.
> - **Subagente y `/migrar-rpg`:** los leí, no los ejecuté.
> - **Lo que cuenta `AI_LOG.md` sobre las sesiones:** no abrí transcripciones.
> - **Otras ramas, `main` y otros comentarios del PR:** no los miré, como se pidió.
>
> El repositorio quedó sin cambios y `retiros-db` sigue activo. Eliminé mi contenedor y detuve mis procesos. Hice un commit solo dentro de un repositorio desechable de prueba. Las copias están en `<ruta local>`.
