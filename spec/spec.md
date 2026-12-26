# Especificación: simulación de retiro parcial de cesantías (RETCES01)

| | |
|---|---|
| Estado | AS-IS, con preguntas de negocio abiertas (sección 9) |
| Fuente que manda | RPG y casos dorados, de forma provisional ([ADR 0001](../docs/adr/0001-fuente-de-verdad.md)) |
| Fuentes | `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv`, `golden/casos.csv` |

Las citas `L` son líneas de `RETCES01.rpgle`; las `DDS L`, de `RETCESPF.dds`; las `§`, secciones de `reglas-negocio.md`.

> **Bloqueo de producción.** El comportamiento actual aprueba dinero cuando los embargos superan el saldo y también cuando el saldo es negativo (RN-05). Se reproduce por paridad, pero no debe salir a producción sin respuesta del negocio a la pregunta P1.

## 1. Alcance

**Incluye**
- Reproducir el resultado actual de RETCES01: código, monto aprobado y fecha de valoración.
- Los motivos `VI` (vivienda) y `ED` (educación).
- Guardar la simulación, con sus datos de entrada y su resultado, también cuando se rechaza (C-12).
- Exponer la simulación y su consulta por REST (sección 10).

**No incluye**
- Cambiar reglas de negocio. Los cambios los aprueba el dueño del proceso.
- Activar calamidad doméstica (`CA`).
- Descontar saldo, pagar o radicar la solicitud formal.
- Modificar `legacy/` o `golden/`.

**Diferencias deliberadas con el RPG.** Ninguna cambia las reglas de cálculo:

| Tema | RPG | Servicio |
|---|---|---|
| Fecha de un rechazo | `0001-01-01` (L62) | `null`; los casos dorados la traen vacía |
| Origen de los datos | Busca una solicitud ya guardada (L53) | El `POST` recibe todos los datos y no busca una solicitud previa |
| `R99` | Al simular una solicitud inexistente (L54-58) | Solo en el `GET`, cuando el id no existe |
| Repetición | Sobrescribe el resultado anterior (L182) | Cada `POST` válido crea una simulación nueva |

## 2. Reglas de negocio, en orden de ejecución

La primera regla que rechaza termina el proceso. La precedencia al simular es `R04 → R01 → R03 → R02`. `R99` solo aplica a la consulta (RN-01).

| Regla | Descripción | RPG |
|---|---|---|
| **RN-01** Existencia (solo consulta) | Si no existe una simulación con el id consultado, el resultado es `R99`. No se evalúa al simular. | L53-58 |
| **RN-02** Valores iniciales | Antes de evaluar, el monto aprobado es 0 y no hay código ni fecha. Un rechazo conserva monto 0 y fecha `null`. | L60-62 |
| **RN-03** Monto solicitado | Si es menor o igual que 0, `R04`. | L65-68 |
| **RN-04** Motivo | Si no es exactamente `VI` o `ED`, `R01`. Distingue mayúsculas. | L71-74 |
| **RN-05** Saldo neto | `neto = abs(saldo − embargos)`. **Riesgo conocido:** si los embargos superan el saldo, o el saldo es negativo, el neto queda positivo. | L77, L116 |
| **RN-06** Sin saldo | Si el neto es exactamente 0, `R03`. | L118-121 |
| **RN-07** Máximo a retirar | `máximo = neto × 0.90`, **truncado** a pesos enteros. | L31, L123 |
| **RN-08** Antigüedad (`VI`) | `meses = (año radicación − año afiliación) × 12 + (mes radicación − mes afiliación)`. Si es menor que 12, `R02`. No se mira el día. | L32, L81-82, L130-136 |
| **RN-09** Tope (`VI`) | `tope = máximo`. | L138 |
| **RN-10** Tope (`ED`) | `tope = menor(máximo, matrícula)`. No se exige antigüedad. | L83-84, L145-148 |
| **RN-11** Monto aprobado | `aprobado = menor(solicitado, tope)`. | L88-91, L99 |
| **RN-12** Código de aprobación | `A00` si el aprobado es igual al solicitado; si no, `A01`. | L93-97 |
| **RN-13** Valoración hasta el día 25 | Si el día de radicación es 25 o anterior, se valora ese mismo día, aunque no sea hábil. | L33, L165-167 |
| **RN-14** Valoración después del 25 | Se parte del día siguiente y se avanza mientras sea sábado, domingo o festivo de la tabla del RPG. Si ese día no cabe en la fecha del RPG, ver C-8 en 10.7. | L167-174 |
| **RN-15** Guardar y responder | Se guarda la simulación y se devuelve su resultado, también en los rechazos `R01` a `R04`. | L104, L182-185 |

**Festivos vigentes para RN-14:** las 36 fechas de 2023 y 2024 de L189-224. El CSV 2025-2027 **no** se usa hasta que se responda P2.

`srCalamidad` (L155-157) es código inactivo: nadie la invoca y no genera regla.

## 3. Modelo de datos

### Entrada

| Dato | Campo RPG | Tipo | Precisión | DDS |
|---|---|---|---|---|
| Fecha de radicación | `SOFECRAD` | Fecha | ISO | L10-11 |
| Motivo | `SOMOTIVO` | Texto | 2 | L12 |
| Fecha de afiliación | `SOFECAFI` | Fecha | ISO | L13-14 |
| Saldo disponible | `SOSALDO` | Decimal | 15,2 | L15 |
| Valor de embargos | `SOEMBARG` | Decimal | 15,2 | L16 |
| Valor de matrícula (obligatorio solo en `ED`, ver 10.2) | `SOMATRIC` | Decimal | 13,0 | L17 |
| Monto solicitado | `SOMONSOL` | Decimal | 13,0 | L18 |

### Salida

| Dato | Campo RPG | Tipo | Precisión | DDS |
|---|---|---|---|---|
| ID de simulación | Reemplaza a `SOIDSOL` (texto de 10, clave única) | UUID generado por el servicio | – | L9, L25 |
| Código de resultado | `RSCODRES` | Texto | 3 | L20 |
| Monto aprobado | `RSMONAPR` | Decimal | 13,0 | L21 |
| Fecha de valoración | `RSFECVAL` | Fecha o `null` | ISO | L22-23 |

La precisión es "dígitos totales, decimales". Los importes se calculan con decimales exactos, nunca con coma flotante binaria.

## 4. Códigos de resultado

| Código | Significado | Regla | Monto | Fecha | ¿Está en el documento? |
|---|---|---|---|---|---|
| `A00` | Aprobado por lo solicitado | RN-12 | Solicitado | Calculada | Sí |
| `A01` | Aprobado por menos de lo solicitado | RN-12 | Tope | Calculada | Sí |
| `R01` | Motivo no válido | RN-04 | 0 | `null` | Sí |
| `R02` | No cumple antigüedad | RN-08 | 0 | `null` | Sí |
| `R03` | Sin saldo | RN-06 | 0 | `null` | Sí |
| `R04` | Monto inválido | RN-03 | 0 | `null` | **No** |
| `R99` | Simulación inexistente (solo `GET`) | RN-01 | – | – | **No** |

## 5. Casos borde

| Caso | Resultado AS-IS | Regla | Cobertura dorada |
|---|---|---|---|
| Embargos mayores que el saldo | Se aprueba sobre la diferencia absoluta | RN-05 | C034, C061, C170, C188 |
| Saldo negativo | Se aprueba sobre el valor absoluto: con saldo -1000000 y embargos 0, hasta 900000. Mismo riesgo que el anterior (P1) | RN-05 | Ninguna |
| Embargos iguales al saldo | `R03` | RN-06 | Ninguna |
| Neto entre 0,01 y 1,11 | `A01` por 0 | RN-07 | Ninguna |
| `ED` con matrícula 0 | `A01` por 0 | RN-10 | Ninguna |
| `ED` con matrícula negativa | `A01` por monto negativo | RN-10 | Ninguna |
| Solicitado igual al tope | `A00` | RN-12 | Ninguna |
| 12 meses de calendario sin cumplir el año exacto | Cumple antigüedad | RN-08 | C014, C018, C078, C132, C134 |
| Afiliación posterior a la radicación | `R02` en `VI`; no se revisa en `ED` | RN-08, RN-10 | Ninguna |
| Radicación el día 25 | Mismo día | RN-13 | C020, C044, C124, C154, C168, C176, C197 |
| Radicación hasta el 25 en día no hábil | Mismo día | RN-13 | 50 casos, por ejemplo C003 y C004 |
| El siguiente día es festivo de 2025 o posterior | Se valora en el festivo | RN-14 | C024, C030, C080, C109, C115 |
| Radicación el 9999-12-31 | El día siguiente no cabe en la fecha del RPG; se espera un error (no ejecutado). El servicio responde `400` sin guardar (C-8 en 10.7) | RN-14 | Ninguna |
| Motivo en minúsculas (`vi`) o vacío (`""`) | `R01` | RN-04 | Ninguna |
| Embargo negativo | Aumenta el neto | RN-05 | Ninguna |
| Neto con más de 13 dígitos enteros | Desborda `wNeto`; se espera un error del RPG (no ejecutado). El servicio responde `400` sin guardar (C-3 en 10.7) | RN-05 | Ninguna |
| Sábado anterior al 2000-01-02 | No se reconoce como sábado (L169) | RN-14 | Ninguna |
| Mismos datos enviados dos veces | El RPG sobrescribe; el servicio crea dos simulaciones | RN-15 | Ninguna |

## 6. Criterios de aceptación

Los escenarios con ID usan datos de `golden/casos.csv`. Los marcados `@sin-cobertura` se derivan de leer el RPG y no tienen caso dorado que los respalde.

```gherkin
# language: es
Característica: Simulación de retiro parcial de cesantías

  @paridad
  Escenario: Paridad con los casos dorados
    Dado los 200 casos de "golden/casos.csv"
    Cuando se simula cada caso
    Entonces coinciden el código, el monto y la fecha de los 200 casos
    Y una fecha esperada vacía equivale a null

  @RN-01 @sin-cobertura
  Escenario: Consulta de una simulación inexistente
    Dado que no existe una simulación con el id consultado
    Cuando se consulta ese id
    Entonces el código es "R99"

  @RN-02 @RN-03 @RN-04 @RN-08
  Esquema del escenario: Rechazos con monto 0 y sin fecha
    Dado el caso dorado "<caso>"
    Cuando se simula el retiro
    Entonces el código es "<codigo>"
    Y el monto aprobado es 0
    Y la fecha de valoración es null

    Ejemplos:
      | caso | codigo | motivo del rechazo    |
      | C065 | R04    | monto solicitado 0    |
      | C105 | R04    | monto solicitado < 0  |
      | C162 | R01    | motivo XX             |
      | C083 | R01    | calamidad no activa   |
      | C041 | R02    | 5 meses de antigüedad |

  @RN-06 @sin-cobertura
  Escenario: Embargos iguales al saldo
    Dado una solicitud "VI" con más de 12 meses de antigüedad
    Y un saldo de 1000000.00 y embargos de 1000000.00
    Y un monto solicitado de 500000
    Cuando se simula el retiro
    Entonces el código es "R03"
    Y el monto aprobado es 0
    Y la fecha de valoración es null

  @RN-03 @RN-04 @RN-06 @RN-08 @sin-cobertura
  Esquema del escenario: Precedencia de los rechazos
    Dado una solicitud con motivo "<motivo>" y monto solicitado <solicitado>
    Y un saldo neto de <neto> y <meses> meses de antigüedad
    Cuando se simula el retiro
    Entonces el código es "<codigo>"

    Ejemplos:
      | motivo | solicitado | neto | meses | codigo |
      | XX     | 0          | 0    | 3     | R04    |
      | XX     | 500000     | 0    | 3     | R01    |
      | VI     | 500000     | 0    | 3     | R03    |

  @RN-05 @riesgo-conocido @P1
  Escenario: Embargos mayores que el saldo (C034)
    Dado una solicitud "VI" radicada el 2025-08-08 con afiliación del 2022-09-02
    Y un saldo de 129823063.35 y embargos de 214520042.24
    Y un monto solicitado de 2612000
    Cuando se simula el retiro
    Entonces el código es "A00"
    Y el monto aprobado es 2612000
    Y la fecha de valoración es 2025-08-08

  @RN-05 @riesgo-conocido @P1 @sin-cobertura
  Escenario: Saldo negativo
    Dado una solicitud "VI" con más de 12 meses de antigüedad
    Y un saldo de -1000000.00 y embargos de 0.00
    Y un monto solicitado de 1000000
    Cuando se simula el retiro
    Entonces el código es "A01"
    Y el monto aprobado es 900000

  @RN-07 @RN-09 @RN-11 @RN-12 @P3
  Escenario: El máximo se trunca (C001)
    Dado una solicitud "VI" radicada el 2025-09-24 con afiliación del 2009-03-28
    Y un saldo de 150847591.79 y embargos de 41071678.71
    Y un monto solicitado de 107668404
    Cuando se simula el retiro
    Entonces el código es "A01"
    Y el monto aprobado es 98798321
    Y la fecha de valoración es 2025-09-24

  @RN-08
  Escenario: La antigüedad ignora el día (C014)
    Dado una solicitud "VI" radicada el 2026-10-17 con afiliación del 2025-10-18
    Y un saldo de 103032869.42 y embargos de 0.00
    Y un monto solicitado de 5466000
    Cuando se simula el retiro
    Entonces el código es "A00"
    Y el monto aprobado es 5466000

  @RN-10 @RN-11 @RN-12
  Esquema del escenario: Tope de educación
    Dado el caso dorado "<caso>"
    Cuando se simula el retiro
    Entonces el código es "<codigo>"
    Y el monto aprobado es <aprobado>

    Ejemplos:
      | caso | codigo | aprobado | límite aplicado      |
      | C002 | A01    | 9490000  | matrícula            |
      | C015 | A01    | 3978330  | 90 % del saldo neto  |
      | C010 | A00    | 838000   | monto solicitado     |

  @RN-12 @sin-cobertura
  Escenario: Monto solicitado igual al tope
    Dado una solicitud "VI" con más de 12 meses de antigüedad
    Y un saldo de 1000000.00 y embargos de 0.00
    Y un monto solicitado de 900000
    Cuando se simula el retiro
    Entonces el código es "A00"
    Y el monto aprobado es 900000

  @RN-13 @RN-14
  Esquema del escenario: Fecha de valoración
    Dado una solicitud que se aprueba, radicada el <radicacion>
    Cuando se simula el retiro
    Entonces la fecha de valoración es <valoracion>

    Ejemplos: Casos dorados
      | radicacion | valoracion | situación                              |
      | 2026-07-25 | 2026-07-25 | C044: día 25, sábado                   |
      | 2025-11-26 | 2025-11-27 | C002: día 26                           |
      | 2025-11-29 | 2025-12-01 | C069: salta el domingo                 |
      | 2026-04-30 | 2026-05-01 | C024: festivo ausente de la tabla (P2) |

    @sin-cobertura
    Ejemplos: Sin caso dorado
      | radicacion | valoracion | situación                              |
      | 2024-04-30 | 2024-05-02 | salta un festivo de la tabla del RPG   |
```

## 7. Contradicciones entre fuentes

En las cuatro manda **el RPG junto con los casos dorados, de forma provisional**. La razón es común: primero se migra el proceso como funciona hoy, y los cambios de reglas los aprueba el dueño del proceso.

| # | Tema | RPG y casos (manda) | Otra fuente | Por qué manda el RPG en este punto | Casos que cambiarían |
|---|---|---|---|---|---|
| **CT-1** | Embargo mayor que saldo | Valor absoluto; se aprueba (L116) | §3.4: el neto nunca es negativo; sin saldo, `R03` | Solo por paridad. **Riesgo conocido; bloquea producción** (P1) | 4: C034, C061, C170, C188 |
| **CT-2** | Festivos | Tabla 2023-2024 (L189-224) | §5: siguiente día hábil; CSV con 2025-2027 | Paridad. Ninguna fuente dice que el CSV esté aprobado para este proceso (P2) | 5: C024, C030, C080, C109, C115 |
| **CT-3** | Decimales del máximo | Trunca (L123) | §4: redondea al peso más cercano | Paridad. La diferencia es de 1 peso por caso (P3) | 21: C001, C005, C012, C015, C018, C043, C051, C055, C064, C066, C078, C082, C086, C094, C099, C122, C128, C140, C165, C195, C197 |
| **CT-4** | Antigüedad | Meses de calendario, sin el día (L130-133) | §3.1: "mínimo un año" | Paridad. El documento no define cómo contar el año | 5: C014, C018, C078, C132, C134 |

Aplicar las cuatro alternativas a la vez cambiaría 33 casos distintos: C018 y C078 están en CT-3 y CT-4.

**Omisiones del documento:** no menciona `R04` ni `R99`. Se conservan los del RPG.

**Límite de esta evidencia:** según el `README.md`, los casos dorados contienen la salida que produce hoy el legado. Demuestran paridad, no que la regla sea correcta.

**Si el negocio aprueba un cambio:** `golden/` y `legacy/` no se tocan. La diferencia se documenta en `reports/paridad.md` con sus IDs, la regla afectada y la aprobación.

## 8. Comportamientos sin cobertura en los casos dorados

Los 200 casos no prueban:

1. `R03`: ningún caso lo produce.
2. `R99`.
3. Aprobaciones por 0 o por monto negativo.
4. Monto solicitado igual al tope.
5. Saldos, embargos o matrículas negativos, y desbordamientos.
6. `ED` con menos de un año de afiliación.
7. Afiliación posterior a la radicación.
8. Precedencia de rechazos: ningún caso incumple dos validaciones.
9. Los festivos de la tabla del RPG y las fechas anteriores a 2000. Las radicaciones van del 2025-02-06 al 2026-11-25.
10. Motivo en minúsculas o vacío.
11. Envío repetido de los mismos datos.
12. El contrato REST: los casos prueban las reglas, no los códigos HTTP ni los errores de formato.

Para estos comportamientos la única evidencia es la lectura del RPG, que no se ha ejecutado en IBM i.

## 9. Preguntas al negocio

| # | Pregunta | Hoy | Impacto |
|---|---|---|---|
| **P1** | Cuando los embargos superan el saldo, o el saldo es negativo, ¿la solicitud debe rechazarse con `R03`? | Se aprueba sobre la diferencia absoluta | 4 casos por embargos; ninguno con saldo negativo. **Bloquea la salida a producción** |
| **P2** | ¿Debe usarse el calendario de festivos 2025-2027, y quién lo mantiene cada año? | Solo se conocen los festivos de 2023 y 2024 | 5 casos cambian de fecha |
| **P3** | ¿El 90 % se trunca o se redondea al peso más cercano? | Se trunca | 21 casos cambian en 1 peso |

### Pendientes adicionales

- **Antigüedad:** ¿"mínimo un año" se cuenta por meses de calendario o de fecha a fecha? Afecta a 5 casos (CT-4).
- **Calamidad (`CA`):** ¿ya hay concepto de Jurídica? El RPG dice "NO ACTIVAR" (L153) y el documento, "En evaluación" (§2). Mientras tanto responde `R01`: C083, C113 y C123.
- **Datos de entrada guardados (C-12):** ¿cuánto tiempo se conservan y quién puede acceder a ellos? Son datos financieros y ninguna fuente lo define.

## 10. Contrato REST

| Operación | Ruta | Lado CQRS |
|---|---|---|
| Simular | `POST /api/v1/retiros-parciales/simulaciones` | Comando |
| Consultar | `GET /api/v1/retiros-parciales/simulaciones/{id}` | Consulta |

Un rechazo de negocio es una simulación válida: se guarda y responde `201`. El `400` queda solo para peticiones mal formadas, que no se evalúan ni se guardan.

### 10.1 Códigos HTTP

| Operación | HTTP | Cuándo | Cuerpo |
|---|---|---|---|
| `POST` | `201 Created` | Simulación guardada: `A00`, `A01`, `R01`, `R02`, `R03` o `R04` | Simulación, con cabecera `Location` |
| `POST` | `400 Bad Request` | JSON inválido, campo obligatorio ausente o `null`, tipo o fecha inválidos, `motivo` de más de 2 caracteres o con caracteres que no se pueden guardar (C-14), número que no cabe en el campo del legado, saldo menos embargos que no cabe en `wNeto` (C-3), o valoración que no cabe en la fecha del RPG (C-8) | Error, sin `codigoResultado` |
| `GET` | `200 OK` | La simulación existe, aunque sea un rechazo | Simulación |
| `GET` | `404 Not Found` | El id no existe, incluido un id que no es un UUID | Error, con `codigoResultado` `R99` |
| Cualquiera | `404`, `405`, `406` o `415` | Ruta inexistente, método no permitido, formato de respuesta o tipo de contenido no admitido (C-16) | Error, sin `codigoResultado` |
| Cualquiera | `500 Internal Server Error` | Fallo inesperado (C-15) | Error genérico, sin `codigoResultado` |

### 10.2 Petición del `POST`

| Campo | Tipo JSON | Obligatorio | Límite de formato | Campo RPG |
|---|---|---|---|---|
| `fechaRadicacion` | Texto `AAAA-MM-DD` | Sí | Fecha real | `SOFECRAD` |
| `motivo` | Texto | Sí | Máximo 2 caracteres | `SOMOTIVO` |
| `fechaAfiliacion` | Texto `AAAA-MM-DD` | Sí | Fecha real | `SOFECAFI` |
| `saldoDisponible` | Número | Sí | 13 enteros y 2 decimales | `SOSALDO` |
| `valorEmbargos` | Número | Sí; `0` si no hay | 13 enteros y 2 decimales | `SOEMBARG` |
| `valorMatricula` | Número | **Solo si `motivo` es `ED`** | 13 enteros, sin decimales | `SOMATRIC` |
| `montoSolicitado` | Número | Sí | 13 enteros, sin decimales | `SOMONSOL` |

- El id no se envía: lo genera el servicio.
- Un número con más decimales de los permitidos da `400`; la entrada nunca se redondea ni se trunca. En un campo sin decimales, `1000.0` se acepta porque su valor es entero (C-11).
- El año `0000` no es una fecha válida: da `400` (C-9).
- `motivo` vacío (`""`) cabe en el campo: no da `400`, sino `R01`. Ausente o `null` da `400` (C-10).
- `motivo` con `U+0000` o con medio carácter, como `"\ud83d"`, da `400` (C-14).
- Los campos desconocidos se ignoran. Un campo repetido, texto después del JSON o un cuerpo que no es un objeto dan `400` (C-17).
- Los dígitos de un número se cuentan sin expandirlo: `1E+999999999` da `400` de inmediato, y `1E3` se acepta como `1000`.
- Un número entre comillas es un tipo inválido.
- Un valor negativo cabe en el campo del legado, así que no da `400`. Un `montoSolicitado` negativo da `R04`.
- El formato se valida antes que las reglas: si falta un campo obligatorio, la respuesta es `400` aunque el monto sea 0.

**Matrícula.** En `golden/casos.csv` nunca llega vacía: vale `0` en los 102 casos `VI` y en los 6 de motivo no válido, y es positiva en los 92 casos `ED`. El RPG solo la usa en `ED` (L146-147). Por eso:
- En `ED` es obligatoria. Si al faltar se tomara como 0, un dato olvidado se convertiría en `A01` por 0.
- En los demás motivos es opcional. Si falta o es `null`, se trata como `0`. Si llega, se valida su formato, pero no afecta el resultado.
- Un `0` explícito en `ED` es válido y conserva el resultado del RPG: `A01` por 0.

### 10.3 Respuesta con la simulación (`201` y `200`)

| Campo | Tipo JSON | Descripción |
|---|---|---|
| `id` | Texto (UUID) | Identificador generado |
| `codigoResultado` | Texto | `A00`, `A01`, `R01`, `R02`, `R03` o `R04` |
| `montoAprobado` | Número | Pesos enteros; 0 en los rechazos |
| `fechaValoracion` | Texto `AAAA-MM-DD` o `null` | Siempre presente; `null` en los rechazos |

El `GET` devuelve el resultado guardado; no lo vuelve a calcular.

### 10.4 Respuesta de error

Usa `application/problem+json` (RFC 9457) y no incluye trazas ni detalles internos.

| Campo | Tipo JSON | Presente en |
|---|---|---|
| `title`, `status`, `detail` | Texto, número, texto | Todos los errores |
| `errores` | Lista de `{campo, mensaje}` | `400`; vacía si el JSON no se puede leer (C-17) |
| `codigoResultado` | Texto, siempre `R99` | Solo el `404` de una simulación inexistente |

### 10.5 Ejemplos

Todos los datos son sintéticos.

**Petición base: vivienda, sin matrícula**

```json
{
  "fechaRadicacion": "2026-03-10",
  "motivo": "VI",
  "fechaAfiliacion": "2019-05-20",
  "saldoDisponible": 20000000.00,
  "valorEmbargos": 5000000.00,
  "montoSolicitado": 15000000
}
```

`201 Created`, con `Location: /api/v1/retiros-parciales/simulaciones/3f2b8c1e-5d47-4a90-9c36-7e1a2b4d6f80`. Un `GET` a esa ruta responde `200 OK` con el mismo cuerpo:

```json
{
  "id": "3f2b8c1e-5d47-4a90-9c36-7e1a2b4d6f80",
  "codigoResultado": "A01",
  "montoAprobado": 13500000,
  "fechaValoracion": "2026-03-10"
}
```

**Educación, con matrícula**

```json
{
  "fechaRadicacion": "2026-03-10",
  "motivo": "ED",
  "fechaAfiliacion": "2019-05-20",
  "saldoDisponible": 20000000.00,
  "valorEmbargos": 0.00,
  "valorMatricula": 4000000,
  "montoSolicitado": 3500000
}
```

`201 Created`

```json
{
  "id": "8a6d0f42-1c95-4e3b-b7d8-52f09e6c1a34",
  "codigoResultado": "A00",
  "montoAprobado": 3500000,
  "fechaValoracion": "2026-03-10"
}
```

**Rechazo de negocio: petición base con `montoSolicitado` en 0**

`201 Created`

```json
{
  "id": "c47e9b15-62a8-4d0f-8e21-0b93d5a7f6c2",
  "codigoResultado": "R04",
  "montoAprobado": 0,
  "fechaValoracion": null
}
```

**Petición mal formada: `ED` sin matrícula y con una fecha inexistente**

`400 Bad Request`

```json
{
  "title": "Petición mal formada",
  "status": 400,
  "detail": "La petición tiene campos ausentes o inválidos.",
  "errores": [
    { "campo": "fechaRadicacion", "mensaje": "Debe ser una fecha válida con formato AAAA-MM-DD." },
    { "campo": "valorMatricula", "mensaje": "Es obligatorio cuando el motivo es ED." }
  ]
}
```

**Consulta de un id inexistente**

`404 Not Found`

```json
{
  "title": "Simulación no encontrada",
  "status": 404,
  "detail": "No existe una simulación con el id indicado.",
  "codigoResultado": "R99"
}
```

### 10.6 Criterios de aceptación del contrato

La "petición base" es la primera de 10.5.

```gherkin
# language: es
Característica: Contrato REST de simulaciones

  @RN-15
  Escenario: Crear y consultar una simulación
    Dado la petición base
    Cuando se envía el POST
    Entonces la respuesta es 201
    Y la cabecera "Location" apunta a la simulación creada
    Y "codigoResultado" es "A01"
    Y "montoAprobado" es 13500000
    Y "fechaValoracion" es "2026-03-10"
    Y un GET a esa ubicación responde 200 con el mismo cuerpo

  @RN-03 @RN-04 @RN-15
  Esquema del escenario: Un rechazo de negocio se guarda
    Dado la petición base con "<campo>" igual a <valor>
    Cuando se envía el POST
    Entonces la respuesta es 201
    Y "codigoResultado" es "<codigo>"
    Y "montoAprobado" es 0
    Y "fechaValoracion" está presente y es null
    Y un GET a la ubicación devuelta responde 200 con el mismo cuerpo

    Ejemplos:
      | campo           | valor  | codigo |
      | montoSolicitado | 0      | R04    |
      | montoSolicitado | -50000 | R04    |
      | motivo          | "XX"   | R01    |
      | motivo          | "CA"   | R01    |
      | motivo          | "vi"   | R01    |
      | motivo          | ""     | R01    |

  Esquema del escenario: Una petición mal formada no se evalúa ni se guarda
    Dado la petición base con "<campo>" <cambio>
    Cuando se envía el POST
    Entonces la respuesta es 400
    Y "errores" incluye el campo "<campo>"
    Y la respuesta no contiene "codigoResultado"
    Y no se guarda ninguna simulación

    Ejemplos:
      | campo           | cambio                    |
      | motivo          | ausente                   |
      | motivo          | igual a null              |
      | motivo          | igual a "VIV"             |
      | motivo          | igual a "\u0000"          |
      | motivo          | igual a "\ud83d"          |
      | saldoDisponible | igual a "1000"            |
      | montoSolicitado | igual a 1E+999999999      |
      | saldoDisponible | igual a null              |
      | montoSolicitado | igual a "abc"             |
      | fechaRadicacion | igual a "2026-02-30"      |
      | fechaRadicacion | igual a "0000-01-01"      |
      | fechaAfiliacion | igual a "0000-01-01"      |
      | saldoDisponible | igual a 10000000000000.00 |
      | valorEmbargos   | igual a 0.001             |
      | montoSolicitado | igual a 1000.50           |

  @RN-05
  Escenario: Saldo menos embargos no cabe en el campo de trabajo
    Dado la petición base con "saldoDisponible" igual a 9999999999999.99
    Y con "valorEmbargos" igual a -0.01
    Cuando se envía el POST
    Entonces la respuesta es 400
    Y "errores" incluye los campos "saldoDisponible" y "valorEmbargos"
    Y la respuesta no contiene "codigoResultado"
    Y no se guarda ninguna simulación

  @RN-14
  Escenario: La fecha de valoración no cabe en la fecha del RPG
    Dado la petición base con "fechaRadicacion" igual a "9999-12-31"
    Cuando se envía el POST
    Entonces la respuesta es 400
    Y "errores" incluye el campo "fechaRadicacion"
    Y la respuesta no contiene "codigoResultado"
    Y no se guarda ninguna simulación

  @RN-03 @RN-14
  Escenario: Un rechazo tiene prioridad sobre la fecha que no cabe
    Dado la petición base con "fechaRadicacion" igual a "9999-12-31"
    Y con "montoSolicitado" igual a 0
    Cuando se envía el POST
    Entonces la respuesta es 201
    Y "codigoResultado" es "R04"

  Escenario: Un entero escrito con decimal cero se acepta
    Dado la petición base con "montoSolicitado" igual a 1000.0
    Cuando se envía el POST
    Entonces la respuesta es 201
    Y "codigoResultado" es "A00"
    Y "montoAprobado" es 1000

  Escenario: JSON ilegible
    Dado un cuerpo que no es JSON válido
    Cuando se envía el POST
    Entonces la respuesta es 400
    Y no se guarda ninguna simulación

  Esquema del escenario: JSON legible pero irregular (C-17)
    Dado la petición base con <irregularidad>
    Cuando se envía el POST
    Entonces la respuesta es <http>

    Ejemplos:
      | irregularidad                 | http |
      | un campo desconocido          | 201  |
      | "montoSolicitado" repetido    | 400  |
      | texto después del JSON        | 400  |

  Escenario: Error inesperado (C-15)
    Dado que la base de datos falla al guardar
    Cuando se envía la petición base
    Entonces la respuesta es 500 con un mensaje genérico
    Y ni la respuesta ni los logs contienen SQL, montos o datos de la solicitud

  @RN-10
  Escenario: La matrícula es obligatoria en educación
    Dado la petición base con motivo "ED" y sin "valorMatricula"
    Cuando se envía el POST
    Entonces la respuesta es 400
    Y "errores" incluye el campo "valorMatricula"

  @RN-09
  Escenario: La matrícula no afecta a vivienda
    Dado la petición base con "valorMatricula" igual a 1
    Cuando se envía el POST
    Entonces la respuesta es 201
    Y "codigoResultado" es "A01"
    Y "montoAprobado" es 13500000

  @RN-01
  Esquema del escenario: Consultar un id inexistente
    Dado que no existe una simulación con id "<id>"
    Cuando se envía el GET con ese id
    Entonces la respuesta es 404
    Y "codigoResultado" es "R99"

    Ejemplos:
      | id                                   |
      | 00000000-0000-4000-8000-000000000000 |
      | no-es-un-uuid                        |
```

### 10.7 Decisiones del contrato

Son decisiones técnicas ya confirmadas, no preguntas al negocio. C-14 a C-17 las tomó el responsable del repositorio, Eduardo Pacheco, el 2026-12-26.

| # | Punto | Decisión | Motivo |
|---|---|---|---|
| **C-1** | Obligatoriedad de `valorMatricula` | Obligatoria solo en `ED` | El RPG solo la usa en `ED`, y los casos `VI` traen `0` |
| **C-2** | `motivo` con más de 2 caracteres | `400`, sin guardar | No cabe en `SOMOTIVO`. Los 200 casos dorados tienen motivos de 2 caracteres, así que no afecta la paridad |
| **C-3** | Saldo menos embargos con más de 13 dígitos enteros, aunque cada valor quepa | `400`, sin guardar. Se comprueba en RN-05, así que `R04` y `R01` tienen prioridad, como en el RPG. `errores` informa `saldoDisponible` y `valorEmbargos` | Solo ocurre con signos opuestos. No cabe en `wNeto`, así que no hay resultado del RPG que reproducir |
| **C-4** | Identificador | UUID generado por el servicio | El `POST` no recibe un id del legado |
| **C-5** | `GET` con un id que no es UUID | `404` con `R99` | Ese id no existe |
| **C-6** | `POST` repetido con los mismos datos | Crea una simulación nueva | El `POST` no busca una solicitud previa |
| **C-7** | Contenido de la respuesta | Solo id, código, monto y fecha | No se repiten los datos de entrada |
| **C-8** | Radicación el `9999-12-31` | `400`, sin guardar, solo si la solicitud llega al cálculo de la fecha: `R01` a `R04` tienen prioridad. `errores` informa `fechaRadicacion` | El día siguiente no cabe en la fecha del RPG (L168), así que no hay resultado que reproducir |
| **C-9** | Año `0000` en cualquiera de las fechas | `400`, sin guardar. Es un error de formato, anterior a las reglas | La fecha del RPG empieza en el año 0001; Java sí aceptaría el 0000 |
| **C-10** | `motivo` vacío (`""`) | `201` con `R01`. Ausente o `null`, `400` | Un texto vacío cabe en `SOMOTIVO` y el RPG lo rechazaría en L71-74 |
| **C-11** | `1000.0` en un campo sin decimales | Se acepta | Su valor es entero y no se pierde nada |
| **C-12** | Datos que se guardan | La entrada y el resultado. El `GET` solo devuelve el resultado (C-7) y la entrada no se escribe en los logs. **Sin definir:** el plazo de conservación y quién accede a los datos de entrada (sección 9) | Permite explicar cada resultado y ubicar las simulaciones afectadas por P1 a P3. `RETCESPF` también tiene ambos en el mismo registro |
| **C-13** | Fecha y hora de creación | La base de datos la asigna al guardar. No interviene en ninguna regla y el `GET` no la devuelve | El RPG no la tiene. Hará falta para aplicar un plazo de conservación y para saber qué simulaciones son anteriores a un cambio de regla |
| **C-14** | `motivo` con `U+0000` o con medio carácter (surrogate suelto) | `400`, sin guardar. Es un error de formato, anterior a `R04` y `R01` | PostgreSQL no guarda `U+0000`, y medio carácter no es texto UTF-8 válido. Sin esto, el rechazo `R01` no se podría guardar |
| **C-15** | Error inesperado | `500` con un mensaje genérico. En los logs quedan el tipo de excepción y las líneas de código, nunca los mensajes | Los mensajes pueden contener SQL o datos de la solicitud |
| **C-16** | Errores HTTP ajenos a una simulación | `404`, `405`, `406` y `415` con el formato de 10.4 y sin `R99`. Un `406` se responde sin simular ni guardar | `R99` significa solo "simulación inexistente" |
| **C-17** | JSON legible pero irregular | Un campo desconocido, incluido `id`, se ignora. Un campo repetido, texto después del JSON o un cuerpo que no es un objeto dan `400` con `errores` vacía | Con un campo repetido no se sabe qué valor cuenta |
