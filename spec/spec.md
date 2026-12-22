# Especificación: simulación de retiro parcial de cesantías (RETCES01)

> **Estado:** Aprobado
> **Depende de:** ninguna
> **Fecha:** 2026-12-22
> **Objetivo:** Definir el servicio que reemplaza a `RETCES01` con paridad funcional demostrada contra los 200 casos dorados.

Todos los datos son sintéticos. La marca **Pendiente del panel** señala una regla vigente en esta spec que el dueño de negocio aún no confirma.

## 1. Alcance y precedencia de fuentes

El servicio recibe una solicitud de retiro parcial y devuelve un código de resultado, el monto aprobado y la fecha de valoración.

**Incluye:** reglas de negocio, contrato REST, persistencia y criterios de aceptación.

**No incluye:**

- Pasos de construcción. Se definen en el Reto 3.
- Retiro por calamidad doméstica (`CA`), pendiente de Jurídica según el código legado.
- Auditoría de simulaciones. Pertenece al PR que se revisa en el Reto 4.
- Autenticación y autorización. Ningún archivo del repositorio las define. El riesgo se acepta solo para esta prueba en el [ADR 0002](../docs/adr/0002-sin-control-de-acceso-en-la-prueba.md).

Orden de precedencia cuando las fuentes se contradicen:

1. `golden/casos.csv` y `legacy/RETCES01.rpgle`: describen el comportamiento real. Coinciden entre sí en los 200 casos.
2. `docs/reglas-negocio.md`: última revisión en 2016 e incompleto. Sirve para conocer la intención del negocio.

**Excepción:** los defectos D1 y D2 (sección 5) se corrigen aunque los casos dorados los reproduzcan. La justificación está en [ADR 0001](../docs/adr/0001-fuente-de-verdad-y-defectos-del-legado.md).

## 2. Modelo de datos

### Entrada

| Campo legado | Tipo legado | Nombre de dominio | Tipo destino |
| --- | --- | --- | --- |
| `SOIDSOL` | 10A | `id` | `UUID` generado por el servicio; no llega en la petición |
| `SOFECRAD` | L (ISO) | `fechaRadicacion` | `LocalDate` |
| `SOMOTIVO` | 2A | `motivo` | Texto; valores admitidos `VI` y `ED` |
| `SOFECAFI` | L (ISO) | `fechaAfiliacion` | `LocalDate` |
| `SOSALDO` | 15P 2 | `saldoDisponible` | `BigDecimal`, 2 decimales |
| `SOEMBARG` | 15P 2 | `valorEmbargos` | `BigDecimal`, 2 decimales |
| `SOMATRIC` | 13P 0 | `valorMatricula` | `BigDecimal`, sin decimales |
| `SOMONSOL` | 13P 0 | `montoSolicitado` | `BigDecimal`, sin decimales |

### Salida

| Campo legado | Tipo legado | Nombre de dominio | Tipo destino |
| --- | --- | --- | --- |
| `RSCODRES` | 3A | `codigoResultado` | Enumeración (sección 4) |
| `RSMONAPR` | 13P 0 | `montoAprobado` | `BigDecimal`, sin decimales |
| `RSFECVAL` | L (ISO) | `fechaValoracion` | `LocalDate`, opcional |

Nunca se usan `double` ni `float` para dinero.

### Validación estructural

Estas reglas son nuevas y no existen en el legado. Una entrada que las incumple responde HTTP 400, no produce código de resultado y no se guarda:

- Un campo falta, tiene un formato inválido o excede la precisión de la tabla.
- `saldoDisponible`, `valorEmbargos` o `valorMatricula` es negativo. El legado no lo valida: una matrícula negativa aprobaría un monto negativo.
- `motivo` está ausente, vacío o no tiene exactamente 2 caracteres.
- `motivo` son dos espacios: equivale a vacío en un campo 2A.
- `motivo` contiene caracteres de control o que PostgreSQL no puede guardar.
- Un monto llega entre comillas: `"1000"` no es un número JSON.
- Una fecha no tiene el formato `AAAA-MM-DD`: incluye hora, llega como número o su año no tiene 4 dígitos.

**No** son errores 400:

- `montoSolicitado` menor o igual a 0: devuelve R04.
- `motivo` de 2 caracteres distinto de `VI` y `ED`, incluido `vi`: devuelve R01.

### Persistencia

Cada `POST` con respuesta 201 crea un registro nuevo, también cuando el resultado es un rechazo. La migración es `V2__simulacion_retiro.sql` y crea la tabla `simulacion_retiro`:

| Columna | Tipo | Nulo |
| --- | --- | --- |
| `id` | `uuid`, clave primaria | No |
| `fecha_radicacion` | `date` | No |
| `motivo` | `varchar(2)` | No |
| `fecha_afiliacion` | `date` | No |
| `saldo_disponible` | `numeric(15,2)` | No |
| `valor_embargos` | `numeric(15,2)` | No |
| `valor_matricula` | `numeric(13,0)` | No |
| `monto_solicitado` | `numeric(13,0)` | No |
| `codigo_resultado` | `varchar(3)` | No |
| `monto_aprobado` | `numeric(13,0)` | No |
| `fecha_valoracion` | `date` | Sí, solo en rechazos |
| `creado_en` | `timestamp with time zone` | No |

## 3. Reglas de negocio

Las reglas se evalúan en este orden. La primera que rechaza termina la evaluación.

| ID | Regla | Origen |
| --- | --- | --- |
| RN-01 | Si `montoSolicitado` <= 0, el resultado es **R04**. | Proceso principal |
| RN-02 | Si `motivo` no es exactamente `VI` ni `ED`, el resultado es **R01**. Distingue mayúsculas. `CA` también se rechaza. | Proceso principal |
| RN-03 | `neto = saldoDisponible − valorEmbargos`. Si `neto` <= 0, el resultado es **R03**. **Pendiente del panel** (pregunta 1). | `srNeto`, corregida (D1) |
| RN-04 | `maximo = neto × 0,90`, **truncado** al peso. **Pendiente del panel** (pregunta 2). | `srNeto` |
| RN-05 | Solo `VI`: `meses = (año rad. − año afil.) × 12 + (mes rad. − mes afil.)`. El día no cuenta. Si `meses` < 12, el resultado es **R02**. El tope es `maximo`. Antigüedad por meses: **pendiente del panel** (pregunta 3). | `srVivienda` |
| RN-06 | Solo `ED`: el tope es el menor valor entre `maximo` y `valorMatricula`. No se exige antigüedad. | `srEducacion` |
| RN-07 | `montoAprobado` es el menor valor entre `montoSolicitado` y el tope. Si es igual a `montoSolicitado`, el resultado es **A00**; si es menor, **A01**. | Proceso principal |
| RN-08 | Si el día de `fechaRadicacion` es mayor que 25, `fechaValoracion` es el siguiente día hábil. Si no, es la misma `fechaRadicacion`, aunque no sea hábil. | `srFecVal`, calendario corregido (D2) |
| RN-09 | Todo rechazo lleva `montoAprobado = 0` y no lleva `fechaValoracion`. El legado graba `0001-01-01`; los casos dorados lo muestran vacío. | Proceso principal |

**Día hábil:** no es sábado, ni domingo, ni festivo de `docs/festivos-colombia-2025-2027.csv`.

**Consecuencia del orden:** una solicitud VI sin antigüedad y sin saldo devuelve R03, no R02.

## 4. Códigos de resultado y contrato REST

### Códigos

| Código | Significado | En el documento funcional |
| --- | --- | --- |
| A00 | Aprobado por el valor solicitado | Sí |
| A01 | Aprobado por un valor menor al solicitado | Sí |
| R01 | Motivo no válido | Sí |
| R02 | No cumple antigüedad | Sí |
| R03 | Sin saldo disponible | Sí |
| R04 | Monto solicitado inválido | No |
| R99 | La solicitud no existe | No |

En el legado, R99 ocurre al buscar la solicitud por ID. En el servicio, la solicitud llega en el cuerpo del `POST`. Por eso R99 solo aplica a la consulta.

### Operaciones

El README define las rutas. Los códigos HTTP y el formato JSON son decisiones de esta spec.

| Operación | Situación | Respuesta | Se guarda |
| --- | --- | --- | --- |
| `POST /api/v1/retiros-parciales/simulaciones` | Aprobación o rechazo R01 a R04 | 201 con el resultado | Sí |
| `POST /api/v1/retiros-parciales/simulaciones` | Entrada inválida | 400 | No |
| `POST /api/v1/retiros-parciales/simulaciones` | Falta el calendario de festivos necesario | 422 | No |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | Existe | 200 con el resultado | No aplica |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | No existe | 404 con código R99 | No aplica |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | `id` no es un UUID | 400 | No aplica |

Petición del `POST`, con los datos de C001:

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

Resultado, igual en el `POST` y en el `GET`:

```json
{
  "id": "3f0c1c52-6c1e-4b0e-9d55-0a4f6f0f7a11",
  "codigoResultado": "A01",
  "montoAprobado": 98798321,
  "fechaValoracion": "2025-09-24"
}
```

En los rechazos, `montoAprobado` es 0 y `fechaValoracion` es `null`.

Los errores 400, 404 y 422 usan `ProblemDetail` de Spring. El 404 agrega la propiedad `codigoResultado` con valor `R99`.

## 5. Contradicciones entre fuentes

| ID | Contradicción | Evidencia | Casos afectados | Fuente que manda | Razón | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| D1 | El documento exige R03 cuando no queda saldo. El legado aprueba sobre el valor absoluto del neto. | `reglas-negocio.md` 3.4; `srNeto`, `%abs(SOSALDO - SOEMBARG)` | C034, C061, C170, C188 | **Documento** | El `%ABS` se agregó en 2016 para evitar la caída MCH1210, no por una regla. Aprueba dinero que el afiliado no tiene. | **Pendiente del panel** |
| D2 | El documento exige el siguiente día hábil. La tabla de festivos del legado solo cubre 2023 y 2024. | `reglas-negocio.md` 5; `**CTDATA FES`; `festivos-colombia-2025-2027.csv` | C024, C030, C080, C109, C115 | **Documento y CSV de festivos** | La regla es la misma; los datos del legado están vencidos. | Decidido |
| D3 | El documento redondea al peso más cercano. El legado trunca. | `reglas-negocio.md` 4; `wMaxRet packed(13:0)` asignado sin redondeo | C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197 | **Legado** | Es el comportamiento vigente y los casos dorados lo confirman. | **Pendiente del panel** |
| D4 | El documento exige mínimo un año. El legado resta meses e ignora el día. | `reglas-negocio.md` 3.1; `srVivienda`, cálculo de `wMeses` | C014, C018, C078, C132, C134 | **Legado** | Es el comportamiento vigente y los casos dorados lo confirman. | **Pendiente del panel** |
| D5 | El documento lista CA «en evaluación». El legado la rechaza. | `reglas-negocio.md` 2; `srCalamidad` nunca se invoca | C083, C113, C123 | **Legado** | El código dice «NO ACTIVAR» hasta el concepto de Jurídica. No se migra `srCalamidad`. | Decidido |
| D6 | El documento no menciona R04 ni R99. | `reglas-negocio.md` 6; encabezado de `RETCES01.rpgle` | C065, C096, C105 (R04). R99 no tiene casos. | **Legado** | El documento está incompleto. | Decidido |

En D1 y D2 los casos afectados son los que difieren del legado. En D3 y D4 son los que cambiarían si mandara el documento. En D5 y D6 son los que evidencian la regla.

## 6. Casos borde

| Caso | Comportamiento | Caso dorado |
| --- | --- | --- |
| Radicación el día 25 | Valora el mismo día | C020 |
| Radicación el día 26 | Valora el siguiente día hábil | C002 |
| Radicación en día no hábil, hasta el día 25 | Valora el mismo día | C006 (festivo) |
| Radicación en sábado después del 25 | Valora el siguiente día hábil | C069 |
| Viernes seguido de lunes festivo | Valora el martes | C080 |
| Fin de año | Salta el 1 de enero | Ninguno |
| Embargos iguales al saldo, incluido saldo 0 | R03 | Ninguno |
| Embargos mayores que el saldo | R03 | C034, con salida distinta (D1) |
| Neto positivo cuyo máximo trunca a 0 | A01 con monto 0, como el legado | Ninguno |
| ED con matrícula en 0 | A01 con monto 0, como el legado | Ninguno |
| Varias violaciones a la vez | Gana la primera según el orden de la sección 3 | Ninguno |
| El cálculo de día hábil necesita un año fuera de 2025-2027 | Error explícito (HTTP 422), sin guardar. Nunca se valora sin calendario, para no repetir D2 | Ninguno |

Ningún caso dorado espera R03. Ese código solo queda cubierto por pruebas propias.

## 7. Criterios de aceptación

En las tablas, `-` significa sin fecha de valoración. Los identificadores `C###` son filas de `golden/casos.csv`. Los identificadores `P##` son casos propios.

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Esquema del escenario: Resultado de la simulación
    Dada una solicitud radicada el <radicacion> por motivo <motivo>
    Y un afiliado desde el <afiliacion> con saldo <saldo> y embargos <embargos>
    Y una matrícula certificada de <matricula>
    Cuando solicita la simulación por <solicitado>
    Entonces el código de resultado es <codigo>
    Y el monto aprobado es <monto>
    Y la fecha de valoración es <valoracion>

    # RN-01 y RN-09: monto inválido
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C065 | 2026-08-29 | VI | 2022-08-17 | 67629780.03 | 0.00 | 0 | 0 | R04 | 0 | - |
      | C105 | 2025-03-26 | VI | 2011-05-14 | 61356641.40 | 0.00 | 0 | -50000 | R04 | 0 | - |

    # RN-02 y RN-09: motivo no válido, incluida calamidad (D5)
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C083 | 2025-08-04 | CA | 2018-02-11 | 144740906.22 | 0.00 | 0 | 16779000 | R01 | 0 | - |
      | C162 | 2025-11-09 | XX | 2016-11-29 | 115043908.01 | 0.00 | 0 | 34378000 | R01 | 0 | - |

    # RN-03: sin saldo. C034 difiere del legado a propósito (D1)
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C034 | 2025-08-08 | VI | 2022-09-02 | 129823063.35 | 214520042.24 | 0 | 2612000 | R03 | 0 | - |
      | P01 | 2025-08-08 | VI | 2020-01-15 | 1000000.00 | 1000000.00 | 0 | 500000 | R03 | 0 | - |

    # RN-04 y RN-07: el máximo se trunca (D3)
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C001 | 2025-09-24 | VI | 2009-03-28 | 150847591.79 | 41071678.71 | 0 | 107668404 | A01 | 98798321 | 2025-09-24 |
      | P02 | 2025-08-08 | VI | 2020-01-15 | 1.00 | 0.00 | 0 | 500000 | A01 | 0 | 2025-08-08 |

    # RN-05: antigüedad en meses calendario (D4)
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C041 | 2025-10-02 | VI | 2025-05-09 | 98767226.79 | 0.00 | 0 | 98007304 | R02 | 0 | - |
      | C014 | 2026-10-17 | VI | 2025-10-18 | 103032869.42 | 0.00 | 0 | 5466000 | A00 | 5466000 | 2026-10-17 |
      | P03 | 2026-09-24 | VI | 2025-10-01 | 1000000.00 | 0.00 | 0 | 500000 | R02 | 0 | - |

    # RN-06: tope por matrícula
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C006 | 2025-08-07 | ED | 2007-03-05 | 58800732.87 | 0.00 | 19593000 | 57727361 | A01 | 19593000 | 2025-08-07 |
      | C015 | 2025-10-11 | ED | 2010-03-05 | 4420367.31 | 0.00 | 10974000 | 8431559 | A01 | 3978330 | 2025-10-11 |
      | P04 | 2025-08-08 | ED | 2020-01-15 | 1000000.00 | 0.00 | 0 | 500000 | A01 | 0 | 2025-08-08 |

    # RN-07: aprobado por el valor solicitado
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C003 | 2025-02-08 | VI | 2006-11-12 | 22212395.12 | 8591500.05 | 0 | 1300000 | A00 | 1300000 | 2025-02-08 |
      | C010 | 2025-11-21 | ED | 2022-12-17 | 5553609.47 | 2996222.87 | 18078000 | 838000 | A00 | 838000 | 2025-11-21 |

    # RN-08: día de corte
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C020 | 2025-11-25 | ED | 2018-09-12 | 27552817.56 | 0.00 | 3206000 | 27294270 | A01 | 3206000 | 2025-11-25 |
      | C002 | 2025-11-26 | ED | 2018-02-15 | 80326654.62 | 23497585.40 | 9490000 | 39522000 | A01 | 9490000 | 2025-11-27 |
      | C069 | 2025-11-29 | VI | 2010-02-03 | 88800110.19 | 0.00 | 0 | 85912641 | A01 | 79920099 | 2025-12-01 |
      | P05 | 2025-12-31 | VI | 2020-01-15 | 1000000.00 | 0.00 | 0 | 500000 | A00 | 500000 | 2026-01-02 |

    # RN-08: festivos vigentes. Difieren del legado a propósito (D2)
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C024 | 2026-04-30 | ED | 2020-11-07 | 123024534.00 | 0.00 | 7755000 | 121672641 | A01 | 7755000 | 2026-05-04 |
      | C080 | 2026-10-30 | ED | 2021-05-09 | 134208233.49 | 0.00 | 17963000 | 94364000 | A01 | 17963000 | 2026-11-03 |

    # Orden de evaluación: R04 antes que R01, R01 antes que R03, R03 antes que R02
    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | P06 | 2025-08-08 | XX | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 0 | R04 | 0 | - |
      | P07 | 2025-08-08 | XX | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 500000 | R01 | 0 | - |
      | P08 | 2025-08-08 | VI | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 500000 | R03 | 0 | - |

  Escenario: El calendario no cubre el año necesario
    Dada una solicitud aprobable radicada el 2027-12-31
    Cuando solicita la simulación
    Entonces la respuesta es HTTP 422
    Y no se guarda ninguna simulación

  Esquema del escenario: Entrada con estructura inválida
    Dada una solicitud válida en la que <campo> se cambia por <valor>
    Cuando solicita la simulación
    Entonces la respuesta es HTTP 400
    Y no se guarda ninguna simulación

    Ejemplos:
      | campo           | valor      |
      | saldoDisponible | -0.01      |
      | valorEmbargos   | -0.01      |
      | valorMatricula  | -1         |
      | motivo          | ausente    |
      | motivo          | vacío      |
      | motivo          | VIV        |
      | fechaRadicacion | 2025-02-30 |
      | fechaRadicacion | 2025-02-03T00:00:00Z |
      | saldoDisponible | "1000"     |
      | motivo          | dos espacios |
      | motivo          | un carácter de control |

  Escenario: Motivo en minúscula
    Dada una solicitud válida en la que motivo se cambia por vi
    Cuando solicita la simulación
    Entonces la respuesta es HTTP 201 con código R01

  Escenario: Un rechazo de negocio se guarda
    Dada una solicitud con montoSolicitado 0
    Cuando solicita la simulación
    Entonces la respuesta es HTTP 201 con código R04
    Y fechaValoracion es null
    Y la simulación se puede consultar por su id

  Escenario: Consulta de una simulación existente
    Dada una simulación guardada
    Cuando se consulta por su id
    Entonces la respuesta es HTTP 200 con el mismo resultado guardado

  Escenario: Consulta de una simulación inexistente
    Dado un id que no existe
    Cuando se consulta por ese id
    Entonces la respuesta es HTTP 404 con código R99

  Escenario: Consulta con un id mal formado
    Dado un id que no es un UUID
    Cuando se consulta por ese id
    Entonces la respuesta es HTTP 400

  Escenario: Paridad con el legado
    Dados los 200 casos de golden/casos.csv
    Cuando se ejecutan todos contra el servicio
    Entonces coinciden 191
    Y las únicas diferencias son C024, C030, C034, C061, C080, C109, C115, C170 y C188
```

## 8. Paridad esperada

**191 de 200.** Los 9 casos distintos son:

- **Por embargos (D1):** C034, C061, C170 y C188.
- **Por festivos (D2):** C024, C030, C080, C109 y C115.

Cualquier diferencia fuera de esta tabla es un error de la migración.

| Caso | Legado | Servicio | Causa |
| --- | --- | --- | --- |
| C034 | A00, 2612000, 2025-08-08 | R03, 0, sin fecha | D1 |
| C061 | A00, 6877000, 2026-06-19 | R03, 0, sin fecha | D1 |
| C170 | A00, 1420000, 2026-02-17 | R03, 0, sin fecha | D1 |
| C188 | A00, 4311000, 2026-09-01 | R03, 0, sin fecha | D1 |
| C024 | 2026-05-01 | 2026-05-04 | D2 |
| C030 | 2026-06-29 | 2026-06-30 | D2 |
| C080 | 2026-11-02 | 2026-11-03 | D2 |
| C109 | 2025-06-30 | 2025-07-01 | D2 |
| C115 | 2026-06-29 | 2026-06-30 | D2 |

En los casos D2 solo cambia la fecha; el código y el monto coinciden.

Efecto de cada respuesta del panel, por separado:

| Si el panel decide | Paridad |
| --- | --- |
| Mantener la aprobación cuando los embargos superan el saldo (D1) | 195/200 |
| Redondear al peso más cercano (D3) | 170/200 |
| Exigir el año exacto (D4) | 186/200 |

## 9. Preguntas para el dueño de negocio

**Pendientes del panel.** Mientras no haya respuesta, rige lo que dice la sección 3:

1. Cuando los embargos superan el saldo, el legado aprueba el retiro. ¿Se confirma que debe rechazarse con R03? (D1)
2. ¿El monto máximo se trunca, como hoy, o se redondea al peso más cercano, como dice el documento? (D3)
3. ¿El año de afiliación se cuenta por meses calendario, como hoy, o por fecha exacta? (D4)

Supuestos que no se preguntan por el límite de tres:

- Una radicación en día no hábil hasta el día 25 se valora ese mismo día.
- CA sigue inactiva.
- El calendario se amplía cada año antes de que empiece a necesitarse.

## 10. Decisiones

- **Sí:** corregir D1 y D2. **No:** replicarlos para llegar a 200/200; conservaría dos defectos conocidos.
- **Sí:** HTTP 201 en los rechazos de negocio, porque son un resultado válido de la simulación. **No:** 422, que los trataría como errores.
- **Sí:** error explícito sin calendario. **No:** contar solo fines de semana, que repite D2. **No:** calcular festivos por algoritmo, porque esa regla no está en el repositorio.
- **Sí:** `UUID` del servicio. **No:** el ID de 10 caracteres del cliente, que obliga a definir qué pasa si se repite.
- **Sí:** guardar entrada y resultado, como `RETCESPF`. **No:** guardar solo el resultado, que impide explicarlo después.
- **Sí:** 400 con saldo, embargos o matrícula negativos. **No:** aceptarlos como el legado.
- **Sí:** 400 si `motivo` no tiene 2 caracteres, porque `SOMOTIVO` es 2A. **No:** R01 para cualquier texto.
- **Sí:** nuestra migración es `V2`. **No:** cederle el número al PR de auditoría.

## 11. Riesgos

| Riesgo | Mitigación |
| --- | --- |
| La rama `feature/auditoria-simulaciones` también trae una migración `V2` (`V2__auditoria_simulacion.sql`). Flyway falla si hay dos con la misma versión. | Conservamos `V2`. El PR debe renumerar la suya. Se registra como hallazgo del Reto 4 en `reviews/pr-auditoria.md`. |
| El panel cambia D1, D3 o D4 cuando el servicio ya está construido. | Cada regla vive en un solo punto del dominio. La sección 8 muestra el efecto en la paridad. |
| El calendario vence al final de 2027. | El servicio responde 422 en lugar de valorar mal. |
