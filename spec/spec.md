# Especificación: simulación de retiro parcial de cesantías (RETCES01)

Estado: v2 (22/12/2026), incorpora las decisiones del ADR 0002 (sección 9). Datos y reglas ficticios.

## 1. Objetivo y alcance

Llevar `RETCES01` a un microservicio que devuelva **el mismo resultado que el legado** (código, monto aprobado y fecha de valoración), salvo dos correcciones decididas: embargo mayor que el saldo y festivos (ADR 0002). También difiere en dos situaciones que los casos dorados no incluyen: valores negativos (S-2) y fechas anteriores al 02/01/2000 (S-4).

- **Incluye:** simular (comando), consultar una simulación (consulta), guardar el resultado y medir la paridad contra `golden/casos.csv`.
- **No incluye:** calamidad doméstica (CA), autenticación, auditoría (PR aparte), radicación real ni otras correcciones al legado.

Fuentes, abreviadas así: **RPG** `legacy/RETCES01.rpgle`, **DDS** `legacy/RETCESPF.dds`, **DOC** `docs/reglas-negocio.md`, **GOLD** `golden/casos.csv`, **FEST** `docs/festivos-colombia-2025-2027.csv`. `RPG:65` es la línea 65.

## 2. Qué fuente manda

**GOLD > RPG > DOC**, salvo una decisión registrada en un ADR, que manda sobre las tres. El objetivo es la paridad con lo que el legado produce hoy, y GOLD es esa salida observada. RPG explica GOLD y decide donde GOLD no tiene casos. DOC es de 2016 y describe intención, no comportamiento: donde contradice a RPG, GOLD coincide con RPG (sección 7).

Evidencia: las reglas del legado, simuladas en un script temporal, coinciden en 200 de 200 casos. Con las correcciones del ADR 0002 coinciden 191 y difieren 9. Cambiar una regla por la versión de DOC rompe los casos indicados en la sección 7. La paridad del servicio Java está en `reports/paridad.md`.

## 3. Reglas de negocio

Se evalúan **en este orden**; la primera que rechaza termina el proceso.

| ID | Regla | Origen | Casos |
| --- | --- | --- | --- |
| RN-01 | Si la solicitud no existe, el resultado es R99 y no se guarda nada. | RPG:53-58 | Sin casos |
| RN-02 | Si el monto solicitado es menor o igual a 0, R04. | RPG:65-68 | C065, C096, C105 |
| RN-03 | Si el motivo no es exactamente `VI` o `ED`, R01. Incluye `CA`. | RPG:71-74 | C023, C083, C090, C113, C123, C162 |
| RN-04 | Saldo neto = saldo − embargos, con 2 decimales. **Corrige** el valor absoluto del legado. | RPG:116, ADR 0002 | C034, C061, C170, C188 |
| RN-05 | Si el saldo neto es menor o igual a 0, R03. **Corrige**: el legado solo rechaza el 0. | RPG:118-121, ADR 0002 | C034, C061, C170, C188 |
| RN-06 | Máximo a retirar = saldo neto × 0,90, **truncado** a pesos enteros. | RPG:31, 40, 123 | C001, C005, C012 |
| RN-07 | Vivienda: meses = (año rad. − año afil.) × 12 + (mes rad. − mes afil.). El día no cuenta. | RPG:130-131 | C014, C018, C078, C132, C134 |
| RN-08 | Vivienda: si meses < 12, R02. | RPG:32, 133-136 | C041, C052, C181, C184 |
| RN-09 | Vivienda: tope = máximo a retirar. | RPG:138 | C001 |
| RN-10 | Educación: tope = menor entre máximo a retirar y matrícula. No exige antigüedad. | RPG:145-148 | C002, C015 |
| RN-11 | Monto aprobado = menor entre monto solicitado y tope. | RPG:88-91, 99 | C003, C005 |
| RN-12 | A00 si se aprueba todo lo solicitado; A01 si se aprueba menos. | RPG:93-97 | C003, C005 |
| RN-13 | Si el día de radicación es 25 o menos, se valora ese mismo día, aunque no sea hábil. | RPG:165-167 | C003, C020 |
| RN-14 | Si el día es mayor que 25, se valora el primer día hábil **posterior**: ni sábado, ni domingo, ni festivo (RN-15). | RPG:167-175 | C002, C069 |
| RN-15 | El calendario tiene los festivos de 2023 y 2024 del programa y los de 2025 a 2027 de FEST. **Corrige**: el programa solo tiene los primeros. | RPG:188-224, FEST, ADR 0002 | C024, C030, C080, C109, C115 |
| RN-16 | En un rechazo, el monto aprobado es 0 y no hay fecha de valoración. | RPG:60-62 | C023, C041, C065 |

Notas de implementación:

- RN-04, RN-05 y RN-15 difieren del RPG a propósito (ADR 0002). El origen indica la línea que corrigen.
- RN-07 se conserva como en el legado: cuenta solo año y mes. Por eso alguien afiliado el 31/01/2025 cumple el 01/01/2026, con 335 días, y alguien afiliado el 01/01/2025 no cumple el 31/12/2025, con 364. Exigir el año exacto queda como deuda (`docs/deuda.md`, DL-2).
- RN-06 trunca porque la asignación a `packed(13:0)` no usa half-adjust, `eval(h)`. En Java: `BigDecimal` con `RoundingMode.DOWN`, nunca `double`.
- RN-16: el legado graba `0001-01-01` como "sin fecha". GOLD lo representa vacío y el servicio lo devuelve como `null`.
- El programa no usa la fecha del sistema: todo depende de la fecha de radicación recibida.
- `*inlr = *on` libera las variables al terminar, así que no se conserva estado entre llamadas.
- `srCalamidad` (RPG:155-157) nunca se invoca. No se migra.

## 4. Modelo de datos

| Campo legado | Tipo | Campo del servicio | Tipo Java |
| --- | --- | --- | --- |
| SOIDSOL | 10A, clave | `id`, generado por el servicio | `UUID` |
| SOFECRAD | fecha ISO | `fechaRadicacion` | `LocalDate` |
| SOMOTIVO | 2A | `motivo` | `String` en la entrada |
| SOFECAFI | fecha ISO | `fechaAfiliacion` | `LocalDate` |
| SOSALDO | 15P 2 | `saldoDisponible` | `BigDecimal` |
| SOEMBARG | 15P 2 | `valorEmbargos` | `BigDecimal` |
| SOMATRIC | 13P 0 | `valorMatricula` | `BigDecimal` |
| SOMONSOL | 13P 0 | `montoSolicitado` | `BigDecimal` |
| RSCODRES | 3A | `codigoResultado` | enumeración |
| RSMONAPR | 13P 0 | `montoAprobado` | `BigDecimal` |
| RSFECVAL | fecha ISO | `fechaValoracion` | `LocalDate`, puede ser `null` |

El legado actualiza la misma solicitud en cada ejecución. El servicio crea una simulación nueva por cada petición, porque el cliente envía los datos en el cuerpo y no una clave.

## 5. Códigos de resultado y contrato HTTP

| Código | Significado | Respuesta HTTP |
| --- | --- | --- |
| A00 | Aprobado por el valor solicitado | 201 |
| A01 | Aprobado por un valor menor | 201 |
| R01 | Motivo no válido | 201 |
| R02 | No cumple antigüedad | 201 |
| R03 | Sin saldo disponible | 201 |
| R04 | Monto inválido | 201 |
| R99 | Solicitud no existe | 404 en la consulta |

- `POST /api/v1/retiros-parciales/simulaciones`: un rechazo de negocio es una simulación válida; se guarda y responde 201.
- `GET /api/v1/retiros-parciales/simulaciones/{id}`: 200 con la simulación, 404 con R99 si no existe. No modifica nada.
- Responden 400, sin guardar: campo ausente, fecha o número ilegible, `id` que no es UUID, motivo de más de 2 caracteres o con caracteres de control, fecha con año fuera de 0001 a 9999, cifras que no caben en el tipo del DDS (sección 4), o saldo, embargos o matrícula negativos (S-2).
- El monto menor o igual a 0 **no** es un 400: llega al dominio y produce R04.

## 6. Casos borde

| ID | Situación | Resultado | Lo prueba GOLD |
| --- | --- | --- | --- |
| CB-01 | Radicación el día 25 | Mismo día | Sí: C020, C044 |
| CB-02 | Radicación el día 26 | Siguiente día hábil | Sí: C002, C030 |
| CB-03 | Día 25 o menos en sábado, domingo o festivo | Mismo día | Sí: C003, C004 |
| CB-04 | Valoración que cruza de mes | Primer día hábil del mes siguiente | Sí: C036, C069 |
| CB-05 | 12 meses calendario sin cumplir el año | Aprueba | Sí: C014 |
| CB-06 | 11 meses | R02 | No: el R02 más alto tiene 6 meses |
| CB-07 | Embargo igual al saldo | R03 | No |
| CB-08 | Embargo mayor que el saldo | R03 (el legado aprueba) | Difiere: 4 casos |
| CB-09 | Monto solicitado igual al tope | A00 | No |
| CB-10 | Monto inválido y motivo inválido a la vez | R04 | No |
| CB-11 | Vivienda sin saldo y sin antigüedad | R03, no R02 | No |
| CB-12 | Educación con matrícula 0 | A01 con monto 0 | No |
| CB-13 | Educación con menos de 12 meses | No aplica R02 | No |
| CB-14 | Afiliación posterior a la radicación, vivienda | R02 (meses negativos) | No |
| CB-15 | Motivo en minúsculas (`vi`) | R01 | No |
| CB-16 | Radicación después del 25 seguida de un festivo | Salta el festivo | Difiere en 5 casos de 2025-2026 |
| CB-17 | Embargo mucho mayor que el saldo | R03 (el legado permite retirar más que el propio saldo) | No |
| CB-18 | Saldo neto entre 0,01 y 1,11 | El máximo se trunca a 0: A01 con monto 0 | No |

Los marcados "No" se cubren en R3 con pruebas unitarias derivadas del RPG. Son lectura de código, no comportamiento observado.

## 7. Contradicciones

| ID | DOC dice | RPG hace | GOLD confirma | Manda |
| --- | --- | --- | --- | --- |
| CT-01 | El neto nunca es negativo; sin saldo, R03 (DOC:25) | `%abs`: un embargo mayor aprueba dinero (RPG:116) | RPG, 4 casos: C034, C061, C170, C188 | **DOC**, por decisión (ADR 0002) |
| CT-02 | Redondea al peso más cercano (DOC:30) | Trunca (RPG:123) | RPG, 21 casos, entre ellos C001 y C005 | RPG. Diferencia de 1 peso |
| CT-03 | Mínimo un año de afiliación (DOC:22) | Compara año y mes, ignora el día (RPG:130-131) | RPG, 5 casos: C014, C018, C078, C132, C134 | RPG, por decisión (ADR 0002) |
| CT-04 | Siguiente día hábil (DOC:35); FEST trae 2025-2027 | Solo conoce festivos de 2023-2024 (RPG:188-224) | RPG, 5 casos: C024, C030, C080, C109, C115 | **DOC y FEST**, por decisión (ADR 0002) |
| CT-05 | No menciona R04 ni R99 (DOC:37-45) | Los produce (RPG:55, 66) | R04 sí; R99 sin casos | RPG. DOC incompleto |
| CT-06 | CA está "en evaluación" (DOC:16) | CA no está activo y cae en R01 (RPG:71, 153) | RPG, 3 casos: C083, C113, C123 | Sin conflicto real: R01 |

El comentario de RPG:112-113 explica CT-01: `%abs` se agregó en 2016 para evitar una caída del programa (MCH1210), no por una regla de negocio.

## 8. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Escenario: AC-01 Aprobación total (RN-11, RN-12, C003)
    Dado un retiro de vivienda con saldo 22212395.12, embargos 8591500.05 y afiliación 2006-11-12
    Cuando se simula un retiro de 1300000 radicado el 2025-02-08
    Entonces el código es "A00", el monto aprobado es 1300000 y la fecha de valoración es 2025-02-08

  Escenario: AC-02 Aprobación parcial con máximo truncado (RN-06, C005)
    Dado un retiro de vivienda con saldo 8805359.41, embargos 3094261.94 y afiliación 2018-02-09
    Cuando se simula un retiro de 6852586 radicado el 2025-10-09
    Entonces el código es "A01" y el monto aprobado es 5139987

  Escenario: AC-03 Tope por matrícula y siguiente día hábil (RN-10, RN-14, C002)
    Dado un retiro de educación con saldo 80326654.62, embargos 23497585.40 y matrícula 9490000
    Cuando se simula un retiro de 39522000 radicado el 2025-11-26
    Entonces el código es "A01", el monto aprobado es 9490000 y la fecha de valoración es 2025-11-27

  Esquema del escenario: AC-04 Rechazos (RN-02, RN-03, RN-08, RN-16)
    Dado el caso dorado "<caso>"
    Cuando se simula
    Entonces el código es "<codigo>", el monto aprobado es 0 y no hay fecha de valoración
    Ejemplos:
      | caso | codigo |
      | C065 | R04    |
      | C023 | R01    |
      | C083 | R01    |
      | C041 | R02    |

  Escenario: AC-05 Sin saldo neto (RN-05, CB-07)
    Dado un retiro de vivienda con saldo 1000000.00 y embargos 1000000.00
    Cuando se simula un retiro de 100000
    Entonces el código es "R03"

  Escenario: AC-06 Corrección: embargo mayor que el saldo (RN-04, RN-05, CT-01, C034)
    Dado un retiro de vivienda con saldo 129823063.35, embargos 214520042.24 y afiliación 2022-09-02
    Cuando se simula un retiro de 2612000 radicado el 2025-08-08
    Entonces el código es "R03", el monto aprobado es 0 y no hay fecha de valoración
    Pero el legado responde "A00" por 2612000

  Escenario: AC-07 Paridad: antigüedad por mes calendario (RN-07, CT-03, C014)
    Dado un retiro de vivienda con saldo 103032869.42 y afiliación 2025-10-18
    Cuando se simula un retiro de 5466000 radicado el 2026-10-17
    Entonces el código es "A00"

  Escenario: AC-08 Corrección: festivo que el programa no conoce (RN-15, CT-04, C024)
    Dado el caso dorado "C024", radicado el 2026-04-30
    Cuando se simula
    Entonces la fecha de valoración es 2026-05-04
    Pero el legado responde 2026-05-01, que es festivo

  Escenario: AC-09 Precedencia de validaciones (RN-02, CB-10)
    Dado un retiro con motivo "XX" y monto 0
    Cuando se simula
    Entonces el código es "R04"

  Escenario: AC-10 Paridad completa
    Dados los 200 casos de golden/casos.csv sin modificar
    Cuando se ejecuta la prueba de paridad
    Entonces coinciden 191 casos en código, monto y fecha
    Y difieren 4 por embargo mayor que el saldo y 5 por festivos
    Y cualquier otra diferencia hace fallar la prueba

  Escenario: AC-11 Consultar una simulación
    Dada una simulación creada con POST
    Cuando se consulta por su id
    Entonces responde 200 con el mismo resultado y no modifica datos

  Escenario: AC-12 Simulación inexistente (RN-01)
    Cuando se consulta un UUID que no existe
    Entonces responde 404 con el código "R99"

  Escenario: AC-13 Entrada mal formada
    Cuando se envía una simulación sin fecha de radicación
    Entonces responde 400 y no se guarda nada

  Escenario: AC-14 Valores negativos (S-2)
    Cuando se envía una simulación con saldo, embargos o matrícula negativos
    Entonces responde 400 y no se guarda nada
```

## 9. Preguntas al negocio

Resueltas en el ADR 0002:

| Pregunta | Decisión | Efecto |
| --- | --- | --- |
| P-1 | Rechazar con R03; no replicar el valor absoluto | Cambian 4 casos dorados |
| P-3 | Mantener el comportamiento del legado: solo año y mes | Sin cambios; queda como deuda |
| P-2 | Usar el calendario actualizado y explicar las diferencias | Cambian 5 casos dorados |

Las preguntas originales se conservan como registro:

**P-1. Embargo mayor que el saldo (CT-01)**

> Cuando los embargos superan el saldo, el documento de 2016 pide rechazar, pero el programa aprueba: con saldo de 10 millones y embargo de 30, permite retirar hasta 18. En esta entrega, ¿el servicio debe conservar ese resultado o rechazar la solicitud?

- Lo que confirma el repositorio: la intención escrita es rechazar con R03 (DOC:25).
- Resuelto: se corrige y responde R03 (ADR 0002, D-1).

**P-3. Antigüedad en vivienda (CT-03)**

> Quien se afilia el 31/01/2025 y radica el 01/01/2026 se aprueba con 335 días. Quien se afilia el 01/01/2025 y radica el 31/12/2025 se rechaza con 364. ¿El negocio acepta ese efecto de contar meses calendario, o el año debe cumplirse por fecha exacta?

- Lo que confirma el repositorio: se exige "mínimo un año" (DOC:22), sin decir cómo se cuenta.
- Resuelto: se cuenta por año y mes, como el legado (ADR 0002, D-3).

**P-2. Vigencia del calendario (CT-04)**

> Una solicitud radicada el 30/04/2026 se valora hoy el 01/05/2026, que es festivo, porque el programa solo tiene festivos hasta 2024. ¿El servicio debe reproducir esas fechas o usar los festivos de 2025 a 2027, aunque el resultado cambie frente al programa actual?

- Lo que confirma el repositorio: FEST es el calendario "de referencia" (README).
- Resuelto: se usa FEST para 2025 a 2027 (ADR 0002, D-2). Qué hacer cuando falte un año es el supuesto S-6.

Lo que no tiene respuesta replica el legado (`docs/adr/0001-paridad-antes-que-correccion.md`).

## 10. Supuestos

Revisados el 22/12/2026, con el servicio construido. **Confirmado:** lo demuestran las fuentes. **Decidido:** ninguna fuente lo fija; se eligió y tiene pruebas. Ninguno bloquea esta entrega.

| ID | Supuesto | Estado | Evidencia o lo que falta |
| --- | --- | --- | --- |
| S-1 | El 90 % se trunca a pesos (CT-02) | Confirmado | GOLD: con redondeo cambian 21 casos. Aceptado en el ADR 0001, D-4 |
| S-2 | Saldo, embargos o matrícula negativos responden 400 | Decidido | GOLD no tiene negativos y el legado los procesaría. Prueba de AC-14 |
| S-3a | Todos los campos son obligatorios | Decidido | GOLD siempre los trae todos. Prueba de AC-13 |
| S-3b | En vivienda la matrícula se envía en 0 | Confirmado | GOLD: así llega en todos los casos de vivienda |
| S-4 | Antes del 02/01/2000 se saltan los sábados, que el legado no reconoce | Decidido | No afecta GOLD, que es de 2025 y 2026. Prueba `valoraFueraDelCalendario` |
| S-5 | Si el máximo es 0 pesos, responde A01 con monto 0 (CB-12, CB-18) | Confirmado | RPG y DOC coinciden: si se pide más del máximo, se aprueba el máximo (RPG:89-96, DOC:31), y en educación el máximo incluye la matrícula (RPG:145-148, DOC:23). R03 solo aplica cuando no queda saldo neto (RPG:118, DOC:25). Hay pruebas; GOLD no tiene casos |
| S-6 | En un año sin festivos cargados solo se saltan fines de semana | Decidido | Se mantiene como RPG:171, que solo salta las fechas cargadas. No afecta de 2023 a 2027. Antes de 2028 se debe cargar el calendario siguiente (`docs/deuda.md`, DL-4). Prueba `valoraFueraDelCalendario` |
