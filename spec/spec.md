# Especificación — Simulación de retiro parcial de cesantías (RETCES01)

Fuentes: `legacy/RETCES01.rpgle` (RPG), `legacy/RETCESPF.dds`, `docs/reglas-negocio.md` (v1.3, 2016), `golden/casos.csv` (200 casos, salida real del legado) y `docs/festivos-colombia-2025-2027.csv`.

**Jerarquía de fuentes:** `golden` (comportamiento observado) > `RETCES01.rpgle` (código) > `reglas-negocio.md` (documento, sin actualizar desde 2016). Excepción única: la regla R-09 (festivos), **decidida por el candidato: se saltan los festivos** y las 5 diferencias contra el golden se documentan (ver §5, P1). Se confirmará con el panel si hay oportunidad.

Método: se prototipó el RPG con `Decimal` y se comparó con los 200 casos. El prototipo del RPG sin festivos reproduce 200/200 en código, monto y fecha. Con los festivos del CSV (decisión adoptada) coinciden 200/200 en código y monto y 195/200 en fecha; las 5 restantes son diferencias explicadas (C-03).

## 1. Modelo de datos

**Entrada** (`RETCESPF`, clave única `SOIDSOL`):

| Campo RPG | Campo API | Tipo | Notas |
| --- | --- | --- | --- |
| SOIDSOL | `id` (generado) | texto(10) → UUID/identificador de simulación | En el servicio lo asigna el sistema; la entrada no lo trae |
| SOFECRAD | `fechaRadicacion` | fecha ISO | obligatoria |
| SOMOTIVO | `motivo` | texto(2) | obligatorio; cualquier valor se acepta y se evalúa (R01) |
| SOFECAFI | `fechaAfiliacion` | fecha ISO | obligatoria |
| SOSALDO | `saldoDisponible` | decimal(15,2) | ≥ 0 |
| SOEMBARG | `valorEmbargos` | decimal(15,2) | ≥ 0 |
| SOMATRIC | `valorMatricula` | decimal(13,0) | ≥ 0; solo relevante para ED |
| SOMONSOL | `montoSolicitado` | decimal(13,0) | puede ser ≤ 0 (da R04) |

**Resultado:** `codigo` (3 caracteres), `montoAprobado` (13,0), `fechaValoracion` (fecha; vacía/`null` si se rechaza; el RPG guarda `0001-01-01`).

**Códigos:** `A00` aprobado total · `A01` aprobado parcial · `R01` motivo no válido · `R02` no cumple antigüedad · `R03` sin saldo · `R04` monto inválido · `R99` solicitud no existe (en el servicio equivale a `GET` de un id inexistente → 404).

## 2. Reglas de negocio (orden de evaluación del RPG)

| # | Regla | Fuente que manda |
| --- | --- | --- |
| R-01 | Si `montoSolicitado ≤ 0` → `R04`, monto 0, sin fecha. Es la primera validación. | RPG + golden (C065, C096, C105) |
| R-02 | Si `motivo` ∉ {`VI`,`ED`} → `R01`, monto 0, sin fecha. `CA` (calamidad) está **inactiva** en el RPG (`srCalamidad` no se invoca, "NO ACTIVAR") y da `R01`. | RPG + golden (C083, C113, C123 CA; C023 SA; C090 VJ; C162 XX) |
| R-03 | Neto = `|saldoDisponible − valorEmbargos|` (valor absoluto). | RPG + golden (ver contradicción C-02) |
| R-04 | Si neto = 0 → `R03`, monto 0, sin fecha. | RPG (sin caso en el golden) |
| R-05 | Máximo = neto × 0,90, **truncado** a entero (pesos). | RPG + golden (ver C-01) |
| R-06 | **VI:** antigüedad en meses = (año radicación − año afiliación)·12 + (mes radicación − mes afiliación), sin considerar el día. Si < 12 → `R02`. Tope = máximo. | RPG + golden (C-04) |
| R-07 | **ED:** no valida antigüedad. Tope = mínimo(máximo, `valorMatricula`). | RPG + golden |
| R-08 | Monto aprobado = mínimo(`montoSolicitado`, tope). `A00` si es igual al solicitado, si no `A01`. | RPG + golden |
| R-09 | Fecha de valoración: si el día del mes de radicación **> 25**, se toma el siguiente día **hábil** (no sábado, no domingo, **no festivo** del calendario `docs/festivos-colombia-2025-2027.csv`); si no, la misma fecha de radicación. | RPG (intención y comentario "NI FESTIVO") + decisión P1; el golden difiere en 5 casos |
| R-10 | En cualquier rechazo (`R01`–`R04`): `montoAprobado` = 0 y `fechaValoracion` vacía. | RPG + golden |
| R-11 | Si hay que buscar el siguiente día hábil en un año que el calendario no cubre, no se calcula: HTTP 422 y no se guarda nada. Solo afecta a solicitudes aprobables radicadas después del día 25. | Decisión del candidato (sin equivalente en el RPG; evita repetir la tabla vencida de C-09) |

Notas de implementación:
- Aritmética con `BigDecimal` (nunca `double`).
- El tope de ED con `valorMatricula = 0` produce monto aprobado 0 con código `A01` (el RPG no lo valida; sin caso en el golden).
- Si `fechaAfiliacion` es posterior a `fechaRadicacion` en VI, los meses son negativos → `R02`.
- Antigüedad con afiliación > radicación en ED no se valida (no aplica).

## 3. Contradicciones entre fuentes

| # | Código (RPG) | Documento funcional | Golden | Decisión | Evidencia |
| --- | --- | --- | --- | --- | --- |
| C-01 | `packed(13:0)` trunca el 90 % | §4: "redondea al peso más cercano" | Trunca | **Manda golden/RPG: truncar.** HALF_UP/HALF_EVEN dan +1 peso en 21 casos. | C001: esperado 98 798 321, redondeo 98 798 322; también C005, C012, C015, C018 |
| C-02 | `%abs(saldo − embargos)` | §3.4: el neto nunca es negativo; sin saldo → `R03` | Aprueba si embargos > saldo (neto = valor absoluto) | **Manda golden/RPG** como comportamiento a replicar; es un defecto heredado (fix de MCH1210 en 2016) → pregunta P2. | C034, C061, C170, C188 → `A00` |
| C-03 | Salta sábado/domingo y la tabla `FES` (solo 2023–2024) | §5: "siguiente día hábil" (no menciona festivos) | **No** salta festivos 2025–2026 | **Se saltan festivos (decisión P1).** El golden refleja una tabla vencida, no la intención; 5 diferencias documentadas en `reports/paridad.md`. | C024, C030, C080, C109, C115 |
| C-04 | Antigüedad por año/mes (ignora el día) | §3.1: "mínimo un año" | 12 meses por año/mes se aprueban aunque falten días | **Manda RPG/golden.** | C014 (afiliación 2025-10-18, radicación 2026-10-17 → `A00`), C018, C078, C132, C134 |
| C-05 | `R04` monto inválido | No existe | Usado en 3 casos | **Manda RPG/golden;** el documento está incompleto. | C065, C096 (monto 0), C105 (−50 000) |
| C-06 | `R99` solicitud no existe | No existe | Sin casos | Se mapea a HTTP 404 en la consulta. | RPG cabecera |
| C-07 | Calamidad (`CA`) inactiva ("pendiente de Jurídica") | §2: "En evaluación" | `R01` | **Manda RPG/golden:** `R01`. | C083, C113, C123 |
| C-08 | Fecha de rechazo `0001-01-01` | — | Vacía | Se normaliza: `null`/vacío en API y en la comparación de paridad. | 13 rechazos |
| C-09 | Tabla de festivos embebida hasta 2024-12-25 | Calendario de referencia 2025–2027 | — | El CSV es la fuente de calendario (P1 = saltar festivos). | `docs/festivos-colombia-2025-2027.csv` (53 fechas) |

## 4. Casos borde (cubiertos por el golden salvo indicación)

- Día 25 vs 26: día 25 → misma fecha (C020, C044, C124…); día 26 → siguiente día hábil (C002, C040, C098…).
- Fin de semana tras día > 25: C069 (sábado → lunes 2025-12-01), C164.
- Antigüedad exactamente 12 meses por año/mes y menos de 12 por días: C014, C018, C078, C132, C134. R02 sin caso en el borde: C041, C052, C181, C184.
- ED: manda la matrícula en 86 casos; manda el 90 % en 6 casos; sin empates exactos.
- Embargos mayores que el saldo: C034, C061, C170, C188.
- **Sin cobertura en el golden (pruebas propias):** `R03` (neto = 0), ED con `valorMatricula = 0`, saldos/embargos con decimales que exigen truncar el 90 %, monto solicitado con decimales (el golden solo trae enteros), festivos 2027 (rango del golden: 2025-02-06 a 2026-11-25), `R99` / `GET` de id inexistente.

## 5. Preguntas para el dueño de negocio

Prioridad para las 3 preguntas al panel:

- **P1 (alta): festivos — DECIDIDA: se saltan.** El RPG documenta "siguiente día hábil (ni sábado, ni domingo, ni festivo)" pero su tabla de festivos termina en 2024; por eso hoy no salta ningún festivo de 2025 en adelante y 5 de los 200 casos del golden lo reflejan. ¿La valoración debe saltar los festivos del calendario 2025–2027 (corrigiendo el defecto) o debe mantenerse el comportamiento actual? *Decisión adoptada:* saltar festivos y documentar las 5 diferencias en `reports/paridad.md`. Si el negocio responde "mantener", basta un adaptador de `CalendarioFestivos` que responda siempre "no es festivo", sin tocar las reglas de dominio, y se logra 200/200. Vaciar el CSV no sirve: el servicio no arranca con un calendario vacío, a propósito.
- **P2 (alta): embargos mayores que el saldo.** El programa usa valor absoluto y aprueba retiros cuando los embargos superan el saldo (el documento dice que debe rechazar con `R03`). ¿Es intencional?
- **P3 (media): antigüedad.** ¿"Mínimo un año" se mide por año/mes calendario (legado) o por fecha cumplida? Hoy un afiliado con 11 meses y 29 días se aprueba.
- Sin pregunta al panel (se decide aquí): truncar vs redondear (manda el golden), `CA` inactiva (`R01`), `R04`/`R99` ausentes en el documento.
- Para después: ¿se activará calendario de festivos con mantenimiento anual? (Con solicitudes que caen fuera del calendario ya se decidió: R-11.)

## 6. Criterios de aceptación (Gherkin)

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Antecedentes:
    Dado el calendario de festivos 2025-2027 cargado

  Escenario: Aprobación total por vivienda
    Dado un afiliado con motivo "VI", afiliación 2006-11-12, radicación 2025-02-08
    Y saldo 22212395.12, embargos 8591500.05 y monto solicitado 1300000
    Cuando simulo el retiro
    Entonces el código es "A00" y el monto aprobado es 1300000
    Y la fecha de valoración es 2025-02-08

  Escenario: Aprobación parcial por tope del 90 % truncado
    Dado un afiliado con motivo "VI", saldo 150847591.79, embargos 41071678.71 y monto solicitado 107668404
    Cuando simulo el retiro
    Entonces el código es "A01" y el monto aprobado es 98798321

  Escenario: Tope por matrícula en educación
    Dado un afiliado con motivo "ED", matrícula 9490000 y monto solicitado 39522000
    Cuando simulo el retiro
    Entonces el código es "A01" y el monto aprobado es 9490000

  Escenario: Embargos mayores que el saldo se tratan con valor absoluto
    Dado un afiliado con motivo "VI", saldo 129823063.35, embargos 214520042.24 y monto solicitado 2612000
    Cuando simulo el retiro
    Entonces el código es "A00" y el monto aprobado es 2612000

  Escenario: Antigüedad insuficiente en vivienda
    Dado un afiliado con motivo "VI" y menos de 12 meses por año y mes entre afiliación y radicación
    Cuando simulo el retiro
    Entonces el código es "R02", el monto aprobado es 0 y no hay fecha de valoración

  Esquema del escenario: Motivos no válidos o inactivos
    Dado un afiliado con motivo "<motivo>"
    Cuando simulo el retiro
    Entonces el código es "R01"
    Ejemplos:
      | motivo |
      | CA     |
      | SA     |
      | XX     |

  Escenario: Monto solicitado inválido tiene prioridad sobre el motivo
    Dado un afiliado con motivo "XX" y monto solicitado -50000
    Cuando simulo el retiro
    Entonces el código es "R04"

  Escenario: Saldo neto cero
    Dado un afiliado con saldo igual a embargos y monto solicitado positivo, motivo "VI"
    Cuando simulo el retiro
    Entonces el código es "R03"

  Escenario: Radicación después del día 25 salta el fin de semana
    Dado una radicación el 2025-11-29 (sábado) aprobada
    Cuando simulo el retiro
    Entonces la fecha de valoración es 2025-12-01

  Esquema del escenario: Radicación después del día 25 salta festivos
    Dado una solicitud aprobada radicada el <radicacion>
    Cuando simulo el retiro
    Entonces la fecha de valoración es <valoracion>
    Ejemplos:
      | radicacion | valoracion | nota |
      | 2026-04-30 | 2026-05-04 | 1 de mayo es festivo; el legado devuelve 2026-05-01 (C024) |
      | 2026-06-26 | 2026-06-30 | 29 de junio es festivo; el legado devuelve 2026-06-29 (C030, C115) |
      | 2025-06-27 | 2025-07-01 | 30 de junio es festivo; el legado devuelve 2025-06-30 (C109) |
      | 2026-10-30 | 2026-11-03 | 2 de noviembre es festivo; el legado devuelve 2026-11-02 (C080) |

  Escenario: Radicación el día 25 se valora el mismo día
    Dado una radicación el día 25 de un mes y aprobada
    Entonces la fecha de valoración es la fecha de radicación

  Escenario: Calendario sin cobertura para la fecha de valoración
    Dado una solicitud aprobable radicada el 2027-12-31
    Cuando simulo el retiro
    Entonces la respuesta es 422 y no se guarda la simulación

  Escenario: Consulta de una simulación inexistente
    Cuando consulto GET /api/v1/retiros-parciales/simulaciones/inexistente
    Entonces la respuesta es 404

  Escenario: Entrada inválida
    Dado una solicitud sin fecha de radicación
    Cuando hago POST /api/v1/retiros-parciales/simulaciones
    Entonces la respuesta es 400 sin detalles internos
```

## 7. Criterios de paridad (R3)

1. Los 200 casos de `golden/casos.csv` se ejecutan contra el dominio y el servicio y se compara código, monto y fecha (fecha vacía = rechazo).
2. Meta: 200/200 en código y monto; en fecha, 195/200 + 5 diferencias esperadas y documentadas (C024, C030, C080, C109, C115) en `reports/paridad.md`: la tabla `FES` del legado termina en 2024 y no salta festivos 2025+. La prueba de paridad las trata como "diferencia conocida" (lista explícita), no las oculta: cualquier otra diferencia sigue fallando.
3. Pruebas propias para las ramas sin cobertura del §4.
