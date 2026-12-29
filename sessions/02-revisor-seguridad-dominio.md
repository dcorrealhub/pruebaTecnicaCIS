# Subagente revisor-seguridad: dominio

> Transcripción saneada, generada desde el registro local de Claude Code. Conserva completos los mensajes del usuario y las respuestas de Claude.
> Se omiten el razonamiento interno y la salida de las herramientas, y los comandos largos se recortan: el código resultante está en los commits.
> Se reemplazaron correos, rutas personales, identificadores internos y nombres de otros candidatos.

## Encargo · 2026-12-29 16:38 UTC

Revisa el cambio pendiente en C:/dev/PruebaTI (git diff HEAD y archivos nuevos sin versionar, con `git status -s -uall`): dominio, calendario del legado, pruebas, pom.xml, CLAUDE.md, AI_LOG.md y .github/workflows/ci.yml. La capa de aplicación, la API, la persistencia y los perfiles aún no se construyen: no los reportes como faltantes. No ejecutes Maven: otro revisor lo está usando en la misma carpeta. No uses ramas de otros candidatos.

**Herramienta: Bash** — Show status, history and pending diff

```bash
git status -s -uall && git log --oneline | head -20 && git diff HEAD --stat && cat CLAUDE.md && git diff HEAD
```

**Herramienta: Grep**: `C:/dev/PruebaTI/spec/spec.md`

**Herramienta: Bash** — Print new main source files

```bash
cd /c/dev/PruebaTI/service/src && for f in $(git ls-files -o --exclude-standard main); do echo "=== $f"; cat -n "$f"; done
```

**Herramienta: Bash** — Print new test files

```bash
cd /c/dev/PruebaTI/service/src && for f in $(git ls-files -o --exclude-standard test); do echo "=== $f"; cat -n "$f"; done
```

**Herramienta: Bash** — Show CI, pom, configuration and log

```bash
cat -n .github/workflows/ci.yml service/pom.xml; cat .gitignore; git ls-files; find service/src -name 'application*' -exec cat {} +; cat AI_LOG.md; find . -name '.gitleaks*' -not -path './service/target/*'; git branch --show-current
```

**Herramienta: Read**: `C:/dev/PruebaTI/spec/spec.md`

### Claude

Compruebo un posible desbordamiento en `validarImporte` y reviso el esquema.

**Herramienta: Bash** — Read schema and legacy layout, compare holidays, look for secrets by location

```bash
cat -n service/src/main/resources/db/migration/V1__esquema_inicial.sql; cat -n legacy/RETCESPF.dds; grep -n "CTDATA" -A3 legacy/RETCES01.rpgle | head -30; diff <(sed -n '/^\*\*CTDATA FES/,$p' legacy/RETCES01.rpgle | tail -n +2 | tr -d '\r' | sed '/^\s*$/d;s/ *$//') <(tr -d '\r' < service/src/main/re
```

**Herramienta: Bash** — Compile the domain into the scratchpad and test extreme amounts and dates

```bash
S="[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad"; O="$S/revseg-classes"; mkdir -p "$O"
cd /c/dev/PruebaTI/service/src/main/java && javac -encoding UTF-8 -d "$O" $(find co/com/proteccion/cis/retiros/domain -name '*.java') && cat > "$S/ProbarLimites.java" <<'E'
import co.com.proteccion.cis.retiros.domain.model.*;
import co.com.proteccion.cis.retiros.domain.service.*;
import java.math.BigDecimal; import java.time.LocalDate;
public class ProbarLimites {
  static void p(String n, String rad, String mot, String s, String e, String mat, String mon){
    long t=System.nanoTime();
    try { var r=SimuladorRetiro.conReglasDelLegado(f->false).simular(new SolicitudRetiro(LocalDate.parse(rad),mot,LocalDate.parse("2020-01-01"),new BigDecimal(s),new BigDecimal(e),new BigDecimal(mat),new BigDecimal(mon)));
      System.out.println(n+" -> "+r); }
    catch(Throwable x){ System.out.println(n+" -> "+x.getClass().getName()+": "+x.getMessage()); }
    System.out.println("   ms="+(System.nanoTime()-t)/1000000);
[... 14 líneas más]
```

**Herramienta: Bash** — Read commit hook and look for the dependency justification

```bash
cat -n .claude/hooks/guardia-commit.sh | head -150; grep -n -i "archunit" -r AI_LOG.md spec .claude CLAUDE.md; git log origin/main --oneline 2>/dev/null | head -3
```

### Informe final

VEREDICTO: APROBADO

No hay motivos de rechazo. Queda un defecto confirmado de severidad Media (H1), que conviene corregir antes de construir la API.

## Hallazgos confirmados

| Severidad | Archivo:línea | Categoría | Problema y cómo se aprovecha o qué rompe | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Media (H1) | `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/domain/model/SolicitudRetiro.java:60` | Validación de entrada | `normalizado.precision() - normalizado.scale()` se calcula en `int` y se desborda con exponentes extremos, así que el límite de 13 dígitos se salta. Lo ejecuté con `1E+2147483647`. Como `montoSolicitado` da A01 por 900000. Como `valorMatricula` da A00. Como `saldoDisponible` o `valorEmbargos` lanza `ArithmeticException` en la línea 38, en vez de `DatoInvalidoException`. El control con `1E+20` sí se rechaza. Hoy no hay API que lo exponga. Cuando exista, un número de pocos caracteres podría causar un 500 en lugar del 400 de la sección 8 de la especificación, o llegar a la persistencia. | Restar en `long`: `(long) normalizado.precision() - normalizado.scale() > ENTEROS`. Agregar `1E+2147483647` a `datosInvalidos()` para los cuatro importes. |
| Media (H2) | `C:/dev/PruebaTI/service/src/test/java/co/com/proteccion/cis/retiros/ArquitecturaTest.java:17-51` y `C:/dev/PruebaTI/CLAUDE.md:46` | Arquitectura / pruebas | `CLAUDE.md` afirma que la prueba "comprueba estas dependencias", pero faltan filas de la tabla. No falla si `domain.port` importa `domain.service`, ni si `infrastructure.persistence` o `infrastructure.calendario` importan `application` o `infrastructure.web`. El código actual cumple la tabla; el hueco afecta a las capas que vienen. | Agregar reglas para `domain.port`, `infrastructure.persistence` e `infrastructure.calendario`, o limitar la frase de `CLAUDE.md` a lo que sí se comprueba. |
| Baja (H3) | `C:/dev/PruebaTI/service/pom.xml:65-70` | Dependencias (A06) | Se agrega `archunit-junit5` 1.3.0 y `AI_LOG.md` no la justifica, como exige `CLAUDE.md`. Riesgo bajo: versión fija y alcance `test`. | Agregar una fila R3 en `AI_LOG.md` con el motivo. |
| Baja (H4) | `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/domain/service/CalculadoraFechaValoracion.java:27-31` | Validación / caso borde | La entrada admite hasta el año 9999, pero el resultado puede salir de ese rango. Lo ejecuté: radicación `9999-12-31` da valoración `+10000-01-03`, que no cabe en una fecha ISO del legado. | Rechazarla como dato inválido, o documentar el límite en la especificación. |

## Sospechas y observaciones

| Severidad | Archivo:línea | Categoría | Problema | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Baja | `SolicitudRetiro.java:10` y `ResultadoSimulacion.java:8` | Logs (A09) | El `toString()` generado por los `record` incluye saldo, embargos y montos. Hoy nada los registra, pero un `log.info("{}", solicitud)` futuro los filtraría. | Redefinir `toString()` sin importes, o tenerlo en cuenta al revisar la capa de aplicación. |
| Baja | `SolicitudRetiro.java:28` | Validación | `motivo` no tiene límite de longitud, aunque el legado usa 2A y el Javadoc habla de "los límites de los campos". Un motivo largo da R01, como pide la especificación, pero podría fallar al guardarse si la columna es de 2 caracteres. | Decidirlo al diseñar `V2__` y el DTO: columna más ancha o un `400` documentado. |
| Baja | `C:/dev/PruebaTI/.github/workflows/ci.yml:18-23` | CI | `--log-opts=HEAD` reduce el alcance a los commits alcanzables desde la rama construida, y eso es coherente con la decisión registrada. El comentario "tienen su propia ejecución" solo vale para ramas que incluyan este workflow y se hayan subido con él. | Matizar el comentario. |
| Baja, previo al cambio | `ci.yml:22` | Cadena de suministro (A06) | `gitleaks:latest` no fija versión: el resultado puede cambiar sin un commit, y la imagen recibe el repositorio montado. | Fijar versión o digest. |

## Revisado sin hallazgos

- **Arquitectura:** los `import` de `domain` usan solo el JDK y el propio dominio. `infrastructure.calendario` depende solo de `domain.port`. No hay reglas de negocio fuera del dominio.
- **Perfiles:** el cálculo no depende de ningún perfil ni usuario.
- **Inyección:** el cambio no contiene SQL. El recurso de festivos usa una ruta constante.
- **Secretos:** no encontré ninguno en el diff ni en los archivos nuevos. La configuración existente toma las credenciales de variables de entorno.
- **Actuator:** solo expone `health` e `info`.
- **Mensajes de error:** `DatoInvalidoException` indica campo y motivo, nunca el valor recibido.
- **Festivos:** `festivos-legado.txt` es idéntico a la tabla CTDATA del programa (comparado con `diff`).
- **CI:** los permisos siguen en `contents: read`.

## No pude verificar

- **Pruebas:** no ejecuté Maven, por instrucción. No confirmo que la suite pase, incluidos `ArquitecturaTest` y los 200 casos.
- **CI y gitleaks:** no ejecuté gitleaks ni el workflow. No confirmo las 124 alertas ni la comprobación del secreto borrado que cita `AI_LOG.md`.
- **Vulnerabilidades:** no consulté bases de CVE para ArchUnit ni para Spring Boot 3.3.5, que ya estaba en el proyecto.
- **H1 por HTTP:** lo comprobé en el dominio, no a través de Jackson, porque la API aún no existe.

Para H1 y H4 compilé el dominio con `javac` fuera del repositorio. Quedaron archivos temporales en `[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad` (`ProbarLimites.java` y `revseg-classes/`). No modifiqué nada del proyecto.
