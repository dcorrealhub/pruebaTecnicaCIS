# Paridad RETCES01 → microservicio

**Resultado:** el servicio reproduce código y monto en los 200 casos del golden, y la fecha de valoración en 195. Las 5 fechas restantes difieren a propósito: el servicio salta los festivos de 2025 en adelante y el legado no.

| Ejecución | Código | Monto | Fecha | Casos idénticos |
| --- | --- | --- | --- | --- |
| Reglas migradas, **sin** festivos (como el legado hoy) | 200/200 | 200/200 | 200/200 | 200/200 |
| Servicio completo, con el calendario 2025–2027 | 200/200 | 200/200 | 195/200 | 195/200 |

La primera fila es la prueba de la causa: con las mismas reglas y sin festivos no queda ninguna diferencia. Los festivos explican las 5.

## Las 5 diferencias

| Caso | Radicación | Legado | Servicio | Festivo que el legado no salta |
| --- | --- | --- | --- | --- |
| C024 | 2026-04-30 | 2026-05-01 | 2026-05-04 | 1 de mayo, Día del Trabajo (viernes; sigue el fin de semana) |
| C030 | 2026-06-26 | 2026-06-29 | 2026-06-30 | 29 de junio, San Pedro y San Pablo |
| C080 | 2026-10-30 | 2026-11-02 | 2026-11-03 | 2 de noviembre, Todos los Santos |
| C109 | 2025-06-27 | 2025-06-30 | 2025-07-01 | 30 de junio, Sagrado Corazón / San Pedro y San Pablo |
| C115 | 2026-06-26 | 2026-06-29 | 2026-06-30 | 29 de junio, San Pedro y San Pablo |

**Causa.** `srFecVal` busca el siguiente día hábil «ni sábado, ni domingo, ni festivo», pero su tabla `FES` termina el 2024-12-25. Desde 2025 el legado valora en días festivos.

**Clasificación.** Defecto de datos del legado, no error de la migración. En los 5 casos cambia solo la fecha.

**Decisión (P1 de `spec/spec.md`).** Se corrige. Está pendiente de confirmar con el dueño de negocio. Si prefiere mantener el comportamiento actual, basta un calendario sin festivos y la paridad es 200/200.

## Defectos heredados que sí se replicaron

El golden los confirma, así que el servicio se comporta igual que el legado:

- **Embargos mayores que el saldo:** se aprueban, porque el neto usa valor absoluto (C034, C061, C170, C188). El documento funcional pide rechazar; es la pregunta P2 al negocio.
- **90 % truncado, no redondeado:** el documento dice «redondea»; redondear cambiaría 21 casos.
- **Antigüedad por año y mes, sin mirar el día** (C014, C018, C078, C132, C134).

## Lo que el golden no cubre

Estas ramas no tienen un caso del legado con qué comparar. Se probaron contra la lectura del RPG:

| Rama | Prueba |
| --- | --- |
| R03, saldo neto igual a cero | `SimuladorRetiroTest`, `SimulacionApiTest` |
| Precedencia R04 > R01 > R03 > R02 | `SimuladorRetiroTest` |
| Educación con matrícula 0 → A01 por 0 pesos | `SimuladorRetiroTest` |
| R99, solicitud inexistente → HTTP 404 | `SimulacionApiTest` |
| Festivos de 2027 | `SimuladorRetiroTest` |
| Año fuera del calendario → HTTP 422, sin calcular | `SimuladorRetiroTest`, `SimulacionApiTest` |

La última es un comportamiento nuevo: evita que el calendario vuelva a vencer sin que nadie lo note, como ocurrió con `FES`.

## Cómo reproducirlo

```bash
cd service && mvn -B verify
cd .. && python3 .claude/skills/paridad-rpg-java/paridad.py \
  --golden golden/casos.csv --actual service/target/paridad-actual.csv
```

- `ParidadGoldenTest` compara las reglas de dominio, con y sin festivos.
- `ParidadApiTest` envía los 200 casos por `POST`, los consulta por `GET` y escribe `paridad-actual.csv`.
- Ambas fallan si aparece una diferencia nueva, si cambia una fecha conocida o si una de las 5 desaparece.
- `paridad.py` termina con código 1 e informa 195/200 en `reports/paridad-auto.md`. Es lo esperado: no conoce las excepciones y no las oculta.

El CI ejecuta los 200 casos sobre H2 en modo PostgreSQL. La suite completa (69 pruebas, incluida `ParidadApiTest`) se ejecutó además a mano sobre PostgreSQL 16.16, con el mismo resultado.
