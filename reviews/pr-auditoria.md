# Revisión del PR n.º 1: Agrega auditoría de simulaciones

| Dato | Valor |
| --- | --- |
| Rama y commit | `feature/auditoria-simulaciones`, `f821967`, hacia `main` |
| Alcance | 7 archivos, 194 líneas agregadas |
| **Decisión** | **Rechazar** |
| Revisión en GitHub | [Publicada](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6548969076): 13 comentarios sobre las líneas y un cierre, de tipo *Comment* |

GitHub no ofrece *Request changes* en este PR porque está cerrado sin fusionar desde el 29 de diciembre de 2026. Con el PR abierto, ese habría sido el tipo de revisión.

## Por qué se rechaza

La auditoría es una necesidad válida, pero este cambio no se debe integrar ni parchear:

1. **Cualquiera puede leer, alterar o borrar la auditoría** sin credenciales, por inyección SQL.
2. **Publica la contraseña de una base compartida.** Hay que rotarla hoy, se integre o no el PR.
3. **No audita simulaciones.** Solo registra las consultas de soporte, con un usuario que el cliente puede inventar.
4. **Las pruebas no lo advierten.** La única activa suma una lista vacía; la que detecta un error real está deshabilitada.

La urgencia del cierre de mes no cambia la decisión: con el código entregado, el total del reporte siempre sería 0, porque nada guarda simulaciones.

**Acción inmediata, fuera del PR:** rotar la credencial de la base de desarrollo, revisar sus accesos y comprobar si ya se aplicó esta `V2`. El autor indica que probó contra esa base.

## Comentarios sobre las líneas

Rutas relativas a `service/src/main/java/co/com/proteccion/cis/retiros/`, salvo las de `resources` y pruebas. "Ejecutado" significa que se reprodujo; "lectura", que se dedujo del código.

### Bloqueantes

| N.º | Archivo:línea | Hallazgo | Corrección propuesta | Evidencia |
| --- | --- | --- | --- | --- |
| 1 | `infrastructure/persistence/AuditoriaJdbcRepository.java:33` | Inyección SQL en `motivo`. `GET /total/{motivo}` permite sumar toda la tabla, extraer datos con `UNION` y borrar registros con `COMMIT; DELETE`, aunque la transacción sea de solo lectura | Parámetro enlazado (`motivo = ?`) y validación del motivo en la entrada | Ejecutado |
| 2 | `infrastructure/persistence/AuditoriaJdbcRepository.java:35` | Inyección SQL en `orden`. Con `id; DELETE ...` se vació la tabla; la API respondió 500, pero el borrado quedó hecho | Lista cerrada de columnas y direcciones. Un parámetro enlazado no sirve en `ORDER BY` | Ejecutado |
| 3 | `resources/application-dev.yml:6` | Contraseña literal de una base compartida, con su servidor y usuario | Rotarla y usar variables de entorno. Borrarla en otro commit no la quita del historial | Lectura |
| 4 | `infrastructure/web/AuditoriaController.java:26` y `:32` | Los endpoints no exigen autenticación ni perfil, y devuelven números de documento e importes | Exigir autenticación, definir con negocio qué perfil accede y devolver solo los campos necesarios | Ejecutado |
| 5 | `infrastructure/web/AuditoriaController.java:23` y `:29` | El usuario auditado llega en el cuerpo. Se registró una consulta a nombre de `gerente.general`, y otra sin usuario | Tomarlo de la autenticación | Ejecutado |
| 6 | `application/query/ConsultarAuditoriaHandler.java:25` | Ninguna simulación se audita: es la única llamada a `registrar`, con `"N/A"` como id, monto 0 y el usuario guardado en `numero_documento` | Registrar al simular, en la misma transacción y con el id real. Guardar los accesos aparte, con columna `usuario` | Ejecutado |

### Altos

| N.º | Archivo:línea | Hallazgo | Corrección propuesta | Evidencia |
| --- | --- | --- | --- | --- |
| 7 | `domain/model/AuditoriaSimulacion.java:14` y `:23`; `resources/db/migration/V2__auditoria_simulacion.sql:7` | Dinero en `double`: 0,1 + 0,2 da `0.30000000000000004`, y 12 millones se responde como `1.2E7`. El costo real no es el tipo, sino traer todas las filas para sumarlas en Java | `BigDecimal`, `NUMERIC` y `SUM` en la base | Ejecutado |
| 8 | Prueba `ConsultarAuditoriaHandlerTest.java:15` | La prueba deshabilitada no falla "por el pipeline": detecta el hallazgo 7 en cualquier equipo | Corregir el tipo y reactivarla, sin relajar la aserción | Ejecutado |
| 9 | Prueba `ConsultarAuditoriaHandlerTest.java:22` | La única prueba nueva activa suma una lista vacía. No cubre SQL, endpoints ni permisos | Pruebas de API por perfil, de entradas maliciosas y del registro del evento | Ejecutado |
| 10 | `infrastructure/web/AuditoriaController.java:28` | El log guarda el número de documento del afiliado, un campo que no se usa para nada más | Quitar el campo y el log | Ejecutado |
| 11 | `application/query/ConsultarAuditoriaHandler.java:4` | `application` depende de una clase concreta de `infrastructure` y de Spring | Puertos en el dominio, implementados por el adaptador | Ejecutado: falla `ArquitecturaTest` al integrar |
| 12 | `application/query/ConsultarAuditoriaHandler.java:23` | Una consulta escribe en la base: rompe CQRS | Registrar el acceso con un comando propio | Lectura |
| 13 | `application/query/ConsultarAuditoriaHandler.java:24` | Lee primero y registra después, sin validar. Un usuario de 21 caracteres produce un 500 y no deja rastro | Validar la entrada y registrar el intento antes de leer | Ejecutado |

### Medios

| N.º | Archivo:línea | Hallazgo | Corrección propuesta | Evidencia |
| --- | --- | --- | --- | --- |
| 14 | `application/query/ConsultarAuditoriaHandler.java:34` | El "reporte diario" no filtra por fecha: incluyó un registro de 2020. Tampoco deja rastro de quién lo consultó | Recibir la fecha, filtrar y registrar el acceso | Ejecutado |
| 15 | `infrastructure/persistence/AuditoriaJdbcRepository.java:33` | `SELECT *` sin límite, y cada consulta agrega otra fila con el mismo motivo | Paginación y columnas explícitas | Lectura |
| 16 | `resources/db/migration/V2__auditoria_simulacion.sql:3` | Todas las columnas admiten nulos y no hay índices ni restricciones | `NOT NULL`, restricciones e índice por motivo y fecha | Lectura |
| 17 | `application/query/ConsultarAuditoriaHandler.java:26` | `LocalDateTime.now()` sin zona: la hora depende del servidor y no se puede fijar en una prueba | `Instant` con un reloj inyectado y `TIMESTAMP WITH TIME ZONE` | Lectura |

## Integración con esta entrega

Se fusionaron ambas ramas en una copia temporal. No son defectos del autor, que partió de `main`, pero condicionan el orden de integración:

- Git fusiona sin conflictos, pero **el servicio no arranca**: hay dos migraciones con versión 2. La de auditoría debe pasar a `V3`.
- Los endpoints quedarían bloqueados, porque la seguridad de esta entrega deniega todo lo que no esté declarado (lectura).
- El auditor no puede ver importes en esta entrega; la respuesta del PR los incluye.

## Qué encontró cada uno

**Subagente `revisor-seguridad`** (solo lectura, sin conocer los demás hallazgos): señaló los 17, y dejó como sospecha el borrado por inyección.

**Sesión principal de Claude Code** (ejecutando el código):
- Convirtió la sospecha en un hecho: se puede borrar la auditoría desde ambos endpoints.
- El subagente supuso que la transacción de solo lectura frenaría la escritura en el `GET`. Solo frena la inyección simple; con `COMMIT` se evita.
- Vio que la prueba "contra la base de dev" implica que esta `V2` puede estar ya aplicada en esa base.
- **gitleaks no detecta la contraseña del PR.** Un CI en verde no demuestra que no haya secretos; hace falta leer los archivos de configuración.

**Candidato:** no agregó hallazgos a los anteriores. Autorizó la publicación de la revisión en el PR.

## Qué se descartó o ajustó del subagente

| Propuesta del subagente | Decisión | Motivo |
| --- | --- | --- |
| Marcar 10 hallazgos como bloqueantes | Quedan 6 | Arquitectura, CQRS y log son graves, pero la severidad debe distinguir lo que exige actuar hoy |
| Tratar la `V2` duplicada y las reglas SEG como defectos del PR | Pasan a "Integración" | No existían en `main` cuando el autor hizo el cambio |
| Severidad menor para "no audita simulaciones" (alta) | Sube a bloqueante | El cambio no cumple su propósito |
| Fallo por `fecha_evento` nula | Descartado como hallazgo aparte | El código del PR siempre la asigna. Lo cubre el hallazgo 16 |

## Cómo se verificó

- El PR se compiló y ejecutó en una copia temporal, con PostgreSQL 16 local y datos sintéticos. Su suite pasa: 3 pruebas, 1 omitida.
- No se modificó la rama del PR, no se usó el perfil `dev` ni hubo conexión a su servidor. No se comprobó si la contraseña sigue vigente.
- El PR ya tenía comentarios de otras personas. Los hallazgos y los textos se escribieron sin leerlos. Al publicar, la página de GitHub mostró algunos; no se cambió nada por ello.
