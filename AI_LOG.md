# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Paridad del 100 % con el legado, incluidos sus defectos conocidos | La migración no debe cambiar resultados sin una decisión de negocio. El legado y los casos dorados coinciden en 200 de 200 |
| R1 | Las diferencias con las reglas de negocio quedan como mejoras propuestas M1 a M6, sin implementar | Permite aprobar y medir cada corrección por separado. Detalle en `spec/spec.md`, sección 6 |
| R2 | Dos subagentes revisores con focos separados: paridad, y seguridad con arquitectura | Un solo revisor mezclaría criterios. El de seguridad también sirve para el reto 4 |
| R2 | El hook revisa todo lo pendiente, no solo lo preparado, y ejecuta Maven solo si cambió `service/` | Un mismo comando puede encadenar `git add` y `git commit`. Los commits de documentación no esperan a las pruebas |
| R2 | Comparador de paridad en Java, separado de la prueba del servicio | Verifica el resultado con código independiente y no agrega requisitos: Java 21 ya es obligatorio |
| R2 | Catálogo de mejoras de RETCES01 dentro de la skill, con marcas `MEJORA Mx` y pruebas `mejora-Mx` en Java (pedido del candidato) | Quien continúe el trabajo no debe identificar otra vez las diferencias con las reglas de negocio |
| R2 | Acceso por perfiles: AFILIADO, ASESOR y AUDITOR (pedido del candidato; permisos propuestos por la IA y aprobados por el candidato; falta validarlos con negocio) | Limita funciones y datos visibles según el usuario. No afecta a la paridad: los perfiles no intervienen en el cálculo. Detalle en `spec/spec.md`, sección 11 |
| R3 | El CI busca secretos en el historial completo de la rama que se construye, no en todas las ramas del repositorio | Fallaba por 124 alertas en transcripciones de la rama de otro candidato. Se comprobó que un secreto en la rama propia, incluso borrado después, sigue bloqueando el CI |
| R3 | Reglas en `domain.service`, separadas de `domain.model` | Las reglas necesitan el puerto del calendario, y el modelo solo debe depender del JDK |
| R3 | Nueva dependencia de pruebas: ArchUnit 1.3.0 | Hace que la compilación falle si se rompen Clean Architecture o CQRS. No llega a producción (alcance `test`) |
| R3 | Puertos de lectura y escritura separados sobre una sola tabla | Cumple CQRS sin duplicar datos: el volumen no justifica un modelo de lectura aparte |
| R3 | Nuevas dependencias: Spring Security y su módulo de pruebas | Necesarias para los perfiles. Evita escribir autenticación propia |
| R3 | El auditor ve el motivo del retiro, pero no los importes | La tabla aprobada no lo mencionaba. La IA lo ocultó ante la duda y el candidato decidió mostrarlo |
| R3 | Se mantiene Spring Boot 3.3.5 (decisión del candidato) | Es la versión del esqueleto. `revisor-seguridad` recomendó actualizarla porque ya no tendría soporte público: queda como riesgo conocido |
| R3 | Transcripciones en Markdown saneado, no en el registro original | El repositorio es público, y el registro incluye correos, rutas personales e identificadores que activan la detección de secretos. Se omiten las salidas de herramientas; el detalle está en cada archivo |
| R3 | Las contraseñas de demostración son obligatorias y no tienen valor por defecto | Sin ellas el servicio no arranca, en lugar de quedar abierto con una clave conocida |
| R3 | Los objetos con importes no los incluyen en su texto, y los errores inesperados registran solo el tipo | Evita que saldos y montos lleguen a los logs |
| R4 | Recomendar el rechazo del PR de auditoría, en lugar de parchearlo | Permite borrar la auditoría sin credenciales, publica una contraseña y no audita simulaciones. Detalle en `reviews/pr-auditoria.md` |
| R4 | Publicar la revisión como *Comment* (textos y publicación autorizados por el candidato) | El PR está cerrado y GitHub no ofrece *Request changes*. La decisión de rechazar consta en el cierre y en el entregable |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Corregir en la migración los embargos mayores que el saldo y los festivos vencidos (191 de 200), y rechazar importes negativos | Se debe garantizar el funcionamiento del legado al 100 %; las correcciones van como propuestas | El modelo de análisis sin correcciones coincide en 200 de 200 casos |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

- R1: medir cada contradicción contra los 200 casos con un script de análisis desechable (no versionado), una variante por regla, en lugar de confiar solo en la lectura del RPG.
- R2: probar el hook en un repositorio temporal con casos que deben bloquearse y casos que deben pasar (`.claude/hooks/probar-guardia.sh`).
- R3: introducir errores a propósito en copias del proyecto para comprobar que las pruebas los detectan. De 8 errores, 4 no afectaban a los casos dorados.

## Errores del agente detectados

- R1: el script de análisis cargó 1 festivo del legado en vez de 36, porque un comentario del RPG también contiene `**CTDATA FES`. El 200/200 inicial no lo delataba: la tabla solo cubre 2023-2024 y los casos son de 2025-2026. Lo detectó el propio agente al revisar el conteo; se corrigió y se repitió la medición.
- R2: la primera versión del hook se bloqueaba a sí misma, porque una de sus expresiones coincidía con su propio código. Las pruebas no lo cubrían; apareció al usarlo en este repositorio. Se corrigió y se agregó un caso de regresión.
- R3: el límite de 13 dígitos se evadía con exponentes extremos (`1E+2147483647`) por un desbordamiento de `int`. Pasaban las 74 pruebas y los 200 casos; lo encontró el subagente `revisor-seguridad`. Se corrigió y se agregó una prueba por cada importe.
- R3: la API aceptaba fechas con hora y descartaba la hora. Cerca del día 25 podía cambiar la valoración, aunque los 200 casos pasaban. Lo encontraron los dos subagentes. Ahora solo acepta `AAAA-MM-DD`.
- R3: con un `Accept` distinto de JSON, la API guardaba la simulación y luego respondía 406, así que cada reintento la duplicaba. Lo encontró `revisor-seguridad`. Ahora se rechaza antes de guardar.
- R4: `revisor-seguridad` supuso que la transacción de solo lectura frenaría una escritura por inyección en el `GET`. Al ejecutarlo, un `COMMIT` la evita y se borró la tabla. Leer el código no bastaba.
- R4: gitleaks, usado en nuestro CI, no detecta la contraseña que incluye el PR. Se encontró al leer el cambio.

## Transparencia

- Al clonar se descargaron ramas de otros candidatos. El agente vio sus nombres y algunos títulos de commits (uno mencionaba "191 en paridad y 9 divergencias"), pero no abrió sus archivos. Las cifras de `spec/spec.md` salen de una medición propia.
