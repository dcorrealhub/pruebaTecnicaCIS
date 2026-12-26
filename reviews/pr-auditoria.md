# Revisión del PR 1: «Agrega auditoría de simulaciones»

- **PR:** [dcorrealhub/pruebaTecnicaCIS#1](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1), rama `feature/auditoria-simulaciones`, commit `f821967`
- **Decisión: solicitar cambios** (Request changes)
- **Revisión en GitHub:** [publicada con el cierre y 16 comentarios de línea](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6515541703)

## Por qué

Más allá de los problemas de seguridad, el PR no cumple su objetivo principal, que es auditar las simulaciones. El único registro que guarda es el de quien consulta la auditoría (hallazgo 3).

- **No se aprueba:** hay 2 hallazgos críticos y 8 altos. Con el código del PR se pudieron borrar tablas y leer datos ajenos en una prueba local.
- **No se rechaza del todo:** auditar las simulaciones es una necesidad válida y cada hallazgo tiene una corrección concreta.
- **No puede esperar:** la contraseña de `application-dev.yml` ya es pública. Hay que cambiarla aunque el PR no avance.

Para volver a revisarlo deben estar resueltos los críticos y los altos.

## Hallazgos

Las líneas son las del lado nuevo del diff. «Revisor» es el subagente `revisor-seguridad`; «Claude» es la sesión principal, que revisó lo que ese foco no cubre.

| # | Severidad | Hallazgo | Lugar | Quién lo encontró | Cómo se comprobó |
| --- | --- | --- | --- | --- | --- |
| 1 | Crítica | Inyección SQL en `motivo` y `orden` | `AuditoriaJdbcRepository.java:33-35` | Revisor y Claude | Ejecutado: por `orden` se vació la tabla, por `motivo` se borró otra y por el total se leyó un saldo ajeno |
| 2 | Crítica | Contraseña en el repositorio público (`<oculto>`) | `application-dev.yml:6` | Revisor y Claude | gitleaks: la detectan las reglas del `pre-commit`, no las reglas por defecto que usa el CI |
| 3 | Alta | No se audita ninguna simulación | `ConsultarAuditoriaHandler.java:25` | Revisor y Claude | Es la única llamada a `registrar` en el código |
| 4 | Alta | Datos de todos los registros sin control de acceso | `AuditoriaController.java:27` y `:33` | Revisor y Claude | Ejecutado con registros de simulación de prueba: con enviar `ED` se reciben documento y monto. Hoy la tabla solo guarda consultas |
| 5 | Alta | El documento del afiliado queda en el log | `AuditoriaController.java:28` | Revisor y Claude | Ejecutado: aparece en el log, y un salto de línea falsifica una entrada |
| 6 | Alta | El rastro de quién consultó se puede falsificar | `ConsultarAuditoriaHandler.java:26` | Revisor y Claude | Ejecutado con un usuario inventado y sin usuario |
| 7 | Alta | `double` para dinero | `AuditoriaSimulacion.java:14` y `:23`, `V2__auditoria_simulacion.sql:7` | Revisor y Claude | Ejecutado: 0,1 + 0,2 no da 0,3 y un total sale como `1.525E7` |
| 8 | Alta | Prueba desactivada que muestra el error del 7 | `ConsultarAuditoriaHandlerTest.java:15` | Revisor y Claude | Reactivada en una copia: falla |
| 9 | Media | La solicitud no se valida | `AuditoriaController.java:23-24` | Revisor y Claude | Ejecutado: un usuario de 21 caracteres da `500` |
| 10 | Media | La consulta escribe y depende de la infraestructura | `ConsultarAuditoriaHandler.java:4` y `:25` | Capas: revisor y Claude. Escritura: Claude | `ArquitecturaTest` falla al juntar el PR con esta rama |
| 11 | Alta | La migración `V2` puede impedir el arranque | `V2__auditoria_simulacion.sql:1` | Revisor y Claude | Ejecutado: con las dos `V2` juntas, Flyway detiene el arranque |
| 12 | Media | Consulta sin límite que crece con el uso | `AuditoriaJdbcRepository.java:33-37` | Límite: revisor y Claude. Mezcla de eventos: Claude | Ejecutado: la segunda consulta devuelve también la primera |
| 13 | Baja | La tabla acepta registros vacíos | `V2__auditoria_simulacion.sql:3-9` | Claude | Ejecutado: una fila sin fecha da `500` |
| 14 | Baja | La hora depende del servidor | `ConsultarAuditoriaHandler.java:26` | Claude | Lectura del código |
| 15 | Alta | El «reporte diario» suma todo el histórico | `ConsultarAuditoriaHandler.java:31-35` | IA, en otra sesión | Ejecutado: 100 de hoy y 5.000 de hace un año dan 5.100 |
| 16 | Media | Las pruebas no prueban el handler | `ConsultarAuditoriaHandlerTest.java:12-25` | **Candidato** | La prueba nunca crea ni llama al handler |

La corrección propuesta para cada uno está en el comentario del PR sobre su línea.

## Qué aportó cada quién

**Subagente `revisor-seguridad`.** Respondió `RECHAZADO`, con 8 hallazgos. Los de los números 1, 2, 4, 5, 6, 9 y 12 salen de sus criterios. Fuera de su foco, anotó además el 3, el 7, el 8, el 11 y la parte de capas del 10. Solo lee: no ejecutó nada.

**Claude, sesión principal.** Coincidió en esos puntos, agregó el 13, el 14 y parte del 10 y el 12, y comprobó los hallazgos en copias temporales.

**Candidato:**

- No entregó hallazgos antes de ver los de la IA: pidió que ella los presentara y los revisó uno por uno.
- Aprobó del 1 al 8, el 10 y el 13, y mantuvo la severidad del 9, el 12 y el 14.
- Subió el 11 de media a alta, porque afecta la integración y el arranque del servicio.
- Trajo el 15, que la IA había detectado en otra sesión con severidad media, y lo subió a alta por los totales incorrectos.
- Agregó el 16, hallazgo propio. El 8 de la IA ya pedía probar la consulta, el SQL y la API, pero no señalaba que la clase nunca ejercita el handler que le da nombre.
- Aprobó el texto antes de publicarlo, con dos ajustes que recomendó la IA en otra sesión: aclarar en el comentario 4 que hoy la tabla solo guarda consultas, y pasar a forma impersonal las frases sobre las pruebas.
- Tomó la decisión final.

## Qué se descartó o se cambió de lo que dijo el agente

La IA lo propuso y el candidato lo aceptó.

| Punto del revisor | Qué se hizo | Por qué |
| --- | --- | --- |
| Con `UNION` en `motivo` se leen otras tablas, sin distinguir entre los dos endpoints | Se descartó para el `POST` | Ahí el motivo no cabe en `VARCHAR(2)`, el registro falla y responde `500` sin datos. Por `GET /total/{motivo}` sí funciona, así que el hallazgo 1 se mantiene |
| Entrada sin validar y rastro falsificable, como un solo hallazgo alto | Se separó en el 6 (alta) y el 9 (media) | Son problemas distintos. El efecto comprobado de no validar es un `500` y una consulta sin registro |
| La tabla guarda documento y monto en claro (alta) | Pasó a la corrección del 3 | Hoy solo se guardan el usuario y un monto 0. Es una condición para cuando se registren simulaciones |
| Consultar el total no deja rastro (baja) | Se unió al 6 | Es el mismo problema: no se sabe quién consultó |

Claude también consideró y descartó:

- **Nivel DEBUG del perfil `dev`:** el PR no escribe mensajes de ese nivel.
- **`POST` para consultar:** evita poner datos en la dirección web.
- **Estilo,** como `* 1.0` o las importaciones con `*`: no cambia el resultado.

La auditoría no figura en `spec/spec.md`, pero esa spec es de esta rama y posterior al PR. No se exige; el cierre recomienda acordar el alcance.

## Cómo se revisó

- El diff se preparó con `.claude/scripts/preparar-diff.sh HEAD...origin/feature/auditoria-simulaciones`, contra la base común `f0f36ee`.
- El código se ejecutó en copias fuera del repositorio, sin `application-dev.yml`, contra un PostgreSQL 16 desechable y con datos inventados. No se usó la credencial ni se contactó su servidor.
- La rama del PR no se modificó ni se integró.
- El PR es compartido con otros candidatos. No se leyeron sus comentarios ni sus revisiones.

**No se comprobó** si la contraseña sigue vigente ni si existe un control de acceso delante del servicio.
