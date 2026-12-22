# Especificación — Simulación de retiro parcial de cesantías

Origen: ingeniería inversa de `legacy/RETCES01.rpgle`, contrastada con `docs/reglas-negocio.md` (v1.3, 2016) y `golden/casos.csv` (200 casos).

Un modelo ejecutable del RPG, tal como está escrito, reproduce 200 de 200 casos. El servicio se aparta del legado de forma deliberada en dos puntos (D1 y D2), así que la paridad esperada es **191/200, con 9 diferencias explicadas**.

## 1. Alcance

Incluye simular un retiro parcial, guardar el resultado y consultarlo por id. No incluye la radicación formal, el pago, ni el motivo calamidad (CA).

En el legado la solicitud ya existe en `RETCESPF` y el programa recibe su id. En el servicio, el `POST` recibe los datos completos y genera el id.

## 2. Reglas de negocio

Se evalúan en este orden. La primera que rechaza termina el proceso y define el código.

| Regla | Descripción | Resultado | Fuente (RPG) |
| --- | --- | --- | --- |
| RN-01 | El monto solicitado debe ser mayor que 0. | R04 | líneas 65-68 |
| RN-02 | El motivo debe ser exactamente `VI` o `ED`; distingue mayúsculas. | R01 | 71-74 |
| RN-03 | Saldo neto = saldo − embargos. Si es menor o igual a 0, se rechaza. | R03 | 115-121, **corregida por D1** |
| RN-04 | Máximo a retirar = saldo neto × 0,90, **truncado** a pesos enteros. | — | 123 |
| RN-05 | En `VI`, la antigüedad debe ser de al menos 12 meses: (año radicación − año afiliación) × 12 + (mes radicación − mes afiliación). El día no cuenta. | R02 | 129-136 |
| RN-06 | Tope: en `VI`, el máximo; en `ED`, el menor entre el máximo y la matrícula. | — | 138, 144-149 |
| RN-07 | Monto aprobado = el menor entre lo solicitado y el tope. | — | 88-91 |
| RN-08 | Si el monto aprobado es igual al solicitado, aprobación total; si no, parcial. | A00 / A01 | 93-97 |
| RN-09 | Si el día de radicación es mayor que 25, la fecha de valoración es el siguiente día hábil, contado desde el día posterior: ni sábado, ni domingo, ni festivo. | — | 167-175, **festivos según D2** |
| RN-10 | Si el día es 25 o menor, la fecha de valoración es la de radicación, aunque no sea hábil. | — | 165 |
| RN-11 | En un rechazo, el monto aprobado es 0 y no hay fecha de valoración. | R0x | 60-62 |

`ED` no exige antigüedad.

## 3. Códigos de resultado

| Código | Significado | ¿En el documento? | Casos dorados |
| --- | --- | --- | --- |
| A00 | Aprobado por el valor solicitado | Sí | 78 |
| A01 | Aprobado por un valor menor | Sí | 109 |
| R01 | Motivo no válido | Sí | 6 |
| R02 | No cumple antigüedad | Sí | 4 |
| R03 | Sin saldo disponible | Sí | 0 |
| R04 | Monto inválido | **No**, solo en el RPG | 3 |
| R99 | Solicitud no existe | **No**, solo en el RPG | 0 |

Los casos dorados no cubren R03 ni R99: necesitan pruebas propias.

## 4. Contradicciones y decisiones

| Id | Tema | Código | Documento | Dorado | Manda | Impacto frente al dorado |
| --- | --- | --- | --- | --- | --- | --- |
| D1 | Embargo mayor que el saldo | `%ABS(saldo − embargo)`: aprueba sobre el valor absoluto | El neto nunca es negativo; sin saldo es R03 | Sigue al código | **Documento** | 4 casos: C034, C061, C170, C188 |
| D2 | Festivos | Tabla solo con 2023-2024 | Siguiente día hábil | Sigue al código: valora en festivos | **Calendario de `docs/`** | 5 casos: C024, C030, C080, C109, C115 |
| D3 | Redondeo del máximo | Trunca al asignar a `packed(13:0)` | Al peso más cercano | Sigue al código | **Código** | Ninguno (seguir el documento cambiaría 21) |
| D4 | Antigüedad en vivienda | Diferencia de meses, ignora el día | Mínimo un año | Sigue al código | **Código** | Ninguno (exigir el año exacto cambiaría C014, C018, C078, C132, C134) |
| D5 | Calamidad (CA) | `srCalamidad` existe, pero nunca se invoca: "NO ACTIVAR" | "En evaluación" | R01 en C083, C113, C123 | **Código** | Ninguno |
| D6 | R04 y R99 | Existen | No los menciona | R04 en C065, C096, C105 | **Código** | Ninguno |

**Criterio general:** manda el comportamiento actual, porque es lo que hoy recibe el afiliado. Solo se corrige cuando es un defecto demostrable, no una interpretación.

- **D1.** El comentario del RPG dice que `%ABS` se agregó para evitar la caída MCH1210, no por una regla de negocio. El efecto es aprobar dinero que el afiliado no tiene.
- **D2.** Código y documento coinciden en la regla; lo vencido son los datos.
- **D3 y D4.** Son ambigüedades con efecto económico. No se cambian sin respuesta del negocio.

Resultado esperado en las diferencias:

| Caso | Dorado | Servicio | Decisión |
| --- | --- | --- | --- |
| C034 | A00, 2612000, 2025-08-08 | R03, 0, sin fecha | D1 |
| C061 | A00, 6877000, 2026-06-19 | R03, 0, sin fecha | D1 |
| C170 | A00, 1420000, 2026-02-17 | R03, 0, sin fecha | D1 |
| C188 | A00, 4311000, 2026-09-01 | R03, 0, sin fecha | D1 |
| C024 | A01, 7755000, 2026-05-01 | A01, 7755000, 2026-05-04 | D2 |
| C030 | A00, 31824000, 2026-06-29 | A00, 31824000, 2026-06-30 | D2 |
| C080 | A01, 17963000, 2026-11-02 | A01, 17963000, 2026-11-03 | D2 |
| C109 | A00, 48942000, 2025-06-30 | A00, 48942000, 2025-07-01 | D2 |
| C115 | A01, 2559000, 2026-06-29 | A01, 2559000, 2026-06-30 | D2 |

## 5. Modelo de datos

Los montos usan `BigDecimal`, nunca `double`.

| Campo API | Campo legado | Tipo | Validación de formato |
| --- | --- | --- | --- |
| `fechaRadicacion` | SOFECRAD | fecha ISO | Obligatoria |
| `motivo` | SOMOTIVO | texto(2) | Obligatorio, 1 o 2 letras o números. Cualquier otro texto es un 400, no un R01 |
| `fechaAfiliacion` | SOFECAFI | fecha ISO | Obligatoria |
| `saldoDisponible` | SOSALDO | decimal(15,2) | Obligatorio, ≥ 0 |
| `valorEmbargos` | SOEMBARG | decimal(15,2) | Obligatorio, ≥ 0 |
| `valorMatricula` | SOMATRIC | decimal(13,0) | Obligatorio, ≥ 0; 0 si no aplica |
| `montoSolicitado` | SOMONSOL | decimal(13,0) | Obligatorio; se admite ≤ 0 porque produce R04 |

Las fechas solo se aceptan como texto `AAAA-MM-DD`, los montos como número JSON y el motivo como texto: no se convierten tipos. El cuerpo no puede superar unos 10 KB.

| Salida | Campo legado | Tipo | Nota |
| --- | --- | --- | --- |
| `id` | — | UUID | Generado por el servicio |
| `codigoResultado` | RSCODRES | texto(3) | |
| `montoAprobado` | RSMONAPR | decimal(13,0) | 0 en rechazos |
| `fechaValoracion` | RSFECVAL | fecha o `null` | El legado graba `0001-01-01` en rechazos; el dorado la trae vacía |

Tabla `simulacion_retiro`: las entradas, las salidas y `fecha_creacion`. La migración será `V1_1`: la rama `feature/auditoria-simulaciones` ya usa `V2`, y con una `V3` propia Flyway rechazaría después esa `V2` por estar fuera de orden.

## 6. API

| Operación | Situación | Respuesta |
| --- | --- | --- |
| `POST /api/v1/retiros-parciales/simulaciones` | Simulación evaluada, aprobada **o rechazada** | 201 con `Location` y el resultado |
| | Campo ausente o con formato inválido | 400, no se guarda |
| | Se necesita un año sin calendario de festivos | 422, no se guarda |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | Existe | 200 con entradas y resultado |
| | No existe | 404 con código `R99` |
| | El id no es un UUID en formato canónico | 400 |

Un rechazo de negocio (R01 a R04) es un resultado válido de la simulación, no un error HTTP. Los errores usan `application/problem+json`, indican el campo y no exponen detalles internos ni los valores recibidos. Las respuestas de éxito llevan `Cache-Control: no-store`.

## 7. Casos borde

| Id | Caso | Comportamiento |
| --- | --- | --- |
| CB-01 | Varias causas de rechazo a la vez | Gana la primera del orden de la sección 2 |
| CB-02 | Embargo igual al saldo | R03 |
| CB-03 | Radicación el día 25 | La fecha no se mueve (C020, C168) |
| CB-04 | Radicación hasta el 25 en día no hábil | Misma fecha, aunque no sea hábil (50 casos dorados) |
| CB-05 | Monto solicitado igual al tope | A00 |
| CB-06 | `ED` con matrícula 0 | A01 con monto 0, igual que el legado; sin caso dorado |
| CB-07 | Neto tan pequeño que el 90% trunca a 0 | A01 con monto 0, igual que el legado; sin caso dorado |
| CB-08 | Afiliación posterior a la radicación | `VI`: R02. `ED`: se evalúa normalmente, igual que el legado |
| CB-09 | Saldo, embargo o matrícula negativos | 400. El legado los procesa; sin caso dorado |
| CB-10 | Al buscar el día hábil se llega a un año fuera de 2025-2027 | 422. No se asume que no hay festivos: ese es el origen de D2 |

## 8. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Esquema del escenario: Resultado de casos dorados sin diferencias
    Dada la solicitud del caso "<caso>" de golden/casos.csv
    Cuando se simula el retiro
    Entonces el código es "<codigo>", el monto aprobado es <monto> y la fecha de valoración es "<fecha>"

    Ejemplos:
      | caso | codigo | monto    | fecha      | regla                                   |
      | C003 | A00    | 1300000  | 2025-02-08 | aprobación total en sábado (RN-10)      |
      | C001 | A01    | 98798321 | 2025-09-24 | máximo truncado (RN-04)                 |
      | C002 | A01    | 9490000  | 2025-11-27 | tope por matrícula y fecha posterior    |
      | C014 | A00    | 5466000  | 2026-10-17 | 12 meses sin contar el día (RN-05)      |
      | C168 | A00    | 53896000 | 2025-06-25 | día 25 no se mueve (RN-10)              |
      | C023 | R01    | 0        |            | motivo desconocido (RN-02)              |
      | C083 | R01    | 0        |            | calamidad no activa (D5)                |
      | C041 | R02    | 0        |            | antigüedad insuficiente (RN-05)         |
      | C065 | R04    | 0        |            | monto cero (RN-01)                      |
      | C105 | R04    | 0        |            | monto negativo (RN-01)                  |

  Escenario: El embargo supera el saldo (D1)
    Dada la solicitud del caso "C034", con saldo 129823063.35 y embargos 214520042.24
    Cuando se simula el retiro
    Entonces el código es "R03", el monto aprobado es 0 y no hay fecha de valoración

  Escenario: El embargo es igual al saldo
    Dada una solicitud "VI" válida con saldo 1000000.00 y embargos 1000000.00
    Cuando se simula el retiro
    Entonces el código es "R03"

  Escenario: El siguiente día es festivo (D2)
    Dada la solicitud del caso "C024", radicada el 2026-04-30
    Cuando se simula el retiro
    Entonces la fecha de valoración es "2026-05-04"

  Escenario: Prioridad entre rechazos
    Dada una solicitud con monto 0, motivo "XX" y embargos mayores que el saldo
    Cuando se simula el retiro
    Entonces el código es "R04"

  Escenario: No hay calendario para la fecha requerida
    Dada una solicitud aprobable radicada el 2027-12-31
    Cuando se envía el POST
    Entonces la respuesta es 422 y no se guarda la simulación

  Escenario: Un rechazo de negocio se guarda y se puede consultar
    Dada una solicitud con motivo "XX"
    Cuando se envía el POST
    Entonces la respuesta es 201 con código "R01"
    Y al consultar el id devuelto se obtiene el mismo resultado

  Escenario: Falta un campo obligatorio
    Dada una solicitud sin "fechaRadicacion"
    Cuando se envía el POST
    Entonces la respuesta es 400 y no se guarda la simulación

  Escenario: Se consulta una simulación inexistente
    Cuando se consulta un UUID que no existe
    Entonces la respuesta es 404 con código "R99"

  Escenario: Paridad con el legado
    Dados los 200 casos de golden/casos.csv
    Cuando se simulan todos
    Entonces 191 coinciden en código, monto y fecha
    Y los únicos diferentes son C024, C030, C034, C061, C080, C109, C115, C170 y C188
    Y cada uno produce el resultado de la tabla de la sección 4
```

## 9. Preguntas al dueño de negocio

Para el panel (máximo 3), por impacto:

1. **Embargo mayor que el saldo (D1).** ¿Confirman que debe rechazarse con R03? ¿Alguna simulación aprobada así desde 2016 terminó en un pago que haya que revisar?
2. **Antigüedad (D4).** ¿"Mínimo un año" es el año cumplido día a día o 12 meses calendario, como opera hoy?
3. **Redondeo (D3).** ¿Se mantiene el truncamiento actual o se aplica el "peso más cercano" del documento?

Pendientes, no bloquean:

4. ¿Hay concepto jurídico sobre calamidad y su tope del 50% del máximo?
5. ¿Es correcto valorar en día no hábil cuando se radica hasta el 25? Código y documento coinciden, pero ocurre en 50 casos.
6. ¿Quién actualiza el calendario de festivos y cada cuánto? La tabla del legado venció sin que nadie lo notara.
7. ¿Una aprobación con monto 0 (CB-06, CB-07) debería ser un rechazo?

Si una respuesta cambia una decisión, se actualizan las secciones 2, 4 y 8 antes que el código.
