# Especificación: simulación de retiro parcial de cesantías

Modernización del programa RPG `RETCES01` al microservicio `retiros-parciales`.

| | |
| --- | --- |
| Estado | Borrador para revisión |
| Fecha | 2026-12-28 |
| Fuentes | `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv`, `golden/casos.csv` |

## 1. Resumen

El servicio recibe una solicitud y devuelve un código de resultado, el monto aprobado y la fecha de valoración.

El legado reproduce los 200 casos dorados, pero contradice el documento funcional en cuatro puntos. En esos cuatro puntos este servicio **sigue el documento funcional**. Por eso el resultado esperado es de **167 coincidencias y 33 diferencias**, todas identificadas en la sección 7.

**Fuera de alcance:** activar calamidad doméstica (`CA`), radicar la solicitud formal, autenticación y migración de solicitudes históricas.

## 2. Qué fuente manda

1. Las decisiones de la sección 3.
2. `docs/reglas-negocio.md`, porque expresa la intención del negocio.
3. `legacy/RETCES01.rpgle`, donde el documento no dice nada: orden de validaciones, R04, R99.
4. `golden/casos.csv`, que muestra lo que hace hoy el legado, no necesariamente lo correcto. Este archivo no se modifica.

## 3. Decisiones

D1 a D3 las tomó el responsable del desarrollo. No consta que el panel las haya confirmado.

| ID | Tema | Legado | Decisión | Motivo |
| --- | --- | --- | --- | --- |
| D1 | Embargo mayor que el saldo | `%abs` convierte la deuda en saldo positivo y puede aprobar | Rechazar con R03 | Documento, 3.4 |
| D2 | Redondeo del máximo | Trunca | Al peso más cercano (`HALF_UP`) | Documento, sección 4 |
| D3 | Antigüedad de un año | Resta meses calendario, sin mirar el día | Aniversario exacto | El documento dice "mínimo un año" sin precisar cómo contarlo |
| D4 | Festivos | Tabla de 2023-2024, vencida | Calendario de referencia 2025-2027 | El documento exige día hábil. Supuesto informado al responsable |

## 4. Reglas de negocio

Se evalúan en este orden. **El primer rechazo termina la evaluación.**

| Regla | Definición |
| --- | --- |
| RN-01 | Si `montoSolicitado ≤ 0`, el resultado es **R04**. |
| RN-02 | Si el motivo no es exactamente `VI` o `ED`, el resultado es **R01**. Incluye `CA`. |
| RN-03 | `neto = saldoDisponible − valorEmbargos`. Si `neto ≤ 0`, el resultado es **R03**, para `VI` y `ED`. |
| RN-04 | `maximo = neto × 0,90`, redondeado a pesos con `HALF_UP`. |
| RN-05 | Para `VI`, si `fechaRadicacion < fechaAfiliacion + 1 año`, el resultado es **R02**. El día del aniversario ya cumple. |
| RN-06 | Para `VI`, `tope = maximo`. |
| RN-07 | Para `ED`, `tope = menor(maximo, valorMatricula)`. No exige antigüedad. |
| RN-08 | `montoAprobado = menor(montoSolicitado, tope)`. Si equivale a lo solicitado, el resultado es **A00**; si es menor, **A01**. |
| RN-09 | Si el día de radicación es 25 o anterior, la fecha de valoración es la de radicación, aunque no sea hábil. |
| RN-10 | Si el día es posterior al 25, la fecha de valoración es el primer día hábil **después** de la radicación. No son hábiles los sábados, los domingos ni los festivos. |
| RN-11 | En todo rechazo, `montoAprobado = 0` y no hay fecha de valoración. |

**Afiliación un 29 de febrero:** en un año no bisiesto, el aniversario es el 28 de febrero.

### Códigos de resultado

| Código | Significado |
| --- | --- |
| A00 | Aprobado por el valor solicitado |
| A01 | Aprobado por un valor menor al solicitado |
| R01 | Motivo no válido |
| R02 | No cumple antigüedad |
| R03 | Sin saldo disponible |
| R04 | Monto inválido |
| R99 | La simulación consultada no existe (solo en la consulta) |

## 5. Modelo de datos

| Campo de la API | Campo legado | Tipo | Obligatorio |
| --- | --- | --- | --- |
| `fechaRadicacion` | `SOFECRAD` | Fecha ISO | Sí |
| `motivo` | `SOMOTIVO` | Texto de 1 o 2 caracteres | Sí |
| `fechaAfiliacion` | `SOFECAFI` | Fecha ISO | Sí |
| `saldoDisponible` | `SOSALDO` | Decimal (15,2), ≥ 0 | Sí |
| `valorEmbargos` | `SOEMBARG` | Decimal (15,2), ≥ 0 | Sí |
| `valorMatricula` | `SOMATRIC` | Entero de hasta 13 dígitos, ≥ 0 | Solo para `ED`; en otro caso vale 0 |
| `montoSolicitado` | `SOMONSOL` | Entero de hasta 13 dígitos, con signo | Sí |
| `id` | `SOIDSOL` | UUID generado por el servicio | Salida |
| `codigoResultado` | `RSCODRES` | Texto de 3 caracteres | Salida |
| `montoAprobado` | `RSMONAPR` | Entero de hasta 13 dígitos | Salida |
| `fechaValoracion` | `RSFECVAL` | Fecha ISO o `null` | Salida |

- Los valores monetarios usan `BigDecimal`, nunca `double` ni `float`.
- El legado guarda `0001-01-01` como fecha en los rechazos y el CSV la deja vacía. La API devuelve `null`.
- Se guarda cada simulación evaluada, también las rechazadas, con su entrada y su resultado.
- La base de datos registra en `creado_en` el momento en que se guarda cada simulación. Es un dato de auditoría: el cliente no lo envía y la API no lo devuelve.

## 6. Contrato de la API

Los detalles HTTP de esta sección son una **propuesta de diseño**: ni el legado ni el README los definen.

### Crear una simulación (comando)

`POST /api/v1/retiros-parciales/simulaciones`

```json
{
  "fechaRadicacion": "2025-09-24",
  "motivo": "VI",
  "fechaAfiliacion": "2009-03-28",
  "saldoDisponible": 150847591.79,
  "valorEmbargos": 41071678.71,
  "valorMatricula": 0,
  "montoSolicitado": 107668404
}
```

Respuesta `201 Created`, con encabezado `Location`:

```json
{
  "id": "3f0c5c1e-6a55-4a0e-9a57-0d5c3a1f7b11",
  "codigoResultado": "A01",
  "montoAprobado": 98798322,
  "fechaValoracion": "2025-09-24"
}
```

### Consultar una simulación (consulta)

`GET /api/v1/retiros-parciales/simulaciones/{id}` responde `200 OK` con los datos de entrada y el resultado.

### Estados HTTP

| Situación | Estado |
| --- | --- |
| Simulación evaluada, aprobada o rechazada (A00, A01, R01 a R04) | 201 |
| Campo obligatorio ausente, tipo o formato inválido, o valor fuera de rango | 400 |
| `id` con formato distinto de UUID | 400 |
| Simulación inexistente, con código R99 | 404 |
| Se necesita el calendario de un año sin festivos cargados | 422 |

- Los errores usan `application/problem+json` y no exponen detalles internos.
- **Un monto ≤ 0 o un motivo desconocido no son errores 400.** Llegan al dominio y producen R04 o R01.
- El `POST` no es idempotente: cada llamada crea una simulación.

### Restricciones de diseño

- El dominio no depende de Spring, JDBC ni HTTP. El calendario y el repositorio se usan mediante puertos.
- El comando y la consulta tienen handlers separados.

## 7. Diferencias esperadas frente al legado

| Causa | Casos | Cantidad |
| --- | --- | --- |
| D1, embargos | C034, C061, C170, C188 | 4 |
| D2, redondeo | Los 19 de la tabla marcados con D2 | 19 |
| D3, antigüedad | C014, C018, C078, C132, C134 | 5 |
| D4, festivos | C024, C030, C080, C109, C115 | 5 |
| **Total** | | **33** |

C018 y C078 también diferirían por redondeo, pero ahora terminan en R02 y se cuentan solo en D3.

Cada resultado se lee como código / monto / fecha de valoración.

| Caso | Causa | Legado | Nuevo servicio |
| --- | --- | --- | --- |
| C034 | D1 | A00 / 2612000 / 2025-08-08 | R03 / 0 / — |
| C061 | D1 | A00 / 6877000 / 2026-06-19 | R03 / 0 / — |
| C170 | D1 | A00 / 1420000 / 2026-02-17 | R03 / 0 / — |
| C188 | D1 | A00 / 4311000 / 2026-09-01 | R03 / 0 / — |
| C001 | D2 | A01 / 98798321 / 2025-09-24 | A01 / 98798322 / 2025-09-24 |
| C005 | D2 | A01 / 5139987 / 2025-10-09 | A01 / 5139988 / 2025-10-09 |
| C012 | D2 | A01 / 39414345 / 2026-01-22 | A01 / 39414346 / 2026-01-22 |
| C015 | D2 | A01 / 3978330 / 2025-10-11 | A01 / 3978331 / 2025-10-11 |
| C043 | D2 | A01 / 76582602 / 2026-11-14 | A01 / 76582603 / 2026-11-14 |
| C051 | D2 | A01 / 41696206 / 2025-10-05 | A01 / 41696207 / 2025-10-05 |
| C055 | D2 | A01 / 89612939 / 2026-10-12 | A01 / 89612940 / 2026-10-12 |
| C064 | D2 | A01 / 136492390 / 2026-10-09 | A01 / 136492391 / 2026-10-09 |
| C066 | D2 | A01 / 29162195 / 2026-09-17 | A01 / 29162196 / 2026-09-17 |
| C082 | D2 | A01 / 6928110 / 2026-01-02 | A01 / 6928111 / 2026-01-02 |
| C086 | D2 | A01 / 48343203 / 2026-10-07 | A01 / 48343204 / 2026-10-07 |
| C094 | D2 | A01 / 101499305 / 2026-04-23 | A01 / 101499306 / 2026-04-23 |
| C099 | D2 | A01 / 161634806 / 2026-10-06 | A01 / 161634807 / 2026-10-06 |
| C122 | D2 | A01 / 4935970 / 2026-02-10 | A01 / 4935971 / 2026-02-10 |
| C128 | D2 | A01 / 140167521 / 2025-06-10 | A01 / 140167522 / 2025-06-10 |
| C140 | D2 | A01 / 3223370 / 2025-12-05 | A01 / 3223371 / 2025-12-05 |
| C165 | D2 | A01 / 58027032 / 2025-04-21 | A01 / 58027033 / 2025-04-21 |
| C195 | D2 | A01 / 82224126 / 2026-04-01 | A01 / 82224127 / 2026-04-01 |
| C197 | D2 | A01 / 111332980 / 2025-06-25 | A01 / 111332981 / 2025-06-25 |
| C014 | D3 | A00 / 5466000 / 2026-10-17 | R02 / 0 / — |
| C018 | D3 | A01 / 13480528 / 2025-05-09 | R02 / 0 / — |
| C078 | D3 | A01 / 33013297 / 2026-10-14 | R02 / 0 / — |
| C132 | D3 | A01 / 26336675 / 2025-12-03 | R02 / 0 / — |
| C134 | D3 | A00 / 23544000 / 2026-06-15 | R02 / 0 / — |
| C024 | D4 | A01 / 7755000 / 2026-05-01 | A01 / 7755000 / 2026-05-04 |
| C030 | D4 | A00 / 31824000 / 2026-06-29 | A00 / 31824000 / 2026-06-30 |
| C080 | D4 | A01 / 17963000 / 2026-11-02 | A01 / 17963000 / 2026-11-03 |
| C109 | D4 | A00 / 48942000 / 2025-06-30 | A00 / 48942000 / 2025-07-01 |
| C115 | D4 | A01 / 2559000 / 2026-06-29 | A01 / 2559000 / 2026-06-30 |

Un guion indica que no hay fecha de valoración.

## 8. Casos borde

Los casos dorados no cubren estas situaciones, así que necesitan pruebas unitarias propias.

| Situación | Resultado esperado |
| --- | --- |
| Embargo igual al saldo | R03 |
| Embargo mayor que el saldo, motivo `ED` | R03 |
| Monto ≤ 0 y motivo inválido a la vez | R04 |
| `VI` sin saldo y sin antigüedad | R03 |
| `VI` un día antes del aniversario / el mismo día | R02 / continúa la evaluación |
| Motivo en minúsculas (`vi`) | R01 |
| Máximo terminado exactamente en ,50 | Sube al peso siguiente |
| Monto solicitado igual al tope | A00 |
| `ED` con matrícula 0 | A01 con monto 0, como en el legado (ver P1) |
| `ED` con afiliación posterior a la radicación | Continúa la evaluación, como en el legado (ver P4) |
| Neto tan pequeño que el máximo redondea a 0, por ejemplo 0,55 | A01 con monto 0, como en el legado (ver P5) |
| JSON con un campo repetido, texto sobrante o una fecha que no es texto ISO | 400 |
| Radicación el 2026-12-31 | Valoración el 2027-01-04 |
| Radicación el 2027-12-31 | 422: no hay festivos de 2028 |

## 9. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Escenario: Aprobación parcial con redondeo al peso más cercano (C001)
    Dada una solicitud "VI" radicada el "2025-09-24" con afiliación "2009-03-28"
    Y un saldo de 150847591.79 con embargos de 41071678.71
    Cuando se simula un retiro de 107668404
    Entonces el código es "A01"
    Y el monto aprobado es 98798322
    Y la fecha de valoración es "2025-09-24"

  Escenario: Embargo superior al saldo (C034)
    Dada una solicitud "VI" radicada el "2025-08-08" con afiliación "2022-09-02"
    Y un saldo de 129823063.35 con embargos de 214520042.24
    Cuando se simula un retiro de 2612000
    Entonces el código es "R03"
    Y el monto aprobado es 0
    Y no hay fecha de valoración

  Esquema del escenario: Antigüedad por aniversario exacto
    Dada una solicitud "VI" radicada el "<radicacion>" con afiliación "<afiliacion>"
    Y un saldo de 10000000.00 con embargos de 0.00
    Cuando se simula un retiro de 1000000
    Entonces el código es "<codigo>"

    Ejemplos:
      | afiliacion | radicacion | codigo |
      | 2024-12-10 | 2025-12-09 | R02    |
      | 2024-12-10 | 2025-12-10 | A00    |
      | 2024-02-29 | 2025-02-27 | R02    |
      | 2024-02-29 | 2025-02-28 | A00    |

  Escenario: Educación limitada por la matrícula y valoración tras un festivo (C024)
    Dada una solicitud "ED" radicada el "2026-04-30" con afiliación "2020-11-07"
    Y un saldo de 123024534.00 con embargos de 0.00
    Y una matrícula certificada de 7755000
    Cuando se simula un retiro de 121672641
    Entonces el código es "A01"
    Y el monto aprobado es 7755000
    Y la fecha de valoración es "2026-05-04"

  Esquema del escenario: Fecha de valoración según el día de corte
    Dada una solicitud aprobable radicada el "<radicacion>"
    Cuando se simula el retiro
    Entonces la fecha de valoración es "<valoracion>"

    Ejemplos:
      | radicacion | valoracion |
      | 2026-07-25 | 2026-07-25 |
      | 2026-07-26 | 2026-07-27 |
      | 2026-06-26 | 2026-06-30 |

  Esquema del escenario: Rechazos de entrada evaluados por el dominio
    Dada una solicitud con motivo "<motivo>"
    Cuando se simula un retiro de <monto>
    Entonces la respuesta HTTP es 201
    Y el código es "<codigo>"
    Y el monto aprobado es 0

    Ejemplos:
      | motivo | monto   | codigo |
      | VI     | 0       | R04    |
      | VI     | -50000  | R04    |
      | CA     | 1000000 | R01    |
      | XX     | 0       | R04    |

  Escenario: Consulta de una simulación existente
    Dada una simulación creada previamente
    Cuando se consulta por su id
    Entonces la respuesta HTTP es 200
    Y contiene los mismos datos y el mismo resultado

  Escenario: Consulta de una simulación inexistente
    Cuando se consulta un UUID que no existe
    Entonces la respuesta HTTP es 404
    Y el código es "R99"

  Escenario: Paridad controlada contra los casos dorados
    Dados los 200 casos de "golden/casos.csv"
    Cuando se ejecutan contra el dominio con el calendario 2025-2027
    Entonces 167 casos coinciden en código, monto y fecha
    Y los otros 33 producen el resultado indicado en la sección 7
    Y cualquier otra diferencia hace fallar la prueba
```

La prueba de paridad se ejecuta dentro de `mvn verify`, para que también proteja el pipeline.

## 10. Preguntas para el dueño de negocio

| ID | Pregunta | Mientras no haya respuesta |
| --- | --- | --- |
| P1 | ¿Una solicitud `ED` con matrícula 0 debe aprobarse por 0 o rechazarse? | Se conserva el legado: A01 con monto 0 |
| P2 | ¿Quién mantiene el calendario de festivos después de 2027? | El servicio responde 422 y no calcula una fecha dudosa |
| P3 | ¿Jurídica ya emitió concepto sobre calamidad doméstica? | `CA` se rechaza con R01 |
| P4 | ¿Una afiliación posterior a la radicación debe rechazarse? ¿Con qué código? | Se conserva el legado: en `VI` da R02 por antigüedad y en `ED` no se valida |
| P5 | Si el saldo neto es de centavos y el máximo redondea a 0, ¿debe aprobarse por 0 o rechazarse con R03? | Se conserva el legado: A01 con monto 0 |
