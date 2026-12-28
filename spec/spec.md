# Especificación funcional — RETCES01

## 1. Propósito y alcance

Caracterizar la simulación de retiro parcial de cesantías implementada por `RETCES01`, contrastarla con el documento funcional y dejar visibles las decisiones que requieren confirmación de negocio. Esta especificación distingue el comportamiento observado del legado de la intención expresada en documentos; no convierte una contradicción en regla nueva sin aprobación.

**Alcance:** validar la solicitud, calcular el monto aprobado y determinar la fecha de valoración. La entrada se identifica por `SOIDSOL` en `RETCESPF`; el legado actualiza el mismo registro con los resultados.

## 2. Fuentes y criterio de prevalencia

Fuentes revisadas:

1. `legacy/RETCES01.rpgle`: algoritmo y tipos de trabajo actuales.
2. `legacy/RETCESPF.dds`: campos, longitudes y tipos del registro.
3. `docs/reglas-negocio.md`: intención funcional (versión 1.3, revisión 2016).
4. `golden/casos.csv`: 200 entradas y salidas observadas del legado.
5. `docs/festivos-colombia-2025-2027.csv`: calendario de referencia para esos años.

Para **paridad del comportamiento actual**, los casos dorados son el oráculo de las 200 entradas y el RPG explica cómo generalizarlo. El documento funcional y el calendario vigente describen intención, pero no se deben mezclar con la caracterización del legado cuando discrepan.

**Comprobación de caracterización:** las 200 filas del CSV coinciden con una simulación de las validaciones, cálculos, truncamiento, antigüedad por diferencia de meses y calendario de festivos embebido en el RPG. Esto caracteriza el conjunto dado; no demuestra que esas reglas sean la política deseada.

**Objetivo predeterminado para este reto, mientras negocio no decida lo contrario:** reproducir el RPG y los casos dorados, incluido su calendario embebido. No usar un calendario distinto solo “para fechas futuras”: las fechas del CSV dorado ya están en el rango 2025–2026. Si el panel autoriza aplicar el calendario 2025–2027 o corregir otras reglas, registrar explícitamente cada diferencia con el legado y ajustar los criterios de aceptación; no mantener dos comportamientos implícitos.

## 3. Modelo de datos

| Campo | Tipo según DDS | Significado |
|---|---|---|
| `SOIDSOL` | `CHAR(10)`, clave única | Identificador de la solicitud. |
| `SOFECRAD` | `DATE`, ISO | Fecha de radicación. |
| `SOMOTIVO` | `CHAR(2)` | Motivo: `VI` (vivienda) o `ED` (educación) aceptados por el flujo activo. |
| `SOFECAFI` | `DATE`, ISO | Fecha de afiliación, usada para vivienda. |
| `SOSALDO` | `DECIMAL(15,2)` | Saldo disponible. |
| `SOEMBARG` | `DECIMAL(15,2)` | Valor de embargos. |
| `SOMATRIC` | `DECIMAL(13,0)` | Valor de matrícula certificada; aplica a educación. |
| `SOMONSOL` | `DECIMAL(13,0)` | Monto solicitado. |
| `RSCODRES` | `CHAR(3)` | Código de resultado escrito al registro si la solicitud existe. |
| `RSMONAPR` | `DECIMAL(13,0)` | Monto aprobado. |
| `RSFECVAL` | `DATE`, ISO | Fecha de valoración. |

El parámetro `pIdSol` identifica el registro; `pCodRes` devuelve el código. Si no se encuentra la clave, el RPG devuelve `R99` por parámetro y no llega a actualizar un registro.

## 4. Reglas de negocio caracterizadas

Las reglas de validación se aplican en este orden, después de encontrar la solicitud:

1. **Monto solicitado:** si `SOMONSOL <= 0`, resultado `R04`; monto aprobado cero.
2. **Motivo:** si no es `VI` ni `ED`, resultado `R01`; monto aprobado cero. `CA` no está habilitado: la subrutina de calamidad existe en el fuente, pero no se invoca.
3. **Saldo neto del legado:** calcula `abs(SOSALDO - SOEMBARG)`. Si el resultado es exactamente cero, `R03`; monto aprobado cero. El uso de valor absoluto es una discrepancia con la regla funcional de saldo no negativo (ver §7).
4. **Antigüedad para vivienda (`VI`):** calcula `(año_rad − año_afi) × 12 + (mes_rad − mes_afi)`. Si el resultado es menor que 12, `R02`; monto aprobado cero. No compara el día del mes. Educación (`ED`) no invoca esta validación.
5. **Máximo base:** `truncar(saldo_neto × 0,90)` a pesos enteros, según la asignación al campo packed sin decimales del RPG.
6. **Tope por motivo:**
   - `VI`: máximo base.
   - `ED`: el menor entre máximo base y `SOMATRIC`. El RPG no valida que la matrícula sea positiva.
7. **Monto aprobado:** el menor entre `SOMONSOL` y el tope. Si es igual al solicitado, `A00`; si es menor, `A01`.
8. **Fecha de valoración:** para radicación en día 25 o anterior, conserva la fecha de radicación, aun si cae en fin de semana. Para fecha posterior al 25, empieza al día siguiente y avanza hasta un día de lunes a viernes que no esté en la tabla `FES` embebida en el RPG.

El monto de los resultados de rechazo es cero. En los rechazos de una solicitud existente, el RPG inicializa `RSFECVAL` a `0001-01-01` antes de validar; el CSV representa esas fechas como vacías. La representación externa debe confirmarse antes de diseñar el contrato del servicio.

El RPG no valida que saldo, embargos o matrícula sean no negativos. Por tanto, en la caracterización, una solicitud positiva puede terminar en `A01` con aprobado cero (por ejemplo, educación con matrícula cero o vivienda con saldo neto positivo cuyo 90% trunca a cero). Una matrícula negativa puede incluso producir un monto aprobado negativo con `A01`. Son consecuencias del código, no reglas de negocio aprobadas; no están cubiertas por los dorados y requieren decisión antes de exponerlas como contrato.

## 5. Códigos de resultado

| Código | Significado caracterizado | Observación |
|---|---|---|
| `A00` | Aprobación por el monto solicitado. | Solicitud menor o igual al tope. |
| `A01` | Aprobación parcial por un monto inferior al solicitado. | El tope por saldo o matrícula limita el retiro. |
| `R01` | Motivo no válido/no habilitado. | Incluye motivos distintos de `VI` y `ED`, como `CA`. |
| `R02` | No cumple antigüedad para vivienda. | Diferencia de meses calendario menor que 12. |
| `R03` | Sin saldo según la condición del RPG. | Se emite solo cuando `abs(saldo − embargos) == 0`. |
| `R04` | Monto solicitado inválido. | Se emite si el monto es cero o negativo. |
| `R99` | Solicitud no existe. | Solo se asigna a `pCodRes`; no hay registro que actualizar. |

## 6. Casos borde identificados

- Solicitud cero o negativa: `R04` (por ejemplo, `C065`, `C096`, `C105`).
- Motivo distinto de `VI`/`ED`, incluido `CA`: `R01` (por ejemplo, `C023`, `C083`, `C113`).
- Embargos iguales al saldo: `R03` según la condición del código; no hay una fila dorada que cubra este caso exacto.
- Embargos mayores que el saldo: el valor absoluto puede producir saldo neto positivo y aprobación; ocurre en `C034`, `C061`, `C170` y `C188`.
- Diferencia de año/mes igual a 12 pero menos de 12 meses transcurridos por día: vivienda pasa la validación del RPG; ejemplos `C014`, `C018`, `C078`, `C132` y `C134`.
- Si el 90% incluye fracción de peso, el resultado dorado refleja truncamiento: `C001` produce `98.798.321` a partir de un máximo de `98.798.321,772`.
- Si el tope es cero pero la solicitud es positiva, el flujo puede devolver `A01` con aprobado cero. Si la matrícula es negativa, el RPG puede devolver `A01` con monto negativo; ninguno de estos valores está cubierto por los casos dorados.
- Educación con monto solicitado superior a matrícula: se aprueba como máximo la matrícula (por ejemplo, `C002`).
- Educación no comprueba antigüedad de afiliación.
- Día 25 o anterior en fin de semana: se conserva la fecha original (por ejemplo, `C003`, radicada sábado).
- Día posterior al 25: el legado omite los festivos que no aparecen en su tabla embebida; los cinco conflictos con el calendario 2025–2027 están listados en §7.
- Clave inexistente: `R99`; no está representada en los 200 casos dorados.

## 7. Contradicciones y decisión de prevalencia

| Tema | Evidencia y contradicción | Prevalencia para caracterizar / decisión propuesta |
|---|---|---|
| Embargos mayores que saldo | El documento dice que el saldo neto nunca es negativo y que sin saldo se rechaza (`R03`). El RPG aplica valor absoluto. `C034`, `C061`, `C170` y `C188` tienen embargos mayores que saldo y los dorados aprueban montos. | **Objetivo de este reto:** mandan RPG + dorados. Aplicar saldo no negativo requiere aprobación y documentar las cuatro diferencias. |
| Redondeo del 90% | El documento pide redondear al peso más cercano. El destino `wMaxRet` es packed sin decimales y los dorados muestran truncamiento; en `C001`, el resultado es `98.798.321`, no `98.798.322`. Aplicar redondeo al más cercano cambia 21 salidas doradas. | **Objetivo de este reto:** manda el RPG/dorado y se trunca. Redondear requiere aprobación y documentar las 21 diferencias. |
| Antigüedad vivienda | El documento dice “mínimo un año”. El RPG compara año y mes, sin comparar días. Cinco casos (`C014`, `C018`, `C078`, `C132`, `C134`) pasan el legado/dorado aunque no haya transcurrido un año completo. | **Objetivo de este reto:** manda el RPG/dorado (diferencia de año-mes). Exigir 12 meses transcurridos requiere aprobación y documentar esas cinco diferencias. |
| Calendario de festivos | El RPG contiene 36 festivos, todos de 2023–2024; el CSV externo cubre 2025–2027. Si se usa el calendario externo, cambian cinco fechas doradas: `C024` 2026-05-01 → 2026-05-04; `C030` 2026-06-29 → 2026-06-30; `C080` 2026-11-02 → 2026-11-03; `C109` 2025-06-30 → 2025-07-01; `C115` 2026-06-29 → 2026-06-30. | **Objetivo de este reto:** usar el calendario embebido para reproducir los dorados. El CSV es una alternativa de negocio, no una regla “para fechas futuras”; adoptarlo requiere aprobación y documentar las cinco diferencias. |
| Catálogo de códigos | El RPG incluye `R04` y `R99`; el documento funcional solo lista hasta `R03`. Los dorados cubren `R04`, pero no una solicitud inexistente (`R99`). | El RPG manda para completar el catálogo actual; conservar `R99` en la especificación, sujeto a definir su representación en la interfaz del servicio. |
| Fecha en rechazo | El RPG escribe el centinela `0001-01-01` para un registro rechazado; `golden/casos.csv` deja la fecha vacía. Para `R99` no se actualiza registro. | Para comparar el CSV, vacío es la representación esperada. No asumir que el centinela debe exponerse como fecha de API; acordar si se representa como nulo/ausente. |
| Motivo `CA` | El documento lo marca “En evaluación”; el RPG no selecciona la subrutina de calamidad y los tres casos `CA` (`C083`, `C113`, `C123`) dan `R01`. | No hay contradicción para la paridad actual: `CA` no está habilitado y se rechaza. Si negocio decide activarlo, requiere una regla nueva; la subrutina comentada no basta para definirla. |

Para errores de validación, el orden importa: monto `<= 0` se evalúa antes que motivo y saldo. Por ejemplo, monto cero con motivo desconocido devuelve `R04`, no `R01`.

## 8. Criterios de aceptación (Gherkin)

Los escenarios con etiqueta `@paridad-legacy` describen el comportamiento actual. `@decision-negocio` marca discrepancias cuyo cambio requiere aprobación; `@caracterizacion-no-dorada` identifica bordes deducidos del fuente pero no cubiertos por el CSV.

```gherkin
# language: es
Característica: Simular retiro parcial de cesantías

  @paridad-legacy
  Escenario: No se encuentra la solicitud
    Dado un identificador que no existe en RETCESPF
    Cuando se ejecuta RETCES01
    Entonces el código devuelto es "R99"
    Y no se actualiza ningún registro

  @paridad-legacy
  Esquema del escenario: Rechazar monto solicitado no positivo
    Dado una solicitud existente con monto solicitado <monto>
    Cuando se ejecuta RETCES01
    Entonces el código es "R04"
    Y el monto aprobado es 0

    Ejemplos:
      | monto |
      | 0     |
      | -1    |

  @paridad-legacy
  Escenario: Rechazar motivo no activo
    Dado una solicitud existente con motivo "CA"
    Y monto solicitado positivo
    Cuando se ejecuta RETCES01
    Entonces el código es "R01"
    Y el monto aprobado es 0

  @paridad-legacy
  Escenario: Rechazar cuando saldo y embargos son iguales
    Dado una solicitud existente con saldo igual a embargos
    Y monto solicitado positivo
    Y motivo "ED"
    Cuando se ejecuta RETCES01
    Entonces el código es "R03"
    Y el monto aprobado es 0

  @paridad-legacy
  Escenario: Rechazar vivienda con diferencia menor a 12 meses calendario
    Dado una solicitud con motivo "VI" y saldo neto positivo
    Y la diferencia año-mes entre radicación y afiliación es 11
    Y el monto solicitado es positivo
    Cuando se ejecuta RETCES01
    Entonces el código es "R02"
    Y el monto aprobado es 0

  @paridad-legacy
  Escenario: Aceptar vivienda con 12 meses de diferencia calendario aunque falte un día para el año
    Dado una solicitud con motivo "VI", saldo neto suficiente y monto solicitado positivo
    Y fecha de afiliación 2025-10-18
    Y fecha de radicación 2026-10-17
    Cuando se ejecuta RETCES01
    Entonces la validación de antigüedad pasa por diferencia año-mes igual a 12
    Y el resultado no es "R02"

  @paridad-legacy
  Escenario: Educación no requiere antigüedad mínima
    Dado una solicitud con motivo "ED", matrícula positiva y saldo neto suficiente
    Y la fecha de afiliación es menos de 12 meses antes de la radicación
    Y el monto solicitado es positivo y no supera el tope
    Cuando se ejecuta RETCES01
    Entonces no se rechaza por antigüedad
    Y el código es "A00"

  @paridad-legacy
  Escenario: El monto inválido tiene precedencia sobre el motivo inválido
    Dado una solicitud existente con monto solicitado 0 y motivo "XX"
    Cuando se ejecuta RETCES01
    Entonces el código es "R04"
    Y no se evalúa el motivo para asignar el resultado

  @paridad-legacy
  Escenario: Aplicar el tope de matrícula a educación
    Dado una solicitud de educación con monto solicitado mayor que la matrícula
    Y la matrícula menor que el 90 por ciento del saldo neto según el legado
    Y la matrícula es positiva
    Cuando se ejecuta RETCES01
    Entonces el monto aprobado es igual a la matrícula
    Y el código es "A01"

  @paridad-legacy
  Escenario: Aprobar el monto solicitado cuando está dentro del tope
    Dado una solicitud válida de vivienda con antigüedad suficiente
    Y el monto solicitado es positivo y no supera el 90 por ciento truncado del saldo neto
    Cuando se ejecuta RETCES01
    Entonces el monto aprobado es igual al monto solicitado
    Y el código es "A00"

  @paridad-legacy
  Escenario: Truncar el máximo porcentual a pesos enteros
    Dado una solicitud válida de vivienda con antigüedad suficiente y saldo neto positivo
    Y cuyo 90 por ciento tiene fracción de peso
    Y el monto solicitado es mayor que ese máximo
    Cuando se ejecuta RETCES01
    Entonces el máximo aprobado es el 90 por ciento truncado a pesos enteros
    Y el código es "A01"

  @paridad-legacy @caracterizacion-no-dorada
  Escenario: Un tope cero puede producir aprobación parcial por cero
    Dado una solicitud válida de educación con saldo neto positivo y monto solicitado positivo
    Y matrícula certificada igual a 0
    Cuando se ejecuta RETCES01
    Entonces el monto aprobado es 0
    Y el código es "A01"
    Pero este borde no está cubierto por los casos dorados ni aprobado como regla de negocio

  @caracterizacion-no-dorada @decision-negocio
  Escenario: Una matrícula negativa puede propagarse al monto aprobado
    Dado una solicitud de educación con saldo neto positivo y monto solicitado positivo
    Y matrícula certificada igual a -1
    Cuando se ejecuta RETCES01
    Entonces el monto aprobado puede ser -1
    Y el código es "A01"
    Pero este resultado solo caracteriza la falta de validación del RPG y no es una regla aprobada

  @paridad-legacy
  Escenario: Conservar la fecha de radicación hasta el día 25 inclusive
    Dado una solicitud radicada el día 25 o antes, incluso en fin de semana
    Cuando la solicitud es aprobada
    Entonces la fecha de valoración es la fecha de radicación

  @paridad-legacy
  Escenario: Pasar al siguiente día hábil tras el día 25 sin conflicto de festivo
    Dado una solicitud aprobada radicada el 2025-11-26
    Cuando se calcula la fecha de valoración con la tabla del RPG
    Entonces la fecha de valoración es 2025-11-27

  @paridad-legacy @decision-negocio
  Esquema del escenario: El calendario 2025-2027 cambiaría resultados del legado
    Dado el caso dorado "<caso>" radicado el "<radicacion>"
    Cuando se conserva el calendario embebido del RPG
    Entonces la fecha de valoración coincide con el dorado "<fecha_dorada>"
    Pero con el CSV de festivos sería "<fecha_csv>"
    Y el objetivo predeterminado de este reto es conservar la fecha dorada

    Ejemplos:
      | caso | radicacion | fecha_dorada | fecha_csv |
      | C024 | 2026-04-30 | 2026-05-01   | 2026-05-04 |
      | C030 | 2026-06-26 | 2026-06-29   | 2026-06-30 |
      | C080 | 2026-10-30 | 2026-11-02   | 2026-11-03 |
      | C109 | 2025-06-27 | 2025-06-30   | 2025-07-01 |
      | C115 | 2026-06-26 | 2026-06-29   | 2026-06-30 |

  @caracterizacion @pendiente-contrato
  Escenario: La fecha de rechazo se representa distinto en RPG y en el CSV
    Dado un caso dorado rechazado para una solicitud existente
    Cuando se inspecciona el resultado del RPG y su fila dorada
    Entonces el RPG deja RSFECVAL en 0001-01-01
    Y la columna esperada_fecha_valoracion del CSV está vacía
    Y el mapeo al contrato del servicio queda pendiente de decisión

  @paridad-legacy @decision-negocio
  Escenario: El legado aplica valor absoluto cuando los embargos superan el saldo
    Dado una solicitud válida de vivienda con antigüedad suficiente
    Y los embargos superan el saldo y la diferencia absoluta es positiva
    Y el monto solicitado no supera el 90 por ciento truncado de esa diferencia
    Cuando se ejecuta RETCES01
    Entonces el código es "A00"
    Y el monto aprobado es igual al monto solicitado
    Pero la regla queda sujeta a confirmación del dueño de negocio
```

## 9. Preguntas para el dueño de negocio

1. Para el monto, ¿se prioriza paridad con RPG/dorados (valor absoluto de saldo menos embargos y truncamiento del 90%) o la intención del documento (saldo no negativo y redondeo al peso más cercano)? Son dos efectos observables distintos: 4 casos por embargos y 21 por redondeo.
2. ¿“Mínimo un año” para vivienda significa la diferencia año-mes usada por el RPG o 12 meses transcurridos considerando el día del mes? La segunda opción cambia cinco casos dorados.
3. ¿Se conserva el calendario embebido para la paridad del reto o se adopta el CSV 2025–2027 aunque cambie cinco fechas doradas? La spec establece el legado como objetivo predeterminado hasta que el panel apruebe esa corrección.

