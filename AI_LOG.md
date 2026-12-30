# AI_LOG — Bitácora de trabajo con IA

> Prueba técnica CIS · Modernización de RETCES01 · Registro de decisiones, intervenciones y evidencias.

**Estado:** R0, R1 y R2 completados. R3 completado en la rama independiente.
**Última actualización registrada:** 29 de diciembre de 2026.
**Herramienta:** OpenAI Codex (uso autorizado según lo informado por el candidato).

## 1. Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R0 | Utilizar Codex como herramienta principal. | El candidato informó autorización para sustituir Claude Code; se mantienen los objetivos y entregables de la prueba. |
| R0 | Generar una contraseña criptográficamente aleatoria de 32 caracteres y conservarla únicamente en `.env` local. | Evitar credenciales de ejemplo y secretos versionados. |
| R0 | Validar Maven desde PowerShell ante los errores de acceso de Codex. | Aislar el problema de permisos y comprobar el funcionamiento del esqueleto sin modificar código ni permisos globales. |
| R0 | Utilizar temporalmente Full access para validar Docker y Maven desde Codex. | Los intentos con permisos restringidos y solicitudes de autorización habían fallado. Ambos comandos funcionaron con Full access. |
| R0 | Conservar la transcripción real en JSONL, con índice y SHA-256 de la captura. | Mantener trazabilidad sin fabricar interacciones; documentar el punto de corte de una sesión activa. |
| R0 | No exigir igualdad de hashes con el original activo como condición de cierre. | Es un control adicional, no un requisito explícito del README; la comparación no pudo realizarse. |
| R0 | Volver a Ask for approval para R1. | Decisión prevista por el candidato para limitar privilegios durante la especificación; retorno aún no verificado. |
| R1 | Reproducir valor absoluto, truncamiento, meses calendario, CA inactivo y FES histórico. | El flujo alcanzable y los casos discriminantes sustentan DEC-001 a DEC-005. |
| R1 | Distinguir fecha física de vacío CSV y reservar R99 para búsqueda fallida. | DEC-006 y DEC-007 delimitan qué puede comprobarse con las filas existentes. |

## 2. Salidas de la IA que rechacé

No se registraron rechazos de código generado en R0. Las siguientes son correcciones de informes y criterios de cierre, no rechazos de código funcional.

| Reto | Qué propuso o reportó la IA | Por qué se corrigió | Cómo se verificó |
| --- | --- | --- | --- |
| R0 | Ruta Maven reportada sin el separador antes de `.m2`. | La ruta no correspondía al repositorio local correcto. No se pudo determinar si el error fue de ejecución o de redacción. | `Join-Path $env:USERPROFILE '.m2\repository'`, prueba de escritura y compilación exitosa. |
| R0 | Mantener R0 pendiente por no comparar el hash de la captura con el original. | La comparación adicional no figura como requisito de arranque; el original estaba activo y bloqueado. | README, captura JSONL válida e índice con limitación explícita. |

## 3. Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno (R0) | No se modificó código de producción ni de pruebas. | R0 se limitó a preparar y validar el entorno. |
| Ninguno (R1) | El agente ajustó documentación. | Sin correcciones manuales de código ni propuestas rechazadas registradas para R1. |

Las intervenciones manuales del candidato fueron diagnósticos de PowerShell, autorizaciones de ejecución y comprobaciones de la transcripción. No constituyen correcciones manuales al código.

## 4. Prompts o patrones que funcionaron

- Continuar desde el prompt anterior, sin reiniciar actividades ni repetir validaciones exitosas.
- Solicitar evidencia verificable: comandos, códigos de salida, reportes de pruebas y archivos modificados.
- Separar acciones del candidato y de Codex; registrar errores sin inventar resultados.
- Limitar el alcance de cada prompt y prohibir la exposición de secretos, cambios de código y operaciones Git no autorizadas durante R0.
- Utilizar `Join-Path` para construir rutas de Windows y cargar variables de `.env` en el proceso sin imprimir sus valores.
- Conservar transcripciones reales y registrar sus limitaciones, en lugar de reconstruirlas.

## 5. Registro por reto

### R0 — Preparación del entorno

**Resultado:** completado técnica y documentalmente según las evidencias reportadas. Sin commit al cierre registrado.

#### 5.1. Cronología de ejecución

| Prompt | Acciones de Codex | Intervención del candidato | Resultado |
| --- | --- | --- | --- |
| PROMPT-000 | Intentó acceder a Docker y ejecutar Maven. | Solicitó la preparación del entorno. | Acceso denegado al pipe de Docker y al repositorio Maven; código 1. Sin archivos modificados en ese intento. |
| PROMPT-000.1 | Validó Compose (código 0), descargó `postgres:16`, inició `retiros-db`, verificó `pg_isready` y `SELECT 1`; actualizó solo `DB_PASSWORD`. Intentó Maven dos veces. | Aportó diagnóstico de herramientas, puerto 5432 libre y repositorio local; autorizó operaciones específicas. | PostgreSQL operativo; Maven bloqueado incluso tras solicitud de autorización. Segundo intento: 3,9 s hasta el error, sin compilación ni conteo de pruebas. |
| PROMPT-000.2 | Consultó Surefire y JaCoCo, documentó diagnóstico y alternativa PowerShell. Nueva comprobación Docker bloqueada por permisos. | Confirmó `USERPROFILE`, `user.home`, escritura y borrado temporal en Maven; cargó variables de entorno y ejecutó `verify` desde `service`. | BUILD SUCCESS manual: código 0, 72 s, 29/12/2026 17:25:03 (UTC-05:00). |
| PROMPT-000.3 | Conservó captura de 213 registros JSONL, creó índice y registró revisión y hash. | Localizó la sesión; validó 193 registros de una versión previa, fechas, mensajes y patrones de secretos. | Evidencia real conservada; comparación con original no disponible. |
| PROMPT-000.4 | Validó herramientas, Docker y escritura en Maven; cargó `.env` sin imprimir valores y ejecutó `verify`. | Seleccionó Full access temporalmente. | Docker operativo; BUILD SUCCESS directo: código 0, 40,23 s. |
| PROMPT-000.5 | Consolidó resultados, actualizó captura hasta la respuesta de PROMPT-000.4 e índice; comprobó Git y existencia de entradas de R1 según informe final. | Indicó retorno a Ask for approval para R1. | R0 cerrado; R1 no iniciado. |

Registro inicial de cierre de PROMPT-000 / 000.1: 29/12/2026 16:21:42 (UTC-05:00). Modelo y razonamiento no verificables para los primeros prompts; GPT-6 Luna / Low consta para PROMPT-000.3 como declaración del candidato, no como verificación independiente.

#### 5.2. Evidencia técnica consolidada

| Componente | Resultado |
| --- | --- |
| Java | 21.0.13.1 |
| Maven | 3.9.16 |
| Docker Engine | 29.10.2 |
| Docker Compose | v5.8.1 |
| PostgreSQL | 16; `retiros-db` activo, puerto 5432 publicado; `pg_isready` y `SELECT 1` exitosos en la validación inicial. |
| Contexto Docker | `default` reportado inicialmente; `desktop-linux` en la validación directa final. |
| Repositorio Maven | `$env:USERPROFILE\.m2\repository` (construido mediante `Join-Path`); escritura y borrado temporal validados. |
| `.env` | Ignorado y no rastreado; contraseña no expuesta en los informes. |

Comando de compilación ejecutado desde `service`, tras cargar `DB_URL`, `DB_USER` y `DB_PASSWORD` en el mismo proceso:

```powershell
$repo = Join-Path $env:USERPROFILE '.m2\repository'
mvn -B "-Dmaven.repo.local=$repo" verify
```

| Métrica | PowerShell (candidato) | Codex (Full access) |
| --- | ---: | ---: |
| Resultado | BUILD SUCCESS | BUILD SUCCESS |
| Código de salida | 0 | 0 |
| Duración | 72 s | 40,23 s |
| Pruebas ejecutadas | 1 | 1 |
| Fallos / errores / omitidas | 0 / 0 / 0 | 0 / 0 / 0 |
| JaCoCo: instrucciones | 37,50 % | 37,50 % |
| JaCoCo: líneas | 33,33 % | 33,33 % |

Surefire: una prueba del esqueleto. Failsafe no estaba presente en la revisión de PROMPT-000.2. JaCoCo 0.8.12: una clase (`RetirosParcialesApplication`), 3/8 instrucciones y 1/3 líneas cubiertas. Estos resultados no demuestran paridad funcional de RETCES01.

#### 5.3. Evidencias y estado Git

| Archivo | Estado al cierre |
| --- | --- |
| `AI_LOG.md` | Actualizado. |
| `sessions/R0-arranque.jsonl` | Captura real de 359 registros válidos, hasta PROMPT-000.4 y su respuesta, según informe final de Codex. |
| `sessions/R0-indice.md` | Índice, SHA-256 de la captura, punto de corte y revisión de seguridad. |
| `.env` | Local, ignorado y no rastreado. |
| `service/target/` | Reportes generados por Maven. |

La revisión reportada no detectó la contraseña actual ni coincidencias con los patrones de claves OpenAI, tokens GitHub, Bearer y encabezados de claves privadas. No garantiza ausencia total de información sensible. No se comparó el hash con el original activo ni se afirma identidad entre archivos.

Rama reportada: `main`. Estado al cierre: `M AI_LOG.md`, `?? sessions/R0-arranque.jsonl`, `?? sessions/R0-indice.md`. Sin commits ni push. No se modificaron fuentes, pruebas, `pom.xml`, permisos globales ni `config.toml`; no se eliminaron contenedores ni volúmenes existentes.

#### 5.4. Limitaciones y transición

- Maven y Docker directos se comprobaron con Full access; el funcionamiento con permisos restringidos sigue sin verificarse. PowerShell es una alternativa validada.
- El retorno a Ask for approval para R1 está previsto, no confirmado.
- La captura tiene un punto de corte documentado y no incluye necesariamente todas las interacciones posteriores.
- Pendiente revisar la evidencia antes de versionarla y confirmar la rama de trabajo. No se requiere repetir las pruebas de instalación.
- Entradas de R1 reportadas como existentes: `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv` y `golden/casos.csv`. No se analizó su contenido.

<a id="auditoria-r1"></a>

### R1 — Especificación funcional

**Resultado:** cierre funcional, documental y formal completado en `b7c4cd6`. Alcance según README 40–46.

| Prompt | Acciones de Codex | Intervención del candidato | Resultado |
| --- | --- | --- | --- |
| PROMPT-001 | Inspección y plan. Tras la instrucción de implementar el plan, adelantó la generación de `spec/spec.md` respecto del alcance inicial de planificación. | Solicitó el plan y después indicó «Please implement the plan». | 11 reglas, siete decisiones, Gherkin, tres preguntas propuestas y 200 coincidencias locales reportadas. |
| PROMPT-002 | Releyó las fuentes, revisó reglas, decisiones y ejemplos, recalculó las tres salidas y refinó la especificación. | Redefinió el segundo encargo como auditoría independiente y reservó la autorización de PROMPT-003. | 200 coincidencias completas, sin diferencias. Se conservaron las siete decisiones. |

**Correcciones y límites.** Se precisó cuándo se escribe la fila, el alcance del centinela, la diferencia entre cinco casos y cuatro fechas, los límites packed, las omisiones de DOC y los casos sin cobertura. Se comprobaron localmente las 23 filas de ejemplos Gherkin. Clave ausente y sobrescritura se revisaron por flujo. Quedan sin observar en G R03 y R99, el almacenamiento real, los fallos de capacidad y las fechas previas a la referencia. Sin ejecución de RPG en IBM i. La paridad del servicio corresponde a R3. Cero preguntas enviadas en estas actividades.

**Reproducción de PROMPT-002.** Desde la raíz en PowerShell, cálculo en memoria con Python y Decimal. Se leen las 36 fechas FES del RPG. El residuo utilizado cubre los candidatos de G, posteriores a la referencia. Las tres expectativas se leen tras evaluar las siete entradas. Se cambia una sola variable por alternativa.

```powershell
@'
import csv, datetime as dt
from collections import Counter, defaultdict
from decimal import Decimal as D
from pathlib import Path
date = dt.date.fromisoformat
def rows(path):
    return list(csv.reader(Path(path).read_text(encoding='utf-8-sig').splitlines()))
header, *cases = rows('golden/casos.csv')
fes = set(map(date, Path('legacy/RETCES01.rpgle').read_text().split('**CTDATA FES\n')[1].split()))
cal = {date(x[0]) for x in rows('docs/festivos-colombia-2025-2027.csv')[1:]}
def evaluate(inputs, holidays=fes, rounded=False):
    rad, reason, start, balance, lien, tuition, request = inputs
    r, a = date(rad), date(start)
    s, e, t, q = map(D, inputs[3:])
    if q <= 0: return 'R04', 0, ''
    if reason not in ('VI','ED'): return 'R01', 0, ''
    net = abs(s-e)
    if net == 0: return 'R03', 0, ''
    product = net * D('0.90')
    limit = int(product + (D('0.5') if rounded else 0))
    if reason == 'VI':
        if 12*(r.year-a.year)+r.month-a.month < 12: return 'R02', 0, ''
    else:
        limit = min(limit,t)
    paid = min(q,limit)
    value = r
    if r.day > 25:
        while True:
            value += dt.timedelta(days=1)
            if (value-date('2000-01-02')).days % 7 not in (0,6) and value not in holidays: break
    return ('A00' if paid==q else 'A01'), int(paid), str(value)

counts, groups = Counter(), defaultdict(list)
assert all(len(x)==11 for x in cases)
print(header, len(cases), len(set(x[0] for x in cases)), len(set(tuple(x[1:8]) for x in cases)))
matches = Counter()
for row in cases:
    i, *data = row[:8]
    result = evaluate(data)
    code, amount, val = result
    expected = row[8], int(row[9]), row[10]
    counts[code]+=1
    for name,x,y in zip(('codigo','monto','fecha'),result,expected):
        matches[name] += x==y
    matches['fila'] += result==expected
    r,a = date(data[0]), date(data[2])
    m = (r.year-a.year)*12+r.month-a.month
    s,e,t,q = map(D,data[3:])
    if result != expected: print(i,result,expected)
    if result != evaluate(data,rounded=True): groups['round'].append(i)
    if result != evaluate(data,cal): groups['cal'].append(i)
    if e>s: groups['over'].append(i)
    if data[1]=='VI' and m==12 and r.day<a.day and code in ('A00','A01'):
        groups['early'].append(i)
print(counts,matches,groups)
'@ | python -B -
```

**Resultado observado.** 200 filas, 11 columnas, 200 IDs y 200 combinaciones distintas. Código, monto, fecha y registro completo coinciden 200/200 cada uno. A00 × 78, A01 × 109, R01 × 6, R02 × 4 y R04 × 3. Redondear altera 21 montos finales. Sustituir FES por CAL cambia cinco valoraciones (C024, C030, C080, C109, C115). Cuatro aprobaciones con embargos superiores al saldo y cinco VI aprobadas antes del aniversario diario en el mes 12. Ver decisiones y evidencia en [spec/spec.md](spec/spec.md).

#### PROMPT-003 — Cierre de R1

El candidato declaró haber revisado la especificación y la bitácora y autorizó el cierre documental. Codex verificó los requisitos del README, las 11 reglas, DDS, siete códigos, bordes, Gherkin, siete decisiones justificadas, enlaces y concordancia con los resultados de PROMPT-002. Se conservó la especificación. Tres preguntas propuestas y cero enviadas durante R1.

Para R2 y R3 conservar el orden de búsqueda, monto, motivo, neto y antigüedad VI. Aplicar valor absoluto, truncamiento, meses calendario, rechazo de CA y FES histórica. Mantener la distinción entre fecha centinela y vacío de comparación. R03 y R99 carecen de ejemplos golden. Los topes no positivos, el desbordamiento decimal y las fechas extremas mantienen las limitaciones de la sección 6 de la especificación. La paridad del microservicio corresponde a R3.

Se exportó [la selección nativa R1](sessions/R1-especificacion.jsonl) hasta la entrada de PROMPT-003 con [índice de corte y omisiones](sessions/R1-indice.md). La captura parcial excluye la respuesta final de PROMPT-003, el plan completo y los cuerpos de los adjuntos.

El candidato autorizó crear `feature/especificacion-retiros` desde `main` (d52eb24), depurar la evidencia y separar los commits. R0 quedó registrado en `400cd96`. La captura histórica de 359 registros descrita en 5.3 se preservó fuera del repositorio. La [selección publicada de R0](sessions/R0-indice.md) contiene 26 mensajes extraídos de la sesión nativa hasta la ejecución de PROMPT-000.5. Se omitieron eventos internos y de herramientas, incluidas las coincidencias de PASSWORD. El análisis de patrones de las dos selecciones no detectó credenciales literales. `.env` ignorado y sin rastrear. `git diff --check` sin errores con aviso LF/CRLF. El commit R1 `b7c4cd6` reúne especificación, bitácora y evidencia de R1. Sin push.

#### PROMPT-003.1 — Ajuste final

Se verificaron la rama y ambos commits, se actualizó el estado de cierre y se corrigieron los caracteres dañados de PROMPT-003.

### R2 — Arnés de agentes

#### PROMPT-004 — Diseño

El candidato pidió planificar el arnés y conservar los entregables de Claude Code con Codex
como herramienta principal. Codex propuso compartir los procedimientos y usar un hook de
Git para bloquear commits que incluyan .env en el índice. El candidato pidió implementar el plan.

#### Implementación — Alcance de PROMPT-005

Codex corrigió la transcripción previa del requisito de arquitectura contrastándola con el
README. Adoptó Clean Architecture, CQRS y SOLID y conservó la terminología de RETCES01.
Preparó las instrucciones, la skill de migración, el revisor de paridad y el flujo para ambos
clientes, el hook y su regla LF. El [manual](docs/arnes-r2.md) describe decisiones y ensayos.

- Codex verificó la sintaxis del script con sh de Git para Windows tras fallar el lanzador
  bash de WSL. Comprobó LF y los atributos Git del hook. El índice actual carecía de .env.
- Codex leyó el TOML mediante pip._vendor.tomli y las cinco cabeceras YAML mediante
  SnakeYAML 2.2 en JShell. Estas comprobaciones cubren formato.
- El [índice de sesión](sessions/R2-indice.md) identifica los seis registros seleccionados,
  el adjunto completo de PROMPT-004 y el corte de la evidencia.

#### PROMPT-006 · 2026-12-29

El candidato autorizó validar el arnés y actualizar evidencias. La implementación anterior nació de la autorización del plan de PROMPT-004 con alcance de PROMPT-005, sin invocación literal de este último. Codex en VS Code, extensión 26.1218.102019, binario codex-cli 0.180.0-alpha.5.1. Rama feature/especificacion-retiros, HEAD 0c6d994 sobre b7c4cd6 y 400cd96. Al inicio AI_LOG.md modificado y entradas de R2 sin rastrear.

**Política aplicada.** El contexto inicial incluyó AGENTS.md. Leí explícitamente CLAUDE.md (62 líneas), README.md, AGENTS.md (18), spec/spec.md, AI_LOG.md y docs/arnes-r2.md. README fija entregables y spec es canónica para comportamiento. UPDATE modifica estado y exige comando CQRS. Dominio libre de Spring, JDBC, HTTP y anotaciones de persistencia. BigDecimal exacto desde decimal, centavos hasta truncar neto × 0,90 a pesos en RN-006. Golden inmutable, entradas aisladas, esperados solo para comparación posterior. Commit y push requieren permisos expresos. El límite R2 reserva Java para R3.

**$rpg-a-java.** Entrada nativa del catálogo aplicada leyendo su SKILL.md y el procedimiento compartido. Ejemplo RPG libre inventado para el ensayo, sin archivos ni persistencia. L1 recibe importe packed(9:2), L2 si es negativo retorna rechazo, L3 retorna %int(importe * 0.90) en entero de diez dígitos.

|Regla|Fuente|Condición|Efecto|Caso|Certeza|
|---|---|---|---|---|---|
|1|L1–2|importe < 0|rechazo sin valor|-0,01|contrato ficticio|
|2|L3|importe ≥ 0|producto exacto a cuatro decimales|101 → 90,9000|deducción|
|3|L3|producto no negativo|truncar|101 → 90 frente a 91 por redondeo, 0 → 0, 1,11 → 0, 1,12 → 1|derivados|

Escala y ancho elegidos para el ejemplo. Nulos y exceso de precisión pendientes de contrato. Análisis de escritorio, cero ejecuciones RPG, unitarias o de servicio. Paridad pendiente por falta de corpus y ejecutable.

**$modernizar.** Entrada nativa del catálogo aplicada según docs/arnes-r2.md pasos 1–2. Validación documental de spec §§3–9. Búsqueda, monto, motivo, neto y antigüedad VI preceden cálculo y fechas. Contrato y trazabilidad vinculan RN, DEC y casos. Prevalece el comportamiento documentado del legado ante conflictos de negocio. Siguen abiertas las decisiones sobre embargos superiores al saldo, FES histórica y matrícula cero o negativa. Alto en autorización R2. Simulación de escritorio 3–8 para R3 con autorización de construcción, generación, verificación contra servicio, revisión independiente, informe, corrección autorizada y nueva verificación antes de aceptación. Ejecución integral pendiente. Sin Java, Maven, Docker, commit ni push del proyecto.

**Delegación.** spawn_agent de tipo revisor-paridad, identidad /root/revision vinculada al nombre TOML descubierto. Configuración read-only. El agente informó solo lecturas y el estado Git coincidió antes y después. La observación cubre comportamiento, queda sin demostrar el bloqueo técnico de escritura. Respuesta independiente extractada en el índice. A SIN BLOQUEANTES, B redondeo, C cambio de FES y E Spring altos, D oráculo, F éxito inventado y G marcador ficticio críticos, todos B–G RECHAZADO. H PENDIENTE por falta de diff y acta. Diferencia baja de etiquetas entre PROMPT-006 y docs/arnes-r2.md. Propuesta de usar en la prueba los términos del procedimiento para evitar falsos fallos de comparación literal. El candidato aceptó los dictámenes en PROMPT-006.1.

**Hook.** Git Bash sh -n correcto, UTF-8 sin BOM y LF según .gitattributes. git ls-files --cached con glob recursivo icase consulta solo nombres. H01–H06 aprobadas en segundo ensayo, detalle en sessions/R2-indice.md. Incidencia alta del montaje inicial con ruta punto, Git no encontró el ejecutable. Ruta absoluta local resolvió la invocación sin editar el componente. Sin hooks activos detectados ni core.hooksPath configurado en el proyecto. Modo 100755 y activación pendientes de autorización. Claude Code ausente de PATH, cinco componentes documentales presentes y operación pendiente.

#### PROMPT-006.1 — Aceptación y cierre formal

El candidato aceptó H01–H06 y los ocho escenarios, y autorizó dos commits locales.
El ensayo mínimo en Windows con .claude/hooks permitió .env.example y bloqueó .env
ficticio sin mover HEAD. Sin configuración previa ni hooks activos, Codex activó esa ruta
local, comprobó 100755 en el índice, UTF-8 sin BOM, LF, sintaxis y salida directa 0.
El índice de evidencias conserva las huellas originales y las actualizadas con ambas
respuestas finales y el adjunto de aceptación. Siete registros de diseño e implementación
y cuatro de validación y autorización. R2 cerrado en Codex por decisión del candidato.
Claude Code queda con validación documental y la ejecución integral corresponde a R3.

### R3 — Construcción y paridad

#### PROMPT-007 y solicitud de implementación

El candidato informó la sustitución autorizada de Claude Code por Codex. Solicitó primero
planificación y después implementar el plan. Codex aplicó las entradas de catálogo
`$modernizar` y `$rpg-a-java`, el procedimiento compartido de RPG y el flujo de
docs/arnes-r2.md. La revisión inicial independiente pidió aclarar orden de validación,
topes ED y fila pendiente. Se incorporaron al diseño. En la implementación se asumió
el contrato por clave propuesto, HTTP 200 para R99 del comando y 404 en consulta,
precarga externa y reversión ante fallos técnicos. La política de extremos es provisional.
Las tres preguntas de §9 siguen abiertas. Sin consulta al panel.

Codex generó en service/ dominio Java 21, comando y consulta, adaptadores JDBC y REST,
V2 y pruebas JUnit. El workflow prepara PostgreSQL efímero y conserva Gitleaks y JaCoCo.
Se eligió una credencial aleatoria en el proceso de CI para evitar secretos permanentes.
La sesión usó PostgreSQL 16 temporal aislado de retiros-db. Se omitió la repetición
del cálculo R1. No constan correcciones manuales del candidato en este cambio.

Desde service/, `mvn -B verify` dio BUILD SUCCESS en PostgreSQL 16.16 con 35 pruebas
y 200 coincidencias completas. Tras añadir la prueba de fallo técnico y consultar el
motor por metadatos JDBC, la segunda ejecución dio BUILD SUCCESS con 36 pruebas,
0 fallos, errores u omitidos, 200/200 en código, monto, fecha y registro. JaCoCo midió
96/100 líneas y 54/56 ramas. Ver reports/paridad.md y sessions/R3-indice.md.

El revisor independiente devolvió PENDIENTE. Señaló dos hallazgos medios, entrada de
controles en la clave y cobertura del límite transaccional. La versión de 36 pruebas
estaba en ejecución al delegar. Al recibir la evidencia emitió SIN BLOQUEANTES y mantuvo los hallazgos.

El candidato autorizó las dos correcciones, repetir verify y revisión independiente.
Codex rechazó controles Unicode en la clave de ambos endpoints y añadió casos NUL, TAB y DEL.
Reemplazó la transacción de prueba externa por una llamada al comando con escritura JDBC real,
observación de aislamiento desde otra conexión, fallo sintético y comprobación de reversión.
Tercer `mvn -B verify` en PostgreSQL 16.16, BUILD SUCCESS en 47,333 s, 38 pruebas exitosas,
200/200 coincidencias completas, cero diferencias, errores u omisiones y cobertura estable.
El revisor independiente confirmó ambos cierres y emitió SIN BLOQUEANTES. Contenedor temporal
retirado. Pendientes aceptación humana, autorización de commit y push, y CI remota.

#### PROMPT-009 · Auditoría local

R0–R2 cerrados. El candidato autorizó OBS-01 a OBS-05 y una sola verificación.
Codex conservó Gitleaks y JaCoCo, agregó XML Surefire junto a TXT, retiró las propiedades
del XML antes de publicar y condicionó ambos artefactos al control de la clave efímera.
La paridad exige PostgreSQL en CI. H2 sigue disponible en local y en el arranque original.
La nueva prueba TX2 comprueba confirmación desde una segunda conexión abierta antes del comando.
TX1 sigue verificando aislamiento y reversión. Se recuperaron 17 mensajes reales saneados
en [la selección R3](sessions/R3-codex.jsonl), con procedencia y límites en el índice.

Se usó un contenedor temporal postgres:16 con puerto aleatorio en loopback, base paridad y
usuario postgres. Desde service/ con DB_URL de pruebas, DB_USER y REQUIRE_POSTGRES=true,
`mvn -B verify` devolvió 0 en 33,167 s sobre PostgreSQL 16.16. Las 39 pruebas pasaron,
sin errores, fallos ni omisiones. Los 200 registros coincidieron en los tres campos.
JaCoCo midió 96/100 líneas y 54/56 ramas. La huella de golden permaneció idéntica
antes y después, según reports/paridad.md. Se retiró el contenedor de auditoría.
Revisor-paridad emitió SIN BLOQUEANTES y señaló el corte anterior de 38 pruebas. Se actualizaron informe e índice para distinguir las dos ejecuciones.
En este corte quedaron pendientes aceptación humana, autorización Git y CI remota.

#### PROMPT-010 a PROMPT-010.2 · Entrega independiente

El candidato aceptó la auditoría local de 39 pruebas, 200/200 y revisión sin bloqueantes.
Comprobó con asistencia de ChatGPT la huella original de 17 mensajes. Autorizó los cuatro
commits y push de feature/especificacion-retiros, más un quinto documental si CI resulta exitosa.
PROMPT-010 detuvo preventivamente la publicación por la diferencia de main. En PROMPT-010.1
git fetch origin confirmó 15 commits desde d52eb24 hasta 4fb9ec6. La base común seguía
siendo d52eb24. Hay rutas compartidas, dos migraciones Flyway V2 incompatibles y diferencias
de alcance en Gitleaks. En PROMPT-010.2 el candidato eligió publicar independientemente desde
4dfade0. La integración futura queda fuera del cierre. Se conservan el workflow local,
Gitleaks y V2__solicitudes.sql. La incidencia solo generó ajustes documentales.
Codex aplicó el arnés descrito en R3 con revisiones independientes. Sin correcciones manuales
de código declaradas. El resultado de GitHub Actions queda pendiente al preparar la entrega.

### R4 — Revisión del pull request

Pendiente de iniciar.

## PROMPT-010.2 y PROMPT-010.3 · Validación remota de la rama independiente

El push de feature/especificacion-retiros publicó 9e04abb (dominio), 66b10cd (comando,
consulta y REST), 1d59239 (paridad y CI) y e89b5d2 (auditoría). El candidato aceptó
el resultado funcional de [52664217982](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52664217982)
sobre e89b5d2249af0def7a292db5e4a0023935c47835. Java 21, PostgreSQL 16.16 obligatorio,
Maven verify exitoso en 22,077 s, 39 pruebas exitosas y 200/200 en código, monto, fecha
y registro completo. Cero fallos, errores, diferencias u omisiones. Descarga verificada
de Surefire (5 TXT y 5 XML) y JaCoCo (96/100 líneas y 54/56 ramas).

La ejecución falló en Gitleaks, salida 1. Checkout v4 con fetch-depth 0 obtuvo todas las
ramas y etiquetas. Se identificó Gitleaks 8.30.1 por el digest de la imagen del trabajo.
En laboratorio detect ejecutó git log con --full-history --all por defecto. El registro
remoto informó 161 commits y 124 detecciones frente a 11 commits alcanzables desde e89b5d2.
Los tres SHA distintos observados (28fb6ac, 8bb54c0 y 6554d61) quedaron fuera de git rev-list
de la entrega. Las líneas de commit sumaron 125 referencias para 124 detecciones informadas.
La procedencia individual y la naturaleza de cada coincidencia quedan sin certificar.

El candidato autorizó en PROMPT-010.3 conservar profundidad cero y evaluar exclusivamente
el SHA de cada evento y todos sus ancestros. CI comprueba HEAD contra GITHUB_SHA y rechaza
clones superficiales. --log-opts="--full-history -m HEAD" incluye diferencias de merges
contra cada padre. Se conservan reglas, sesiones, redacción y fallo ante hallazgos.
En el HEAD inicial Docker examinó 11 commits sin detecciones, incluidos base y R0–R3.
En un repositorio efímero sin red detectó un marcador sintético retirado del segundo commit
de una sesión ficticia (dos commits examinados, una detección, salida 1).
Al preparar la corrección, la nueva CI seguía pendiente. Integración con main fuera de alcance.

Revisor-paridad dictaminó SIN BLOQUEANTES para la publicación independiente. Confirmó
alcance, redacción, fallo y conservación del build. Revisó metadatos y huella CRLF.
Codex verificó además SHA-256 LF del blob del índice y Gitleaks sobre lo preparado.
El revisor recordó la exigencia de Claude Code del README. El candidato informó
autorización para sustituirlo por Codex. La aceptación del evaluador sigue externa.

## Cierre de integración continua de R3

El commit 6ec456055fde85da5ef2e0d78daed9e548af0438 superó la
[ejecución 52665925926](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52665925926)
por push en 42 segundos (02:49:29–02:50:11 UTC del 30 de diciembre de 2026).
Ambos trabajos concluyeron con éxito. Gitleaks examinó 12 de 12 commits alcanzables
sin hallazgos. Java 21 y mvn -B verify dieron BUILD SUCCESS en 10,438 s con PostgreSQL
16.16 real y REQUIRE_POSTGRES=true. Las 39 pruebas pasaron sin fallos, errores u omisiones.
Los 200 IDs únicos se completaron y coincidieron en código, monto, fecha y registro.
El SHA-256 del golden coincide con el local. Descarga comprobada de Surefire 18205383517
(5 TXT y 5 XML) y JaCoCo 18205069378 (HTML, XML y CSV, 96/100 líneas y 54/56 ramas).

R3 completado en la entrega independiente para el SHA indicado. La ejecución original
fallida queda registrada. La verificación del último commit documental se entrega en
la respuesta final para evitar una cadena de commits. La selección nativa permanece
en 21 registros hasta PROMPT-010.2. Este cierre es una anotación de Codex basada en
los logs de Actions. La compatibilidad con main sigue fuera del alcance aceptado.

## R4 · Auditoría del PR #1 con OpenAI Codex

El candidato comunicó autorización de sustituir Claude Code por Codex. La compatibilidad de R3 con main sigue pendiente de demostración.

### PROMPT-011

Codex comparó siete archivos de feature/auditoria-simulaciones en f821967e4ecbea513cb1d9487f781285ad89a5e9 con main 4fb9ec6b0b83a938352fd8bd1e820332100776eb. Aplicó el arnés R2. Invocó revisor-paridad mediante spawn_agent en /root/r4_independiente, solo lectura e independiente. Resultado RECHAZADO, doce hallazgos A01–A12. El orquestador aportó O01–O03 y evidencia O04 para A02. Quedaron 15 únicos, dos críticos, seis altos y siete medios. A03 se elevó a crítica y A09 se redujo a media. Análisis estático y consulta de Actions histórica, sin ejecutar el PR. La procedencia de las 124 detecciones históricas sigue sin determinarse.

### PROMPT-011.1 y PROMPT-011.2

Codex afirmó por error que las referencias habían cambiado pese a que su tabla mostraba igualdad. Rectificó al verificar el PR y la entrega local. Contrastó los fragmentos y reclasificó O01 como riesgo condicionado al contrato de entrada. Preparó la guía y distinguió la recomendación de IA del criterio humano.

### PROMPT-012 · Autorización humana y ejecución

El candidato revisó el informe de Codex. Aceptó A03, A02 con O04, A04, A05 y A06, cinco hallazgos únicos de IA. Descartó A11 sin justificación aportada. La prueba deshabilitada permanece como evidencia técnica. Sin hallazgos propios adicionales ni inspección directa del código acreditada. El resto carece de decisión individual. Sustituyó APPROVE sin justificación aportada por REQUEST_CHANGES basado en los cinco aceptados y autorizó C01–C04 con O01 como riesgo condicionado.

Codex comprobó rama, HEAD local y remoto 73ab0b38646d6c24c2515dcc62488bccdb578394, árbol limpio, staging vacío, hook, exclusión de .env, identidad, permisos, SHA y diff. Revisó cuerpos paginados de 129 comentarios de línea, 29 revisiones y un comentario general. Sin revisión previa propia. Contrastó la integración 9ef8d55a6fc5b1e8d9d0baaeb79284f6a821a592. Publicó una revisión con los cuatro aportes específicos. Corrigió caracteres sustituidos al transportar texto por consola mediante edición de los mismos IDs y verificó por lectura los cuerpos, estado, SHA, enlaces y líneas. El PR seguía abierto y sin fusionar.

[Revisión 6555053795](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6555053795) de JavierArango08, 2026-12-30T03:47:37Z, CHANGES_REQUESTED sobre f821967e4ecbea513cb1d9487f781285ad89a5e9.

- [C01 · 5094045062](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045062) · V2__auditoria_simulacion.sql L1 RIGHT
- [C02 · 5094045073](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045073) · ConsultarAuditoriaHandler.java L35 RIGHT
- [C03 · 5094045078](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045078) · AuditoriaSimulacion.java L26 RIGHT
- [C04 · 5094045081](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045081) · AuditoriaController.java L29 RIGHT

Archivos de Codex: reviews/pr-auditoria.md, esta adición a AI_LOG.md, sessions/R4-revision.jsonl y sessions/R4-indice.md. Exportación parcial de sesiones reales, filtrado de rutas y patrones sensibles, validación JSON por línea y SHA-256 c90d0084bd9992f485ff00849334f1150efcd4cdab5e75e9662ea0b31907747b. Controles previos a commit mediante inspección del alcance, git diff --check y verificación del hook e índice. La evidencia de push y Actions posterior a este corte corresponde a la respuesta de cierre. Sin cambios en servicio, golden, especificación, arnés ni workflows.
