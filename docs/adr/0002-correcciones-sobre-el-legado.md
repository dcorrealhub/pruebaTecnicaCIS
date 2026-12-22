# ADR 0002: correcciones deliberadas sobre el legado

- Estado: **aceptado**
- Fecha: 22/12/2026
- Decide: Felipe Cano Rincon. La IA analiza y recomienda.
- Reemplaza las decisiones D-1 y D-2 del ADR 0001. D-3 y D-4 siguen vigentes.

## Contexto

El ADR 0001 replicaba el legado completo de forma provisional. Este ADR resuelve las tres preguntas de `spec/spec.md`, sección 9.

## Decisión

| Punto | Antes | Ahora | Casos dorados que cambian |
| --- | --- | --- | --- |
| D-1. Embargo mayor que el saldo | Valor absoluto, como el legado | Se rechaza con R03 | 4: C034, C061, C170, C188 |
| D-2. Festivos | Solo 2023 y 2024 | 2023 y 2024 del programa, más 2025 a 2027 del calendario de referencia | 5: C024, C030, C080, C109, C115 |
| D-3. Antigüedad | Año y mes, sin mirar el día | **Sin cambio**: igual que el legado | Ninguno |

**Por qué D-1.** El documento funcional pide rechazar cuando no queda saldo. El valor absoluto convierte una deuda en dinero disponible, y a mayor embargo aprueba más.

**Por qué D-2.** La tabla del programa quedó desactualizada. El repositorio entrega un calendario de referencia, y sin él el servicio valora en días no hábiles. Los festivos de 2023 y 2024 se conservan para no cambiar el resultado de solicitudes de esos años.

## Alternativas descartadas

- **Mantener 200/200:** exige aprobar dinero sin saldo y valorar en festivos a sabiendas.
- **Excluir los 9 casos de la prueba, o listarlos por identificador:** ocultaría un error nuevo que cayera en uno de ellos.
- **Modificar los casos dorados:** dejarían de mostrar lo que hace el legado.

## Consecuencias

- La paridad es de **191 de 200, con 9 diferencias explicadas** en `reports/paridad.md`.
- `ParidadTest` acepta una diferencia solo si cumple la condición de D-1 o D-2, y exige que sean exactamente 4 y 5. Cualquier otra la hace fallar.
- Si se comparan servicio y programa en paralelo, estas diferencias aparecerán y son esperadas.
- Aparte de estas correcciones, el servicio difiere del legado en S-2 y S-4 (`spec/spec.md`, sección 10). No afectan ningún caso dorado.
- El calendario debe ampliarse antes de 2028 (`docs/deuda.md`, DL-4).
