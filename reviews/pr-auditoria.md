# Revisión del PR "Agrega auditoría de simulaciones"

> Rama `feature/auditoria-simulaciones`, commit `f821967`. Revisado el 22/12/2026.
> Revisión estática: se leyó el código, no se ejecutó. Las líneas son las de la rama del PR.

## 1. Decisión: pedir cambios

El PR no se puede fusionar así. Publica una contraseña, permite inyección SQL sin autenticación y registra
documentos de afiliados en el log. Además, no audita ninguna simulación, que es su propósito.

No se rechaza de forma definitiva porque la necesidad es válida y todo se puede corregir sobre la misma
rama. Para aprobarlo deben quedar resueltos los hallazgos 1 a 9; el 10 puede ir en otro cambio.

**Acción inmediata, sin esperar al PR:** rotar la credencial del hallazgo 1.

## 2. Hallazgos

| N.º | Severidad | Hallazgo | Ubicación |
| --- | --- | --- | --- |
| 1 | Crítica | Contraseña en el repositorio | `application-dev.yml:6` |
| 2 | Crítica | Inyección SQL | `AuditoriaJdbcRepository.java:33` |
| 3 | Alta | Documento del afiliado en el log | `AuditoriaController.java:28` |
| 4 | Alta | Lista registros con documentos, sin control de acceso | `AuditoriaController.java:27` |
| 5 | Alta | El cliente declara quién es el usuario auditado | `AuditoriaController.java:23` |
| 6 | Alta | Dinero en `double` y prueba desactivada para ocultarlo | `AuditoriaSimulacion.java:14` |
| 7 | Alta | No audita simulaciones | `ConsultarAuditoriaHandler.java:25` |
| 8 | Media | Rompe CQRS y Clean Architecture | `ConsultarAuditoriaHandler.java:4` |
| 9 | Media | Entrada sin validar y migración fuera de orden | `V2__auditoria_simulacion.sql:1` |
| 10 | Baja | Consulta sin límite | `AuditoriaJdbcRepository.java:33` |

Cada texto siguiente es el comentario para la línea indicada.

### 1. `application-dev.yml`, línea 6

**[Crítica] Contraseña en el repositorio.** El archivo publica el usuario, la contraseña y el host de la base
de desarrollo, y queda empaquetado en el JAR. Borrar la línea no basta, porque el valor sigue en el historial.

**Corrección:** rotar la credencial ya. Usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, como en
`application.yml`, y limpiar el historial de la rama.

### 2. `AuditoriaJdbcRepository.java`, línea 33

**[Crítica] Inyección SQL.** `motivo` y `orden` (línea 35) se concatenan en la consulta y llegan sin validar
desde la API. Con `GET /api/v1/auditoria/total/{motivo}`, un valor como `VI' OR '1'='1` anula el filtro, y con
`UNION` se podrían leer otras tablas.

**Corrección:** `WHERE motivo = ?` con parámetro. `ORDER BY` no admite parámetros para columnas, así que
`orden` debe traducirse desde una lista permitida. Agregar una prueba con un valor malicioso.

### 3. `AuditoriaController.java`, línea 28

**[Alta] Documento del afiliado en el log.** Se registra la solicitud completa, incluido
`numeroDocumentoAfiliado`. Ese campo no se usa para nada más: se pide solo para terminar en el log.

**Corrección:** eliminar el campo del contrato y registrar solo el evento y un id de correlación.

### 4. `AuditoriaController.java`, línea 27

**[Alta] Lista registros con documentos, sin control de acceso.** Con enviar `motivo: "VI"` se obtienen todos
los registros de ese motivo, con `numeroDocumento`. El servicio aún no tiene autenticación, pero la consulta
de simulaciones exige conocer un UUID; este endpoint permite listar en bloque.

**Corrección:** responder con un DTO sin documento y no habilitar el endpoint sin autenticación y un rol de
auditoría.

### 5. `AuditoriaController.java`, línea 23

**[Alta] El cliente declara quién es el usuario auditado.** `usuario` llega en el cuerpo, así que cualquiera
puede consultar a nombre de otra persona o dejarlo vacío. La auditoría pierde valor como evidencia.

**Corrección:** tomar la identidad del contexto autenticado y quitar `usuario` de la solicitud.

### 6. `AuditoriaSimulacion.java`, línea 14

**[Alta] Dinero en `double` y prueba desactivada para ocultarlo.** `double` no representa decimales exactos:
0,1 + 0,2 no da 0,3. Es justo lo que detecta `totalAprobadoSumaExacto`, desactivada con `@Disabled` porque
falla en el pipeline. El rendimiento no lo justifica en un total de dinero. También afecta la columna
`DOUBLE PRECISION` de la migración.

**Corrección:** `BigDecimal` en Java y `NUMERIC(13,0)` en la base. Reactivar la prueba sin agregar tolerancia.

### 7. `ConsultarAuditoriaHandler.java`, línea 25

**[Alta] No audita simulaciones.** La única llamada a `registrar` es esta, y guarda la consulta de la
auditoría con id `"N/A"`. Ninguna simulación deja rastro y el total aprobado siempre será cero. Además, el
usuario que consulta se guarda en `numero_documento`, y esas filas aparecen mezcladas en la consulta siguiente.

**Corrección:** registrar desde el comando que simula, en la misma transacción. Si se necesita auditar las
consultas, usar otra tabla con columnas propias.

### 8. `ConsultarAuditoriaHandler.java`, línea 4

**[Media] Rompe CQRS y Clean Architecture.** La capa de aplicación depende de una clase concreta de
infraestructura, y una consulta escribe en la base (línea 25). Si ese registro falla, falla también la lectura.

**Corrección:** definir un puerto en `domain/port` e implementarlo en infraestructura. Sacar la escritura de
la consulta.

### 9. `V2__auditoria_simulacion.sql`, línea 1

**[Media] Entrada sin validar y migración fuera de orden.** Un `motivo` de más de 2 caracteres o un `usuario`
de más de 20 no caben en la tabla: la API responde 500 y el intento queda sin auditar. Faltan `NOT NULL` en
las columnas. Además, la rama de modernización ya tiene una migración `V3`; donde se haya aplicado, Flyway
no aceptará después una `V2` con su configuración por defecto.

**Corrección:** agregar `@Valid` con restricciones en la API, `NOT NULL` en la tabla y renumerar la migración
con el siguiente número libre al momento de fusionar.

### 10. `AuditoriaJdbcRepository.java`, línea 33

**[Baja] Consulta sin límite.** Carga en memoria todos los registros del motivo, también para calcular el total.

**Corrección:** paginar con un tamaño máximo y calcular el total con `SUM` en la base.

## 3. Quién encontró qué

Se hicieron dos lecturas independientes, ambas con IA: la del subagente `revisor-seguridad`, que solo recibió
la rama, y la del agente principal de Claude Code, terminada antes de ver ese informe.

**Aporte del desarrollador:** no agregó hallazgos propios sobre este PR; publicó la revisión en GitHub. Su
análisis se concentró en los defectos del legado: señaló el retiro sobre un saldo inexistente y el conteo de
antigüedad por meses, y decidió dejarlos como deuda técnica (`reports/paridad.md`, DT-01 a DT-03).

| Origen | Hallazgos |
| --- | --- |
| Ambas lecturas | 1 a 10. El agente dejó en "fuera de foco", con una línea y sin severidad, el uso de `double` (6), la falta de auditoría de simulaciones (7), CQRS y arquitectura (8) y el orden de migraciones (9) |
| Solo el agente | El total numérico sirve para extraer datos de otras tablas; un salto de línea puede falsificar entradas del log |
| Solo la segunda lectura | Las filas de consulta se mezclan en los resultados siguientes (7); si falla el registro, falla la lectura (8) |

El aporte principal de la segunda lectura fue la prioridad: que el PR no cumple su propósito y que calcula mal
el dinero pesa tanto como los problemas de seguridad.

## 4. Qué se descartó o cambió del informe del agente

| Lo que dijo el agente | Decisión | Razón |
| --- | --- | --- |
| La prueba desactivada es un hallazgo de seguridad medio | Se unió al 6 y subió a alta | El problema de fondo es el cálculo de dinero, no la configuración de seguridad |
| La inyección podría borrar datos con varias sentencias | No se incluyó en el comentario | El propio agente aclaró que no lo comprobó, y la severidad ya es crítica sin eso |
| Consulta sin límite, severidad media | Bajó a baja | No bloquea: el volumen actual es nulo y el endpoint debe rediseñarse |
| Falsificación de entradas del log | No se comenta aparte | Desaparece con la corrección del 3 |
| Posibles implicaciones de la Ley 1581 y la Circular 007 | Fuera de los comentarios | El caso es ficticio. En un proyecto real lo validaría el área jurídica o de cumplimiento |

## 5. Comentario de cierre para GitHub (Request changes)

> Gracias por el aporte: la auditoría hace falta, pero pido cambios antes de fusionar. Bloquean la contraseña
> publicada, que se debe rotar ya, la inyección SQL y la exposición de documentos. También hay dos problemas
> de fondo: el PR no registra ninguna simulación y suma dinero con `double`, con la prueba que lo detecta
> desactivada. Dejé la corrección propuesta en cada línea. Sugiero empezar por el registro desde el comando de
> simulación, porque cambia el diseño de lo demás.
