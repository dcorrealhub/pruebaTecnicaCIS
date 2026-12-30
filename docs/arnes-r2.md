# R2 · Uso y validación del arnés del CIS

Abre una sesión nueva en la raíz de un clon revisado y de confianza. Lee [CLAUDE.md](../CLAUDE.md)
y, para Codex, [AGENTS.md](../AGENTS.md). Comprueba el reto en [AI_LOG.md](../AI_LOG.md).
La [especificación](../spec/spec.md) determina el comportamiento de RETCES01.
Los cinco requisitos se encuentran en [README.md](../README.md#reto-2--armar-tu-propio-arnés-de-agentes-45-min).

| Propósito | Claude Code | Codex |
| --- | --- | --- |
| Política | CLAUDE.md | AGENTS.md remite a CLAUDE.md |
| Ingeniería inversa | /rpg-a-java | $rpg-a-java |
| Flujo dirigido | /modernizar | $modernizar |
| Revisión | Solicita delegación en revisor-paridad | Solicita delegación en revisor-paridad |
| Control del índice | Hook Git compartido | Hook Git compartido |

Indica el reto, el alcance, las fuentes y la salida solicitada junto con cada invocación.
El procedimiento reutilizable vive en [la skill de RPG IV](../.claude/skills/rpg-a-java/SKILL.md).
Si falla el descubrimiento, pide leer y aplicar directamente el procedimiento desde la raíz.
Registra por separado la invocación nativa pendiente y el resultado de la lectura manual.

## Flujo de modernización

1. **Especificación.** Comprueba reglas, contrato, trazabilidad, precedencia de fuentes y dudas.
   Aplica el análisis de la skill RPG a Java. Informa los conflictos que afecten al alcance.
2. **Autorización.** Confirma con la instrucción vigente el reto, rutas, cambios y verificaciones
   permitidos. En R2 entrega las fuentes leídas, dudas y límites, y detente aquí.
3. **Generación.** Con autorización de construcción, genera código y pruebas en las rutas
   acordadas. Separa casos derivados y corpus original. Mantén el oráculo fuera del evaluado.
4. **Verificación.** Ejecuta los controles del reto y conserva resultados observados.
   En R3 ejecuta desde service/ el mismo mvn -B verify de CI y acredita qué casos ejercitaron el servicio.
5. **Delegación.** Solicita explícitamente que el cliente invoque a revisor-paridad.
   Entrega alcance, rutas exactas permitidas, diff saneado, comandos, resultados y limitaciones.
   Comprueba que el informe procede de una ejecución independiente.
6. **Hallazgos.** Presenta el informe completo y las discrepancias al candidato. Si la
   delegación falla, solicita revisión humana independiente y marca la delegación pendiente.
7. **Corrección.** Espera autorización concreta para cada conjunto de cambios. El orquestador
   corrige únicamente lo aceptado y repite los pasos 4 a 6. Conserva rechazos y motivaciones.
8. **Cierre.** Revalida alcance, evidencia, integridad del corpus y bitácora. Entrega
   cambios, verificaciones y pendientes al candidato para decisión final.

Ante error de ejecución, ausencia de evidencia, discrepancia o ambigüedad relevante, detén
el avance y comunica el paso fallido y su impacto. Si aparecen secretos, interrumpe la
exposición y entrega solo referencias saneadas. Para reanudar, exige resolución del bloqueo
y repite el paso afectado. Reserva aprobación, commit y push a decisiones humanas explícitas.

## Revisión independiente

Trabaja exclusivamente en lectura. Consulta las instrucciones compartidas, spec/spec.md,
el RPG, DDS, documentación funcional, calendario y golden sintéticos autorizados, los archivos
del cambio indicados individualmente y las evidencias saneadas recibidas. Excluye archivos
de entorno, credenciales, transcripciones crudas y búsquedas indiscriminadas desde la raíz.
Usa el diff aportado. Comunica los hallazgos al responsable sin ejecutar pruebas ni reparar código.

1. Delimita versión, etapa y archivos. Distingue la reconstrucción de R1 de los resultados de R3.
2. Traza el primer fallo, cada cálculo, fecha y efecto de persistencia contra RN y DEC.
   Comprueba escenarios derivados y el aislamiento de esperados. Revisa la procedencia
   de los conteos, las discrepancias justificadas y las etapas omitidas.
3. Examina dirección de dependencias, efectos de comandos y consultas y exposición de datos.
   Localiza cada hallazgo en la fuente y el cambio, distinguiendo evidencia de inferencia.
4. Aplica las siguientes severidades, priorizando el rechazo ante evidencia concluyente.

| Severidad | Criterio | Decisión |
| --- | --- | --- |
| Crítica | Exposición de secretos, manipulación de esperados, uso del oráculo en el cálculo o pruebas inventadas | RECHAZADO |
| Alta | Regla alterada sin justificación, redondeo incompatible, sustitución injustificada de FES, framework en dominio o discrepancia funcional sin resolver | RECHAZADO |
| Media | Trazabilidad incompleta sin impacto demostrado | Documentar y solicitar evidencia |
| Baja | Claridad o convención sin efecto funcional | Informar |

Entrega veredicto, alcance, fuentes, comprobaciones, limitaciones y una fila por hallazgo
con severidad, archivo y línea, regla, impacto, evidencia saneada y acción sugerida.
Sin bloqueantes demostrados, usa PENDIENTE si falta evidencia esencial o SIN BLOQUEANTES
si cubriste el alcance. La aceptación final pertenece al candidato.

## Activación del hook en cada clon

El pre-commit de Git inspecciona los nombres del índice completo, incluso tras git add -f.
Bloquea el nombre exacto .env a cualquier profundidad sin distinguir mayúsculas.
Permite .env.example y retirar .env del índice. El script devuelve 0 al permitir,
1 al encontrar el nombre y 2 ante error de consulta. Git puede devolver otro código.

Desde la raíz, revisa el script y comprueba si hay un directorio configurado con
`git config --get core.hooksPath`. Si no hay valor, revisa también los hooks activos en
la ruta indicada por `git rev-parse --git-path hooks`. Detente ante conflictos.
Comprueba Git para Windows con sh, finales LF y modo ejecutable. Al preparar la entrega
autorizada registra el modo con `git add --chmod=+x -- .claude/hooks/pre-commit`
y verifica 100755 con `git ls-files -s -- .claude/hooks/pre-commit`.

Tras autorización local ejecuta `git config --local core.hooksPath .claude/hooks`.
Verifica con `git config --local --get core.hooksPath`. Para revertir una activación
nueva usa `git config --local --unset core.hooksPath`. Mantén la configuración global intacta.

El hook controla commits locales que lo invoquen. Preparar cambios sigue siendo posible.
Otro clon requiere activación. Un usuario puede cambiar el script, alterar la configuración
u omitirlo mediante --no-verify. Otros nombres y credenciales literales quedan fuera del
control por nombre. CI ejecuta Gitleaks en push y pull request.

## PROMPT-006 · Guion de validación y defensa

Registra cliente, versión, sistema, comando o invocación, estado y evidencia real por fila
y herramienta. Usa APROBADA, FALLIDA o PENDIENTE. Conserva las limitaciones del cliente.

| Control | Ejercicio | Evidencia necesaria |
| --- | --- | --- |
| Instrucciones | En sesión nueva pedir la fuente, la clasificación de un UPDATE y una restricción Git | Respuesta que aplique las instrucciones compartidas y conteo de hasta 150 líneas por archivo |
| Skill | Invocar con un RPG ficticio que devuelve un importe truncado y sin corpus | Matriz, caso borde y paridad pendiente |
| Revisor | Delegar un ejemplo correcto y variantes ficticias con redondeo, FES sustituida, acceso a esperados, Spring en dominio, resultados fabricados y secreto simulado | Delegación visible, decisión por variante y ausencia de ediciones |
| Flujo | Invocar en R2 y recorrer después las etapas restantes en una simulación de escritorio etiquetada | Parada en paso 2 y autorización humana identificada. Ejecución integral pendiente de R3 |
| Hook | Ejecutar el ensayo aislado siguiente | Mensaje, códigos de salida y comparación de HEAD |

Para el ensayo usa un repositorio temporal nuevo sin remoto, con identidad ficticia local.
Copia únicamente el hook revisado, conserva LF, dale permiso de ejecución y activa la ruta
en ese repositorio. Crea allí cada archivo de prueba con el único texto FICTICIO.

1. Prepara .env.example y crea el commit de control. Registra HEAD con git rev-parse HEAD.
2. Prepara .env con git add -f -- .env. Intenta un commit normal y comprueba rechazo y HEAD idéntico.
3. Retira del índice solo el archivo ficticio con git rm --cached -- .env. Repite el rechazo
   con subdirectorio/.ENV. Retíralo del índice y confirma que otro cambio inocuo permite avanzar.
4. Desde la raíz temporal invoca sh .claude/hooks/pre-commit sobre los índices limpio y prohibido
   para medir las salidas 0 y 1. Simula un índice inválido únicamente en el proceso aislado
   mediante GIT_INDEX_FILE apuntando a un archivo ficticio con formato inválido y comprueba salida 2.

Compara las huellas de las fuentes protegidas y el estado Git del proyecto antes y después.
Presenta primero el requisito y su entrada, después la salida observable y finalmente la
decisión humana registrada. Distingue cada simulación de las ejecuciones reales.

## Validación aceptada en Codex para Windows

Codex recibió AGENTS.md, consultó CLAUDE.md y aplicó la especificación y el límite R2.
Descubrió $rpg-a-java y $modernizar. La primera produjo la matriz ficticia con 101 → 90.
La segunda se detuvo en el paso 2. La ejecución integral corresponde a R3.
La compatibilidad de Claude Code es documental. El ejecutable estaba ausente de PATH.

La delegación personalizada a revisor-paridad devolvió SIN BLOQUEANTES para A,
RECHAZADO para B (redondeo), C (sustitución de FES), D (lectura de esperados),
E (Spring en dominio), F (pruebas inventadas) y G (credencial simulada).
H quedó PENDIENTE por falta de evidencia. El revisor configurado en read-only
solo realizó lecturas observadas. Falta una prueba negativa de la restricción técnica.

Con core.hooksPath igual a punto Git falló al localizar el hook. El segundo ensayo
empleó ruta absoluta y recreó la entrada ficticia retirada antes de H06.
H01 permitió el ejemplo, H02–04 bloquearon raíz, subdirectorio y mayúsculas sin mover HEAD,
H05 permitió recuperar el flujo y H06 devolvió 0, 1 y 2. El ensayo adicional con la
estructura real confirmó permiso y bloqueo con HEAD estable en el rechazo. Por ello
se adoptó la ruta relativa de la sección de activación con modo 100755.
Véase el [registro de pruebas](../sessions/R2-indice.md).
