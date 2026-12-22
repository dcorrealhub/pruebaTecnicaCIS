# ADR 0001: paridad con el legado antes que corrección

- Estado: aceptado, revisable con las respuestas del panel
- Fecha: 2026-12-22

## Contexto

El documento funcional contradice al programa `RETCES01` en cuatro cálculos: embargo mayor que el saldo, redondeo, antigüedad y festivos (`spec/spec.md`, sección 7). En los cuatro, los casos dorados coinciden con el programa. Al menos tres parecen defectos o datos desactualizados.

## Decisión

El servicio replica el comportamiento actual, defectos incluidos. Cada defecto probable queda documentado, cubierto por una prueba que lo nombra y elevado como pregunta de negocio.

El calendario de festivos se consulta por un puerto del dominio. La implementación inicial usa la tabla del programa, así que cambiarla no toca las reglas.

## Alternativas descartadas

- **Seguir el documento funcional:** cambia resultados que hoy recibe el afiliado sin que negocio lo haya decidido.
- **Corregir solo lo que parece un defecto:** mezcla migración y cambio funcional, y una diferencia ya no permite saber si es un error nuestro.
- **Un interruptor para elegir entre legado y corregido:** agrega un camino que nadie ha pedido.

## Consecuencias

- La paridad se mide con los 200 casos, sin excepciones.
- **Riesgo aceptado:** el servicio seguirá aprobando dinero con embargos mayores que el saldo hasta que negocio responda P-1. No debería salir a producción sin esa respuesta.
- Corregir después exige cambiar la especificación, la regla y su prueba, y declarar la diferencia en `reports/paridad.md`.
