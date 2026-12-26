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

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Un script de más de 300 líneas que editaba `spec/spec.md` y lo comprobaba a la vez | No podía revisarlo. Pedí ediciones visibles y comprobaciones cortas de solo lectura | Revisé las diferencias antes de aceptarlas y consulté con el chat las que me generaban dudas |
| R1 | Su primer script de comparación cargó 0 festivos del RPG | No la rechacé yo: Claude Code detectó el fallo y lo corrigió. Ningún caso dorado lo habría detectado | Claude Code repitió la prueba con los 36 festivos: 200 de 200 casos, igual que antes |
| R2 | Editar `.claude/` con un script, y un comando de más de 270 líneas en la terminal | No podía leerlos antes de aprobarlos. Ambas reglas quedaron en `CLAUDE.md` | Desde entonces pedí ediciones visibles, y los scripts largos se revisaron en un archivo, con apoyo del chat, antes de ejecutarlos |
| R2 | `probar-hooks.sh`: si fallaba `mktemp`, podía ejecutar `git reset --hard` y `git clean` en el repositorio real | Podía borrar trabajo. Lo detecté con apoyo del chat, antes de ejecutarlo | La versión nueva termina si algo falla y comprueba que la raíz de Git sea la temporal |
| R2 | Hooks que, sin permiso de ejecución, dejaban pasar la acción | Un control averiado debe bloquear. Lo detecté con apoyo del chat, a partir de un error en pantalla | Se invocan con `bash … \|\| exit 2`; 56 de 56 comprobaciones, incluidas las de hooks averiados |
| R2 | Un lote de prueba "correcto" para el revisor | No lo rechacé yo: el subagente halló que faltaba C-3 (neto que no cabe en `wNeto`). Los 200 casos dorados no lo cubren | Se completó solo en ese lote y el revisor lo dejó pasar |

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

**Comando `/migrar`**
- Solo se probó la primera etapa, en una sesión no interactiva. La pausa es una instrucción, no un bloqueo.

## Límites conocidos del servicio (R3)

**Prueba de PostgreSQL**
- `PersistenciaPostgresTest` **no corre en el commit ni en el CI**: sin `PRUEBA_POSTGRES=true` aparece como omitida. Un cambio que solo falle en PostgreSQL pasaría esos controles; hay que ejecutarla a mano al tocar la persistencia.
- Resultado real del 2026-12-26, en un contenedor temporal `postgres:16` (16.16): la primera ejecución dio 17 de 20, con 3 fallos porque el error mostraba los datos de la fila. Tras el ajuste del driver, 20 de 20.
- El ajuste cubre los logs del servicio. El log propio del servidor PostgreSQL se configura aparte y puede seguir mostrando esos datos.

## Prompts o patrones que funcionaron

Los prompts de los Retos 1 y 2 se prepararon con apoyo de Claude (chat).

- R1: pedir primero el análisis solo del RPG y su DDS, y después contrastarlo con el documento y los casos dorados.
- R1: exigir números de línea y separar lo demostrado de lo supuesto. Así pude verificar a mano las líneas 116, 123 y 164-176 del RPG.
