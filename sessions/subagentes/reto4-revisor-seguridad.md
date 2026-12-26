# Subagente revisor-seguridad: PR del Reto 4

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 10:31:55

> Revisa el diff target/revision.diff.
>
> Es un pull request de otro desarrollador, «Agrega auditoría de simulaciones» (rama feature/auditoria-simulaciones), que sale del kit inicial. Lo que quería lograr es registrar las simulaciones de retiro y permitir consultar ese registro. Los archivos del disco son de otra rama: úsalos solo como contexto.
>
> No tengo resultados de pruebas. Aplica tus criterios y responde con tu formato, citando el número de línea del lado nuevo.

## Claude · 10:31:56

*Herramientas: Read 5, Grep 3, Glob 1.*

**Informe final:**

> VEREDICTO: RECHAZADO
>
> Hay 2 hallazgos críticos, 4 altos, 1 medio y 1 bajo. Las líneas citadas son las del lado nuevo del diff. El diff sale del kit inicial y el disco es de otra rama, así que usé el disco solo como contexto.
>
> ### 1. [CRÍTICA] Inyección SQL en `motivo` y en `orden` (A03)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:33 y :35
> - Evidencia:
>   - Línea 33: `String sql = "SELECT * FROM auditoria_simulacion WHERE motivo = '" + motivo + "'";`
>   - Línea 35: `sql += " ORDER BY " + orden;`
> - Recorrido del dato, sin validación en ninguna capa:
>   - `POST /api/v1/auditoria/consultas`: `AuditoriaController.java:27` y `:29` → `ConsultarAuditoriaHandler.java:24` → líneas 33 y 35.
>   - `GET /api/v1/auditoria/total/{motivo}`: `AuditoriaController.java:33` y `:34` → `ConsultarAuditoriaHandler.java:35` → línea 33.
> - Riesgo: cualquiera que alcance la API, sin autenticarse, puede alterar la consulta.
>   - Con un `UNION` en `motivo` puede leer otras tablas a las que tenga acceso el usuario de la base. En el `GET`, el resultado sale por la suma.
>   - El `POST` no abre una transacción de solo lectura. Si el driver acepta varias sentencias, también podría modificar o borrar datos.
> - Corrección:
>   - Usar `WHERE motivo = ?` y pasar el valor como parámetro.
>   - `ORDER BY` no admite parámetros: traducir `orden` con una lista cerrada (por ejemplo, un `enum`) a columnas fijas y responder `400` a cualquier otro valor.
>
> ### 2. [CRÍTICA] Contraseña de base de datos en el repositorio (A07, A05)
> - Lugar: service/src/main/resources/application-dev.yml:6
> - Evidencia: `password: <oculto>`
> - Riesgo: quien lea el repositorio o el jar obtiene la credencial. Las líneas 4 y 5 añaden el servidor interno, la base y el usuario. Es un entorno compartido, según la línea 1. Incumple `CLAUDE.md` y la sección 5.4 de la spec.
> - Corrección:
>   - Rotar la contraseña ya: borrarla en otro commit no la quita del historial de la rama.
>   - Usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, sin valor por defecto para la contraseña.
>   - Limpiar el historial de la rama antes de integrar.
>
> ### 3. [ALTA] Los endpoints entregan en bloque datos de simulaciones ajenas (A01)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:27 y :33
> - Evidencia:
>   - Línea 27: `public List<AuditoriaSimulacion> consultar(@RequestBody ConsultaAuditoriaRequest request) {`
>   - Línea 33: `public double total(@PathVariable String motivo) {`
> - Riesgo: con solo enviar `VI` o `ED`, un cliente anónimo recibe todos los registros de ese motivo, con `idSimulacion`, `numeroDocumento` y `montoAprobado` (`AuditoriaSimulacion.java:10`, `:11` y `:14`). Los `id` obtenidos permitirían además consultar cada simulación completa. La spec deja la autenticación fuera del alcance, pero este cambio expone datos nuevos, y la sección 5 no contempla estos endpoints.
> - Corrección: no publicar la auditoría en esta API mientras no haya autenticación y un rol de auditor. Si se necesita, acordarla primero en la spec y responder con un DTO mínimo, sin documento ni monto.
>
> ### 4. [ALTA] El cuerpo completo de la solicitud va al log (A09)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:28
> - Evidencia: `log.info("Consulta de auditoría recibida: {}", request);`
> - Riesgo: `request` es un `record`, así que su `toString()` escribe todos los campos, incluido `numeroDocumentoAfiliado` (línea 24). Quien lea los logs ve documentos de afiliados. Como el texto es libre, un cliente también puede meter saltos de línea y falsificar entradas.
> - Corrección: quitar esa línea o registrar solo el evento y la cantidad de resultados. Eliminar `numeroDocumentoAfiliado` de la solicitud, porque nada más lo usa.
>
> ### 5. [ALTA] Entrada sin validar y rastro de auditoría falsificable (A04, A03)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:23 y :27; service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:26
> - Evidencia:
>   - Controlador, línea 23: `public record ConsultaAuditoriaRequest(String motivo, String orden, String usuario,`
>   - Handler, línea 26: `"N/A", usuario, motivo, "CONSULTA", 0, "CONSULTA_AUDITORIA", LocalDateTime.now()));`
> - Riesgo:
>   - No hay restricciones ni `@Valid`. Los campos aceptan nulos y cualquier tamaño, y llegan a la base.
>   - `usuario` lo escribe el propio cliente. Cualquiera puede consultar en nombre de otro o sin nombre, y el rastro de "quién consultó" no prueba nada. Además se guarda en la columna `numero_documento`.
>   - Un `usuario` de más de 20 caracteres o un `motivo` de más de 2 no caben en la tabla (`V2__auditoria_simulacion.sql:4` y `:5`). El `INSERT` falla después de leer los datos y un error del cliente termina como fallo interno, no como `400`.
> - Corrección:
>   - Validar `motivo` contra `VI` y `ED`, y los demás campos con obligatoriedad y tamaño máximo, respondiendo `400` en `application/problem+json`.
>   - Tomar la identidad de la sesión autenticada, nunca del cuerpo, y guardarla en una columna propia.
>
> ### 6. [ALTA] La auditoría guarda documento y monto en claro (A09)
> - Lugar: service/src/main/resources/db/migration/V2__auditoria_simulacion.sql:4 y :7; service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:24-25
> - Evidencia:
>   - Migración, línea 4: `numero_documento VARCHAR(20),`
>   - Migración, línea 7: `monto_aprobado   DOUBLE PRECISION,`
> - Riesgo: la tabla asocia a cada persona con su monto, y los hallazgos 1 y 3 la dejan al alcance de un anónimo. El modelo de la spec (sección 4.1) no incluye el documento, así que se empieza a guardar un dato personal nuevo.
> - Matiz: en este diff, la única escritura guarda monto `0` y el `usuario` en lugar del documento. El riesgo se materializa en cuanto se registren simulaciones, que es el propósito del cambio.
> - Corrección: guardar solo `id_simulacion`, código de resultado, evento, fecha y actor. El monto ya se obtiene de la simulación por su `id`.
>
> ### 7. [MEDIA] Consultas sin límite (A04)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:33 y :37
> - Evidencia: el `SELECT *` de la línea 33 no tiene `LIMIT`, y `return jdbc.query(sql, (rs, n) -> new AuditoriaSimulacion(` carga todas las filas en memoria.
> - Riesgo: cada consulta por `POST` inserta otra fila con el mismo `motivo` (`ConsultarAuditoriaHandler.java:25-26`), así que las respuestas crecen con el uso. Un cliente que repita la llamada puede agotar la memoria o la base. El total también carga todas las filas para sumarlas en Java.
> - Corrección: paginar con un tamaño máximo fijo y calcular el total con `SUM` en SQL, sobre los eventos de simulación.
>
> ### 8. [BAJA] La consulta del total no deja rastro (A09)
> - Lugar: service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:34-35
> - Evidencia: `return AuditoriaSimulacion.totalAprobado(repositorio.buscarPorMotivo(motivo, null));`
> - Riesgo: el `POST` registra la consulta, pero el `GET /total/{motivo}` lee los mismos datos sin registrar nada.
> - Corrección: registrar también ese acceso, o retirar el endpoint.
>
> ### Fuera de los criterios de seguridad, pero relevante para quien integra
> - **No cumple el objetivo:** `registrar` solo se llama al consultar la auditoría (`ConsultarAuditoriaHandler.java:25`). Ninguna simulación queda registrada con este diff.
> - **Prueba desactivada que oculta un defecto real:** `ConsultarAuditoriaHandlerTest.java:15` desactiva `totalAprobadoSumaExacto`. Falla porque los montos son `double` (`AuditoriaSimulacion.java:14` y `:23`, y `V2__auditoria_simulacion.sql:7`), algo prohibido por `CLAUDE.md` y la sección 4.1. La corrección es `BigDecimal` con `NUMERIC(13,0)`, no desactivar la prueba. No la conté como prueba de seguridad eliminada.
> - **Choque de migraciones:** en el disco (otra rama) ya existe `V2__calendario_festivos.sql`. Si se juntan, Flyway no admite dos migraciones `V2`.
> - **Arquitectura:** `ConsultarAuditoriaHandler.java:4` depende de `infrastructure.persistence`, contra las capas de `CLAUDE.md`.
>
> Revisado: los 6 archivos del diff completos (`ConsultarAuditoriaHandler.java`, `AuditoriaSimulacion.java`, `AuditoriaJdbcRepository.java`, `AuditoriaController.java`, `application-dev.yml`, `V2__auditoria_simulacion.sql`) y la prueba `ConsultarAuditoriaHandlerTest.java`. Como contexto: `CLAUDE.md`, las secciones 4 y 5 de `spec/spec.md` y, del disco, `application.yml`, `V1__esquema_inicial.sql` y `ManejadorErrores.java`. No encontré textos en el diff que intenten dirigir la revisión.
>
> No verificado:
> - Que el código compile o que las pruebas pasen: no recibí resultados ni ejecuté nada.
> - La explotación práctica de la inyección, incluidas las sentencias múltiples: la conclusión sale de leer el código.
> - Si la contraseña sigue vigente o si el servidor es accesible.
> - Qué devuelve la API ante un fallo de SQL en la rama del PR: el diff no trae manejador de errores. El del disco es de otra rama y no sirve como garantía.
> - Si existe un control de acceso delante del servicio (gateway o red).
