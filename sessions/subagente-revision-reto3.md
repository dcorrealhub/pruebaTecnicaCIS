# Subagente revisor-seguridad: revisión del código del Reto 3

## Agente principal

Revisa el cambio sin confirmar del Reto 3 en [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS (git diff HEAD y archivos sin versionar bajo service/). Es el microservicio que implementa spec/spec.md: comando POST y consulta GET de simulaciones de retiro, persistencia JDBC con Flyway y manejo de errores. Usa CLAUDE.md, spec/spec.md y reports/paridad.md como contexto. Otra tarea está ejecutando Maven en service/target: ignora esa carpeta. Entrega el informe con tu formato.

## Subagente revisor-seguridad

> Acción: `Bash` Muestra el cambio sin confirmar y los archivos versionados

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\spec\spec.md

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\reports\paridad.md

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\application\command\SimularRetiroCommand.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\application\command\SimularRetiroHandler.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\application\query\ConsultarSimulacionHandler.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\application\query\SimulacionNoEncontradaException.java

> Acción: `Grep`

> Resultado: error o permiso denegado

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\persistence\SimulacionJdbcRepository.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\ManejadorErrores.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\ErrorResponse.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionCommandController.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionQueryController.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionRequest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionResponse.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionCreadaResponse.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\calendario\CalendarioFestivosCsv.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\config\SimulacionConfiguration.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\db\migration\V3__simulacion_retiro.sql

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\db\migration\V1__esquema_inicial.sql

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\application.yml

> Resultado: error o permiso denegado

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\resources\application-test.yml

> Resultado: error o permiso denegado

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\pom.xml

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionApiTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\ArquitecturaTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\SolicitudesDePrueba.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\domain\model\ParidadLegadoTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\calendario\festivos-legado.csv

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\docker-compose.yml

> Resultado: error o permiso denegado

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\.github\workflows\ci.yml

> Resultado: error o permiso denegado

> Acción: `Grep`

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\SimuladorRetiro.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\LiquidacionSaldo.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\CalculadoraFechaValoracion.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\AntiguedadAfiliacion.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\MotivoRetiro.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\SolicitudRetiro.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\ResultadoSimulacion.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\Simulacion.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\domain\model\CodigoResultado.java

> Acción: `Grep`

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\domain\model\SimuladorRetiroTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\infrastructure\calendario\CalendarioFestivosCsvTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\application\query\ConsultarSimulacionQuery.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\RetirosParcialesApplication.java

### 1. Veredicto: RECHAZADO

Un número con exponente extremo evade la validación de precisión y llega al dominio y a la base (S-04). Es un ajuste pequeño y no expone datos. Lo deduje leyendo el código y de lo que conozco de Hibernate Validator y el JDK; no lo ejecuté. Si la prueba propuesta ya responde `400` sin cambios, el hallazgo se cae y el veredicto pasa a APROBADO.

### 2. Hallazgos

#### H-01: `@Digits` no detiene exponentes extremos
- **Criterio y severidad:** S-04 (A03), Media.
- **Ubicación:** `[carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\SimulacionRequest.java:22-25`

**Causa:** `@Digits` calcula los dígitos enteros como `precision() - scale()` en `int`. Con `1E2147483647`, la precisión es 1 y la escala es -2147483647. La resta se desborda a un número negativo y la validación pasa.

**Qué puede pasar:**
- **En `saldoDisponible` o `valorEmbargos`:** la resta de `LiquidacionSaldo.java:22` intenta igualar escalas y lanza `ArithmeticException`.
- **En `montoSolicitado`, o en `valorMatricula` con motivo `VI`:** el valor pasa el dominio y falla al insertarse en `SimulacionJdbcRepository.java:51-63`.

En ambos casos el cliente recibe `500` en vez del `400` que exige la sección 6 de la especificación. Además, cada petición deja un `ERROR` con traza completa (`ManejadorErrores.java:45`), así que un cliente sin autenticar puede llenar el log y disparar alertas falsas. No espero agotamiento de memoria, porque `BigInteger.pow` corta antes por desbordamiento. Tampoco se guarda nada ni se filtran datos en la respuesta.

**Corrección propuesta:** acotar también por valor, porque esa comparación no se desborda.
- En los cuatro montos, agregar `@DecimalMax` con el máximo de la sección 5: `9999999999999.99` para saldo y embargos, `9999999999999` para matrícula y monto.
- En `montoSolicitado`, agregar además `@DecimalMin("-9999999999999")`, para que los negativos normales sigan produciendo `R04`.
- En `SimulacionApiTest.entradaInvalida`, agregar `1E2147483647` para los cuatro campos y `-1E2147483647` para el monto, esperando `400`.

### 3. Descartados

- **Inyección SQL (S-01):** las dos sentencias son constantes con parámetros nombrados, sin `ORDER BY` ni columnas dinámicas.
- **Secretos (S-02):** no hay ninguno en los archivos nuevos.
- **Datos en logs (S-03):** los errores de validación registran tipo, estado y nombres de campo, no valores. La URL solo lleva un UUID.
- **Detalles internos en errores (S-05):** el cliente recibe mensajes genéricos y una correlación. Hay una prueba para el JSON ilegible.
- **Datos financieros en el GET (S-05):** devuelve saldo y embargos, pero lo pide la especificación. No incluye nombre, documento ni cuenta, y no hay listado.
- **Acceso por identificador (S-06):** el UUID es aleatorio y lo genera el servidor. La falta de autorización ya está en DT-11 y el cambio no la agrava más allá de lo previsto.
- **Encabezado `Host`:** `Location` es una ruta relativa, así que no se puede manipular.
- **Fechas extremas:** el año está limitado de 1 a 9999. El ciclo de días hábiles termina porque la tabla de festivos es finita.
- **Controles desactivados (S-07):** no hay pruebas deshabilitadas, supresiones ni comentarios que pidan omitir hallazgos.

### 4. Fuera de foco

- `V3__simulacion_retiro.sql:1`: si V3 se aplica antes que V2, Flyway rechazará V2 al arrancar, salvo que se permita el desorden o se recree la base.
- `ManejadorErrores.java:50-56`: los errores 5xx que maneja Spring también saldrían como `SOLICITUD_INVALIDA` y nivel `WARN`.
- `reports/paridad.md`: la sección 1 sigue en "Pendiente".

### 5. Sin revisar

- **Archivos con lectura denegada por permisos:** `application.yml`, `application-test.yml`, `docker-compose.yml` y `ci.yml`. No aparecen modificados en este cambio.
- **Configuración que conviene confirmar en `application.yml`:**
  - `spring.mvc.log-resolved-exception` debe estar desactivado y el nivel de `org.springframework.web` no debe ser `DEBUG`. De lo contrario, Spring puede registrar los valores rechazados, incluidos saldos.
  - Los endpoints expuestos de Actuator.
  - El origen de las credenciales.
- **Ejecución:** no corrí pruebas ni verifiqué el comportamiento contra PostgreSQL. `service/target` quedó excluida, como pediste.
- **Dependencias:** no consulté vulnerabilidades conocidas. `pom.xml` no cambia.
