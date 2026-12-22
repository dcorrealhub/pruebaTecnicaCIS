# CLAUDE.md — Retiros parciales de cesantías (migración RETCES01)

Contexto para cualquier sesión de Claude Code en este repositorio. Léelo completo antes de actuar.

## Dominio
- Microservicio que **simula** el retiro parcial de cesantías. Moderniza el programa RPG `legacy/RETCES01.rpgle`.
- Datos y reglas **ficticios** (prueba técnica). Aun así, trátalos como datos financieros regulados (SFC).
- La **especificación vigente es `spec/spec.md`**: reglas RN-01..RN-10, códigos, casos borde y contradicciones C-01..C-06.
  Si el código y la spec no coinciden, **la spec manda**. Si la spec es ambigua, pregunta; no inventes reglas.
- Fuente de verdad del comportamiento: código RPG + `golden/casos.csv`, con dos correcciones deliberadas
  (ver `docs/adr/0001-fuente-de-verdad.md`): embargos > saldo → R03; festivos desde `docs/festivos-*.csv`.
- Códigos de resultado: `A00`, `A01`, `R01`, `R02`, `R03`, `R04`. R99 del legado = HTTP 404 en la consulta.

## Arquitectura (obligatoria)
Paquete base: `co.com.proteccion.cis.retiros`
```
domain/model        Entidades, value objects y reglas. Java puro: CERO imports de Spring, JDBC o Jackson.
domain/port         Interfaces que el dominio necesita (repositorio, calendario de festivos, reloj).
application/command Lado de escritura (CQRS): SimularRetiroCommand + handler.
application/query   Lado de lectura (CQRS): ConsultarSimulacionQuery + handler. Nunca escribe.
infrastructure/persistence  Adaptadores JDBC de los puertos (PostgreSQL + Flyway).
infrastructure/web          Controladores REST, DTOs, validación y manejo de errores (ProblemDetail).
```
- Dependencias solo hacia adentro: `infrastructure → application → domain`. El dominio no conoce a nadie.
- Un handler por caso de uso (SRP). Inyección por constructor. Nada de `@Autowired` en campos.
- El cálculo de la simulación vive en el dominio (`MotorSimulacion` o equivalente), no en handlers ni controladores.
- Endpoints: `POST /api/v1/retiros-parciales/simulaciones` (comando, 201) y
  `GET /api/v1/retiros-parciales/simulaciones/{id}` (consulta, 200/404).
- Rechazos de negocio (R0x) responden **201 con el código**, no 4xx. Solo una entrada mal formada da 400.

## Reglas de dinero y fechas
- Dinero **siempre `BigDecimal`**. Prohibido `double`/`float` para montos, en código, DTOs, SQL (`NUMERIC`, no `DOUBLE PRECISION`) y pruebas.
- Comparar con `compareTo`, nunca con `equals` ni `==`.
- Máximo a retirar: `(saldo − embargos) × 0.90` truncado con `setScale(0, RoundingMode.DOWN)` (C-02).
- Antigüedad de vivienda: meses de calendario `(añoRad−añoAfi)*12 + (mesRad−mesAfi)`, sin días (C-03).
- Fechas de negocio: `LocalDate`. La fecha actual sale de un `Clock` inyectado; nunca `LocalDate.now()` sin reloj.
- Festivos: puerto `CalendarioFestivos`; los datos vienen de la migración Flyway, no de una lista en el código.

## Convenciones
- Código, nombres y mensajes en español del dominio (`saldoDisponible`, `montoAprobado`), como en la spec.
- Java 21: `record` para comandos, consultas, DTOs y value objects.
- Migraciones Flyway nuevas: `V<n>__descripcion.sql`. Nunca edites una migración ya aplicada.
- Commits pequeños con prefijo del reto: `R1:`, `R2:`, `R3:`, `R4:`.
- Toda regla nueva o modificada lleva su prueba unitaria **antes** del código (TDD), con el id de la regla en el nombre:
  `rn05_viviendaConOnceMesesRechazaR02()`.

## Pruebas
- Unitarias de dominio: sin Spring, rápidas, cubren cada RN y cada CB de la spec.
- Paridad: `GoldenParityTest` lee los 200 casos de `golden/casos.csv` y genera `reports/paridad.md`.
  Las únicas diferencias aceptadas son las de C-01 y C-04; cualquier otra diferencia hace fallar la prueba.
- Integración: perfil `test` con H2 en modo PostgreSQL.
- Antes de decir "listo": `cd service && mvn -B verify` en verde. Nunca uses `@Disabled` para que pase el pipeline.

## Seguridad (prohibiciones)
- **Nunca** credenciales, URLs internas o tokens en el repositorio. Configuración por variables de entorno (`.env.example`).
- **Nunca** leas, crees ni modifiques `.env`.
- SQL **solo parametrizado** (`?` o `:param`). Prohibido concatenar entradas en SQL, incluido `ORDER BY`
  (usa una lista blanca de columnas).
- Nunca registres en logs documentos de identidad, saldos, montos ni request bodies completos. Loguea ids técnicos.
- Valida toda entrada con Bean Validation en el borde (DTO) y las invariantes en el dominio.
- No expongas trazas ni mensajes internos al cliente: `@RestControllerAdvice` + `ProblemDetail`.
- No agregues dependencias sin justificarlo en `AI_LOG.md`.

## Archivos que NO se tocan
- `legacy/**`, `golden/**`, `docs/festivos-*.csv`, `docs/reglas-negocio.md`: son la evidencia. Solo lectura.
  (Lo bloquea un hook; si necesitas cambiarlos, detente y pregunta.)

## Arnés disponible
- Skill `paridad-golden`: verifica la paridad contra casos dorados y redacta el reporte.
- Subagente `revisor-seguridad`: revisión con criterios de rechazo (OWASP, datos y dinero). Úsalo antes de cada commit de código.
- Comando `/implementar-regla <RN-xx>`: spec → prueba → código → verify → paridad → revisión.
- Hooks: bloquean `git commit` con secretos o pruebas en rojo, y bloquean ediciones a la evidencia.

## Cómo trabajar
1. Lee la sección de la spec que aplica. Si encuentras una contradicción nueva, agrégala a la spec antes de codificar.
2. Propón el plan en pasos cortos y espera confirmación si el cambio toca más de 3 archivos.
3. Registra en `AI_LOG.md` cualquier decisión relevante o cualquier propuesta que se haya rechazado.
