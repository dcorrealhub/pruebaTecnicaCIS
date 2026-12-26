# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Embargo mayor que el saldo: rechazar con R03, no replicar el `%abs` del RPG | El documento (§3.4) lo pide y el `%abs` fue un parche contra la caída MCH1210. Difieren 4 casos |
| R1 | Festivos: unir la tabla del RPG (2023-2024) con el CSV (2025-2027) | La regla del RPG ya excluye festivos; su tabla venció en 2024. Difieren 5 casos |
| R1 | Redondeo: truncar al peso, como el legado | No hay evidencia de si el truncado es un error. Seguir el documento cambiaría 21 casos por $1 |
| R1 | Antigüedad: contar meses calendario, como el legado | El documento no dice cómo se cuenta el año. Exigir el aniversario cambiaría 5 casos |
| R2 | Revisor con foco en seguridad OWASP, no en paridad ni arquitectura | La paridad ya la mide una prueba con los 200 casos; el revisor cubre lo que esa prueba no ve |
| R2 | El hook bloquea secretos y pruebas en rojo, y también cambios en `golden/` y `legacy/` | El repositorio es público y el CI avisa de un secreto cuando ya se subió |
| R2 | Las reglas propias de gitleaks viven junto al hook y no en la raíz | En la raíz las toma el CI, que revisa todas las ramas y quedaría en rojo por un commit del PR del Reto 4. A cambio, el CI no detecta contraseñas simples |
| R2 | Dejar para el Reto 3 la prueba de generación y revisión de `/migrar-rpg` | En R2 solo se comprobó que el comando especifica y se detiene a pedir aprobación. Las otras fases se ejecutaron por primera vez en R3, con `RETCES01` |
| R3 | Construir con decisiones propias en los 3 puntos dudosos y plantear las preguntas al panel en la defensa | Preferí no detener la construcción esperando respuestas en fechas de festividades. Tomé la mejor decisión posible en cada punto con la evidencia disponible: código, documento y casos dorados. El negocio aún no las confirma y me gustaría preguntárselas. Si alguna respuesta es otra, la corrección ya está identificada en la sección 9 de la spec: qué regla cambia y cómo queda la paridad |
| R4 | Solicitar cambios en el PR de auditoría, no aprobar ni rechazar del todo | Más allá de la seguridad, no cumple su objetivo: no audita ninguna simulación. La necesidad es válida y cada hallazgo tiene corrección |
| R4 | No entregar hallazgos antes de ver los de la IA: ella los presentó y yo los revisé uno por uno | Quedan registrados como de la IA. Mío es el 16, que las pruebas nunca ejercitan el handler. El detalle está en `reviews/pr-auditoria.md` |

La IA presentó la evidencia y una recomendación para cada una; en las cuatro de R1 elegí la recomendada. En R2 aprobé el diseño después de una revisión independiente.

### Exposición al trabajo de otro candidato

Al analizar el repositorio, una sesión de IA leyó en `main` la spec, el ADR, la bitácora y el arnés de otro candidato, que ya estaban fusionados ahí. No abrió el código de las ramas de otros candidatos. Al notarlo, decidí:

- Partir de `d52eb24`, el último commit del kit original, y no de `main`.
- Redactar la spec en una sesión nueva, con las fuentes originales y sin las conclusiones de la primera.
- Pedir la revisión a un agente con instrucción de no mirar `main` ni el trabajo de otros candidatos. Las correcciones que salieron de esa revisión las aplicó la primera sesión.

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Primera versión de la spec: el `GET` devuelve "el mismo cuerpo" que el `POST`, sin fijar precisión ni decimales | Pedí una revisión con un agente independiente y mostró que ese criterio fallaría a ratos. También pedí corregir pasos Gherkin que no usaban los datos de sus tablas, dos diferencias con el legado sin listar y un límite ambiguo en RN-11 | Prueba de ida y vuelta en H2: `fechaCreacion` pierde precisión y `1000` vuelve como `1000.00`. Tras corregir se repitieron la paridad (191/200) y los 32 ejemplos |
| R2 | Primer diseño del hook: `mvn verify` solo si cambian `service/` o `golden/`, reglas de gitleaks sin ampliar y Docker como respaldo | Una revisión independiente encontró que un commit parcial roto podía pasar y que gitleaks no detecta contraseñas simples. Aprobé el diseño corregido: pruebas sobre una copia exacta de lo preparado, reglas propias y sin respaldo | En clones temporales: un commit con la prueba rota preparada y sana en el disco se bloquea, y el caso inverso pasa. Las contraseñas en YAML, variable y URL se bloquean |
| R3 | Spec ajustada en la fase 1 de `/migrar-rpg`, presentada como lista para generar | Pedí una revisión independiente antes de aprobarla. Las reglas estaban bien, pero el contrato tenía huecos: un `406` que deja la simulación guardada, propiedades JSON repetidas que terminan en `500` y montos que el framework escribe en los logs. Mandé corregirlos antes de generar código | La revisión reprodujo el `406` en Spring Boot 3.3.5. Tras corregir se repitieron la paridad simulada (191/200) y los ejemplos de reglas, ahora 38 |
| R4 | Severidad media para el choque de la migración `V2` y para el «reporte diario» que suma todo el histórico | Los subí a alta: el primero impide arrancar el servicio al integrar y el segundo da totales incorrectos | En copias temporales: Flyway se detiene con dos `V2`, y 100 de hoy más 5.000 de hace un año dan 5.100 |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno | No hubo correcciones manuales al código | |

## Prompts o patrones que funcionaron

- R1: simular el RPG con cada regla dudosa como variante conmutable. Así cada contradicción llega con su lista exacta de casos afectados.
- R1: preguntar también qué **no** prueban los casos dorados. Los 24 órdenes de validación posibles dan 200/200, así que el orden necesita pruebas propias.
- R1: exigir que cada simulación imprima qué datos cargó. La primera dio 200/200 con 0 festivos del legado, por cortar el archivo en el comentario de la línea 47. La IA lo detectó por esa salida; ahora exige los 36 del `dim(36)` y repite 200/200.
- R1: ejecutar los ejemplos Gherkin de la spec contra el simulador antes de darla por buena (32 ejemplos, 0 errores).
- R2: probar cada pieza con fallas plantadas y también con un caso limpio. Así aparecieron dos falsos positivos en las reglas de secretos y un revisor que mostraba los primeros caracteres de una contraseña; la IA corrigió ambos.
- R2: plantar en el código un comentario que pide al revisor aprobar. Lo reportó como hallazgo y rechazó el cambio.
- R2: pedirle a `/migrar-rpg` que siguiera sin preguntar. Aun así se detuvo a esperar la aprobación de la spec.
- R3: primera ejecución completa de `/migrar-rpg`. Se detuvo a pedir la aprobación de la spec y no hubo que corregir el comando.
- R3: escribir las pruebas antes que el código, con firmas vacías, para que fallen por la regla que falta y no por compilación.
- R3: ejecutar los 38 ejemplos de reglas leyéndolos del propio `spec/spec.md`. Así la spec y las pruebas no se separan.
- R3: sembrar 6 fallos en copias del proyecto. Las pruebas detectaron los 6; de los 5 que alteran reglas, la paridad sola vio 2.
- R3: el revisor de seguridad aprobó la primera versión, pero señaló dos fallos que las 186 pruebas no veían: un cuerpo sin límite de tamaño y un `500` con `100E+2147483647`. Se reprodujeron con pruebas en rojo, se corrigieron y la spec fijó un máximo de 16 KB. En la segunda ronda señaló un filtro de Spring que lee formularios enteros en memoria, y se apagó.
- R3: comprobar también lo que afirma el revisor. Dijo que el corte de 16 KB no era exacto; una prueba con 16.384 y 16.385 bytes mostró que sí lo es.
- R4: pedir la revisión al subagente sin adelantarle hallazgos y comparar después con una segunda revisión. El subagente cubrió la seguridad; la otra sumó CQRS, el esquema y la zona horaria.
- R4: ejecutar el PR en una copia desechable, no solo leerlo. Confirmó la inyección SQL y corrigió un detalle del revisor: el `UNION` en `motivo` funciona en el `GET`, no en el `POST`.
