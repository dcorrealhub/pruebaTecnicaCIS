# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Contexto

Prueba técnica CIS (Protección): migrar `legacy/RETCES01.rpgle` (RPG IV, simulación de retiro parcial de cesantías) a un microservicio Spring Boot 3.3 / Java 21 con **paridad funcional demostrada**. Datos sintéticos. El README define retos R1–R4 y entregables; las prioridades de trabajo son R2 (arnés) → R1 (spec) → R3 (servicio + paridad) → R4 (revisión del PR) → defensa.

## Reglas no negociables

- **El código de producción y de pruebas lo escribe Claude Code** (subagentes incluidos). Toda edición manual de código se registra en `AI_LOG.md` con el motivo. Prompts, specs y configuración de agentes sí pueden editarse a mano.
- **Commits pequeños con prefijo de reto**: `R1:`, `R2:`, `R3:`, `R4:`. Trabajo en la rama `candidato/alejandro-gomez`; `main` no se toca. Haz `git add` en una llamada aparte del `git commit` (el hook valida lo ya stageado). No hacer push sin confirmación del usuario.
- **Solo datos sintéticos del repo.** Sin ayuda de terceros ni configuraciones ajenas: el arnés (`.claude/`) es propio.
- Una diferencia de paridad bien explicada vale más que una coincidencia forzada: no ajustes código para "pasar" un caso sin entender la causa.

## Seguridad (prohibiciones)

- Cero secretos en el repo: credenciales solo por variables de entorno (`.env.example` lista los nombres; `.env` nunca se versiona). Nada de URLs/usuarios internos reales en `application*.yml`.
- SQL siempre parametrizado (`?` / `NamedParameterJdbcTemplate`); jamás concatenar entradas en SQL, ni en `ORDER BY` (usar lista blanca).
- Sin PII (documento, nombre, saldos) en logs ni en mensajes de error; respuestas con DTO, no con el modelo de dominio.
- Validar toda entrada del endpoint (Bean Validation); errores sin stack trace.
- No usar `--no-verify`, no desactivar hooks, no silenciar pruebas (`@Disabled`) para pasar el pipeline.
- Migraciones Flyway: nunca editar una versión ya aplicada; crear `V2__…`, `V3__…`.

## Comandos

```bash
cp .env.example .env && docker compose up -d   # PostgreSQL 16 local
cd service && mvn -B verify                    # build + pruebas + JaCoCo (igual que el CI)
cd service && mvn -B test -Dtest=Clase#metodo  # una prueba
cd service && mvn spring-boot:run              # requiere DB_URL, DB_USER, DB_PASSWORD
python3 .claude/skills/paridad-rpg-java/paridad.py --golden golden/casos.csv --actual <csv>  # → reports/paridad-auto.md
```

Las pruebas usan H2 en modo PostgreSQL (`application-test.yml`): no necesitan Docker. CI: gitleaks (todo el historial) + `mvn -B verify`. Sin linter.

## Arquitectura

Paquete base `co.com.proteccion.cis.retiros`:
`domain/model`, `domain/port`, `application/command`, `application/query`, `infrastructure/{persistence,web,calendario,config}`.

- **Dominio puro**: sin imports de Spring, JDBC, Jackson ni jakarta. Reglas del legado como lógica de dominio testeable sin framework.
- **CQRS**: `POST /api/v1/retiros-parciales/simulaciones` (command) y `GET /api/v1/retiros-parciales/simulaciones/{id}` (query), con handlers y modelos separados. Una query nunca escribe.
- **Puertos y adaptadores**: los handlers dependen de interfaces en `domain/port`; JDBC las implementa en `infrastructure/persistence`. Controllers solo traducen HTTP ↔ command/query.
- **SOLID**: una responsabilidad por clase; inyección por constructor; sin lógica de negocio en controllers.
- Persistencia JDBC + Flyway (`db/migration`; `V2__simulacion.sql` crea la tabla; no se guardan saldo ni embargos). Sin JPA.
- Dinero: `BigDecimal` (nunca `double`/`float`), columnas `NUMERIC`.

## Convenciones

- Código y nombres de clases/métodos en español del dominio (`Simulacion`, `MotivoRetiro`) coherentes con el legado; códigos de resultado exactos: `A00 A01 R01 R02 R03 R04 R99`.
- Pruebas JUnit 5 junto al código; una prueba de paridad que recorra los 200 casos de `golden/casos.csv` y reporte coincidencias.
- Fechas `LocalDate` (ISO); festivos desde `docs/festivos-colombia-2025-2027.csv` (el RPG solo trae 2023–2024).

## Dominio: el legado y sus fuentes en conflicto

Contrastar y documentar quién manda en `spec/spec.md` (R1):
- `legacy/RETCES01.rpgle`: comportamiento real.
- `docs/reglas-negocio.md`: v1.3 de 2016, incompleto (no menciona R04/R99 ni `%abs`).
- `golden/casos.csv`: salida real del legado; es el árbitro de la paridad.

Rarezas a decidir explícitamente (no "corregir" en silencio):
- `%abs(saldo − embargos)`: con embargos > saldo el neto es positivo. **Confirmado por el golden** (C034, C061, C170 → A00). R03 solo si son exactamente iguales y no hay caso golden.
- Orden de validación: R04 (monto ≤ 0) → R01 (motivo ≠ VI/ED; CA/SA/VJ/XX → R01, **confirmado**) → R03 → R02 (solo VI) → tope.
- Antigüedad VI: meses por año/mes (ignora el día), mínimo 12.
- Máximo = neto × 0.90 en `packed(13:0)`: **trunca** (confirmado: redondear falla 21 casos; el doc dice "redondea"). ED se topa además por `valor_matricula`.
- Fecha de valoración: día de radicación > 25 → siguiente día hábil. **El golden no salta festivos 2025+** (la tabla del RPG termina en 2024): saltarlos da 5 diferencias (C024, C030, C080, C109, C115); **decisión tomada (P1): se saltan festivos** con `docs/festivos-colombia-2025-2027.csv` y esas 5 diferencias se documentan en `reports/paridad.md`; la prueba de paridad las lista explícitamente como conocidas. En rechazos el golden deja la fecha vacía (el RPG guarda `0001-01-01`).
- Sin cobertura en el golden: R03 y R99 → pruebas propias.

## Flujo de trabajo con agentes (Opus dirige)

Opus planifica, decide arquitectura, revisa y resuelve bloqueos complejos; no hace exploración masiva ni trabajo mecánico. Delega con `Agent` indicando siempre `model`:

| Agente | Modelo | Uso |
| --- | --- | --- |
| `explorador` | haiku | Búsquedas, lectura de docs, resúmenes (solo lectura) |
| `implementador` | sonnet | Lógica, endpoints, scripts, pruebas, bugs acotados |
| `verificador` | haiku | `mvn -B verify` y paridad, resume fallos |
| `revisor` | sonnet | Revisión de diff: arquitectura, paridad, OWASP; APPROVE / REQUEST CHANGES |

Comando `/migrar <spec|generar|revisar|todo> <tarea>`: spec (`spec/spec.md`) → generación (`service/`) → revisión. Cada fase deja artefactos en disco y es reanudable. Si es grande o ambiguo, mostrar el plan al usuario antes de ejecutar. Opus revisa solo los diffs críticos y decide las diferencias de paridad (¿bug de migración o bug heredado a replicar?).

## Arnés `.claude/`

- Hook `pre-commit-guard.sh`: bloquea `--no-verify`, commits sin prefijo `R1:`–`R4:`, secretos en el diff staged y `.env`.
- Hook `save-transcript.sh` (SessionEnd): copia la transcripción a `sessions/`. Revísala antes de hacer push (contiene rutas y datos de sesión).
- Skill `paridad-rpg-java`: comparación contra golden y checklist de rarezas RPG. `reports/paridad.md` se redacta a mano con el reporte auto.

## Entregables

`spec/spec.md` (+ ADR en `docs/adr/` si aplica), `CLAUDE.md` y `.claude/`, `service/` con pipeline verde, `reports/paridad.md`, `reviews/pr-auditoria.md` (PR `feature/auditoria-simulaciones`), `AI_LOG.md`, transcripciones en `sessions/`. Graphify (`graphify-out/`) se usó solo como lectura y está en `.gitignore`.

## Estado

- **Hecho:** R1, R2 y R3 (69 pruebas; paridad 200/200 en código y monto, 195/200 en fecha con 5 diferencias explicadas en `reports/paridad.md`).
- **Calendario:** si el año no está en el CSV, el servicio responde 422 y no calcula (R-11). Para añadir años hay que actualizar `docs/` y la copia de `service/src/main/resources/`; una prueba exige que sean idénticas.
- **R4:** decisión en `reviews/pr-auditoria.md`; `reviews/pr-comentarios.json` es la revisión lista para la API de GitHub (PR #1).
- **Pendiente:** publicar esa revisión en GitHub, revisar la transcripción de cada sesión antes del push y decidir cómo se entrega (sin push aún).
- **Entorno local:** requiere JDK 21 y Maven 3.9; el hook `save-transcript.sh` sanea las transcripciones con `sanear.py`.
