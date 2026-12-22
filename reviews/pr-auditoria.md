# Revisión — PR "Agrega auditoría de simulaciones" (`feature/auditoria-simulaciones`)

> Reto 4. Commit revisado: `f821967` ("Agrega auditoría de simulaciones", autor "Andrés Ruiz
> (dev externo)"). Diff real: 7 archivos nuevos, 194 líneas, sin eliminaciones.

## Nota sobre el estado del repositorio

El `origin/main` remoto tiene mezclados dos Pull Requests de **otro candidato** (Saul
Echeverri, PRs #2 y #3), con su propio `CLAUDE.md`, `spec/spec.md` y ADR. Comparar este PR
contra el `origin/main` actual produce un diff engañoso (parece que el PR borra 397 líneas de
`spec/spec.md` y el `CLAUDE.md` completo — en realidad no borra nada propio; solo está
ramificado desde el commit inicial `f0f36ee`, antes de que existiera cualquier trabajo mío o
de Saul). Esta revisión compara el PR contra su verdadera base (`f0f36ee`), que es la
comparación correcta de lo que el PR realmente aporta.

## Decisión: Solicitar cambios (Request changes)

No se puede aprobar: hay una inyección SQL explotable y una contraseña de base de datos
commiteada en texto plano. Ninguna de las dos es una observación de estilo — son hallazgos
bloqueantes de seguridad que no deberían llegar a `main` bajo ninguna circunstancia,
especialmente en un repositorio del sector financiero.

## Qué encontró el agente (`revisor-paridad`)

Ningún hallazgo en su área de enfoque, y lo justificó correctamente: rastreó que
`ConsultarAuditoriaHandler`, `AuditoriaJdbcRepository` y `AuditoriaController` no son
invocados desde `SimularRetiroParcialCommandHandler` ni desde ningún punto del flujo de
simulación existente, que `golden/casos.csv` y `ParidadRetiroParcialTest` no fueron tocados, y
que `AuditoriaSimulacion.totalAprobado` opera sobre un agregado de reporte ya persistido, no
sobre el cálculo de `RSMONAPR`/tope/fecha de valoración del legado. Concluyó "Aprobado (sin
objeciones de paridad funcional)" dentro de su mandato, y — sin salirse de su rol declarado —
señaló de pasada la inyección SQL y las credenciales en `application-dev.yml`, recomendando
explícitamente que un revisor de seguridad/arquitectura evaluara el PR antes de aprobarlo.

## Qué descarté del agente

Nada. Su alcance era estrictamente paridad funcional y su conclusión es correcta y bien
sustentada: el PR genuinamente no toca esa lógica. Su recomendación de escalar a revisión de
seguridad coincide con lo que yo mismo encontré de forma independiente — no hubo que
descartar ningún hallazgo suyo, solo ampliar la revisión a lo que estaba fuera de su mandato.

## Qué encontré yo

### 1. [CRÍTICO] Inyección SQL — `AuditoriaJdbcRepository.java:33` y `:35`

```java
String sql = "SELECT * FROM auditoria_simulacion WHERE motivo = '" + motivo + "'";
if (orden != null && !orden.isBlank()) {
    sql += " ORDER BY " + orden;
}
```

`motivo` y `orden` llegan directo desde el cuerpo del POST (`AuditoriaController`) sin ninguna
validación, y se concatenan crudos en el SQL. `orden` es el vector más grave: al ir en una
cláusula `ORDER BY` ni siquiera admite parametrización estándar con `?`, así que se presta a
subconsultas, `UNION SELECT` o funciones del motor para exfiltrar datos de cualquier tabla
accesible por el usuario de la conexión (incluida `simulaciones`, con datos financieros
reales de ser producción).

**Corrección propuesta:** usar `jdbc.query(sql, (rs, n) -> ..., motivo)` con `?` para el
`WHERE`, y para `orden` validar contra una lista blanca de columnas permitidas (p. ej.
`Set.of("fecha_evento", "monto_aprobado")`) antes de concatenarlo — nunca aceptar un nombre de
columna arbitrario del cliente.

### 2. [CRÍTICO] Credenciales commiteadas en texto plano — `application-dev.yml:4-6`

```yaml
url: jdbc:postgresql://db-dev-retiros.interno:5432/retiros
username: retiros_app
password: Retiros2026*Dev
```

Contradice directamente `CLAUDE.md` del propio repo ("Secretos: nunca en el repo;
configuración local vía `.env`") y ya debería estar commiteado — si `gitleaks` en CI no lo
atrapó, hay que revisar su configuración también. Además expone un hostname interno
(`db-dev-retiros.interno`), información de infraestructura que tampoco debería estar en el
repo.

**Corrección propuesta:** eliminar el archivo del historial (no solo del HEAD — rotar la
contraseña expuesta, ya que commitear y luego borrar no la invalida), y usar variables de
entorno como ya hace `application.yml` (`${DB_URL}`, `${DB_USER}`, `${DB_PASSWORD}`).

### 3. [ALTO] El handler de consulta (CQRS) también escribe — `ConsultarAuditoriaHandler.java:23-28`

```java
public List<AuditoriaSimulacion> consultar(String motivo, String orden, String usuario) {
    List<AuditoriaSimulacion> resultado = repositorio.buscarPorMotivo(motivo, orden);
    repositorio.registrar(new AuditoriaSimulacion(...));
    return resultado;
}
```

Vive en `application/query`, pero inserta una fila como efecto secundario. El propio
`CLAUDE.md` de este repo es explícito: *"Operaciones que consultan estado → Query + Handler
(sin efectos secundarios, optimizable)"* y *"No mezclar lógica de lectura y escritura en el
mismo componente o servicio."* No es una preferencia de estilo — es una regla de arquitectura
que este mismo PR debería seguir porque el proyecto ya la declaró.

**Corrección propuesta:** separar el registro de "quién consultó auditoría" en un comando
propio (`application/command/RegistrarConsultaAuditoriaCommand`), invocado desde el
controlador junto a la consulta, no dentro del query handler.

### 4. [ALTO] `double` para dinero, con el bug ya demostrado y silenciado — `AuditoriaSimulacion.java:14,20-26`; prueba deshabilitada

```java
double montoAprobado,
...
// Se usa double en lugar de BigDecimal porque es mucho más rápido...
public static double totalAprobado(List<AuditoriaSimulacion> registros) {
    double total = 0;
    for (AuditoriaSimulacion r : registros) {
        total += r.montoAprobado() * 1.0;
    }
    return total;
}
```

Y en `ConsultarAuditoriaHandlerTest.java:13-19`:

```java
@Disabled("Falla en el pipeline por diferencia de decimales, se revisa después")
void totalAprobadoSumaExacto() {
    ...
    assertEquals(0.3, AuditoriaSimulacion.totalAprobado(List.of(a, b))); // 0.1 + 0.2 != 0.3 en double
}
```

Esto no es una prueba floja: es evidencia de que el autor **encontró** el bug de precisión de
punto flotante con dinero (el clásico `0.1 + 0.2 != 0.3` de IEEE 754) y en vez de corregirlo,
deshabilitó la prueba que lo probaba. Eso es más grave que el bug en sí — sugiere que el
pipeline en verde del PR no refleja que el código funciona correctamente. El resto del
dominio del proyecto (`RetiroParcialSimulador`, `SolicitudRetiroParcial`) ya usa `BigDecimal`
y `long` para montos exactamente por esta razón; este PR introduce una inconsistencia
evitable con una convención que el propio repo ya estableció.

**Corrección propuesta:** `BigDecimal` o `long` (pesos enteros, como el resto del dominio) en
vez de `double`; reactivar la prueba una vez corregido. También cambiar la columna
`monto_aprobado DOUBLE PRECISION` de la migración `V2__auditoria_simulacion.sql:7` a
`NUMERIC`.

### 5. [MEDIO] PII en logs — `AuditoriaController.java:28`

```java
log.info("Consulta de auditoría recibida: {}", request);
```

`request` incluye `numeroDocumentoAfiliado` (identificador del afiliado). Los logs no deben
contener datos personales — esto aplica incluso en un repositorio de prueba técnica, porque es
el hábito el que importa.

**Corrección propuesta:** loguear campos específicos no sensibles (`motivo`, `usuario`), nunca
el objeto completo de la petición.

### 6. [MEDIO] Confusión semántica: el usuario que consulta se guarda como "número de documento" — `ConsultarAuditoriaHandler.java:25-26`

```java
repositorio.registrar(new AuditoriaSimulacion(
        "N/A", usuario, motivo, "CONSULTA", 0, "CONSULTA_AUDITORIA", LocalDateTime.now()));
```

El segundo parámetro posicional del record es `numeroDocumento` (pensado para el documento del
afiliado), pero aquí se le pasa `usuario` (quién hizo la consulta). Quien lea la tabla
`auditoria_simulacion` más adelante asumirá que esa columna siempre es el documento del
afiliado — para las filas de evento `CONSULTA_AUDITORIA` en realidad es otra cosa. Esto
corrompe el significado de la propia auditoría, que es justo lo que esta funcionalidad debería
garantizar que no pase.

**Corrección propuesta:** agregar un campo explícito `usuarioConsulta` al record, en vez de
reusar `numeroDocumento` con un significado distinto según el tipo de evento.

### 7. [BAJO] Parámetro muerto — `AuditoriaController.java:23-24,29`

`ConsultaAuditoriaRequest.numeroDocumentoAfiliado` se recibe pero nunca se pasa a
`handler.consultar(...)`. O la consulta debería poder filtrar por afiliado (y falta
implementarlo) o el campo sobra. Tal como está, es una señal de una funcionalidad a medias.

### 8. [BAJO] Consulta sin paginar — `AuditoriaJdbcRepository.java:32-44`

`buscarPorMotivo` devuelve todas las filas que coincidan, sin `LIMIT`. Para un "reporte
diario" que, según el propio comentario del código, "procesa miles de registros", esto va a
escalar mal. No bloquea el PR, pero vale la pena una nota.

### Observación (no bloqueante): sin autenticación en el endpoint de auditoría

`/api/v1/auditoria/**` no tiene ningún control de acceso. No lo cuento como hallazgo nuevo de
este PR porque todo el servicio carece hoy de una capa de seguridad (no hay
`spring-boot-starter-security` en `pom.xml`) — es una condición preexistente, no una
regresión. Vale la pena registrarlo para cuando se priorice.

## Comentarios listos para pegar en el PR (pendiente de acceso a GitHub)

> Formato: archivo · línea · comentario. Cuando tengas `gh auth login` listo, estos se pueden
> publicar con `gh pr review` o pegando cada uno en la UI sobre la línea correspondiente.

1. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:33`
   > **[Crítico] Inyección SQL.** `motivo` se concatena directo en el `WHERE`. Usa `?` con
   > `jdbc.query(sql, fila, motivo)` en vez de concatenar el string.

2. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/AuditoriaJdbcRepository.java:35`
   > **[Crítico] Inyección SQL (más grave que la anterior).** `orden` se concatena en un
   > `ORDER BY` sin ninguna validación — un cliente puede inyectar cualquier SQL aquí. Valida
   > contra una lista blanca de columnas permitidas antes de concatenar.

3. `service/src/main/resources/application-dev.yml:6`
   > **[Crítico] Contraseña en texto plano commiteada.** Rota esta credencial (ya quedó
   > expuesta en el historial de git, borrarla del HEAD no basta) y usa variables de entorno
   > como ya hace `application.yml`.

4. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:25`
   > **[Alto] CQRS.** Este es un *query handler* que también escribe (`registrar(...)`).
   > `CLAUDE.md` pide explícitamente no mezclar lectura y escritura en el mismo componente —
   > separa el registro en un comando aparte.

5. `service/src/main/java/co/com/proteccion/cis/retiros/domain/model/AuditoriaSimulacion.java:14`
   > **[Alto] `double` para dinero.** El resto del dominio (`SolicitudRetiroParcial`,
   > `ResultadoSimulacion`) usa `BigDecimal`/`long` justamente para evitar este problema.
   > Cambia a uno de los dos.

6. `service/src/test/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandlerTest.java:14`
   > **[Alto] No deshabilites un test que prueba un bug real.** Este `@Disabled` esconde que
   > `totalAprobado` tiene el clásico problema de precisión de `double` con dinero
   > (`0.1 + 0.2 != 0.3`). Corrige el tipo de dato y reactiva la prueba.

7. `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/AuditoriaController.java:28`
   > **[Medio] PII en logs.** `request` incluye `numeroDocumentoAfiliado`. Loguea campos
   > puntuales no sensibles, no el objeto completo.

8. `service/src/main/java/co/com/proteccion/cis/retiros/application/query/ConsultarAuditoriaHandler.java:26`
   > **[Medio] Confusión de campos.** Aquí `usuario` (quién consulta) se guarda en la posición
   > de `numeroDocumento` (documento del afiliado). Agrega un campo propio para no mezclar los
   > dos significados.

## Pendiente

- Publicar estos comentarios y la revisión (`Request changes`) en GitHub — bloqueado por
  permisos de acceso al repositorio (`gh auth login` pendiente de tu lado).
