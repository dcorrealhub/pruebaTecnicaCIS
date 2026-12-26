---
name: paridad-rpg
description: Método para migrar un programa RPG (AS/400) a Java con paridad demostrada contra casos dorados. Úsala para extraer reglas de un .rpgle, contrastarlas con su documentación, escribir pruebas de paridad o explicar diferencias entre el legado y el servicio nuevo.
---

# Paridad RPG a Java

Sirve para cualquier programa RPG que tenga casos dorados: entradas con la salida que produce hoy el legado. Los nombres de este repositorio aparecen solo como ejemplo.

## 1. Extraer las reglas

Lee el programa completo y el archivo físico (`.dds`) antes de escribir nada. Numera cada regla y anota la línea que la respalda. Busca estas trampas, que se pierden en una traducción línea a línea:

| En RPG | Qué hace | En Java |
| --- | --- | --- |
| `eval` a `packed(n:0)` | Trunca los decimales sin avisar; solo redondea con `eval(h)` | `setScale(0, RoundingMode.DOWN)` o `HALF_UP`, explícito |
| `packed(n:d)` | Decimal exacto con límite de dígitos | `BigDecimal` creado desde texto; nunca `double` |
| `%abs`, `monitor` | A veces tapan un error en vez de expresar una regla | Averigua por qué se agregó antes de copiarlo |
| `%diff`, `%subdt` | Cuentan meses completos o solo comparan partes de la fecha | Decide cuál usa el programa y prueba el día anterior y el exacto |
| `**CTDATA`, `dim(n)` | Datos compilados que pueden estar vencidos | Datos externos detrás de un puerto, con error explícito si faltan |
| `*loval`, `0001-01-01` | "Sin fecha" | `null` |
| `leavesr`, orden de los `if` | Decide qué rechazo gana | Conserva el orden y pruébalo |
| Subrutinas sin `exsr`, comentarios "NO ACTIVAR" | Código muerto | No lo migres; decláralo en la spec |

Cuenta lo que cargas: si el programa declara `dim(36)`, exige 36 fechas. Una tabla leída a medias puede dar paridad completa por casualidad.

## 2. Contrastar las fuentes

Compara el código, el documento funcional y los casos dorados. Por cada contradicción registra qué dice cada fuente, **qué casos dorados cambia** y cuál manda. Los casos dorados dicen qué hace el legado, no qué debería hacer.

Si no hay evidencia de que algo sea un defecto, conserva el legado y pregunta. Apartarse del legado lo decide una persona, no el agente.

## 3. Buscar lo que los casos dorados no prueban

Para cada regla pregunta: "si la programo mal, ¿falla algún caso?". Si ninguno falla, los casos dorados no la prueban.

**Escribe una prueba unitaria por cada caso borde sin cubrir**, con valores justo antes, en y después del límite. En este repositorio son las filas marcadas "No" en la sección 6 de `spec/spec.md`. Un 100% de paridad no las reemplaza.

## 4. Declarar las diferencias

Cada diferencia intencional va en un solo archivo CSV con el valor nuevo exacto y su causa. Aquí es `spec/diferencias-aceptadas.csv`:

```
caso_id,codigo,monto_aprobado,fecha_valoracion,causa
C034,R03,0,,X1: embargo mayor que el saldo
```

Lo leen la prueba de paridad y el comparador; no copies la lista en el código. Agregar una fila para que pase una prueba es ocultar un defecto: primero cambia la spec, con aprobación de una persona.

## 5. Medir

La prueba de paridad ejecuta todos los casos contra el dominio real y escribe `service/target/paridad/obtenidos.csv` con las columnas `caso_id,codigo,monto_aprobado,fecha_valoracion`. Una fecha nula se escribe vacía. Luego:

```
java .claude/skills/paridad-rpg/CompararParidad.java golden/casos.csv service/target/paridad/obtenidos.csv spec/diferencias-aceptadas.csv
```

El comparador exige que cada caso dé el valor del legado o el declarado. Falla si:

- aparece una diferencia no declarada;
- una diferencia declarada desaparece o cambia;
- falta, sobra o se repite un caso.

En otro programa funciona igual si los casos dorados nombran las salidas del legado `esperado_X` y el archivo obtenido las nombra `X`.

La prueba de paridad del servicio aplica el mismo criterio, para que `mvn test` y el hook de commit la exijan.

## 6. Informar

Reporta el total, las coincidencias, las diferencias declaradas y las no explicadas, con la salida real del comparador. Di también qué quedó sin probar. Nunca:

- edites los casos dorados ni el programa legado;
- cambies el comportamiento solo para coincidir con un defecto ya corregido en la spec;
- informes un número que no salió de una ejecución de esta sesión.
