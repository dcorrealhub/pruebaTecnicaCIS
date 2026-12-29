# Comentarios para el PR n.º 1

[Publicados en GitHub](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6548969076) el 29 de diciembre de 2026. Cada comentario está sobre la línea indicada del commit `f821967`. El análisis completo está en [pr-auditoria.md](pr-auditoria.md).

## Comentarios por línea

### 1. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:33`

**Bloqueante · Inyección SQL en `motivo`**

El valor se concatena en la consulta. Desde `GET /total/{motivo}` pude sumar toda la tabla, extraer datos con `UNION` y borrar registros. `@Transactional(readOnly = true)` no lo evita: basta con incluir un `COMMIT` en el texto.

**Corrección:** `WHERE motivo = ?` con parámetro enlazado, y validar el motivo en la entrada.

### 2. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:35`

**Bloqueante · Inyección SQL en `orden`**

Al enviar una segunda sentencia en `orden`, la tabla quedó vacía. La API respondió 500, pero el borrado ya estaba hecho y no quedó registro en la auditoría.

**Corrección:** una lista cerrada de columnas y direcciones permitidas, y 400 para cualquier otro valor. Aquí no sirve un parámetro enlazado, porque `ORDER BY` no lo admite para nombres de columna.

### 3. `service/src/main/resources/application-dev.yml:6`

**Bloqueante · Contraseña en el repositorio**

Es la credencial de una base compartida, junto con su servidor y usuario. Hay que **rotarla hoy**, se integre o no este PR: borrarla en otro commit no la quita del historial.

**Corrección:** `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, sin valores por defecto.

Una pregunta: la descripción dice que se probó contra esa base. ¿Quedó aplicada allí esta migración `V2`? Si es así, hay que corregir su historial de Flyway antes de integrar otra `V2`.

### 4. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:26`

**Bloqueante · Endpoints sin control de acceso**

Este endpoint y `GET /total/{motivo}` responden sin credenciales. Este además devuelve números de documento e importes de los afiliados.

**Corrección:** exigir autenticación, acordar con negocio qué perfil puede consultar y responder con un DTO que tenga solo los campos necesarios.

### 5. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:23`

**Bloqueante · El usuario auditado se puede inventar**

`usuario` llega en el cuerpo de la petición. Pude registrar una consulta a nombre de otra persona, y otra sin usuario. Así la auditoría no sirve como evidencia.

**Corrección:** quitar el campo y tomar el usuario de la autenticación.

### 6. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:25`

**Bloqueante · No se audita ninguna simulación**

Esta es la única llamada a `registrar`, y guarda la consulta de soporte: `"N/A"` como id, monto 0 y el usuario en la columna `numero_documento`. Como nada registra simulaciones, el total del reporte siempre será 0.

**Corrección:** registrar el evento al simular, en la misma transacción y con el id real. Guardar los accesos de soporte aparte, con una columna `usuario`.

### 7. `service/src/main/java/co/com/proteccion/cis/retiros/domain/model/AuditoriaSimulacion.java:14`

**Alta · Dinero en `double`**

La suma de 0,1 y 0,2 da `0.30000000000000004`, y un total de 12 millones se responde como `1.2E7`. Sobre el rendimiento: el mayor costo está en traer todas las filas para sumarlas en Java, no en el tipo de dato.

**Corrección:** `BigDecimal` en Java, `NUMERIC` en la tabla y `SUM` en la base de datos.

### 8. `service/src/test/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandlerTest.java:15`

**Alta · La prueba deshabilitada detecta un error real**

No es un problema del pipeline: la reactivé en mi equipo y falla igual, por el uso de `double`. La prueba hizo su trabajo.

**Corrección:** cambiar a `BigDecimal` y reactivarla, sin relajar la aserción.

### 9. `service/src/test/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandlerTest.java:22`

**Alta · Sin cobertura del cambio**

Es la única prueba nueva activa y suma una lista vacía. La suite pasa con todos los problemas señalados en esta revisión.

**Corrección:** agregar pruebas de los endpoints por perfil, del repositorio con entradas maliciosas y del registro del evento.

### 10. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:28`

**Alta · Datos personales en los logs**

Se escribe la petición completa, incluido `numeroDocumentoAfiliado`. Ese campo no se usa para nada más.

**Corrección:** quitar el campo de la petición y este log.

### 11. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:4`

**Alta · La aplicación depende de la infraestructura**

El handler importa el repositorio JDBC concreto, además de Spring. Esto invierte las dependencias de Clean Architecture e impide probarlo sin base de datos.

**Corrección:** definir un puerto en `domain.port`, implementarlo en `persistence` y recibirlo por constructor.

### 12. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:23`

**Alta · Una consulta que escribe**

`consultar` inserta un registro, aunque está en el lado de lectura de CQRS.

**Corrección:** registrar el acceso con un comando propio en `application.command`, con puertos de lectura y escritura separados.

### 13. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:24`

**Alta · Hay lecturas que no dejan rastro**

Primero se lee y después se registra, sin validar la entrada. Con un usuario de 21 caracteres falla el `INSERT`: la API responde 500, la lectura ya ocurrió y no queda registrada.

**Corrección:** validar la entrada, responder 400 si no es válida y registrar el intento antes de leer.

## Revisión de cierre

Tipo: **Comment**. GitHub no permite *Request changes* en un PR cerrado.

Gracias por el aporte. La auditoría hace falta, pero este cambio no se puede integrar: recomiendo cerrarlo y rehacerlo en un PR nuevo. Los detalles están sobre las líneas.

**Hoy, aunque no se integre:** rotar la contraseña publicada en `application-dev.yml` y revisar los accesos a esa base.

**Motivos principales**
- Sin credenciales se puede leer, alterar y borrar la auditoría.
- No registra ninguna simulación, y el usuario auditado se puede inventar.
- La única prueba que detecta un error real está deshabilitada.

**Otros puntos, de severidad media**
- El reporte "diario" no filtra por fecha: suma todo el histórico.
- `SELECT *` no tiene límite, y la tabla crece con cada consulta.
- La migración admite nulos en todas las columnas y no tiene índices.
- `LocalDateTime.now()` depende de la zona horaria del servidor.

**Orden sugerido para el PR nuevo**
1. Acordar con negocio qué se audita y qué perfil lo consulta.
2. Registrar el evento al simular, en la misma transacción.
3. Consultar con parámetros enlazados, `NUMERIC` y puertos separados.
4. Probar permisos, entradas maliciosas y el registro del evento.

Sé que urge para el cierre de mes, pero integrarlo no lo resolvería: hoy el total del reporte siempre daría 0.

Probé todo en una copia local con datos sintéticos, sin conectarme a la base compartida.
