# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Embargo mayor que el saldo: rechazar con R03 en vez de replicar el `%ABS` del RPG. Cambia 4 casos. | El parche de 2016 evitaba una caída, no era una regla de negocio, y aprueba dinero que el afiliado no tiene. La IA planteó las opciones y yo elegí. |
| R1 | Usar el calendario de festivos de `docs/` y no la tabla del RPG. Cambia 5 casos. | Código y documento coinciden en la regla; la tabla venció en 2024. La IA planteó las opciones y yo elegí. |
| R1 | Truncar el máximo, como el RPG, y no redondear al peso más cercano. | Es lo que se paga hoy. Redondear cambiaría 21 casos por 1 peso. Yo elegí; queda como pregunta al negocio. |
| R1 | Antigüedad por meses calendario, como el RPG, y no por año cumplido. | "Un año" es ambiguo en el documento. Exigirlo exacto rechazaría 5 casos hoy aprobados. Yo elegí; queda como pregunta al negocio. |
| R1 | Aceptar una paridad esperada de 191/200, con 9 diferencias explicadas. | Los casos dorados son la salida del legado e incluyen sus defectos. Es consecuencia de las dos primeras decisiones. |
| R1 | Contrato propuesto por la IA: R01 a R04 responden 201, R99 es un 404, un año sin festivos da 422 y los saldos negativos dan 400. | El legado no define una API. Un rechazo es un resultado válido, y un calendario faltante no debe pasar en silencio. |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| | | | |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

- R1: antes de escribir la especificación, pedir un modelo ejecutable del RPG y correrlo contra los 200 casos. Permitió medir cuántos casos cambia cada contradicción y decidir con datos.
- R1: la IA presenta cada contradicción con opciones e impacto, y la decisión la tomo yo.
- R1: verificar con un script que las tablas de la especificación coinciden con `golden/casos.csv`.
