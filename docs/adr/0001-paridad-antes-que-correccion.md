# ADR 0001: paridad con el legado antes que corrección

- Estado: **reemplazado en parte** por el ADR 0002, que cambia D-1, D-2 y la exigencia de 200/200. Lo demás sigue vigente
- Fecha: 2026-12-22
- Decide: Felipe Cano Rincon. La IA analiza y recomienda.

## Contexto

El documento funcional contradice al programa `RETCES01` en cuatro cálculos (`spec/spec.md`, sección 7). En los cuatro, los casos dorados coinciden con el programa.

El reto pide paridad demostrada **o** una explicación de cada diferencia, así que corregir también es válido si se documenta. Hay que decidir qué se replica y qué se corrige.

Las cifras de este ADR salen de simular cada alternativa contra los 200 casos con un script temporal. Las del servicio Java están en `reports/paridad.md`.

## Decisión general

| Alternativa | Paridad | A favor | En contra |
| --- | --- | --- | --- |
| **A. Replicar el legado** (recomendada) | 200/200 | Toda diferencia señala un error de la migración | Conserva defectos probables |
| B. Seguir el documento | 167/200 | Coincide con la intención escrita | Cambia 33 resultados sin confirmar que el documento siga vigente |
| C. Corregir solo embargo, antigüedad y festivos | 186/200 | Quita los defectos más visibles | Mezcla migración y cambio funcional; hay 14 diferencias que explicar |

**Recomendación: A.** Primero se demuestra que la migración es fiel; después se corrige, con cada cambio a la vista. Un interruptor entre legado y corregido se descartó: obliga a mantener y probar dos comportamientos que nadie ha pedido.

## Decisiones por punto

### D-1. Embargo mayor que el saldo

El programa usa el valor absoluto de la resta, y así aprueba dinero sin saldo neto.

- **A. Replicar (recomendada):** 200/200. Los 4 casos afectados suman 15.220.000 aprobados.
- **B. Rechazar con R03:** 196/200. Es lo que dice el documento (sección 3, punto 4).

Es casi con seguridad un defecto, por tres razones:

1. **Crece al revés.** Con un saldo de 10.000.000, un embargo de 10.000.000 rechaza, uno de 20.000.000 permite retirar 9.000.000 y uno de 30.000.000 permite 18.000.000, más que el propio saldo.
2. **No nació como regla.** El comentario del programa dice que se agregó en 2016 para evitar una caída (MCH1210).
3. **La causa anotada no convence.** MCH1210 indica que un resultado no cabe en su campo, y el campo actual admite negativos. El valor absoluto pudo ocultar otro problema; no hay cómo comprobarlo con este repositorio.

Se replica igualmente porque es lo que el programa hace hoy y corregirlo le corresponde a negocio. Queda aislado en un solo punto del dominio. El servicio **no debería usarse en producción** sin resolverlo, y es la primera pregunta al panel. Si responde R03, se adopta B y se explican los 4 casos.

### D-2. Calendario de festivos

El programa solo tiene festivos de 2023 y 2024, así que en 2025 y 2026 valora en días festivos.

- **A. Usar la tabla del programa (recomendada):** 200/200.
- **B. Usar el calendario 2025-2027 del repositorio:** 195/200. Cambia la fecha de 5 casos, no el monto.

En ambas, el dominio consulta los festivos por un puerto. Cambiar de A a B sustituye el calendario sin tocar las reglas.

### D-3. Antigüedad mínima en vivienda

El programa compara año y mes, sin mirar el día.

- **A. Replicar los 12 meses calendario (recomendada):** 200/200.
- **B. Exigir el año cumplido día a día:** 195/200. Rechaza 5 casos que hoy se aprueban entre 1 y 23 días antes del año.

"Mínimo un año" admite las dos lecturas, por lo que no es seguro que sea un defecto.

### D-4. Decimales del monto máximo

- **A. Truncar a pesos (recomendada):** 200/200.
- **B. Redondear al peso más cercano:** 179/200. La diferencia es de 1 peso en cada uno de los 21 casos.

## Consecuencias

- La prueba de paridad exige los 200 casos, sin excepciones. *Reemplazada por el ADR 0002: 191 iguales y 9 diferencias explicadas.*
- Cada comportamiento de D-1 a D-3 tendrá una prueba que lo nombre, para que nadie lo corrija sin darse cuenta.
- D-1, D-2 y D-3 se llevan al panel como preguntas P-1, P-2 y P-3.
- Cambiar una decisión exige actualizar la especificación, la regla y su prueba, y explicar la diferencia en `reports/paridad.md`.

## Registro de aceptación

| Decisión | Recomendación | Elegida |
| --- | --- | --- |
| General | A | A, 2026-12-22 |
| D-1 Embargo | A | A, 2026-12-22. Reemplazada por B en el ADR 0002 |
| D-2 Festivos | A | A, 2026-12-22. Reemplazada por B en el ADR 0002 |
| D-3 Antigüedad | A | A, 2026-12-22 |
| D-4 Decimales | A | A, 2026-12-22 |
