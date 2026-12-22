---
name: paridad-golden
description: Verifica la paridad funcional de una migración RPG/COBOL → Java contra un archivo de casos dorados (CSV con entradas y salidas esperadas del legado) y genera reports/paridad.md con cada diferencia clasificada. Úsala al terminar o cambiar una regla migrada, o cuando pidan "verificar paridad", "comparar con el legado" o "reporte de paridad".
---

# Skill: verificación de paridad contra casos dorados

Sirve para cualquier migración de un programa legado (RPG, COBOL, CL) donde exista un archivo de casos
con la salida real del sistema actual. El objetivo **no** es llegar a 100% a cualquier costo: es que cada
diferencia sea intencional y esté explicada.

## Entradas que necesitas
1. Archivo de casos dorados (por ejemplo `golden/casos.csv`): columnas de entrada + columnas `esperado_*`.
2. La especificación con las decisiones que cambian el comportamiento del legado (por ejemplo `spec/spec.md`, sección de contradicciones).
3. El punto de entrada del dominio que calcula el resultado (sin HTTP ni base de datos).

## Procedimiento
1. **Lee el encabezado del CSV** y mapea cada columna a un campo del comando de dominio. Anota los tipos:
   montos con decimales → `BigDecimal`; campos vacíos en la salida (por ejemplo, la fecha en los rechazos) → `null`.
2. **Escribe o actualiza una prueba parametrizada** (`@ParameterizedTest` + `@CsvFileSource(resources=..., numLinesToSkip=1)`
   o lectura manual del archivo) que:
   - invoque el dominio directamente, con un reloj fijo y el calendario de festivos de prueba;
   - compare **cada campo** de salida por separado (código, monto, fecha);
   - acumule los resultados en vez de fallar en el primer caso.
3. **Clasifica cada diferencia** en una de estas categorías:
   | Categoría | Significado | ¿Falla la prueba? |
   |---|---|---|
   | `ACEPTADA` | Está en la lista de diferencias de la spec (con su id, por ejemplo C-01) | No |
   | `DEFECTO` | El código Java no cumple la spec | **Sí** |
   | `NUEVA` | Diferencia que la spec no explica | **Sí**: detente y analiza antes de tocar código |
   La lista de diferencias aceptadas se declara **explícitamente** en la prueba (id del caso → id de la contradicción).
   Nunca se acepta una diferencia por patrón genérico.
4. **Genera `reports/paridad.md`** con la plantilla de abajo. La prueba escribe el archivo; no se edita a mano.
5. **Ejecuta** `mvn -B verify` y confirma que la prueba de paridad pasa.
6. Si apareció una diferencia `NUEVA`:
   - reprodúcela con un caso unitario mínimo;
   - decide con la spec y el código legado si es un defecto de Java o un hallazgo sobre el legado;
   - si es un hallazgo, agrégalo a la spec (nueva C-xx) y al `AI_LOG.md` antes de aceptarla.

## Reglas
- **Prohibido** modificar el CSV de casos dorados para que coincida.
- **Prohibido** forzar la coincidencia con condiciones del tipo `if (caso == "C034")` en el código de producción.
- Las diferencias aceptadas se pueden revertir con configuración documentada en el ADR, no con cambios de código.
- Compara montos con `compareTo`, no con `equals`.

## Plantilla de `reports/paridad.md`
```markdown
# Reporte de paridad — <programa>
Generado: <fecha> · Casos: <N> · Coinciden: <X> (<pct>%) · Diferencias aceptadas: <A> · Defectos: <D> · Nuevas: <M>

## Resumen por código de resultado
| Código | Esperados | Coinciden |

## Diferencias aceptadas
| Caso | Campo | Legado | Java | Contradicción | Justificación |

## Defectos / diferencias nuevas
(debe estar vacío para aprobar)
```
