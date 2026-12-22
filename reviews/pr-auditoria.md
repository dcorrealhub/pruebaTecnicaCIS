# Revisión del PR "Agrega auditoría de simulaciones"

- **Rama:** `feature/auditoria-simulaciones` (1 commit: `f821967`)
- **Alcance:** 7 archivos nuevos (handler de consulta, modelo, repositorio JDBC, controlador, `application-dev.yml`, migración V2 y prueba)
- **Revisor:** Samuel Salgado, con apoyo del subagente `revisor-seguridad` (criterios S1–S10 de `.claude/agents/revisor-seguridad.md`)

## Decisión: ❌ PEDIR CAMBIOS (bloqueante)

La necesidad es válida: auditar las simulaciones es razonable en un entorno SFC. Por eso no rechazo el PR de plano. Pero en su estado actual **no se puede fusionar**:

1. Tiene una **inyección SQL** explotable desde un endpoint público.
2. Tiene **credenciales y un host interno** versionados.
3. **Expone y registra en logs datos personales** (número de documento) sin autenticación.
4. **Suma dinero con `double`**, y **desactiva la prueba** que lo demuestra.

**Acción inmediata, con independencia del PR:** la contraseña de `application-dev.yml` ya está en el historial del remoto, así que hay que darla por comprometida. Se debe **rotar ya** en el ambiente de desarrollo. Borrar el archivo en un commit nuevo no basta, porque el secreto sigue en el historial. Hay que **recrear la rama** sin ese commit (o reescribir su historial) después de rotar la contraseña.

## Hallazgos

Las líneas se cuentan desde el inicio de cada archivo nuevo.

| # | Severidad | Archivo:línea | Hallazgo | Criterio |
|---|---|---|---|---|
| 1 | **Crítica** | `AuditoriaJdbcRepository.java:33-36` | Inyección SQL: `motivo` se concatena en el `WHERE` y `orden` se concatena en el `ORDER BY`. Con `motivo = "' OR '1'='1"` se obtiene toda la tabla; con `orden` se pueden inyectar subconsultas o hacer ataques a ciegas. | S1 |
| 2 | **Crítica** | `application-dev.yml:4-6` | Contraseña en texto plano y host interno `db-dev-retiros.interno` versionados. Además, el job `gitleaks` del CI va a fallar con este PR. | S2 |
| 3 | **Alta** | `AuditoriaController.java:28` | `log.info("...{}", request)` registra el record completo, que incluye `numeroDocumentoAfiliado` y `usuario`. Con `DEBUG` activado en `application-dev.yml:9` (`co.com.proteccion: DEBUG`), aún se registra más. | S3 |
| 4 | **Alta** | `AuditoriaController.java:23-24` y `ConsultarAuditoriaHandler.java:25-26` | La identidad del auditor (`usuario`) la envía el cliente en el body, así que cualquiera puede suplantar a otro en la pista de auditoría. Una auditoría que se puede falsificar no sirve como evidencia. No hay autenticación ni autorización en `/api/v1/auditoria/**`. | S5 |
| 5 | **Alta** | `AuditoriaSimulacion.java:11` y `buscarPorMotivo` | El endpoint devuelve `numeroDocumento` de **todos** los afiliados de un motivo, sin paginar ni minimizar. Además, `numeroDocumentoAfiliado` llega en el request pero no se usa: es un dato personal recolectado sin propósito. | S7 |
| 6 | **Alta** | `AuditoriaSimulacion.java:14, 23-28`; `V2__auditoria_simulacion.sql:7`; `AuditoriaJdbcRepository.java:42`; `AuditoriaController.java:34` | Dinero en `double` en el modelo, en `rs.getDouble`, en el total del endpoint y en `DOUBLE PRECISION` en la base de datos. Lo de "es más rápido" no aplica: sumar miles de `BigDecimal` toma milisegundos, y el reporte diario no es una ruta crítica. El `* 1.0` no hace nada. | S4 |
| 7 | **Alta** | `ConsultarAuditoriaHandlerTest.java:14-15` | `@Disabled("Falla en el pipeline por diferencia de decimales")`: la prueba **demuestra** el defecto del hallazgo 6 (`0.1 + 0.2 != 0.3`) y se desactivó para que el pipeline pase. Hay que corregir el código, no la prueba. | S6 |
| 8 | **Media** | `ConsultarAuditoriaHandler.java:23-27` | CQRS roto: el handler de **consulta** escribe (`repositorio.registrar(...)`). Además, la consulta usa `POST /consultas` en vez de `GET`. | S10 |
| 9 | **Media** | `ConsultarAuditoriaHandler.java:4` | Clean Architecture rota: la capa de aplicación depende de la clase concreta `infrastructure.persistence.AuditoriaJdbcRepository`. Falta un puerto en `domain/port`. | Arquitectura |
| 10 | **Media** | `V2__auditoria_simulacion.sql` | **Choque de versiones Flyway**: la rama de la simulación ya tiene `V2__simulacion_retiro.sql` (y V3). Al integrar, Flyway falla con *"Found more than one migration with version 2"*. Hay que renumerar a la siguiente versión libre. | Integración |
| 11 | **Media** | `V2__auditoria_simulacion.sql` | Tabla sin `NOT NULL`, sin índice por `motivo` (que es el filtro de la consulta), `fecha_evento TIMESTAMP` sin zona horaria, `id_simulacion` sin relación con la simulación. | Observación |
| 12 | **Baja** | `ConsultarAuditoriaHandler.java:26`; `AuditoriaJdbcRepository.java:44` | `LocalDateTime.now()` sin `Clock` (no se puede probar). `rs.getTimestamp(...).toLocalDateTime()` lanza NPE si la fecha es nula. Valores mágicos (`"N/A"`, `"CONSULTA"`) que mezclan el acceso a la auditoría con los eventos de simulación en la misma tabla. | Observación |
| 13 | **Baja** | Commit `f821967` | Un solo commit con 7 archivos de distinta naturaleza (configuración, migración, API, prueba). Las pruebas no cubren el repositorio ni el controlador. | Proceso |

## Cambios que pido para aprobar

1. **Rotar la contraseña** y recrear la rama sin el commit que la contiene. Eliminar `application-dev.yml`: la configuración va por variables de entorno (`.env.example`).
2. SQL **parametrizado**, y `orden` validado contra una **lista blanca** de columnas (`fecha_evento`, `codigo_resultado`) con dirección `ASC`/`DESC` fija.
3. Usuario auditor tomado del **contexto de seguridad** (token), no del body. Endpoints protegidos y restringidos a un rol de auditoría.
4. Respuesta **sin** `numeroDocumento` (o enmascarado), paginada, y quitar `numeroDocumentoAfiliado` del request.
5. `BigDecimal` en modelo y total, `NUMERIC(13,0)` en la base de datos, y **reactivar la prueba** con `BigDecimal` (`0.10 + 0.20 = 0.30`).
6. Separar comando y consulta: `GET` para consultar y registrar el acceso en un **comando aparte** (o un interceptor). Agregar un puerto `AuditoriaRepository` en el dominio.
7. Logs solo con ids técnicos (nunca el request completo) y `INFO` como nivel por defecto.
8. Renumerar la migración, agregar `NOT NULL`, el índice por `motivo` y `TIMESTAMP WITH TIME ZONE`, y usar `Clock` inyectado.

## Comentarios en las líneas del diff

Listos para pegar en GitHub, cada uno sobre su línea.

> **`AuditoriaJdbcRepository.java` L33** · 🔴 Crítica · Inyección SQL
> `motivo` se concatena directo en el SQL. Con `' OR '1'='1` se lee toda la tabla. Usa un parámetro: `jdbc.query("SELECT ... WHERE motivo = ?", mapper, motivo)`.

> **`AuditoriaJdbcRepository.java` L35** · 🔴 Crítica · Inyección por ORDER BY
> `orden` no se puede parametrizar con `?`, así que debe validarse contra una lista blanca: `Map.of("fecha", "fecha_evento", "codigo", "codigo_resultado")`. Cualquier otro valor → 400.

> **`application-dev.yml` L6** · 🔴 Crítica · Secreto versionado
> La contraseña y el host interno quedaron en el repo y en el historial remoto. Hay que rotarla ya, eliminar este archivo y usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`. Con esto, gitleaks del CI va a fallar.

> **`AuditoriaController.java` L28** · 🟠 Alta · Datos personales en logs
> Se registra el request completo, que incluye el número de documento. Registra solo ids técnicos (por ejemplo, el id de correlación).

> **`AuditoriaController.java` L23** · 🟠 Alta · Identidad suplantable
> `usuario` viene del cliente, así que cualquiera puede registrar consultas a nombre de otro. Hay que tomarlo del `SecurityContext`. `numeroDocumentoAfiliado` no se usa: elimínalo.

> **`AuditoriaSimulacion.java` L14** · 🟠 Alta · Dinero en double
> `double` acumula error al sumar (la prueba desactivada lo demuestra). Usa `BigDecimal` aquí, en el total y en la BD (`NUMERIC`). La diferencia de rendimiento no es relevante para un reporte diario.

> **`ConsultarAuditoriaHandlerTest.java` L15** · 🟠 Alta · Prueba desactivada
> Esta prueba está detectando un defecto real. Desactivarla oculta el problema. Reactívala y corrige el tipo de dato.

> **`ConsultarAuditoriaHandler.java` L25** · 🟡 Media · CQRS
> Un handler de consulta no debería escribir. Mueve el registro del acceso a un comando o interceptor, y cambia el endpoint a `GET`.

> **`V2__auditoria_simulacion.sql` L1** · 🟡 Media · Versión Flyway
> Ya existe una migración V2 en la rama de la simulación. Renumera a la siguiente versión libre para evitar el fallo *"more than one migration with version 2"*.

**Revisión de GitHub:** *Request changes*, con el resumen de la sección "Decisión".

## Agente vs. mi criterio

| | Detalle |
|---|---|
| **Lo que cubren los criterios del agente** | S1 (inyección SQL en `WHERE` y en `ORDER BY`), S2 (contraseña y host), S3 (request completo en el log), S4 (`double` y `DOUBLE PRECISION`), S5 (usuario desde el body y sin autenticación), S6 (`@Disabled`), S7 (documento expuesto) y S10 (escritura en un handler de consulta). |
| **Lo que encontré yo, fuera del foco del agente** | El **choque de versiones de Flyway** con mi rama (el agente revisa el diff aislado y no conoce la otra rama). La **rotación obligatoria** del secreto por estar en el historial, más allá de borrarlo. Que la **pista de auditoría sea falsificable**, que es un problema de cumplimiento y no solo de código. Que la prueba desactivada es precisamente la evidencia del defecto del `double`. Que el log en `DEBUG` agrava la exposición. |
| **Lo que descarto o rebajo de lo que marque el agente** | "Falta autenticación en todo el servicio": no lo incluyo como hallazgo de **este** PR, porque el servicio base tampoco la tiene. Queda como tarea transversal y en este PR solo exijo proteger los endpoints de auditoría. Tampoco cuento como hallazgos separados "falta índice" ni "`LocalDateTime.now()`": son observaciones de baja severidad que no deberían bloquear por sí solas. Las agrupé en el 11 y el 12 para no inflar la revisión. |

> Nota de proceso: en esta práctica no tenía Claude Code instalado, así que no ejecuté el subagente. La fila "Lo que cubren los criterios del agente" mapea los hallazgos a sus criterios S1–S10. En la prueba real, ejecuta el subagente y llena esta tabla con **su salida literal**.
