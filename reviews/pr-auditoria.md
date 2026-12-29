# Revisión del PR #1: Agrega auditoría de simulaciones

**Decisión: REQUEST CHANGES**

## 1. Identificación y alcance del PR revisado

| Dato | Valor |
|---|---|
| Repositorio | `dcorrealhub/pruebaTecnicaCIS` |
| PR | #1, "Agrega auditoría de simulaciones" (abierto al revisarlo) |
| Rama | `feature/auditoria-simulaciones` |
| Commit revisado | `f821967e4ecbea513cb1d9487f781285ad89a5e9` |
| Base | `main` en `d52eb24a547ebe2532607c23200856e183e8e2ca` |
| Punto de bifurcación | `f0f36ee`. Desde entonces, `main` solo cambió `README.md` |
| Cambios | 7 archivos nuevos, 194 líneas añadidas |
| Fecha de revisión | 2026-12-28 |

### Archivos revisados

Los números de línea corresponden a la versión nueva de cada archivo. Raíz Java: `service/src/main/java/co/com/proteccion/cis/retiros/`.

| Nombre usado en este documento | Ruta |
|---|---|
| `ConsultarAuditoriaHandler.java` | Raíz Java + `application/query/` |
| `AuditoriaSimulacion.java` | Raíz Java + `domain/model/` |
| `AuditoriaJdbcRepository.java` | Raíz Java + `infrastructure/persistence/` |
| `AuditoriaController.java` | Raíz Java + `infrastructure/web/` |
| `application-dev.yml` | `service/src/main/resources/` |
| `V2__auditoria_simulacion.sql` | `service/src/main/resources/db/migration/` |
| `ConsultarAuditoriaHandlerTest.java` | `service/src/test/java/co/com/proteccion/cis/retiros/application/query/` |

## 2. Metodología de revisión

### OpenCode (informe inicial)
- Según su informe, revisó los siete archivos contra `AGENTS.md`, `spec/spec.md` y el perfil `parity-reviewer`.
- Declaró no haber consultado comentarios ni revisiones, ni ejecutado pruebas.

### Copilot (revisión independiente y contraste)
- Análisis estático del diff `origin/main...origin/feature/auditoria-simulaciones`, hecho antes de recibir el informe completo de OpenCode.
- Lectura del contexto de la base: esquema, configuración, `pom.xml`, CI, README, reglas de negocio y legado.
- Consulta del estado del CI y de la visibilidad del repositorio. "Build y pruebas" y "Detección de secretos" estaban en verde; el repositorio es público.
- Comprobación de que la contraseña es un valor literal, sin mostrarlo.
- Contraste posterior de cada hallazgo de OpenCode contra el diff.

### Revisor humano (@keiver31)
- Verificó personalmente las migraciones de `origin/main` y de su rama de entrega (sección 5).
- Aportó el informe de OpenCode y pidió no ejecutar la prueba temporal.
- No se registran otras comprobaciones ni hallazgos propios.


### Comprobaciones realizadas por el revisor humano

Verifiqué personalmente el diff del PR #1 mediante:

`gh pr diff 1 | Select-String -Pattern 'WHERE|ORDER BY|@Disabled|DOUBLE PRECISION'`

La revisión permitió confirmar:

- Concatenación directa del motivo y del orden en SQL,
  lo que introduce un riesgo de inyección.
- Uso de DOUBLE PRECISION en el almacenamiento de
  montos monetarios.
- Deshabilitación explícita de una prueba debido a
  diferencias de decimales.

Estas comprobaciones respaldan los hallazgos de los
agentes de IA y mi decisión de solicitar cambios.

Adicionalmente, descarté la duplicidad de Flyway como
defecto del PR original después de comparar las
migraciones de origin/main con mi rama de entrega.

La validación fue estática. No ejecuté consultas
maliciosas ni código del pull request.

## 3. Hallazgos confirmados

"Confirmado" significa verificado por Copilot sobre el código. No implica ejecución ni validación humana.

### H1 · Crítica · Contraseña literal en un repositorio público
- **Archivo y línea:** `application-dev.yml:6`
- **Origen:** OpenCode #2. Copilot añadió la exposición pública y el fallo del control en CI.
- **Evidencia:** la contraseña es un literal, no una variable de entorno, junto a la URL de un host interno y un usuario. El check de secretos pasa en verde.
- **Impacto:** la credencial debe darse por comprometida y el CI no lo advierte.
- **Corrección:** rotarla de inmediato, usar una variable de entorno o un gestor de secretos, limpiar el historial de la rama y añadir una regla de gitleaks que cubra el caso.

### H2 · Crítica · Inyección SQL
- **Archivo y línea:** `AuditoriaJdbcRepository.java:33-35`; entradas en `AuditoriaController.java:27-35`
- **Origen:** OpenCode #3. Copilot añadió la vía `GET /total/{motivo}`.
- **Evidencia:** `motivo` y `orden` se concatenan en el SQL.
- **Impacto:** alteración de la consulta y exposición de datos. `orden` permite inyección ciega y el `GET` permite extraer valores numéricos.
- **Corrección:** parametrizar `motivo`, validar sus valores y limitar `orden` a una lista cerrada de columnas y sentidos.

### H3 · Crítica si no hay control externo · Identidad falsificable y sin autorización
- **Archivo y línea:** `AuditoriaController.java:11-36`; `usuario` en las líneas 23-24 y 29
- **Origen:** OpenCode #7 y su riesgo de autorización; Copilot.
- **Evidencia:** el actor llega en el cuerpo de la petición. No hay control de acceso ni dependencia de Spring Security.
- **Impacto:** el actor registrado se puede suplantar. Sin un control delante, cualquiera con acceso de red puede consultar la auditoría.
- **Corrección:** autenticar, autorizar por rol y tomar el actor de la identidad autenticada.
- **Pendiente:** si existe un gateway que proteja el servicio y no se pueda eludir.

### H4 · Alta · La auditoría guarda datos equivocados
- **Archivo y línea:** `ConsultarAuditoriaHandler.java:25-26`; `AuditoriaController.java:23-24`
- **Origen:** OpenCode #7; Copilot.
- **Evidencia:** `usuario` ocupa la posición de `numeroDocumento`. `numeroDocumentoAfiliado` se recibe y no se usa.
- **Impacto:** no se sabe qué afiliado se consultó y la columna de documento contiene nombres de usuario.
- **Corrección:** guardar actor y afiliado en campos separados.

### H5 · Alta · El total del "reporte diario" no es fiable
- **Archivo y línea:** `ConsultarAuditoriaHandler.java:25-26` y `33-36`
- **Origen:** OpenCode #4 y #5. Copilot añadió la falta de filtro por evento y resultado.
- **Evidencia:** el único registro que inserta el PR usa monto 0. El total no filtra por fecha, evento ni código de resultado.
- **Impacto:** solo con este PR el total es 0. Con datos de otra fuente sumaría todo el histórico, incluidos eventos que no corresponden.
- **Corrección:** definir el origen de los montos y filtrar por día, zona horaria, evento y resultado `A00`/`A01`.

### H6 · Alta · Exposición de datos personales
- **Archivo y línea:** `AuditoriaController.java:28-29`
- **Origen:** OpenCode #8 (log). Copilot añadió la respuesta de la API.
- **Evidencia:** se registra en el log el request completo, con el documento del afiliado. La respuesta devuelve `numeroDocumento` sin enmascarar.
- **Impacto:** fuga de datos personales por logs y API.
- **Corrección:** registrar solo metadatos y devolver un DTO con el documento enmascarado.

### H7 · Media · Las consultas contaminan los resultados
- **Archivo y línea:** `ConsultarAuditoriaHandler.java:24-26`
- **Origen:** Copilot.
- **Evidencia:** cada consulta se inserta en la misma tabla con el `motivo` consultado.
- **Impacto:** los registros de consultas aparecen en las búsquedas siguientes.
- **Corrección:** separar los eventos de consulta de los de simulación, o filtrar por tipo de evento.

### H8 · Media · Validación insuficiente
- **Archivo y línea:** `AuditoriaController.java:23-24` y `27`; `V2__auditoria_simulacion.sql:3-9`
- **Origen:** OpenCode #9; Copilot.
- **Evidencia:** no hay `@Valid` ni restricciones. `usuario` se inserta en una columna `VARCHAR(20)`.
- **Impacto:** se admiten nulos y motivos inexistentes. Un usuario largo haría fallar el `INSERT`.
- **Corrección:** validar obligatoriedad, formato, longitud y valores admitidos.

### H9 · Media · Los intentos fallidos no quedan auditados
- **Archivo y línea:** `ConsultarAuditoriaHandler.java:24-25`
- **Origen:** Copilot.
- **Evidencia:** el registro se hace después de la búsqueda.
- **Impacto:** si la búsqueda falla, el intento no queda en la tabla de auditoría.
- **Corrección:** registrar el intento y su resultado, también cuando falle.

### H10 · Media · `double` para montos
- **Archivo y línea:** `AuditoriaSimulacion.java:14` y `23-29`; `AuditoriaJdbcRepository.java:42`; `V2__auditoria_simulacion.sql:7`
- **Origen:** OpenCode #6; Copilot.
- **Evidencia:** modelo, suma, lectura y columna usan `double` o `DOUBLE PRECISION`.
- **Impacto:** errores de precisión si hay decimales. Con pesos enteros, la suma es exacta en rangos realistas.
- **Corrección:** usar `BigDecimal`, `getBigDecimal()` y `NUMERIC(13,0)`.

### H11 · Media · Prueba deshabilitada y cobertura insuficiente
- **Archivo y línea:** `ConsultarAuditoriaHandlerTest.java:15` y `22-25`
- **Origen:** OpenCode #11; Copilot.
- **Evidencia:** la prueba de suma está deshabilitada y solo queda activa la de lista vacía.
- **Impacto:** el CI en verde no demuestra que la función sea correcta.
- **Corrección:** reactivarla y probar API, persistencia, filtros, autorización y periodo.

### H12 · Media · Capas y CQRS
- **Archivo y línea:** `ConsultarAuditoriaHandler.java:4` y `23-27`
- **Origen:** OpenCode #10, confirmado en parte; Copilot.
- **Evidencia:** la capa de aplicación depende del repositorio JDBC y un handler de consulta escribe.
- **Impacto:** se incumple la arquitectura que pide el README (Clean Architecture y CQRS).
- **Corrección:** definir puertos en `domain.port` y separar el registro como comando.

### H13 · Media · Sin paginación
- **Archivo y línea:** `AuditoriaJdbcRepository.java:33-44`; `ConsultarAuditoriaHandler.java:35`
- **Origen:** Copilot.
- **Evidencia:** la búsqueda no tiene límite y el total se suma en memoria.
- **Impacto:** consumo de memoria y tiempo de respuesta crecientes.
- **Corrección:** paginar el listado y calcular el total con `SUM` en la base.

### H14 · Baja · Esquema sin restricciones
- **Archivo y línea:** `V2__auditoria_simulacion.sql:1-10`; `AuditoriaJdbcRepository.java:42` y `44`
- **Origen:** Copilot; OpenCode mencionó los nulos (#9) y el índice (#5).
- **Evidencia:** no hay `NOT NULL` ni índices de consulta.
- **Impacto:** una fecha nula provoca un NPE y un monto nulo se lee como 0.
- **Corrección:** añadir `NOT NULL` y un índice por motivo y fecha.

### H15 · Baja · `DEBUG` en ambiente compartido
- **Archivo y línea:** `application-dev.yml:9`
- **Origen:** Copilot.
- **Evidencia:** el perfil activa `DEBUG` para `co.com.proteccion`.
- **Impacto:** riesgo futuro de registrar datos sensibles; el PR no añade mensajes `DEBUG`.
- **Corrección:** usar `INFO` por defecto.

## 4. Hallazgos de OpenCode descartados o ajustados

| OpenCode | Resultado del contraste | Motivo |
|---|---|---|
| #1 Flyway duplicado | **Descartado** | La base solo tiene V1 (sección 5) |
| #2 Credencial | Confirmado; Alta → Crítica | Repositorio público y CI que no la detecta |
| #3 Inyección SQL | Confirmado; Alta → Crítica | Se añade la vía `GET` |
| #4 Sin eventos de simulación | Confirmado con premisa descartada | No hay un flujo de simulación existente en la base |
| #5 Total no diario | Confirmado; Media → Alta | Es una cifra financiera incorrecta |
| #6 `double` | Confirmado; Alta → Media | Los montos del legado son pesos enteros. La guía citada no está en la base |
| #7, #8, #9, #11 | Confirmados | Severidad sin cambios |
| #10 Capas y CQRS | Confirmado en parte | No se sostienen el reparo a las anotaciones Spring en la capa de aplicación ni los "handlers existentes" |
| Riesgo: autorización | Ausencia confirmada; exposición pendiente | No se conoce la infraestructura delante del servicio |
| Riesgo: zona horaria | Código confirmado; impacto pendiente | Depende del despliegue |

**Causa común (inferencia de Copilot):** OpenCode parece haber usado la rama `entrega/keiver31` como referencia. `AGENTS.md`, `spec/spec.md`, el flujo de simulación y sus puertos existen allí, no en `origin/main`.

**Riesgo pendiente, zona horaria (severidad Baja):** se usa `LocalDateTime.now()` (`ConsultarAuditoriaHandler.java:26`) con una columna `TIMESTAMP` sin zona (`V2__auditoria_simulacion.sql:9`), que se lee en `AuditoriaJdbcRepository.java:44`. Con instancias en zonas distintas, las fechas serían ambiguas. Corrección: fijar UTC o usar un tipo con zona.

## 5. Validación humana del falso positivo de Flyway

**Hallazgo original (OpenCode #1, Alta):** existiría una migración V2 duplicada que impediría el arranque.

**Verificación personal del revisor humano:**
- `origin/main` solo contiene `V1__esquema_inicial.sql`.
- La rama de entrega contiene `V2__crear_simulaciones.sql`.

**Decisión del revisor humano:** descartar la duplicidad como defecto confirmado del PR original.

**Corroboración de Copilot:** los árboles de git confirman ambos puntos, y el PR contiene una sola V2, `V2__auditoria_simulacion.sql`.

**Nota de integración:** si ambas ramas se fusionan, la segunda deberá renumerar su migración. No es un defecto de este PR.

## 6. Limitaciones de la revisión estática

- Ni OpenCode ni Copilot ejecutaron pruebas. Copilot preparó una prueba temporal que no llegó a correr y luego se borró.
- El resultado de compilación y pruebas procede de los checks de GitHub.
- Los comportamientos en ejecución de H2, H5, H8 y H14 se deducen del código.
- No se sabe si PostgreSQL aceptaría sentencias apiladas en este contexto.
- No se comprobó si la credencial sigue activa; no se intentó ninguna conexión.
- No se conoce si hay un gateway ni la zona horaria del despliegue.
- La afirmación del PR "probado localmente contra la base de dev" no se puede verificar.
- **Independencia:** al inspeccionar el historial con `git log --all`, Copilot vio asuntos de commits de otros participantes. Mencionaban "pedir cambios" y que gitleaks no detectaba la contraseña. No abrió su contenido ni las revisiones del PR.

## 7. Justificación de la decisión REQUEST CHANGES

El PR no debe fusionarse en su estado actual:

1. **Seguridad:** hay una credencial expuesta (H1), inyección SQL (H2) e identidad falsificable sin autorización en el servicio (H3).
2. **Función:** la auditoría no identifica al afiliado (H4) y el total no tiene fuente ni filtros válidos (H5).
3. **Privacidad:** los datos personales quedan expuestos en logs y respuestas (H6).
4. **Calidad:** el CI está en verde con la prueba principal deshabilitada (H11).

H1 a H6 bloquean la fusión. También se deben corregir H10 y H11 antes de fusionar. El resto puede acordarse como seguimiento. La urgencia del cierre de mes no compensa estos riesgos.

OpenCode y Copilot coinciden en REQUEST CHANGES. La decisión no depende de los puntos pendientes.

## 8. Comentarios definitivos propuestos para GitHub

**Estado: no publicados.** Rotar la contraseña antes de publicarlos.

**C1 · `application-dev.yml:6`**
> **[Crítica]** Hay una contraseña literal en un repositorio público y el check de secretos no la detecta. Rótala ya, usa una variable de entorno o un gestor de secretos, límpiala del historial y añade una regla de gitleaks.

**C2 · `AuditoriaJdbcRepository.java:33-35`**
> **[Crítica]** `motivo` y `orden` se concatenan en el SQL, y `motivo` entra por el POST y por `GET /total/{motivo}`. Parametriza `motivo` y limita `orden` a una lista cerrada.

**C3 · `AuditoriaController.java:23-29`**
> **[Crítica]** El actor llega en el cuerpo y el servicio no controla el acceso. Toma el usuario de la identidad autenticada y autoriza por rol. Si hay un gateway, documenta cómo se impide el acceso directo.

**C4 · `ConsultarAuditoriaHandler.java:25-26`**
> **[Alta]** `usuario` se guarda como `numeroDocumento` y el documento del afiliado se descarta. Guarda actor y afiliado en campos separados.

**C5 · `ConsultarAuditoriaHandler.java:35`**
> **[Alta]** El total no filtra por fecha, evento ni resultado, y el PR solo inserta montos 0. Define de dónde salen los montos aprobados y filtra por día, zona horaria y `A00`/`A01`.

**C6 · `AuditoriaController.java:28`**
> **[Alta]** El log incluye el documento del afiliado y la API devuelve documentos sin enmascarar. Registra solo metadatos y usa un DTO enmascarado.

**C7 · `AuditoriaSimulacion.java:14`**
> **[Media]** Los montos usan `double` en modelo, suma, lectura y columna. Usa `BigDecimal` y `NUMERIC(13,0)`.

**C8 · `ConsultarAuditoriaHandlerTest.java:15`**
> **[Media]** La prueba de suma está deshabilitada y solo queda la de lista vacía. Reactívala y añade pruebas de API, persistencia, filtros, autorización y periodo.

**C9 · `AuditoriaController.java:27`**
> **[Media]** El request no se valida: admite nulos y motivos inexistentes, y un usuario de más de 20 caracteres haría fallar el `INSERT`. Añade `@Valid` y restricciones.

**C10 · `ConsultarAuditoriaHandler.java:4`**
> **[Media]** La capa de aplicación depende del repositorio JDBC y este handler de consulta también escribe. Introduce puertos y separa el registro como comando.

**C11 · `ConsultarAuditoriaHandler.java:24-25`**
> **[Media]** Las consultas se guardan con el mismo `motivo` y contaminan los resultados. Además, una búsqueda fallida no queda registrada. Separa estos eventos y audita también los fallos.

**C12 · `AuditoriaJdbcRepository.java:37`**
> **[Media]** La búsqueda no tiene límite y el total se suma en memoria. Pagina el listado y usa `SUM` en la base.

**C13 · `V2__auditoria_simulacion.sql:1`**
> **[Baja]** Faltan `NOT NULL` e índices; una fecha nula provocaría un NPE. Añádelos y confirma en qué zona horaria se guardan las fechas.

**C14 · `application-dev.yml:9`**
> **[Baja]** Usa `INFO` por defecto en el ambiente compartido y activa `DEBUG` solo para diagnosticar.

### Texto general de la revisión
> **Request changes.** Antes de fusionar hay que resolver la credencial expuesta, la inyección SQL, la identidad y autorización, los datos de auditoría erróneos, el total sin fuente ni filtros y la exposición de datos personales. También hay que corregir el uso de `double` y la prueba deshabilitada. Revisión basada en análisis estático del diff y en el estado del CI.