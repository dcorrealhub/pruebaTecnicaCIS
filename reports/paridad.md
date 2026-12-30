# R3 · Paridad de RETCES01

## Versión y reproducción local

Servicio `co.com.proteccion.cis:retiros-parciales:0.1.0-SNAPSHOT` sobre `4dfade0` con los cambios locales de R3 de la entrega independiente. Codex ejecutó la verificación en Windows, Java 21.0.13.1, Maven 3.9.16, Spring Boot 3.3.5 y PostgreSQL 16.16 efímero con Flyway V1 y V2. La prueba de arranque original usa H2.

1. En la raíz, con las variables de conexión suministradas al proceso, preparar un PostgreSQL 16 desechable y vacío. Para usar Compose en un entorno de pruebas aislado, ejecutar `docker compose -p paridad-r3 up -d --wait postgres` con el puerto 5432 y el nombre de contenedor de Compose disponibles.
2. Apuntar `DB_URL` a la base de pruebas (en Compose, `jdbc:postgresql://localhost:5432/retiros`) y suministrar `DB_USER` y `DB_PASSWORD` mediante el entorno. Sin URL el perfil paridad utiliza H2. Confirmar el motor que imprime la prueba.
3. Desde `service/` ejecutar `mvn -B verify`. Consultar `target/surefire-reports/TEST-co.com.proteccion.cis.retiros.ParidadGoldenTest.xml`, salida Maven y `target/site/jacoco/index.html`. El XML local registra huella, motor y conteos. El workflow prepara PostgreSQL 16, imprime el resumen y publica Surefire y JaCoCo.

## Ejecución del servicio

Auditoría PROMPT-009 del 29 de diciembre de 2026 a las 21:04 (UTC−05:00). Maven registró **BUILD SUCCESS** en 33,167 s con salida 0.
Surefire contó 39 pruebas exitosas, con cero fallos, errores y omisiones. El desglose fue
22 de dominio, 13 de contrato web, dos de límites transaccionales, una de arranque y una
de paridad con 200 invocaciones. JaCoCo registró 96/100 líneas y 54/56 ramas.
La revisión de solo lectura de revisor-paridad cerró ambos hallazgos medios.

Corpus [golden/casos.csv](../golden/casos.csv) de 200 IDs únicos. SHA-256 local antes y después de evaluar `02c6ec421824d939ddc45e8d391b549f7f9bcf481a52eb45a2477fc4a30f22b0`. Archivo versionado con CRLF.

`ParidadGoldenTest.ejecutar200SolicitudesPorElComandoDeProduccion` prepara una fila por las siete entradas, usa una clave técnica por posición y llama al mismo comando Spring transaccional del POST. Relee la fila por JDBC y revierte el fixture de cada caso. Solo después de evaluar todos los casos consulta los tres esperados por ID. Compara la respuesta y la fila física, con igualdad numérica y fecha ISO. DEC-006 convierte 0001-01-01 a vacío exclusivamente en rechazos. La comparación exige el centinela almacenado. MockMvc ejercita el contrato HTTP por separado.

| Medición | Resultado local |
| --- | ---: |
| IDs únicos / intentados / completados | 200 / 200 / 200 |
| Código | 200/200 |
| Monto aprobado | 200/200 |
| Fecha de valoración | 200/200 |
| Coincidencia completa | 200/200 |
| Diferencias / errores / omitidos | 0 / 0 / 0 |

**Resultado local: 100 % en el corpus evaluado.** Cero discrepancias individuales. Ante una diferencia la prueba imprime ID, entradas, esperado y observado y falla la verificación. Registrar en esta sección su fuente, causa e impacto antes de aceptar una ejecución discrepante.

## Alcance y límites

La reconstrucción en memoria de R1 es evidencia separada. R03 y R99 proceden de escenarios derivados. La prueba por corpus supone una clave existente por caso. Los ejemplos adicionales prueban rechazos, sobrescritura, topes de educación de cero o menos, precedencia, precisión y FES histórica. La paridad observada se limita al CSV sintético. Siguen sin comprobarse en IBM i los límites packed, fechas extremas y fallos de escritura. La política local de error técnico revierte la operación ante desbordamiento. Siguen abiertas las tres preguntas de la especificación §9.

El POST admite únicamente `{"idSolicitud":"S1"}` sobre una solicitud precargada. El GET usa la misma clave y devuelve el último resultado. La clave ausente produce R99 y una fila pendiente se distingue por sus tres salidas nulas.

OBS-03 verificó confirmación desde otra conexión y conservó la prueba de aislamiento y reversión.
La ejecución anterior de 38 pruebas en 47,333 s corresponde al corte previo a PROMPT-009.
Para reproducir la exigencia de CI definir también `REQUIRE_POSTGRES=true` antes de Maven.
El candidato aceptó el resultado local y autorizó publicar la rama independiente. CI remota pendiente. La integración con main queda fuera de esta validación por las dos migraciones V2 y las rutas compartidas.

El SHA-256 posterior coincidió con el previo. Revisión independiente de PROMPT-009
SIN BLOQUEANTES con observación media de trazabilidad incorporada a este informe y al índice.

## PROMPT-010.2 y PROMPT-010.3 · Validación remota de la rama independiente

El push de feature/especificacion-retiros publicó 9e04abb (dominio), 66b10cd (comando,
consulta y REST), 1d59239 (paridad y CI) y e89b5d2 (auditoría). El candidato aceptó
el resultado funcional de [52664217982](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52664217982)
sobre e89b5d2249af0def7a292db5e4a0023935c47835. Java 21, PostgreSQL 16.16 obligatorio,
Maven verify exitoso en 22,077 s, 39 pruebas exitosas y 200/200 en código, monto, fecha
y registro completo. Cero fallos, errores, diferencias u omisiones. Descarga verificada
de Surefire (5 TXT y 5 XML) y JaCoCo (96/100 líneas y 54/56 ramas).

La ejecución falló en Gitleaks, salida 1. Checkout v4 con fetch-depth 0 obtuvo todas las
ramas y etiquetas. Se identificó Gitleaks 8.30.1 por el digest de la imagen del trabajo.
En laboratorio detect ejecutó git log con --full-history --all por defecto. El registro
remoto informó 161 commits y 124 detecciones frente a 11 commits alcanzables desde e89b5d2.
Los tres SHA distintos observados (28fb6ac, 8bb54c0 y 6554d61) quedaron fuera de git rev-list
de la entrega. Las líneas de commit sumaron 125 referencias para 124 detecciones informadas.
La procedencia individual y la naturaleza de cada coincidencia quedan sin certificar.

El candidato autorizó en PROMPT-010.3 conservar profundidad cero y evaluar exclusivamente
el SHA de cada evento y todos sus ancestros. CI comprueba HEAD contra GITHUB_SHA y rechaza
clones superficiales. --log-opts="--full-history -m HEAD" incluye diferencias de merges
contra cada padre. Se conservan reglas, sesiones, redacción y fallo ante hallazgos.
En el HEAD inicial Docker examinó 11 commits sin detecciones, incluidos base y R0–R3.
En un repositorio efímero sin red detectó un marcador sintético retirado del segundo commit
de una sesión ficticia (dos commits examinados, una detección, salida 1).
Al preparar la corrección, la nueva CI seguía pendiente. Integración con main fuera de alcance.

## Cierre de integración continua de R3

El commit 6ec456055fde85da5ef2e0d78daed9e548af0438 superó la
[ejecución 52665925926](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52665925926)
por push en 42 segundos (02:49:29–02:50:11 UTC del 30 de diciembre de 2026).
Ambos trabajos concluyeron con éxito. Gitleaks examinó 12 de 12 commits alcanzables
sin hallazgos. Java 21 y mvn -B verify dieron BUILD SUCCESS en 10,438 s con PostgreSQL
16.16 real y REQUIRE_POSTGRES=true. Las 39 pruebas pasaron sin fallos, errores u omisiones.
Los 200 IDs únicos se completaron y coincidieron en código, monto, fecha y registro.
El SHA-256 del golden coincide con el local. Descarga comprobada de Surefire 18205383517
(5 TXT y 5 XML) y JaCoCo 18205069378 (HTML, XML y CSV, 96/100 líneas y 54/56 ramas).

R3 completado en la entrega independiente para el SHA indicado. La ejecución original
fallida queda registrada. La verificación del último commit documental se entrega en
la respuesta final para evitar una cadena de commits. La selección nativa permanece
en 21 registros hasta PROMPT-010.2. Este cierre es una anotación de Codex basada en
los logs de Actions. La compatibilidad con main sigue fuera del alcance aceptado.
