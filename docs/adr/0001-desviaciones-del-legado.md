# ADR-0001: corregir dos defectos del legado en vez de replicarlos

- **Estado:** aceptado por el candidato. Aún no lo confirma el negocio: la pregunta P3 de la spec se planteará al panel en la defensa
- **Alcance:** `RN-04` y `RN-11` de [spec.md](../../spec/spec.md)

## Contexto

La migración busca paridad con `RETCES01`, y los casos dorados registran lo que el legado produce hoy, incluidos sus defectos. Dos comportamientos contradicen la intención que declaran el documento o el propio código:

1. **Embargos.** `%abs(SOSALDO - SOEMBARG)` convierte un saldo neto negativo en positivo y aprueba el retiro. Se agregó en 2016 para evitar una caída del programa (MCH1210). El documento pide rechazar con R03. Afecta 4 casos.
2. **Festivos.** La tabla compilada en el programa termina en 2024. Desde 2025 el legado valora solicitudes en festivos, aunque su propia regla los excluye. Afecta 5 casos.

## Decisión

El servicio corrige ambos:

- Si el saldo neto es cero o negativo, rechaza con R03.
- El calendario es un dato externo al código, detrás de un puerto del dominio. Une la tabla del RPG (2023-2024) con el CSV de referencia (2025-2027). Si falta el año que necesita, el servicio falla con `422` en vez de calcular con datos vencidos.

El truncado a pesos y el conteo de meses también difieren del documento, pero no hay evidencia de que sean defectos. Se conservan como en el legado (preguntas P1 y P2 de la spec, que también se plantearán en la defensa).

## Alternativas descartadas

- **Replicar el legado (200/200).** Mantiene aprobaciones sin saldo y fechas de valoración en días no hábiles.
- **Seguir el documento en todo (167/200).** Cambia montos y antigüedad sin saber si la regla vigente es la del documento, que se revisó por última vez en 2016.
- **Un interruptor para elegir entre legado y corregido.** Duplica las reglas y las pruebas sin que nadie lo haya pedido.

## Consecuencias

- La paridad esperada es 191/200. Las 9 diferencias quedan listadas en la spec y la prueba de paridad exige exactamente esas.
- Alguien debe cargar los festivos de 2028 antes de diciembre de 2027.
- Si el panel pide paridad estricta, cambian solo `RN-04` y `RN-11`.
