# Revisión del PR "Agrega auditoría de simulaciones"

- Rama: `feature/auditoria-simulaciones`, commit `f821967`, contra `main`
- Fecha: 22/12/2026
- **Decisión: pedir cambios (Request changes)**

## Por qué

Dejar rastro de quién consulta la auditoría es una necesidad válida, pero este PR no se puede integrar:

1. **Abre un riesgo grave.** Sin iniciar sesión se puede leer y borrar información de la base de datos, y hay una contraseña publicada.
2. **No cumple su descripción.** Dice que registra "cada consulta hecha por soporte", pero `/total` y las consultas que fallan no se registran. Además, el título habla de auditar simulaciones y la descripción, de consultas: hay que aclarar el alcance.
3. **Rompe el servicio al integrarlo.** Con la rama de la migración no arranca y el build falla.

Se piden cambios y no se rechaza porque los defectos se pueden corregir sin descartar el objetivo.

**Acción inmediata, se integre o no el PR:** rotar la contraseña de `application-dev.yml`. Borrarla del archivo no la saca del historial.

## Hallazgos

Rutas dentro de `service/src/`; las líneas son las de la rama del PR.

### Críticos

| # | Archivo y línea | Hallazgo | Corrección |
| --- | --- | --- | --- |
| 1 | `AuditoriaJdbcRepository.java:33-35` | Inyección SQL: `motivo` y `orden` se concatenan. Entra por el `POST` y por `GET /total/{motivo}`. Permite leer otros datos y borrar filas. | `WHERE motivo = ?`, lista cerrada para el orden y columnas explícitas |
| 2 | `application-dev.yml:4-6` | Contraseña, usuario y host interno de un ambiente compartido. | Rotar la contraseña y usar variables de entorno |
| 3 | `AuditoriaController.java:26-35` | Endpoints sin autenticación ni rol, que devuelven el número de documento y sin paginar. | No publicarlos sin control de acceso. Responder con un DTO sin documento y paginado |
| 4 | `AuditoriaController.java:28` | El log guarda la petición completa, con `numeroDocumentoAfiliado`, un campo que nadie usa. Un salto de línea permite falsificar entradas. | Quitar el campo y no registrar el cuerpo |

### Altos

| # | Archivo y línea | Hallazgo | Corrección |
| --- | --- | --- | --- |
| 5 | `ConsultarAuditoriaHandler.java:25`, `:34-36` | No se registra "cada consulta hecha por soporte", como dice la descripción: faltan `/total` y las consultas que fallan. El título anuncia otra cosa: auditoría de simulaciones. | Registrar todos los accesos, también los fallidos, y alinear título y descripción |
| 6 | `ConsultarAuditoriaHandler.java:26` | El usuario se guarda como número de documento y `CONSULTA` como código de resultado. No hay columna de usuario. | Columna `usuario` propia y no usar el código de resultado para un evento |
| 7 | `AuditoriaController.java:23` | El usuario llega en el cuerpo: cualquiera puede poner el de otra persona. | Tomarlo de la identidad autenticada |
| 8 | `ConsultarAuditoriaHandler.java:24-26` | Se consulta antes de registrar. Si el registro falla, por ejemplo por un motivo de más de 2 caracteres, no queda rastro. | Validar la entrada y registrar el intento antes de consultar |
| 9 | `ConsultarAuditoriaHandler.java:4`, `:25` | `application` depende de `infrastructure`, y una consulta escribe (CQRS). Cada consulta agrega una fila que aparece en la siguiente. | Puertos separados de lectura y escritura; el registro va en un comando |
| 10 | `V2__auditoria_simulacion.sql:1` | Choca con la `V2` de la rama de la migración. Git no muestra conflicto, pero el servicio no arranca. | Renombrar a `V3` |
| 11 | `AuditoriaSimulacion.java:14`, `:23-28`; `V2__auditoria_simulacion.sql:7` | Dinero en `double`. La razón de rendimiento no trae medición, y `/total` carga todas las filas para sumarlas. | `BigDecimal`, `NUMERIC(13, 0)` y `SUM` en la base |
| 12 | `ConsultarAuditoriaHandlerTest.java:15` | La prueba que detecta el defecto anterior está deshabilitada. La otra solo suma una lista vacía. | Corregir el tipo, reactivarla y probar el handler y la API |

### Medios y bajos

| # | Archivo y línea | Severidad | Hallazgo | Corrección |
| --- | --- | --- | --- | --- |
| 13 | `ConsultarAuditoriaHandler.java:31-35` | Media | El "reporte diario" no filtra por fecha: suma todo el histórico. | Recibir la fecha y filtrar por ella |
| 14 | `V2__auditoria_simulacion.sql:2-9` | Media | Todo admite nulos, y `id_simulacion` se llena con `N/A`. | `NOT NULL`, `CHECK` y quitar las columnas que no apliquen a una consulta |
| 15 | `ConsultarAuditoriaHandler.java:26` | Baja | `LocalDateTime.now()` depende de la zona del servidor. | `Clock` inyectado y fecha con zona |
| 16 | `AuditoriaController.java:27` | Baja | La API devuelve el modelo de dominio. | DTO de respuesta |
| 17 | `application-dev.yml:9` | Baja | Nivel DEBUG en un ambiente compartido. | INFO |

**Pregunta para quien hizo el PR:** ¿para qué se guarda el número de documento? Ni el programa legado ni la especificación lo manejan. Es un dato personal, así que su uso debe validarse con el área jurídica o de cumplimiento.

## Qué se comprobó ejecutando

En clones desechables, con datos sintéticos y PostgreSQL 16. No se usó el perfil `dev` ni su contraseña.

| Prueba | Resultado |
| --- | --- |
| `GET /total` con un motivo manipulado | Sumó también los montos de otro motivo |
| `POST` con `motivo` de una comilla y un `UNION` en `orden` | 200, con el usuario de la base de datos en la respuesta |
| `POST` con un `DELETE` dentro de `orden` | Responde 500, **pero borró las filas** |
| El mismo `DELETE` por `GET /total` | No borró: la transacción es de solo lectura |
| Motivo o usuario más largo que su columna | 500 y ningún rastro en la auditoría |
| Petición normal | El documento enviado aparece completo en el log |
| Total de 17.000.000 | Se responde como `1.7E7` |
| Prueba deshabilitada, reactivada | Falla: espera 0,3 y obtiene 0,30000000000000004 |
| Integración con `feature/RETCES01-felipecano` | Sin conflictos en Git; 61 de 114 pruebas fallan por la `V2` repetida y por la regla de capas |

## Quién encontró qué

**Hallazgos míos:** 1 a 9 y 11 a 17, y la pregunta sobre el documento.

**Hallazgos de los agentes** (`revisor-seguridad` y `revisor-paridad-arquitectura`). Coincidieron con los míos y agregaron:

- El choque de migraciones (10), que ya habían detectado en el Reto 3.
- La combinación de comilla y `UNION` que sí devuelve datos por el `POST` (1).
- La falsificación de entradas del log (4).
- La carga de todas las filas en memoria para sumar (11).
- El total en notación científica, que se confirmó al ejecutar.

Las listas no son del todo independientes: el informe de `revisor-seguridad` cita la mía, así que la tuvo a la vista.

**Comprobado al ejecutar, sin que nadie lo hubiera demostrado antes:** el borrado de filas por el `POST`.

**Descartado o ajustado de los agentes:**

- **Limpiar el historial de Git:** descartado. Rotar la contraseña elimina el riesgo sin reescribir un historial compartido.
- **Violación de capas en `AuditoriaSimulacion`:** descartado como tal, porque no importa ningún framework. Lo que está mal son sus datos (6).
- **Severidad alta o media para el acceso y los logs (3 y 4):** queda en crítica, porque exponen datos personales.
- **Ampliar `CapasTest`:** es una mejora de nuestra rama, no un defecto de este PR.

**Ajustado de mi lista y de los agentes:** se afirmaba que el PR incumple porque no audita simulaciones. Su descripción solo promete registrar consultas, así que el hallazgo 5 se corrigió.

**Ajustado de mi lista:** no conviene aceptar solo `VI` y `ED` al filtrar. Las simulaciones con otro motivo se guardan como R01 y también deben poder auditarse; basta con validar el tamaño y usar parámetros.

## Para aprobarlo

1. Contraseña rotada y fuera del repositorio.
2. Hallazgos 1 a 12 corregidos, cada uno con su prueba.
3. Integrado con la rama de la migración y con el pipeline en verde.

## Comentarios para GitHub

Textos preparados para publicar en el PR. Las líneas son las de su rama.

### Cierre de la revisión (Request changes)

```markdown
Dejar rastro de las consultas de soporte es necesario y el objetivo es válido, pero el PR aún no se puede integrar.

**Acción inmediata:** rotar la contraseña de `application-dev.yml`, se integre o no este PR. Quitarla del archivo no la borra del historial.

**Bloqueantes de seguridad**
1. Inyección SQL en `motivo` y `orden`. Se comprobó en un ambiente desechable: permite leer datos y borrar filas.
2. Contraseña versionada en el repositorio.
3. Endpoints sin control de acceso que exponen documentos y totales.
4. La petición completa, con número de documento, queda en los logs.

**También necesario para integrar**

5. No se registra "cada consulta hecha por soporte": faltan `/total` y las consultas que fallan. Además, el título habla de simulaciones y la descripción, de consultas.
6. El usuario se puede falsificar y se guarda en `numero_documento`.
7. `application` depende de `infrastructure` y la consulta escribe.
8. Montos en `double`, con la prueba que lo detecta deshabilitada.
9. La migración `V2` choca con la de simulaciones y el servicio no arranca.
10. El reporte diario no filtra por fecha.

Dejé el detalle en cada línea. Reviso de nuevo apenas esté la corrección.
```

### Comentarios por línea

**1. `AuditoriaJdbcRepository.java`, línea 33**

```markdown
Hallazgo **crítico** de inyección SQL: `motivo` y `orden` (línea 35) se concatenan. Se comprobó en un ambiente desechable que permite leer datos y borrar filas. Corrección: `WHERE motivo = ?` y una lista cerrada de columnas para el orden.
```

**2. `application-dev.yml`, línea 6**

```markdown
Hallazgo **crítico** de exposición de secretos: la contraseña está versionada junto con el host interno. Corrección: rotarla ya, se integre o no el PR, y usar variables de entorno. Borrarla no la elimina del historial.
```

**3. `AuditoriaController.java`, línea 26**

```markdown
Hallazgo **crítico** de control de acceso: el endpoint no exige autenticación ni rol, y cualquiera puede listar documentos sin paginación. `/total` tiene el mismo problema. Corrección: exigir autenticación y rol, y paginar la respuesta.
```

**4. `AuditoriaController.java`, línea 28**

```markdown
Hallazgo **crítico** de datos personales en logs: se imprime la petición completa, con `numeroDocumentoAfiliado`, un campo que además no se usa. Corrección: no registrar el cuerpo y eliminar el campo.
```

**5. `ConsultarAuditoriaHandler.java`, línea 4**

```markdown
Hallazgo **alto** de arquitectura: `application` depende de `infrastructure` sin un puerto, y la consulta escribe, lo que rompe CQRS. Corrección: puertos separados de lectura y registro, y mover el registro a un comando.
```

**6. `ConsultarAuditoriaHandler.java`, línea 24**

```markdown
Hallazgo **alto** de trazabilidad: se consulta antes de registrar. Si el insert falla (`motivo` de más de 2 caracteres o `usuario` de más de 20), no queda rastro, aunque la descripción dice que se registra "cada consulta hecha por soporte". Corrección: validar la entrada y registrar el intento antes de consultar.
```

**7. `ConsultarAuditoriaHandler.java`, línea 25**

```markdown
Hallazgo **medio** de alcance: el título anuncia auditoría de simulaciones, pero la descripción y el código solo tratan consultas de soporte. Corrección: aclarar el alcance y alinear título y descripción.
```

**8. `ConsultarAuditoriaHandler.java`, línea 26**

```markdown
Hallazgo **alto** de integridad: `usuario` se guarda en `numero_documento`, no hay columna de usuario y el valor llega en el cuerpo, así que es falsificable. Corrección: columna propia e identidad tomada del token. ¿Para qué se necesita el documento? Si no hace falta, es mejor no guardarlo.
```

**9. `ConsultarAuditoriaHandler.java`, línea 34**

```markdown
Hallazgo **alto** de auditoría incompleta: `/total` no registra la consulta, aunque la descripción dice que se registra "cada consulta hecha por soporte". Además, el reporte diario no filtra por fecha y suma todo el histórico. Corrección: registrar también esta consulta y filtrar por fecha.
```

**10. `AuditoriaSimulacion.java`, línea 24**

```markdown
Hallazgo **alto** de precisión monetaria: se suma dinero en `double` y el argumento de rendimiento no trae medición. Corrección: `SUM` en SQL sobre `NUMERIC` y `BigDecimal` en Java.
```

**11. `ConsultarAuditoriaHandlerTest.java`, línea 15**

```markdown
Hallazgo **alto** de calidad de pruebas: la prueba deshabilitada oculta el defecto de `double`. Al reactivarla obtiene 0,30000000000000004 en lugar de 0,3. Corrección: corregir el tipo y dejarla activa.
```

**12. `V2__auditoria_simulacion.sql`, línea 1**

```markdown
Hallazgo **alto** de migración: esta `V2` choca con la de simulaciones y el servicio no arranca con ambas. Corrección: renumerar a `V3`, usar `NUMERIC` y agregar `NOT NULL`. Si ya se aplicó en dev, hay que definir cómo corregir la tabla y el historial de Flyway antes de renumerar.
```
