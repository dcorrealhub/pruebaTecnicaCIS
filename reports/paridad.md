# Reporte de paridad: RETCES01

Fecha: 22/12/2026. Reglas: `spec/spec.md`. Decisiones: ADR 0001 y ADR 0002, en `docs/adr/`.

## Resultado

**191 de 200 casos dorados coinciden** en código, monto aprobado y fecha de valoración. **Las 9 diferencias son deliberadas y están explicadas**; no hay ninguna sin explicar.

Antes de aplicar las dos correcciones, el servicio reproducía los 200 casos. Las diferencias vienen de esas decisiones, no de errores de la migración.

| Comprobación | Resultado |
| --- | --- |
| `ParidadTest`: dominio y calendario reales, sin Spring | 191 iguales, 9 explicadas, 0 sin explicar |
| Comparador independiente `CompararCsv.java` | Los mismos 191 y los mismos 9 casos |
| Servicio completo por HTTP con PostgreSQL 16 | 191 iguales |
| `GET` de cada simulación frente a la respuesta de su `POST` | 200 de 200 |

## Diferencias

### Embargo mayor que el saldo: 4 casos

| Caso | Saldo | Embargos | Legado | Servicio |
| --- | --- | --- | --- | --- |
| C034 | 129.823.063,35 | 214.520.042,24 | A00 por 2.612.000 | R03 |
| C061 | 116.672.394,99 | 154.145.661,07 | A00 por 6.877.000 | R03 |
| C170 | 143.174.167,33 | 190.476.329,23 | A00 por 1.420.000 | R03 |
| C188 | 152.605.572,93 | 187.877.814,95 | A00 por 4.311.000 | R03 |

**Por qué ocurre.** El programa calcula `%abs(SOSALDO - SOEMBARG)` (línea 116). Si el embargo supera el saldo, la resta es negativa y el valor absoluto la vuelve positiva. El control de "sin saldo" solo mira si es 0, así que nunca se activa. A mayor embargo, mayor monto permitido, incluso por encima del propio saldo.

**Qué hace el servicio.** No usa el valor absoluto: un saldo neto menor o igual a 0 responde R03, como pide el documento funcional. Los 4 casos sumaban 15.220.000 aprobados sin saldo disponible.

### Festivos de 2025 y 2026: 5 casos

El código y el monto coinciden; solo cambia la fecha de valoración.

| Caso | Radicación | Legado | Festivo que ignora | Servicio |
| --- | --- | --- | --- | --- |
| C024 | 30/04/2026 | 01/05/2026 | Día del Trabajo | 04/05/2026 |
| C030 | 26/06/2026 | 29/06/2026 | San Pedro y San Pablo | 30/06/2026 |
| C080 | 30/10/2026 | 02/11/2026 | Todos los Santos | 03/11/2026 |
| C109 | 27/06/2025 | 30/06/2025 | Sagrado Corazón / San Pedro y San Pablo | 01/07/2025 |
| C115 | 26/06/2026 | 29/06/2026 | San Pedro y San Pablo | 30/06/2026 |

**Por qué ocurre.** La tabla de festivos está escrita dentro del programa y se actualizó por última vez en enero de 2023: solo tiene 2023 y 2024. Los casos dorados son de 2025 y 2026, así que el programa toma esos festivos como días hábiles. Los casos dorados muestran fielmente lo que hace el programa; lo desactualizado es su tabla.

**Qué hace el servicio.** Usa los festivos de 2023 y 2024 del programa y los de 2025 a 2027 de `docs/festivos-colombia-2025-2027.csv`.

## Comportamientos del legado que se conservan

| Comportamiento | Casos que cambiarían al corregirlo |
| --- | --- |
| La antigüedad cuenta año y mes, sin mirar el día | 5: C014, C018, C078, C132, C134 |
| El máximo se trunca, no se redondea | 21, con 1 peso de diferencia |

Sobre la antigüedad: quien se afilia el 31/01/2025 cumple el 01/01/2026 con 335 días, y quien se afilia el 01/01/2025 no cumple el 31/12/2025 con 364. Se mantiene por decisión (`docs/deuda.md`, DL-2).

## Otras diferencias sin casos dorados

| Situación | Legado | Servicio |
| --- | --- | --- |
| Saldo, embargos o matrícula negativos | Los procesaría | Responde 400 (S-2) |
| Fechas de valoración anteriores al 02/01/2000 | No reconoce los sábados | Los salta (S-4) |

## Cómo repetirlo

```bash
mvn -B -f service/pom.xml verify

java .claude/skills/verificar-paridad/CompararCsv.java \
  golden/casos.csv service/target/paridad/obtenidos.csv \
  caso_id esperado_codigo=codigo esperado_monto_aprobado=monto_aprobado esperado_fecha_valoracion=fecha_valoracion
```

El comparador lista los 9 casos y termina con código 1, porque no conoce las decisiones. `ParidadTest` sí: acepta una diferencia solo si el embargo supera el saldo y la respuesta es R03, o si el legado valoró en un festivo y el código y el monto no cambian. Exige exactamente 4 y 5. No nombra ni excluye casos. Otra prueba fija las fechas corregidas exactas.

## Lo que los casos dorados no demuestran

Estas reglas no aparecen en ellos. Las cubren pruebas unitarias derivadas del código RPG:

| Regla o caso borde | Prueba |
| --- | --- |
| CB-07: embargo igual al saldo | `rechazaSinSaldo` |
| CB-06: 11 meses de antigüedad | `antiguedadPorMesCalendario` |
| CB-09: monto igual al tope | `comparaContraElTope` |
| CB-10, CB-11: orden de las validaciones | `montoAntesQueMotivo`, `saldoAntesQueAntiguedad` |
| CB-12, CB-18: aprobación por 0 pesos | `educacionLimitadaPorMatricula`, `truncaElMaximo` |
| CB-13, CB-14: educación sin antigüedad y afiliación posterior | `educacionSinAntiguedad`, `antiguedadPorMesCalendario` |
| CB-15: motivo en minúsculas | `rechazaMotivoNoValido` |
| CB-17: embargo mucho mayor que el saldo | `embargoIgualOMayorQueElSaldo` |
| RN-01: R99 | `inexistente` |

Se introdujeron ocho errores, uno a la vez, en una copia del código. Todos hicieron fallar alguna prueba:

| Error introducido | `ParidadTest` | Unitarias |
| --- | --- | --- |
| Volver al valor absoluto | Falla | Fallan |
| Redondear en lugar de truncar | Falla | Fallan |
| Excluir el día 25 del corte | Falla | Fallan |
| Exigir más de 12 meses | Falla | Fallan |
| Aceptar monto 0 | Falla | Fallan |
| Ignorar los festivos | Falla | Fallan |
| Tratar como parcial un monto igual al tope | **Pasa** | Fallan |
| Aceptar un saldo neto de 0 | **Pasa** | Fallan |

## No verificado

- El programa RPG no se ejecutó: no hay un AS400 disponible. La referencia es `golden/casos.csv`.
- La comparación por HTTP con PostgreSQL se hizo con un script temporal y no está en el pipeline (`docs/deuda.md`, DS-4).
