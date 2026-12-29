# Reporte de paridad: RETCES01

**Resultado: 200 de 200 casos dorados en paridad.** Coinciden código de resultado, monto aprobado y fecha de valoración. No hay diferencias que explicar.

## Resultado por código

| Código | Casos | En paridad |
| --- | --- | --- |
| A00 | 78 | 78 |
| A01 | 109 | 109 |
| R01 | 6 | 6 |
| R02 | 4 | 4 |
| R04 | 3 | 3 |
| **Total** | **200** | **200** |

R03 y R99 no aparecen en los casos dorados. R03 se cubre con pruebas unitarias, y R99 con las pruebas de la API.

## Cómo reproducirlo

```bash
cd service && mvn -B verify && cd ..
java .claude/skills/paridad-rpg/scripts/CompararParidad.java golden/casos.csv service/target/paridad/obtenido.csv caso_id
```

`ParidadTest` ejecuta el dominio real, sin simulaciones, y falla si no coinciden los 200 casos. El comparador verifica el resultado otra vez con código independiente.

`ParidadApiTest` repite los 200 casos por la API: simula, guarda, consulta y compara tanto la respuesta como lo leído de la base de datos.

## Qué no demuestra la paridad

**Coincidir con el legado no significa cumplir las reglas de negocio.** El servicio reproduce estas diferencias a propósito, por decisión registrada en `AI_LOG.md`:

| Mejora | Comportamiento heredado | Casos dorados que cambiarían |
| --- | --- | --- |
| M1 | Aprueba cuando los embargos superan el saldo | 4 |
| M2 | No conoce los festivos desde 2025 | 5 |
| M3 | Trunca en lugar de redondear | 21 |
| M4 | Cuenta meses calendario, no el aniversario | 5 |
| M5 | Calcula con importes negativos | 0 |
| M6 | Aprueba por 0 pesos | 0 |

Detalle en `spec/spec.md`, sección 6, y en el catálogo de la skill `paridad-rpg`. En Java están marcadas con `MEJORA Mx` y fijadas con pruebas `mejora-Mx`.

## Comportamientos que los casos dorados no cubren

Se comprobaron con pruebas unitarias contra la lectura del RPG, no contra una ejecución del programa original:

- Saldo igual a embargos (R03).
- Monto igual al tope y un peso por encima.
- Vivienda con 11 meses calendario.
- Educación con menos de un año, con matrícula 0 o negativa.
- Varias causas de rechazo a la vez.
- Radicaciones que cruzan festivos de 2024 y fechas anteriores al 2000-01-02.

## Confianza en las pruebas

Se introdujeron 8 errores a propósito, uno por vez, en copias del proyecto. La suite los detectó todos.

| Error introducido | ¿Falla la paridad? | ¿Fallan otras pruebas? |
| --- | --- | --- |
| Quitar el valor absoluto (M1) | Sí | Sí |
| Redondear en lugar de truncar (M3) | Sí | Sí |
| Exigir 13 meses | Sí | Sí |
| Mover el corte al día 26 | Sí | Sí |
| Exigir 11 meses | **No** | Sí |
| Marcar A01 cuando se pide exactamente el tope | **No** | Sí |
| Cambiar el signo del residuo en el día de la semana | **No** | Sí |
| Usar Spring en el dominio | **No** | Sí |

## Límites

- El programa RPG no se ejecutó: no hay un AS/400 disponible. La línea base son los casos dorados.
- Las pruebas automáticas usan H2 en modo PostgreSQL. La verificación contra PostgreSQL 16 se hizo manualmente, con el servicio en ejecución.
