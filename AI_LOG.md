# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Partí del commit `d52eb24` | `main` ya incluía los retos 1 y 2 de otro participante |
| R1 | Usé Claude (chat) como tutor y para redactar prompts; Claude Code hizo el análisis y los documentos | Es mi primera vez con estas herramientas y quería entender el porqué de cada paso, no solo ejecutarlo |
| R1 | Mantener la paridad de forma provisional: mandan el RPG y los casos dorados ([ADR 0001](docs/adr/0001-fuente-de-verdad.md)) | Primero se migra el proceso como funciona hoy; los cambios de reglas los aprueba el dueño del proceso |
| R2 | Las comprobaciones del commit viven en un hook de git (`.githooks/pre-commit`); los hooks de Claude Code impiden saltárselo | Los hooks de Claude Code no controlan los commits de mi terminal. Lo probé allí: bloqueó un `.env` forzado con `git add -f` |
| R2 | Maven corre solo si el commit cambia `service/`, sin memoria de ejecuciones anteriores | Debo poder explicar cada control |
| R2 | Acepté los cuatro vacíos que `/migrar` halló al contrastar la spec: saldo negativo, fechas límite, motivo vacío y detalles del `400` | El saldo negativo también aprueba dinero: se reproduce por paridad y amplía P1 y el bloqueo de producción |
| R3 | Apruebo la spec, con C-1 a C-11, para generar | Quedó contrastada con el RPG y los 200 casos; P1 a P3 siguen abiertas |
| R3 | Dividí la generación en cuatro partes (cálculo, casos de uso, persistencia y API), con mi visto bueno y commit en cada una | Cambios pequeños que puedo revisar |
| R3 | Precisé que C-3 se comprueba en RN-05: un neto que no cabe va antes que `R02`. C-8 va después de los cuatro rechazos | La lista propuesta no aclaraba el orden de C-3 frente a `R02`. Hay una prueba para cada orden |
| R3 | La prueba de paridad solo admite las diferencias de la tabla "Diferencias aprobadas" de `reports/paridad.md` | Nombrar un caso en otra parte del reporte no debe ocultar una diferencia |
| R3 | `R99` no está en los códigos de la simulación, y el dominio siempre recibe una matrícula | `R99` solo aplica a la consulta; la matrícula ausente se resuelve en la API |
| R3 | Se guardan la entrada y el resultado (C-12). El plazo de conservación y el acceso quedan como pendientes del negocio | Permite explicar cada monto y ubicar los casos de P1 a P3. No hay fuente para fijar un plazo y no quise inventarlo |
| R3 | Pedí que el `toString` de `SolicitudRetiro` y `Simulacion` no muestre datos financieros, con una prueba. Después lo extendí a `ResultadoSimulacion` y `SimulacionConsultada` | Un log accidental los expondría: un `record` muestra todos sus campos por defecto |
| R3 | Un puerto de escritura y otro de lectura, cada uno con su modelo, sobre la misma tabla | Separa CQRS en el código sin cambiar las dependencias de `CLAUDE.md` |
| R3 | El handler del comando genera el UUID; la consulta de un id inexistente devuelve vacío y la API lo convertirá en `R99` | El caso de uso no depende de la base de datos para tener el id, y no encontrar un id no es un fallo |
| R3 | La base de datos asigna la fecha de creación (C-13), y un importe con decimales de más da error | Hará falta para el plazo de conservación. PostgreSQL redondearía el importe sin avisar |
| R3 | Las mismas pruebas de persistencia corren en H2 y en un PostgreSQL 16 temporal, sin dependencias nuevas | H2 ocultaba un problema real: PostgreSQL incluía todos los valores de la fila en el mensaje de error. Se corrigió con `logServerErrorDetail: false` |
| R3 | El servicio se detiene antes de conectarse si `DB_USER` o `DB_PASSWORD` faltan o están vacías, y el mensaje solo nombra la variable | Hallazgo corregido: Claude Code supuso que Spring lo detectaría. Al probarlo vio que enviaba el texto literal `${DB_PASSWORD}` y que solo lo frenaba el rechazo de PostgreSQL |
| R3 | Arranqué el servicio contra `retiros-db`: aplicó las 2 migraciones y `health` respondió `UP` (parte 3, antes de tener la API) | Comprueba la configuración real con mi `.env`, que Claude Code no lee |
| R3 | Con la API terminada, arranqué de nuevo el servicio contra `retiros-db`: un `POST` respondió `201` con `A01` y 13500000, y el `GET` devolvió lo mismo. Al repetir el `POST` se creó otra simulación con un id distinto (C-6) | Comprueba a mano la API en un servidor real; las pruebas automáticas usan MockMvc |
| R3 | Un motivo con `\u0000` responde `400` (C-14). A propuesta de Claude Code, también medio carácter, como `"\ud83d"` | PostgreSQL no lo guarda y habría sido un `500` |
| R3 | Un error inesperado responde `500` genérico y el log no incluye los mensajes de las excepciones (C-15); los `400` tampoco registran la solicitud | Los mensajes pueden traer SQL y montos |
| R3 | Los demás errores HTTP conservan su código (C-16), y un JSON con campos repetidos se rechaza (C-17) | Un manejador general los habría convertido en `500`; con un monto repetido no se sabe cuál vale |
| R3 | Pedí que un número como `1E+999999999` se rechace sin expandirse, con límite de tiempo en la prueba | Una petición mínima podría agotar la memoria o el procesador. El caso realmente lento resultó ser `1E+99999999`, y también se prueba |
| R3 | Los 200 casos dorados pasan también por el `POST` y el `GET` | La prueba anterior llamaba al dominio y no detectaría un error al leer el JSON |
| R3 | Apruebo la generación de RETCES01 (commits `00dbebd` a `ba3e752`) para pasar a revisión | Revisé cada parte antes de su commit; falta la revisión independiente del subagente |
| R3 | Dos revisiones de `revisor-paridad`: `RECHAZADO` sobre `ba3e752` y, tras corregir, `SIN HALLAZGOS BLOQUEANTES` sobre `80c2c2f` | La segunda la hizo una instancia nueva, con evidencia generada sobre el commit corregido |
| R4 | Dos revisiones del PR 1 por separado: primero la mía y después la de Claude Code, sin mostrarle la mía. Luego las comparamos | Quería ver qué encontraba cada una. Detalle en [reviews/pr-auditoria.md](reviews/pr-auditoria.md) |
| R4 | **Los dos** vimos la inyección SQL, la credencial, el usuario suplantable, los datos personales en el log, el dinero en `double` y la prueba desactivada. **Solo yo:** el id de simulación "N/A" y la falta de contexto para investigar. **Solo Claude Code:** no se audita ninguna simulación, el choque de migraciones V2, el total que no es diario y los endpoints fuera de la spec | El chat también me dio la pista del choque de V2. La dependencia de `application` hacia `infrastructure` no cuenta como hallazgo mío: la había visto en un comentario ajeno |
| R4 | Dictamen: solicitar cambios. `double` baja de Crítico a Alto; el usuario suplantable y el log quedan en Crítico; `SELECT *` y la zona horaria son mejoras | Hoy los montos son pesos enteros. Suplantar al usuario anula la auditoría, y el log expone documentos |
| R4 | Aprobé los 10 comentarios y autoricé publicarlos en una sola [revisión](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6517140156) con mi cuenta | Los leí antes de publicarlos. Se comprobó que las líneas existían en el diff y que la contraseña no aparecía |
| R4 | Pedí la revisión de `revisor-paridad` **después** de publicar los comentarios. Resultado: `RECHAZADO` por el dinero en `double`, las pruebas, una consulta que escribe y la falta de evidencia de ejecución | El enunciado la pedía y se me había pasado. Confirmó los hallazgos 1 a 9 y añadió detalles menores; no cambia el dictamen ni los comentarios |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Un script de más de 300 líneas que editaba `spec/spec.md` y lo comprobaba a la vez | No podía revisarlo. Pedí ediciones visibles y comprobaciones cortas de solo lectura | Revisé las diferencias antes de aceptarlas y consulté con el chat las que me generaban dudas |
| R1 | Su primer script de comparación cargó 0 festivos del RPG | No la rechacé yo: Claude Code detectó el fallo y lo corrigió. Ningún caso dorado lo habría detectado | Claude Code repitió la prueba con los 36 festivos: 200 de 200 casos, igual que antes |
| R2 | Editar `.claude/` con un script, y un comando de más de 270 líneas en la terminal | No podía leerlos antes de aprobarlos. Ambas reglas quedaron en `CLAUDE.md` | Desde entonces pedí ediciones visibles, y los scripts largos se revisaron en un archivo, con apoyo del chat, antes de ejecutarlos |
| R2 | `probar-hooks.sh`: si fallaba `mktemp`, podía ejecutar `git reset --hard` y `git clean` en el repositorio real | Podía borrar trabajo. Lo detecté con apoyo del chat, antes de ejecutarlo | La versión nueva termina si algo falla y comprueba que la raíz de Git sea la temporal |
| R2 | Hooks que, sin permiso de ejecución, dejaban pasar la acción | Un control averiado debe bloquear. Lo detecté con apoyo del chat, a partir de un error en pantalla | Se invocan con `bash … \|\| exit 2`; 56 de 56 comprobaciones, incluidas las de hooks averiados |
| R2 | Un lote de prueba "correcto" para el revisor | No lo rechacé yo: el subagente halló que faltaba C-3 (neto que no cabe en `wNeto`). Los 200 casos dorados no lo cubren | Se completó solo en ese lote y el revisor lo dejó pasar |
| R3 | La API generada, que yo ya había aprobado. `revisor-paridad` la dejó en `RECHAZADO` por dos bordes: un id sin el cero inicial de un grupo devolvía la simulación (C-5), y `100E2147483647` respondía `500` en vez de `400` | Contradecían la spec. No los detectaron las pruebas, ni Claude Code, ni mi revisión con el chat. Claude Code sí había visto que la lectura del id era permisiva, pero no me avisó; la revisión con el chat también lo vio y lo consideró menor | Primero se escribieron las pruebas: 6 fallaron por la causa que indicó el revisor, y pasaron tras corregir |
| R3 | Un comando para reproducir los hallazgos, con 36 líneas ocultas y un `rm -rf` al final | No podía leerlo completo y la regla ya estaba en `CLAUDE.md`: Claude Code la incumplió | Lo rechacé antes de que se ejecutara. Tampoco ejecuté el script que lo reemplazó: pedí las pruebas en el repositorio |
| R4 | Un comando para probar los supuestos de su revisión, con 57 líneas ocultas | No podía leerlo completo. Claude Code volvió a incumplir la regla de `CLAUDE.md` | Lo guardó en un archivo temporal, lo revisé completo y aprobé ejecutarlo una vez |
| R4 | Tres supuestos de su revisión: deducir datos con una condición en `orden`, falsificar líneas del log y contar `1.35E7` como defecto | El primero no se confirmó, el segundo no se probó y el tercero es un número válido | Con el resultado de la prueba, descrito en "Límites conocidos de la revisión (R4)" |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno (R1 y R2) | – | El Reto 1 no incluyó código; los scripts del Reto 2 los escribió Claude Code |

## Límites conocidos del arnés (R2)

**Revisor `revisor-paridad`**
- Puede variar entre ejecuciones: en la primera ronda, el mismo problema fue rechazo en un lote y observación en el otro. Añadí una aclaración a sus criterios.
- La segunda ronda no probó la aclaración: Claude Code no había cargado las instrucciones nuevas. Tras reiniciar, la tercera dio lo esperado, pero es una sola ronda válida.
- La prueba era favorable: la spec y el reporte de paridad ya daban pistas. No ejecuta nada y no es una revisión de seguridad.

**Hooks**
- `git commit --no-verify` desde la terminal salta los controles, y cada clon debe activarlos. Después solo queda el CI, que no vigila `golden/` ni `legacy/`.
- Analizar el texto de un comando no cubre todas las formas de escribir en `golden/`; por eso se revisa también después y en el commit.
- `gitleaks` reconoce patrones: una contraseña común puede pasar.
- Ningún hook detecta un cambio de regla de negocio. Eso depende de `CLAUDE.md`, del revisor y de mi aprobación.
- El hook del commit no ejecuta las pruebas si solo cambia `reports/paridad.md`, aunque la prueba de paridad lee de ahí las diferencias aprobadas. Un cambio en esa tabla podría dejarla en rojo sin que el commit lo note; lo detectaría el CI.

**Comando `/migrar`**
- Solo se probó la primera etapa, en una sesión no interactiva. La pausa es una instrucción, no un bloqueo.

## Límites conocidos del servicio (R3)

**Prueba de PostgreSQL**
- `PersistenciaPostgresTest` y `ApiPostgresTest` **no corren en el commit ni en el CI**: sin `PRUEBA_POSTGRES=true` aparecen como omitidas. Un cambio que solo falle en PostgreSQL pasaría esos controles; hay que ejecutarlas a mano al tocar la persistencia o la API.
- Resultado real del 2026-12-26 sobre `80c2c2f`, con el script que revisé, en un contenedor temporal `postgres:16` (16.16): 104 pruebas, 0 fallos y 0 omitidas. Son 84 de la API y 20 de persistencia. Antes de corregir los hallazgos de la revisión fueron 99, también sin fallos.
- Antes, el mismo día y solo con `PersistenciaPostgresTest`, en un contenedor temporal `postgres:16` (16.16): la primera ejecución dio 17 de 20, con 3 fallos porque el error mostraba los datos de la fila. Tras el ajuste del driver, 20 de 20.
- El ajuste cubre los logs del servicio. El log propio del servidor PostgreSQL se configura aparte y puede seguir mostrando esos datos.

**API**
- No tiene autenticación y la spec no lo trata: quien alcance el puerto puede simular, y consultar cualquier id que conozca.
- Los logs se probaron con el nivel por defecto. Con `DEBUG` en Spring podrían aparecer datos de la solicitud.
- Las pruebas usan MockMvc, no un servidor real: los errores que Tomcat rechaza antes de llegar a Spring no tienen prueba. El revisor señaló dos casos sin comprobar: un id seguido de `;x=1` y uno con `%2F`.

## Límites conocidos de la revisión (R4)

- La prueba se ejecutó una vez, en H2 en memoria y con copias del SQL del PR. Confirmó que se puede leer un saldo de otra tabla y borrar simulaciones, que Flyway se detiene con dos V2, que las entradas inválidas fallan y que `double` no suma exacto.
- No confirmó la deducción de datos mediante `orden`: falló con la condición cierta y con la falsa, así que la prueba no distinguía los casos.
- No se compiló el PR ni se probó en PostgreSQL o por HTTP. El `500` ante entradas inválidas se deduce del código.
- No se comprobó si la credencial sigue vigente ni si hay un gateway que autentique antes del servicio.
- `revisor-paridad` no revisa seguridad: sus criterios son de paridad, dinero, pruebas y arquitectura. Lo que mencionó de seguridad no equivale a una revisión. Solo lee, y vio títulos de commits recientes, aunque no los informes anteriores.

## Prompts o patrones que funcionaron

Los prompts de los Retos 1 a 4 se prepararon con apoyo de Claude (chat), que además me ayudó a revisar el código y los scripts. En el Reto 4 también me ayudó a cruzar los dos informes y resumió el mío para pasárselo a Claude Code.

- R1: pedir primero el análisis solo del RPG y su DDS, y después contrastarlo con el documento y los casos dorados.
- R1: exigir números de línea y separar lo demostrado de lo supuesto. Así pude verificar a mano las líneas 116, 123 y 164-176 del RPG.
