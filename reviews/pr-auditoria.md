# Revisión del PR: Agrega auditoría de simulaciones

| | |
| --- | --- |
| Pull request | https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1 |
| Commit revisado | `f821967`, 7 archivos nuevos |
| Fecha | 2026-12-28 |
| **Decisión** | **Pedir cambios (Request changes)** |
| Método | Lectura completa del código por el subagente `revisor-seguridad` y por la sesión principal de Claude Code. Después se ejecutó en copias aisladas, con datos inventados y un PostgreSQL 16 temporal |

## Por qué no se aprueba

1. **Permite leer y borrar datos sin autenticarse.** Dos parámetros llegan al SQL concatenados. En la prueba, una sola solicitud vació la tabla de auditoría.
2. **Publica la contraseña de la base compartida.** Hay que rotarla ya, se fusione o no el PR.
3. **No cumple su objetivo.** Nada registra las simulaciones, así que el total del reporte sería siempre 0.

La urgencia del cierre de mes no cambia la decisión: fusionarlo hoy expondría datos y entregaría un reporte vacío. Se piden cambios en vez de rechazar la idea porque la necesidad es válida y los problemas se pueden corregir.

**Acción inmediata, fuera del PR:** rotar la contraseña de `retiros_app` y revisar los accesos recientes a esa base.

## Qué se comprobó ejecutándolo

| Prueba | Resultado | Hallazgo |
| --- | --- | --- |
| Total con motivo `X`, que no existe, y con `X' OR '1'='1` | 0.0 y 500.3: la condición inyectada suma todos los motivos | 1 |
| `orden` con `1; DELETE FROM auditoria_simulacion` | La tabla pasó de 3 filas a 0, aunque la solicitud terminó en error | 1 |
| Total después de tres consultas, solo con lo que escribe el PR | 0.0 | 3 |
| Consulta con `usuario` = `suplantado` | Se acepta, y ese valor queda en `numero_documento` | 4 y 6 |
| Consulta con un documento ficticio | El documento aparece completo en el log | 5 |
| Total de 0.1 y 0.2, y la prueba deshabilitada, ya activa | 0.30000000000000004 en ambos; la prueba falla | 7 |
| Los mismos montos, uno de hace 40 días y otro de hoy | El total "diario" incluye los dos | 8 |
| La misma consulta tres veces | La tabla pasa a 1, 2 y 3 filas | 11 |
| Motivo `VIVIENDA` | Falla al guardar: la columna admite 2 caracteres | 12 |

## Hallazgos que bloquean

### 1. [Crítica] Inyección SQL en `motivo` y `orden`
- **Línea:** `AuditoriaJdbcRepository.java:33` y `:35`
- **Problema:** ambos valores vienen de la solicitud y se concatenan. Con `GET /total/{motivo}` se pueden agregar condiciones o un `UNION` para leer otras tablas. `orden` acepta incluso otras sentencias: en la prueba, un `DELETE` vació la tabla.
- **Corrección:** `WHERE motivo = ?`, y traducir `orden` con una lista cerrada de columnas y direcciones. `ORDER BY` no admite parámetros.

### 2. [Crítica] Contraseña escrita en el repositorio
- **Línea:** `application-dev.yml:6`
- **Problema:** quedan expuestos el servidor, el usuario y la contraseña del ambiente compartido. También irían dentro del JAR.
- **Corrección:** rotarla, usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, y rehacer la rama. Borrarla en otro commit no la quita del historial.

### 3. [Alta] La auditoría no registra simulaciones
- **Línea:** `ConsultarAuditoriaHandler.java:25`
- **Problema:** es el único lugar que escribe en la tabla, y solo guarda consultas con monto 0. El total por motivo será siempre 0.
- **Corrección:** registrar el evento cuando se crea la simulación, con su id, código y monto, y probar el flujo completo.

### 4. [Alta] Sin control de acceso, y la identidad la declara el cliente
- **Línea:** `AuditoriaController.java:26` y `:29`
- **Problema:** basta enviar un motivo para listar documentos y montos. Además, cualquiera puede enviar el nombre de otra persona, o ninguno. Una auditoría así no sirve como evidencia. Además, `/total/{motivo}` no deja rastro.
- **Corrección:** exigir autenticación y rol, tomar la identidad de ese contexto y registrar también el acceso al total.

### 5. [Alta] El documento del afiliado se escribe en los logs
- **Línea:** `AuditoriaController.java:28`
- **Problema:** se registra la solicitud completa, con `numeroDocumentoAfiliado`. Un salto de línea en `usuario` también permitiría falsificar entradas del log.
- **Corrección:** registrar solo un identificador de la consulta y su resultado.

### 6. [Alta] Se guarda el usuario en la columna del documento
- **Línea:** `ConsultarAuditoriaHandler.java:26`
- **Problema:** `usuario` va a `numero_documento`, y el documento recibido se descarta. No queda registro de a qué afiliado se consultó.
- **Corrección:** usar columnas separadas para quién consulta y a quién. Si el documento no hace falta, quitarlo de la solicitud.

### 7. [Alta] Dinero en `double`, con la prueba que lo detecta deshabilitada
- **Línea:** `AuditoriaSimulacion.java:14` y `:23`, `V2__auditoria_simulacion.sql:7`, `ConsultarAuditoriaHandlerTest.java:15`
- **Problema:** `0.1 + 0.2` no da `0.3` en `double`. La prueba lo detecta y se deshabilitó para que pase el pipeline. La velocidad no justifica un total inexacto.
- **Corrección:** `BigDecimal` y `NUMERIC`, sumar con `SUM` en la base de datos y reactivar la prueba.

## Hallazgos que no bloquean por sí solos

| # | Severidad | Línea | Problema | Corrección |
| --- | --- | --- | --- | --- |
| 8 | Media | `ConsultarAuditoriaHandler.java:35` | El reporte "diario" suma todo el historial | Recibir la fecha y filtrar por ella |
| 9 | Media | `AuditoriaJdbcRepository.java:37` | Devuelve todas las filas, sin límite | Paginación con un máximo |
| 10 | Media | `ConsultarAuditoriaHandler.java:4` | `application` depende de `infrastructure` | Definir un puerto en `domain.port` |
| 11 | Media | `ConsultarAuditoriaHandler.java:25` | Una consulta escribe datos, contra CQRS | Mover el registro a un comando |
| 12 | Baja | `V2__auditoria_simulacion.sql:3` | Se aceptan registros sin autor ni fecha; una fecha nula haría fallar la consulta. Un motivo de más de 2 caracteres produce un error interno | `NOT NULL`, fecha asignada por la base y validar la entrada |
| 13 | Baja | `AuditoriaController.java:27` | La API devuelve un objeto del dominio | Usar un DTO |

**Al integrarlo con este repositorio:** su migración `V2` choca con `V2__simulacion.sql`, y el servicio no arranca: al probarlo en una copia, Flyway falló con "Found more than one migration with version 2". Cuando se revisó, esa migración no existía en la rama base del PR. Desde el 2026-12-29 sí existe en `main`, así que el conflicto ahora es real: antes de integrarlo hay que renumerarla a `V3`.

## Quién encontró qué

La sesión principal anotó sus hallazgos antes de recibir el informe del subagente.

| Origen | Hallazgos |
| --- | --- |
| Subagente y sesión principal, por separado | 1 a 7 y 9 a 12 |
| Solo el subagente | 13, la falta de rastro en `/total` (4) y la falsificación de entradas del log (5) |
| Solo la sesión principal | 8 |
| Comentarios de otros participantes en el PR | La falta de control de acceso como hallazgo explícito (4). Se leyeron al final, con los demás hallazgos ya escritos |
| **Desarrollador responsable** | Priorizó cuatro riesgos, en este orden: que se puedan modificar datos desde una consulta SQL (1), la contraseña expuesta (2), el documento del afiliado en los logs (5) y la identidad falsificable sin control de acceso (4). Coinciden con los del agente y los señaló después de leer su informe; no agregó hallazgos nuevos |

**Decisiones del desarrollador responsable:** pedir cambios, y calificar como alta el documento en los logs (5) y la identidad falsificable (4), que el subagente había puesto en media.

## Qué se descartó o ajustó del subagente

| Qué dijo el subagente | Decisión | Motivo |
| --- | --- | --- |
| Veredicto RECHAZAR | Se traduce a "pedir cambios" | Sus criterios solo distinguen aprobar o rechazar; la funcionalidad es rescatable |
| La migración `V2` impide arrancar tras la fusión | Ajustado a nota de integración | Al revisarlo solo ocurría en este repositorio, no en la rama base del PR. Cambió el 2026-12-29 (ver la nota de integración) |
| Falta respaldo en `spec/spec.md` y registro en `AI_LOG.md` | Descartado | El autor partió de una base donde la especificación aún no existía |
| Con la inyección se leen saldos de la tabla `simulacion` | Ajustado | Esa tabla solo existe en este repositorio. La inyección es crítica igualmente |
| Documento en logs e identidad falsificable: severidad media | Subidos a alta | Uno expone datos personales y el otro invalida el propósito de la auditoría |

## Contraste con otra revisión

Pipe-C califica como alta la dependencia de `application` hacia `infrastructure` y la consulta que escribe (10 y 11). El problema es el mismo y se reprodujo. Aquí se mantiene en media: se debe corregir, pero por sí solo no expone datos ni altera montos.

## Qué no se comprobó

- Si la contraseña sigue vigente y qué permisos tiene `retiros_app`.
- La lectura de otras tablas con `UNION`: se dedujo del código. Sí se probaron la condición inyectada y el `DELETE`.
- El resultado del pipeline sobre este commit.
- Las pruebas usaron un usuario dueño de la tabla. El alcance de la inyección en el ambiente compartido depende de los permisos de `retiros_app`.
