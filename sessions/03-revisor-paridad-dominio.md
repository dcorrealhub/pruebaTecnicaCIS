# Subagente revisor-paridad: dominio

> Transcripción saneada, generada desde el registro local de Claude Code. Conserva completos los mensajes del usuario y las respuestas de Claude.
> Se omiten el razonamiento interno y la salida de las herramientas, y los comandos largos se recortan: el código resultante está en los commits.
> Se reemplazaron correos, rutas personales, identificadores internos y nombres de otros candidatos.

## Encargo · 2026-12-29 16:38 UTC

Revisa el cambio pendiente en C:/dev/PruebaTI (git diff HEAD y archivos nuevos sin versionar, con `git status -s -uall`): el dominio en service/src/main/java/.../domain, el calendario del legado y sus pruebas. Migra las reglas RN-02 a RN-11 de RETCES01. RN-01 (R99) y la API aún no se construyen: no las reportes como faltantes. Aplica tu procedimiento completo, incluida la ejecución de Maven y del comparador. No uses ramas de otros candidatos.

**Herramienta: Bash** — Show pending changes and legacy sources

```bash
git status -s -uall; git log --oneline | head; git diff HEAD --stat; git diff HEAD; find legacy golden spec .claude docs -type f | head -80; cat legacy/*
```

**Herramienta: Read**: `C:/dev/PruebaTI/spec/spec.md`

**Herramienta: Read**: `C:/dev/PruebaTI/.claude/skills/paridad-rpg/referencias/mejoras-RETCES01.md`

**Herramienta: Bash** — Print Java sources and tests

```bash
cd /c/dev/PruebaTI/service && for f in $(find src -name '*.java' | grep -v main/java.*package-info); do echo "=== $f"; cat -n $f; done; echo; wc src/main/resources/calendario/*
```

**Herramienta: Bash** — Read skill, comparator, rules and compare holiday table

```bash
cat .claude/skills/paridad-rpg/SKILL.md .claude/skills/paridad-rpg/scripts/CompararParidad.java docs/reglas-negocio.md; head -4 golden/casos.csv; cat -n legacy/RETCES01.rpgle | sed -n '60,230p' | grep -nE 'NETO|wNeto|REM|FES' ; diff <(sed -n '/CTDATA FES$/,$p' legacy/RETCES01.rpgle | grep -oE '^[0-9
```

**Herramienta: Bash** — Run Maven verification

```bash
cd /c/dev/PruebaTI/service && mvn -B verify 2>&1 | tail -70; git -C .. status -s -uall | grep -E 'golden|legacy'
```

**Herramienta: Read**: `[usuario]\.claude\projects\C--dev-PruebaTI\fe3adeba-3ca6-4fe2-b91e-d956292fdb2c\tool-results\bnrocsgv1.txt`

**Herramienta: Bash** — Run comparator and check improvement tags

```bash
ls -la service/target/paridad; java .claude/skills/paridad-rpg/scripts/CompararParidad.java golden/casos.csv service/target/paridad/obtenido.csv caso_id; echo "exit $?"; git status -s golden legacy; grep -rnE 'MEJORA M[0-9]+|mejora-M[0-9]+' service/src; grep -rnE '@Disabled|double |float ' service/s
```

### Claude

El build y la comparación pasan. Falta comprobar que las pruebas detectan errores, así que introduciré mutaciones en una copia fuera del proyecto y probaré algunos bordes.

**Herramienta: Bash** — Run mutations and edge cases in a scratch copy

```bash
S=[usuario]/AppData/Local/Temp/claude/s/111169390061/scratchpad/mut
rm -rf "$S"; mkdir -p "$S"; cd /c/dev/PruebaTI; cp -r service legacy golden "$S"/; ls -a . service; cat service/Dockerfile Dockerfile docker-compose.yml 2>/dev/null
cd "$S/service"; B=src/main/java/co/com/proteccion/cis/retiros/domain; D=$B/service
run(){ # name file sed
 cp "$2" "$S/bak"; sed -i "$3" "$2"
 if cmp -s "$2" "$S/bak"; then echo "## $1: SIN CAMBIO"; else echo "## $1"; mvn -o -q -B test -Dtest='!RetirosParcialesApplicationTests,!ArquitecturaTest' > "$S/log" 2>&1; echo "exit $?"; grep -E 'Tests run:.*Fail|COMPILATION' "$S/log" | tail -1; grep -oE '(ERROR|FAILURE).*Test\.[a-zA-Z]+' "$S/log" 
 cp "$S/bak" "$2"; }
run base $D/CalculadoraSaldo.java '1s/^/\/\/ x\n/'
run M1-sin-abs $D/CalculadoraSaldo.java 's/\.abs()//'
run M3-halfup $D/CalculadoraSaldo.java 's/RoundingMode.DOWN/RoundingMode.HALF_UP/'
run M4-menorigual $D/PoliticaVivienda.java 's/< MESES_MINIMOS/<= MESES_MINIMOS/'
run corte24 $D/CalculadoraFechaValoracion.java 's/DIA_CORTE = 25/DIA_CORTE = 24/'
[... 19 líneas más]
```

**Herramienta: Bash** — Recheck working tree state for new files

```bash
cd /c/dev/PruebaTI; git status -s -uall 2>/dev/null; git status -s golden legacy docs; ls -lat --time-style=full-iso reports reviews sessions | head -20; grep -n 'espacio\|recort' -i spec/spec.md CLAUDE.md
```

### Claude

Apareció `reports/paridad.md` mientras revisaba (no lo creé yo). Lo contrasto con lo que observé.

**Herramienta: Bash** — Verify the new parity report against golden data

```bash
cd /c/dev/PruebaTI; cat -n reports/paridad.md; python - <<'E' 2>/dev/null || echo nopython
import csv
r=list(csv.DictReader(open('golden/casos.csv',encoding='utf-8')))
from collections import Counter
print(Counter(x['esperado_codigo'] for x in r)); 
print('festivo tabla posible', [x['caso_id'] for x in r if x['fecha_radicacion']<'2025'])
E
grep -c . golden/casos.csv; cut -d, -f9 golden/casos.csv | sort | uniq -c; cut -d, -f2 golden/casos.csv | sort | sed -n '1,2p;$p'
```

### Informe final

VEREDICTO: APROBADO

**Paridad observada: 200 de 200** en código, monto y fecha. `CompararParidad.java` terminó con 0. `mvn -B verify` dio BUILD SUCCESS: 74 pruebas, 0 fallos, 0 omitidas. No hay cambios en `golden/` ni `legacy/`.

No hay hallazgos bloqueantes, altos ni medios. Los cuatro son de severidad baja y ninguno impide el commit.

| Severidad | Archivo:línea | Regla y línea del RPG | Problema y ejemplo de entrada | Corrección propuesta |
| --- | --- | --- | --- | --- |
| Baja | `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/domain/model/SolicitudRetiro.java:38` | RN-02 y RN-03 (65-74) frente a RN-04 (116) | El rango del neto se valida antes que el monto y el motivo. Con saldo 9999999999999.99, embargos -0.01 y monto 0, Java lanza `DatoInvalidoException`. El RPG no llega a calcular el neto y devuelve R04; con motivo `CA` y monto 5, R01. La sección 8 de la especificación pide `400` si el neto no cabe, así que Java la cumple, pero su razón ("el legado no puede representarlos") no aplica a estos dos casos. | Dejar constancia en la sección 8 de que el `400` prevalece sobre R04 y R01, o validar el neto dentro de RN-04. |
| Baja | `C:/dev/PruebaTI/service/src/test/java/co/com/proteccion/cis/retiros/domain/service/SimuladorRetiroTest.java:31` | RN-03 (71) | La prueba fija `"VI "` (con espacio final) como R01. En RPG, la comparación de `char` ignora los espacios finales, y el campo 2A no puede contener ese tercer carácter. La skill pide definir si se recortan, y la especificación no lo dice. | Registrar la decisión como caso borde. No hace falta cambiar el código si se mantiene R01. |
| Baja | `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/domain/service/PoliticaEducacion.java:24` | RN-07 (144-149) | M5 también se reproduce aquí (matrícula -1 da A01 por -1), pero la marca `MEJORA M5` solo está en `SolicitudRetiro.java:37`, justo encima de la validación del rango del neto. La prueba `mejora-M5` sí cubre este caso. | Agregar la marca M5 también en esta línea. |
| Baja | `C:/dev/PruebaTI/service/src/main/java/co/com/proteccion/cis/retiros/domain/service/CalculadoraFechaValoracion.java:27` | RN-10 (168) | Una radicación el 9999-12-31 aprobada devuelve `+10000-01-03`, fecha que un campo `*ISO` no puede representar. Por lectura, el RPG fallaría al sumar el día. | Rechazarla como dato inválido o documentar el límite. |

**Comparación con el RPG (RN-02 a RN-11)**
- **Orden:** R04, R01, R03, R02, igual que el programa.
- **Cálculo:** coinciden el valor absoluto, el truncamiento con `RoundingMode.DOWN`, el signo del residuo y los límites `<= 0`, `< 12` y `> 25`. No se usa `double` ni `float`.
- **Festivos:** el recurso contiene las mismas 36 fechas que `CTDATA FES`; lo comprobé también con `diff`.
- **Calamidad:** `srCalamidad` no se migró, como corresponde.
- **Casos concretos:** no hay condiciones escritas para ninguno.

**¿Las pruebas pueden fallar?** Sí. Introduje 9 errores, uno por vez, en una copia fuera del proyecto, y la suite detectó todos.

| Error introducido | ¿Falla `ParidadTest`? | ¿Fallan pruebas unitarias? |
| --- | --- | --- |
| Quitar `abs()` | Sí | Sí |
| Usar `HALF_UP` | Sí | Sí |
| Exigir más de 12 meses | Sí | Sí |
| Corte en el día 24 | Sí | Sí |
| Corte en el día 26 | Sí | Sí |
| Monto `< 0` en vez de `<= 0` | Sí | Sí |
| Usar `floorMod` | No | Sí |
| Ignorar los festivos | No | Sí |
| Tope estricto (`>`) | No | Sí |

Los casos dorados empiezan en 2025, así que no ejercitan la tabla de festivos: solo la protegen las pruebas unitarias.

**Mejoras del catálogo que tocan estas reglas:** M1 (RN-04), M2 (RN-10), M3 (RN-05), M4 (RN-06), M5 (RN-04 y RN-07) y M6 (RN-08). Las seis tienen marca en el código y prueba `mejora-Mx`, y ninguna se corrigió. No encontré diferencias nuevas con las reglas de negocio sin registrar.

**`C:/dev/PruebaTI/reports/paridad.md`** apareció sin versionar durante la revisión; no lo creé yo. Sus totales por código coinciden con los casos dorados y con mi ejecución. No repetí dos de sus 8 mutaciones: "exigir 11 meses" y "usar Spring en el dominio".

**No pude verificar**
- El programa RPG en un AS/400. Lo que no cubren los casos dorados se contrastó solo leyendo el código, incluidos los desbordes y el fallo en 9999-12-31.
- El cambio de gitleaks en `ci.yml`: no lo ejecuté y queda fuera de la paridad.
- RN-01 (R99) y la API, fuera del alcance indicado.
