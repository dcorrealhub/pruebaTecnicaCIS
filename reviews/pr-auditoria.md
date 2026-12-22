# Revisión del PR #1 — Agrega auditoría de simulaciones

Rama `feature/auditoria-simulaciones`, commit `f821967`, contra `main`. Fecha: 2026-12-22.

## Decisión: RECHAZAR

En GitHub se registra como **Request changes**, porque no existe la opción de rechazar.

Pedir ajustes sobre esta rama no basta, por tres razones:

1. **Expone una credencial en un commit publicado.** Hay que rotarla y rehacer la rama: borrarla en otro commit la deja en el historial.
2. **Permite leer y borrar la base de datos sin autenticarse.** Lo comprobé ejecutándolo.
3. **No hace lo que dice.** Ninguna simulación queda auditada, así que el diseño debe replantearse.

## Quién encontró qué

| # | Hallazgo | Severidad | Agente | Yo | Asistente |
| --- | --- | --- | --- | --- | --- |
| H1 | Inyección SQL en `motivo` y `orden` | Crítica | Sí | | Sí |
| H2 | Auditoría expuesta sin control de acceso | Crítica | Sí | | Sí |
| H3 | Contraseña en `application-dev.yml` | Alta | Sí | **Sí** | Sí |
| H4 | Documento del afiliado en el log | Alta | Sí | | Sí |
| H5 | Dinero en `double` | Alta | Sí | | Sí |
| H6 | Prueba desactivada para ocultar un fallo | Alta | Sí, dentro de H5 | **Sí** | Sí |
| H7 | Las simulaciones no se auditan | Alta | Sí | | Sí |
| H8 | El usuario se guarda en `numero_documento` y se puede suplantar | Alta | Sí | **Sí** | Sí |
| H9 | `application` depende de `infrastructure` | Media | Sí, como baja | **Sí** | Sí |
| H10 | Una consulta que escribe rompe CQRS | Media | No | | Sí |
| H11 | Consulta sin límite ni índice | Media | Sí | | |
| H12 | La tabla admite registros incompletos | Media | Sí | | |

- **Agente:** `revisor-seguridad`, con el alcance del PR y sin conclusiones previas.
- **Yo:** lectura propia del diff.
- **Asistente:** la sesión principal de Claude Code, que revisó el diff aparte y ejecutó las comprobaciones.

### Qué se cambió o descartó de lo que dijo el agente

- **H9 sube de baja a media.** Incumple una regla de arquitectura del proyecto y, al integrarlo con el servicio del reto 3, `ArquitecturaTest` deja el build en rojo.
- **El borrado por inyección pasa de probable a confirmado.** El agente no lo había ejecutado.
- **H6 se separa de H5.** Desactivar una prueba que falla es un problema propio, aunque la causa sea `double`.
- **No se descartó ningún hallazgo completo.** H11 y H12 no bloquean por sí solos.

## Comprobaciones

Se ejecutaron en copias aisladas del código, con datos ficticios y bases desechables. No se usó la credencial ni el host expuestos.

| Prueba | Resultado |
| --- | --- |
| `UNION` por `motivo` y `orden` | 200, con el saldo de una simulación ajena |
| `DELETE` apilado en `orden` | Responde 500, pero la tabla de auditoría pasó de 4 filas a 0 |
| `GET /total/x' OR '1'='1` | Suma todos los motivos |
| Crear una simulación | 201 y ningún registro de auditoría |
| `usuario` igual a `suplantado` | Guardado en `numero_documento` |
| `usuario` con un salto de línea | Agrega una línea falsa al log |
| Reactivar la prueba desactivada | Falla: 0,30000000000000004 en vez de 0,3 |
| Integrar con el servicio del reto 3 | `ArquitecturaTest` falla |

## Comentarios por línea

Rutas abreviadas: `java/` es `service/src/main/java/co/com/proteccion/cis/retiros/`, `resources/` es `service/src/main/resources/` y `test/` es `service/src/test/java/co/com/proteccion/cis/retiros/`.

### H1 — `java/infrastructure/persistence/AuditoriaJdbcRepository.java:33` (también `:35`)

**[Crítica] Inyección SQL.** `motivo` y `orden` llegan desde HTTP y se concatenan en la consulta. Con una sola petición, sin autenticación, se pueden leer otras tablas y borrar la auditoría.

Corrección: usar un parámetro para el valor y una lista cerrada para el orden, porque `ORDER BY` no admite parámetros.

```java
private static final Map<String, String> ORDENES =
        Map.of("fecha", "fecha_evento DESC", "codigo", "codigo_resultado");
// un orden desconocido responde 400
jdbc.query("SELECT ... WHERE motivo = ? ORDER BY " + ORDENES.get(orden) + " LIMIT ?", mapper, motivo, limite);
```

### H2 — `java/infrastructure/web/AuditoriaController.java:26` (también `:32`)

**[Crítica] Sin control de acceso.** Cualquiera obtiene los registros de todos los afiliados, con documento y monto.

Corrección: no publicar estos endpoints sin autenticación y un rol de auditor, y responder con un DTO que enmascare el documento.

### H3 — `resources/application-dev.yml:6`

**[Alta, bloqueante] Contraseña en el repositorio.** Está junto al host y al usuario de una base compartida.

Corrección: rotarla ya, aunque el PR no se integre. Usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, y rehacer la rama sin este commit.

### H4 — `java/infrastructure/web/AuditoriaController.java:28`

**[Alta] Dato personal en el log.** Se registra la petición completa, con `numeroDocumentoAfiliado`, que no se usa para nada más. Un salto de línea en `usuario` permite falsificar entradas.

Corrección: eliminar ese campo de la petición y registrar solo valores ya validados.

### H5 — `java/domain/model/AuditoriaSimulacion.java:14` (también `:23` y `V2__auditoria_simulacion.sql:7`)

**[Alta] Dinero en punto flotante.** `0.1 + 0.2` da `0.30000000000000004`. La velocidad no lo justifica: la suma se puede hacer en la base.

Corrección: `BigDecimal` en Java, `NUMERIC(13,0)` en la tabla y `COALESCE(SUM(monto_aprobado), 0)` para el total.

### H6 — `test/application/query/ConsultarAuditoriaHandlerTest.java:15`

**[Alta] Prueba desactivada para ocultar un fallo.** La prueba tiene razón: detecta el error de H5. La única que queda activa suma una lista vacía y no protege nada.

Corrección: reactivarla con `BigDecimal` y cubrir el registro, la consulta, el orden no permitido y la entrada inválida.

### H7 — `java/application/query/ConsultarAuditoriaHandler.java:25`

**[Alta] Las simulaciones no se auditan.** Es la única llamada a `registrar`, y solo guarda consultas. El total aprobado sería siempre 0.

Corrección: registrar cada simulación desde el comando que la crea, en la misma transacción.

### H8 — `java/application/query/ConsultarAuditoriaHandler.java:26`

**[Alta] El usuario se guarda en una columna que no le corresponde.** La tabla no tiene columna para el usuario, así que `usuario` termina en `numero_documento`. Además viene del cuerpo de la petición: cualquiera puede escribir el nombre de otra persona.

Corrección: agregar una columna `usuario` obligatoria y llenarla con la identidad autenticada.

### H9 — `java/application/query/ConsultarAuditoriaHandler.java:4`

**[Media] La aplicación depende de infraestructura.** Importa `AuditoriaJdbcRepository`, lo que invierte la regla de dependencias.

Corrección: definir un puerto para la auditoría e implementarlo en `infrastructure/persistence`.

### H10 — `java/application/query/ConsultarAuditoriaHandler.java:23`

**[Media] Una consulta que escribe.** El handler está en `query`, pero inserta en la base. Rompe la separación de CQRS.

Corrección: mover el registro del acceso a un comando o a un componente aparte.

### H11 — `java/infrastructure/persistence/AuditoriaJdbcRepository.java:37`

**[Media] Consulta sin límite.** Carga todas las filas en memoria, y cada consulta agrega una más.

Corrección: paginar con un tope y crear un índice por `(motivo, fecha_evento)`.

### H12 — `resources/db/migration/V2__auditoria_simulacion.sql:3`

**[Media] Registros incompletos.** Casi todas las columnas admiten nulos. Una fecha nula deja la consulta de ese motivo en error 500.

Corrección: `NOT NULL` en usuario, evento y fecha, `TIMESTAMP WITH TIME ZONE`, y permisos solo de inserción y lectura.

## Condiciones para una nueva revisión

1. Credencial rotada y rama nueva sin ese commit.
2. H1 a H8 corregidos, cada uno con su prueba.
3. Ninguna prueba desactivada y pipeline en verde.
4. Registro de las simulaciones definido antes en la especificación.
