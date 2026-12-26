# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Embargo mayor que el saldo: rechazar con R03, no replicar el `%abs` del RPG | El documento (§3.4) lo pide y el `%abs` fue un parche contra la caída MCH1210. Difieren 4 casos |
| R1 | Festivos: unir la tabla del RPG (2023-2024) con el CSV (2025-2027) | La regla del RPG ya excluye festivos; su tabla venció en 2024. Difieren 5 casos |
| R1 | Redondeo: truncar al peso, como el legado, y preguntar al panel | No hay evidencia de si el truncado es un error. Seguir el documento cambiaría 21 casos por $1 |
| R1 | Antigüedad: contar meses calendario, como el legado, y preguntar al panel | El documento no dice cómo se cuenta el año. Exigir el aniversario cambiaría 5 casos |

La IA presentó la evidencia y una recomendación para cada una; en las cuatro elegí la recomendada.

### Exposición al trabajo de otro candidato

Al analizar el repositorio, una sesión de IA leyó en `main` la spec, el ADR, la bitácora y el arnés de otro candidato, que ya estaban fusionados ahí. No abrió el código de las ramas de otros candidatos. Al notarlo, decidí:

- Partir de `d52eb24`, el último commit del kit original, y no de `main`.
- Redactar la spec en una sesión nueva, con las fuentes originales y sin las conclusiones de la primera.
- Pedir la revisión a un agente con instrucción de no mirar `main` ni el trabajo de otros candidatos. Las correcciones que salieron de esa revisión las aplicó la primera sesión.

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Primera versión de la spec: el `GET` devuelve "el mismo cuerpo" que el `POST`, sin fijar precisión ni decimales | Pedí una revisión con un agente independiente y mostró que ese criterio fallaría a ratos. También pedí corregir pasos Gherkin que no usaban los datos de sus tablas, dos diferencias con el legado sin listar y un límite ambiguo en RN-11 | Prueba de ida y vuelta en H2: `fechaCreacion` pierde precisión y `1000` vuelve como `1000.00`. Tras corregir se repitieron la paridad (191/200) y los 32 ejemplos |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

- R1: simular el RPG con cada regla dudosa como variante conmutable. Así cada contradicción llega con su lista exacta de casos afectados.
- R1: preguntar también qué **no** prueban los casos dorados. Los 24 órdenes de validación posibles dan 200/200, así que el orden necesita pruebas propias.
- R1: exigir que cada simulación imprima qué datos cargó. La primera dio 200/200 con 0 festivos del legado, por cortar el archivo en el comentario de la línea 47. La IA lo detectó por esa salida; ahora exige los 36 del `dim(36)` y repite 200/200.
- R1: ejecutar los ejemplos Gherkin de la spec contra el simulador antes de darla por buena (32 ejemplos, 0 errores).
