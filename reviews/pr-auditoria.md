# Revisión del PR #1 — Agrega auditoría de simulaciones

- **Rama:** `feature/auditoria-simulaciones` (`f821967`) → `main`
- **Revisión publicada:** [Request changes, con 14 comentarios de línea](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6536052630)
- **Decisión: pedir cambios (Request changes).** No debe llegar a `main` ni al ambiente compartido.

## Por qué

1. **Cualquiera puede alterar la auditoría.** Los endpoints no piden autenticación y aceptan SQL del cliente. Con una sola petición cambié un monto ya registrado, sin que quedara rastro.
2. **Hay una contraseña en el repositorio.** Hay que rotarla ya, se fusione o no el PR.
3. **No audita simulaciones.** Ningún código registra una simulación: la tabla solo recibe las consultas de soporte y el total del reporte diario siempre da 0.

No lo rechazo del todo porque la necesidad es válida y el alcance es pequeño. La urgencia del cierre de mes no justifica fusionarlo: el reporte que se necesita tampoco funcionaría.

## Cómo lo comprobé

Ejecuté la rama del PR en una copia local, sobre PostgreSQL 16 con datos inventados. No usé la base ni la contraseña del perfil `dev`.

| Prueba | Resultado |
| --- | --- |
| `POST /consultas` sin autenticación | 200, con `numeroDocumento` de los afiliados |
| `orden` = `id; UPDATE auditoria_simulacion SET monto_aprobado=1 …` | Responde 500, pero **el monto quedó cambiado** de 98 798 321 a 1 y no se registró la consulta |
| `orden` con una expresión condicional | 200 o 500 según la condición: permite extraer datos a ciegas |
| `GET /total/x' OR '1'='1` | Devuelve la suma de todos los motivos |
| `motivo` = `x' OR '1'='1` en el `POST` | 500: no devuelve datos, porque falla el `INSERT` posterior (`VARCHAR(2)`) |
| `usuario` de 25 caracteres | 500: se guarda en `numero_documento VARCHAR(20)` |
| `GET /total/VI` | `9.8798321E7`, en notación científica |
| Prueba deshabilitada, activada | Falla: esperaba `0.3` y obtuvo `0.30000000000000004` |
| Migraciones de este PR junto con las de R3 | Flyway no arranca: `Found more than one migration with version 2` |

## Hallazgos

Origen: **A** = agente, **Y** = revisión propia (Opus, dirigido por el candidato), **A+Y** = lo encontró el agente y la revisión propia lo corrigió o amplió.

### Bloquean

| # | Severidad | Ubicación | Hallazgo | Corrección | Origen |
| --- | --- | --- | --- | --- | --- |
| 1 | Alta | `AuditoriaJdbcRepository.java:33,35` | Inyección SQL en `motivo` y `orden`. Por `orden` se ejecutan sentencias completas y se altera la tabla | `WHERE motivo = ?`; `orden` desde una lista blanca de columnas y sentido | A+Y |
| 2 | Alta | `application-dev.yml:4-6` | Contraseña, usuario y host interno versionados. El gitleaks del CI **no la detecta**: el pipeline en verde no protege aquí | Rotar la contraseña, usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, y limpiar el historial de la rama | A |
| 3 | Alta | `AuditoriaController.java:26,32` | Sin autenticación ni autorización, y con documentos en la respuesta | Exigir un rol de auditor; responder con un DTO sin documento | A |
| 4 | Alta | `AuditoriaController.java:23,29` | `usuario` llega en el cuerpo: cualquiera firma como otra persona | Tomarlo de la identidad autenticada | A |
| 5 | Alta | `ConsultarAuditoriaHandler.java:25` | Nadie registra simulaciones: `registrar` solo se llama al consultar. El PR no cumple su título y el total siempre es 0 | Registrar desde el command de simulación, en la misma transacción | **Y** |
| 6 | Alta | `AuditoriaController.java:28` | El log imprime la petición completa, con el documento del afiliado | No registrar la petición; quitar `numeroDocumentoAfiliado`, que no se usa | A |
| 7 | Alta | `AuditoriaSimulacion.java:14,23`, `AuditoriaJdbcRepository.java:42`, `ConsultarAuditoriaHandler.java:34`, `AuditoriaController.java:33`, `V2__….sql:7` | Dinero en `double` | `BigDecimal` y `NUMERIC(13,0)`; sumar con `SUM` en la base | A+Y |
| 8 | Alta | `ConsultarAuditoriaHandlerTest.java:15` | Se deshabilitó la prueba que demuestra el hallazgo 7 | Reactivarla con `BigDecimal` | A |
| 9 | Alta | `V2__auditoria_simulacion.sql:1` | Choca con `V2__simulacion.sql` de R3: con ambas, el servicio no arranca | Renumerar a la siguiente versión libre | **Y** |

### También hay que corregir

| # | Severidad | Ubicación | Hallazgo | Corrección | Origen |
| --- | --- | --- | --- | --- | --- |
| 10 | Media | `ConsultarAuditoriaHandler.java:23-27` | Una query escribe. Además, si el registro falla la lectura ya ocurrió, y `/total` no deja rastro | Registrar el acceso con un command propio, antes de entregar los datos | A+Y |
| 11 | Media | `ConsultarAuditoriaHandler.java:4,14` | La aplicación depende de una clase de infraestructura | Puerto en `domain/port` | A |
| 12 | Media | `ConsultarAuditoriaHandler.java:26`, `V2__….sql:4` | El usuario de soporte se guarda en `numero_documento`, mezclado con afiliados | Columna `usuario`, o tabla aparte para accesos | A+Y |
| 13 | Media | `AuditoriaController.java:27,33` | Entradas sin validar: un motivo de 3 letras da 500 | `@Valid`, `@NotBlank`, `@Size(max = 2)` | A |
| 14 | Media | `V2__auditoria_simulacion.sql` | Columnas sin `NOT NULL`, sin índice por motivo y fecha sin zona horaria | `NOT NULL`, índice y `TIMESTAMP WITH TIME ZONE` | A+Y |
| 15 | Baja | `ConsultarAuditoriaHandlerTest.java:23` | La única prueba activa suma una lista vacía | Probar la consulta, el registro y los intentos de inyección | A |

## Qué encontró cada uno

**El agente** (`revisor`) detectó 14 hallazgos en su segunda pasada: 6 altos, 5 medios y 3 bajos. Acertó en lo principal: inyección, contraseña, falta de control de acceso, documento en logs, `double` y prueba deshabilitada.

**La revisión propia** añadió lo que solo aparece al ejecutar el código o al mirar fuera del diff:

- El PR no audita simulaciones (5).
- La inyección permite **escribir**, no solo leer (1).
- La migración choca con la de R3 (9).
- `/total` no deja rastro de quién consultó (10).
- gitleaks no detecta la contraseña: lo ejecuté sobre los commits del PR y no reporta nada (2).

## Qué descarté o corregí del agente

- **«Con `motivo = x' OR '1'='1` se vuelca la tabla completa».** No ocurre en el `POST`: responde 500 sin datos. La inyección es real, pero funciona por `orden` y por `/total/{motivo}`.
- **`NUMERIC(18,2)` para el monto.** El legado usa 13 dígitos sin decimales; corresponde `NUMERIC(13,0)`.
- **El `double` como error de cálculo inmediato.** Con pesos enteros la suma es exacta en magnitudes reales. Lo mantengo como bloqueante porque incumple una regla del proyecto, muestra montos en notación científica y ocultó una prueba en rojo.
- **`DEBUG` en el perfil `dev` como hallazgo propio.** Por sí solo no filtra nada en este código; se resuelve con los hallazgos 2 y 6.
- **Javadoc impreciso y `* 1.0`.** Son ciertos, pero desaparecen al corregir el 7; no merecen un comentario.

## Para aprobar

1. Contraseña rotada y fuera del repositorio.
2. Hallazgos 1 a 9 corregidos, con pruebas que intenten la inyección y el acceso sin permiso.
3. Hallazgos 10 a 14 corregidos o con una tarea acordada.
4. CI en verde y sin pruebas deshabilitadas. La contraseña se verifica a mano, porque gitleaks no la ve.
