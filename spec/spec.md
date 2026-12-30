# RETCES01 · Especificación funcional de la simulación de retiro parcial

## 1. Contexto y alcance

El objetivo es reproducir la respuesta de RETCES01 para una solicitud de retiro parcial. El programa procesa una solicitud ya registrada y escribe el resultado en el mismo registro. El documento funcional describe una simulación previa a la radicación formal. Aquí se especifica la evaluación de los datos suministrados, incluida la fecha de radicación usada para calcular la valoración.

El dominio y los datos son sintéticos. Esta especificación describe el comportamiento legado, incluidas las discrepancias con la intención funcional. La ejecución en IBM i y la prueba de paridad del servicio quedan pendientes.

## 2. Fuentes y método

| Alias | Fuente y ubicación |
|---|---|
| README | [Encargo](../README.md#L40), líneas 5, 11–21 y 40–46. Objetivo, procedencia de los casos y requisitos de R1. |
| RPG | [RETCES01.rpgle](../legacy/RETCES01.rpgle#L19), líneas 19–48 declaraciones, 53–104 flujo, 115–186 subrutinas, 188–224 tabla FES. |
| DDS | [RETCESPF.dds](../legacy/RETCESPF.dds#L6), líneas 6–25. Formato físico y clave. |
| DOC | [Reglas v1.3](../docs/reglas-negocio.md#L3), revisión de 2016, §§1–6. |
| CAL | [Calendario de referencia](../docs/festivos-colombia-2025-2027.csv#L1), líneas 1–54. Columnas fecha y nombre, 17/18/18 fechas para 2025/2026/2027. |
| G | [Casos golden](../golden/casos.csv#L1), líneas 1–201. El número del ID más uno identifica la línea del archivo inspeccionado. |

**Hechos** son declaraciones de las fuentes y valores leídos del CSV. **Inferencias** son resultados derivados del flujo estático, incluidos los bordes sin ejemplo observado. **Hipótesis** son interpretaciones pendientes de confirmación. Las decisiones de la sección 8 se limitan a la reproducción del legado.

## 3. Reglas en orden de ejecución

Aplicar la primera causa de rechazo alcanzada. Cada llamada a `srFin` actualiza RETCESR, copia RSCODRES a pCodRes, activa LR y retorna del programa (RPG 181–186). Los rechazos terminan antes del cálculo de valoración.

| Regla | Condición y efecto | Evidencia |
|---|---|---|
| RN-001 | Buscar por pIdSol mediante CHAIN. Si falta la fila, devolver R99 por parámetro y terminar sin UPDATE. | RPG 53–58 |
| RN-002 | En la fila encontrada inicializar en memoria código en blancos, monto en 0 y fecha en 0001-01-01. La sustitución de resultados anteriores se persiste al ejecutar UPDATE en RN-011. | RPG 60–62, 181–186 |
| RN-003 | Si SOMONSOL ≤ 0, terminar con R04. | RPG 64–68, C065, C096, C105 |
| RN-004 | Si SOMOTIVO es distinto de VI y ED, terminar con R01. CA también se rechaza. La subrutina srCalamidad carece de llamada alcanzable. | RPG 70–85, 151–157, C083 |
| RN-005 | Calcular neto = abs(SOSALDO − SOEMBARG). Si neto = 0, terminar con R03. | RPG 115–121, DEC-001 |
| RN-006 | Calcular máximo = truncar a pesos enteros (neto × 0,90). Mantener los centavos hasta convertir el producto a entero. | RPG 31, 39–42, 123, DEC-002 |
| RN-007 | VI exige 12 × (año de radicación − año de afiliación) + mes de radicación − mes de afiliación ≥ 12. Ignorar los días. Si falla, terminar con R02. En otro caso, tope = máximo. | RPG 32, 81–82, 129–139, C014, C041 |
| RN-008 | ED usa tope = mínimo(máximo, SOMATRIC). Esta rama omite el cálculo de antigüedad. | RPG 83–84, 144–149, C002 |
| RN-009 | Aprobado = mínimo(SOMONSOL, tope). Si aprobado = SOMONSOL asignar A00. En otro caso asignar A01. Asignar el monto a RSMONAPR incluso cuando el tope sea cero y continuar a valoración. | RPG 87–101, C001, C003 |
| RN-010 | Hasta el día 25 inclusive usar la fecha de radicación, incluso en fin de semana o festivo. Después del 25 empezar al día siguiente y avanzar mientras el residuo de los días desde 2000-01-02 entre 7 sea 0 o 6, o la fecha figure en FES. | RPG 33–34, 101–102, 164–176, C014, C020, C109 |
| RN-011 | En aprobación asignar la fecha calculada. En R04, R01, R03 y R02 conservar monto 0 y fecha 0001-01-01. En ambos caminos srFin ejecuta UPDATE antes de copiar el código a pCodRes y retornar. R99 sale por RN-001. | RPG 60–74, 99–104, 118–121, 133–136, 181–186 |

FES es una tabla interna de 36 fechas de 2023 y 2024. En 2025–2026 el bucle solo descarta sábados y domingos. Para candidatos anteriores al 2000-01-02, un residuo con signo puede dar −1 en sábado (1999-12-31 + 1 día). El bucle solo compara con 0 y 6. Verificar en IBM i antes de generalizar el uso de un módulo positivo a ese intervalo. También queda sin verificar el avance desde 9999-12-31.

## 4. Modelo de datos

La interfaz RPG declara pIdSol char(10) para la búsqueda y pCodRes char(3) para devolver el código. RETCESPF se abre por clave para actualización. Su formato RETCESR tiene clave única SOIDSOL (RPG 21–26, DDS 6–25).

| DDS | Tipo | Columna de G o procedencia | Uso |
|---|---|---|---|
| SOIDSOL | 10A | pIdSol | Identificador de solicitud |
| SOFECRAD | L ISO | fecha_radicacion | Corte y antigüedad |
| SOMOTIVO | 2A | motivo | Rama de evaluación |
| SOFECAFI | L ISO | fecha_afiliacion | Antigüedad VI |
| SOSALDO | 15P 2 | saldo_disponible | Saldo antes del descuento |
| SOEMBARG | 15P 2 | valor_embargos | Embargos |
| SOMATRIC | 13P 0 | valor_matricula | Tope ED |
| SOMONSOL | 13P 0 | monto_solicitado | Monto pedido |
| RSCODRES | 3A | esperado_codigo | Resultado copiado a pCodRes |
| RSMONAPR | 13P 0 | esperado_monto_aprobado | Pesos enteros |
| RSFECVAL | L ISO | esperado_fecha_valoracion | Fecha o centinela físico en rechazo |

En DDS, A indica caracteres y P indica decimal empaquetado. 15P 2 admite 15 dígitos totales, dos de ellos decimales. 13P 0 admite 13 dígitos enteros. El RPG declara wNeto packed(15:2), wMaxRet, wTope y wMonto packed(13:0), wMeses y wDiaSem int(10) y wFecVal date (39–48).

Usar caso_id como identificador del ejemplo. El CSV aporta siete entradas de negocio y tres resultados. Se presupone una fila existente para evaluar cada ejemplo. La correspondencia de caso_id con la clave física está sin confirmar. El DDS carece de restricciones explícitas de signo para matrícula, saldo y embargos. Una diferencia absoluta que exceda la capacidad de wNeto carece de tratamiento explícito en el flujo inspeccionado.

## 5. Resultados y cobertura

| Código | Significado | Monto y fecha observables en G | Filas | Ejemplo |
|---|---|---|---:|---|
| A00 | Total | Solicitado y fecha RN-010 | 78 | C014 |
| A01 | Parcial | Tope y fecha RN-010 | 109 | C001, C002 |
| R04 | Monto inválido | 0 y fecha vacía | 3 | C105 |
| R01 | Motivo inválido | 0 y fecha vacía | 6 | C023 |
| R03 | Neto cero | Sin ejemplo. Se infiere 0 y centinela físico | 0 | RPG 118–121 |
| R02 | Antigüedad insuficiente | 0 y fecha vacía | 4 | C041 |
| R99 | Solicitud inexistente | Sin fila que actualizar. Solo pCodRes | 0 | RPG 53–58 |

**Contraste local reproducible.** El bloque de PROMPT-002 en [AI_LOG](../AI_LOG.md#auditoria-r1) reproduce el cálculo. Evaluar solo las columnas 2–8 con decimales exactos y fechas ISO. Comparar después con las columnas 9–11, representando el centinela de rechazo como vacío. Repetir cambiando solo la conversión a redondeo al entero más cercano con mitades hacia arriba, y luego solo FES por CAL sobre el cálculo base.

Se leyeron 200 filas de 11 columnas, 200 IDs y 200 combinaciones distintas de las siete entradas. Hubo 99 radicaciones en 2025 y 101 en 2026. Con las decisiones de la sección 8, el cálculo local produjo 0 diferencias de código, 0 de monto y 0 de fecha frente a G. Es una reconstrucción en memoria basada en esos mismos ejemplos. Queda pendiente la verificación independiente del servicio.

## 6. Casos borde y trazabilidad

Los grupos de esta tabla pueden superponerse. Los ejemplos sintéticos de la sección 7 expresan inferencias cuando faltan registros discriminantes.

| Reglas | Evidencia en G | Límite pendiente o caso sintético |
|---|---|---|
| RN-001–004 | Dos montos cero, uno negativo. Se rechazan CA × 3, SA, VJ y XX. | Ausencia de fila y fallos simultáneos. |
| RN-005–006 | Cuatro embargos superiores al saldo. 21 resultados cambian al redondear. | Saldo igual a embargos, máximo cero, solicitud igual al máximo. |
| RN-007 | Cinco VI con 12 meses antes del aniversario diario, todos aprobados. | Faltan VI de 11 y 13 meses. |
| RN-008–009 | De las 109 parciales, 72 alcanzan la matrícula en ED y 37 quedan limitadas por el máximo calculado (34 VI y 3 ED, C015, C104, C185). | Faltan ED con menos de 12 meses, matrícula cero o negativa e igualdad entre solicitud y matrícula. |
| RN-010–011 | Siete aprobaciones el día 25, diez radicadas el 26, 38 en fin de semana hasta el 25 y seis valoraciones que cambian de mes. | Cambio de año y festivo interno de FES en el recorrido. |

**Límites inferidos del RPG y DDS.** Si el neto está entre 0,01 y 1,11 inclusive, RN-005 permite continuar y RN-006 produce máximo cero. Superadas las demás validaciones, el resultado con matrícula no negativa es A01 por cero con fecha. Una matrícula ED negativa pasa directamente al tope y puede producir A01 negativo. DOC 23 fija un techo y omite un mínimo. Ambos resultados requieren distinguir reproducción de política futura.

El mayor valor positivo de 15P 2 es 9 999 999 999 999,99. Su 90 % truncado cabe en 13P 0 (máximo 9 999 999 999 999). Con saldo y embargos de signos opuestos, la diferencia puede llegar a 19 999 999 999 999,98. En ese caso la asignación a wNeto excede 15P 2 (RPG 116). Quedan sin verificar en IBM i el efecto del desbordamiento y los errores de actualización. El flujo carece de un código de negocio explícito para esas fallas.

## 7. Criterios de aceptación

Los ejemplos con ID usan los siete datos de la fila indicada (RN-003 a RN-011). La palabra `vacía` expresa la representación en G. El archivo valida las salidas observables. La escritura física se infiere del RPG.

```gherkin
# language: es
Característica: Simulación de una solicitud existente
  Esquema del escenario: Evaluar los datos del caso <id>
    Dado que existe una solicitud con las entradas del caso <id>
    Cuando RETCES01 evalúa la solicitud
    Entonces devuelve <codigo> y graba el mismo código
    Y el monto aprobado es <monto>
    Y la fecha de valoración observable es <fecha>

    Ejemplos:
      | id   | codigo | monto    | fecha      |
      | C001 | A01    | 98798321 | 2025-09-24 |
      | C002 | A01    | 9490000  | 2025-11-27 |
      | C014 | A00    | 5466000  | 2026-10-17 |
      | C020 | A01    | 3206000  | 2025-11-25 |
      | C044 | A01    | 13025000 | 2026-07-25 |
      | C024 | A01    | 7755000  | 2026-05-01 |
      | C034 | A00    | 2612000  | 2025-08-08 |
      | C041 | R02    | 0        | vacía      |
      | C083 | R01    | 0        | vacía      |
      | C105 | R04    | 0        | vacía      |
      | C109 | A00    | 48942000 | 2025-06-30 |
```

Ejemplos sintéticos derivados del orden y las fórmulas RPG. El centinela se expresa en el formato físico.

```gherkin
# language: es
Característica: Precedencia y límites inferidos
  Escenario: Clave ausente (RN-001)
    Dado que SOIDSOL no existe en RETCESPF
    Cuando se busca esa clave
    Entonces pCodRes es R99 y no se actualiza ningún registro

  Escenario: Reemplazar una aprobación anterior (RN-002, RN-003, RN-011)
    Dada la fila de C065 con resultado anterior A00, monto 10 y fecha 2026-08-31
    Cuando se procesa nuevamente su solicitud de cero pesos
    Entonces se devuelve R04 y se actualiza la misma fila con R04, 0 y 0001-01-01

  Esquema del escenario: Aplicar la primera salida alcanzable (RN-003 a RN-011)
    Dada una solicitud existente radicada el 2026-05-10 con saldo 100
    Y motivo <motivo>, afiliación <alta>, embargos <embargo> y matrícula <matricula>
    Cuando se solicitan <pedido> pesos
    Entonces se devuelve y graba <codigo> con monto <monto> y fecha física <fecha>

    Ejemplos:
      | motivo | alta       | embargo | matricula | pedido | codigo | monto | fecha      |
      | CA     | 2025-06-01 | 100     | 0         | 0      | R04    | 0     | 0001-01-01 |
      | CA     | 2025-06-01 | 100     | 0         | 1      | R01    | 0     | 0001-01-01 |
      | VI     | 2025-06-01 | 100     | 0         | 1      | R03    | 0     | 0001-01-01 |
      | VI     | 2025-06-01 | 0       | 0         | 1      | R02    | 0     | 0001-01-01 |
      | VI     | 2025-05-31 | 0       | 0         | 90     | A00    | 90    | 2026-05-10 |
      | VI     | 2025-04-01 | 0       | 0         | 91     | A01    | 90    | 2026-05-10 |
      | ED     | 2026-05-01 | 0       | 0         | 1      | A01    | 0     | 2026-05-10 |
      | ED     | 2026-05-01 | 0       | -1        | 1      | A01    | -1    | 2026-05-10 |
      | ED     | 2026-05-01 | 0       | 50        | 50     | A00    | 50    | 2026-05-10 |
      | ED     | 2026-05-01 | 99.99   | 50        | 1      | A01    | 0     | 2026-05-10 |

  Esquema del escenario: Avanzar después del corte (RN-010)
    Dada una solicitud VI existente con afiliación 2020-01-01 y radicación <fecha>
    Y saldo 100, embargos 0 y matrícula 0
    Cuando se solicitan 10 pesos
    Entonces se devuelve A00 con 10 pesos y valoración <valoracion>

    Ejemplos:
      | fecha      | valoracion |
      | 2023-12-29 | 2024-01-02 |
      | 2025-12-31 | 2026-01-01 |
```

## 8. Contradicciones y precedencia de fuentes

Se decide por condición y salida. El flujo alcanzable explica el mecanismo y los casos que diferencian alternativas aportan evidencia sobre el resultado esperado. El DDS fija la representación física. El calendario externo permite medir el efecto de sustituir FES. Las omisiones se distinguen de las contradicciones directas.

| ID y estado | Fuentes, comportamiento observado y diferencia | Fuente que prevalece, justificación e impacto |
|---|---|---|
| DEC-001 · Resuelta para reproducción | DOC 24–25 y 29 implica R03 si se agota el saldo. RPG 116–123 toma valor absoluto. C034, C061, C170 y C188 esperan A00 con embargos superiores al saldo. | RPG y G explican las cuatro aprobaciones. Usar la magnitud de la diferencia permite aprobar aun con exceso de embargos. La igualdad sí activa R03 por código. |
| DEC-002 · Resuelta para reproducción | DOC 29–30 pide redondeo al peso más cercano. RPG 39–40 y 123 asigna a entero. C001 da 98 798 321,772 antes de convertir y espera 98 798 321. | Prevalece G para la conversión, coherente con el destino entero RPG. Truncar el producto positivo evita aumentar un peso en 21 filas, entre ellas C005 y C012. |
| DEC-003 · Resuelta para reproducción | DOC 35 habla de día hábil. RPG 164–176 y 188–224 consulta FES. CAL 10, 24, 28 y 33 excluiría fechas esperadas por C109, C024, C030/C115 y C080, respectivamente. | Prevalecen RPG y G. Sustituir FES por CAL movería C109 al 2025-07-01, C024 al 2026-05-04, C030 y C115 al 2026-06-30 y C080 al 2026-11-03. Conservar FES para reproducirlos. |
| DEC-004 · Resuelta para reproducción | DOC 22 dice mínimo un año. RPG 129–138 cuenta meses. C014, C018, C078, C132 y C134 se aprueban antes del aniversario diario. | RPG y G precisan la ambigüedad. Contar meses permite aprobar desde el inicio del mes del aniversario. |
| DEC-005 · Resuelta para reproducción | DOC 12–18 deja CA en evaluación. RPG 71–85 y 151–157 excluye esa ruta. C083, C113 y C123 esperan R01. | Prevalecen la validación activa y G. CA con monto positivo produce R01. El tope de la subrutina inactiva queda fuera del cálculo. |
| DEC-006 · Resuelta por interfaz | RPG 60–62 y 181–186 guarda 0001-01-01 en rechazos existentes. Las 13 filas rechazadas de G tienen fecha vacía y monto 0, por ejemplo C023, C041 y C065. | DDS 22–23 y RPG describen el dato físico. G define su representación esperada para comparar. Traducir el centinela a ausencia de fecha solo en rechazos. |
| DEC-007 · R04 corroborado, R99 inferido del flujo | DOC 37–45 omite R04 y R99. RPG 53–68 define ambos. C065, C096 y C105 corroboran R04. G carece de un indicador de fila ausente. | Prevalece RPG por sus salidas explícitas. Incluir R04 para monto no positivo y reservar R99 para búsqueda fallida, sin atribuirle monto ni fecha persistidos. |

**Clasificación de la auditoría.** DEC-001 y DEC-002 son contradicciones directas con DOC. En DEC-002 los 21 cambios corresponden al monto final tras aplicar topes. Ningún caso discriminante resuelve empates exactos de medio peso. DEC-003 enfrenta dos calendarios para interpretar «hábil» (cinco filas, cuatro fechas originales distintas). DEC-004 y DEC-005 precisan ambigüedades. DEC-006 es una convención de comparación, provisional respecto del almacenamiento real. DEC-007 completa el catálogo.

**Omisiones adicionales.** DOC 35 generaliza la valoración a las solicitudes radicadas. Las salidas anticipadas del RPG y los 13 rechazos de G delimitan esa regla a las aprobaciones (RN-010–011). DOC §§3–4 tampoco indica el orden de fallos ni qué hacer con topes no positivos. Se conserva el orden del RPG y la comparación de RN-009 por ser explícitos. La persistencia de una fila previa (RPG 53 y 182) y la simulación antes de la radicación formal (DOC 8) pueden coexistir. G no establece la identidad de esa fila. El contraste base no reveló otra contradicción directa entre salidas de G y la reconstrucción.

## 9. Preguntas al dueño de negocio

Prioridad por impacto sobre las salidas y por incertidumbre que persiste tras el análisis. Las dos primeras preguntas tratan posibles cambios del comportamiento reproducido. La tercera cubre entradas ausentes de G. Ninguna se ha enviado al panel en esta actividad. El límite global es de tres durante toda la prueba (README 46 y 98).

1. **Alta · DEC-001.** Cuando los embargos superan el saldo, ¿debe conservarse la aprobación observada en C034 o aplicar R03 según la interpretación de DOC §3?
2. **Alta · DEC-003.** ¿La valoración debe conservar la tabla histórica o usar el calendario de referencia aunque cambie la fecha de cinco solicitudes?
3. **Alta · RN-008 y RN-009.** ¿Qué resultado debe recibir una solicitud de educación con matrícula cero o negativa, dado que el flujo puede aprobar parcialmente cero o un monto negativo?

Hasta recibir una decisión, las preguntas permanecen abiertas y los ejemplos inferidos conservan su carácter provisional.
