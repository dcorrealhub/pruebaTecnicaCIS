# Reporte de paridad — RETCES01

Fecha: 2026-12-28 · Código evaluado: `79ee4c8` · Comando: `cd service && mvn -B verify`

## Resultado

**191 casos en paridad exacta y 9 divergencias intencionales. Ninguna diferencia sin explicar.**

| Medida | Casos |
| --- | --- |
| Total ejecutado | 200 |
| En paridad exacta (código, monto y fecha) | 191 |
| Divergencias intencionales | 9 |
| Diferencias sin explicar | 0 |

Con todas las políticas en modo legado, el servicio coincide con RETCES01 en **200 de 200**. La migración es fiel; las 9 divergencias salen solo de dos correcciones que se pueden revertir por configuración.

## Divergencias intencionales

### D-01 — El legado aprueba retiros cuando el embargo supera el saldo (4 casos)

Cuando el embargo supera el saldo, el RPG calcula el neto con `%abs` y vuelve positivo un valor negativo. El documento funcional (§3.4) ordena rechazar con R03. El comentario de 2016 en el programa dice que `%abs` se puso para evitar una caída, no por una regla de negocio.

| Caso | Regla | Legado | Nuevo |
| --- | --- | --- | --- |
| C034 | RN-03 | A00, $2.612.000, 2025-08-08 | R03, $0, sin fecha |
| C061 | RN-03 | A00, $6.877.000, 2026-06-19 | R03, $0, sin fecha |
| C170 | RN-03 | A00, $1.420.000, 2026-02-17 | R03, $0, sin fecha |
| C188 | RN-03 | A00, $4.311.000, 2026-09-01 | R03, $0, sin fecha |

**Impacto:** se dejan de aprobar $15.220.000 sobre saldos embargados.

### D-02 — El legado valora en días festivos (5 casos)

La tabla de festivos del RPG termina en 2024. Desde 2025 no reconoce ninguno, aunque el documento (§5) pide el siguiente día hábil. El código y el monto no cambian.

| Caso | Regla | Legado | Nuevo | Festivo que el legado no reconoce |
| --- | --- | --- | --- | --- |
| C024 | RN-09 | 2026-05-01 | 2026-05-04 | Día del Trabajo |
| C030 | RN-09 | 2026-06-29 | 2026-06-30 | San Pedro y San Pablo |
| C080 | RN-09 | 2026-11-02 | 2026-11-03 | Todos los Santos |
| C109 | RN-09 | 2025-06-30 | 2025-07-01 | Sagrado Corazón / San Pedro y San Pablo |
| C115 | RN-09 | 2026-06-29 | 2026-06-30 | San Pedro y San Pablo |

**Impacto:** $0. La valoración se corre 7 días en total.

## Por qué se puede confiar en el resultado

| Riesgo | Cómo se controla |
| --- | --- |
| Que una divergencia esconda un defecto | Cada una comprueba el valor del legado, el corregido, la regla que lo explica, y que al revertir **solo** esa política se obtiene de nuevo la salida del legado |
| Que aparezca una diferencia nueva, o desaparezca una declarada | La prueba exige que difieran exactamente esos 9 casos |
| Que una política afecte a otra | Se activa cada corrección por separado y cambian solo los casos de la spec: 4, 5, 21 y 5 |
| Que las fuentes se lean incompletas | Conteos de control: 200 casos, 36 festivos del RPG y 53 del calendario |
| Que solo funcione en memoria | Los 200 casos se enviaron también por HTTP al servicio con PostgreSQL 16: 191 y 9 con las políticas aprobadas, 200 de 200 en modo legado, y cada `GET` igual a su `POST` |

Los casos dorados y el programa legado no se modificaron. El detalle por caso queda en `service/target/paridad/detalle.csv` en cada ejecución. El envío por HTTP a PostgreSQL se hizo con un script local que no está en el repositorio; las pruebas automáticas usan H2.

## Situaciones que los casos dorados no cubren

Pasar los 200 casos no basta: ninguno produce R03, y ninguno usa la tabla de festivos de 2023 y 2024.

| Situación | Prueba que la cubre (`SimuladorRetiroTest`) |
| --- | --- |
| Neto en cero o negativo da R03, también en educación | `SaldoNeto` |
| Festivos de 2023 y 2024 | `DiaHabil` |
| Orden de validación cuando fallan dos reglas | `OrdenDeValidacion` |
| Educación con menos de un año de afiliación | `TopePorMatricula` |
| Matrícula en cero, o neto tan pequeño que el máximo trunca a cero: A01 por $0, como el legado | `TopePorMatricula`, `Maximo` |
| Monto igual al máximo y un peso más | `Aprobacion` |
| Motivo en minúsculas | `Motivo` |
| Cambio de año, y año sin calendario cargado (falla, no asume que no hay festivos) | `FechaValoracion`, `CalendarioSinDatos` |

## Pendiente de negocio

En estos dos puntos el documento también contradice al legado, pero corregirlos exige interpretar la regla. **Hoy se comportan como el legado.**

| Pregunta | Supuesto actual | Si cambia |
| --- | --- | --- |
| ¿"Mínimo un año" es la fecha exacta del aniversario o basta el mismo mes? (D-04) | Mismo mes | 5 casos por $101.840.500 pasan a R02: C014, C018, C078, C132 y C134 |
| ¿El máximo se trunca o se redondea al peso? (D-03) | Se trunca | 21 casos suben $1 |

Cada respuesta se aplica con una variable de entorno y un reinicio, sin tocar código:

```bash
RETIROS_REGLAS_ANTIGUEDAD=FECHA_EXACTA
RETIROS_REGLAS_REDONDEO=PESO_CERCANO
```

**Recomendación:** resolver primero la antigüedad. Es la única de las dos con impacto en dinero que hoy podría estar aprobándose contra el documento.
