# Reporte de paridad — RETCES01

> Actualizado el 22/12/2026. Reglas y datos ficticios, solo para la prueba técnica.

## 1. Resultado de la paridad

**100% de paridad: 200 casos leídos, 200 coinciden, 0 difieren.** Se comparan código, monto y fecha de
valoración de cada caso.

| Dato | Valor |
| --- | --- |
| Ejecución | 22/12/2026, Java 21 |
| Prueba | `ParidadLegadoTest`, contra el dominio y sin base de datos |
| Fuente | `golden/casos.csv`, sin modificar |
| Comando | `mvn -B -f service/pom.xml test -Dtest=ParidadLegadoTest` |

La prueba falla si cambia el número de casos o si aparece una sola diferencia, e imprime el resultado:
`PARIDAD: 200 casos, 200 coinciden, 0 difieren`.

**Servicio completo.** El 22/12/2026 se ejecutó el caso C001 por la API contra PostgreSQL 16. Respondió
`A01`, 98.798.321 y 24/09/2025, igual que el legado. Es una comprobación puntual del montaje; la paridad
la demuestra la prueba automática.

![Caso C001 ejecutado por la API: A01, 98798321 y 2025-09-24](evidencias/c001-postgresql.png)

**Qué no prueba este 100%.** Ningún caso dorado ejercita `R03`, `R99` ni los festivos de 2023 y 2024
(DT-10). Se cubren aparte:

| Regla | Prueba |
| --- | --- |
| `R03` y el orden entre rechazos | `SimuladorRetiroTest` |
| `R99` | `SimulacionApiTest` |
| Salto de festivos de 2024 | `SimuladorRetiroTest` |
| Tabla de 36 festivos idéntica a la del RPG | `CalendarioFestivosCsvTest`, que lee el propio programa |

## 2. Deuda técnica

El servicio replica el legado, incluidos los comportamientos de esta lista. Se dejan reportados para que
el negocio decida; no se corrigen en esta migración (ver
[ADR 0001](../docs/adr/0001-paridad-por-defecto.md)).

"Casos" cuenta cuántos de los 200 casos dorados muestran el comportamiento. Las cifras salen de cruzar
el CSV con las reglas, antes de construir el servicio.

| Id | Tema | Prioridad | Casos |
| --- | --- | --- | --- |
| DT-01 | Aprueba retiros cuando el embargo supera el saldo | Alta | 4 |
| DT-02 | Antigüedad de vivienda contada por meses, no por año exacto | Alta | 5 |
| DT-03 | Tabla de festivos vencida desde 2025 | Alta | 5 |
| DT-04 | Trunca el máximo en vez de redondear | Baja | 21 |
| DT-05 | Aprueba solicitudes por valor cero | Media | 0 |
| DT-06 | Valora en día no hábil si se radica hasta el día 25 | Por confirmar | 50 |
| DT-07 | Motivo calamidad pendiente de concepto jurídico | Por confirmar | 3 |
| DT-08 | Documento funcional desactualizado | Baja | 3 |
| DT-09 | El legado no valida datos de entrada incoherentes | Media | 0 |
| DT-10 | Los casos dorados no cubren todas las reglas | Media | — |
| DT-11 | El servicio nuevo no tendrá autenticación | Alta | — |

### DT-01 — Aprueba retiros cuando el embargo supera el saldo

- **Qué pasa:** el neto se calcula con valor absoluto (`%ABS`, línea 116). Una deuda queda convertida en
  saldo a favor. El cambio se hizo en 2016 para evitar una caída del programa.
- **Qué debería pasar:** el documento (§3.4) ordena rechazar con `R03`.
- **Evidencia:** C034, C061, C170 y C188. En C034 el saldo es 129.823.063,35, el embargo
  214.520.042,24 y aprueba 2.612.000.
- **Acción sugerida:** rechazar con `R03` si el neto es menor o igual a cero, y revisar si hay retiros
  ya aprobados por esta causa.

### DT-02 — Antigüedad de vivienda contada por meses

- **Qué pasa:** se restan años y meses sin mirar el día (líneas 130-131). Quien se afilió el 31/01/2025
  cumple los "12 meses" el 01/01/2026, con solo 335 días.
- **Qué debería pasar:** el documento (§3.1) exige mínimo un año.
- **Evidencia:** C014, C018, C078, C132 y C134 se aprueban sin completar el año.
- **Acción sugerida:** exigir que la radicación no sea anterior a la fecha de afiliación más un año.
  Es preferible a contar 365 días, que se desajusta con los años bisiestos.

### DT-03 — Tabla de festivos vencida desde 2025

- **Qué pasa:** los festivos están escritos dentro del programa y solo cubren 2023 y 2024 (líneas
  188-224). Desde 2025 un festivo cuenta como día hábil, sin ningún aviso.
- **Qué debería pasar:** el documento (§5) exige el siguiente día hábil.
- **Evidencia:** solo cambia la fecha, no el código ni el monto.

| Caso | Radicación | Valora hoy | Con el calendario de referencia |
| --- | --- | --- | --- |
| C024 | 30/04/2026 | 01/05/2026 | 04/05/2026 |
| C030 y C115 | 26/06/2026 | 29/06/2026 | 30/06/2026 |
| C080 | 30/10/2026 | 02/11/2026 | 03/11/2026 |
| C109 | 27/06/2025 | 30/06/2025 | 01/07/2025 |

- **Acción sugerida:** sacar el calendario del código, cargar `docs/festivos-colombia-2025-2027.csv` y
  dar un error explícito cuando falte el calendario de un año.

### DT-04 — Trunca el máximo en vez de redondear

- **Qué pasa:** el 90% del neto pierde los decimales (línea 123).
- **Qué debería pasar:** el documento (§4) pide redondear al peso más cercano.
- **Evidencia:** 21 casos quedan un peso por debajo, entre ellos C001, C005, C012 y C015.
- **Acción sugerida:** corregir el documento y conservar el truncamiento, porque redondear hacia arriba
  puede superar por centavos el 90% permitido (§3.3).

### DT-05 — Aprueba solicitudes por valor cero

- **Qué pasa:** en educación con matrícula cero, o con un neto tan bajo que el máximo se trunca a cero,
  el resultado es `A01` con monto aprobado 0.
- **Evidencia:** lectura del código (líneas 88-99 y 144-149); ningún caso dorado lo muestra.
- **Acción sugerida:** definir con el negocio un rechazo para tope cero.

### DT-06 — Valora en día no hábil si se radica hasta el día 25

- **Qué pasa:** la búsqueda del día hábil solo se aplica después del día 25 (línea 167).
- **Qué dice el documento:** §5 indica que esas solicitudes "se valoran el mismo día". El legado cumple
  lo escrito, así que no es una contradicción sino una duda sobre la regla.
- **Evidencia:** 38 casos valorados en fin de semana, como C003, y 12 en festivo entre semana, como C004.
- **Acción sugerida:** confirmar con el negocio si se puede valorar en un día no hábil.

### DT-07 — Motivo calamidad pendiente de concepto jurídico

- **Qué pasa:** la rutina existe desde 2017 (50% del máximo, líneas 151-157), pero nunca se invoca y dice
  "NO ACTIVAR". El motivo `CA` se rechaza con `R01` (C083, C113 y C123).
- **Acción sugerida:** pedir una decisión jurídica. La rutina no se migra mientras tanto.

### DT-08 — Documento funcional desactualizado

- **Qué pasa:** `docs/reglas-negocio.md` no menciona `R04` (C065, C096 y C105) ni `R99`, y su sección de
  cálculo omite el tope de matrícula, que solo aparece en las condiciones.
- **Acción sugerida:** reemplazarlo por `spec/spec.md` como referencia vigente.

### DT-09 — El legado no valida datos de entrada incoherentes

- **Qué pasa:** con saldo negativo aprueba por el valor absoluto; con matrícula negativa aprobaría un
  monto negativo; y en educación no detecta una afiliación posterior a la radicación.
- **Evidencia:** lectura del código; ningún caso dorado trae esos datos.
- **Tratamiento en el servicio:** la API rechaza con `400` los saldos, embargos y matrículas negativos.
  Es la única diferencia deliberada y no afecta los 200 casos. La fecha incoherente queda como deuda.

### DT-10 — Los casos dorados no cubren todas las reglas

- **Qué pasa:** ningún caso espera `R03` ni `R99`, ni usa fechas de 2023 y 2024. Un 100% de paridad no
  prueba esas reglas.
- **Acción sugerida:** ampliar los casos con salidas reales del AS400. Mientras tanto, el Reto 3 las cubre
  con pruebas unitarias basadas en la lectura del código.

### DT-11 — El servicio nuevo no tendrá autenticación

- **Qué pasa:** la prueba no la pide y queda fuera del alcance.
- **Acción sugerida:** agregar autenticación y autorización antes de exponerlo fuera de un ambiente local.
