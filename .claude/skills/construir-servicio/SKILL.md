---
name: construir-servicio
description: Construye o cambia el microservicio Java a partir de una especificación aprobada, por capas y con pruebas primero. Úsala al implementar reglas RN, endpoints o persistencia de un programa RPG migrado.
---

# Construir el servicio desde la especificación

Requiere `spec/spec.md` aprobada. Si una regla no está ahí, detente y pregunta. Las capas, convenciones y prohibiciones están en `CLAUDE.md`.

## Orden de trabajo

Una capa a la vez, con sus pruebas en verde antes de seguir.

1. **Dominio.** Primero la prueba de cada regla, luego el código mínimo.
2. **Paridad.** Conecta los casos dorados al dominio con la skill `verificar-paridad`. Los puertos que el cálculo necesita, como el calendario, usan aquí su adaptador real y no un simulacro. No sigas con diferencias sin explicar.
3. **Migración Flyway.** Tipos exactos, `NOT NULL` y `CHECK` para lo que nunca debe ocurrir. Revisa que el número no lo use otra rama abierta.
4. **Persistencia.** Adaptador JDBC parametrizado que implementa el puerto.
5. **Aplicación.** Un handler de comando y uno de consulta.
6. **Web.** DTO de entrada y salida, validación y un único manejador de errores.

## Equivalencias de RPG a Java

| RPG | Java |
| --- | --- |
| `packed(p:s)` | `BigDecimal` con escala `s`; validar que quepa en `p` dígitos |
| Asignación sin half-adjust | `setScale(s, RoundingMode.DOWN)` |
| Asignación con `eval(h)` | `setScale(s, RoundingMode.HALF_UP)` |
| `date` ISO | `LocalDate` |
| `%subdt(f : *months)` | `getMonthValue()`; no usar `ChronoUnit.MONTHS`, que sí mira el día |
| `%diff(a : b : *days)` | `ChronoUnit.DAYS.between(b, a)` |
| Tabla `**CTDATA` | Un puerto con su adaptador |
| `chain` y `%found` | `Optional` en el puerto |
| Fecha `0001-01-01` como vacío | `null` o `Optional`, nunca la fecha ficticia |

## Defectos del legado

Se replican si el ADR lo decide así. Cada uno queda en un solo método, con un comentario que cite la regla y el ADR, y con una prueba que lo nombre.

## Antes de terminar

- `mvn -B -f service/pom.xml verify` en verde.
- Cada `RN` y `AC` tocado tiene una prueba que lo cita.
- Cambia a propósito una comparación de borde y confirma que una prueba falla. Después restáurala.
- Informa qué cambió, cómo se verificó y qué queda sin verificar.
