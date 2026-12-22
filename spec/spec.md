# Especificación — Simulación de retiro parcial de cesantías (modernización de RETCES01)

> Versión 1.0 · Reto 1 · Datos y reglas ficticios (prueba técnica CIS).
> Fuentes analizadas: `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md` (v1.3, 2016),
> `golden/casos.csv` (200 casos) y `docs/festivos-colombia-2025-2027.csv`.

## 1. Resumen y método

Hice ingeniería inversa de `RETCES01` y construí un modelo ejecutable de su lógica. Ese modelo **reproduce 200/200 casos dorados**. Después contrasté el mismo modelo aplicando las reglas del documento funcional: **solo coincide en 167/200**. Las 33 diferencias se explican por 4 contradicciones (sección 7). Además hay una quinta contradicción (calamidad doméstica) que no produce diferencias.

| Modelo evaluado contra `golden/casos.csv` | Coincidencias |
|---|---|
| Lógica del código RPG tal como está | **200 / 200** |
| Código RPG + calendario de festivos vigente (CSV 2025-2027) | 195 / 200 |
| Reglas del documento funcional | 167 / 200 |

**Conclusión:** los casos dorados son la salida real del código, no la del documento. El documento está desactualizado e incompleto.

## 2. Jerarquía de fuentes (qué manda)

1. **Código RPG + casos dorados** mandan sobre el comportamiento observable. Es lo que corre hoy en producción y lo que conocen los afiliados y las áreas operativas.
2. **Excepción:** cuando el propio código evidencia que un comportamiento **no fue una decisión de negocio**, la migración lo corrige y documenta la diferencia en `reports/paridad.md`. Esa evidencia puede ser un parche técnico (por ejemplo, para evitar una caída) o una tabla desactualizada.
3. **El documento funcional** se usa para entender la intención. No es fuente de verdad del cálculo: es de 2016, no conoce R04/R99 y contradice al código en 4 puntos.

La decisión está registrada en `docs/adr/0001-fuente-de-verdad.md`.

## 3. Modelo de datos

### 3.1 Entrada (solicitud de simulación) — mapeo desde `RETCESPF`

| Campo API | Campo DDS | Tipo legado | Tipo Java | Regla de formato |
|---|---|---|---|---|
| `fechaRadicacion` | SOFECRAD | L (*ISO) | `LocalDate` | obligatoria |
| `motivo` | SOMOTIVO | 2A | `String` | obligatorio, 2 caracteres |
| `fechaAfiliacion` | SOFECAFI | L (*ISO) | `LocalDate` | obligatoria, ≤ fechaRadicacion |
| `saldoDisponible` | SOSALDO | 15P 2 | `BigDecimal` | ≥ 0, máx. 13 enteros + 2 decimales |
| `valorEmbargos` | SOEMBARG | 15P 2 | `BigDecimal` | ≥ 0, máx. 13 enteros + 2 decimales |
| `valorMatricula` | SOMATRIC | 13P 0 | `BigDecimal` (escala 0) | ≥ 0, entero; obligatorio si motivo = ED |
| `montoSolicitado` | SOMONSOL | 13P 0 | `BigDecimal` (escala 0) | entero, máx. 13 dígitos (puede ser ≤ 0: produce R04) |

`SOIDSOL` (10A) se reemplaza por un **UUID generado por el servicio**.

### 3.2 Salida (resultado)

| Campo API | Campo DDS | Tipo | Valor en rechazos |
|---|---|---|---|
| `codigoResultado` | RSCODRES | `A00`, `A01`, `R01`–`R04` | código de rechazo |
| `montoAprobado` | RSMONAPR | entero (pesos) | `0` |
| `fechaValoracion` | RSFECVAL | `LocalDate` | `null` (el legado graba `0001-01-01`; los dorados la dejan vacía) |

### 3.3 Persistencia
La tabla `simulacion_retiro` guarda la entrada, el resultado y `creada_en`. La simulación es inmutable: no se actualiza ni se borra.

## 4. Reglas de negocio (tal como las implementa el legado)

Las reglas se evalúan **en este orden**, y la primera que rechaza termina el proceso.

| # | Regla | Origen en RPG |
|---|---|---|
| **RN-01** | Si `montoSolicitado ≤ 0` → **R04** (monto inválido). | l. 67-70 |
| **RN-02** | Si `motivo` ∉ {`VI`, `ED`} → **R01**. Incluye `CA` (calamidad): la subrutina existe, pero nunca se invoca ("NO ACTIVAR"). | l. 73-76, 157-159 |
| **RN-03** | `saldoNeto = saldoDisponible − valorEmbargos`. Si `saldoNeto ≤ 0` → **R03**. ⚠ El legado usa `%abs`; ver C-01 y D-01. | l. 117-123 |
| **RN-04** | `maximoRetiro = saldoNeto × 0,90`, **truncado** a pesos (asignación a `packed(13:0)` sin `(H)`). | l. 125 |
| **RN-05** | **Vivienda (VI)**: `meses = (añoRad − añoAfi) × 12 + (mesRad − mesAfi)`, **ignorando los días**. Si `meses < 12` → **R02**. Tope = `maximoRetiro`. | l. 131-141 |
| **RN-06** | **Educación (ED)**: tope = `min(maximoRetiro, valorMatricula)`. No exige antigüedad. | l. 146-151 |
| **RN-07** | `montoAprobado = min(montoSolicitado, tope)`. | l. 90-93 |
| **RN-08** | Si `montoAprobado = montoSolicitado` → **A00**; si no → **A01**. | l. 95-99 |
| **RN-09** | **Fecha de valoración**: si el día de radicación es ≤ 25, se valora el mismo día de radicación, aunque sea sábado, domingo o festivo. Si es > 25, se valora el **siguiente día hábil** después de la radicación: se salta sábados, domingos y festivos. ⚠ Ver C-04 y D-02. | l. 166-178 |
| **RN-10** | Las reglas R03 se evalúan **antes** que R02: un afiliado VI sin saldo y sin antigüedad recibe R03. | orden de `exsr` |

### Códigos de resultado

| Código | Significado | En el documento | En el código | En los dorados |
|---|---|---|---|---|
| A00 | Aprobado por el valor solicitado | ✔ | ✔ | 78 |
| A01 | Aprobado por un valor menor | ✔ | ✔ | 109 |
| R01 | Motivo no válido | ✔ | ✔ | 6 |
| R02 | No cumple antigüedad | ✔ | ✔ | 4 |
| R03 | Sin saldo disponible | ✔ | ✔ | **0** |
| R04 | Monto inválido | ✘ | ✔ | 3 |
| R99 | Solicitud no existe | ✘ | ✔ | — (en el servicio equivale a `404` en el GET) |

## 5. Casos borde

| # | Caso | Comportamiento especificado |
|---|---|---|
| CB-01 | `montoSolicitado = 0` o negativo, con motivo inválido | R04 (RN-01 va primero) |
| CB-02 | `saldo = embargos` | R03 |
| CB-03 | `embargos > saldo` | R03 (D-01, corrige al legado) |
| CB-04 | VI con afiliación de 11 meses y días, pero 12 meses de calendario (p. ej. afi 2025-10-18, rad 2026-10-17) | Aprobado (RN-05, como el legado; ver P-03) |
| CB-05 | Radicación el día 25 | Valoración el mismo día (la regla es "> 25") |
| CB-06 | Radicación el día 26 o posterior, en sábado o domingo | Siguiente día hábil (p. ej. C069: sáb 2025-11-29 → lun 2025-12-01) |
| CB-07 | Radicación el día ≤ 25 en fin de semana | Mismo día (p. ej. C003: sáb 2025-02-08) |
| CB-08 | Siguiente día hábil cae en festivo o en el mes siguiente | Se salta (p. ej. C024: 2026-04-30 → 2026-05-04 con calendario vigente) |
| CB-09 | ED con `valorMatricula = 0` | Tope 0 → el legado devuelve **A01 con monto 0**. Se replica, pero se marca como pregunta P-04. Ningún dorado cubre el caso. |
| CB-10 | ED con matrícula > máximo | Tope = máximo truncado (p. ej. C015, C104, C185) |
| CB-11 | Motivo en minúsculas o con espacios (`vi`, `VI `) | R01: el legado compara exacto. La API **no** normaliza el valor, para no cambiar el resultado. |
| CB-12 | Afiliación posterior a la radicación | `400 Bad Request` (validación de entrada; en el legado daría meses negativos → R02 solo para VI) |
| CB-13 | Saldo o embargo con más de 2 decimales, o monto/matrícula con decimales | `400 Bad Request` (formato del DDS) |
| CB-14 | Montos que desbordan `packed(13:0)` | `400 Bad Request` (validación de longitud) |

## 6. Validación de entrada vs. códigos de negocio

- **`400 Bad Request`**: el JSON está mal formado o falta un campo, el tipo o la escala no son válidos, una fecha es inválida, o la afiliación es posterior a la radicación.
- **`201 Created` con un código R0x**: la solicitud está bien formada, pero el negocio la rechaza (monto ≤ 0, motivo no válido, sin saldo, sin antigüedad). **R04 y R01 son resultados de la simulación, no errores HTTP**: así lo hace el legado y así lo esperan los casos dorados.

## 7. Contradicciones entre fuentes

| # | Tema | Documento funcional | Código RPG | Casos dorados | Casos afectados | Qué manda | Por qué |
|---|---|---|---|---|---|---|---|
| **C-01** | Embargo mayor que el saldo | Neto negativo → R03 | `%abs(saldo − embargo)`: aprueba sobre la diferencia en valor absoluto | Aprueban (A00) | C034, C061, C170, C188 | **Documento → R03** (D-01) | El `%abs` lo puso CRV en 2016 para evitar la caída MCH1210. Fue un parche técnico, no una regla. Aprueba retiros sobre dinero embargado: riesgo legal y regulatorio. |
| **C-02** | Redondeo del máximo | "Redondea al peso más cercano" | Trunca (`packed(13:0)` sin `(H)`) | Truncan | 21 casos A01 (C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197) | **Código** (P-03) | Es el comportamiento de producción y la diferencia es de $1 a favor del saldo del afiliado. Cambiarlo sin aval cambiaría 21 resultados. |
| **C-03** | Antigüedad para vivienda | "Mínimo un año" | Meses de calendario sin contar días | Siguen al código | C014, C018, C078, C132, C134 | **Código** (P-03) | Es el comportamiento de producción. Se pregunta al negocio porque permite afiliados con menos de un año exacto. |
| **C-04** | Festivos en la valoración | "Siguiente día hábil" | Tabla `CTDATA` solo con 2023-2024: desde 2025 solo salta fines de semana | Valoran en festivos | C024, C030, C080, C109, C115 | **Calendario vigente** (D-02) | El comentario "DMO 2023 ACTUALIZA TABLA FESTIVOS" muestra que la intención es un calendario al día. La tabla venció; valorar en festivo es un defecto. |
| **C-05** | Calamidad doméstica (CA) | "En evaluación" | Subrutina con tope 50% "NO ACTIVAR"; CA → R01 | R01 | C083, C113, C123 | **Código** | Coinciden código y dorados. El 50% no se implementa (queda documentado). |
| **C-06** | Códigos R04 y R99 | No existen | Existen | R04 presente | C065, C096, C105 | **Código** | El documento está incompleto. |

**Resultado esperado de paridad:** 191/200 casos idénticos y 9 diferencias explicadas (4 de C-01 y 5 de C-04). Si el panel responde que se debe replicar el legado, ambas decisiones se revierten con un cambio de configuración (sección 9).

## 8. Decisiones

- **D-01**: `saldoNeto ≤ 0` → R03, **sin `%abs`**.
- **D-02**: el calendario de festivos se carga desde `docs/festivos-colombia-2025-2027.csv` (tabla `festivo`). La tabla del RPG no se migra.
- **D-03**: se replican el truncamiento (C-02) y los meses de calendario (C-03) hasta que negocio diga otra cosa.
- **D-04**: dinero en `BigDecimal`. Truncamiento explícito con `setScale(0, RoundingMode.DOWN)`.
- **D-05**: la API no normaliza el motivo (CB-11).

## 9. Preguntas al dueño de negocio

**Las 3 que le haría al panel** (en orden de impacto):

1. **P-01 (C-01).** Cuando los embargos superan el saldo, el sistema actual aprueba el retiro sobre la diferencia en valor absoluto (4 de los 200 casos). ¿Debe rechazarse con R03, como dice el documento, o se debe mantener el comportamiento actual?
2. **P-02 (C-04).** Desde 2025 el programa no conoce los festivos y valora en días festivos (5 casos). ¿Se debe aplicar el calendario vigente aunque cambie la fecha frente a la salida actual?
3. **P-03 (C-02 y C-03).** El sistema actual **trunca** el máximo (el documento dice redondear) y mide la antigüedad en **meses de calendario** (el documento dice un año completo). ¿Cuál es la regla oficial?

**Backlog (sin gastar preguntas del panel):**
- P-04: ED con matrícula 0: ¿debe rechazarse? ¿Con qué código?
- P-05: ¿Se activa algún día la calamidad doméstica (CA, tope del 50%)?
- P-06: ¿La simulación debe verificar que el afiliado existe y que el saldo proviene del sistema oficial, o confía en los datos de entrada?

## 10. Criterios de aceptación (Gherkin)

```gherkin
Característica: Simulación de retiro parcial de cesantías

  Antecedentes:
    Dado el calendario de festivos de Colombia 2025-2027

  Escenario: Aprobación total por vivienda (C003)
    Dada una solicitud radicada el 2025-02-08 con motivo "VI" y afiliación del 2006-11-12
    Y saldo 22212395.12, embargos 8591500.05 y monto solicitado 1300000
    Cuando simulo el retiro
    Entonces el código es "A00", el monto aprobado es 1300000 y la valoración es 2025-02-08

  Escenario: Aprobación parcial con truncamiento del 90% (C001)
    Dada una solicitud "VI" con saldo 150847591.79, embargos 41071678.71 y monto 107668404
    Cuando simulo el retiro
    Entonces el código es "A01" y el monto aprobado es 98798321

  Escenario: Educación topada por la matrícula (C002)
    Dada una solicitud radicada el 2025-11-26 con motivo "ED", matrícula 9490000 y monto 39522000
    Y saldo 80326654.62 y embargos 23497585.40
    Cuando simulo el retiro
    Entonces el código es "A01", el monto aprobado es 9490000 y la valoración es 2025-11-27

  Esquema del escenario: Rechazos de negocio
    Dada una solicitud con motivo "<motivo>", monto <monto> y la afiliación del caso <caso>
    Cuando simulo el retiro
    Entonces el código es "<codigo>", el monto aprobado es 0 y no hay fecha de valoración
    Ejemplos:
      | caso | motivo | monto    | codigo |
      | C065 | VI     | 0        | R04    |
      | C105 | VI     | -50000   | R04    |
      | C083 | CA     | 16779000 | R01    |
      | C041 | VI     | 98007304 | R02    |

  Escenario: Embargos mayores que el saldo (D-01, difiere del legado en C034)
    Dada una solicitud "VI" con saldo 129823063.35 y embargos 214520042.24
    Cuando simulo el retiro
    Entonces el código es "R03" y el monto aprobado es 0

  Escenario: Antigüedad medida en meses de calendario (C014)
    Dada una solicitud "VI" radicada el 2026-10-17 con afiliación del 2025-10-18
    Cuando simulo el retiro
    Entonces el código no es "R02"

  Escenario: Radicación el día de corte se valora el mismo día
    Dada una solicitud aprobada radicada el 2026-09-25
    Cuando simulo el retiro
    Entonces la valoración es 2026-09-25

  Escenario: Después del corte se salta fin de semana y festivo (D-02, difiere del legado en C030)
    Dada una solicitud aprobada radicada el viernes 2026-06-26
    Y el 2026-06-29 es festivo
    Cuando simulo el retiro
    Entonces la valoración es 2026-06-30

  Escenario: Consulta de una simulación existente
    Dada una simulación creada con id "<id>"
    Cuando consulto GET /api/v1/retiros-parciales/simulaciones/<id>
    Entonces recibo 200 con la misma entrada y el mismo resultado

  Escenario: Consulta de una simulación inexistente (equivalente a R99)
    Cuando consulto una simulación con un id que no existe
    Entonces recibo 404

  Escenario: Entrada mal formada
    Dada una solicitud con monto solicitado 1500.50
    Cuando simulo el retiro
    Entonces recibo 400 con el detalle del campo inválido
```

## 11. Cobertura de los casos dorados y vacíos

- **Cubren:** A00, A01, R01 (incluye CA, SA, VJ, XX), R02, R04, el corte del día 25 y saltos de fin de semana y de mes.
- **No cubren** (se agregan pruebas unitarias propias): R03 por saldo igual a embargos, ED con matrícula 0, afiliación el 29 de febrero, prioridad entre R03 y R02, R99/404.
