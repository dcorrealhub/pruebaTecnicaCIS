# CLAUDE.md — pruebaTecnicaCIS

> Generado el 22/12/2026 · Última sincronización de stacks: 22/12/2026
> Protección S.A. — Equipo de Tecnología

<!-- stacks: backend-java (Spring Boot 3 / Java 21) | ✗ faltante en disco (~/.claude/stacks/backend/java/*.md no encontrado) -->

## Contexto del proyecto

Prueba técnica del CIS (Centro de Ingeniería de Software) de Protección: modernizar `RETCES01`,
un programa RPG IV (AS400) que simula el **retiro parcial de cesantías**, a un microservicio
Spring Boot con paridad funcional demostrada contra 200 casos dorados (`golden/casos.csv`).

Todo el dominio, datos y reglas de negocio son **ficticios** (no reflejan normativa real de
cesantías). El flujo de trabajo es dirigido por el desarrollador y ejecutado por agentes de IA:
especificación (`spec/spec.md`), arnés de agentes (`.claude/`), construcción (`service/`) y
revisión de PR, en bloques de tiempo documentados en el [README](README.md).

Fuentes de reglas de negocio, en orden de autoridad ante contradicciones:
1. `legacy/RETCES01.rpgle` — comportamiento real actual (fuente de verdad para paridad).
2. `golden/casos.csv` — evidencia empírica de 200 casos entrada/salida del legado.
3. `docs/reglas-negocio.md` — documento funcional de 2016, puede estar desactualizado
   (ej. motivo `CA`/Calamidad doméstica aparece "en evaluación" en el documento pero el
   código no lo tiene activado — ver comentario `JPM 20/11/2017: PENDIENTE CONCEPTO JURIDICA`).

## Arquitectura

Clean Architecture + CQRS sobre Spring Boot 3 / Java 21, estructura ya presente en
`service/src/main/java/co/com/proteccion/cis/retiros/`:

```
domain/model      → entidades, value objects y reglas, sin dependencias de framework
domain/port        → interfaces que el dominio necesita (repositorio, calendario festivos, etc.)
application/command → lado de escritura (CQRS): comandos y handlers
application/query   → lado de lectura (CQRS): consultas y handlers
infrastructure/persistence → adaptadores de salida (PostgreSQL)
infrastructure/web          → adaptadores de entrada (controladores REST, DTOs, manejo de errores)
```

API objetivo: `POST /api/v1/retiros-parciales/simulaciones` (comando) y
`GET /api/v1/retiros-parciales/simulaciones/{id}` (consulta), separados según CQRS.

El dominio no debe importar clases de Spring, JDBC ni ninguna librería externa — eso vive
solo en `infrastructure/`.

## Convenciones locales

- **Runtime:** Java 21, Spring Boot 3.3.5, Maven (empaquetado por `spring-boot-maven-plugin`).
- **groupId corporativo:** `co.com.proteccion.cis` — artefacto `retiros-parciales`.
- **Persistencia:** PostgreSQL 16 (Docker Compose local) + Flyway (`db/migration/V1__...`).
  Tests usan H2 en memoria (`spring-boot-starter-test`, `h2`, perfil `application-test.yml`).
- **Cobertura:** JaCoCo configurado en fase `verify` (`service/pom.xml`).
- **Validación de entrada:** `spring-boot-starter-validation`.
- **CI:** `.github/workflows/ci.yml` — build, pruebas, detección de secretos con `gitleaks`.
- **Secretos:** nunca en el repo; configuración local vía `.env` (no versionado, ver `.env.example`).
- **Paridad:** toda implementación de reglas de negocio debe verificarse contra los 200 casos
  de `golden/casos.csv`; diferencias no resueltas van documentadas en `reports/paridad.md`.
- Commits con prefijo de reto (`R1:`, `R2:`, `R3:`, `R4:`) según la agenda del README.

<!-- Faltante en disco: ~/.claude/stacks/backend/java/*.md — crear si se necesita contexto adicional de convenciones Java corporativas -->
