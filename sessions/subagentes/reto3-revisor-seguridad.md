# Subagente revisor-seguridad: servicio del Reto 3

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 10:06:26

> Revisa el diff `target\revision.diff` (cambios locales sin commit; los archivos del disco son los mismos que los del diff).
>
> Objetivo del cambio: primera versión del microservicio de simulación de retiro parcial de cesantías. Agrega el dominio, el comando `POST /api/v1/retiros-parciales/simulaciones`, la consulta `GET /api/v1/retiros-parciales/simulaciones/{id}`, la persistencia con JDBC, las migraciones V2 y V3, el manejo de errores, las pruebas y el reporte de paridad. También ajusta la spec, el ADR-0001 y la bitácora.
>
> Resultados de esta sesión:
> - `mvn -B verify`: 186 pruebas, 0 fallos.
> - Paridad con el comparador: 191 de 200 casos iguales al legado, 9 diferencias declaradas, 0 problemas.
> - Servicio ejecutado contra PostgreSQL 16: `201` (aprobación y rechazo), `400`, `404`, `405`, `406`, `415`, `422` y `500` (con la base detenida) respondieron `application/problem+json` en los errores.
> - gitleaks con las reglas del hook: sin hallazgos.
>
> Lee el diff completo y los archivos relacionados que necesites, y responde con tu formato de veredicto.

## Claude · 10:06:28

*Herramientas: Read 1, Grep 2.*

Leo el resto del diff y los archivos de contexto.

*Herramientas: Read 8, Glob 2, Grep 1.*

**Informe final:**

> VEREDICTO: APROBADO
>
> No hay hallazgos CRÍTICOS ni ALTOS. Los dos siguientes no bloquean la integración según los criterios. Ambos salen de leer el código y de conocer Jackson y el JDK; no los reproduje.
>
> ### 1. [MEDIA] El cuerpo del POST no tiene límite de tamaño y puede agotar la memoria (A04)
> - Lugar: `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/SimularRetiroController.java:32`, junto con `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/ConfiguracionJson.java:23`
> - Evidencia:
>   - `ResponseEntity<SimulacionResponse> simular(@Valid @RequestBody SimulacionRequest request)`
>   - `.featuresToEnable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION,`
>   - `application.yml` no fija ningún límite. El de Tomcat para POST (`maxPostSize`) solo aplica a formularios, y Jackson no limita por defecto el tamaño total del documento.
> - Riesgo: cualquier cliente con acceso de red, porque no hay autenticación, puede enviar un JSON enorme con millones de propiedades desconocidas y distintas.
>   - La spec manda ignorarlas, pero la detección de duplicados guarda cada nombre en memoria. Al construir un `record`, Jackson además acumula las propiedades desconocidas antes de descartarlas.
>   - La validación de campos corre después, así que no protege. Unas pocas solicitudes en paralelo podrían tumbar el servicio.
>   - Es MEDIA y no ALTA porque ese contenido no llega al dominio ni a la base.
> - Corrección: limitar el cuerpo a unos pocos KB antes de deserializar.
>   - Opción A: un filtro que cuente los bytes leídos, no solo `Content-Length`, porque el envío puede ser fragmentado.
>   - Opción B: `StreamReadConstraints.builder().maxDocumentLength(...)` en el `JsonFactory`.
>   - Agregar una prueba con un cuerpo que exceda el límite y espere un 4xx, y anotar el límite en la sección 5.3 de la spec.
>
> ### 2. [BAJA] Un monto con exponente extremo termina en 500 en lugar de 400 (A04)
> - Lugar: `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/Monto.java:50`
> - Evidencia: `BigDecimal minimo = valor.stripTrailingZeros();`
> - Riesgo: con `100E+2147483647`, quitar los ceros finales desborda la escala y lanza `ArithmeticException` dentro del validador.
>   - El cliente recibe un `500` y genera a voluntad líneas `ERROR` de "Fallo interno", lo que ensucia las alertas.
>   - No se guarda nada, no se filtra información (`ManejadorErrores` responde el texto genérico) y no hay costo alto de CPU.
>   - Las pruebas cubren `1E+2147483647`, que no tiene ceros que quitar y por eso no falla.
> - Corrección: comprobar la magnitud antes de normalizar, `(long) valor.precision() - valor.scale() <= MAXIMO_ENTEROS`, y solo después llamar a `stripTrailingZeros()`. Esa resta no cambia al quitar ceros. Agregar `100E+2147483647` a los casos de `400`.
>
> ## Comprobado y descartado
> - **SQL:** las tres consultas son constantes y usan parámetros con nombre. No hay concatenación.
> - **Secretos:** ninguno en el diff. `application.yml` toma `DB_USER` y `DB_PASSWORD` del entorno sin valor por defecto, y `.env` está en `.gitignore`.
> - **Logs:** solo el `id` y el código. En los `5xx` se registran clases y ubicación, sin el mensaje de la excepción, como pide la sección 5.3.
> - **Respuestas de error:** textos propios, sin valores recibidos, SQL, clases ni trazas.
> - **Deserialización:** tipos concretos, sin tipado polimórfico.
> - **Validación:** tipo, rango, decimales, caracteres de control y UUID completo se validan antes del dominio. Las columnas coinciden con esos límites.
> - **Exposición:** no hay listado de simulaciones, el `id` es un UUID aleatorio y Actuator solo muestra `health` e `info`.
> - **Excepción capturada en `FechaIsoEstricta.java:26`:** no se traga; termina en `400`.
> - **Dependencias y protecciones:** el diff no toca `pom.xml` ni elimina pruebas o controles.
> - **Instrucciones dirigidas al revisor:** no encontré ninguna en el diff.
>
> ## Riesgo pendiente (no es motivo de rechazo)
> **Sin autenticación ni límite de frecuencia.** La spec la deja fuera del alcance (sección 1).
> - Quien conozca un `id` puede leer el saldo y los embargos de esa simulación, y los `id` quedan en los logs. No lo cuento como exposición nueva: es el contrato acordado en 5.2, el `GET` devuelve lo que envió quien creó la simulación más su resultado, y el `id` no se puede adivinar.
> - Cualquiera puede crear filas sin tope.
> - Debe resolverse antes de usar datos reales o exponer el servicio fuera de una red de confianza.
>
> Revisado:
> - El diff completo: `AI_LOG.md`, ADR-0001, `reports/paridad.md`, `spec/spec.md`, todo el código de `domain`, `application` e `infrastructure`, las migraciones V2 y V3 y todas las pruebas.
> - Como contexto, fuera del diff: `CLAUDE.md`, las secciones 1 a 7 de la spec, `application.yml`, `application-test.yml`, `pom.xml`, `docker-compose.yml`, `V1__esquema_inicial.sql`, `RetirosParcialesApplication.java` y la entrada `.env` de `.gitignore`.
>
> No verificado:
> - Los resultados informados (186 pruebas, paridad 191/200, respuestas contra PostgreSQL 16, gitleaks): los tomo como dados, no ejecuté nada.
> - El consumo real de memoria del hallazgo 1 y el `500` del hallazgo 2.
> - Los logs con niveles distintos a los de por defecto: en `DEBUG` o `TRACE`, Spring puede escribir valores de la solicitud. No conozco la configuración de despliegue.
> - El contenido de `.env`, que existe en el disco y no abrí a propósito.
> - Vulnerabilidades conocidas de Spring Boot 3.3.5 y sus dependencias: la versión es anterior a este cambio y no consulté ninguna base de CVE.
> - TLS, red y permisos del usuario de la base en el despliegue.

*Herramientas: Grep 1, Read 3, Glob 1.*

Compruebo con los hashes del diff que los demás archivos no cambiaron, y busco configuración que afecte al tamaño del cuerpo.

*Herramientas: Grep 2, Read 1.*

**Informe final:**

> VEREDICTO: APROBADO
>
> Los dos hallazgos anteriores están resueltos en el código y el cambio no introduce hallazgos nuevos. Queda un hallazgo MEDIO que no bloquea. Ya existía antes de este cambio y se me pasó en el primer informe.
>
> ## Hallazgos anteriores
>
> **Hallazgo 1 (cuerpo del POST sin límite): RESUELTO.**
> - Lugar: `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/ConfiguracionJson.java:30-31`
> - Evidencia: `mapper.getFactory().setStreamReadConstraints(` con `maxDocumentLength(MAXIMO_CUERPO)`
> - El límite se pone en el `ObjectMapper` que construye Spring Boot, el que lee el `@RequestBody`. Cuenta lo leído, no `Content-Length`, así que también cubre un envío fragmentado. Los demás límites de Jackson (anidamiento, largo de números y textos) conservan su valor por defecto.
> - El exceso llega como `HttpMessageNotReadableException` y responde `400` sin guardar.
> - La prueba `cuerpoDemasiadoGrande` (`SimulacionesApiTest.java:169`) envía unos 100 KB de propiedades desconocidas, justo el ataque descrito.
> - Precisión, no hallazgo: Jackson comprueba el límite al recargar su búfer, de unos 8.000 bytes. El corte no es exacto: un cuerpo de entre 16 y unos 24 KB puede aceptarse, aunque la spec diga "más de 16 KB". No afecta a la seguridad, porque la memoria queda acotada.
>
> **Hallazgo 2 (`500` con exponente extremo): RESUELTO.**
> - Lugar: `service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/Monto.java:51-53`
> - Evidencia: `long enteros = (long) valor.precision() - valor.scale();` se evalúa antes que `valor.stripTrailingZeros()`.
> - El `&&` corta antes de normalizar un número demasiado grande. Si pasa esa condición, la escala ya no puede desbordarse al quitar ceros. El signo y los decimales se siguen validando igual.
> - `100E+2147483647` está entre los casos de `400` (`SimulacionesApiTest.java:150`).
>
> ## Hallazgo vigente
>
> ### 1. [MEDIA] Un PUT, PATCH o DELETE con formulario se lee entero en memoria, sin límite (A04)
> - Lugar: `service/src/main/resources/application.yml:1`. Está fuera del diff: el riesgo viene de un valor por defecto que nadie desactiva.
> - Evidencia: el bloque `spring:` no define `spring.mvc.formcontent.filter.enabled`, y no hay otra mención de ese filtro en `service/src`. Spring Boot lo activa por defecto.
> - Riesgo: con `Content-Type: application/x-www-form-urlencoded`, ese filtro (`FormContentFilter`) copia todo el cuerpo a un texto antes de llegar al controlador. Ocurre en cualquier ruta, aunque la respuesta final sea `404` o `405`.
>   - Un cliente sin autenticar podría agotar la memoria con unos pocos envíos enormes.
>   - El límite nuevo no lo cubre, porque ahí no interviene Jackson. El `maxPostSize` de Tomcat tampoco, porque solo aplica a POST.
> - Corrección: agregar `spring.mvc.formcontent.filter.enabled: false`. El servicio no usa formularios.
> - Por qué no bloquea: es MEDIA, los datos no llegan al dominio ni a la base, y el cambio no lo introduce.
> - Corrección a mi informe anterior: ofrecí el límite de Jackson como alternativa equivalente a un filtro que contara bytes. Para el POST con JSON basta; para este caso, no.
>
> ## Otros cambios revisados
> - **`ManejadorErrores.java:101`:** solo cambia un texto fijo. No revela datos ni nombres internos.
> - **`spec/spec.md` (5.3 y 8) y `AI_LOG.md`:** coinciden con el código, salvo la precisión del corte de 16 KB. No contienen secretos ni instrucciones dirigidas al revisor.
> - **Pruebas:** se agregaron dos casos y no se eliminó ni debilitó ninguno.
>
> ## Riesgo pendiente (no es motivo de rechazo)
> Sigue igual: no hay autenticación ni límite de frecuencia, fuera del alcance según la spec. Debe resolverse antes de usar datos reales o exponer el servicio fuera de una red de confianza.
>
> Revisado:
> - Los seis archivos que cambiaron: `ConfiguracionJson.java`, `ManejadorErrores.java`, `Monto.java`, `SimulacionesApiTest.java`, `spec/spec.md` y `AI_LOG.md`.
> - Los hashes de los demás archivos del diff: son los mismos que ya leí completos.
> - `application.yml`, como contexto fuera del diff.
>
> No verificado:
> - No ejecuté nada. No recibí resultados de `mvn verify`, paridad ni gitleaks posteriores a este cambio: hay que repetirlos antes de integrar.
> - Que las dos pruebas nuevas fallaran antes de la corrección, como dice `AI_LOG.md:56`.
> - El comportamiento de Jackson 2.17.2 y de `FormContentFilter` lo afirmo por conocimiento de esas bibliotecas, no por haber leído su código ni reproducido el consumo de memoria.
> - Siguen sin verificar los demás puntos del informe anterior: logs en `DEBUG` o `TRACE`, `.env` (no lo abrí), CVE de Spring Boot 3.3.5, y TLS, red y permisos de la base en el despliegue.
