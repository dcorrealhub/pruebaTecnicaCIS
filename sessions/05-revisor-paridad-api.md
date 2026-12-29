# Subagente revisor-paridad: API y persistencia

> Transcripción saneada, generada desde el registro local de Claude Code. Conserva completos los mensajes del usuario y las respuestas de Claude.
> Se omiten el razonamiento interno y la salida de las herramientas, y los comandos largos se recortan: el código resultante está en los commits.
> Se reemplazaron correos, rutas personales, identificadores internos y nombres de otros candidatos.

## Encargo · 2026-12-29 16:58 UTC

Revisa el cambio pendiente en C:/dev/PruebaTI (git diff HEAD y archivos nuevos sin versionar, con `git status -s -uall`). El dominio ya fue aprobado; céntrate en lo nuevo: los cambios en SolicitudRetiro (normalización de escala y límite del motivo), los casos de uso, la persistencia con la migración V2, la API y la prueba ParidadApiTest. Comprueba que ninguna de esas capas altere código, monto o fecha respecto al RPG, y que RN-01 (R99) corresponda a la especificación. Ejecuta Maven y el comparador una vez. No leas .env ni uses ramas de otros candidatos.

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && git status -s -uall; git log --oneline | head; git diff HEAD; ls -R legacy golden spec .claude/skills | head -60
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && cat spec/spec.md legacy/* .claude/skills/paridad-rpg/SKILL.md
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && cat .claude/skills/paridad-rpg/referencias/mejoras-RETCES01.md; cat docs/reglas-negocio.md
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && sed -n 20,175p spec/spec.md | cut -c1-900
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && cat -n legacy/RETCES01.rpgle; cat legacy/RETCESPF.dds
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI/service && cat $(git ls-files -o --exclude-standard src/main | grep -v 'infrastructure/seguridad\|package-info')
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI/service && cat src/main/java/co/com/proteccion/cis/retiros/domain/service/*.java; ls -R src | head -120; cat src/main/resources/db/migration/V1*
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI/service && cat src/test/java/co/com/proteccion/cis/retiros/api/*.java
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI/service && cat $(git ls-files -o --exclude-standard src/test | grep -v '/api/'); cat $(git ls-files -o --exclude-standard src/main | grep 'infrastructure/seguridad'); cat ../.claude/skills/paridad-rpg/SKILL.md
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI/service && mvn -B verify > [usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad/mvn.log 2>&1; echo exit $?; grep -E "Tests run|ERROR|BUILD|WARN" [usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad/mvn.log | cut -c1-250 | tail -50; ls target; git -C ..
```

**Herramienta: Bash**

```bash
cd C:/dev/PruebaTI && java .claude/skills/paridad-rpg/scripts/CompararParidad.java golden/casos.csv service/target/paridad/obtenido.csv caso_id; echo "exit $?"; ls -la --time-sort=yes service/target/paridad; grep -rnE 'MEJORA M[0-9]+|mejora-M[0-9]+' service/src; sed -n '/^## 9/,$p' spec/spec.md | ta
```

**Herramienta: Bash**

```bash
S=[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad; mkdir -p $S/libs $S/src && cd $S/libs && unzip -qo C:/dev/PruebaTI/service/target/retiros-parciales-0.1.0-SNAPSHOT.jar 'BOOT-INF/lib/*'
cat > $S/src/Sonda.java <<'E'
import com.fasterxml.jackson.databind.*;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
public class Sonda {
  public static void main(String[] a) throws Exception {
    ObjectMapper m = Jackson2ObjectMapperBuilder.json().featuresToDisable(MapperFeature.ALLOW_COERCION_OF_SCALARS).build();
    Class<?> k = Class.forName("co.com.proteccion.cis.retiros.infrastructure.web.SimulacionRequest");
    var f = k.getDeclaredMethod("aSolicitud"); f.setAccessible(true);
    String[][] t = {{"20261","\"VI\"","1000000"},{"[2026,10,30]","\"VI\"","1000000"},{"\"2026-10-25T23:59:59\"","\"VI\"","1000000"},{"\"2026-10-25T23:59:59Z\"","\"VI\"","1000000"},{"\"2026-10-25T23:59:59-05:00\"","\"VI\"","1000000"},{"\" 2026-10-25 \"","\"VI\"","1000000"},{"\"2026-10-25\"","5","1000
    for (var c : t) {
      String j = "{\"fechaRadicacion\":"+c[0]+",\"motivo\":"+c[1]+",\"fechaAfiliacion\":\"2020-01-01\",\"saldoDisponible\":"+c[2]+",\"valorEmbargos\":0,\"montoSolicitado\":500000}";
[... 8 líneas más]
```

*La herramienta terminó con error o fue bloqueada.*

**Herramienta: Bash**

```bash
S=[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad; cd $S/libs && jar xf C:/dev/PruebaTI/service/target/retiros-parciales-0.1.0-SNAPSHOT.jar BOOT-INF/lib && cd $S && java -cp "C:/dev/PruebaTI/service/target/classes;$S/libs/BOOT-INF/lib/*" src/Sonda.java; cd C:/dev/PruebaTI && git s
```

### Informe final

VEREDICTO: APROBADO

**Paridad observada: 200 de 200.** El comparador independiente terminó con código 0 y comparó código, monto y fecha. `mvn -B verify` pasó con 145 pruebas, sin fallos ni omitidas. `ParidadApiTest` también pasó: los 200 casos coinciden en la respuesta del POST y en el GET leído de la base H2.

No hay hallazgos bloqueantes ni altos. Con entradas bien formadas, ninguna capa nueva altera código, monto o fecha.

| Severidad | Archivo:línea | Regla y línea del RPG | Problema y ejemplo de entrada | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Media | `C:\dev\PruebaTI\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionRequest.java:13` y `:15` | RN-09 y RN-10 (165-175), RN-06 (130-131); campos `L` ISO del DDS | Jackson acepta fechas con hora y descarta la hora sin avisar. `"2026-10-25T23:59:59Z"` se acepta como `2026-10-25`, y también acepta `[2026,10,30]`. La spec, sección 8, exige `400` para fechas mal formadas, y el propio mensaje de error pide `AAAA-MM-DD`. Puede cambiar la valoración: `"2026-10-26T02:00:00Z"` es el día 25 en Colombia, pero se tomaría como día 26 y pasaría al siguiente día hábil. | Lectura estricta de `LocalDate` (por ejemplo `@JsonFormat(pattern = "uuuu-MM-dd", lenient = OptBoolean.FALSE)` o un deserializador propio). Comprobar que también rechace el arreglo. Agregar ambos casos a `jsonIlegible`. |
| Baja | `C:\dev\PruebaTI\service\src\test\java\co\com\proteccion\cis\retiros\infrastructure\persistence\SimulacionesJdbcTest.java:43` | RN-04 (118-121, 182) | Ninguna prueba guarda un R03: no está en los casos dorados, ni en esta lista, ni en `rechazoDeNegocio`. Si se quitara `'R03'` del `CHECK` de V2, todas las pruebas seguirían pasando y el servicio respondería `500`. Hoy el `CHECK` es correcto. | Agregar `vivienda().embargos("1000000")` a la lista. |
| Baja | `C:\dev\PruebaTI\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionRequest.java:14` | RN-03 (71-74) | Un motivo numérico (`"motivo": 5`) se convierte en el texto `"5"`. El resultado sería R01, así que no afecta a la paridad. | Opcional: rechazarlo con `400`. |

Las conversiones de fecha y motivo las comprobé con un programa temporal fuera del repositorio. Usa la clase real `SimulacionRequest` y las bibliotecas del jar, con un `ObjectMapper` construido con el mismo builder de Spring y la coerción desactivada. No las envié por HTTP al servicio en ejecución.

**Qué revisé de lo nuevo**
- **`SolicitudRetiro`, escala:** `setScale(decimales)` se aplica solo después de comprobar que no sobran decimales, así que no redondea ni pierde valor. Los límites equivalen a 15P 2 y 13P 0. Los negativos siguen pasando (M5).
- **`SolicitudRetiro`, motivo:** el límite de 10 no cambia ningún resultado representable en el legado, cuyo campo es 2A. Los motivos de 3 a 10 caracteres dan R01. `"VI "` no se recorta (B18).
- **Orden de reglas:** coincide con las líneas 65, 71, 118, 133 y 88-99 del RPG. El `400` previo está declarado en la spec.
- **Casos de uso:** `SimularRetiroHandler` no modifica el resultado y guarda también los rechazos, como `srFin` (línea 182). El perfil no interviene en el cálculo.
- **Migración V2:** los tipos equivalen al DDS. El `CHECK` admite A01 con monto 0 o negativo (M5, M6) y exige fecha nula y monto 0 en los rechazos. La fecha nula en lugar de `0001-01-01` está en la spec.
- **RN-01 (R99, líneas 53-58):** corresponde a la spec. El GET devuelve `404` con R99 si el id no existe o está mal formado, y no escribe nada, igual que el RPG. También responde R99 por una simulación ajena a un AFILIADO; no existe en el RPG, pero está documentado en SEG-03.
- **`ParidadApiTest`:** puede fallar. Compara código, monto y fecha, exige 200 casos y contrasta con el CSV sin repetir fórmulas. No comprueba el estado HTTP, pero `SimulacionesApiTest` sí.

**Mejoras del catálogo**
- La normalización de importes toca M5. La persistencia debe admitir los resultados de M5 y M6, y lo hace. M1 a M4 no cambian.
- M1 a M6 conservan su marca `MEJORA Mx` y su prueba `mejora-Mx`. Ninguna se corrigió.
- No encontré diferencias nuevas con las reglas de negocio sin registrar.
- No hay cambios en `golden/` ni `legacy/`, condiciones para casos concretos, `double` o `float`, ni pruebas desactivadas.

**No pude verificar**
- El comportamiento en PostgreSQL 16: las pruebas usan H2. `reports/paridad.md` afirma que se verificó manualmente, pero no vi evidencia ni lo repetí.
- El programa RPG en ejecución: no hay AS/400, así que la comparación es por lectura del código y casos dorados.
- La seguridad no se evaluó aquí; corresponde a `revisor-seguridad`.
