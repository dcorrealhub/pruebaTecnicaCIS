---
name: paridad-rpg
description: Verifica que un servicio Java conserve el comportamiento de un programa RPG usando casos dorados. Úsala al migrar un programa RPG del AS400 a Java, al leer código RPG para extraer sus reglas, al crear o ejecutar una prueba de paridad, o cuando un caso dorado no coincida.
---

# Paridad RPG → Java

Sirve para cualquier programa RPG que tenga casos dorados: un CSV con entradas y la salida real del
legado. Los casos dorados nunca se modifican para que una prueba pase.

## 1. Extraer las reglas del RPG

Lee el programa completo y el archivo físico (DDS). Numera las reglas en su orden de ejecución y anota
las líneas de origen. El orden importa: define qué rechazo gana cuando aplican varios.

Revisa estos puntos, que suelen causar diferencias:

| En RPG | Qué hace | En Java |
| --- | --- | --- |
| Asignar a `packed(n:d)` sin `(h)` | Trunca los decimales sobrantes | `setScale(d, RoundingMode.DOWN)` |
| Asignar con `eval(h)` | Redondea la mitad hacia arriba | `RoundingMode.HALF_UP` |
| `%abs` | Pierde el signo y puede ocultar un saldo negativo | `abs()`, y reportarlo como posible deuda |
| `%subdt(... : *months)` restados | Cuenta meses sin mirar el día | Restar año y mes; no usar `ChronoUnit.MONTHS` |
| `%diff(... : *months)` | Cuenta meses completos | `ChronoUnit.MONTHS.between` |
| `%rem(%diff(f : domingo : *days) : 7)` | Día de la semana; 0 es domingo | `DayOfWeek` |
| `**CTDATA` | Tabla escrita en el programa; puede estar vencida | Copiar los datos exactos y revisar su vigencia |
| `char(n)` | Rellena con espacios y distingue mayúsculas | Comparar sin normalizar de más |
| `d'0001-01-01'` | Suele significar "sin fecha" | `null` u `Optional` en el borde |
| `return` dentro de una subrutina | Termina el programa, no solo la subrutina | Salida temprana |
| Subrutina nunca invocada | Código muerto | No migrarla; reportarla |

## 2. Escribir la prueba de paridad

- Prueba JUnit pura contra el dominio: sin Spring, sin base de datos y sin red.
- Lee el CSV original desde su ruta en el repositorio. No lo copies ni incrustes casos en el código.
- Compara todas las columnas de salida, no solo el código de resultado.
- Compara montos con `compareTo`, porque `equals` de `BigDecimal` distingue la escala.
- Comprueba primero cuántos casos se leyeron, para que un archivo vacío no pase como éxito.
- Reúne todas las diferencias antes de fallar y muestra: caso, columna, esperado y obtenido.

## 3. Interpretar una diferencia

Clasifica cada una antes de tocar código:

1. **Error de la migración:** el servicio no hace lo que dice el RPG. Se corrige el servicio.
2. **Regla mal especificada:** la especificación no refleja el RPG. Se corrige la especificación y
   luego el servicio.
3. **El caso contradice al RPG:** se detiene el trabajo y se pregunta. No se elige en silencio.

Está prohibido ajustar el código a un caso puntual, excluir casos o relajar la comparación.

Si el servicio coincide pero el comportamiento parece un defecto del legado, se conserva y se agrega a la
sección de deuda técnica del reporte, con evidencia y acción sugerida.

## 4. Revisar lo que los casos no prueban

Lista los códigos de resultado, ramas y valores límite que ningún caso ejercita, y cúbrelos con pruebas
unitarias basadas en la lectura del RPG. Un 100% de paridad solo prueba lo que los casos contienen.

## 5. Reportar

Actualiza `reports/paridad.md` con la fecha, el comando ejecutado, los casos leídos, los que coinciden,
las diferencias con su clasificación y lo no cubierto. Escribe solo cifras de una ejecución real; si no
se pudo ejecutar, dilo.
