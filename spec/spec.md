# Especificación funcional — Simulación de retiro parcial de cesantías (RETCES01)

> Reto 1. Ingeniería inversa de `legacy/RETCES01.rpgle`, contrastada con `docs/reglas-negocio.md`
> y verificada campo a campo contra los 200 casos de `golden/casos.csv`.
>
> Todas las reglas numeradas de este documento fueron validadas programáticamente contra los
> 200 casos dorados: con el conjunto de reglas aquí descrito, el código de resultado, el monto
> aprobado y la fecha de valoración coinciden en **200/200 casos**. Las hipótesis alternativas
> que contradicen al documento funcional vigente (ver sección "Contradicciones") fueron
> descartadas por el mismo método: fallan contra 4, 5 o 21 casos dorados según cuál se pruebe.

## Precedencia de fuentes

Cuando el RPG, el documento funcional y los casos dorados no coinciden, manda en este orden:

1. **Comportamiento real del legado** (`RETCES01.rpgle`) — es lo que hoy produce resultados en
   producción (ficticia) y lo que `golden/casos.csv` registra.
2. **Evidencia de los casos dorados** — confirma empíricamente cuál de varias lecturas posibles
   del código es la que realmente se ejecuta.
3. **Documento funcional** (`docs/reglas-negocio.md`, 2016) — última prioridad: puede describir
   la intención original, desactualizada tras parches posteriores del código.

## Modelo de datos

### Entrada (una solicitud de simulación)

| Campo | Tipo | Origen DDS | Notas |
| --- | --- | --- | --- |
| `idSolicitud` | `string(10)` | `SOIDSOL` | Identificador de la solicitud en el legado; en el nuevo servicio es responsabilidad de la capa de persistencia, no un dato de negocio a validar. |
| `fechaRadicacion` | `date` (ISO) | `SOFECRAD` | Fecha en que se radica la simulación. |
| `motivo` | `string(2)` | `SOMOTIVO` | Hoy solo `VI` y `ED` son válidos (ver Regla 1). |
| `fechaAfiliacion` | `date` (ISO) | `SOFECAFI` | Fecha de afiliación al fondo. |
| `saldoDisponible` | `decimal(15,2)` | `SOSALDO` | Saldo de cesantías disponible, en pesos con centavos. |
| `valorEmbargos` | `decimal(15,2)` | `SOEMBARG` | Valor total de embargos vigentes sobre el saldo. |
| `valorMatricula` | `decimal(13,0)` | `SOMATRIC` | Solo relevante si `motivo = ED`; `0` si no aplica. |
| `montoSolicitado` | `decimal(13,0)` | `SOMONSOL` | Monto que el afiliado pide retirar, en pesos enteros. |

### Salida

| Campo | Tipo | Origen DDS | Notas |
| --- | --- | --- | --- |
| `codigoResultado` | `string(3)` | `RSCODRES` | Ver tabla de códigos. |
| `montoAprobado` | `decimal(13,0)` | `RSMONAPR` | `0` cuando el resultado es un rechazo. |
| `fechaValoracion` | `date` (ISO) | `RSFECVAL` | Ausente/no aplica cuando el resultado es un rechazo. |

El legado identifica la solicitud por `idSolicitud` contra un archivo físico (`RETCESPF`) y
devuelve `R99` si no la encuentra (línea 53-58 de `RETCES01.rpgle`). En el microservicio, el
comando `POST /simulaciones` recibe los datos de la solicitud directamente en el cuerpo (no
busca un registro preexistente), así que `R99` no aplica a ese endpoint — su equivalente
natural es un `404` en la consulta `GET /simulaciones/{id}` cuando el id no existe. Esto es una
decisión de diseño razonable por la separación CQRS del `CLAUDE.md`, no una contradicción de
negocio; se documenta aquí para que quede explícita.

## Reglas de negocio (verificadas contra los 200 casos dorados)

**Regla 1 — Validación de motivo.** Solo `VI` (vivienda) y `ED` (educación) son motivos
válidos. Cualquier otro valor (`CA`, `SA`, `VJ`, `XX`, etc.) se rechaza con `R01`, sin calcular
nada más. *Evidencia:* casos `C023`, `C090`, `C162` (motivos `SA`, `VJ`, `XX`) y `C083`, `C113`,
`C123` (motivo `CA`) — los seis esperan `R01`.

**Regla 2 — Validación de monto solicitado.** Si `montoSolicitado <= 0`, se rechaza con `R04`
antes de evaluar motivo o saldo. *Evidencia:* `C065`, `C096` (monto `0`) y `C105` (monto
`-50000`) esperan `R04`.

**Regla 3 — Cálculo del saldo neto.** `saldoNeto = |saldoDisponible − valorEmbargos|`
(valor absoluto, no el máximo con cero). Si `saldoNeto = 0`, se rechaza con `R03`. *Importante:*
ningún caso dorado tiene `saldoDisponible = valorEmbargos` exactos, así que `R03` no está
cubierto por paridad — debe cubrirse con una prueba unitaria propia, no solo con el golden.
Ver "Contradicción 1" más abajo sobre el uso de valor absoluto.

**Regla 4 — Antigüedad mínima para vivienda.** Solo aplica si `motivo = VI`. Se calculan los
meses completos entre `fechaAfiliacion` y `fechaRadicacion` como
`(añoRad − añoAfi) × 12 + (mesRad − mesAfi)`, **ignorando el día del mes**. Si el resultado es
menor a 12, se rechaza con `R02`. *Evidencia de rechazo:* `C041`, `C052`, `C181`, `C184`.
*Evidencia de la fórmula imprecisa (ignora días):* `C132` (afiliación `2024-12-26`, radicación
`2025-12-03` — 11 meses y 8 días reales, pero la fórmula da 12 meses exactos) se **aprueba**.

**Regla 5 — Tope de retiro según motivo.**
- `VI`: el tope es el 90% del saldo neto (`saldoNeto × 0.90`), sin límite adicional.
- `ED`: el tope es el menor entre el 90% del saldo neto y `valorMatricula`.

**Regla 6 — Redondeo del tope.** El tope calculado en la Regla 5 se **trunca** al peso (parte
entera, sin redondear), no se redondea al más cercano. *Evidencia:* `C001` — tope matemático
exacto `98 798 321.772`; el esperado es `98 798 321` (truncado), no `98 798 322`
(redondeado). Se confirmaron 21 discrepancias al simular con redondeo matemático contra 0 con
truncamiento.

**Regla 7 — Monto final y código de aprobación.** `montoAprobado = min(montoSolicitado, tope)`.
Si `montoAprobado = montoSolicitado` el resultado es `A00` (aprobado total); si es menor, `A01`
(aprobado parcial).

**Regla 8 — Fecha de valoración.** Si el día del mes de `fechaRadicacion` es mayor a 25, la
fecha de valoración empieza en `fechaRadicacion + 1 día` y avanza día a día mientras caiga en
sábado, domingo, o una fecha festiva de la **tabla embebida en el programa** (`**CTDATA FES`,
líneas 189-224 de `RETCES01.rpgle`), que **solo cubre festivos hasta el 25/12/2024**. Si el día
es 25 o menor, la fecha de valoración es la misma `fechaRadicacion`. Ver "Contradicción 3" sobre
por qué no se usa `docs/festivos-colombia-2025-2027.csv`.

**Regla 9 — Motivo `CA` (calamidad doméstica) está inactivo.** Existe una subrutina
`srCalamidad` en el código (tope del 50%) pero el `select` de la línea 80 nunca la invoca — no
hay rama `when SOMOTIVO = 'CA'`. Combinada con la Regla 1, cualquier solicitud con `motivo = CA`
se rechaza con `R01` igual que un motivo inexistente. El comentario del autor (`JPM
20/11/2017: PENDIENTE CONCEPTO JURIDICA. NO ACTIVAR.`) confirma que es intencional, no un
olvido. *Evidencia:* `C083`, `C113`, `C123`.

## Códigos de resultado

| Código | Significado | Origen |
| --- | --- | --- |
| `A00` | Aprobado por el valor solicitado | Regla 7 |
| `A01` | Aprobado por un valor menor al solicitado | Regla 7 |
| `R01` | Motivo no válido | Regla 1 |
| `R02` | No cumple antigüedad mínima (solo vivienda) | Regla 4 |
| `R03` | Sin saldo disponible (saldo neto = 0) | Regla 3 — sin cobertura en golden |
| `R04` | Monto solicitado inválido (≤ 0) | Regla 2 |
| `R99` | Solicitud no existe | Solo aplicable a la consulta por id, no al comando de simulación (ver "Modelo de datos") |

## Casos borde a cubrir con pruebas propias (no cubiertos por golden)

- `saldoDisponible == valorEmbargos` exactos → debe dar `R03` (único camino al saldo neto cero).
- `valorEmbargos` apenas un peso mayor que `saldoDisponible` → saldo neto mínimo distinto de
  cero por la Regla 3 (valor absoluto), debe aprobar en vez de rechazar.
- `motivo = ED` con `valorMatricula = 0` → el tope calculado sería `0`, y el resultado sería
  `A01` con `montoAprobado = 0`. El legado no distingue este caso de una aprobación parcial
  normal; es candidato a pregunta de negocio (no se incluyó entre las 3 priorizadas, pero debe
  documentarse en `docs/adr/` si se decide tratarlo distinto).
- `fechaRadicacion` con día exactamente `25` → no activa el corte (la condición es `> 25`,
  estrictamente mayor).
- Entradas estructuralmente inválidas (saldo o embargos negativos, fechas mal formadas) no están
  contempladas por el RPG — el legado no las valida. Para el microservicio, se recomienda
  rechazarlas con `400 Bad Request` en la capa de entrada (`infrastructure/web`), **antes** de
  llegar a las reglas de negocio — esto no rompe paridad porque ningún caso dorado ejercita
  estos valores.

## Contradicciones encontradas (RPG vs. documento funcional vs. golden)

### Contradicción 1 — Saldo neto cuando los embargos superan el saldo

- **Documento funcional** (regla 3.4): *"El saldo neto nunca puede ser negativo. Si después de
  descontar embargos no queda saldo, la solicitud se rechaza con R03."* — implica
  `max(saldo − embargos, 0)`.
- **RPG real** (línea 116, comentario de `CRV 03/02/2016`): usa `%ABS(SOSALDO − SOEMBARG)` para
  evitar que el programa cayera con el error `MCH1210` cuando el embargo superaba el saldo. Esto
  **no limita a cero**: produce un saldo neto positivo igual a `embargos − saldo`.
- **Evidencia empírica:** `C034`, `C061`, `C170`, `C188` tienen `valorEmbargos > saldoDisponible`
  y todos esperan `A00`/`A01` (aprobado), nunca `R03`. Simulando la regla documentada
  (`max(…, 0)`) estos 4 casos fallan con `R03` en vez del resultado real.
- **Gana:** el comportamiento real del legado (valor absoluto). El documento de 2016 describe
  la intención original, anterior al parche de 2016 que introdujo el `%ABS` como solución
  rápida a una caída en producción — probablemente sin actualizar la documentación funcional.
- **Pregunta de negocio #1** (ver abajo): ¿se preserva este comportamiento o se corrige en la
  modernización?

### Contradicción 2 — Redondeo del monto aprobado

- **Documento funcional** (regla 4): *"El valor resultante se redondea al peso más cercano."*
- **RPG real:** la asignación a campos `packed(13:0)` trunca los decimales; no hay un `%round`
  explícito en el cálculo del tope.
- **Evidencia:** `C001` (tope exacto `98 798 321.772` → esperado `98 798 321`, no `98 798 322`)
  y 20 casos más fallan si se aplica redondeo matemático en vez de truncamiento.
- **Gana:** el comportamiento real del legado (truncamiento). Se documenta explícitamente para
  que no se "corrija" el redondeo en la migración asumiendo que el documento tiene razón.

### Contradicción 3 — Tabla de festivos desactualizada

- El repositorio incluye `docs/festivos-colombia-2025-2027.csv`, con festivos vigentes y
  completos para 2025-2027.
- El RPG trae su propia tabla embebida (`**CTDATA FES`) que **solo llega hasta el
  25/12/2024** — ninguna de las 200 solicitudes (todas fechadas en 2025-2026) encuentra un
  festivo en esa tabla; en la práctica, el salto de fecha de valoración solo evita fines de
  semana en el legado actual.
- **Evidencia:** `C024`, `C030`, `C080`, `C109`, `C115` caen en fechas que **sí** son festivo en
  el CSV completo (1.º de mayo, San Pedro y San Pablo, etc.) pero el resultado esperado no
  salta esas fechas — solo evita el fin de semana adyacente. Usar el CSV completo falla estos 5
  casos; usar la tabla embebida obsoleta acierta los 200.
- **Gana (para paridad estricta):** la tabla embebida obsoleta. Pero el CSV completo claramente
  se incluyó con un propósito — es candidato fuerte a pregunta de negocio.
- **Pregunta de negocio #2** (ver abajo).

### Contradicción 4 — Motivo "Calamidad doméstica" (CA)

- **Documento funcional:** lista `CA` con estado *"En evaluación"*, sugiriendo que podría estar
  parcial o próximamente activo.
- **RPG real:** `CA` se rechaza con `R01` igual que cualquier motivo inválido; la subrutina
  `srCalamidad` existe pero jamás se invoca (comentario explícito: *"NO ACTIVAR"*).
- **Evidencia:** `C083`, `C113`, `C123` (motivo `CA`) esperan `R01`.
- **Gana:** el comportamiento real del legado (CA inactivo). No migrar `srCalamidad` como regla
  viva sin confirmación de negocio.
- **Pregunta de negocio #3** (ver abajo).

## Preguntas para el dueño de negocio (máximo 3 permitidas)

1. Cuando los embargos vigentes superan el saldo disponible, el legado aprueba montos usando
   `|saldo − embargos|` en vez de rechazar con `R03` (Contradicción 1). ¿Este comportamiento se
   preserva tal cual en el nuevo servicio, o se corrige para que limite a cero como dice el
   documento funcional (sabiendo que esto cambiaría el resultado de 4 de los 200 casos dorados)?
2. El repositorio trae festivos vigentes para 2025-2027, pero el legado solo "conoce" festivos
   hasta 2024 (Contradicción 3). ¿El nuevo microservicio debe reconocer los festivos vigentes
   (rompiendo paridad estricta en 5 casos dorados), o debe replicar fielmente el comportamiento
   actual del legado?
3. ¿Se debe implementar el motivo "Calamidad doméstica" (CA) en esta modernización —activando
   una regla de tope del 50% que ya existe en el código pero nunca se invocó— o permanece fuera
   de alcance, tal como está hoy en producción (Contradicción 4)?

## Criterios de aceptación (Gherkin)

```gherkin
Característica: Simulación de retiro parcial de cesantías

  Escenario: Aprobación total por vivienda
    Dado que el motivo es "VI"
    Y la antigüedad calendario entre afiliación y radicación es de al menos 12 meses
    Y el monto solicitado no supera el 90% del saldo neto
    Cuando se simula la solicitud
    Entonces el código de resultado es "A00"
    Y el monto aprobado es igual al monto solicitado

  Escenario: Aprobación parcial por vivienda (tope del 90%)
    Dado que el motivo es "VI" y la antigüedad es suficiente
    Y el monto solicitado supera el 90% del saldo neto
    Cuando se simula la solicitud
    Entonces el código de resultado es "A01"
    Y el monto aprobado es el 90% del saldo neto, truncado al peso

  Escenario: Aprobación limitada por el valor de la matrícula (educación)
    Dado que el motivo es "ED"
    Y el valor de la matrícula es menor al 90% del saldo neto
    Y el monto solicitado supera el valor de la matrícula
    Cuando se simula la solicitud
    Entonces el código de resultado es "A01"
    Y el monto aprobado es igual al valor de la matrícula

  Esquema del escenario: Motivo no válido
    Dado que el motivo es "<motivo>"
    Cuando se simula la solicitud
    Entonces el código de resultado es "R01"
    Y no se informa monto aprobado ni fecha de valoración

    Ejemplos:
      | motivo |
      | CA     |
      | SA     |
      | VJ     |
      | XX     |

  Escenario: Monto solicitado inválido
    Dado que el monto solicitado es menor o igual a cero
    Cuando se simula la solicitud
    Entonces el código de resultado es "R04"

  Escenario: Antigüedad insuficiente para vivienda
    Dado que el motivo es "VI"
    Y los meses calendario entre afiliación y radicación son menos de 12
    Cuando se simula la solicitud
    Entonces el código de resultado es "R02"

  Escenario: Sin saldo disponible
    Dado que el saldo disponible es igual al valor de los embargos vigentes
    Cuando se simula la solicitud
    Entonces el código de resultado es "R03"

  Escenario: Embargos superiores al saldo disponible (comportamiento heredado, ver Contradicción 1)
    Dado que el valor de los embargos supera el saldo disponible
    Cuando se simula la solicitud
    Entonces el saldo neto se calcula como el valor absoluto de la diferencia
    Y la solicitud puede aprobarse si el monto solicitado no supera el tope resultante

  Escenario: Fecha de valoración después del día de corte
    Dado que la solicitud se radica después del día 25 del mes
    Cuando el día siguiente a la radicación cae en sábado o domingo
    Entonces la fecha de valoración avanza al siguiente día hábil
    Y solo se reconocen como festivo las fechas de la tabla vigente en el legado hasta el 25/12/2024
```

## Metodología de verificación

Cada regla de este documento se validó programáticamente: se implementó el algoritmo descrito
contra las 200 filas de `golden/casos.csv`, comparando código de resultado, monto aprobado y
fecha de valoración campo a campo. El conjunto final de reglas (valor absoluto en saldo neto,
truncamiento en el redondeo, tabla de festivos embebida) coincide en 200/200 casos en los tres
campos. Cada hipótesis alternativa descrita en "Contradicciones" se probó por separado y se
documentó cuántos casos fallan, como evidencia de por qué se descartó.
