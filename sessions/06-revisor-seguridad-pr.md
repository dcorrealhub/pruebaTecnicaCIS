# Subagente revisor-seguridad: PR de auditoría

> Transcripción saneada, generada desde el registro local de Claude Code. Conserva completos los mensajes del usuario y las respuestas de Claude.
> Se omiten el razonamiento interno y la salida de las herramientas, y los comandos largos se recortan: el código resultante está en los commits.
> Se reemplazaron correos, rutas personales, identificadores internos y nombres de otros candidatos.

## Encargo · 2026-12-29 17:16 UTC

Revisa el pull request "Agrega auditoría de simulaciones" de otro desarrollador, en C:/dev/PruebaTI. El cambio es `git diff origin/main...origin/feature/auditoria-simulaciones` (un commit, f821967, 7 archivos). Usa solo git diff y git show: no cambies de rama ni modifiques nada. La rama de trabajo actual (entrega/alexander-antolinez) ya tiene su propia API, perfiles y migración V2; evalúa también qué pasaría al integrar ambas. El autor declara: registra cada consulta de soporte en una tabla de auditoría; expone POST /api/v1/auditoria/consultas con filtro por motivo y orden configurable, y GET /api/v1/auditoria/total/{motivo} para el reporte diario; agrega un perfil dev; usa double por rendimiento; deja una prueba deshabilitada por decimales. Comprueba también si el cambio hace lo que declara. Para cada hallazgo da archivo y línea en la versión de la rama, severidad, cómo se aprovecha o qué rompe, y corrección propuesta. No ejecutes Maven ni Docker: la sesión principal los está usando para lo mismo. No te conectes al servidor de application-dev.yml ni uses o repitas su contraseña. No leas .env, ni ramas de otros candidatos, ni los comentarios existentes del PR en GitHub.

**Herramienta: Bash** — Muestra los archivos del cambio con la contraseña oculta

```bash
cd C:/dev/PruebaTI; git log --format='%h %an %s%n%b' origin/main..origin/feature/auditoria-simulaciones; git diff --stat origin/main...origin/feature/auditoria-simulaciones; for f in $(git diff --name-only origin/main...origin/feature/auditoria-simulaciones); do echo "=== $f"; git show origin/featur
```

**Herramienta: Bash** — Muestra permisos, configuración y seguridad de la rama actual

```bash
cd C:/dev/PruebaTI; git status --short; grep -n '^#' spec/spec.md; awk '/^## 11/{p=1} /^## 12/{p=0} p' spec/spec.md; git ls-tree -r --name-only HEAD service; for f in $(git ls-files service | grep -E 'resources/.*(sql|ya?ml|properties)$|SeguridadConfig|Perfil.java|ManejadorErrores|ArquitecturaTest')
```

**Herramienta: Bash** — Muestra la base origin/main

```bash
cd C:/dev/PruebaTI; git ls-tree -r --name-only origin/main; for f in $(git ls-tree -r --name-only origin/main service | grep -E 'pom.xml|resources|sql$|\.java$'); do echo "=== $f"; git show origin/main:$f | cat -n; done
```

**Herramienta: Bash** — Comprueba la integración entre ramas y el contexto, sin mostrar la contraseña

```bash
cd C:/dev/PruebaTI; B=origin/feature/auditoria-simulaciones
echo "literal?"; git show $B:service/src/main/resources/application-dev.yml | grep -n 'password:' | grep -q '\${' && echo "usa variable" || echo "literal"
echo "commits que tocan application-dev:"; git log --all --format='%h %D' -- '*application-dev.yml'
echo "merge-base"; git merge-base HEAD $B; git rev-parse origin/main
echo "simulacion de merge"; git merge-tree --write-tree HEAD $B >/dev/null; echo "exit $?"
git merge-tree --write-tree --name-only HEAD $B | tail -n +2 | head
cat .github/workflows/ci.yml .gitignore
cat -n service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarSimulacionHandler.java
cat -n service/src/main/java/co/com/proteccion/cis/retiros/application/command/SimularRetiroHandler.java
cat -n service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/config/CasosDeUsoConfig.java
sed -n 1,60p service/src/test/java/co/com/proteccion/cis/retiros/infrastructure/persistence/SimulacionesJdbcTest.java
```

### Informe final

VEREDICTO: RECHAZADO

Alcance: `origin/main...origin/feature/auditoria-simulaciones` (commit f821967), contrastado con `CLAUDE.md`, la sección 11 de la spec y la rama actual. Es una revisión estática: no ejecuté nada. Las líneas son de la versión de la rama del PR.

Rutas abreviadas:
- `J/` = `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/`
- `R/` = `C:/dev/PruebaTI/service/src/main/resources/`
- `T/` = `C:/dev/PruebaTI/service/src/test/java/co/com/proteccion/cis/retiros/`

Los archivos del PR solo existen en su rama: `git show origin/feature/auditoria-simulaciones:<ruta>`.

## Hallazgos confirmados por lectura

| Severidad | Archivo:línea | Categoría | Problema y cómo se aprovecha o qué rompe | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Bloqueante | `J/infrastructure/persistence/AuditoriaJdbcRepository.java:33` (llega desde `J/infrastructure/web/AuditoriaController.java:29` y `:34`) | A03 Inyección | `motivo` se concatena entre comillas. En `GET /total/{motivo}`, `x' OR '1'='1` suma toda la tabla. Un `UNION SELECT` de 8 columnas compatibles permite sacar números de otras tablas a través del total, y ese endpoint no deja rastro. En el POST, un `motivo` inyectado también ejecuta el SELECT, pero el INSERT posterior falla en `VARCHAR(2)` y responde 500 sin datos. | `WHERE motivo = ?` con parámetro enlazado. Validar el motivo en la entrada. |
| Bloqueante | `J/infrastructure/persistence/AuditoriaJdbcRepository.java:34-36` | A03 Inyección | `orden` se concatena en `ORDER BY`. Permite extraer datos a ciegas con `CASE WHEN (subconsulta)`, observando el orden o el error. Un `ORDER BY` no admite parámetro enlazado, así que `?` no lo arregla. | Lista cerrada: un enum que se traduce a columnas y dirección constantes. Cualquier otro valor, 400. |
| Bloqueante | `R/application-dev.yml:6` (servidor y usuario en `:4-5`) | A02/A05/A07 Secretos | Contraseña literal de una base compartida, junto con servidor y usuario. Quien lea el repositorio tiene la credencial. Borrarla en otro commit no la quita del historial. | Rotar la credencial ya. Quitar el archivo o usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}` sin valor por defecto. Limpiar el historial de la rama antes de integrar. Revisar los accesos a esa base. |
| Bloqueante | `J/infrastructure/web/AuditoriaController.java:26` y `:32` | A01 Control de acceso | Ningún endpoint declara perfiles ni tiene fila en la tabla de permisos. Sobre `origin/main`, que no tiene Spring Security, ambos quedan abiertos a cualquiera que alcance el puerto. | Decidir con negocio qué perfil los usa. Agregar la fila en la sección 11, el permiso en `Perfil` y la regla en `SeguridadConfig`. Probar perfil permitido, perfiles denegados (403) y sin credenciales (401). |
| Bloqueante | `J/infrastructure/web/AuditoriaController.java:23` y `:29`; `J/application/query/ConsultarAuditoriaHandler.java:23-26` | A01/A09 Identidad falsificable | `usuario` llega en el cuerpo. Cualquiera consulta a nombre de otro, o con `null`, y la auditoría pierde valor probatorio. Incumple "usuario y perfil salen de la autenticación". | Quitar el campo de la petición y pasar el `Usuario` autenticado, como hace `SimulacionesController`. |
| Bloqueante | `J/infrastructure/web/AuditoriaController.java:27` y `:33`; `J/domain/model/AuditoriaSimulacion.java:11` y `:14` | A01 / SEG-04 | Se serializa la entidad completa, con `numeroDocumento` y `montoAprobado`. El `AUDITOR`, destinatario natural, no puede ver importes. Ningún perfil tiene declarado el número de documento. El total también es un importe. | DTO de respuesta sin documento. Importes solo si el perfil tiene `VER_IMPORTES`, decidido en `application`. |
| Bloqueante | `J/infrastructure/web/AuditoriaController.java:28` | A09 Datos sensibles en logs | `log.info` escribe el `record` completo, incluido `numeroDocumentoAfiliado`, en nivel INFO, es decir, en cualquier entorno. Ese campo no se usa para nada más: se pide solo para filtrarlo al log. También registra el texto de una inyección, con riesgo de falsear líneas del log. | Quitar ese log y el campo `numeroDocumentoAfiliado`. |
| Bloqueante | `J/application/query/ConsultarAuditoriaHandler.java:4-6`, `:11`, `:33` | Arquitectura | `application` importa Spring y una clase concreta de `infrastructure`. No hay puerto. Al integrar, falla `aplicacionSinFrameworksNiInfraestructura` de `ArquitecturaTest`. | Puertos en `domain.port`, implementación en `persistence` y handler sin anotaciones registrado en `CasosDeUsoConfig`. |
| Bloqueante | `J/application/query/ConsultarAuditoriaHandler.java:25` | Arquitectura / CQRS | Un handler de consulta hace un INSERT. `consultasNoEscriben` no lo detecta, porque solo prohíbe `RegistroSimulaciones`. | Puertos de lectura y escritura separados. Registrar el acceso con un comando propio, coordinado desde fuera de `query`. Ampliar la regla de ArchUnit a todos los puertos de escritura. |
| Bloqueante (al integrar) | `R/db/migration/V2__auditoria_simulacion.sql:1` | Migraciones | La rama actual ya tiene `V2__simulacion_retiro.sql`. Los nombres son distintos, así que Git fusiona sin conflicto (comprobado con `git merge-tree`). Flyway rechaza dos migraciones con versión 2: la aplicación no arranca y fallan las pruebas que levantan base de datos. | Renumerar a `V3__...`. Si alguna base ya aplicó esta V2, incluida la compartida, corregir su historial de Flyway de forma controlada. |
| Alta | `J/application/query/ConsultarAuditoriaHandler.java:25-26`; `R/db/migration/V2__auditoria_simulacion.sql:3-4` | Funcional / integridad | **No audita simulaciones.** El único INSERT es el de la propia consulta, con `idSimulacion="N/A"`, monto 0 y el **usuario guardado en `numero_documento`**. Sin otra fuente de datos, el total del reporte siempre es 0. Además, esas filas llevan el mismo motivo y contaminan los resultados siguientes. | Registrar el evento al simular, en la misma transacción que `RegistroSimulaciones`, con el id real. Guardar los accesos aparte, con columna `usuario`. |
| Alta | `J/domain/model/AuditoriaSimulacion.java:14`, `:19-28`; `J/application/query/ConsultarAuditoriaHandler.java:34`; `J/infrastructure/persistence/AuditoriaJdbcRepository.java:42`; `J/infrastructure/web/AuditoriaController.java:33`; `R/db/migration/V2__auditoria_simulacion.sql:7` | Dinero | `double` y `DOUBLE PRECISION` en todo el recorrido, contra la convención. 0.1 + 0.2 da 0.30000000000000004, y desde 10 millones el JSON sale en notación científica (`1.2E7`). El argumento de rendimiento no se sostiene: el costo está en traer todas las filas para sumarlas en Java. Con pesos enteros la suma sería exacta en rangos normales, pero nada en el tipo ni en la tabla lo garantiza. | `BigDecimal` y `NUMERIC(13,0)`, como `simulacion_retiro`. Calcular el total con `SUM` en la base. |
| Alta | `T/application/query/ConsultarAuditoriaHandlerTest.java:15` | Pruebas | La prueba deshabilitada detecta el defecto de `double`. No es un problema del pipeline: falla igual en cualquier máquina. `CLAUDE.md` prohíbe desactivarla. | Pasar a `BigDecimal`, reactivarla y no relajar la aserción. |
| Alta | `T/application/query/ConsultarAuditoriaHandlerTest.java:22-25` | Pruebas | La única prueba nueva activa suma una lista vacía. Nada cubre handler, SQL, endpoints, permisos ni inyección: un CI en verde no demuestra nada. | Pruebas de API por perfil, de repositorio con entradas maliciosas y de registro del evento. |
| Media | `J/application/query/ConsultarAuditoriaHandler.java:33-36` | Funcional | El "reporte diario" no filtra por fecha: suma todo el histórico. Tampoco deja rastro, aunque el PR declara registrar cada consulta. | Recibir la fecha como dato, filtrar por rango y registrar el acceso. |
| Media | `J/application/query/ConsultarAuditoriaHandler.java:24-26`; `R/db/migration/V2__auditoria_simulacion.sql:4-5` | Errores / validación | Primero lee y luego registra, sin transacción ni validación. Con motivo de más de 2 caracteres o usuario de más de 20, el INSERT falla con 500. La lectura ya ocurrió y no queda rastro. | Validar la entrada (400). Ampliar columnas: en la rama actual son `motivo VARCHAR(10)` y `creada_por VARCHAR(100)`. Registrar el intento antes de leer. |
| Media | `J/infrastructure/persistence/AuditoriaJdbcRepository.java:33-37` | Disponibilidad | `SELECT *` sin límite, y cada consulta agrega una fila. La respuesta crece sin techo, y el total también carga todo en memoria. | Paginación con tamaño máximo y columnas explícitas. |
| Media | `R/db/migration/V2__auditoria_simulacion.sql:3-9` | Esquema | Todas las columnas admiten nulos y no hay `CHECK`, clave foránea ni índice. Una `fecha_evento` nula provoca `NullPointerException` en la línea 44 del repositorio. `id_simulacion VARCHAR(40)` no es compatible con el `UUID` de `simulacion_retiro`. | `NOT NULL`, `UUID` con clave foránea, índice por `(motivo, fecha_evento)`. |
| Media | `R/application-dev.yml:4` | A05 Configuración | El perfil `dev` apunta a una base compartida y Flyway está activo en `application.yml`. Arrancar con `dev` desde cualquier rama migra esa base. Al integrar, además, prevalece sobre `DB_URL`, `DB_USER` y `DB_PASSWORD`. | Desarrollo local con `docker compose` y `.env`. Migrar bases compartidas solo desde un despliegue controlado. |
| Baja | `J/application/query/ConsultarAuditoriaHandler.java:26`; `J/domain/model/AuditoriaSimulacion.java:16`; `R/db/migration/V2__auditoria_simulacion.sql:9` | Trazabilidad | `LocalDateTime.now()` sin zona: la hora depende del servidor y no se puede fijar en pruebas. | `Instant`, `TIMESTAMP WITH TIME ZONE` y reloj inyectado. |

## Lo declarado frente a lo que hace

| Declaración | Resultado |
| --- | --- |
| Registra cada consulta de soporte en auditoría | Parcial. Solo el POST, con usuario falsificable y en la columna equivocada. No cubre el GET ni los INSERT fallidos. |
| "Auditoría de simulaciones" (título) | No. Ninguna simulación se registra. |
| Filtro por motivo y orden configurable | Sí, pero ambos son inyectables. |
| Total para el reporte diario | No. No filtra por día y, con el código entregado, siempre da 0. |
| Perfil `dev` | Existe, con una contraseña real en el repositorio. |
| `double` por rendimiento | Sin medición, y no ataca el costo real. |
| Prueba deshabilitada por decimales | Oculta un defecto real del cambio. |

## Qué pasa al integrar con `entrega/alexander-antolinez`

1. **Git fusiona sin conflictos**, así que la integración parece segura y no lo es.
2. **La aplicación no arranca** por la V2 duplicada.
3. **Falla `ArquitecturaTest`** por las dependencias del handler.
4. Corregido lo anterior, **los endpoints quedan inaccesibles**: `anyRequest().denyAll()` responde 401 sin credenciales y 403 a todos los perfiles. Es una buena protección, pero la función no serviría.
5. **Agregar solo la regla de acceso sería peligroso:** activaría la inyección sobre una base que ya tiene `simulacion_retiro`, con saldos y embargos, y le daría importes al `AUDITOR`.
6. **La simulación sigue sin auditarse:** `SimularRetiroHandler` no llama a nada de este PR.

Conviene rehacer el cambio sobre la rama integrada en lugar de parchearlo. Orden sugerido: rotar la credencial, definir permisos con negocio, puertos y parámetros enlazados, `V3` con `NUMERIC`, y pruebas.

## Sospechas, sin confirmar

- **Escritura o borrado por inyección en `orden`** (sería Bloqueante, mismo origen). El driver de PostgreSQL suele aceptar varias sentencias separadas por `;` cuando no hay parámetros, y el POST no abre transacción. Un `id; DELETE FROM ...` probablemente se ejecute y confirme aunque la API responda 500. El GET usa transacción de solo lectura, que debería frenar una escritura simple. Conviene probarlo solo contra el PostgreSQL local.
- **SQL en los logs:** un error de sintaxis inyectado puede dejar la sentencia completa en el log en `origin/main`. En la rama actual, `ManejadorErrores` solo registra el tipo y el origen.

## No verificado

- Compilación, pruebas, arranque y explotación real: no ejecuté Maven ni Docker, por instrucción.
- Vigencia y alcance de la credencial. Solo comprobé que es un valor literal y que, en las referencias locales, únicamente f821967 toca ese archivo. No me conecté al servidor ni reproduzco el valor.
- Resultado del CI y de gitleaks en el PR, y si alguna base ya aplicó esta V2.
- Qué perfil debe usar la auditoría y si puede guardar el documento del afiliado: es decisión de negocio.
- No leí los comentarios del PR, `.env` ni ramas de otros candidatos.
