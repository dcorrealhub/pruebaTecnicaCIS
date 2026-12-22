# Revisión del PR "Agrega auditoría de simulaciones"

- Rama: `feature/auditoria-simulaciones` (`f821967`), comparada contra `d52eb24`.
- Fecha: 22/12/2026.
- **Veredicto: pedir cambios.** Hay inyección SQL, datos del afiliado en logs, base de datos y respuestas, y
  endpoints que la spec no pide, sin autenticación.

Las líneas son las del archivo nuevo en la rama del PR. Salvo la migración y la prueba, los archivos están
bajo `service/src/main/java/co/com/proteccion/cis/retiros/`. La revisión fue por lectura: no se ejecutó el
código del PR, así que el efecto en ejecución de cada escenario es deducido.

## 1. Qué encontró el agente (revisor-seguridad y revision-diff)

### Bloqueantes

| # | Archivo y línea | Hallazgo | Corrección propuesta | Fuente |
| --- | --- | --- | --- | --- |
| H1 | `AuditoriaJdbcRepository.java:33` | Inyección SQL: `motivo` concatenado en el `WHERE`, alcanzable por `GET` y `POST` | Parámetro enlazado y validación contra los motivos válidos | Ambos |
| H2 | `AuditoriaJdbcRepository.java:35` | Inyección SQL: `orden` concatenado en el `ORDER BY` | Lista blanca traducida a fragmentos SQL fijos | Ambos |
| H3 | `AuditoriaController.java:28` | El log escribe la petición completa, incluido el documento del afiliado | Quitar el log o registrar solo un identificador y el resultado | Ambos |
| H4 | `AuditoriaController.java:26` y `:32` | Endpoints que la spec no pide, sin autenticación, que devuelven documentos y montos | Retirarlos; si el negocio los pide, especificarlos con autenticación, DTO mínimo y paginación | revisor-seguridad |
| H5 | `V2__auditoria_simulacion.sql:4`, `AuditoriaSimulacion.java:11`, `AuditoriaController.java:24` | Se agrega el documento del afiliado, prohibido por la spec | Eliminar la columna y los campos | Ambos |
| H7 | `ConsultarAuditoriaHandler.java:4` y `:11` | La capa `application` depende de infraestructura y de Spring, contra Clean Architecture | Definir un puerto en el dominio y registrar el caso de uso desde infraestructura | Ambos |
| H8 | `ConsultarAuditoriaHandler.java:25` | La consulta escribe, contra CQRS | Separar el registro de la auditoría como comando | Ambos |
| H9 | `ConsultarAuditoriaHandlerTest.java:15` | Prueba desactivada con `@Disabled`, que oculta el error de decimales | Usar `BigDecimal` y reactivar la prueba | Ambos |

### Altas

| # | Archivo y línea | Hallazgo | Corrección propuesta | Fuente |
| --- | --- | --- | --- | --- |
| H10 | `AuditoriaSimulacion.java:14` | Dinero en `double`, también en la tabla, el repositorio y el total | `BigDecimal` y `NUMERIC` | Ambos |
| H11 | `ConsultarAuditoriaHandler.java:26` | `usuario` llega en el cuerpo, es falsificable y se guarda en `numero_documento` | Tomar la identidad del contexto autenticado, en columna propia | revisor-seguridad |
| H12 | `ConsultarAuditoriaHandler.java:23` | No se audita ninguna simulación, solo consultas con monto 0: el total siempre daría 0 | Auditar desde el comando de simulación | Ambos |

### Medias y bajas

| # | Severidad | Archivo y línea | Hallazgo | Fuente |
| --- | --- | --- | --- | --- |
| H13 | Media | `AuditoriaController.java:29` | Entradas sin validar | revisor-seguridad |
| H14 | Media | `ConsultarAuditoriaHandler.java:25` | Cada consulta inserta una fila con el mismo `motivo`, que contamina las siguientes | revision-diff |
| H15 | Baja | `AuditoriaJdbcRepository.java:32` | Sin paginación ni índice | revision-diff |
| H16 | Baja | `V2__auditoria_simulacion.sql:1` y `AuditoriaJdbcRepository.java:44` | Columnas sin `NOT NULL`; una fecha nula causaría un error al leer | revision-diff |

### `application-dev.yml`

El agente no lo revisó: las reglas de permisos de la sesión impiden leer archivos `.yml`. Ver la sección de
resultados del candidato.

## 2. Qué encontré yo

<!-- Pendiente: hallazgos propios del candidato. -->

_Pendiente._

### Resultado de mi revisión de `application-dev.yml`

<!-- Pendiente. No copiar valores de credenciales: indicar la línea y pedir su rotación. -->

_Pendiente._

## 3. Qué descartamos o cambiamos

| # | Propuesta del agente | Decisión | Por qué |
| --- | --- | --- | --- |
| H6 | Bloqueante: la migración `V2__auditoria_simulacion.sql` choca con `V2__crear_tabla_simulacion.sql` | Descartado | El PR parte de la V1; no choca |
| H7 | Se apoyaba en que `ArquitecturaDominioTest` fallaría | Reformulado | El hallazgo se sostiene por la dependencia entre capas, sin mencionar esa prueba |
