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
| R1 | Swagger diferido y, al cierre, descartado | El enunciado no lo pide, no aporta a la paridad y agregaría una dependencia con el CI ya en verde |
| R2 | El hook bloquea secretos, términos ajenos al reto y pruebas rotas en `service/`; si se agota su tiempo, también bloquea | Un hook que falla o se demora deja pasar el commit, salvo que se configure lo contrario |
| R2 | Los términos vetados van en un archivo local sin versionar | Escribirlos en el script los publicaría |
| R2 | El subagente revisor no tiene Bash, solo lectura y búsqueda | Con Bash podría modificar lo que revisa |
| R2 | `/migrar-regla` exige ver fallar la prueba primero, no cierra si el revisor rechaza y no hace commit solo | La decisión final queda en una persona |
| R3 | Cada política es un tipo del dominio con su comportamiento, no un `if` en el cálculo | Cambiar o agregar una variante toca un solo archivo |
| R3 | Cada divergencia comprueba también que revertir solo su política devuelve la salida del legado | Demuestra la causa, no solo la diferencia |
| R3 | La explicación se guarda en una tabla propia, en la misma transacción que la simulación | La consulta devuelve la original y funciona igual en H2 y en PostgreSQL |
| R3 | El log de un error inesperado lleva el tipo y el punto del fallo, no el mensaje | El mensaje de la base de datos puede traer SQL o importes |
| R3 | gitleaks revisa en el CI solo el historial completo de la rama que se construye (`--log-opts="--full-history HEAD"`) | El CI descarga todas las ramas del repositorio compartido y fallaba por 124 alertas en dos commits de la rama de otro candidato; en la nuestra hay 0. Con secretos falsos en un clon se comprobó que sigue detectando uno ya borrado en un commit posterior y uno que llega por un merge |
| R4 | Pedir cambios en el PR #1: 11 hallazgos bloquean | Hay inyección SQL, una credencial publicada y datos personales expuestos; todo se puede corregir, así que no se rechaza |
| R4 | Dar el diff al agente revisor sin adelantarle hallazgos, y hacer aparte una segunda revisión | Permite saber qué detecta de verdad y qué se le escapa |
| R4 | Ejecutar los hallazgos graves en un entorno desechable antes de escribirlos | Un comentario con evidencia se discute menos |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Una sola versión de las reglas, sin configuración; el primer ADR descartaba un interruptor | Una respuesta del panel obligaría a cambiar código. Pedí una política por cada regla en contradicción | Revisión del borrador antes del commit |
| R1 | Una prueba de paridad que solo declaraba la lista de casos distintos | Pedí 9 pruebas explícitas que validen el resultado corregido y su motivo | Sección 8 de la spec, con el valor esperado de cada caso |
| R4 | El agente revisor señaló un Javadoc que dice "Listado" y la falta de un manejador global de errores | Lo primero es un detalle menor; lo segundo ya existe en nuestra rama | Lectura del diff y de `ManejadorErrores` |
| R4 | El agente afirmó que `' OR '1'='1` devuelve toda la tabla | Impreciso: en el `POST` da error 500 y la fuga está en el `GET` | Ejecución contra PostgreSQL 16 desechable |

## Errores de la IA detectados por la propia IA

| Reto | Error | Cómo se detectó | Qué enseñó |
| --- | --- | --- | --- |
| R1 | La réplica en Python del legado leyó 1 festivo en vez de 36, y aun así dio 200/200 | Imprimía el conteo de festivos y no cuadraba con el RPG. Se corrigió y se repitió | Los casos dorados no ejercitan la tabla de festivos del RPG: hacen falta pruebas propias (spec, sección 10) |
| R2 | La prueba de `/migrar-regla` falló porque Git Bash convirtió la barra inicial en una ruta de Windows | La respuesta hablaba de una carpeta inexistente. Se repitió sin esa conversión | El error estaba en la prueba, no en el comando |
| R2 | El primer exportador de transcripciones dejó pasar contexto ajeno al reto y nombres de terceros | Lectura del resultado antes de incluirlo en un commit | Buscar palabras conocidas no basta: hay que leer lo que se va a publicar |
| R3 | El servicio respondía 500 ante un importe como `1E+2147483647`: `@Digits` se desborda | Lo señaló el subagente revisor como sospecha sin ejecutar; una prueba lo confirmó en cuatro campos | Aprobar no es el final: las observaciones que no bloquean también se comprueban |
| R3 | El lector de festivos de las pruebas tomó un comentario del RPG como inicio de la tabla, el mismo error de R1 | Fallaron las pruebas del dominio. Se corrigió y se agregó un conteo de control (36 y 53) | Un error ya registrado se repite si no queda una prueba que lo impida |
| R3 | La primera prueba de transacción pasaba sin demostrar el rollback, porque fallaba antes de escribir nada | Relectura de la prueba en verde | Una prueba en verde no basta: debe fallar por el motivo que dice cubrir |
| R3 | En el ensayo de `/migrar-regla`, el agente avisó que el hook bloquearía el commit por la ruta de Maven | El hook ya había pasado en todos los commits de R3; faltaban comillas en el comando del agente | Contrastar las advertencias del agente con evidencia antes de actuar |
| R4 | El agente revisor no vio que la migración `V2` del PR choca con la nuestra, aunque tenía las dos a la vista | La segunda revisión unió las dos ramas y el servicio no arrancó | Sus criterios no incluyen migraciones. Conviene agregar uno: "la versión de Flyway ya existe en otra rama" |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno en los cuatro retos | | |

## Prompts o patrones que funcionaron

- Replicar el legado en un script desechable y activar cada corrección por separado. Así, cada contradicción quedó con sus casos y su impacto en pesos, en lugar de ser una opinión.
- Pedir opciones con recomendación y decidir yo antes de cada commit.
- Probar el arnés como código. El hook se ejecutó contra 24 situaciones en clones temporales y en dos sesiones reales de Claude Code. Al revisor se le dio una clase con errores a propósito (Spring en el dominio, `double`, redondeo distinto y sin prueba) y la rechazó por esos motivos.
- Ensayar el cambio en vivo de la defensa en un clon desechable. `/migrar-regla` pasó la antigüedad a fecha exacta de punta a punta en unos 8 minutos: 186 en paridad, 14 divergencias y revisor en `APROBADO`. Cambiar solo la variable de entorno toma lo que tarda un reinicio.
- Validar también fuera de las pruebas: los 200 casos se enviaron por HTTP al servicio con PostgreSQL real, en modo aprobado y en modo legado.

## Transparencia

- En el chat del grupo, un compañero publicó preguntas sobre festivos, embargos y antigüedad. Los hallazgos de la spec se obtuvieron comparando código, documento y casos dorados, y se pueden reproducir desde ahí.
- Al cierre de R1 no se ha enviado ninguna pregunta al panel ni se ha incorporado ninguna respuesta suya.
- En la sesión de arranque, al listar las ramas descargadas con el clone, se consultó el historial de una rama ajena (`candidato/alejandro-gomez`) solo para comprobar si era la nuestra: títulos de los últimos 8 commits, autoría, número de commits y fecha del primero. No se abrió su código ni sus diferencias. Al ver que era de otra cuenta, se quitaron de la copia local las referencias a ramas de otros candidatos y se limitó `git fetch` a `main` y a la rama del PR del reto 4. Nada de esa rama se ha usado ni se usará.
- La sesión principal de R3 no cargó el arnés, porque se abrió en la carpeta superior al repositorio. Se detectó con un commit en seco que el hook no interceptó. Los commits de R3, las dos revisiones del subagente y el ensayo de `/migrar-regla` se ejecutaron en sesiones de Claude Code abiertas en el repositorio, donde el hook sí se dispara.
- Al cierre de R3 no se ha incorporado ninguna respuesta del panel. D-03 y D-04 siguen como en el legado.
- En R4 se revisó solo el código del PR #1. No se leyeron las revisiones ni los comentarios de otros candidatos.
- La revisión del PR #1 la publicó Claude Code en el navegador, desde mi cuenta. Antes aprobé los 9 comentarios y el texto de cierre, y supervisé la publicación en vivo. La API de GitHub confirmó el estado `CHANGES_REQUESTED`, los 9 comentarios en sus líneas y ningún borrador pendiente. Los comentarios de otros candidatos se ocultaron antes de empezar.
