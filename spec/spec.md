# Especificación funcional: simulación de retiro parcial de cesantías (RETCES01)

Estado: **borrador para revisión**. Objetivo: **paridad del 100 % con el programa legado**. Las diferencias con las reglas de negocio se documentan como mejoras propuestas (sección 6) y no se implementan en esta entrega.

## 1. Alcance y fuentes

El servicio recibe una solicitud de retiro parcial y devuelve un código de resultado, el monto aprobado y la fecha de valoración. Solo simula: no mueve dinero ni radica la solicitud.

| Sigla | Fuente | Qué aporta |
| --- | --- | --- |
| LEG | `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds` | Lo que el sistema hace hoy |
| DOC | `docs/reglas-negocio.md` (v1.3, 2016) | Lo que el negocio dijo querer |
| GOL | `golden/casos.csv` (200 casos) | Evidencia de la salida actual |
| FES | `docs/festivos-colombia-2025-2027.csv` | Calendario de referencia |

**Qué fuente manda: el legado.** LEG y GOL coinciden en los 200 casos y definen el comportamiento que debe reproducir el servicio, incluso donde contradice al DOC. Así la migración no cambia resultados sin una decisión de negocio, y cada corrección podrá aprobarse y medirse por separado. Coincidir con GOL demuestra paridad, no que la regla sea correcta: por eso las contradicciones quedan registradas en la sección 5.

## 2. Modelo de datos

### Entrada

| Campo de la API | Campo legado | Tipo legado | Uso |
| --- | --- | --- | --- |
| (generado) `id` | `SOIDSOL` | 10A, clave única | Identifica la simulación. En el servicio es un UUID aleatorio (SEG-05) |
| `fechaRadicacion` | `SOFECRAD` | Fecha ISO | Antigüedad y valoración |
| `motivo` | `SOMOTIVO` | 2A | `VI` o `ED`; distingue mayúsculas |
| `fechaAfiliacion` | `SOFECAFI` | Fecha ISO | Antigüedad (solo `VI`) |
| `saldoDisponible` | `SOSALDO` | 15P 2 | Base del cálculo |
| `valorEmbargos` | `SOEMBARG` | 15P 2 | Se descuenta del saldo |
| `valorMatricula` | `SOMATRIC` | 13P 0 | Tope (solo `ED`) |
| `montoSolicitado` | `SOMONSOL` | 13P 0 | Pesos enteros |

### Salida

| Campo de la API | Campo legado | Tipo legado | En un rechazo |
| --- | --- | --- | --- |
| `codigoResultado` | `RSCODRES` | 3A | Código `Rxx` |
| `montoAprobado` | `RSMONAPR` | 13P 0 | `0` |
| `fechaValoracion` | `RSFECVAL` | Fecha ISO | `null` (el legado graba `0001-01-01`; GOL lo muestra vacío) |

Los importes usan aritmética decimal exacta, nunca coma flotante.

## 3. Códigos de resultado

| Código | Significado | En el DOC |
| --- | --- | --- |
| A00 | Aprobado por el valor solicitado | Sí |
| A01 | Aprobado por un valor menor | Sí |
| R01 | Motivo no válido | Sí |
| R02 | No cumple antigüedad | Sí |
| R03 | Sin saldo disponible | Sí |
| R04 | Monto solicitado inválido | **No** |
| R99 | La solicitud no existe | **No** |

## 4. Reglas de negocio

Se evalúan en este orden y **la primera que falla termina el proceso**. El orden importa: una solicitud con motivo `CA` y monto 0 devuelve R04, no R01.

| Regla | Definición | Líneas en LEG |
| --- | --- | --- |
| RN-01 Existencia | Si se consulta una solicitud que no existe: R99. | 53-58 |
| RN-02 Monto | Si `montoSolicitado <= 0`: R04. | 65-68 |
| RN-03 Motivo | Si el motivo no es `VI` ni `ED`: R01. Incluye `CA` (RN-11). | 71-74 |
| RN-04 Saldo neto | `neto = \|saldoDisponible - valorEmbargos\|` (valor absoluto). Si `neto = 0`: R03. **Si los embargos superan el saldo, el neto queda positivo.** Ver M1. | 116-121 |
| RN-05 Máximo | `maximo = neto × 0,90`, **truncado** a pesos enteros. Ver M3. | 123 |
| RN-06 Vivienda | `meses = (añoRad - añoAfi) × 12 + (mesRad - mesAfi)`, sin mirar el día. Si `meses < 12`: R02. Si no, `tope = maximo`. Ver M4. | 129-139 |
| RN-07 Educación | `tope = min(maximo, valorMatricula)`. No exige antigüedad. | 144-149 |
| RN-08 Monto aprobado | `min(montoSolicitado, tope)`. Si es igual a lo solicitado: A00. Si es menor: A01. | 88-99 |
| RN-09 Valoración, días 1 a 25 | La fecha de radicación, **aunque no sea hábil**. | 165 |
| RN-10 Valoración, día 26 en adelante | El primer día posterior a la radicación que no sea sábado, domingo ni festivo **de la tabla del legado** (36 fechas de 2023 y 2024). Desde 2025 solo se omiten fines de semana. Ver M2. | 167-175 |
| RN-11 Calamidad | `CA` no está activo. `srCalamidad` (tope del 50 %) nunca se invoca y está marcada "NO ACTIVAR". No se migra. | 155-157 |

## 5. Contradicciones encontradas

En todas **se implementa el comportamiento del legado**. "Casos" indica cuántos de los 200 cambiarían al aplicar la lectura alternativa.

| # | LEG y GOL | DOC o FES | Casos | Mejora |
| --- | --- | --- | --- | --- |
| C1 | Usa `%ABS`: si el embargo supera el saldo, la deuda se convierte en saldo positivo y se aprueba | DOC §3.4: el neto nunca es negativo; sin saldo es R03 | 4: C034, C061, C170, C188 | M1 |
| C2 | La tabla solo tiene festivos de 2023 y 2024; en 2025-2027 solo omite fines de semana | DOC §5: siguiente día hábil. FES cubre 2025-2027 | 5: C024, C030, C080, C109, C115 | M2 |
| C3 | Trunca los centavos | DOC §4: redondea al peso más cercano | 21, todos por 1 peso | M3 |
| C4 | Cuenta cambios de mes: del 31 de marzo al 1 de marzo siguiente ya son 12 meses | DOC §3.1: "mínimo un año" | 5: C014, C018, C078, C132, C134 | M4 |
| C5 | Devuelve R04 y R99 | El DOC no los menciona | 3 con R04, 0 con R99 | Actualizar el DOC |
| C6 | `CA` devuelve R01 | DOC §2: "En evaluación" | 3: C083, C113, C123 | Ninguna: son compatibles |

Casos afectados por C3: C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197.

## 6. Mejoras propuestas (no implementadas)

Requieren aprobación de negocio y se harían después de la migración, cada una en su propio cambio. Hasta entonces, el servicio reproduce el legado.

| # | Mejora | Por qué | Casos que cambiarían | Prioridad |
| --- | --- | --- | --- | --- |
| M1 | Rechazar con R03 cuando los embargos superan el saldo | Hoy se aprueban retiros sin saldo, y cuanto mayor es el exceso de embargo, más se aprueba. El `%ABS` se agregó en 2016 para evitar una caída, no como regla de negocio | 4 | Alta |
| M2 | Usar un calendario de festivos vigente y mantenible | La tabla venció en 2024: se asignan fechas de valoración en días festivos | 5 | Alta |
| M3 | Redondear al peso más cercano | Lo pide el DOC, aunque el efecto es de 1 peso | 21 | Baja |
| M4 | Definir si "un año" exige cumplir el aniversario | El DOC admite ambas lecturas; endurecerla rechazaría a afiliados que hoy se aprueban | 5 | Media |
| M5 | Rechazar saldos, embargos o matrículas negativos | El legado no los valida | 0 | Media |
| M6 | Definir un rechazo para aprobaciones de 0 pesos | Aprobar 0 pesos (B2, B3) no le sirve al afiliado | 0 | Baja |

**Paridad exigida: 200 de 200.** Cualquier diferencia es un error de la migración. Como referencia, aplicar M1 y M2 dejaría 191 de 200.

**Riesgo aceptado:** al reproducir el legado, el servicio mantiene los defectos M1 y M2. Conviene que negocio los conozca antes de usarlo en producción.

## 7. Casos borde

| # | Situación | Resultado | ¿Cubierto por GOL? |
| --- | --- | --- | --- |
| B1 | Saldo igual a embargos | R03 | No |
| B2 | Neto entre 0,01 y 1,11: el máximo truncado es 0 | A01 con monto 0 (M6) | No |
| B3 | `ED` con matrícula 0 | A01 con monto 0 (M6) | No |
| B4 | Monto solicitado igual al tope | A00 | No |
| B5 | Monto solicitado un peso mayor que el tope | A01 | No |
| B6 | `VI` con 11 meses calendario | R02 | No |
| B7 | `VI` con 12 meses calendario sin cumplir el aniversario | Aprobado | Sí, 5 casos |
| B8 | `ED` con menos de un año de afiliación | Aprobado: no exige antigüedad | No |
| B9 | Radicación el día 25 | Mismo día | Sí, 7 casos |
| B10 | Radicación hasta el día 25 en día no hábil | Mismo día | Sí |
| B11 | Radicación 2025-12-31 | 2026-01-01: es festivo, pero no está en la tabla del legado (M2) | No |
| B12 | Varias causas de rechazo a la vez | Gana la primera regla de la sección 4 | No |
| B13 | Motivo en minúsculas (`vi`) | R01 | No |
| B14 | Embargos mayores que el saldo | Se calcula sobre la diferencia en positivo (M1) | Sí, 4 casos |
| B15 | Embargos o saldo negativos | Se calculan sin rechazo (M5) | No |
| B16 | `ED` con matrícula negativa | A01 con monto negativo (M5) | No |
| B17 | Valoración que cae en sábado antes del 2000-01-02 | No se omite: `%REM` conserva el signo y da -1, no 6 | No |
| B18 | Motivo con espacios de más (`"VI "`) | R01: no se recortan. No tiene equivalente en el legado, cuyo campo es de 2 caracteres | No |

Los casos sin cobertura en GOL necesitan pruebas unitarias propias: la suite de paridad no los protege.

## 8. Contrato del servicio

- **Comando:** `POST /api/v1/retiros-parciales/simulaciones`. Calcula, guarda y responde `201` con el resultado.
- **Consulta:** `GET /api/v1/retiros-parciales/simulaciones/{id}`. Responde `200`, o `404` con código R99 si no existe o si el `id` no tiene formato válido.
- **Un rechazo de negocio (R01 a R04) no es un error HTTP:** responde `201` con su código, y queda guardado como en el legado.

Ambas operaciones exigen un usuario autenticado con un perfil autorizado (sección 11).

Validación técnica, que responde `400` sin calcular ni guardar:

- Campos obligatorios ausentes, o fechas y números mal formados. Una fecha solo se acepta como `AAAA-MM-DD`: descartar una hora podría cambiar el día y la valoración. `valorMatricula` solo es obligatorio para `ED`.
- Importes que exceden la precisión de la sección 2, o un neto que no cabe en 15P 2. El legado no puede representarlos.
- Un motivo de más de 10 caracteres o con caracteres de control: no se puede guardar.
- Fechas fuera de los años 1 a 9999, o una radicación el 9999-12-31, que no deja un día posterior para la valoración.

El `400` prevalece sobre las reglas RN: un dato que no se puede representar no llega a evaluarse, aunque también tenga un monto o motivo inválido.

`montoSolicitado <= 0` y un motivo desconocido **no** son `400`: deben devolver R04 y R01. Los importes negativos tampoco se rechazan (B15, B16).

**Respuestas:** el `POST` devuelve `id`, `codigoResultado`, `descripcion`, `montoAprobado` y `fechaValoracion`, con la ubicación en `Location`. El `GET` agrega las fechas de entrada y, si el perfil puede verlos, el motivo y los importes.

**Errores:** formato `application/problem+json`, sin trazas, SQL, clases ni los valores recibidos. Un `400` lista los campos inválidos en `errores`. Un `500` solo incluye una `referencia` para buscarlo en el log, que tampoco guarda datos de la solicitud.

**Calendario:** se usa únicamente la tabla del legado. FES no se carga: queda reservado para M2.

## 9. Criterios de aceptación

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  Escenario: RN-08 Aprobación total (C003)
    Dada una solicitud "VI" radicada el 2025-02-08 con afiliación 2006-11-12
    Y saldo 22212395.12, embargos 8591500.05 y monto solicitado 1300000
    Cuando se simula el retiro
    Entonces el resultado es "A00", monto 1300000 y valoración 2025-02-08

  Escenario: RN-05 El máximo se trunca, no se redondea (C001)
    Dada una solicitud "VI" radicada el 2025-09-24 con afiliación 2009-03-28
    Y saldo 150847591.79, embargos 41071678.71 y monto solicitado 107668404
    Cuando se simula el retiro
    Entonces el resultado es "A01", monto 98798321 y valoración 2025-09-24

  Escenario: RN-07 La matrícula limita el retiro (C008)
    Dada una solicitud "ED" radicada el 2026-11-03 con afiliación 2022-03-30
    Y saldo 59843397.63, embargos 8510159.37, matrícula 6630000 y monto solicitado 24450000
    Cuando se simula el retiro
    Entonces el resultado es "A01", monto 6630000 y valoración 2026-11-03

  Escenario: RN-07 El 90 % limita cuando la matrícula es mayor (C015)
    Dada una solicitud "ED" radicada el 2025-10-11 con afiliación 2010-03-05
    Y saldo 4420367.31, embargos 0, matrícula 10974000 y monto solicitado 8431559
    Cuando se simula el retiro
    Entonces el resultado es "A01", monto 3978330 y valoración 2025-10-11

  Escenario: RN-04 Embargo mayor que el saldo, comportamiento heredado (C034, M1)
    Dada una solicitud "VI" radicada el 2025-08-08 con afiliación 2022-09-02
    Y saldo 129823063.35, embargos 214520042.24 y monto solicitado 2612000
    Cuando se simula el retiro
    Entonces el resultado es "A00", monto 2612000 y valoración 2025-08-08

  Escenario: RN-04 Embargo igual al saldo
    Dada una solicitud "VI" radicada el 2026-03-10 con afiliación 2020-01-01
    Y saldo 1000000, embargos 1000000 y monto solicitado 500000
    Cuando se simula el retiro
    Entonces el resultado es "R03", monto 0 y sin fecha de valoración

  Esquema del escenario: RN-06 Antigüedad para vivienda
    Dada una solicitud "VI" radicada el <radicacion> con afiliación <afiliacion>
    Y saldo 1000000, embargos 0 y monto solicitado 500000
    Cuando se simula el retiro
    Entonces el código de resultado es "<codigo>"

    Ejemplos:
      | radicacion | afiliacion | codigo |
      | 2026-03-10 | 2025-04-01 | R02    |
      | 2026-03-10 | 2025-03-31 | A00    |

  Esquema del escenario: RN-09 y RN-10 Fecha de valoración
    Dada una solicitud aprobable radicada el <radicacion>
    Cuando se simula el retiro
    Entonces la fecha de valoración es <valoracion>

    Ejemplos:
      | radicacion | valoracion | motivo del ejemplo                         |
      | 2025-06-25 | 2025-06-25 | Día 25: mismo día (C168)                   |
      | 2025-02-08 | 2025-02-08 | Sábado antes del corte: mismo día (C003)   |
      | 2025-08-28 | 2025-08-29 | Siguiente día hábil (C032)                 |
      | 2025-11-28 | 2025-12-01 | Omite el fin de semana (C164)              |
      | 2024-03-27 | 2024-04-01 | Omite festivos de la tabla y fin de semana |
      | 2026-04-30 | 2026-05-01 | Festivo fuera de la tabla (C024, M2)       |
      | 2025-12-31 | 2026-01-01 | Festivo fuera de la tabla (M2)             |

  Esquema del escenario: RN-02 y RN-03 Rechazos y su prioridad
    Dada una solicitud con motivo "<motivo>" y monto solicitado <monto>
    Cuando se simula el retiro
    Entonces el resultado es "<codigo>", monto 0 y sin fecha de valoración

    Ejemplos:
      | motivo | monto  | codigo |
      | VI     | 0      | R04    |
      | VI     | -50000 | R04    |
      | CA     | 500000 | R01    |
      | XX     | 500000 | R01    |
      | CA     | 0      | R04    |

  Escenario: RN-01 Consulta de una simulación inexistente
    Cuando se consulta una simulación con un id que no existe
    Entonces la respuesta es 404 con código "R99"

  Escenario: Paridad con el legado
    Dados los 200 casos de "golden/casos.csv"
    Cuando se ejecuta la suite de paridad
    Entonces los 200 casos coinciden en código, monto y fecha
```

## 10. Preguntas para el panel (máximo 3)

Ninguna bloquea la construcción: el servicio reproduce el legado sea cual sea la respuesta. Sirven para priorizar las mejoras.

1. **Embargos (M1):** cuando los embargos superan el saldo, el programa actual aprueba el retiro. ¿Es un defecto conocido que debe corregirse con R03 después de la migración?
2. **Festivos (M2):** la tabla del programa termina en 2024, y por eso valora solicitudes en días festivos desde 2025. ¿Quién mantiene el calendario oficial y cuándo debería adoptarse?
3. **Antigüedad (M4):** para vivienda, ¿"mínimo un año" exige cumplir la fecha de aniversario, o bastan 12 meses calendario como hace hoy el programa?

## 11. Seguridad y perfiles

**Requisito nuevo:** ni el legado ni el documento funcional definen perfiles. La propuesta de perfiles y permisos está pendiente de validar con negocio.

Los perfiles deciden quién puede usar una función y qué datos ve. **Nunca cambian el cálculo:** la misma solicitud da el mismo resultado con cualquier perfil autorizado, así que no afectan a la paridad.

### Permisos

| Capacidad | AFILIADO | ASESOR | AUDITOR |
| --- | --- | --- | --- |
| Simular un retiro (`POST`) | Sí | Sí | No |
| Consultar las simulaciones que creó (`GET`) | Sí | Sí | No aplica |
| Consultar simulaciones de otros (`GET`) | No | Sí | Sí |
| Ver código de resultado y fechas | Sí | Sí | Sí |
| Ver el motivo del retiro | Sí | Sí | Sí |
| Ver importes (saldo, embargos, matrícula, solicitado y aprobado) | Sí | Sí | **No** |

### Reglas

| Regla | Definición |
| --- | --- |
| SEG-01 Denegar por defecto | Sin credenciales válidas: `401`. Con un perfil sin permiso para la función: `403`. Solo `/actuator/health` es público. |
| SEG-02 Propiedad | Cada simulación guarda el usuario que la creó, tomado de la sesión autenticada y nunca del cuerpo de la petición. |
| SEG-03 No revelar existencia | Si un `AFILIADO` consulta una simulación ajena, recibe el mismo `404` con R99 que si no existiera. |
| SEG-04 Datos visibles | Los datos que el perfil no puede ver se omiten en el servidor. No se envían enmascarados ni se ocultan en el cliente. |
| SEG-05 Identificador | El `id` es aleatorio, no secuencial, para que no se pueda adivinar. |
| SEG-06 Un perfil por usuario | Un usuario con un perfil desconocido o sin perfil no tiene ningún permiso. |
| SEG-07 Orden | Primero autenticación y permiso, después validación técnica y por último las reglas RN. |

### Diseño

- La seguridad HTTP (`401`, `403`, credenciales) vive en `infrastructure`. La propiedad y los datos visibles se deciden en `application`, con un tipo propio que lleva usuario y perfil, sin depender de Spring. El dominio no conoce los perfiles.
- Para esta entrega: autenticación HTTP Basic, sin sesión, con usuarios de demostración. Las contraseñas llegan por variables de entorno y se comparan mediante un hash.
- En producción se reemplazaría por el proveedor de identidad corporativo y HTTPS obligatorio, sin cambiar los permisos.

### Criterios de aceptación

```gherkin
# language: es
Característica: Acceso según el perfil

  Escenario: SEG-01 Petición sin credenciales
    Cuando se simula un retiro sin autenticarse
    Entonces la respuesta es 401 y no se guarda nada

  Escenario: SEG-01 Un auditor no puede simular
    Dado un usuario con perfil "AUDITOR"
    Cuando intenta simular un retiro
    Entonces la respuesta es 403 y no se guarda nada

  Escenario: SEG-03 Un afiliado no ve simulaciones ajenas
    Dada una simulación creada por el afiliado "A"
    Cuando el afiliado "B" la consulta
    Entonces la respuesta es 404 con código "R99", igual que con un id inexistente

  Escenario: SEG-04 Un auditor no recibe importes
    Dada una simulación creada por un afiliado
    Cuando un usuario con perfil "AUDITOR" la consulta
    Entonces recibe el código de resultado, el motivo y las fechas
    Y la respuesta no contiene ningún importe

  Escenario: El perfil no cambia el cálculo
    Dada una misma solicitud
    Cuando la simulan un "AFILIADO" y un "ASESOR"
    Entonces ambos obtienen el mismo código, monto y fecha
```
