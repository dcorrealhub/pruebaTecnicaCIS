# Especificación — Simulación de retiro parcial de cesantías

Modernización de `RETCES01` (RPG IV) a microservicio. Estado: **v1.0, con tres decisiones por confirmar con negocio** (sección 11).

## 1. Resumen

El servicio recibe una solicitud de retiro parcial, decide si se aprueba y devuelve código de resultado, monto aprobado y fecha de valoración.

El código RPG y los 200 casos dorados **coinciden en 200 de 200**: lo que hace hoy el legado está claro. Las contradicciones son entre ese comportamiento y el documento funcional de 2016. Se resuelven así:

| # | Contradicción | Manda | Casos afectados si se corrige | Impacto de corregir en los 200 casos |
| --- | --- | --- | --- | --- |
| D-01 | Embargo mayor que el saldo: el legado aprueba | **Documento** (se rechaza con R03) | 4 | −$15.220.000 aprobados |
| D-02 | Tabla de festivos sin datos desde 2025 | **Documento** + calendario 2025-2027 | 5 | $0; la valoración se corre 7 días en total |
| D-03 | Redondeo del máximo: el legado trunca | **Legado**, por confirmar | 21 | +$21 aprobados |
| D-04 | Antigüedad: el legado ignora el día del mes | **Legado**, por confirmar | 5 | −$101.840.500 aprobados |

**Resultado esperado: 191 casos idénticos al legado y 9 divergencias intencionales** (C024, C030, C034, C061, C080, C109, C115, C170 y C188). Cualquier otra diferencia es un defecto. Cada contradicción se controla con una política configurable (sección 7).

**Recomendación para negocio:** responder primero D-04. Es la de mayor impacto y la única en la que el legado podría estar aprobando dinero que el documento no permite sin que aquí se corrija.

## 2. Fuentes y cuál manda

| Fuente | Qué aporta | Límite |
| --- | --- | --- |
| `legacy/RETCES01.rpgle`, `RETCESPF.dds` | Comportamiento real en producción | Contiene defectos |
| `golden/casos.csv` | Evidencia de la salida actual | Reproduce los defectos; no cubre todas las ramas (sección 10) |
| `docs/reglas-negocio.md` v1.3 | Intención del negocio | Última revisión 2016; incompleto |
| `docs/festivos-colombia-2025-2027.csv` | Calendario vigente | Termina en 2027 |

**Criterio.** Por defecto manda el legado, porque es lo que hoy reciben los afiliados. Manda el documento solo si se cumplen las tres condiciones:

1. El documento tiene una regla explícita que el legado incumple.
2. Hay evidencia en el código de que es un defecto y no una decisión de diseño.
3. Corregirlo no exige interpretar la regla.

Si falta alguna, se conserva el legado y se pregunta. Detalle en [ADR-0001](../docs/adr/0001-fuente-que-manda.md).

## 3. Reglas de negocio

Las validaciones se aplican en el orden de la tabla y **la primera que falla termina el proceso**.

| Regla | Descripción | Origen |
| --- | --- | --- |
| **RN-01** Monto solicitado | Si `montoSolicitado <= 0`, rechazar con **R04**. | RPG (no está en el documento) |
| **RN-02** Motivo | Solo `VI` y `ED`, en mayúsculas. Cualquier otro, incluido `CA`, se rechaza con **R01**. | RPG + doc §2 |
| **RN-03** Saldo neto | `neto = saldoDisponible − valorEmbargos`. Si `neto <= 0`, rechazar con **R03**. | Doc §3.4 (D-01) |
| **RN-04** Máximo | `maximo = neto × 0,90`, truncado a pesos enteros. | RPG (D-03) |
| **RN-05** Antigüedad | Solo `VI`: `meses = (año rad − año afil) × 12 + (mes rad − mes afil)`. Si `meses < 12`, rechazar con **R02**. | RPG (D-04) |
| **RN-06** Tope por matrícula | Solo `ED`: `tope = min(maximo, valorMatricula)`. En `VI`, `tope = maximo`. `ED` no exige antigüedad. | RPG + doc §3.2 |
| **RN-07** Aprobación | `montoAprobado = min(montoSolicitado, tope)`. Si es igual al solicitado, **A00**; si es menor, **A01**. | RPG + doc §4 |
| **RN-08** Fecha de valoración | Si el día de radicación es **mayor que 25**, es el siguiente día hábil a partir del día posterior. Si no, es la misma fecha de radicación, **aunque no sea hábil**. | RPG + doc §5 |
| **RN-09** Día hábil | No es sábado, domingo ni festivo del calendario cargado. | RPG + calendario (D-02) |
| **RN-10** Rechazos | Todo rechazo lleva `montoAprobado = 0` y no tiene fecha de valoración. | RPG + casos dorados |
| **RN-11** Calendario sin datos | Con el calendario vigente, si RN-08 necesita un año sin festivos cargados, la simulación falla con error explícito. Nunca se asume que no hay festivos. | Nueva (evita repetir D-02) |

```
Solicitud
   │
   ▼
RN-01 monto > 0 ──────── no ──► R04
   │ sí
   ▼
RN-02 motivo VI o ED ─── no ──► R01
   │ sí
   ▼
RN-03 neto > 0 ───────── no ──► R03
   │ sí
   ▼
RN-05 (solo VI) 12 meses  no ──► R02
   │ sí
   ▼
RN-04/06/07 tope y monto ─────► A00 (todo lo pedido) o A01 (menos)
   │
   ▼
RN-08/09 fecha de valoración
```

## 4. Modelo de datos

### Entrada

| Campo API | Campo RPG | Tipo | Validación de entrada (HTTP 400 si falla) |
| --- | --- | --- | --- |
| `fechaRadicacion` | `SOFECRAD` | fecha ISO | Obligatoria |
| `motivo` | `SOMOTIVO` 2A | texto | Obligatorio, 1 a 2 caracteres |
| `fechaAfiliacion` | `SOFECAFI` | fecha ISO | Obligatoria, no posterior a la radicación |
| `saldoDisponible` | `SOSALDO` 15P2 | decimal | Obligatorio, `>= 0`, máx. 13 enteros y 2 decimales |
| `valorEmbargos` | `SOEMBARG` 15P2 | decimal | Obligatorio, `>= 0`, máx. 13 enteros y 2 decimales |
| `valorMatricula` | `SOMATRIC` 13P0 | entero | `>= 0`, máx. 13 dígitos. Obligatorio si el motivo es `ED`; en los demás es opcional, no influye en el resultado y, si falta, se guarda 0 |
| `montoSolicitado` | `SOMONSOL` 13P0 | entero | Obligatorio, máx. 13 dígitos. **Cero y negativos se aceptan**: los resuelve RN-01 |

**Entrada inválida no es rechazo de negocio.** Un dato ausente o mal formado responde 400 y no se guarda. Un motivo desconocido o un monto en cero son solicitudes bien formadas: se procesan y devuelven R01 o R04, como en el legado.

Las restricciones de signo y de orden de fechas son nuevas; el RPG no las tenía. Ningún caso dorado las incumple.

### Salida

| Campo API | Campo RPG | Tipo | Nota |
| --- | --- | --- | --- |
| `id` | `SOIDSOL` 10A | UUID | Lo genera el servicio |
| `codigoResultado` | `RSCODRES` 3A | texto | Sección 5 |
| `montoAprobado` | `RSMONAPR` 13P0 | entero | 0 en rechazos |
| `fechaValoracion` | `RSFECVAL` | fecha ISO o `null` | El legado graba `0001-01-01` en rechazos; aquí es `null` |

| `reglasAplicadas` | No existe | lista | Reglas evaluadas y motivo del resultado. Ver abajo |

**`reglasAplicadas`** explica el resultado sin cambiarlo. Es determinista: lo produce el mismo código que decide, no un texto generado aparte.

- Contiene las reglas evaluadas, en orden, hasta la que determinó el resultado.
- Cada elemento tiene `regla` (ID de la sección 3), `resultado` (`CUMPLE`, `NO_CUMPLE` o `APLICADA`) y `detalle` en lenguaje de negocio.
- Si la regla depende de una política de la sección 7, incluye también `politica`.
- Se guarda con la simulación. La consulta devuelve la explicación original aunque la política cambie después.

Va siempre en el cuerpo: ningún contrato del reto define un esquema cerrado, y el campo se suma a los tres datos del legado sin alterarlos. Criterio en [ADR-0001](../docs/adr/0001-fuente-que-manda.md).

Ejemplo, caso C034:

```json
{
  "id": "3f2b8c1e-5d47-4a90-9b6e-1c7d2e8f4a55",
  "codigoResultado": "R03",
  "montoAprobado": 0,
  "fechaValoracion": null,
  "reglasAplicadas": [
    { "regla": "RN-01", "resultado": "CUMPLE", "detalle": "El monto solicitado es mayor que cero." },
    { "regla": "RN-02", "resultado": "CUMPLE", "detalle": "El motivo VI está activo." },
    { "regla": "RN-03", "resultado": "NO_CUMPLE", "politica": "RECHAZAR",
      "detalle": "Los embargos superan el saldo disponible en 84696978.89." }
  ]
}
```

Los importes usan decimal exacto (`BigDecimal`), nunca punto flotante. Se persisten la entrada, la salida y la fecha de creación de cada simulación.

### API

| Operación | Respuesta |
| --- | --- |
| `POST /api/v1/retiros-parciales/simulaciones` | 201 con el resultado y `Location`, **también en rechazos R01 a R04**. 400 si la entrada es inválida. 422 si falta calendario (RN-11) |
| `GET /api/v1/retiros-parciales/simulaciones/{id}` | 200 con la simulación. 404 con código R99 si no existe |

## 5. Códigos de resultado

| Código | Significado | En el documento | Casos dorados |
| --- | --- | --- | --- |
| A00 | Aprobado por el valor solicitado | Sí | 78 |
| A01 | Aprobado por un valor menor | Sí | 109 |
| R01 | Motivo no válido | Sí | 6 |
| R02 | No cumple antigüedad | Sí | 4 |
| R03 | Sin saldo disponible | Sí | **0** |
| R04 | Monto solicitado inválido | **No** | 3 |
| R99 | Solicitud no existe | **No** | 0 |

## 6. Contradicciones entre fuentes

### D-01 — Embargo mayor que el saldo · manda el documento

- **Legado:** `srNeto` calcula `%abs(SOSALDO - SOEMBARG)`. Un neto negativo se vuelve positivo y se aprueba el retiro.
- **Documento §3.4:** el neto nunca puede ser negativo; sin saldo tras embargos se rechaza con R03.
- **Casos dorados:** C034, C061, C170 y C188 aprueban $15.220.000 en total a afiliados sin saldo neto.
- **Por qué:** es un defecto con rastro. El comentario de 2016 dice que `%abs` se agregó para que el programa no se cayera, no por una regla de negocio. Conservarlo aprobaría dinero que está embargado.

### D-02 — Festivos vencidos · manda el documento

- **Legado:** la tabla `FES` tiene 36 fechas de 2023 y 2024. Desde 2025 ningún festivo se reconoce.
- **Documento §5:** se valora el siguiente día **hábil**.
- **Casos dorados:** C024, C030, C080, C109 y C115 valoran en festivo. Ejemplo: C024 se valora el 2026-05-01, Día del Trabajo.
- **Por qué:** el algoritmo es correcto y solo faltó actualizar los datos. El calendario del servicio une la tabla del RPG (2023-2024) y el CSV (2025-2027), y RN-11 evita que vuelva a vencer en silencio.

### D-03 — Redondeo · manda el legado, por confirmar

- **Legado:** asignar a `packed(13:0)` sin redondeo explícito **trunca** los decimales.
- **Documento §4:** redondear al peso más cercano.
- **Casos dorados:** los 200 truncan. Redondear cambiaría 21 casos, siempre en $1.
- **Por qué:** el documento se contradice a sí mismo. Redondear hacia arriba supera el tope de "hasta el 90%" de §3.3; truncar siempre lo respeta. No hay evidencia de defecto y el efecto máximo es de $1.

### D-04 — Antigüedad mínima · manda el legado, por confirmar

- **Legado:** resta años y meses e ignora el día. Afiliarse el 2025-10-31 y radicar el 2026-10-01 cuenta como 12 meses.
- **Documento §3.1:** "mínimo un año de afiliación", sin decir cómo se cuenta.
- **Casos dorados:** C014, C018, C078, C132 y C134 se aprueban con menos de un año exacto. Con fecha exacta serían R02.
- **Por qué:** la lectura literal del documento apunta a fecha exacta, así que **puede ser un defecto**. Pero contar por meses calendario también es una práctica posible, no hay evidencia en el código, y cambiarlo rechazaría a afiliados que hoy se aprueban. Lo decide negocio.

### Omisiones del documento

- **D-05:** R04 y R99 no aparecen. Se conservan, porque el legado los emite.
- **D-06:** el documento no define el orden de validación. Manda el del RPG: R04, R01, R03, R02.
- **D-07:** `CA` figura "en evaluación" y `srCalamidad` (tope del 50% del máximo) existe, pero nunca se invoca: "pendiente concepto jurídica, no activar". C083, C113 y C123 confirman R01. **No se migra ese código.**

## 7. Políticas configurables

Las cuatro reglas en contradicción se implementan aisladas, cada una detrás de una política. Cambiar una no toca las demás ni el resto del dominio.

| Contradicción | Regla | Propiedad (`retiros.reglas.*`) | Valor aprobado | Alternativa |
| --- | --- | --- | --- | --- |
| D-01 | RN-03 | `embargos` | `RECHAZAR` | `LEGADO` (valor absoluto) |
| D-02 | RN-09 | `festivos` | `VIGENTE` (2023-2027) | `LEGADO` (solo la tabla del RPG) |
| D-03 | RN-04 | `redondeo` | `TRUNCAR` (igual al legado) | `PESO_CERCANO` |
| D-04 | RN-05 | `antiguedad` | `MES_CALENDARIO` (igual al legado) | `FECHA_EXACTA` |

- Se cambian con una variable de entorno y un reinicio, sin recompilar. Ejemplo: `RETIROS_REGLAS_ANTIGUEDAD=FECHA_EXACTA`.
- **Nunca se eligen desde la petición.** Quien consulta no puede activar un defecto del legado.
- Un valor desconocido impide que el servicio arranque. Las políticas activas se registran en el log de inicio.
- `FECHA_EXACTA` exige 12 meses completos. Quien se afilió un 29 de febrero los cumple el 1 de marzo.
- `PESO_CERCANO` redondea los 50 centavos hacia arriba.
- Con `festivos=LEGADO` no aplica RN-11, porque se reproduce el comportamiento original.
- El dominio recibe las políticas como tipos propios; no lee configuración ni depende de Spring.

## 8. Pruebas de paridad y trazabilidad

**Paridad con las políticas aprobadas.** Los 200 casos generan 200 pruebas, todas en verde, de dos tipos:

| Tipo | Pruebas | Qué verifica |
| --- | --- | --- |
| Paridad exacta | 191 | Código, monto y fecha iguales a los del legado |
| Divergencia intencional | 9 | Resultado corregido, motivo (D-01 o D-02) y que **sí** difiere del legado |

El reporte debe decir "191 en paridad y 9 divergencias intencionales". **200 pruebas en verde no es 200 de paridad** y no se presenta así.

| Caso | Motivo | Legado | Esperado |
| --- | --- | --- | --- |
| C024 | D-02 | A01, 7755000, 2026-05-01 | A01, 7755000, **2026-05-04** |
| C030 | D-02 | A00, 31824000, 2026-06-29 | A00, 31824000, **2026-06-30** |
| C080 | D-02 | A01, 17963000, 2026-11-02 | A01, 17963000, **2026-11-03** |
| C109 | D-02 | A00, 48942000, 2025-06-30 | A00, 48942000, **2025-07-01** |
| C115 | D-02 | A01, 2559000, 2026-06-29 | A01, 2559000, **2026-06-30** |
| C034 | D-01 | A00, 2612000, 2025-08-08 | **R03, 0, sin fecha** |
| C061 | D-01 | A00, 6877000, 2026-06-19 | **R03, 0, sin fecha** |
| C170 | D-01 | A00, 1420000, 2026-02-17 | **R03, 0, sin fecha** |
| C188 | D-01 | A00, 4311000, 2026-09-01 | **R03, 0, sin fecha** |

**Paridad con todo en modo legado.** Una segunda prueba usa `LEGADO`, `LEGADO`, `TRUNCAR` y `MES_CALENDARIO`, y exige 200 de 200 iguales. Demuestra que la migración es fiel y que las 9 divergencias salen solo de las políticas.

**Cada política por separado.** Partiendo del modo legado, activar solo una corrección cambia exactamente estos casos:

| Política | Casos que cambian |
| --- | --- |
| `embargos=RECHAZAR` | C034, C061, C170, C188 |
| `festivos=VIGENTE` | C024, C030, C080, C109, C115 |
| `redondeo=PESO_CERCANO` | C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197 |
| `antiguedad=FECHA_EXACTA` | C014, C018, C078, C132, C134 |

C018 y C078 están en dos listas: con ambas políticas activas prevalece R02.

**Trazabilidad.** Cada regla RN tiene al menos una prueba etiquetada con su ID (`@Tag("RN-03")`), y el código que la implementa cita el mismo ID. Una regla sin prueba etiquetada es motivo de rechazo en revisión.

## 9. Criterios de aceptación

Los escenarios con identificador `C###` usan ese caso dorado. Los marcados *sintético* cubren ramas que los casos dorados no ejercitan.

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Escenario: Aprobación total (RN-07, C003)
    Dado un afiliado con saldo 22212395.12 y embargos 8591500.05
    Cuando simula un retiro VI de 1300000
    Entonces el código es "A00" y el monto aprobado es 1300000

  Escenario: Aprobación parcial con máximo truncado (RN-04, RN-07, C001)
    Dado un afiliado con saldo 150847591.79 y embargos 41071678.71
    Cuando simula un retiro VI de 107668404
    Entonces el código es "A01" y el monto aprobado es 98798321

  Escenario: Educación topada por la matrícula (RN-06, C002)
    Dado un afiliado con saldo 80326654.62, embargos 23497585.40 y matrícula 9490000
    Cuando simula un retiro ED de 39522000
    Entonces el código es "A01" y el monto aprobado es 9490000

  Escenario: Educación topada por el 90% cuando la matrícula es mayor (RN-06, C015)
    Dado un afiliado con saldo 4420367.31, embargos 0 y matrícula 10974000
    Cuando simula un retiro ED de 8431559
    Entonces el código es "A01" y el monto aprobado es 3978330

  Escenario: Educación no exige antigüedad (RN-06, sintético)
    Dado un afiliado desde 2026-03-01 con saldo 1000000, embargos 0 y matrícula 600000
    Cuando simula el 2026-03-10 un retiro ED de 500000
    Entonces el código es "A00" y el monto aprobado es 500000

  Esquema del escenario: Rechazos (RN-01, RN-02, RN-05, RN-10)
    Dado el caso dorado <caso>
    Cuando se simula
    Entonces el código es "<codigo>", el monto aprobado es 0 y no hay fecha de valoración
    Ejemplos:
      | caso | codigo | motivo del rechazo         |
      | C065 | R04    | monto en cero              |
      | C105 | R04    | monto negativo             |
      | C162 | R01    | motivo desconocido XX      |
      | C083 | R01    | calamidad no está activa   |
      | C041 | R02    | menos de 12 meses          |

  Escenario: Embargo mayor que el saldo (RN-03, D-01, C034)
    Dado un afiliado con saldo 129823063.35 y embargos 214520042.24
    Cuando simula un retiro VI de 2612000
    Entonces el código es "R03", el monto aprobado es 0 y no hay fecha de valoración
    # El legado devuelve A00 por 2612000

  Escenario: Embargo igual al saldo (RN-03, sintético)
    Dado un afiliado con saldo 1000000 y embargos 1000000
    Cuando simula un retiro VI de 500000
    Entonces el código es "R03"

  Esquema del escenario: Orden de validación (D-06, sintético)
    Dada una solicitud que incumple <primera> y <segunda>
    Cuando se simula
    Entonces el código es "<codigo>"
    Ejemplos:
      | primera           | segunda              | codigo |
      | monto en cero     | motivo desconocido   | R04    |
      | motivo CA         | neto en cero         | R01    |
      | neto en cero      | antigüedad de 2 meses | R03   |

  Esquema del escenario: Antigüedad por meses calendario (RN-05, D-04)
    Dado un afiliado desde <afiliacion> con saldo suficiente
    Cuando simula un retiro VI el <radicacion>
    Entonces el código es "<codigo>"
    Ejemplos:
      | afiliacion | radicacion | codigo | caso      |
      | 2025-10-18 | 2026-10-17 | A00    | C014      |
      | 2025-10-31 | 2026-10-01 | A00    | sintético |
      | 2025-10-01 | 2026-09-30 | R02    | sintético |

  Esquema del escenario: Fecha de valoración (RN-08, RN-09, D-02)
    Dada una solicitud aprobable radicada el <radicacion>
    Cuando se simula
    Entonces la fecha de valoración es <valoracion>
    Ejemplos:
      | radicacion | valoracion | situación                              | caso      |
      | 2026-09-25 | 2026-09-25 | día 25: no se mueve                    | C124      |
      | 2025-02-08 | 2025-02-08 | sábado antes del corte: no se mueve    | C003      |
      | 2025-11-26 | 2025-11-27 | después del corte, día siguiente hábil | C002      |
      | 2025-11-28 | 2025-12-01 | salta el fin de semana                 | C164      |
      | 2026-04-30 | 2026-05-04 | salta festivo y fin de semana          | C024      |
      | 2025-06-27 | 2025-07-01 | salta fin de semana y lunes festivo    | C109      |
      | 2026-12-31 | 2027-01-04 | cambia de año                          | sintético |

  Escenario: Año sin calendario cargado (RN-11, sintético)
    Dada una solicitud aprobable radicada el 2027-12-31
    Cuando se simula
    Entonces la respuesta es 422, indica que falta el calendario de 2028 y no se guarda nada

  Escenario: Entrada mal formada
    Dada una solicitud sin fecha de radicación
    Cuando se envía al servicio
    Entonces la respuesta es 400, nombra el campo inválido y no se guarda nada

  Escenario: Consulta de una simulación guardada
    Dada una simulación creada
    Cuando se consulta por su id
    Entonces la respuesta es 200 con el mismo resultado

  Escenario: Consulta de una simulación inexistente (R99)
    Cuando se consulta un id que no existe
    Entonces la respuesta es 404 con el código "R99"

  Escenario: La respuesta explica el rechazo (reglasAplicadas, C034)
    Dada la solicitud del caso C034
    Cuando se simula
    Entonces reglasAplicadas contiene RN-01, RN-02 y RN-03, en ese orden
    Y RN-03 figura como "NO_CUMPLE" con la política "RECHAZAR"

  Escenario: Paridad con las políticas aprobadas
    Dados los 200 casos de golden/casos.csv
    Cuando se ejecutan contra el dominio
    Entonces 191 coinciden con el legado en código, monto y fecha
    Y los 9 casos de la sección 8 dan el resultado corregido con su motivo

  Escenario: Paridad total en modo legado
    Dadas las cuatro políticas con el comportamiento del legado
    Cuando se ejecutan los 200 casos
    Entonces los 200 coinciden en código, monto y fecha

  Esquema del escenario: Revertir una política sin recompilar (sección 7)
    Dado el servicio con <propiedad> en <valor> y las demás en su valor aprobado
    Cuando se simula el caso <caso>
    Entonces el código es "<codigo>" y el monto aprobado es <monto>
    Ejemplos:
      | propiedad  | valor        | caso | codigo | monto    |
      | embargos   | LEGADO       | C034 | A00    | 2612000  |
      | redondeo   | PESO_CERCANO | C001 | A01    | 98798322 |
      | antiguedad | FECHA_EXACTA | C014 | R02    | 0        |

  Escenario: Política con valor desconocido
    Dado retiros.reglas.redondeo con un valor que no existe
    Cuando arranca el servicio
    Entonces el arranque falla e indica la propiedad inválida
```

## 10. Casos borde y cobertura

Pasar los 200 casos dorados **no basta**: estas situaciones no aparecen en ellos y necesitan prueba unitaria.

| Situación | Comportamiento especificado |
| --- | --- |
| Ningún caso produce R03 | RN-03, con neto cero y negativo |
| Ninguna fecha es de 2023-2024: la tabla de festivos del RPG no se ejercita | RN-09, con al menos un festivo de 2024 |
| Ningún caso ED tiene menos de un año de afiliación | RN-06: se aprueba |
| Ningún rechazo incumple dos reglas de forma que pruebe todo el orden | D-06 |
| ED con matrícula 0 | A01 por $0, como el legado (pregunta 4) |
| Neto entre $0,01 y $1,11: el máximo trunca a 0 | A01 por $0, como el legado (pregunta 4) |
| Monto igual al máximo | A00; un peso más, A01 |
| Motivo en minúsculas (`vi`) | R01, como el legado |

## 11. Preguntas para el dueño de negocio

**Para el panel (máximo 3), por impacto:**

1. **Antigüedad (D-04).** ¿"Mínimo un año" se cumple en la fecha exacta del aniversario o basta con llegar al mismo mes? *Supuesto: mismo mes, como hoy. Si es fecha exacta, 5 casos por $101.840.500 pasan a R02.*
2. **Embargos (D-01).** ¿Confirman que un embargo mayor que el saldo debe rechazarse con R03, aunque hoy el sistema lo aprueba? *Supuesto: sí. Son 4 casos por $15.220.000.*
3. **Redondeo (D-03).** ¿El máximo se trunca o se redondea al peso, aun si supera el 90% por centavos? *Supuesto: se trunca. Si se redondea, cambian 21 casos en $1.*

**Para después, sin bloquear:**

4. ¿Una aprobación por $0 (matrícula en cero o neto menor a $1,12) debería ser un rechazo? ¿Con qué código?
5. ¿Jurídica ya emitió concepto sobre calamidad doméstica? ¿Se mantiene el tope del 50%?
6. ¿Quién actualiza el calendario de festivos cada año?
7. ¿Hay que revisar las simulaciones ya entregadas con D-01 y D-02?
8. Antes del día 25, ¿es correcto valorar en sábado, domingo o festivo? Código y documento coinciden en que sí.

## 12. Fuera de alcance

Activar calamidad (D-07), radicar la solicitud formal, migrar datos históricos de `RETCESPF` y autenticación de usuarios.
