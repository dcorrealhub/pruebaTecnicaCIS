# Especificación — Simulación de retiro parcial de cesantías (RETCES01)

Versión 0.1 · 22/12/2026 · Estado: **aprobada**.

Datos y reglas ficticios. Cualquier lectura regulatoria (en especial embargos) es orientativa y debe
validarse con el área jurídica o de cumplimiento de Protección.

## 1. Fuentes y criterio de precedencia

| Sigla | Fuente |
| --- | --- |
| COD | `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds` |
| DOC | `docs/reglas-negocio.md` (v1.3, 2016) |
| CAL | `docs/festivos-colombia-2025-2027.csv` |
| GOL | `golden/casos.csv` (200 casos, salida actual del legado) |

1. Por defecto mandan **COD + GOL**: el objetivo es paridad funcional y describen lo que pasa hoy.
2. Manda **DOC o CAL** solo cuando el comportamiento del legado es un defecto evidente con impacto
   económico o legal. Cada excepción queda como decisión (D-xx) con sus casos divergentes.

Resultado de ejecutar las reglas sobre GOL (script desechable):

| Modo | Uso | Coincidencias |
| --- | --- | --- |
| Objetivo (con D-01 y D-02) | **Producción** | 191/200; las 9 diferencias son intencionales |
| Legado (COD tal cual) | Solo demostrar paridad | 200/200 |

## 2. Reglas

Se evalúan en el orden numérico. La primera que rechaza termina la evaluación.

### Validaciones

- **RN-01** Consultar una simulación inexistente devuelve `R99`.
- **RN-02** Monto solicitado ≤ 0 devuelve `R04`.
- **RN-03** Motivo distinto de `VI` o `ED` (comparación exacta, sensible a mayúsculas) devuelve `R01`.
  `CA` está en evaluación y se rechaza.
- **RN-04** Saldo neto = saldo disponible − embargos. Si es ≤ 0 devuelve `R03` (ver D-01).
- **RN-05** Solo `VI`: si los meses de antigüedad son menores que 12 devuelve `R02`.
  Meses = (año radicación − año afiliación) × 12 + (mes radicación − mes afiliación). El día se ignora.
- **RN-06** `ED` no exige antigüedad.

### Cálculo del monto

- **RN-07** Máximo retirable = saldo neto × 0,90, **truncado** a pesos enteros.
- **RN-08** Tope: en `VI`, el máximo retirable; en `ED`, el menor entre el máximo y la matrícula.
- **RN-09** Monto aprobado = menor entre lo solicitado y el tope.
- **RN-10** `A00` si el aprobado es igual al solicitado; `A01` si es menor (incluso si es 0).

### Fecha de valoración

- **RN-11** Solo se calcula en `A00` y `A01`. En rechazos no hay fecha y el monto es 0.
- **RN-12** Radicación en día 1 a 25: fecha de valoración = fecha de radicación, aunque no sea hábil.
- **RN-13** Radicación en día 26 o posterior: primer día posterior a la radicación que no sea sábado,
  domingo ni festivo (ver D-02).

## 3. Contradicciones y decisiones

| ID | Tema | COD | DOC / CAL | GOL | Manda y por qué |
| --- | --- | --- | --- | --- | --- |
| D-01 | Embargos ≥ saldo | `%abs`: aprueba si son mayores | `R03` | Aprueba (C034, C061, C170, C188) | **DOC. Resuelta por negocio.** Liberar dinero embargado es un riesgo legal y económico; el `%abs` parece un parche de una caída, no una regla |
| D-02 | Festivos desde 2025 | Tabla solo 2023-2024 | Día hábil; CAL trae 2025-2027 | Valora en festivo (C024, C030, C080, C109, C115) | **DOC + CAL. Resuelta por negocio.** Un festivo no es día hábil; la tabla venció. No se fuerza la paridad |
| D-03 | Redondeo | Trunca | Al peso más cercano | Trunca (21 casos lo distinguen, p. ej. C001) | **COD + GOL.** Redondear hacia arriba puede superar el 90 % que el mismo DOC fija |
| D-04 | Antigüedad | Meses calendario | "Mínimo un año" | Meses calendario (C014, C018, C078, C132, C134) | **COD + GOL. Resuelta por negocio.** Se calcula solo con año y mes; la mejora queda como deuda técnica (DT-01) |
| D-05 | Códigos `R04` y `R99` | Los devuelve | No los define | `R04` en C065, C096, C105; `R99` sin casos | **COD.** DOC está incompleto |
| D-06 | Motivo `CA` | No se atiende | "En evaluación" | `R01` | **COD + GOL.** `srCalamidad` está marcada "NO ACTIVAR" |

D-01 cambia a `R03` los 4 casos. D-02 mueve la fecha al día hábil siguiente en los 5 casos.
No hay solapamiento entre ambos grupos.

**Paridad demostrable:** la política de saldo neto y el calendario son puertos del dominio. La prueba de
paridad corre en modo legado (espera 200/200) y en modo objetivo (espera 191/200 y verifica que las
diferencias sean exactamente esas 9). En producción solo se usa el modo objetivo.

## 4. Códigos de resultado

| Código | Significado | Fuente |
| --- | --- | --- |
| A00 | Aprobado por el valor solicitado | COD, DOC |
| A01 | Aprobado por un valor menor | COD, DOC |
| R01 | Motivo no válido | COD, DOC |
| R02 | No cumple antigüedad | COD, DOC |
| R03 | Sin saldo disponible | COD, DOC |
| R04 | Monto solicitado inválido | COD |
| R99 | Solicitud no existe | COD |

## 5. Modelo de datos

El registro legado mezcla entrada y resultado. No contiene datos de identificación del afiliado y el
servicio nuevo tampoco los pide.

| Campo nuevo | Legado | Tipo | Validación de formato |
| --- | --- | --- | --- |
| `id` | `SOIDSOL` | UUID generado | — |
| `fechaRadicacion` | `SOFECRAD` | fecha ISO | obligatorio |
| `motivo` | `SOMOTIVO` | texto, máx. 2 | obligatorio; el valor lo juzga RN-03 |
| `fechaAfiliacion` | `SOFECAFI` | fecha ISO | obligatorio |
| `saldoDisponible` | `SOSALDO` | decimal(15,2) | obligatorio, ≥ 0 |
| `valorEmbargos` | `SOEMBARG` | decimal(15,2) | obligatorio, ≥ 0 |
| `valorMatricula` | `SOMATRIC` | entero, 13 dígitos | obligatorio, ≥ 0 |
| `montoSolicitado` | `SOMONSOL` | entero, 13 dígitos | obligatorio; el signo lo juzga RN-02 |
| `codigoResultado` | `RSCODRES` | texto(3) | salida |
| `montoAprobado` | `RSMONAPR` | entero, 13 dígitos | salida; 0 en rechazos |
| `fechaValoracion` | `RSFECVAL` | fecha o nulo | salida; reemplaza `0001-01-01` por nulo |

Contrato:

- `POST /api/v1/retiros-parciales/simulaciones` (comando): crea y persiste. `201` tanto en aprobación
  como en rechazo de negocio (`R01` a `R04`).
- `GET /api/v1/retiros-parciales/simulaciones/{id}` (consulta): `200`, o `404` con `R99`.
- Error de formato: `400` con mensaje genérico, sin reflejar la entrada.
- Calendario sin cobertura (fuera de 2023-2027): el `422` aplica solo cuando hay que consultar el calendario,
  es decir, con radicación desde el día 26. El `POST` responde con mensaje fijo, sin devolver la fecha
  recibida, y no persiste la simulación. Hasta el día 25 la fecha de valoración es la de radicación (RN-12).
- Los logs no incluyen saldos, embargos ni montos.

## 6. Casos borde

| Caso | Resultado esperado | En GOL |
| --- | --- | --- |
| Radicación día 25 | Mismo día | Sí (C020 y 6 más) |
| Radicación día ≤ 25 en festivo o fin de semana | Mismo día | Sí (C003, C004) |
| Antigüedad de 12 meses calendario sin un año completo | Aprueba | Sí (C014) |
| Embargos > saldo | `R03` (legado aprueba) | Sí (C034) |
| Embargos = saldo | `R03` | No |
| Neto tan pequeño que el 90 % trunca a 0 | `A01`, monto 0 | No |
| `ED` con matrícula 0 | `A01`, monto 0 | No |
| `ED` con menos de 12 meses | Aprueba | No |
| Monto y motivo inválidos a la vez | `R04` | No |
| Afiliación posterior a la radicación | `VI`: `R02`; `ED`: continúa | No |
| Saldo, embargos o matrícula negativos | `400` (nuevo; el legado no valida) | No |
| Radicación desde el día 26 con valoración fuera de los años con calendario (2023-2027) | Error explícito, sin fecha calculada | No |

Los casos sin cobertura en GOL requieren prueba unitaria propia. El calendario objetivo une la tabla
del programa (2023-2024) con CAL (2025-2027).

## 7. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  # @objetivo: comportamiento de producción. @legado: solo para demostrar paridad.

  Esquema del escenario: Resultado de la simulación
    Dada una solicitud con radicación <radicacion>, motivo "<motivo>" y afiliación <afiliacion>
    Y saldo <saldo>, embargos <embargos>, matrícula <matricula> y monto solicitado <solicitado>
    Cuando se simula el retiro
    Entonces el código es "<codigo>"
    Y el monto aprobado es <aprobado>
    Y la fecha de valoración es "<valoracion>"

    @legado @objetivo
    Ejemplos: aprobaciones
      | radicacion | motivo | afiliacion | saldo        | embargos    | matricula | solicitado | codigo | aprobado | valoracion |
      | 2025-02-08 | VI     | 2006-11-12 | 22212395.12  | 8591500.05  | 0         | 1300000    | A00    | 1300000  | 2025-02-08 |
      | 2025-09-24 | VI     | 2009-03-28 | 150847591.79 | 41071678.71 | 0         | 107668404  | A01    | 98798321 | 2025-09-24 |
      | 2025-11-26 | ED     | 2018-02-15 | 80326654.62  | 23497585.40 | 9490000   | 39522000   | A01    | 9490000  | 2025-11-27 |
      | 2026-10-17 | VI     | 2025-10-18 | 103032869.42 | 0.00        | 0         | 5466000    | A00    | 5466000  | 2026-10-17 |

    @legado @objetivo
    Ejemplos: rechazos
      | radicacion | motivo | afiliacion | saldo        | embargos     | matricula | solicitado | codigo | aprobado | valoracion |
      | 2025-03-26 | VI     | 2011-05-14 | 61356641.40  | 0.00         | 0         | -50000     | R04    | 0        |            |
      | 2025-08-04 | CA     | 2018-02-11 | 144740906.22 | 0.00         | 0         | 16779000   | R01    | 0        |            |
      | 2025-10-02 | VI     | 2025-05-09 | 98767226.79  | 0.00         | 0         | 98007304   | R02    | 0        |            |

    @objetivo
    Ejemplos: embargos superiores al saldo se rechazan
      | radicacion | motivo | afiliacion | saldo        | embargos     | matricula | solicitado | codigo | aprobado | valoracion |
      | 2025-08-08 | VI     | 2022-09-02 | 129823063.35 | 214520042.24 | 0         | 2612000    | R03    | 0        |            |

    @legado
    Ejemplos: embargos superiores al saldo se aprueban
      | radicacion | motivo | afiliacion | saldo        | embargos     | matricula | solicitado | codigo | aprobado | valoracion |
      | 2025-08-08 | VI     | 2022-09-02 | 129823063.35 | 214520042.24 | 0         | 2612000    | A00    | 2612000  | 2025-08-08 |

  @objetivo
  Escenario: La valoración salta un festivo
    Dada una solicitud aprobable radicada el 2026-04-30
    Cuando se simula el retiro
    Entonces la fecha de valoración es "2026-05-04"

  @legado
  Escenario: La valoración ignora un festivo sin calendario vigente
    Dada una solicitud aprobable radicada el 2026-04-30
    Cuando se simula el retiro
    Entonces la fecha de valoración es "2026-05-01"

  @legado @objetivo
  Escenario: Simulación inexistente
    Cuando se consulta un identificador que no existe
    Entonces la respuesta es 404 con código "R99"

  @objetivo
  Escenario: Entrada con formato inválido
    Dada una solicitud con saldo disponible negativo
    Cuando se envía la simulación
    Entonces la respuesta es 400
    Y no se persiste ninguna simulación
```

## 8. Preguntas resueltas

| Pregunta | Respuesta de negocio | Decisión |
| --- | --- | --- |
| Si los embargos igualan o superan el saldo, ¿se rechaza? | Sí, con `R03` | D-01 |
| ¿La valoración posterior al día 25 debe saltar los festivos? | Sí, con CAL (2025-2027) junto a la tabla del programa (2023-2024). No se fuerza la paridad; la diferencia se documenta | D-02 |
| ¿"Un año" son meses calendario o meses cumplidos al día? | Solo año y mes, igual que el legado | D-04 |

## 9. Preguntas abiertas

1. ¿`ED` debe exigir antigüedad mínima?
2. ¿Una aprobación en 0 debe ser `A01` o un rechazo?
3. ¿La simulación debe evitar la valoración en días no hábiles cuando se radica hasta el día 25?
4. ¿Hay fecha prevista para activar calamidad doméstica (`CA`)?

## 10. Deuda técnica

Comportamientos que se conservan o quedan pendientes a propósito.

| ID | Deuda | Impacto |
| --- | --- | --- |
| DT-01 | La antigüedad ignora el día: se aprueba con 11 meses y pocos días | Puede aprobar antes de cumplir el año |
| DT-02 | `ED` no exige antigüedad | Pendiente de confirmar que sea intencional |
| DT-03 | Se puede aprobar en 0 (`A01`) con matrícula 0 o neto ínfimo | Respuesta confusa para el afiliado |
| DT-04 | Hasta el día 25 la valoración puede caer en fin de semana o festivo | Fecha de valoración no hábil |
| DT-05 | No se valida que la afiliación sea anterior a la radicación; en `ED` la solicitud continúa | Acepta datos incoherentes |
| DT-06 | El calendario es estático y termina en 2027 | Requiere responsable y actualización antes de 2028 |

## 11. Supuestos

- COD es la versión que hoy corre en producción y GOL es su salida real.
- El servicio nuevo recibe los datos de la solicitud; no lee `RETCESPF`. Por eso `R99` queda en la consulta.
- El calendario tiene mantenimiento anual con responsable definido.

## 12. Seguridad

- **Datos personales:** el modelo, las pruebas y los logs no incluyen datos que identifiquen al afiliado.
- **Logs:** no registran saldos, embargos, matrícula ni montos.
- **Validación de entradas:** se valida en la capa de entrada; un error de formato responde `400` con un
  mensaje genérico, sin reflejar la entrada ni detalles internos.
- **Secretos:** ninguno en el repositorio; las credenciales van por variables de entorno.
- **Embargos:** la regla D-01 es orientativa hasta que la valide el área jurídica o de cumplimiento.

## 13. Dependencias, riesgos y Definition of Done

**Dependencias:** el calendario de festivos necesita mantenimiento anual, con responsable asignado.

**Riesgos:** si el calendario no se actualiza antes de 2028, las valoraciones posteriores al día 25 que
caigan fuera de cobertura devolverán error.

**Definition of Done:**

- Paridad demostrada: 200/200 en modo legado y 191/200 en modo objetivo, con las 9 diferencias explicadas.
- Pruebas en verde.
- Pipeline en verde.
