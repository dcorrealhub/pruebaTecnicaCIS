# Subagente revisor-seguridad: revisión del pull request (Reto 4)

## Agente principal

Revisa el pull request "Agrega auditoría de simulaciones", rama origin/feature/auditoria-simulaciones, en [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS. Objetivo: git diff main...origin/feature/auditoria-simulaciones (lee los archivos con git show origin/feature/auditoria-simulaciones:<ruta>). Usa CLAUDE.md y spec/spec.md como contexto. Da los números de línea del archivo en la rama del PR, para poder comentar sobre el diff. Entrega el informe con tu formato.

## Subagente revisor-seguridad

> Acción: `Bash` Obtener commits y diff del PR

> Acción: `Bash` Listar archivos de la rama del PR

Reviso ahora el contexto: configuración, CI, migraciones existentes y especificación.

> Acción: `Bash` Leer configuración y migraciones en la rama del PR

> Acción: `Bash` Listar archivos actuales y leer la especificación

> Acción: `Grep`

> Acción: `Bash` Obtener números de línea de los archivos del PR

Faltan el CI, `.gitignore`, el manejador de errores, la prueba de arquitectura y DT-11, que determinan el impacto real al integrar.

> Acción: `Bash` Leer CI, manejo de errores, arquitectura y DT-11

> Resultado: error o permiso denegado

> Acción: `Bash` Ver ramas, historial del archivo con credencial y menciones de auditoría

Ese comando compuesto fue denegado. Leo esos archivos del árbol de trabajo con Read; el diff anterior ya mostró que `.github` es igual en ambas ramas.

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\.github\workflows\ci.yml

> Resultado: error o permiso denegado

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\infrastructure\web\ManejadorErrores.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\ArquitecturaTest.java

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\db\migration\V3__simulacion_retiro.sql

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\reports\paridad.md

> Acción: `Read` [carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\CLAUDE.md

### 1. Veredicto: RECHAZADO

El PR incumple los siete criterios de rechazo. Los más graves son una inyección SQL explotable sin autenticación y una contraseña de base de datos publicada en la rama.

Es una revisión estática del commit `f821967` contra `main`; no ejecuté nada. Las líneas corresponden a los archivos en la rama del PR. Las rutas Java parten de `[carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\java\co\com\proteccion\cis\retiros\`.

### 2. Hallazgos

#### H-01. Inyección SQL por `motivo` y `orden` (S-01, Crítica, A03)

**Dónde:** `infrastructure/persistence/AuditoriaJdbcRepository.java:33` y `:35`. Las entradas son `infrastructure/web/AuditoriaController.java:29` y `:34`.

**Qué puede pasar:**
- **`GET /api/v1/auditoria/total/{motivo}`:** un valor como `VI' OR '1'='1` anula el filtro. Con `UNION SELECT` se pueden leer datos numéricos de otras tablas a través del total devuelto, incluidos los saldos de `simulacion_retiro` cuando se integre la migración V3.
- **`POST /consultas`:** `orden` se concatena sin comillas y permite inferir datos con expresiones `CASE`.
- **Escritura:** el driver de PostgreSQL suele admitir varias sentencias separadas por `;`. En ese caso también se podría borrar o alterar la auditoría. No lo comprobé.

El comentario de las líneas 29-30 presenta esto como "filtro flexible" para soporte; eso no lo justifica.

**Corrección:** usar `WHERE motivo = ?` con parámetro. Resolver `orden` con un enum o una lista permitida que traduzca a columnas fijas, porque `ORDER BY` no admite parámetros para nombres de columna.

#### H-02. Contraseña de base de datos en el repositorio (S-02, Crítica, A07)

**Dónde:** `[carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\main\resources\application-dev.yml:6`. El usuario está en la línea 5 y el host interno en la 4.

**Qué puede pasar:** cualquiera con acceso al repositorio y a la red interna podría entrar a la base de desarrollo compartida. El archivo también se empaqueta en el JAR. La rama ya está en `origin`, así que borrar la línea no elimina el valor del historial.

**Corrección:** rotar la credencial ya, sin esperar el cierre del PR. Después, usar `${DB_URL}`, `${DB_USER}` y `${DB_PASSWORD}`, como en `application.yml`, y limpiar el historial de la rama.

#### H-03. La respuesta expone documentos e identificadores (S-05, Alta, A01)

**Dónde:** `infrastructure/web/AuditoriaController.java:27`, que devuelve el registro completo con `numeroDocumento` (`domain/model/AuditoriaSimulacion.java:11`).

**Qué puede pasar:** basta enviar `motivo: "VI"` para obtener todos los registros de ese motivo, sin autenticación. Hoy el código solo guarda en esa columna el `usuario` que consulta. Cuando se auditen simulaciones, expondrá documentos de afiliados en bloque. Esto agrava DT-11, porque el endpoint actual exige conocer un UUID y este permite listar.

**Corrección:** responder con un DTO sin documento, o enmascarado si soporte lo justifica. Exigir autenticación y un rol de auditoría antes de habilitar el endpoint. Reconsiderar la columna `numero_documento` (`V2__auditoria_simulacion.sql:4`): `spec.md`, sección 5, excluye el documento de la solicitud.

#### H-04. Documento del afiliado en el log (S-03, Alta, A09)

**Dónde:** `infrastructure/web/AuditoriaController.java:28`, con el campo declarado en la línea 24.

**Qué puede pasar:** el `toString()` del record escribe `numeroDocumentoAfiliado` y `usuario` en nivel INFO. El documento no se usa para nada más: se recibe solo para terminar en el log. Además, un salto de línea en cualquier campo permite falsificar entradas si el formato del log no lo escapa.

**Corrección:** eliminar `numeroDocumentoAfiliado` del contrato. Registrar solo el evento, un motivo ya validado y un id de correlación.

#### H-05. La identidad auditada la declara el cliente (S-06, Alta, A01/A07)

**Dónde:** `infrastructure/web/AuditoriaController.java:23` y `:29`; se guarda en `application/query/ConsultarAuditoriaHandler.java:25-26`.

**Qué puede pasar:** cualquiera puede consultar a nombre de otra persona, o enviar `usuario` nulo y dejar un rastro anónimo. La auditoría pierde valor probatorio.

**Corrección:** tomar la identidad del contexto autenticado (`Principal` o token validado) y quitar `usuario` del cuerpo. Mientras no haya autenticación, no presentar este registro como evidencia de quién consultó.

#### H-06. Entrada sin validación (S-04, Media, A03)

**Dónde:** `infrastructure/web/AuditoriaController.java:27` (sin `@Valid` ni restricciones) y `:33`.

**Qué puede pasar:** además de habilitar H-01, un `usuario` de más de 20 caracteres o un `motivo` de más de 2 hace fallar el `INSERT` después de ejecutar la consulta. El cliente recibe un 500 y el intento no queda auditado.

**Corrección:** aplicar `@Valid`, `@NotBlank`, `@Size` y `@Pattern`, y validar también la variable de ruta. Responder 400 antes de llegar al handler.

#### H-07. Prueba desactivada para que pase el pipeline (S-07, Media, A05)

**Dónde:** `[carpeta-personal]\IdeaProjects\pruebaTecnicaCIS\service\src\test\java\co\com\proteccion\cis\retiros\application\query\ConsultarAuditoriaHandlerTest.java:15`

**Qué puede pasar:** la prueba detecta un defecto real: con `double`, 0.1 + 0.2 no da 0.3. Desactivarla oculta totales de dinero inexactos en el reporte diario.

**Corrección:** usar `BigDecimal` y `NUMERIC(13,0)`, y reactivar la prueba sin agregar tolerancia.

#### H-08. Consulta sin límite (Cambio sugerido, Media)

**Dónde:** `infrastructure/persistence/AuditoriaJdbcRepository.java:33-37`; también la usa el total en `application/query/ConsultarAuditoriaHandler.java:35`.

**Qué puede pasar:** cada petición carga en memoria todos los registros del motivo, y cada `POST /consultas` exitoso agrega otra fila. Repetir llamadas degrada el servicio.

**Corrección:** paginar con un tamaño máximo y calcular el total con `SUM` en la base.

**Cumplimiento (orientativo):** H-02 a H-05 pueden tener implicaciones frente a la Ley 1581 de 2012 y la Circular Externa 007 de 2018 de la SFC. Debe validarse con el área jurídica o de cumplimiento de Protección.

### 3. Descartados

- **Inyección en `registrar`** (`AuditoriaJdbcRepository.java:19-25`): el `INSERT` usa parámetros.
- **Detalle del error SQL en la respuesta:** Spring Boot no incluye el mensaje ni la traza por defecto, y `ManejadorErrores`, en la rama de modernización, devuelve un texto genérico.
- **Nivel DEBUG en `application-dev.yml:9`:** solo cubre `co.com.proteccion`; no activa el log de SQL de Spring. El dato personal ya sale en INFO (H-04).
- **`motivo` en la URL:** no es un dato personal.
- **Actuator y dependencias:** el PR no los modifica.
- **Datos de prueba:** son ficticios.

### 4. Fuera de foco

- `ConsultarAuditoriaHandler.java:4`: la aplicación depende de infraestructura. Haría fallar `ArquitecturaTest` al integrarse con la rama de modernización.
- `ConsultarAuditoriaHandler.java:25`: una consulta escribe, lo que rompe CQRS.
- `AuditoriaSimulacion.java:14` y `:23`, y `V2__auditoria_simulacion.sql:7`: dinero en `double`, contra la convención del proyecto.
- Ningún flujo registra simulaciones: el PR solo audita sus propias consultas, pese a su título.
- `V2__auditoria_simulacion.sql:3-9`: columnas sin `NOT NULL`, tipos distintos a los de `spec.md` y sin índice por motivo.
- Si V3 se aplica antes que V2, Flyway fallará por migración fuera de orden con su configuración por defecto.
- No hay pruebas del controlador, del repositorio ni de casos de inyección.

### 5. Sin revisar

- **CI y gitleaks:** el permiso de lectura sobre `.github` está denegado, así que no sé si el pipeline detecta la credencial de H-02. El PR no modifica esos archivos.
- **Credencial:** no comprobé si sigue vigente ni si el host es accesible.
- **Ejecución:** no compilé, no corrí pruebas ni probé las inyecciones contra PostgreSQL.
- **Permisos de `retiros_app`:** determinan el alcance real de H-01 y H-02.
