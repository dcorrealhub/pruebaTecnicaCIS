# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Rama `feature/RETCES01-felipecano`. La IA propuso un nombre más largo; el candidato lo ajustó. | Identifica el programa y al autor, y no se confunde con la rama del PR del reto 4. |
| R1 | Un rechazo de negocio (R01-R04) responde 201; datos mal formados, 400; id inexistente, 404 con R99. Propuesta de la IA, aprobada por el candidato. | Un rechazo es un resultado válido de la simulación, no un error de la petición. |
| R1 | Del flujo de trabajo previo del candidato solo se toman buenas prácticas generales. | Decisión del candidato: el arnés debe ser propio de este repositorio. |
| R1 | Precedencia: casos dorados > código > documento. Hipótesis del candidato, confirmada con evidencia. | Las reglas del RPG simuladas dan 200/200; las del documento rompen casos (ADR 0001). |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| | | | |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Registro de peticiones

### P-01 · Plan de trabajo (arranque)

- **Petición:** Redacta un plan de trabajo a partir de las especificaciones de la prueba y tráelo para aprobación. Revisa el flujo de trabajo previo e indica qué no se ajusta a este repositorio.
- **Prompt mejorado:** leer el repositorio y el flujo previo en solo lectura, contrastar las hipótesis del legado con los 200 casos y proponer un plan por reto. *Añadido por la IA:* medir cuántos casos rompe cada regla del documento.
- **Resultado:** plan aprobado con ajustes en la rama y en el uso del flujo previo.
- **Evidencia:** script temporal, fuera del repositorio. Reglas del RPG: 200/200. Con la versión del documento: embargo 196, redondeo 179, antigüedad 195, festivos 195.

### P-02 · Reto 1, especificación

- **Petición:** Ajusta el plan con las decisiones sobre la rama, la API y el uso del flujo previo, propón hooks y límites para el repositorio según el README, e inicia el Reto 1.
- **Prompt mejorado:** producir `spec/spec.md` con cada regla atada a su línea de origen y un ADR de paridad, sin código de producción. *Añadido por la IA:* señalar qué ramas del código no prueban los casos dorados.
- **Resultado:** `spec/spec.md` y `docs/adr/0001-paridad-antes-que-correccion.md`, pendientes de revisión del candidato.
- **Evidencia:** esqueleto compilado con `mvn verify`, 1 prueba en verde.
- **No verificado:** los casos borde marcados "No" en la sección 6 salen de leer el código; no hay un AS400 donde ejecutarlos.

## Prompts o patrones que funcionaron

- Pedir a la IA que mida cada hipótesis contra los 200 casos, en lugar de aceptar su lectura del RPG.
