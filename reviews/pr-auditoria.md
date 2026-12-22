# Revisión del PR 1: Agrega auditoría de simulaciones

- **Rama:** `feature/auditoria-simulaciones`, commit `f821967`
- **Fecha:** 2026-12-22
- **Decisión:** [Request changes](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6463935081) con 8 comentarios, más una [segunda revisión](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6464324978) con 2. Total: 10

## Por qué

El PR expone una contraseña, permite inyección SQL y muestra documentos y montos sin control de acceso. En una prueba local, una petición vació la tabla de auditoría en PostgreSQL.

**«Urge para el cierre de mes»:** la urgencia no cambia la decisión. El reporte tampoco serviría hoy: nada en el PR registra simulaciones, así que el total sería 0.

**Ya, aunque el PR no se integre:** rotar la contraseña. Borrar la línea no basta, porque sigue en el historial.

**Sí o sí antes de integrar:**

1. Sacar la contraseña del código y del historial de la rama.
2. Cerrar las dos inyecciones SQL.
3. Quitar el documento del log.
4. Exigir autenticación y rol, tomar el usuario de la sesión y validar la entrada.
5. Usar `BigDecimal` y `NUMERIC(13,0)`, y reactivar la prueba.
6. Separar la escritura de la consulta y sacar Spring y JDBC de `application`.
7. Renombrar la migración a `V3`.

## Comentados en el PR

| # | Archivo:línea | Severidad | Problema | Corrección |
| --- | --- | --- | --- | --- |
| 1 | `application-dev.yml:6` | Crítica | Contraseña en el repositorio y en su historial | Rotarla y usar una variable de entorno |
| 2 | `AuditoriaJdbcRepository.java:33` | Crítica | Inyección SQL por `motivo`: `/total` sumó todos los motivos | `WHERE motivo = ?` y validar el motivo |
| 3 | `AuditoriaJdbcRepository.java:35` | Crítica | Inyección SQL por `orden`: permitió vaciar la tabla | Lista blanca de columnas y dirección |
| 4 | `AuditoriaController.java:28` | Alta | El documento del afiliado queda en el log | No registrar el cuerpo de la petición |
| 5 | `AuditoriaController.java:26` | Alta | Lista documentos y montos sin control de acceso; el cliente declara quién consulta | Autenticación, rol y usuario de la sesión |
| 6 | `AuditoriaSimulacion.java:14` | Alta | Dinero en `double`; la prueba que lo evidencia está desactivada | `BigDecimal`, `NUMERIC(13,0)` y reactivar la prueba |
| 7 | `ConsultarAuditoriaHandler.java:25` | Media | La consulta escribe: rompe CQRS y, si falla el registro, falla la lectura | Separar el registro y usar un puerto |
| 8 | `V2__auditoria_simulacion.sql:1` | Alta al integrar | Choca con `V2__simulacion_retiro.sql` y Flyway no arranca | Renombrarla a `V3` |
| 9 | `AuditoriaController.java:23` | Alta | Entrada sin validar: un `usuario` de más de 20 caracteres responde 500 y un cuerpo vacío responde 200 | Validar los campos y responder 400 |
| 10 | `ConsultarAuditoriaHandler.java:11` | Alta al integrar | `application` depende de Spring y de un repositorio concreto; `ArquitecturaTest` falla | Puerto en `domain/port` y bean en la configuración |

## Quién encontró qué

**El agente.** El subagente `revisor-seguridad` encontró los 10 puntos comentados leyendo el diff. La sesión principal de Claude Code reprodujo en una copia temporal las inyecciones, el dato en el log, el listado abierto, el error de `double`, la consulta que escribe, el choque de migraciones, la falta de validación y la falla de `ArquitecturaTest`. También avisó que los puntos 9 y 10 faltaban en la primera revisión.

**Yo.** Ningún hallazgo por mi cuenta. Verifiqué los hallazgos en el código, decidí cuáles publicar y pedí cambios.

**Apoyo adicional.** Usé otro chat de Claude. Leyó el diff por separado, llegó a los mismos hallazgos principales, redactó los comentarios y propuso las rebajas de severidad, que acepté.

**Comentarios de otras personas.** Los vi antes de enviar mi revisión, porque aparecen en la misma página. No basé mis comentarios en ellos, sino en la tabla del agente y en el otro chat.

## Descartado o rebajado

| Hallazgo del agente | Decisión | Razón |
| --- | --- | --- |
| `LocalDateTime.now()` en `ConsultarAuditoriaHandler.java:26` | Descartado | La regla del reloj aplica al dominio, y esto es `application`. El propio agente lo marcó como descartable |
| Consulta que escribe, `ConsultarAuditoriaHandler.java:23-28` | De alta a media | Auditar accesos es válido; el problema es dónde se hace |

## Sin comentar en el PR

Quedan como seguimiento. No los comenté para no distraer de lo crítico:

- La única prueba activa suma una lista vacía.
- La consulta no tiene límite de resultados.
- El controlador devuelve el objeto de dominio.
- El reporte «diario» no filtra por fecha.
- El perfil compartido usa `DEBUG`.
- La tabla admite nulos y guarda la fecha sin zona.

## Sin confirmar

- Si la contraseña es real o sigue en uso.
- Si gitleaks la detecta en CI.
- Si la `V2` del PR ya se aplicó en la base de desarrollo. El autor dice que probó contra ella; si se aplicó, renombrar a `V3` exige reparar o recrear ese esquema.
