# Mejoras identificadas en RETCES01

El programa legado **no cumple por completo** las reglas de negocio de `docs/reglas-negocio.md`. Estas diferencias ya se analizaron contra el código y los 200 casos dorados: no hace falta identificarlas de nuevo.

**Estado de todas: propuesta, sin implementar.** El servicio Java reproduce el legado al 100 %. Implementar una exige una decisión de negocio registrada.

La definición y la prioridad están en `spec/spec.md`, sección 6. Este catálogo agrega cómo reconocerlas y qué hacer si se aprueban. Si cambia una, actualiza ambos archivos.

| # | Regla | Línea del RPG | Qué hace hoy | Qué pide el negocio | Casos dorados que cambiarían |
| --- | --- | --- | --- | --- | --- |
| M1 | RN-04 | 116 | Con embargos mayores que el saldo usa el valor absoluto y aprueba | Rechazar con R03 (§3.4) | C034, C061, C170, C188 |
| M2 | RN-10 | 48, 171, 188-224 | Solo conoce festivos de 2023 y 2024 | Siguiente día hábil real (§5) | C024, C030, C080, C109, C115 |
| M3 | RN-05 | 123 | Trunca a pesos enteros | Redondear al peso más cercano (§4) | 21 casos, listados en la sección 5 de la especificación |
| M4 | RN-06 | 130-133 | Cuenta cambios de mes, sin mirar el día | "Mínimo un año" (§3.1): negocio debe definir si exige el aniversario | C014, C018, C078, C132, C134 |
| M5 | RN-04, RN-07 | 116, 146 | Calcula con importes negativos | No lo define; se propone rechazarlos | Ninguno |
| M6 | RN-08 | 88-99 | Aprueba (A01) por 0 pesos | No lo define; se propone un rechazo | Ninguno |

## Cómo reconocerlas

| # | Señal en los datos | Ejemplo | Hoy | Con la mejora |
| --- | --- | --- | --- | --- |
| M1 | `valorEmbargos > saldoDisponible` | C034 | A00 por 2612000 | R03 |
| M2 | Radicación después del día 25 y valoración en un festivo fuera de la tabla | C024, radicada el 2026-04-30 | 2026-05-01 | 2026-05-04 |
| M3 | El 90 % del neto tiene 50 centavos o más, y ese máximo limita el monto | C001 | 98798321 | 98798322 |
| M4 | `VI` con 12 meses calendario, pero sin llegar al día del aniversario | C014, del 2025-10-18 al 2026-10-17 | A00 | R02, si se exige el aniversario |
| M5 | Saldo, embargos o matrícula menores que 0 | `VI`, saldo 1000000, embargos -100000, solicita 990000 | A00 por 990000 | Rechazo por definir |
| M6 | El tope calculado es 0 | `ED`, saldo 1000000, matrícula 0, solicita 500000 | A01 por 0 | Rechazo por definir |

C018 y C078 dependen a la vez de M3 y M4: si se aprueban ambas, prevalece el rechazo de M4.

## Si negocio aprueba una mejora

| # | Cambio en Java | Cuidado |
| --- | --- | --- |
| M1 | Quitar el valor absoluto y rechazar si el neto es menor o igual que 0 | También cambia parte de M5: un saldo negativo pasaría a R03 |
| M2 | Reemplazar los datos detrás del puerto de calendario, sin tocar la regla | Definir quién mantiene el calendario y qué ocurre con los años sin datos |
| M3 | Cambiar `RoundingMode.DOWN` por `HALF_UP` | El monto puede superar el 90 % exacto por menos de 1 peso |
| M4 | Comparar con la fecha de aniversario | Definir el caso del 29 de febrero |
| M5 | Validar los importes al entrar | Acordar si responde `400` o un código de negocio |
| M6 | Rechazar cuando el tope es 0 | Acordar el código de resultado |

1. Registra la decisión: quién la tomó, cuándo y su alcance.
2. Haz un cambio por mejora. No mezcles varias en un commit.
3. Actualiza la especificación, este catálogo y las pruebas marcadas con ese identificador.
4. No edites `golden/`. Declara en `reports/paridad.md` los casos que dejan de coincidir y comprueba que son **exactamente** los de la primera tabla.
