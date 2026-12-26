# Especificación: simulación de retiro parcial de cesantías

Migración de `RETCES01` (RPG IV) a un microservicio Spring Boot. Todos los datos y reglas son ficticios.

**Resultado esperado:** el servicio coincide con el legado en 191 de los 200 casos dorados. Los otros 9 difieren a propósito, porque se corrigen dos defectos del legado (sección 7).

Referencias: `L116` es la línea 116 de `legacy/RETCES01.rpgle`, `§3.4` es el numeral 4 de la sección 3 de `docs/reglas-negocio.md` y `C034` es un caso de `golden/casos.csv`.

## 1. Alcance

- **Incluye:** simular un retiro parcial, guardar el resultado y consultarlo por identificador.
- **No incluye:** radicar la solicitud formal, el motivo Calamidad (CA), autenticación, ni migrar los registros de `RETCESPF`.

## 2. Contradicciones entre las fuentes

### 2.1 Qué fuente manda

1. Los **casos dorados** dicen qué hace hoy el legado, no qué debería hacer. Sirven para medir paridad.
2. El **código** manda por defecto: es el comportamiento en producción y reproduce los 200 casos.
3. El **documento funcional** (última revisión: 2016) manda sobre el código solo si hay evidencia de que el código tiene un defecto, no una regla distinta.
4. Si no hay evidencia suficiente, se conserva el legado y la duda queda escrita como pregunta de negocio (sección 9).

### 2.2 Contradicciones que cambian resultados

| # | Código | Documento o calendario | Casos dorados afectados | Manda | Por qué |
| --- | --- | --- | --- | --- | --- |
| X1 | `%abs(saldo - embargo)` vuelve positivo un neto negativo y aprueba (L116) | El neto nunca es negativo; sin saldo se rechaza con R03 (§3.4) | 4: C034, C061, C170, C188 | **Documento** | El `%abs` se puso en 2016 para evitar la caída MCH1210 (L112-113). Es un parche técnico: hoy aprueba $15.220.000 en esos 4 casos a afiliados sin saldo neto. |
| X2 | La tabla de festivos cubre solo 2023 y 2024 (L188-224) | El CSV de referencia cubre 2025 a 2027 | 5: C024, C030, C080, C109, C115 | **Calendario CSV**, unido a la tabla del RPG | La regla del propio código es "ni sábado, ni domingo, ni festivo" (L161-162). La regla está bien; los datos vencieron. |
| X3 | Trunca los centavos del 90% al asignar a `packed(13:0)` (L40, L123) | Redondea al peso más cercano (§4) | 21, por $1 cada uno: C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197 | **Código** (P1) | No hay evidencia de si es un descuido o una decisión. Truncar nunca supera el 90%. |
| X4 | Resta años y meses sin mirar el día (L130-131) | Mínimo un año de afiliación (§3.1) | 5: C014, C018, C078, C132, C134 | **Código** (P2) | La constante `MESES_VIV = 12` es explícita (L32) y el documento no dice cómo se cuenta el año. El legado aprueba hasta 30 días antes del aniversario. |

Las cuatro decisiones las tomó el candidato con esta evidencia; el negocio no las ha confirmado. El detalle de X1 y X2 está en [ADR-0001](../docs/adr/0001-desviaciones-del-legado.md).

### 2.3 Vacíos y diferencias que no cambian los casos dorados

| # | Hallazgo | Decisión |
| --- | --- | --- |
| X5 | R04 (monto inválido) existe en el código (L65) y en 3 casos (C065, C096, C105), pero no en §6 | Manda el código: se conserva R04 |
| X6 | R99 (solicitud no existe) solo existe en el código (L55) | Pasa a ser un `404` en la consulta (RN-13) |
| X7 | §2 lista CA como "En evaluación", pero `srCalamidad` nunca se llama y dice "NO ACTIVAR" (L153). C083, C113 y C123 dan R01 | CA se rechaza con R01. La subrutina no se migra |
| X8 | El documento no dice qué rechazo gana si aplican varios. Ningún caso dorado lo prueba: los 24 órdenes posibles dan 200/200 | Manda el código: R04, R01, R03, R02 |
| X9 | En un rechazo el RPG guarda `0001-01-01` como fecha (L62); los casos dorados la traen vacía | Se devuelve `null`. `0001-01-01` es un centinela, no una fecha |
| X10 | Con matrícula 0 en educación, el RPG responde A01 con monto 0. El documento no lo contempla y ningún caso dorado lo prueba | Supuesto: se conserva el legado |
| X11 | El RPG no valida saldo, embargo ni matrícula negativos: con saldo 1000 y embargo -1000 aprueba hasta 1800, y con matrícula -500 responde A01 con monto -500. Ningún caso dorado lo prueba | Se aparta del legado: `400` (sección 5.3) |
| X12 | Sin calendario para el año, el RPG calcula igual: radicada el 2027-12-31, valora el 2028-01-03. Ningún caso dorado lo prueba | Se aparta del legado: `422` (RN-11) |

## 3. Reglas de negocio

**RN-01. Orden de validación.** Se evalúa R04, luego R01, luego R03 y luego R02. El primer rechazo termina la simulación (L65-85).

**RN-02. Monto solicitado.** Si `montoSolicitado <= 0`, el resultado es R04 (L65).

**RN-03. Motivo.** Solo se aceptan `VI` y `ED`, en mayúsculas y sin normalizar. Cualquier otro valor, incluido `CA`, es R01 (L71).

**RN-04. Saldo neto.** `neto = saldoDisponible - valorEmbargos`. Si `neto <= 0`, el resultado es R03. *Se aparta del legado (X1).*

**RN-05. Máximo a retirar.** `maximo = truncar(neto × 0.90)`, sin decimales y con aritmética decimal exacta (L123, X3).

**RN-06. Antigüedad para vivienda.** `meses = (añoRadicación - añoAfiliación) × 12 + (mesRadicación - mesAfiliación)`. Si `meses < 12`, el resultado es R02. El día no cuenta (L130-136, X4). Educación no exige antigüedad.

**RN-07. Tope para vivienda.** `tope = maximo` (L138).

**RN-08. Tope para educación.** `tope = menor(maximo, valorMatricula)` (L145-148).

**RN-09. Monto aprobado.** `montoAprobado = menor(montoSolicitado, tope)`. Si es igual al solicitado, el resultado es A00; si es menor, A01 (L88-99).

**RN-10. Fecha de valoración.** Solo se calcula para A00 y A01 (L164-176):
- Si el día de radicación es 25 o menor, es la fecha de radicación, aunque no sea día hábil.
- Si es mayor que 25, es el primer día hábil **posterior** a la radicación, aunque ese día sea hábil.

**RN-11. Día hábil.** No es sábado, ni domingo, ni festivo. El calendario une la tabla del RPG (2023-2024) con el CSV (2025-2027). *Se aparta del legado (X2).* Cada fecha candidata exige que su año tenga calendario, **aunque sea sábado o domingo**: radicada el 2022-12-30 falla, porque el día siguiente cae en 2022. Si el año de una fecha candidata está fuera de 2023-2027, la simulación falla de forma explícita (sección 5.3): el legado siguió calculando con una tabla vencida sin avisar, y eso no debe repetirse. Una radicación hasta el día 25 y un rechazo no necesitan calendario.

**RN-12. Rechazos.** Todo rechazo devuelve `montoAprobado = 0` y `fechaValoracion = null` (L60-62, X9).

**RN-13. Persistencia y consulta.** Toda simulación evaluada se guarda, también las rechazadas, como hace `srFin` (L181-186). Consultar un identificador que no existe devuelve `404`, equivalente a R99.

### Códigos de resultado

| Código | Significado | Origen |
| --- | --- | --- |
| A00 | Aprobado por el valor solicitado | RN-09 |
| A01 | Aprobado por un valor menor al solicitado | RN-09 |
| R01 | Motivo no válido | RN-03 |
| R02 | No cumple antigüedad | RN-06 |
| R03 | Sin saldo disponible | RN-04 |
| R04 | Monto inválido | RN-02 |
| R99 | Simulación no existe | RN-13; solo en la consulta |

## 4. Modelo de datos

### 4.1 Simulación

| Campo de la API | Campo legado | Tipo legado | Columna en `simulacion_retiro` | Nulo |
| --- | --- | --- | --- | --- |
| `id` | `SOIDSOL` (lo reemplaza) | 10A | `id UUID`, clave primaria, generado por el servicio | No |
| `fechaRadicacion` | `SOFECRAD` | L | `fecha_radicacion DATE` | No |
| `motivo` | `SOMOTIVO` | 2A | `motivo VARCHAR(2)` | No |
| `fechaAfiliacion` | `SOFECAFI` | L | `fecha_afiliacion DATE` | No |
| `saldoDisponible` | `SOSALDO` | 15P 2 | `saldo_disponible NUMERIC(15,2)` | No |
| `valorEmbargos` | `SOEMBARG` | 15P 2 | `valor_embargos NUMERIC(15,2)` | No |
| `valorMatricula` | `SOMATRIC` | 13P 0 | `valor_matricula NUMERIC(13,0)` | No |
| `montoSolicitado` | `SOMONSOL` | 13P 0 | `monto_solicitado NUMERIC(13,0)` | No |
| `codigoResultado` | `RSCODRES` | 3A | `codigo_resultado CHAR(3)` | No |
| `montoAprobado` | `RSMONAPR` | 13P 0 | `monto_aprobado NUMERIC(13,0)` | No |
| `fechaValoracion` | `RSFECVAL` | L | `fecha_valoracion DATE` | Sí, en rechazos |
| `fechaCreacion` | No existe | | `fecha_creacion TIMESTAMP WITH TIME ZONE` | No |

Los montos son `BigDecimal` en Java. `double` y `float` están prohibidos para dinero.

Antes de guardar y de responder, el servicio normaliza los valores, para que el `POST` y el `GET` devuelvan exactamente lo mismo:

- `saldoDisponible` y `valorEmbargos` llevan siempre 2 decimales (`1000` pasa a `1000.00`); los demás montos, ninguno.
- `fechaCreacion` va en UTC y se trunca a milisegundos. Java puede generar más precisión de la que guarda la columna.

### 4.2 Festivos

Tabla `festivo (fecha DATE PRIMARY KEY, nombre VARCHAR(60))`, cargada por migración con las 36 fechas del RPG y las 53 del CSV. Las del RPG no traen nombre, así que la columna admite nulos. El dominio la consulta por un puerto que también informa qué años están cubiertos.

## 5. Contrato REST

### 5.1 Crear simulación: `POST /api/v1/retiros-parciales/simulaciones`

Ejemplo con C005:

```json
{
  "fechaRadicacion": "2025-10-09",
  "motivo": "VI",
  "fechaAfiliacion": "2018-02-09",
  "saldoDisponible": 8805359.41,
  "valorEmbargos": 3094261.94,
  "valorMatricula": 0,
  "montoSolicitado": 6852586
}
```

Respuesta `201 Created` con cabecera `Location: /api/v1/retiros-parciales/simulaciones/{id}`:

```json
{
  "id": "3f0c1f5e-6c1b-4b52-9d0e-0a4f6f6f7a11",
  "fechaRadicacion": "2025-10-09",
  "motivo": "VI",
  "fechaAfiliacion": "2018-02-09",
  "saldoDisponible": 8805359.41,
  "valorEmbargos": 3094261.94,
  "valorMatricula": 0,
  "montoSolicitado": 6852586,
  "codigoResultado": "A01",
  "descripcionResultado": "Aprobado por un valor menor al solicitado",
  "montoAprobado": 5139987,
  "fechaValoracion": "2025-10-09",
  "fechaCreacion": "2026-01-15T14:30:00Z"
}
```

**Un rechazo de negocio (R01 a R04) también es `201`**: la simulación se hizo y su resultado es el rechazo. En particular, un monto cero o negativo y un motivo desconocido **no** son un `400`; si lo fueran, se perdería la paridad en los 9 casos R01 y R04.

### 5.2 Consultar simulación: `GET /api/v1/retiros-parciales/simulaciones/{id}`

Devuelve `200 OK` con el mismo cuerpo del `POST`, con los valores ya normalizados (sección 4.1). Lee el resultado guardado; no recalcula.

### 5.3 Errores

Formato `application/problem+json` (RFC 9457), sin trazas ni detalles internos.

| Estado | Cuándo |
| --- | --- |
| `400` | JSON mal formado, con propiedades repetidas, con texto después del objeto o de más de 16 KB; campo obligatorio ausente o nulo; o dato que no cabe en el tipo legado |
| `400` | El `{id}` de la consulta no es un UUID con su formato de 36 caracteres |
| `404` | La simulación no existe. Incluye `"codigoResultado": "R99"` |
| `422` | La fecha de valoración necesita un año sin calendario (RN-11). No se guarda nada |
| `404`, `405`, `406`, `415` | Ruta, método o tipo de contenido no admitidos. Sin `codigoResultado`. No se guarda nada: el `406` se decide antes de simular |
| `500` | Fallo interno. Mensaje genérico; al log va el tipo de la excepción y dónde ocurrió, sin su mensaje, que puede traer montos |

Validación de formato, previa a las reglas de negocio:

| Campo | Se acepta |
| --- | --- |
| `fechaRadicacion`, `fechaAfiliacion` | Texto con fecha ISO `AAAA-MM-DD`, obligatoria, entre los años 0001 y 9999. Con hora se rechaza |
| `motivo` | Texto obligatorio de máximo 2 caracteres (`String.length()`). Vacío o en blanco se evalúa y da R01. Con caracteres de control o Unicode inválido (un surrogate suelto) se rechaza: PostgreSQL no los guarda tal cual |
| `saldoDisponible`, `valorEmbargos` | Obligatorio, 0 o mayor, máximo 13 enteros y 2 decimales |
| `valorMatricula` | Entero, 0 o mayor, máximo 13 dígitos. Obligatorio para `ED`; si falta o es nulo en otro motivo, se toma 0 |
| `montoSolicitado` | Entero obligatorio, de máximo 13 dígitos. Acepta cero y negativos, que dan R04. Con decimales se rechaza, no se trunca |

Los montos deben ser números JSON: `"1000"` entre comillas se rechaza. Los decimales se juzgan por el valor, no por la escritura: `100.0` es un entero válido y `100.5` no.

Las propiedades desconocidas se ignoran. El límite de 16 KB evita que un cuerpo enorme agote la memoria; una solicitud real ocupa menos de 1 KB.

Un saldo, embargo o matrícula negativos se rechazan con `400`. El legado no los valida: un embargo negativo aumentaría el saldo y una matrícula negativa aprobaría un monto negativo.

### 5.4 Seguridad

- Las consultas SQL van siempre parametrizadas.
- Los logs registran el `id` y el código de resultado, nunca saldos, embargos ni montos. Incluye los mensajes de validación y de excepciones que el framework registra por su cuenta.
- Las credenciales llegan solo por variables de entorno.

## 6. Casos borde

| # | Situación | Resultado | ¿Lo prueban los casos dorados? |
| --- | --- | --- | --- |
| B1 | Embargo igual al saldo | R03 | No |
| B2 | Embargo mayor que el saldo | R03 (el legado aprueba) | Sí, 4 casos |
| B3 | Neto de $1,11 o menos: el 90% truncado es 0 | A01 con monto 0, como el legado | No |
| B4 | Solicitado igual al tope | A00 | No |
| B5 | Vivienda, 12 meses calendario sin llegar al aniversario | Cumple antigüedad | Sí, 5 casos |
| B6 | Vivienda, 11 meses calendario | R02 | No: los R02 dorados tienen 6 meses o menos, así que cualquier umbral de 7 a 12 pasaría |
| B7 | Educación con menos de 12 meses | No se rechaza por antigüedad | No |
| B8 | Educación con matrícula 0 | A01 con monto 0 (X10) | No |
| B9 | Educación donde el 90% del neto es menor que la matrícula | El tope es el 90% | Sí: C015, C104, C185 |
| B10 | Radicación el día 25 | Se valora el mismo día | Sí |
| B11 | Radicación el día 26 en día hábil | Siguiente día hábil | Sí |
| B12 | Radicación hasta el día 25 en fin de semana o festivo | Se valora el mismo día | Sí, 50 casos |
| B13 | El día siguiente es festivo unido a fin de semana | Se salta todo el bloque | Sí, y ahí difiere del legado (X2) |
| B14 | Radicación el 31 de diciembre de 2025 | 2026-01-02 | No |
| B15 | Radicación el 31 de diciembre de 2027 | `422`: no hay calendario de 2028 | No |
| B16 | Afiliación posterior a la radicación | Vivienda: R02. Educación: no se valida, como el legado | No |
| B17 | Varios rechazos a la vez | Gana el orden de RN-01 | No |

Ningún caso dorado espera R03: en los 4 casos con embargo mayor que el saldo, el legado aprueba (X1). Ese código solo lo prueban las pruebas propias y las diferencias declaradas.

Las filas marcadas "No" necesitan pruebas unitarias propias: **pasar los 200 casos no demuestra que estén bien**.

## 7. Paridad esperada

La prueba de paridad ejecuta los 200 casos y compara código, monto y fecha. `golden/casos.csv` no se modifica.

| Medida | Valor |
| --- | --- |
| Coincidencias esperadas | 191 de 200 (95,5%) |
| Diferencias por X1 (embargos) | 4 |
| Diferencias por X2 (festivos) | 5 |
| Diferencias sin explicar | 0 |

| Caso | Legado | Servicio nuevo | Causa |
| --- | --- | --- | --- |
| C024 | A01 / 7755000 / 2026-05-01 | A01 / 7755000 / 2026-05-04 | X2: Día del Trabajo |
| C030 | A00 / 31824000 / 2026-06-29 | A00 / 31824000 / 2026-06-30 | X2: San Pedro y San Pablo |
| C034 | A00 / 2612000 / 2025-08-08 | R03 / 0 / null | X1 |
| C061 | A00 / 6877000 / 2026-06-19 | R03 / 0 / null | X1 |
| C080 | A01 / 17963000 / 2026-11-02 | A01 / 17963000 / 2026-11-03 | X2: Todos los Santos |
| C109 | A00 / 48942000 / 2025-06-30 | A00 / 48942000 / 2025-07-01 | X2: Sagrado Corazón / San Pedro y San Pablo |
| C115 | A01 / 2559000 / 2026-06-29 | A01 / 2559000 / 2026-06-30 | X2: San Pedro y San Pablo |
| C170 | A00 / 1420000 / 2026-02-17 | R03 / 0 / null | X1 |
| C188 | A00 / 4311000 / 2026-09-01 | R03 / 0 / null | X1 |

La prueba falla si aparece una diferencia que no está en esta tabla, y también si una de estas 9 desaparece o cambia de valor.

**Cómo se comprobó:** una simulación ejecutable del RPG, externa al repositorio, dio 200/200 con el comportamiento literal del legado y 191/200 con las reglas de esta spec.

## 8. Criterios de aceptación

En las tablas, `-` significa `null`. Los casos `Cnnn` son dorados; los `Snn` son sintéticos y cubren lo que los dorados no prueban. La columna `caso` solo identifica la fila.

```gherkin
# language: es
Característica: Simular un retiro parcial de cesantías

  Esquema del escenario: RN-01 El primer rechazo en orden R04, R01, R03, R02 gana
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | S01 | 2026-03-10 | XX | 2026-01-01 | 1000.00 | 1000.00 | 0 | 0 | R04 | 0 | - |
      | S02 | 2026-03-10 | XX | 2026-01-01 | 1000.00 | 1000.00 | 0 | 100 | R01 | 0 | - |
      | S03 | 2026-03-10 | VI | 2026-01-01 | 1000.00 | 1000.00 | 0 | 100 | R03 | 0 | - |
      | S04 | 2026-03-10 | VI | 2026-01-01 | 1000.00 | 0.00 | 0 | 100 | R02 | 0 | - |

  Esquema del escenario: RN-02 y RN-03 Monto y motivo inválidos
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C065 | 2026-08-29 | VI | 2022-08-17 | 67629780.03 | 0.00 | 0 | 0 | R04 | 0 | - |
      | C105 | 2025-03-26 | VI | 2011-05-14 | 61356641.40 | 0.00 | 0 | -50000 | R04 | 0 | - |
      | C083 | 2025-08-04 | CA | 2018-02-11 | 144740906.22 | 0.00 | 0 | 16779000 | R01 | 0 | - |
      | C162 | 2025-11-09 | XX | 2016-11-29 | 115043908.01 | 0.00 | 0 | 34378000 | R01 | 0 | - |
      | S05 | 2026-03-10 | vi | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | R01 | 0 | - |

  Esquema del escenario: RN-04 Sin saldo neto se rechaza con R03
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C034 | 2025-08-08 | VI | 2022-09-02 | 129823063.35 | 214520042.24 | 0 | 2612000 | R03 | 0 | - |
      | S06 | 2026-03-10 | VI | 2020-01-01 | 1000.00 | 1000.00 | 0 | 100 | R03 | 0 | - |
      | S07 | 2026-03-10 | VI | 2020-01-01 | 1.11 | 0.00 | 0 | 100 | A01 | 0 | 2026-03-10 |

  Esquema del escenario: RN-05, RN-07 y RN-09 Máximo del 90% truncado al peso
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C005 | 2025-10-09 | VI | 2018-02-09 | 8805359.41 | 3094261.94 | 0 | 6852586 | A01 | 5139987 | 2025-10-09 |
      | C003 | 2025-02-08 | VI | 2006-11-12 | 22212395.12 | 8591500.05 | 0 | 1300000 | A00 | 1300000 | 2025-02-08 |
      | S08 | 2026-03-10 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 900 | A00 | 900 | 2026-03-10 |
      | S09 | 2026-03-10 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 901 | A01 | 900 | 2026-03-10 |

  Esquema del escenario: RN-06 La antigüedad para vivienda se cuenta en meses calendario
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C014 | 2026-10-17 | VI | 2025-10-18 | 103032869.42 | 0.00 | 0 | 5466000 | A00 | 5466000 | 2026-10-17 |
      | C041 | 2025-10-02 | VI | 2025-05-09 | 98767226.79 | 0.00 | 0 | 98007304 | R02 | 0 | - |
      | S10 | 2026-03-31 | VI | 2025-04-01 | 1000.00 | 0.00 | 0 | 100 | R02 | 0 | - |
      | S11 | 2026-03-01 | VI | 2025-03-31 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2026-03-01 |
      | S16 | 2026-03-10 | VI | 2027-06-01 | 1000.00 | 0.00 | 0 | 100 | R02 | 0 | - |

  Esquema del escenario: RN-08 Educación no supera la matrícula ni exige antigüedad
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C006 | 2025-08-07 | ED | 2007-03-05 | 58800732.87 | 0.00 | 19593000 | 57727361 | A01 | 19593000 | 2025-08-07 |
      | C015 | 2025-10-11 | ED | 2010-03-05 | 4420367.31 | 0.00 | 10974000 | 8431559 | A01 | 3978330 | 2025-10-11 |
      | C010 | 2025-11-21 | ED | 2022-12-17 | 5553609.47 | 2996222.87 | 18078000 | 838000 | A00 | 838000 | 2025-11-21 |
      | S12 | 2026-03-10 | ED | 2026-01-01 | 1000.00 | 0.00 | 500 | 100 | A00 | 100 | 2026-03-10 |
      | S13 | 2026-03-10 | ED | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A01 | 0 | 2026-03-10 |
      | S17 | 2026-03-10 | ED | 2027-06-01 | 1000.00 | 0.00 | 500 | 100 | A00 | 100 | 2026-03-10 |

  Esquema del escenario: RN-10 y RN-11 Después del día 25 se valora el siguiente día hábil
    Dado una solicitud radicada el <radicacion> con motivo <motivo> y afiliación del <afiliacion>
    Y un saldo de <saldo>, embargos de <embargos> y matrícula de <matricula>
    Y un monto solicitado de <solicitado>
    Cuando se simula el retiro
    Entonces el código es <codigo>, el monto aprobado es <monto> y la fecha de valoración es <valoracion>

    Ejemplos:
      | caso | radicacion | motivo | afiliacion | saldo | embargos | matricula | solicitado | codigo | monto | valoracion |
      | C020 | 2025-11-25 | ED | 2018-09-12 | 27552817.56 | 0.00 | 3206000 | 27294270 | A01 | 3206000 | 2025-11-25 |
      | C002 | 2025-11-26 | ED | 2018-02-15 | 80326654.62 | 23497585.40 | 9490000 | 39522000 | A01 | 9490000 | 2025-11-27 |
      | C164 | 2025-11-28 | VI | 2013-08-16 | 61758434.82 | 35636541.18 | 0 | 9832000 | A00 | 9832000 | 2025-12-01 |
      | C024 | 2026-04-30 | ED | 2020-11-07 | 123024534.00 | 0.00 | 7755000 | 121672641 | A01 | 7755000 | 2026-05-04 |
      | C109 | 2025-06-27 | VI | 2020-01-05 | 82341511.51 | 0.00 | 0 | 48942000 | A00 | 48942000 | 2025-07-01 |
      | S14 | 2024-03-27 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2024-04-01 |
      | S15 | 2025-12-31 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2026-01-02 |
      | S18 | 2022-12-31 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2023-01-02 |
      | S19 | 2023-04-30 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2023-05-02 |
      | S20 | 2027-10-29 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2027-11-02 |
      | S21 | 2030-03-10 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2030-03-10 |

  Esquema del escenario: RN-11 Falta el calendario del año necesario
    Dado una solicitud válida de vivienda radicada el <radicacion>
    Cuando se envía el POST de simulaciones
    Entonces la respuesta es 422
    Y no se guarda ninguna simulación

    Ejemplos:
      | radicacion |
      | 2022-12-30 |
      | 2027-12-31 |

  Escenario: RN-13 Una simulación rechazada también se guarda
    Dado una solicitud con motivo "XX"
    Cuando se envía el POST de simulaciones
    Entonces la respuesta es 201 con código R01 y cabecera Location
    Y el GET a esa ubicación devuelve 200 con el mismo cuerpo

  Escenario: RN-13 Consultar una simulación que no existe
    Cuando se envía el GET con un UUID que no está guardado
    Entonces la respuesta es 404 con código R99

  Esquema del escenario: La API rechaza datos que no caben en el contrato
    Dado una solicitud válida de educación donde <campo> es <valor>
    Cuando se envía el POST de simulaciones
    Entonces la respuesta es 400
    Y no se guarda ninguna simulación

    Ejemplos:
      | campo | valor |
      | fechaRadicacion | ausente |
      | fechaAfiliacion | "2025-02-30" |
      | motivo | nulo |
      | motivo | "VIV" |
      | saldoDisponible | -0.01 |
      | valorEmbargos | 10.555 |
      | valorMatricula | ausente |
      | montoSolicitado | 100.5 |
      | montoSolicitado | "1000" |
      | fechaRadicacion | "2026-03-10T00:00:00Z" |
      | motivo | "V\u0000" |

  Esquema del escenario: La API rechaza un JSON ambiguo
    Dado una solicitud válida cuyo JSON <defecto>
    Cuando se envía el POST de simulaciones
    Entonces la respuesta es 400
    Y no se guarda ninguna simulación

    Ejemplos:
      | defecto |
      | repite la propiedad montoSolicitado |
      | trae texto después del objeto |
      | ocupa más de 16 KB |

  Escenario: Un formato de respuesta no admitido no guarda nada
    Dado una solicitud válida
    Cuando se envía el POST de simulaciones con la cabecera "Accept: application/xml"
    Entonces la respuesta es 406
    Y no se guarda ninguna simulación

  Escenario: Paridad con los casos dorados
    Dado los 200 casos de golden/casos.csv
    Cuando se simula cada uno
    Entonces 191 coinciden en código, monto y fecha
    Y los 9 restantes son exactamente los de la sección 7, con los valores allí indicados
```

## 9. Preguntas para el dueño de negocio

**Se plantearán al panel en la defensa.** No se enviaron durante el desarrollo: el candidato prefirió no detener la construcción esperando respuestas en fechas de festividades. Ya tomó una decisión en cada punto con la evidencia disponible: código, documento y casos dorados. El servicio funciona con esas decisiones, que aún no están confirmadas por el negocio. El candidato quiere preguntarlas al negocio para confirmarlas o corregirlas. Las correcciones ya están identificadas: la última columna dice qué regla cambia y cómo queda la paridad. Cada regla se cambia en un solo punto del código del servicio; después hay que actualizar esta spec, sus ejemplos, las pruebas y `diferencias-aceptadas.csv`.

| # | Pregunta | Decisión | Por qué | Si el negocio dice lo contrario |
| --- | --- | --- | --- | --- |
| P1 | El 90% del saldo neto, ¿se trunca al peso, como hace hoy el sistema, o se redondea al peso más cercano, como dice el documento? | Se trunca | Es lo que hace el sistema y nunca supera el 90% (X3) | Cambia RN-05. La paridad baja de 191 a 170 |
| P2 | "Mínimo un año" para vivienda, ¿es cumplir el aniversario exacto o completar 12 meses calendario sin mirar el día, como hoy? | 12 meses calendario | El código es explícito y el documento no dice cómo contar el año (X4) | Cambia RN-06. La paridad baja de 191 a 186 |
| P3 | ¿Confirman que el servicio debe corregir los dos defectos del legado (aprobar con embargos mayores que el saldo y valorar en festivos), en vez de replicarlos? | Se corrigen | El documento pide R03 y la propia regla del código excluye festivos (X1, X2, ADR-0001) | Cambian RN-04 y RN-11. La paridad sube a 200 si se replican ambos |

Si P1 y P2 cambian a la vez, la paridad queda en 167. Si en P3 se pide replicar solo los embargos, queda en 195; si solo los festivos, en 196.
