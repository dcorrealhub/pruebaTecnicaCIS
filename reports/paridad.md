# Reporte de paridad RETCES01

## Resultado ejecutado

| Métrica | Resultado |
|---|---:|
| Casos del oráculo ejecutados | 200 |
| Coincidencias en código, monto y fecha | 200 |
| Diferencias | 0 |
| Paridad | 100 % |

La prueba `co.com.proteccion.cis.retiros.GoldenParityTest` abre `golden/casos.csv` directamente en cada ejecución; valida el encabezado, ejecuta las 200 filas y compara los tres campos requeridos. Las fechas vacías del oráculo se comparan con `null`, según el contrato externo elegido para los rechazos.

## Diferencias

No se observaron diferencias entre la implementación y las 200 filas doradas en la ejecución final.

Las divergencias entre el documento funcional y el RPG (valor absoluto de saldo menos embargos, truncamiento del 90 %, antigüedad año-mes y calendario embebido) no son diferencias contra el oráculo: se conservaron conforme a `spec/spec.md`. Los cinco feriados modernos que cambiarían fechas con el calendario de referencia externo no se adoptaron porque el objetivo aprobado es reproducir el calendario embebido.

## Reproducción

Desde la raíz del repositorio, con Java 21 y Maven 3.9+:

```text
mvn -B -f service/pom.xml verify
```

Resultado final observado tras las correcciones HTTP: `BUILD SUCCESS`; 17 pruebas Maven, 0 fallos, 0 errores y 0 omitidas. De ellas, una compara las 200 entradas del CSV, 11 son pruebas unitarias del dominio, cuatro cubren API/persistencia con H2 y una verifica el arranque del contexto.

Durante el primer ciclo, una prueba unitaria de calendario falló porque el escenario usaba una radicación en día 24, que por especificación debe conservarse sin ajuste. Se corrigió el dato de prueba para atravesar el corte de fin de año y alcanzar el festivo embebido del 1 de enero; la prueba final y toda la suite pasaron. No fue una diferencia del oráculo ni se modificó ninguna fuente dorada.

## Limitaciones y pruebas adicionales

- La ejecución Maven validó migraciones Flyway, repositorio JDBC y endpoints usando H2 en modo PostgreSQL. `docker compose up -d` devolvió el contenedor PostgreSQL 16 como `Running` y `docker compose ps` lo mostró `Up`; no se ejecutó una prueba de integración de Spring contra ese contenedor, por lo que la prueba específica de PostgreSQL real queda pendiente.
- Gitleaks: `gitleaks dir --config .gitleaks.toml --redact service/src` no encontró secretos en los fuentes actuales. Un intento de `gitleaks detect --source=service/src --config=.gitleaks.toml --redact` escaneó el historial completo (210 commits) y reportó 525 hallazgos sin mostrar valores; por eso no se atribuyen al cambio R3 ni se investigó contenido histórico. No se desactivó ni modificó Gitleaks.
- `R99` se conserva en el catálogo, pero el POST recibe la solicitud completa y por ello no reproduce el `CHAIN` a un archivo externo. La consulta de un UUID de simulación inexistente responde HTTP 404, no `R99`. La especificación deja pendiente la representación externa de este caso.
- Los rechazos persisten y exponen fecha de valoración nula para coincidir con el CSV, en vez del centinela legado `0001-01-01`; el mapeo externo del centinela queda sujeto a decisión.
- Se probaron bordes caracterizados no presentes en el CSV, como matrícula cero/negativa, saldo igual a embargos, prioridad de validaciones y calendario embebido. Los resultados atípicos del RPG (por ejemplo, aprobado negativo con matrícula negativa) se mantienen como caracterización, no como política funcional aprobada.
- La prueba de CSV espera ejecutarse desde la raíz del repositorio o desde `service/`; no es una prueba autocontenida al ejecutar el JAR fuera del árbol del repositorio.

## Revisión de hallazgos HTTP

Se corrigieron los dos hallazgos informados:

1. **Entradas estructuralmente inválidas:** los cuatro campos numéricos se validan contra la precisión DDS con conteo de dígitos en `long`, además de controlar la escala; fechas fuera del formato ISO se rechazan durante el parseo y las fechas fuera del rango `0001–9999` se rechazan por validación; `idSolicitud` y `motivo` rechazan NUL. Los errores de parseo y Bean Validation responden `400 ENTRADA_INVALIDA`, no se envían a persistencia. Las pruebas MockMvc cubren magnitudes extremas, formato/rango de fechas y NUL en ambos campos de texto.
2. **Aprobaciones RPG no positivas:** el dominio mantiene sin cambios `A01` con monto cero/negativo y `R04` para solicitud no positiva. Como **decisión técnica provisional, no aprobación de negocio**, el adaptador REST evita persistir y responde `422 RESULTADO_CONTRATO_PENDIENTE` solo cuando el RPG caracteriza una aprobación (`A00`/`A01`) con monto aprobado no positivo. Las pruebas verifican los bordes de matrícula cero/negativa y que no se guarden.

La verificación Maven posterior a estos cambios terminó `BUILD SUCCESS`: 17 pruebas, sin fallos ni errores. La prueba dorada volvió a leer los 200 registros: 200 coincidencias y cero diferencias.

## Evidencia externa informada por el usuario

- El usuario informa que Copilot confirmó 200/200 casos mediante llamadas POST y GET contra PostgreSQL 16 real.
- El usuario informa una prueba manual exitosa de POST y GET.
- Estas dos verificaciones se recibieron como resultados previos a las correcciones HTTP; no se ejecutaron de nuevo contra PostgreSQL después de estos cambios y no se proporcionaron transcripciones o respuestas para una validación independiente. La suite ejecutada aquí usa H2 para las pruebas de integración.

## Decisiones pendientes y limitaciones

- La respuesta técnica 422 para aprobaciones no positivas es provisional; negocio debe decidir si esos resultados deben publicarse, persistirse o rechazarse con otra representación. No cambia la salida del dominio ni el oráculo.
- La representación externa del centinela legado de fecha de rechazo (`0001-01-01` frente a `null`) y la operación que daría sentido a `R99` siguen sin decisión.
- El contrato admite `idSolicitud` de 1 a 10 caracteres; el DDS fuente declara `CHAR(10)`. La normalización/longitud exacta sigue pendiente de confirmación.
- No se volvió a ejecutar contra PostgreSQL 16 la prueba de extremo a extremo reportada para la versión previa a estos cambios.

## Hallazgo posterior: exponente numérico extremo

Copilot identificó que `1E+2147483647` podía superar incorrectamente `@Digits` por el desbordamiento de la cuenta entera basada en `int`. Se sustituyó esa validación para `saldoDisponible`, `valorEmbargos`, `valorMatricula` y `montoSolicitado` por una comprobación estructural de escala y precisión; `precision - scale` se calcula después de ensanchar a `long`, antes de guardar. El dominio RPG no se modificó.

La regresión HTTP envía exactamente `1E+2147483647` en cada uno de los cuatro campos. En todos los casos verifica `400 ENTRADA_INVALIDA` y que no aumenta el número de simulaciones persistidas para la solicitud. La ejecución final de `mvn -B -f service/pom.xml verify` terminó `BUILD SUCCESS` con 17 pruebas; la prueba dorada volvió a comparar **200/200**, sin diferencias.

Esta regresión de API se ejecutó con H2 en modo PostgreSQL; no se volvió a ejecutar contra PostgreSQL 16 real después de este cambio. Las confirmaciones previas de Copilot y de la prueba manual POST/GET siguen registradas como evidencia anterior, no como prueba de esta corrección.

## Validación independiente definitiva

GitHub Copilot realizó una validación independiente
sobre la implementación posterior a la corrección
del exponente numérico extremo.

La revisión utilizó una copia temporal del servicio
y un contenedor PostgreSQL 16 real, sin modificar
los archivos productivos del repositorio.

| Validación | Resultado |
| --- | --- |
| Maven verify | BUILD SUCCESS |
| Pruebas automatizadas | 17/17 |
| Casos dorados del dominio | 200/200 |
| Casos dorados mediante POST y GET | 200/200 |
| Diferencias funcionales | 0 |
| Paridad funcional | 100 % |
| Revisión independiente | APPROVE |

### Regresión de magnitudes numéricas extremas

Se ejecutaron solicitudes con el valor extremo
1E+2147483647 sobre los cuatro campos numéricos.

| Campo | Respuesta HTTP | Persistencia |
| --- | --- | --- |
| saldoDisponible | 400 ENTRADA_INVALIDA | Sin registros |
| valorEmbargos | 400 ENTRADA_INVALIDA | Sin registros |
| valorMatricula | 400 ENTRADA_INVALIDA | Sin registros |
| montoSolicitado | 400 ENTRADA_INVALIDA | Sin registros |

En todos los casos se comprobó que no aumentó el
número de registros persistidos en PostgreSQL.

La corrección no modificó el dominio RPG ni alteró
los resultados de los 200 casos dorados.

La suite automatizada de Maven utiliza H2 para sus
pruebas de integración; adicionalmente, la revisión
independiente comprobó el comportamiento contra
PostgreSQL 16 real.

Las decisiones pendientes de negocio permanecen
documentadas y no se consideran resueltas por
esta validación técnica.
