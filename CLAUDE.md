# CLAUDE.md — Retiro parcial de cesantías (modernización de RETCES01)

## Qué es esto

Migración del programa RPG IV `RETCES01` (AS400) a un microservicio Spring Boot con paridad funcional
demostrada. Todo el contenido es ficticio y los datos son sintéticos.

- `POST /api/v1/retiros-parciales/simulaciones` — comando: simula y persiste.
- `GET /api/v1/retiros-parciales/simulaciones/{id}` — consulta.

| Ruta | Contenido | Se modifica |
| --- | --- | --- |
| `spec/spec.md` | Reglas, decisiones y criterios de aceptación. **Es la fuente de verdad** | Solo si se pide |
| `legacy/` | Fuente RPG y DDS | No |
| `golden/casos.csv` | 200 casos con la salida actual del legado | No |
| `docs/` | Documento funcional (incompleto), festivos 2025-2027, ADR en `docs/adr/` | Solo `docs/adr/` |
| `service/` | Microservicio Maven | Sí |
| `reports/`, `reviews/` | Reporte de paridad y revisión del PR | Sí |

Si el código, el documento y el golden se contradicen, aplica la decisión D-xx de la spec §3. Si el caso
no está decidido, pregunta; no lo resuelvas por tu cuenta.

## Dominio

Reglas que parecen errores pero son intencionales. No las "arregles":

- Orden de evaluación: `R04` (monto ≤ 0) → `R01` (motivo) → `R03` (saldo neto) → `R02` (antigüedad).
- Motivos válidos: `VI` y `ED`, sensibles a mayúsculas. `CA` se rechaza con `R01`.
- Máximo retirable = neto × 0,90 **truncado**, nunca redondeado.
- Antigüedad (solo `VI`): se calcula con año y mes; el día se ignora. `ED` no la exige.
- Una aprobación con monto 0 es `A01`.
- Corte: hasta el día 25 se valora el mismo día, aunque no sea hábil. Desde el 26, siguiente día hábil.
- En rechazos el monto es 0 y la fecha de valoración es nula.
- `R99` solo aplica a la consulta de un identificador inexistente (`404`).

## Modos objetivo y legado

| | Objetivo (producción) | Legado (solo paridad) |
| --- | --- | --- |
| Embargos ≥ saldo | `R03` | `abs(saldo − embargos)`; `R03` solo si es 0 |
| Festivos que reconoce | 2023-2024 del programa + CSV 2025-2027 | Solo 2023-2024 del programa |
| Años sin festivos cargados | Fuera de 2023-2027: error explícito | Antes de 2023 y desde 2025: salta solo fines de semana |
| Golden esperado | 191/200 | 200/200 |

- Los modos difieren **solo** en la política de saldo neto y en el calendario.
- Las implementaciones del modo legado viven en `src/test/java`. No existe propiedad, perfil, variable de
  entorno ni parámetro de API que lo active en el servicio: aprueba retiros sobre dinero embargado.
- Las 9 diferencias del modo objetivo son C024, C030, C034, C061, C080, C109, C115, C170 y C188. La prueba
  de paridad falla si la lista cambia.
- `reports/paridad.md` lo genera esa prueba con `mvn -B verify` en `service/target/` y falla si el versionado
  difiere, indicando el comando para copiarlo. Debe hallar el golden sin depender de la carpeta de ejecución.

## Arquitectura

Paquete base `co.com.proteccion.cis.retiros`:

| Paquete | Responsabilidad | Puede depender de |
| --- | --- | --- |
| `domain.model` | Entidades, objetos de valor, reglas de cálculo | Solo el JDK |
| `domain.port` | Interfaces: repositorio, calendario, política de saldo neto | `domain.model` |
| `application.command` | Caso de uso de simulación | `domain` |
| `application.query` | Caso de uso de consulta | `domain` |
| `infrastructure.persistence` | Adaptadores JDBC y calendario | `domain` |
| `infrastructure.web` | Controladores, DTO, validación y errores | `application`, `domain.model` |

- **Clean Architecture:** `domain` y `application` no importan Spring, Jakarta, JDBC ni Jackson. Los casos
  de uso se registran como beans desde una clase de configuración en `infrastructure`.
- **CQRS:** el comando y la consulta no comparten handler ni modelo de respuesta. La consulta no escribe.
- **SOLID:** una responsabilidad por clase; lo que varía entre modos es un puerto, no un `if` sobre un
  indicador; inyección por constructor y campos `final`.
- Las reglas de negocio no van en controladores ni en repositorios.

## Convenciones

- Java 21, Spring Boot 3.3.5, Maven. Sin Lombok. Pregunta antes de agregar una dependencia.
- Dinero con `BigDecimal` y `RoundingMode.DOWN`; nunca `double` ni `float`.
- `record` para DTO y objetos de valor; inmutabilidad por defecto. Fechas con `LocalDate`.
- Nombres de dominio en español (`Simulacion`, `montoAprobado`); sufijos técnicos habituales
  (`Controller`, `Repository`, `Handler`).
- Constantes con nombre para porcentaje, día de corte y antigüedad mínima.
- Persistencia con JDBC y parámetros enlazados. Cambios de esquema en migraciones Flyway nuevas
  (`V2__` en adelante); nunca editar una ya aplicada.
- Pruebas con JUnit 5 y AssertJ, patrón AAA, nombre que describa escenario y resultado. H2 en el perfil
  `test`. Sin `sleep` y sin depender del orden. Los casos borde de la spec §6 sin golden llevan prueba propia.

## Prohibiciones de seguridad

- **Secretos:** ninguno en código, configuración, pruebas o commits, ni como valor por defecto de una
  variable. Las credenciales llegan por variables de entorno. No leas ni imprimas `.env`.
- **Logs:** nunca `saldoDisponible`, `valorEmbargos`, `valorMatricula`, `montoSolicitado`, `montoAprobado`
  ni el cuerpo de la petición. Registra identificador de simulación y código de resultado.
- **Datos:** nada de datos reales ni personales (nombres, documentos, cuentas) en código, pruebas o
  ejemplos. No agregues campos de identificación del afiliado.
- **Entradas:** validar en `infrastructure.web`. Negativos en saldo, embargos o matrícula dan `400`.
  `montoSolicitado` ≤ 0 da `R04` y un motivo desconocido da `R01`, no `400`.
- **Respuestas:** errores genéricos, sin trazas, SQL ni el valor recibido.
- **SQL:** nunca concatenar entradas.
- **Actuator:** no exponer endpoints adicionales a los ya configurados.
- **Pruebas:** no edites el golden, no desactives pruebas ni relajes aserciones para que pasen.

## Comandos y flujo de trabajo

```bash
docker compose up -d                 # PostgreSQL local
cd service && mvn -B verify          # requiere JAVA_HOME apuntando a un JDK 21
```

- Commits pequeños con prefijo del reto (`R1:` a `R4:`), en `candidato/Alejandro-Orrego-Roldan`.
  Sin push ni merge hasta que se pida.
- El código de producción y de pruebas lo escribe el agente. Toda corrección manual se anota en `AI_LOG.md`.

## Terminado significa

- Paridad demostrada en ambos modos, con las 9 diferencias explicadas en `reports/paridad.md`.
- `mvn -B verify` en verde y pipeline en verde.
