# Revisión del PR 1: "Agrega auditoría de simulaciones"

**Decisión: solicitar cambios.** El PR permite inyección SQL, publica una credencial y expone datos personales. Además, no audita las simulaciones y su migración choca con la de mi rama.

**Revisión publicada:** [PR 1, revisión 6517140156](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6517140156), con 10 comentarios sobre el commit `f821967`.

## Cómo se revisó

- **Orden real:** primero revisé el diff por mi cuenta. Después lo revisó Claude Code, sin ver mi informe, comparamos los dos y publiqué los comentarios. El subagente `revisor-paridad` se ejecutó **después de publicar**, porque ese paso se me había pasado. Su resultado está en una sección aparte y no cambió los comentarios.
- **Comentario ajeno:** antes de revisar vi en GitHub un comentario de otra persona sobre la dependencia de `application` hacia `infrastructure` (`ConsultarAuditoriaHandler.java:4`). No cuenta como hallazgo mío.
- **Migraciones V2:** el choque lo encontró Claude Code, y el chat también me dio la pista.
- **Uso del chat:** me ayudó a cruzar los dos informes y resumió el mío para pasárselo a Claude Code.
- **Prueba:** se ejecutó una vez un script con copias del SQL del PR, en H2 en memoria y con datos sintéticos. No se compiló el PR, no se probó en PostgreSQL y no se usó la credencial.

## Hallazgos que bloquean

| # | Severidad | Dónde | Qué puede pasar | Corrección | Origen |
|---|---|---|---|---|---|
| 1 | Crítico | `AuditoriaJdbcRepository.java:33-35` | Inyección SQL por `motivo` y `orden`. **Probado en H2:** el total devolvió un saldo de `simulacion_retiro`, y un `orden` manipulado borró las simulaciones | Parámetro para `motivo`; lista cerrada de columnas y direcciones para `orden` | Ambos |
| 2 | Crítico | `application-dev.yml:4-6` | Credencial de PostgreSQL en el repositorio: quien lo lea y alcance esa red podría entrar a la base | Rotarla ya, usar variables de entorno y revisar el historial de Git | Ambos |
| 3 | Crítico | `AuditoriaController.java:23-29`, `ConsultarAuditoriaHandler.java:26` | El usuario viene en la petición y se puede suplantar. Además se guarda en `numero_documento`, que mezcla operador y afiliado | Identidad tomada de la autenticación y en su propia columna | Ambos |
| 4 | Crítico | `AuditoriaController.java:28` | El log guarda la petición completa, con el documento del afiliado | Quitarlo, o registrar solo datos no personales | Ambos |
| 5 | Crítico | `AuditoriaController.java:26-35` | Ninguno de los dos endpoints muestra control de acceso, y `/consultas` devuelve documentos completos | Autenticación, rol de auditoría y respuesta mínima | Ambos; yo solo lo vi en `/total` |
| 6 | Alto | `AuditoriaSimulacion.java:14` y `:23-28`; migración, línea 7 | Dinero en `double`. **Probado:** `0.1 + 0.2` da `0.30000000000000004` | `BigDecimal` y `NUMERIC(13,0)` | Ambos |
| 7 | Alto | `ConsultarAuditoriaHandlerTest.java:14-19` | Se desactivó la prueba que detecta el hallazgo 6 | Corregir el tipo y reactivarla | Ambos |
| 8 | Alto | `ConsultarAuditoriaHandler.java:25` | Solo se registran consultas, con monto 0; ninguna simulación. **Probado:** tras dos consultas, el total sigue en 0 | Registrar desde el comando que simula, en la misma transacción | Claude Code |
| 9 | Alto | `V2__auditoria_simulacion.sql:1` | Mi rama ya tiene una V2. **Probado:** Flyway se detiene con "Found more than one migration with version 2" | Renombrarla a la siguiente versión libre, si ninguna base la aplicó | Claude Code |

**Sobre 3 y 5:** el proyecto no incluye Spring Security, así que un ejemplo con sus clases no compilaría. Primero hay que acordar cómo se autentica y justificar la dependencia. Falta confirmar si hay un gateway que autentique antes.

**Sobre 6:** es Alto y no Crítico porque hoy los montos son pesos enteros, que `double` representa con exactitud en estas magnitudes.

## Hallazgos medios

- **Validación** (`AuditoriaController.java:23-29`, ambos): un motivo de 3 letras o un usuario de más de 20 caracteres falla al guardar, y un orden inexistente falla al leer (probado). La API respondería 500 en lugar de 400 (deducido del código).
- **Paginación** (`AuditoriaJdbcRepository.java:33-37`, ambos): la consulta no tiene límite y lee también los registros de consultas anteriores.
- **Lectura y registro** (`ConsultarAuditoriaHandler.java:23-27`, ambos): si falla el registro, la consulta también falla y no entrega los datos. El problema es el inverso: si falla la lectura, no queda rastro del intento. `/total` nunca deja rastro.
- **Campo sin uso** (`AuditoriaController.java:24`, ambos): `numeroDocumentoAfiliado` se recibe y solo llega al log.
- **Contexto de auditoría** (migración, yo): faltan el usuario autenticado, la correlación, el origen y el sistema ejecutor.
- **Total "diario"** (`ConsultarAuditoriaHandler.java:31-35`, Claude Code): no filtra por fecha ni por evento.
- **Arquitectura y CQRS** (`ConsultarAuditoriaHandler.java:4-6` y `:25`, Claude Code): `application` depende de Spring y de `infrastructure`, y una consulta escribe. Sobre la dependencia, ver el comentario ajeno citado arriba.
- **Esquema y contrato** (migración, líneas 3-9, Claude Code): columnas sin `NOT NULL` ni clave foránea, y endpoints que no están en la spec. El plazo de conservación y quién accede a los datos siguen sin definir (C-12).

## Mejoras que no bloquean

- Nombrar las columnas en lugar de `SELECT *`.
- Guardar la fecha con zona horaria.

## Descartado o no confirmado

- **Entregar datos sin dejar registro en `/consultas`:** descartado. Si el registro falla, la petición falla.
- **Deducir datos con una condición en `orden`:** no confirmado. Falló igual con la condición cierta y con la falsa. No cambia el hallazgo 1, ya probado por otras vías.
- **Falsificar líneas del log con saltos de línea:** no se probó y no se cuenta como hallazgo.

## Revisión posterior del subagente `revisor-paridad`

**Veredicto del subagente: `RECHAZADO`**, por cuatro de sus criterios: dinero en `double` (5), prueba desactivada y falta de pruebas (7), una consulta que escribe (8) y falta de evidencia de ejecución (9).

- **Alcance:** dinero, arquitectura, pruebas, reglas de la spec y compatibilidad con mi rama. **No es una revisión de seguridad:** sus criterios no la cubren. Mencionó la inyección, la credencial, los logs y el acceso como observaciones, pero eso no garantiza que haya buscado todo.
- **Independencia:** no recibió los hallazgos anteriores y declaró no haber abierto `reviews/`, `sessions/` ni `AI_LOG.md`. Sí vio títulos de commits recientes, entre ellos el de esta revisión.
- **Límite:** solo leyó. No hubo compilación ni pruebas del PR.

**Confirma** los hallazgos 1 a 9 y, de los medios, la validación, el campo sin uso, el total "diario", la arquitectura y CQRS, y el esquema y contrato. También confirma la mejora de la zona horaria.

**Nuevo:**
- `application-dev.yml:4-6`: el perfil `dev` ignora `DB_USER` y `DB_PASSWORD`, pero `ComprobacionCredenciales`, de mi rama, seguiría exigiéndolas para arrancar.
- `AuditoriaJdbcRepository.java:42`: un monto nulo se leería como 0 sin avisar.
- `ConsultarAuditoriaHandler.java:11` y `AuditoriaJdbcRepository.java:9`: los objetos se crean con anotaciones de Spring, no en `infrastructure.config`.
- **Alternativa de diseño:** `simulacion_retiro`, de mi rama, ya guarda entrada, resultado y fecha. Quizá baste con leerla mediante un puerto, sin crear otra tabla.

**Descartado:** contar como defecto que el JSON muestre `9.8798321E7`. Es un número válido; el problema es usar `double`, ya recogido en el hallazgo 6.

**Diferencia de severidad:** que la consulta escriba es motivo de rechazo para el subagente y aquí figura como Medio. No está en los comentarios publicados. No cambia la decisión.

## Para aprobar

Resolver los hallazgos 1 a 9 y acordar el tratamiento de los medios. La rotación de la credencial es urgente aunque el PR se cierre.
