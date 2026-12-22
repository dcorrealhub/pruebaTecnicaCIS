# Especificación — Simulación de retiro parcial de cesantías (RETCES01)

> Versión 1.0 — 22/12/2026. Reglas y datos ficticios, solo para la prueba técnica.

## 1. Objetivo y alcance

Reemplazar el programa RPG `RETCES01` por un microservicio que, ante la misma solicitud, entregue
el mismo código de resultado, monto aprobado y fecha de valoración. Los defectos del legado se conservan
y se reportan como deuda técnica en [reports/paridad.md](../reports/paridad.md).

Fuera de alcance: radicar el retiro real, activar el motivo calamidad, autenticación de usuarios y
migrar las solicitudes históricas de `RETCESPF`.

## 2. Fuentes y precedencia

| Orden | Fuente | Uso |
| --- | --- | --- |
| 1 | `golden/casos.csv` | Comportamiento observable de hoy. Manda donde hay casos. |
| 2 | `legacy/RETCES01.rpgle` | Manda donde los casos no llegan. |
| 3 | `docs/reglas-negocio.md` | Intención del negocio. Sirve para reconocer deuda técnica, no para cambiar el resultado. |

El objetivo es la paridad, por eso manda lo que el sistema hace hoy. Ver
[ADR 0001](../docs/adr/0001-paridad-por-defecto.md). En lo revisado, los casos dorados y el código no se
contradicen entre sí; las diferencias son de ambos contra el documento.

## 3. Reglas de negocio

Se evalúan en este orden y la primera que rechaza termina el proceso.

| Regla | Descripción | Líneas RPG |
| --- | --- | --- |
| RN-01 | Si el monto solicitado es menor o igual a cero, el resultado es `R04`. | 65-68 |
| RN-02 | Si el motivo no es exactamente `VI` o `ED`, el resultado es `R01`. Incluye `CA` y minúsculas. | 71-74 |
| RN-03 | Neto = valor absoluto de (saldo − embargos). Deuda DT-01. | 116 |
| RN-04 | Si el neto es cero, el resultado es `R03`. | 118-121 |
| RN-05 | Máximo = neto × 0,90, **truncado** a pesos enteros. | 123 |
| RN-06 | Solo para `VI`: meses = (año radicación − año afiliación) × 12 + (mes radicación − mes afiliación). El día se ignora. Si es menor que 12, el resultado es `R02`. Deuda DT-02. | 129-136 |
| RN-07 | Para `VI`, el tope es el máximo. | 138 |
| RN-08 | Para `ED`, el tope es el menor entre el máximo y la matrícula. No se valida antigüedad. | 144-149 |
| RN-09 | Monto aprobado = el menor entre lo solicitado y el tope. | 88-91 |
| RN-10 | Si el monto aprobado es igual al solicitado, el resultado es `A00`; si no, `A01`. | 93-97 |
| RN-11 | Si el día de radicación es 25 o anterior, la fecha de valoración es la de radicación, aunque no sea hábil. | 165-167 |
| RN-12 | Si el día es posterior al 25, se valora el siguiente día que no sea sábado, domingo ni festivo **de la tabla del legado** (36 fechas de 2023 y 2024). Deuda DT-03. | 167-175 |
| RN-13 | En todo rechazo el monto aprobado es 0 y no hay fecha de valoración. | 60-62 |

La rutina `srCalamidad` (50% del máximo, líneas 155-157) nunca se invoca y está marcada "NO ACTIVAR".
No se migra.

## 4. Códigos de resultado

| Código | Significado | En el documento | Casos dorados |
| --- | --- | --- | --- |
| A00 | Aprobado por el valor solicitado | Sí | 78 |
| A01 | Aprobado por un valor menor | Sí | 109 |
| R01 | Motivo no válido | Sí | 6 |
| R02 | No cumple antigüedad | Sí | 4 |
| R03 | Sin saldo disponible | Sí | **0** |
| R04 | Monto inválido | **No** | 3 |
| R99 | Solicitud no existe | **No** | **0** |

## 5. Modelo de datos

| Campo del servicio | Campo legado | Tipo legado | Tipo Java | Tipo PostgreSQL |
| --- | --- | --- | --- | --- |
| `id` | `SOIDSOL` | 10A | `UUID` | `UUID` |
| `fechaRadicacion` | `SOFECRAD` | Fecha ISO | `LocalDate` | `DATE` |
| `motivo` | `SOMOTIVO` | 2A | `String` | `VARCHAR(2)` |
| `fechaAfiliacion` | `SOFECAFI` | Fecha ISO | `LocalDate` | `DATE` |
| `saldoDisponible` | `SOSALDO` | 15P 2 | `BigDecimal` | `NUMERIC(15,2)` |
| `valorEmbargos` | `SOEMBARG` | 15P 2 | `BigDecimal` | `NUMERIC(15,2)` |
| `valorMatricula` | `SOMATRIC` | 13P 0 | `BigDecimal` | `NUMERIC(13,0)` |
| `montoSolicitado` | `SOMONSOL` | 13P 0 | `BigDecimal` | `NUMERIC(13,0)` |
| `codigoResultado` | `RSCODRES` | 3A | Enum | `VARCHAR(3)` |
| `montoAprobado` | `RSMONAPR` | 13P 0 | `BigDecimal` | `NUMERIC(13,0)` |
| `fechaValoracion` | `RSFECVAL` | Fecha ISO | `LocalDate`, puede faltar | `DATE NULL` |

- El legado guarda `0001-01-01` cuando no hay fecha; los casos dorados la dejan vacía y el servicio usa `null`.
- El `id` lo genera el servidor como UUID para que no se pueda adivinar por secuencia.
- La solicitud no incluye nombre, documento ni cuenta del afiliado.

## 6. Contrato de la API

| Operación | Respuesta |
| --- | --- |
| `POST /api/v1/retiros-parciales/simulaciones` | `201` con `id` y encabezado `Location`. Ejecuta y guarda la simulación. |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | `200` con la solicitud y el resultado. |
| `GET` con un `id` inexistente | `404` con código `R99`. |
| Entrada mal formada | `400`, no se guarda nada. |

- `R01` a `R04` son resultados de negocio: responden `201` y se guardan, igual que en el legado.
- El comando devuelve solo el identificador; el resultado se lee con la consulta (CQRS).
- Da `400`: campo ausente, fecha inválida o con año fuera de 1 a 9999, motivo que no sea de 1 o 2 letras o
  dígitos, saldo, embargos o matrícula negativos, o cifras que excedan la precisión de la sección 5.
- Un monto solicitado cero o negativo **no** da `400`: debe llegar al dominio y producir `R04`.
- Los errores son genéricos y llevan un identificador de correlación; el detalle queda en el log.

⚠️ **Consideración de seguridad:** el servicio no tiene autenticación, porque la prueba no la pide.
Sería obligatoria antes de exponerlo fuera de un ambiente local.

## 7. Contradicciones entre fuentes

En todas se conserva el comportamiento del legado. El detalle, los casos afectados y la acción sugerida
están en el apartado de deuda técnica de [reports/paridad.md](../reports/paridad.md).

| Id | Tema | Documento | Código y casos | Deuda |
| --- | --- | --- | --- | --- |
| C-01 | Embargo mayor que el saldo | §3.4: rechaza con `R03` | Aprueba, por el valor absoluto agregado en 2016 para evitar una caída | DT-01 |
| C-02 | Antigüedad de vivienda | §3.1: mínimo un año | Resta meses sin mirar el día | DT-02 |
| C-03 | Festivos | §5: siguiente día hábil | Tabla vencida desde 2025: valora en festivos | DT-03 |
| C-04 | Decimales del máximo | §4: redondea al peso más cercano | Trunca | DT-04 |
| C-05 | Calamidad (`CA`) | §2: "En evaluación" | `R01` | DT-07 |
| C-06 | Monto cero o negativo | No lo menciona | `R04` | DT-08 |
| C-07 | Solicitud inexistente | No lo menciona | `R99`, solo en el código | DT-08 |

## 8. Casos borde

La última columna indica si algún caso dorado lo cubre. Los no cubiertos requieren prueba unitaria propia.

| Id | Situación | Resultado esperado | Cubierto |
| --- | --- | --- | --- |
| CB-01 | Saldo igual a embargos | `R03` | No |
| CB-02 | Neto cero y además antigüedad insuficiente | `R03`, se evalúa antes que `R02` | No |
| CB-03 | Monto cero y además motivo inválido | `R04`, se evalúa antes que `R01` | No |
| CB-04 | Educación con matrícula cero | `A01` con monto 0 | No |
| CB-05 | Neto tan pequeño que el máximo trunca a cero (por ejemplo, 1,00) | `A01` con monto 0 | No |
| CB-06 | Diferencia de 11 meses calendario | `R02` | No |
| CB-07 | Diferencia de 12 meses sin completar el año | Cumple | C014 |
| CB-08 | Educación con menos de 12 meses de afiliación | No se rechaza | No |
| CB-09 | Radicación el día 25 | Mismo día | C124 |
| CB-10 | Radicación en fin de semana, día 25 o anterior | Mismo día | C003 |
| CB-11 | Siguiente día en fin de semana | Pasa al lunes | C069 |
| CB-12 | Festivos seguidos de fin de semana en 2024 | Salta todos | No |
| CB-13 | Afiliación posterior a la radicación, vivienda | `R02` | No |
| CB-14 | Monto solicitado exactamente igual al tope | `A00` | No |
| CB-15 | Embargo mayor que el saldo | Aprueba sobre el valor absoluto | C034 |
| CB-16 | Siguiente día es festivo, de 2025 en adelante | Lo toma como hábil | C024 |

Los casos dorados no cubren fechas de 2023 y 2024 ni esperan `R03` o `R99`. Por eso, la coincidencia
con ellos no prueba esas reglas.

## 9. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Escenario: Paridad con el legado
    Dados los 200 casos de "golden/casos.csv"
    Cuando se simula cada solicitud
    Entonces los 200 coinciden en código, monto y fecha
    Y cualquier diferencia hace fallar la prueba
    Y el resultado queda registrado en "reports/paridad.md"

  Esquema del escenario: Rechazos (RN-01, RN-02, RN-04)
    Dada una solicitud con motivo "<motivo>", saldo <saldo>, embargos <embargos> y monto <monto>
    Cuando se simula
    Entonces el código es "<codigo>"
    Y el monto aprobado es 0
    Y no hay fecha de valoración

    Ejemplos:
      | motivo | saldo   | embargos | monto  | codigo |
      | VI     | 1000000 | 0        | 0      | R04    |
      | XX     | 1000000 | 0        | 0      | R04    |
      | CA     | 1000000 | 0        | 100000 | R01    |
      | VI     | 1000000 | 1000000  | 100000 | R03    |

  Escenario: Embargo mayor que el saldo, deuda DT-01 (RN-03, caso C034)
    Dada una solicitud "VI" con saldo 129823063.35, embargos 214520042.24 y monto 2612000
    Y el afiliado cumple la antigüedad
    Cuando se simula
    Entonces el código es "A00"
    Y el monto aprobado es 2612000

  Escenario: El máximo se trunca (RN-05, caso C005)
    Dada una solicitud "VI" con saldo 8805359.41, embargos 3094261.94 y monto 6852586
    Y el afiliado cumple la antigüedad
    Cuando se simula
    Entonces el código es "A01"
    Y el monto aprobado es 5139987

  Esquema del escenario: Antigüedad de vivienda por meses, deuda DT-02 (RN-06)
    Dada una solicitud "VI" con saldo suficiente
    Y afiliación <afiliacion> y radicación <radicacion>
    Cuando se simula
    Entonces el código es "<codigo>"

    Ejemplos:
      | afiliacion | radicacion | codigo |
      | 2025-10-18 | 2026-10-17 | A00    |
      | 2025-01-31 | 2026-01-01 | A00    |
      | 2025-02-01 | 2026-01-31 | R02    |

  Esquema del escenario: Tope de educación (RN-08)
    Dada una solicitud "ED" con saldo <saldo>, sin embargos, matrícula <matricula> y monto <monto>
    Cuando se simula
    Entonces el código es "<codigo>"
    Y el monto aprobado es <aprobado>

    Ejemplos:
      | saldo       | matricula | monto    | codigo | aprobado |
      | 58800732.87 | 19593000  | 57727361 | A01    | 19593000 |
      | 4420367.31  | 10974000  | 8431559  | A01    | 3978330  |
      | 5000000.00  | 0         | 100000   | A01    | 0        |

  Esquema del escenario: Fecha de valoración (RN-11, RN-12)
    Dada una solicitud aprobable radicada el <radicacion>
    Cuando se simula
    Entonces la fecha de valoración es <valoracion>

    Ejemplos:
      | radicacion | valoracion |
      | 2026-09-25 | 2026-09-25 |
      | 2025-02-08 | 2025-02-08 |
      | 2025-11-29 | 2025-12-01 |
      | 2026-04-30 | 2026-05-01 |
      | 2024-03-27 | 2024-04-01 |

  Escenario: Consultar una simulación guardada
    Dada una simulación registrada
    Cuando se consulta por su id
    Entonces la respuesta es 200 con la solicitud y su resultado

  Escenario: Consultar una simulación inexistente
    Cuando se consulta un id que no existe
    Entonces la respuesta es 404 con código "R99"

  Escenario: Entrada mal formada
    Cuando se envía una solicitud sin fecha de radicación
    Entonces la respuesta es 400
    Y no se guarda ninguna simulación
```

## 10. Preguntas para el dueño de negocio

Se pueden hacer hasta 3 al panel. No bloquean la construcción: el servicio conserva el legado y las
respuestas sirven para priorizar la deuda técnica.

1. **Embargo mayor que el saldo (DT-01).** ¿Debe rechazarse con `R03`, como dice el documento, y hay
   retiros ya aprobados por esta causa que revisar?
2. **Antigüedad (DT-02).** ¿"Mínimo un año" significa el año exacto cumplido o 12 meses calendario, como
   calcula hoy el sistema?
3. **Días hábiles (DT-03 y DT-06).** ¿Toda valoración debe caer en día hábil, incluidas las solicitudes
   radicadas hasta el día 25, y con qué calendario oficial?
