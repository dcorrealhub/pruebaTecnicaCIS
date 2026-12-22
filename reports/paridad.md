# Paridad de RETCES01

**Resultado: 191 de 200 casos iguales. Las 9 diferencias son intencionales y corrigen dos defectos del legado.**

| Total | Iguales | Explicados | Errores |
| --- | --- | --- | --- |
| 200 | 191 | 9 | 0 |

- **Fecha:** 2026-12-22
- **Alcance:** extremo a extremo. Cada caso entra por el `POST`, se guarda en la base de datos y se lee con el `GET`. La base es H2 en memoria, con las mismas migraciones.
- **Se compara:** código de resultado, monto aprobado y fecha de valoración, como texto exacto.

## Diferencias

### D1: embargos mayores que el saldo

El legado calcula el neto con `%abs(SOSALDO - SOEMBARG)`. Un neto negativo se vuelve positivo y aprueba dinero que el afiliado no tiene. El servicio rechaza con R03 (RN-03), monto 0 y sin fecha (RN-09).

| Caso | Saldo | Embargos | Legado | Servicio |
| --- | --- | --- | --- | --- |
| C034 | 129823063.35 | 214520042.24 | A00, 2612000, 2025-08-08 | R03, 0, sin fecha |
| C061 | 116672394.99 | 154145661.07 | A00, 6877000, 2026-06-19 | R03, 0, sin fecha |
| C170 | 143174167.33 | 190476329.23 | A00, 1420000, 2026-02-17 | R03, 0, sin fecha |
| C188 | 152605572.93 | 187877814.95 | A00, 4311000, 2026-09-01 | R03, 0, sin fecha |

**Pendiente del panel:** falta confirmar el rechazo con R03.

### D2: festivos vencidos

La tabla de festivos del legado solo cubre 2023 y 2024. Por eso valora en días festivos de 2025 y 2026. El servicio usa `docs/festivos-colombia-2025-2027.csv` (RN-08). El código y el monto no cambian.

| Caso | Radicación | Legado | Festivo ignorado | Servicio |
| --- | --- | --- | --- | --- |
| C024 | 2026-04-30 | 2026-05-01 | Día del Trabajo | 2026-05-04 |
| C030 | 2026-06-26 | 2026-06-29 | San Pedro y San Pablo | 2026-06-30 |
| C080 | 2026-10-30 | 2026-11-02 | Todos los Santos | 2026-11-03 |
| C109 | 2025-06-27 | 2025-06-30 | Sagrado Corazón / San Pedro y San Pablo | 2025-07-01 |
| C115 | 2026-06-26 | 2026-06-29 | San Pedro y San Pablo | 2026-06-30 |

La decisión está en el [ADR 0001](../docs/adr/0001-fuente-de-verdad-y-defectos-del-legado.md).

## Si el panel decide distinto

Cada cifra se midió aplicando el cambio, por separado, en una copia temporal del servicio.

| Decisión | Punto de cambio | Paridad |
| --- | --- | --- |
| D1: aprobar aunque los embargos superen el saldo | `SaldoNeto.de` | 195/200 |
| D3: redondear al peso más cercano | `SaldoNeto.REDONDEO` | 170/200 |
| D4: exigir el año exacto | `ReglaVivienda.mesesAntiguedad` | 186/200 |

Un cambio también exige actualizar la spec, las pruebas y las diferencias aceptadas.

## Lo que los casos dorados no cubren

- **R03:** ningún caso lo espera. Lo cubren pruebas propias (P01, P08, P11) y los 4 casos de D1.
- **R99:** ningún caso lo espera. Lo cubre `SimulacionesApiTest` con la consulta de un id inexistente.

## Cómo repetirlo

`ParidadLegadoTest` ejecuta los 200 casos, escribe la salida y falla si las diferencias no son exactamente estas 9. No necesita una base de datos levantada a mano.

```bash
cd service && mvn -B test -Dtest=ParidadLegadoTest && cd ..
java .claude/skills/verificar-paridad/Comparar.java \
  --esperado golden/casos.csv --obtenido service/target/paridad/obtenido.csv \
  --clave caso_id \
  --columnas esperado_codigo=codigo_resultado,esperado_monto_aprobado=monto_aprobado,esperado_fecha_valoracion=fecha_valoracion \
  --aceptadas reports/diferencias-aceptadas.csv
```
