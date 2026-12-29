---
name: paridad-rpg
description: Traduce programas RPG IV (AS/400) a Java y demuestra la paridad funcional contra casos dorados. Úsala al hacer ingeniería inversa de un .rpgle, migrar una regla, escribir la prueba de paridad, investigar una diferencia con el legado, generar el reporte de paridad o consultar qué reglas de negocio no cumple el legado y qué mejoras están propuestas.
---

# Paridad RPG a Java

Sirve para cualquier migración que tenga un programa RPG y un CSV de casos dorados. Lo específico de cada programa va en su especificación y en su catálogo de mejoras.

**Antes de analizar un programa, lee su catálogo** en `referencias/mejoras-<PROGRAMA>.md`. Contiene las diferencias con las reglas de negocio que ya se identificaron: no repitas ese análisis.

- RETCES01: [referencias/mejoras-RETCES01.md](referencias/mejoras-RETCES01.md) (M1 a M6)

## 1. Inventariar el programa

Antes de escribir reglas, anota con su número de línea:

- Archivos (`dcl-f`, DDS): tipo, longitud, decimales y claves de cada campo.
- Constantes, variables de trabajo con su precisión y tablas `CTDATA`. Cuenta sus filas y revisa qué fechas cubren.
- Flujo principal y subrutinas. Marca las que nunca se invocan: no se migran.
- Puntos de salida y **orden** de las validaciones: define qué código gana cuando fallan varias.
- Comentarios de modificación: explican la intención, pero no prueban el comportamiento.

## 2. Trampas de traducción

| En RPG | Riesgo | En Java |
| --- | --- | --- |
| Asignar a `packed(n:0)` sin `(H)` o `%dech` | Trunca, no redondea | `setScale(0, RoundingMode.DOWN)` |
| `packed(p:d)` | Desborda al superar `p - d` enteros | `BigDecimal` y validación del rango |
| `%abs` | Convierte un negativo en un valor válido | `abs()`, aunque parezca un defecto |
| `%rem` | Conserva el signo del dividendo | `%` de Java se comporta igual; `Math.floorMod` no |
| `%diff` y `%subdt` | Contar meses o años no equivale a cumplir el aniversario | Traducir la fórmula, no usar `Period` |
| `exsr` a una rutina con `return` | Termina el programa entero | Retorno temprano |
| `d'0001-01-01'`, `*blanks`, `0` | Valores "vacíos" | `null` o el valor que defina el contrato |
| `CTDATA` | Datos vencidos dentro del código | Copiar tal cual y documentar su vigencia |
| Comparar campos `char` | Distingue mayúsculas y rellena con espacios | Definir si se recortan los espacios |

## 3. Contrastar las fuentes

1. Modela el legado y compáralo con los casos dorados. Si no coincide, el modelo está mal: corrígelo antes de seguir.
2. Por cada contradicción con el documento funcional, cambia **una sola regla** y cuenta los casos afectados.
3. Verifica los datos cargados (número de filas, rango de fechas). Un 200 de 200 puede ocultar una tabla mal leída si ningún caso la usa.
4. Lista las ramas que ningún caso dorado cubre. Necesitan pruebas unitarias propias.

## 4. Registrar las mejoras y dejarlas visibles en Java

El legado puede no cumplir las reglas de negocio. En ese caso se migra el comportamiento actual y la corrección queda **propuesta, no implementada**.

1. **Busca primero en el catálogo.** Si la diferencia ya está, usa su identificador. Si es nueva, asígnale el siguiente número y agrégala al catálogo y a la especificación. Si el programa no tiene catálogo, créalo con la estructura del de RETCES01.
2. **Marca el código** en el punto exacto donde se reproduce el comportamiento, con este formato:

   ```java
   // MEJORA M1: el legado usa valor absoluto; negocio pide rechazar con R03. No corregir sin aprobación.
   ```

3. **Escribe una prueba que fije el comportamiento actual**, etiquetada con `@Tag("mejora-M1")`. Si alguien lo corrige sin querer, la prueba falla y explica por qué.
4. **Comprueba que no falte ninguna:** cada mejora del catálogo que ya esté migrada debe aparecer en código y en pruebas.

   ```bash
   grep -rnE 'MEJORA M[0-9]+|mejora-M[0-9]+' service/src
   ```

Al terminar una tarea, informa qué mejoras del catálogo tocan las reglas trabajadas.

## 5. Probar la paridad

La prueba recorre todos los casos con el dominio real, sin simulaciones, y escribe `service/target/paridad/obtenido.csv` con la clave y una columna `obtenido_X` por cada `esperado_X`:

```
caso_id,obtenido_codigo,obtenido_monto_aprobado,obtenido_fecha_valoracion
```

El comparador es independiente del código migrado y solo necesita Java 21:

```bash
java .claude/skills/paridad-rpg/scripts/CompararParidad.java golden/casos.csv service/target/paridad/obtenido.csv caso_id
```

Imprime un reporte en Markdown. Termina con 0 si todo coincide, 1 si hay diferencias y 2 si los archivos no son válidos.

## 6. Investigar una diferencia

1. Consulta el catálogo de mejoras: puede ser un comportamiento heredado que alguien corrigió por error.
2. Ubica la primera regla que se aparta, en el orden del programa.
3. Compara con la línea del RPG, no con lo que parece razonable.
4. Corrige la regla general. Nunca agregues una condición para un caso concreto ni cambies los casos dorados.
5. Repite **todos** los casos, no solo el que fallaba.

## Terminado cuando

- El comparador termina con 0, o cada diferencia está explicada y aprobada por el negocio.
- Cada rama sin cobertura en los casos dorados tiene una prueba unitaria.
- Cada diferencia con las reglas de negocio está en el catálogo, marcada en el código y fijada con una prueba.
