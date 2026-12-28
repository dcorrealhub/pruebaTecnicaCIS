# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Manda el legado, salvo defecto demostrable contra una regla explícita del documento (ADR-0001) | Ni la paridad ciega ni un documento de 2016 incompleto sirven como única fuente |
| R1 | Corregir embargos (D-01) y festivos (D-02): 9 divergencias intencionales | El legado aprueba dinero embargado y valora en festivos |
| R1 | Conservar redondeo (D-03) y antigüedad (D-04) hasta que responda negocio | Corregirlos exige interpretar la regla. Antigüedad es la de mayor impacto: $101.840.500 |
| R1 | Las cuatro reglas quedan tras políticas independientes y configurables | Permite aplicar en segundos la respuesta del panel o un cambio en vivo |
| R1 | `reglasAplicadas` en el cuerpo base de la respuesta | El reto no define un contrato cerrado y el campo es aditivo |
| R1 | Swagger diferido hasta cerrar los retos 3 y 4 | No aporta a la paridad |
| R2 | El hook bloquea secretos, términos ajenos al reto y pruebas rotas en `service/`; si se agota su tiempo, también bloquea | Un hook que falla o se demora deja pasar el commit, salvo que se configure lo contrario |
| R2 | Los términos vetados van en un archivo local sin versionar | Escribirlos en el script los publicaría |
| R2 | El subagente revisor no tiene Bash, solo lectura y búsqueda | Con Bash podría modificar lo que revisa |
| R2 | `/migrar-regla` exige ver fallar la prueba primero, no cierra si el revisor rechaza y no hace commit solo | La decisión final queda en una persona |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Una sola versión de las reglas, sin configuración; el primer ADR descartaba un interruptor | Una respuesta del panel obligaría a cambiar código. Pedí una política por cada regla en contradicción | Revisión del borrador antes del commit |
| R1 | Una prueba de paridad que solo declaraba la lista de casos distintos | Pedí 9 pruebas explícitas que validen el resultado corregido y su motivo | Sección 8 de la spec, con el valor esperado de cada caso |

## Errores de la IA detectados por la propia IA

| Reto | Error | Cómo se detectó | Qué enseñó |
| --- | --- | --- | --- |
| R1 | La réplica en Python del legado leyó 1 festivo en vez de 36, y aun así dio 200/200 | Imprimía el conteo de festivos y no cuadraba con el RPG. Se corrigió y se repitió | Los casos dorados no ejercitan la tabla de festivos del RPG: hacen falta pruebas propias (spec, sección 10) |
| R2 | La prueba de `/migrar-regla` falló porque Git Bash convirtió la barra inicial en una ruta de Windows | La respuesta hablaba de una carpeta inexistente. Se repitió sin esa conversión | El error estaba en la prueba, no en el comando |
| R2 | El primer exportador de transcripciones dejó pasar contexto ajeno al reto y nombres de terceros | Lectura del resultado antes de incluirlo en un commit | Buscar palabras conocidas no basta: hay que leer lo que se va a publicar |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno en R1 ni en R2 | | |

## Prompts o patrones que funcionaron

- Replicar el legado en un script desechable y activar cada corrección por separado. Así, cada contradicción quedó con sus casos y su impacto en pesos, en lugar de ser una opinión.
- Pedir opciones con recomendación y decidir yo antes de cada commit.
- Probar el arnés como código. El hook se ejecutó contra 24 situaciones en clones temporales y en dos sesiones reales de Claude Code. Al revisor se le dio una clase con errores a propósito (Spring en el dominio, `double`, redondeo distinto y sin prueba) y la rechazó por esos motivos.

## Transparencia

- En el chat del grupo, un compañero publicó preguntas sobre festivos, embargos y antigüedad. Los hallazgos de la spec se obtuvieron comparando código, documento y casos dorados, y se pueden reproducir desde ahí.
- Al cierre de R1 no se ha enviado ninguna pregunta al panel ni se ha incorporado ninguna respuesta suya.
- En la sesión de arranque, al listar las ramas descargadas con el clone, se consultó el historial de una rama ajena (`candidato/alejandro-gomez`) solo para comprobar si era la nuestra: títulos de los últimos 8 commits, autoría, número de commits y fecha del primero. No se abrió su código ni sus diferencias. Al ver que era de otra cuenta, se quitaron de la copia local las referencias a ramas de otros candidatos y se limitó `git fetch` a `main` y a la rama del PR del reto 4. Nada de esa rama se ha usado ni se usará.
