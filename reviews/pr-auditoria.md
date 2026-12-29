# Revisión del PR #1 — Agrega auditoría de simulaciones

Fecha: 2026-12-28 · Rama: `feature/auditoria-simulaciones` · Commit revisado: `f821967` · Alcance: 7 archivos, 194 líneas

**Publicada en GitHub:** [revisión 6538564867](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6538564867) · Estado: `CHANGES_REQUESTED` · 9 comentarios inline

## Decisión: pedir cambios (Request changes)

**El PR no se puede fusionar.** Permite leer y borrar la auditoría por inyección SQL, expone datos personales sin autenticación y publica una credencial. Además, su reporte siempre da cero.

- **Por qué no se aprueba:** 11 hallazgos bloquean, 4 de ellos críticos. La urgencia del cierre de mes no lo cambia, porque hoy el reporte no daría un dato útil.
- **Por qué no se rechaza:** auditar es una necesidad válida y todo se puede corregir. Se propone dividirlo en dos PR: primero el registro y después el reporte.
- **Urgente, sin esperar al PR:** rotar la contraseña de la base de desarrollo. Ya está en el historial de git.

## Hallazgos

| # | Archivo:línea | Severidad | Hallazgo | Origen |
| --- | --- | --- | --- | --- |
| 1 | `AuditoriaJdbcRepository.java:33` | Crítica | Inyección SQL en `motivo`, también desde el `GET` | Agente |
| 2 | `AuditoriaJdbcRepository.java:35` | Crítica | Inyección SQL en `orden`: permite borrar la auditoría | Agente |
| 3 | `application-dev.yml:4-6` | Crítica | Contraseña, usuario y host interno versionados | Agente |
| 4 | `AuditoriaController.java:23-34` | Crítica | Documentos de afiliados sin autenticación; el cliente declara quién es | Agente |
| 5 | `V2__auditoria_simulacion.sql:1` | Alta | Choca con la `V2` de `reto/retces01`: juntas, el servicio no arranca | Análisis asistido |
| 6 | `ConsultarAuditoriaHandler.java:25-26` | Alta | No se registra ninguna simulación: el reporte siempre da cero | Análisis asistido; el agente lo vio en parte |
| 7 | `AuditoriaSimulacion.java:14,23-28` | Alta | Dinero en `double` en el cálculo, la tabla y la respuesta | Agente |
| 8 | `ConsultarAuditoriaHandlerTest.java:15` | Alta | Desactivada la única prueba que revisa la suma | Agente |
| 9 | `AuditoriaController.java:28` | Alta | El documento del afiliado queda en el log | Agente |
| 10 | `ConsultarAuditoriaHandler.java:4,23-27` | Alta | Una consulta escribe, y aplicación depende de infraestructura | Agente |
| 11 | `ConsultarAuditoriaHandler.java:24-26` | Alta | El usuario se guarda en `numero_documento`, y si falla el registro no queda rastro | Análisis asistido |
| 12 | `AuditoriaController.java:26,32` | Media | Endpoints sin especificación ni ADR | Agente |
| 13 | `ConsultarAuditoriaHandler.java:34-35` | Media | El reporte "diario" no filtra por fecha y carga todas las filas | Análisis asistido |
| 14 | `V2__auditoria_simulacion.sql:3-9`, `AuditoriaController.java:27` | Sugerencia | Tabla sin `NOT NULL`, índice ni zona horaria; se expone la clase de dominio | Agente, en parte |
| 15 | `AuditoriaController.java:26-29` | Incluido en el #4 | La consulta no tiene paginación ni límite | Lectura humana |

Los hallazgos 1 a 11 bloquean. El 12 y el 13 se resuelven o se acuerdan antes de fusionar. El 14 no bloquea.

## Quién encontró qué

### Agente revisor (`revisor-paridad-arquitectura`)

Recibió el diff y la descripción del autor, sin pistas. Su veredicto fue `RECHAZADO`, con 9 bloqueos y 6 observaciones. Encontró los hallazgos 1, 2, 3, 4, 7, 8, 9, 10 y 12, y parte del 6 y del 14.

**Lo que no vio:** el choque de `V2`, aunque tenía las dos migraciones a la vista; que el reporte siempre da cero; y que el usuario se guarda en la columna del documento.

### Análisis asistido por IA, con evidencia

La sesión principal hizo una segunda revisión, aparte de la del agente. Agregó los hallazgos 5, 11 y 13 y la conclusión del 6. También notó que gitleaks no detecta la contraseña del PR, así que un CI en verde no prueba que no haya secretos.

Los fallos graves se ejecutaron en un entorno desechable, ya borrado:

| Prueba | Resultado |
| --- | --- |
| Inyección en el `GET` del total, con PostgreSQL 16 | Sumó $42.000.000 en vez de $12.000.000. Con `UNION` devolvió un documento de otro motivo |
| Inyección en `orden` con un `DELETE` | Respondió 500, pero la tabla pasó de 7 filas a 0 |
| Prueba de decimales sin `@Disabled` | `expected: <0.3> but was: <0.30000000000000004>` |
| Unión de esta rama con `reto/retces01` | `Found more than one migration with version 2`; también fallan 2 pruebas de arquitectura |
| Tres consultas y luego el reporte | `0.0` |

### Lectura humana

Leí las 194 líneas del diff.

- **Aporté:** la consulta de auditoría no tiene paginación ni límite. Una sola petición entrega todos los registros de un motivo.
- **Validé, a partir de lo que señaló la IA:**
  - El alcance no corresponde al título: dice auditar simulaciones y solo registra consultas.
  - El riesgo de cumplimiento: documentos expuestos sin autenticación y sin una política de retención.
  - El impacto en el ambiente de desarrollo compartido: rotar la credencial de inmediato y revisar `flyway_schema_history`, porque la `V2` puede estar ya aplicada.
- **Decidí:** pedir cambios, bajar el 14 a sugerencia y los descartes siguientes.

### Descartado de lo que dijo el agente

| Observación | Por qué se descartó |
| --- | --- |
| El Javadoc dice "Listado" y el método devuelve un total | Detalle menor; distrae de lo importante |
| Falta un manejador global de errores | `reto/retces01` ya lo incluye |
| `' OR '1'='1` en `motivo` devuelve toda la tabla | Impreciso. En el `POST` responde 500, porque el registro posterior no cabe en la columna. La fuga está en el `GET`. El hallazgo se mantiene, con el ejemplo corregido |

## Comentarios publicados en el PR

| # | Archivo y líneas | Pide | Hallazgos |
| --- | --- | --- | --- |
| 1 | `AuditoriaJdbcRepository.java:33-36` | Parámetros en el SQL y lista cerrada para el orden | 1, 2 |
| 2 | `application-dev.yml:4-6` | Rotar la contraseña y usar variables de entorno | 3 |
| 3 | `V2__auditoria_simulacion.sql:1` | Renumerar a `V3` y revisar el historial de Flyway en desarrollo | 5 |
| 4 | `AuditoriaController.java:23-27` | Autenticar, validar, paginar y enmascarar el documento | 4, 15 |
| 5 | `AuditoriaController.java:28` | No registrar la solicitud en el log | 9 |
| 6 | `ConsultarAuditoriaHandler.java:23-28` | Mover el registro a un comando, con puerto, columna propia y transacción | 10, 11 |
| 7 | `ConsultarAuditoriaHandler.java:30-36` | Registrar las simulaciones, filtrar por fecha y sumar en la base | 6, 13 |
| 8 | `AuditoriaSimulacion.java:18-29` | `BigDecimal` y `NUMERIC(13, 0)` | 7 |
| 9 | `ConsultarAuditoriaHandlerTest.java:14-20` | Reactivar la prueba y cubrir repositorio y endpoints | 8 |

Los hallazgos 12 y 14 van en el texto de cierre. Aprobé los textos antes de publicarlos; Claude Code los publicó desde mi cuenta mientras yo miraba la pantalla.

## Condiciones para aprobar

1. Contraseña rotada y fuera del historial de la rama.
2. SQL con parámetros, y una prueba que envíe valores maliciosos.
3. Endpoints con autenticación, validación, límite y documento enmascarado.
4. Migración renumerada y probada junto con `reto/retces01`.
5. Simulaciones registradas de verdad, montos en `BigDecimal` y la prueba reactivada.
6. Contrato, permisos y retención acordados en la especificación.
