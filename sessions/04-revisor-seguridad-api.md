# Subagente revisor-seguridad: API y perfiles

> Transcripción saneada, generada desde el registro local de Claude Code. Conserva completos los mensajes del usuario y las respuestas de Claude.
> Se omiten el razonamiento interno y la salida de las herramientas, y los comandos largos se recortan: el código resultante está en los commits.
> Se reemplazaron correos, rutas personales, identificadores internos y nombres de otros candidatos.

## Encargo · 2026-12-29 16:58 UTC

Revisa el cambio pendiente en C:/dev/PruebaTI (git diff HEAD y archivos nuevos sin versionar, con `git status -s -uall`): casos de uso CQRS, persistencia JDBC con la migración V2, API REST de simulaciones, perfiles de acceso con Spring Security, configuración, pruebas y documentación. Contrasta los endpoints con la tabla de permisos y las reglas SEG-01 a SEG-07 de la sección 11 de spec/spec.md. HTTP Basic con usuarios de demostración es una decisión aprobada para esta entrega. No ejecutes Maven: otro revisor lo está usando en la misma carpeta; la suite acaba de pasar con 145 pruebas. No leas .env ni uses ramas de otros candidatos.

**Herramienta: Bash**

```bash
git status -s -uall && git log --oneline | head -20 && git diff HEAD --stat && cat CLAUDE.md && grep -n '^## ' spec/spec.md
```

**Herramienta: Bash**

```bash
git diff HEAD
```

**Herramienta: Bash**

```bash
sed -n 254,330p spec/spec.md; cd service/src/main; for f in $(git ls-files -o --exclude-standard .); do echo "=== $f"; cat -n $f; done
```

**Herramienta: Bash**

```bash
cd /c/dev/PruebaTI/service/src; for f in $(git ls-files -o --exclude-standard test); do echo "=== $f"; cat -n $f; done; cat -n main/resources/application.yml; cat main/resources/db/migration/V1*; cat $(find . -name ArquitecturaTest.java); cat ../../docker-compose.yml ../../.gitignore; ls -a ../.. ;
```

**Herramienta: Read**: `[usuario]\.claude\projects\C--dev-PruebaTI\fe3adeba-3ca6-4fe2-b91e-d956292fdb2c\tool-results\b4bacd2a9.txt`

**Herramienta: Read**: `[usuario]\.claude\projects\C--dev-PruebaTI\fe3adeba-3ca6-4fe2-b91e-d956292fdb2c\tool-results\bjvql2542.txt`

### Claude

Faltan las clases que el cambio reutiliza y comprobar un par de comportamientos de Jackson fuera de la carpeta del proyecto.

**Herramienta: Bash**

```bash
cd /c/dev/PruebaTI/service && B=src/main/java/co/com/proteccion/cis/retiros; cat $B/domain/model/{CodigoResultado,ResultadoSimulacion,DatoInvalidoException,SolicitudRetiro}.java; sed -n 1,35p pom.xml; cat src/test/resources/application-test.yml; echo ---; grep -rnE "SEG-06|UsuarioAutenticado|roles\(
```

**Herramienta: Bash**

```bash
S='[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad'; mkdir -p "$S/jk"; cat > "$S/jk/J.java" <<'E'
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
public class J {
  record R(LocalDate f, java.math.BigDecimal m, String s) {}
  public static void main(String[] a) {
    ObjectMapper j = JsonMapper.builder().addModule(new JavaTimeModule()).disable(MapperFeature.ALLOW_COERCION_OF_SCALARS).disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    System.out.println(com.fasterxml.jackson.databind.cfg.PackageVersion.VERSION);
    for (String s : new String[]{"{\"f\":20000}","{\"f\":[2026,3,10]}","{\"f\":\"2026-03-10T23:59:59Z\"}","{\"f\":\"2026-03-10T10:00:00\"}","{\"f\":\"\"}","{\"f\":\" 2026-03-10 \"}","{\"f\":\"2026-02-30\"}","{\"m\":\"\"}","{\"m\":\"5\"}","{\"m\":true}","{\"s\":5}"}) {
      try { System.out.println(s+" -> "+j.readValue(s,R.class)); } catch(Exception e){ System.out.println(s+" -> ERROR "+e.getClass().getSimpleName()); }
[... 7 líneas más]
```

*La herramienta terminó con error o fue bloqueada.*

### Claude

Jackson acepta fechas que la especificación llama mal formadas. Levanto una copia aislada (H2 en memoria, claves aleatorias, sin Maven) para confirmar esto y otros casos por HTTP.

**Herramienta: Bash**

```bash
S='[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad'; P=C:/dev/PruebaTI/service
mkdir -p "$S/app/run"; cp -r $P/target/classes "$S/app/"; cd "$S/app/run"
X=$(ls $P/target/surefire-reports/TEST-*ApiTest.xml | head -1); echo "$X"
CP=$(grep -oE 'name="(surefire.test.class.path|java.class.path)" value="[^"]*"' "$X" | awk '{print length, $0}' | sort -rn | head -1 | sed -E 's/.*value="([^"]*)"/\1/' | tr ';' '\n' | grep '\.jar' | paste -sd';')
echo "$CP" | tr ';' '\n' | grep -oE '(tomcat-embed-core|spring-security-crypto|spring-web|spring-boot|postgresql|jackson-databind|h2)-[0-9][^\\/]*jar'
main=$(cd ../classes && find . -maxdepth 7 -name '*Application.class' | sed 's#^\./##;s#/#.#g;s#\.class$##'); echo $main
export K=$(uuidgen 2>/dev/null || date +%s%N) 
export DEMO_AFILIADO_PASSWORD=$K DEMO_AFILIADO2_PASSWORD=$K DEMO_ASESOR_PASSWORD=$K DEMO_AUDITOR_PASSWORD=$K DB_URL='jdbc:h2:mem:rev;MODE=PostgreSQL;DB_CLOSE_DELAY=-1' DB_USER=sa DB_PASSWORD=
printf -- '-cp\n"%s"\n' "$(echo "$S/app/classes;$CP" | sed 's#\\#/#g')" > args
java @args $main --server.port=18099 --server.address=127.0.0.1 > out.log 2>&1 &
PID=$!
for i in $(seq 40); do curl -s -o /dev/null http://127.0.0.1:18099/actuator/health && break; sleep 1; done
[... 21 líneas más]
```

**Herramienta: Bash**

```bash
git log HEAD --oneline -- .env; git check-ignore .env; grep -rn "7654321\|creada_en" service/src/main | head; git diff HEAD --name-only -- legacy golden docs; git status -s legacy golden docs
```

### Informe final

VEREDICTO: APROBADO

No hay hallazgos bloqueantes ni altos. Hay tres medios; los dos primeros conviene corregirlos antes del commit y el tercero es una decisión de alcance. Además de leer el código, ejecuté una copia de `target/classes` fuera del proyecto (H2 en memoria, claves aleatorias, puerto local, sin Maven) y la detuve al terminar. Las filas marcadas "ejecutado" las observé por HTTP en esa copia.

## Hallazgos confirmados

Rutas Java relativas a `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/`, salvo que se indique otra.

| Severidad | Archivo:línea | Categoría | Problema y cómo se aprovecha o qué rompe | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Media | `infrastructure/seguridad/UsuarioAutenticado.java:22-31` | A01, pruebas | SEG-06 no tiene ninguna prueba. No se cubre un usuario sin perfil, con perfil desconocido o con dos perfiles. El código es correcto, pero si alguien quita `perfiles.size() != 1`, la suite no lo detecta. No lo trato como motivo de rechazo porque todas las filas de la tabla de permisos sí tienen su caso denegado. | Prueba unitaria de `desde` con 0 roles, un rol desconocido y 2 roles. Prueba por API de que un usuario sin rol conocido recibe 403 en `POST` y `GET` (con `user("x").roles("OTRO")`). |
| Media | `infrastructure/web/SimulacionesController.java:38` | Manejo de errores, integridad | `POST` con `Accept: text/plain` o `application/xml` responde 406 (ejecutado). El método no declara `produces`, así que el rechazo ocurre al escribir la respuesta, después de `registro.guardar` (deducido del orden del código; no conté las filas). El cliente recibe un error y no conoce el `id`, y cada reintento agrega otro registro. | Agregar `produces = MediaType.APPLICATION_JSON_VALUE` al `@RequestMapping`, para rechazar antes de ejecutar. Probar que un 406 no guarda nada. |
| Media | `service/pom.xml:11` | A06 | Spring Boot 3.3.5 ya estaba en el proyecto, pero ahora también define la capa de autenticación: resuelve Spring Security 6.3.4 y Tomcat 10.1.31. Es una línea sin soporte público y con avisos posteriores. Según recuerdo, CVE-2025-22228 (BCrypt ignora lo que pasa de 72 caracteres) y CVE-2025-24813 (Tomcat, requiere configuración no predeterminada). No vi que ninguno sea explotable con esta configuración. | Subir a una versión con soporte, o como mínimo al último parche 3.3.x, y registrarlo en `AI_LOG.md`. Confirmar los avisos con un analizador de dependencias. |
| Baja | `infrastructure/web/SimulacionRequest.java:12,14` | Validación de entrada | Se aceptan con 201 `[2026,3,10]` y `"2026-03-10T23:59:59Z"` como fecha (ejecutado). La sección 8 pide 400 para fechas mal formadas, y el propio mensaje de error exige `AAAA-MM-DD`. La hora se descarta sin aviso. | Deserializador estricto de `LocalDate` que solo acepte texto `AAAA-MM-DD`, con ambos casos en `jsonIlegible`. |
| Baja | `application/query/SimulacionConsultada.java:14`, `infrastructure/web/SimulacionResponse.java:19`, `spec/spec.md` sección 11 | A01, especificación | El `GET` entrega `motivo` a los tres perfiles, incluido `AUDITOR`. La sección 8 lo documenta, pero esa frase se agregó en este mismo cambio y la tabla de permisos no menciona el campo. | Agregar `motivo` a la tabla de la sección 11 si negocio lo aprueba, u omitirlo para `AUDITOR`. |
| Baja | `infrastructure/web/SimulacionResponse.java:25` | A09 | `ImportesResponse` conserva el `toString` del record, que incluye todos los importes. Hoy nada lo registra, pero contradice la decisión escrita en `AI_LOG.md`. | Redefinir `toString` como en `SimulacionConsultada.Importes`. |
| Baja | `infrastructure/web/SimulacionesController.java:41,48` | A01, SEG-07 | `aSolicitud()` e `identificador(id)` se evalúan antes que `UsuarioAutenticado.desde`. Un usuario con dos perfiles recibiría 400 o 404 en vez de 403. No es alcanzable con los usuarios actuales. | Obtener primero el usuario, en una línea aparte. |
| Baja | `infrastructure/seguridad/SeguridadConfig.java:38` | A01 | El `GET` usa `roles(perfil -> true)`. Un perfil nuevo en el enum tendría acceso de consulta sin declararlo, contra "denegar por defecto". | Agregar `puedeConsultar` a `Perfil` y usarlo aquí y en `ConsultarSimulacionHandler`. |
| Baja | `infrastructure/seguridad/UsuariosProperties.java:24` | A07 | Solo se exige que la contraseña no esté vacía, y no hay límite de intentos fallidos. Una clave de un carácter arranca el servicio. | Longitud mínima (por ejemplo, 12) y máxima de 72 bytes. El límite de intentos corresponde al proveedor de identidad: basta con documentarlo. |
| Baja | `CLAUDE.md` tabla de arquitectura; `service/src/test/java/co/com/proteccion/cis/retiros/ArquitecturaTest.java` | Arquitectura | `application.command` y `application.query` importan `application.seguridad`, pero sus filas solo permiten `domain`. Además, ninguna regla impide que una consulta use `RegistroSimulaciones`, ni limita `application.seguridad` al JDK o `infrastructure.seguridad` a `application`. Hoy el código cumple todo eso. | Actualizar las dos filas y agregar las reglas de ArchUnit. |

## Comprobado sin hallazgos

- **Inyección:** las dos sentencias SQL son constantes con parámetros enlazados, y hay una prueba con comillas y `DROP`.
- **Secretos:** ninguno en el diff ni en los archivos nuevos. `.env` está ignorado y no aparece en el historial de la rama. Las variables de demostración de `.env.example` están vacías.
- **Endpoints:** solo se publican `POST`, `GET /{id}` y `/actuator/health`; el resto se deniega.
- **SEG-01:** 401 y 403 correctos. `/actuator/health` no muestra detalles y `/actuator/health/db` exige credenciales (ejecutado).
- **SEG-02:** el usuario sale de la autenticación. Entrar como `AFILIADO` en mayúsculas conserva la propiedad de `afiliado` (ejecutado).
- **SEG-03:** la simulación ajena responde el mismo 404 con R99.
- **SEG-04:** el auditor no recibe ningún importe (ejecutado).
- **SEG-05:** `UUID.randomUUID`.
- **Errores y logs:** sin trazas, SQL ni clases en las respuestas. El saldo enviado no apareció en el log de la ejecución.
- **CSRF:** desactivarlo es razonable, porque no hay sesión y un cuerpo que no es JSON recibe 415.
- **Arquitectura:** `domain` y `application` no importan Spring, JDBC, Jakarta ni `infrastructure`. Comandos y consultas no se mezclan, y el cálculo no depende del perfil.
- **Migración V2:** es nueva, con clave primaria y restricciones coherentes con el dominio. No falta ningún índice para las consultas actuales.
- **Archivos protegidos:** `legacy/`, `golden/` y `docs/` no tienen cambios.

## No pude verificar

- No ejecuté la suite: tomo como dato las 145 pruebas que indicas. La copia que ejecuté usa las clases que había en `target/classes`, y no comprobé que coincidan con el último código fuente.
- El comportamiento contra PostgreSQL 16. Solo usé H2, y la verificación manual que cita `C:/dev/PruebaTI/reports/paridad.md` no deja evidencia en el cambio.
- Los CVE citados: no consulté una base de avisos ni ejecuté un analizador de dependencias.
- El contenido de `.env`, que no leí, y la validación de los perfiles con negocio, que la especificación declara pendiente.
