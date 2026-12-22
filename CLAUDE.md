# CLAUDE.md — pruebaTecnicaCIS

> Generado el 22/12/2026 · Última sincronización de stacks: 22/12/2026
> Protección S.A. — Equipo de Tecnología

<!-- stacks: Java / Spring Boot | ✓ importados: ninguno | ✗ faltantes en disco: ~/.claude/stacks/backend/java/ -->
<!-- ~/.claude/stacks/backend/context.md no se importa: describe Spring Boot 2.7, WebFlux, javax.* y SNS/SQS; este proyecto usa Spring Boot 3.3 y Spring MVC. -->

## Contexto del proyecto

Prueba técnica CIS: migrar el programa RPG IV `RETCES01` (simulación de retiro parcial de
cesantías) a un microservicio Spring Boot con paridad funcional demostrada. Las reglas y los
datos son ficticios.

- `legacy/`: programa RPG y archivo físico `RETCESPF`.
- `docs/reglas-negocio.md`: documento funcional de 2016; contradice al código en varios puntos.
- `golden/casos.csv`: 200 casos con la salida actual del legado. No se modifica.
- `README.md`: retos, entregables y reglas de la prueba.
- `spec/spec.md`: reglas vigentes. El servicio replica el legado, incluidos sus defectos.
- `reports/paridad.md`: resultado de paridad y deuda técnica. Un defecto nuevo del legado se agrega
  ahí; no se corrige en el código sin aprobación.

## Arquitectura

Clean Architecture con CQRS en un solo módulo Maven (`service/`). Paquete base:
`co.com.proteccion.cis.retiros`.

- `domain`: reglas puras en Java (`model`) y puertos (`port`), sin Spring ni JDBC.
- `application`: handlers de comando (`command`) y de consulta (`query`). Solo usa `domain`.
- `infrastructure`: controladores REST (`web`), persistencia JDBC (`persistence`) y configuración.

Reglas:

- Las dependencias apuntan hacia adentro. `domain` y `application` nunca importan `infrastructure`.
- Un comando cambia estado y devuelve solo el identificador. Una consulta no escribe nada, ni auditoría.
- Cada regla de negocio (`RN-xx`) vive en su propia clase o método del dominio, para cambiarla sin tocar
  las demás. Los controladores y repositorios no contienen reglas.
- Las dependencias se inyectan por constructor. El dominio depende de interfaces, no de implementaciones.

API REST síncrona:

- Comando: `POST /api/v1/retiros-parciales/simulaciones`
- Consulta: `GET /api/v1/retiros-parciales/simulaciones/{id}`

Persistencia: PostgreSQL 16 (`docker-compose.yml`) con migraciones Flyway en
`service/src/main/resources/db/migration/`.

## Convenciones locales

- Java 21, Spring Boot 3.3.5 (`jakarta.*`), Maven 3.9+, Spring MVC y Spring JDBC. Sin Lombok ni JPA.
- Dinero siempre en `BigDecimal`, comparado con `compareTo`; nunca `double` ni `float`.
- Nombres del dominio en español, iguales a los de `spec/spec.md`. Los comentarios explican el porqué.
- Pruebas con JUnit 5, patrón AAA y H2 (`application-test.yml`); cobertura con JaCoCo.
- Migraciones nuevas desde `V3__`: el pull request abierto ya usa `V2__`.
- CI en GitHub Actions: `mvn -B verify` y gitleaks.
- Commits pequeños con prefijo de reto: `R1:`, `R2:`, `R3:`, `R4:`.
- Toda corrección manual al código se registra en `AI_LOG.md`.

## Prohibiciones de seguridad

- Secretos en el repositorio. Las credenciales locales van en `.env`, que no se versiona ni se lee.
- SQL armado con texto externo. Siempre parámetros; los campos de orden, desde una lista permitida.
- Datos personales, cuerpos de solicitud completos o secretos en logs, errores o URL.
- Mensajes de error con trazas o detalles internos. Al cliente va un texto genérico y un id de correlación.
- Datos reales de afiliados. Solo los sintéticos de este repositorio.
- Modificar `golden/`, desactivar pruebas o relajar una comparación para que el pipeline pase.
- Cerrar o fusionar el pull request `feature/auditoria-simulaciones`: solo se revisa.

## Comandos

Requieren Java 21 y Maven 3.9+ en la terminal.

```bash
docker compose up -d                                   # PostgreSQL local
mvn -B -f service/pom.xml verify                       # compila y ejecuta todas las pruebas
mvn -B -f service/pom.xml test -Dtest=NombreDeLaPrueba # una sola prueba
node --test .claude/hooks/validar-commit.test.mjs      # pruebas del hook
git config core.hooksPath .githooks                    # activa el hook en Git, una vez por clon
```

## Arnés de agentes

| Pieza | Para qué |
| --- | --- |
| `/migrar <regla o cambio>` | Encadena especificación, generación con pruebas y revisión |
| Skill `paridad-rpg` | Extraer reglas de un RPG y verificar paridad contra casos dorados |
| Subagente `revisor-seguridad` | Revisión OWASP con criterios de rechazo; no modifica archivos |
| Hook `validar-commit` | Bloquea commits con secretos, `.env` o cambios en `golden/` |

## Un cambio está terminado cuando

1. Su regla está en `spec/spec.md` con criterio de aceptación.
2. Tiene pruebas y `mvn -B verify` pasa.
3. La paridad se ejecutó si tocó el dominio, y `reports/paridad.md` tiene el resultado real.
4. `revisor-seguridad` no deja criterios de rechazo abiertos.
