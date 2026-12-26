# Paridad de RETCES01

| | |
|---|---|
| Resultado | **200 de 200 casos coinciden** en código, monto y fecha, tanto en el cálculo como a través de la API |
| Fecha | 2026-12-26 |
| Código evaluado | Servicio completo (cálculo, casos de uso, persistencia y API), en el commit `80c2c2f` |
| Revisión | `revisor-paridad`: `RECHAZADO` sobre `ba3e752`; `SIN HALLAZGOS BLOQUEANTES` sobre `80c2c2f` |
| Fuentes | `legacy/RETCES01.rpgle`, `golden/casos.csv`, [spec](../spec/spec.md), [ADR 0001](../docs/adr/0001-fuente-de-verdad.md) |

Coincidir demuestra que Java hace lo mismo que el legado en estos 200 casos, no que las reglas sean correctas.

> **No apto para producción.** Se aprueba dinero cuando los embargos superan el saldo (C034, C061, C170 y C188) y cuando el saldo es negativo. Se reproduce por paridad; la pregunta P1 sigue abierta.

## Diferencias aprobadas

La prueba de paridad exige que los casos que difieren sean exactamente los de esta tabla. Hoy no hay ninguno.

| Caso | Regla | Esperado | Obtenido | ADR |
|---|---|---|---|---|

## Cómo se comprobó

```bash
mvn -B -f service/pom.xml clean verify
python3 .claude/skills/paridad-rpg/comparar.py \
  --esperado golden/casos.csv --obtenido service/target/paridad/resultados.csv --clave caso_id \
  --texto esperado_codigo=codigo esperado_fecha_valoracion=fecha_valoracion \
  --numero esperado_monto_aprobado=monto_aprobado
```

El segundo comando se repite con `service/target/paridad/resultados-api.csv`.

| Prueba | Qué recorre |
|---|---|
| `ParidadCasosDoradosTest` | Solo el cálculo, y escribe `resultados.csv` |
| `ParidadApiTest` | `POST`, cálculo, guardado en H2 y `GET`, y escribe `resultados-api.csv` |

- Pruebas: 253 en total; 228 pasan, 0 fallan y 25 se omiten. Las omitidas son las de PostgreSQL, que se ejecutan aparte.
- Pruebas en PostgreSQL 16.16, en un contenedor temporal: 104 ejecutadas, 0 fallos y 0 omitidas (84 de la API y 20 de persistencia). Los 200 casos dorados solo se ejecutaron con H2.
- Los 200 casos pasan la validación de entrada de la API.
- Script, con cada archivo: `Casos esperados: 200. Obtenidos: 200. Coinciden: 200.` Salida 0.
- Aviso del script: solo quedaron sin comparar las siete columnas de entrada. Ninguna es de resultado.

**¿Detecta errores?** Se probó con copias temporales, fuera del repositorio:

| Cambio | Resultado |
|---|---|
| Un peso más en C001, en el CSV obtenido | El script señala C001 y sale con 1 |
| Redondear en vez de truncar (RN-07) | La prueba de paridad falla en los 21 casos que la spec anuncia en CT-3 |

## Revisión independiente

La primera revisión rechazó el código por dos bordes del contrato REST. Ninguno afectaba el cálculo ni los 200 casos:

| Hallazgo | Antes | Después de `80c2c2f` |
|---|---|---|
| Id existente sin el cero inicial de un grupo (C-5) | `200` con la simulación | `404` con `R99` |
| `100E2147483647` en un campo numérico (10.2) | `500` | `400` |

La segunda revisión los dio por resueltos y dejó dos observaciones que no bloquean: las cifras de este reporte, ya actualizadas, y la falta de pruebas con un id que lleve caracteres especiales en la ruta (`;x=1` o `%2F`).

## Relación de reglas

`L` son líneas de `RETCES01.rpgle`.

| Regla | RPG | Clase | Prueba |
|---|---|---|---|
| RN-01 | L53-58 | `ConsultarSimulacionHandler`, `ConsultaSimulacionesJdbc`, `SimulacionesController` | `ConsultarSimulacionHandlerTest`, `PersistenciaH2Test`, `ApiH2Test` |
| RN-02 | L60-62 | `ResultadoSimulacion` | `SimuladorRetiroTest` |
| RN-03 | L65-68 | `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-04 | L71-74 | `Motivo`, `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-05 | L77, L116 | `SaldoNeto` | `SaldoNetoTest`, `SimuladorRetiroTest` |
| RN-06 | L118-121 | `SaldoNeto`, `SimuladorRetiro` | `SaldoNetoTest`, `SimuladorRetiroTest` |
| RN-07 | L31, L123 | `SaldoNeto` | `SaldoNetoTest`, `SimuladorRetiroTest` |
| RN-08 | L32, L81-82, L130-136 | `SolicitudRetiro`, `SimuladorRetiro` | `SolicitudRetiroTest`, `SimuladorRetiroTest` |
| RN-09 | L138 | `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-10 | L83-84, L145-148 | `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-11 | L88-91, L99 | `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-12 | L93-97 | `SimuladorRetiro` | `SimuladorRetiroTest` |
| RN-13 | L33, L165-167 | `CalculadoraFechaValoracion` | `CalculadoraFechaValoracionTest` |
| RN-14 | L167-174, L189-224 | `CalculadoraFechaValoracion`, `CalendarioFestivosRpg` | `CalculadoraFechaValoracionTest`, `CalendarioFestivosRpgTest` |
| RN-15 | L104, L182-185 | `SimularRetiroHandler`, `RepositorioSimulacionesJdbc` | `SimularRetiroHandlerTest`, `PersistenciaH2Test`, `ApiH2Test` |

`srCalamidad` (L155-157) no se migró: nadie la invoca.

**Sin resultado del RPG que reproducir.** El cálculo lanza una excepción en dos casos, que la API convierte en `400`:
- **C-3:** el neto no cabe en `wNeto`. Se comprueba en RN-05: solo `R04` y `R01` van antes.
- **C-8:** la fecha de valoración pasa del 9999-12-31. Los cuatro rechazos van antes.

## Lo que los casos dorados no cubren

Estos comportamientos solo se apoyan en la lectura del RPG, que no se ha ejecutado en IBM i.

**Con prueba por regla en Java:**
- `R03` y la precedencia de los rechazos.
- Aprobaciones por 0 o por monto negativo, y monto solicitado igual al tope.
- Saldo, embargos o matrícula negativos, C-3 y C-8.
- `ED` sin antigüedad y afiliación posterior a la radicación.
- Motivo vacío o en minúsculas.
- Los 36 festivos del RPG, que se comparan con su fuente, y los sábados anteriores al 2000-01-02.
- `R99`, el guardado, el envío repetido y el contrato REST.
