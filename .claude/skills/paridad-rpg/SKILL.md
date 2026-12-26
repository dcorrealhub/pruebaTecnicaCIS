---
name: paridad-rpg
description: Verifica la paridad funcional entre un programa RPG (AS400/IBM i) y su migración a Java, comparando casos dorados con la salida obtenida y explicando cada diferencia. Úsala al terminar o cambiar reglas migradas, al generar el reporte de paridad o cuando pregunten si Java hace lo mismo que el legado.
---

# Verificar la paridad de una migración RPG a Java

Sirve para cualquier programa. No contiene reglas de negocio: esas están en la spec de cada migración.

## Datos que necesitas

Búscalos en el repositorio. Si falta alguno o hay más de una opción, pregunta; no lo supongas.

| Dato | Ejemplo |
|---|---|
| Programa y fuentes | `legacy/PROGRAMA.rpgle` y sus DDS |
| Especificación | `spec/spec.md`, con reglas numeradas |
| Casos dorados | CSV con entradas y salida del legado |
| Clave y columnas de salida | `caso_id`; código, monto, fecha |
| Diferencias ya aprobadas | ADR aceptados |

## Procedimiento

1. **Relaciona las reglas.** Para cada regla de la spec, ubica las líneas del RPG, la clase Java y la prueba que la cubre. Anota las que no tengan alguna de las tres. Revisa también en el RPG lo que suele perderse al migrar:
   - truncamiento o redondeo (`(H)`, `%DEC`, `%INT`) y desbordamiento de campos;
   - orden de las validaciones y salidas anticipadas;
   - valores iniciales, blancos y fechas `0001-01-01`;
   - tablas fijas en el código, como festivos o tarifas;
   - código que nadie invoca: no genera regla.

2. **Obtén la salida de Java.** Una prueba automatizada lee **todos** los casos dorados, llama al código de producción y escribe un CSV en la carpeta de compilación (`target/`), nunca junto a los casos dorados. Debe tener la misma clave, un caso por fila y celda vacía para `null`.
   - La prueba no lee las columnas esperadas para calcular el resultado.
   - No omite casos. Si uno lanza una excepción, la prueba falla y lo nombra.

3. **Compara** con el script de esta skill:

   ```bash
   python3 .claude/skills/paridad-rpg/comparar.py \
     --esperado <casos.csv> --obtenido <resultados.csv> --clave <columna> \
     --texto <esperada>=<obtenida> ... --numero <esperada>=<obtenida> ...
   ```

   Usa `--numero` solo para importes y cantidades. Códigos, fechas e identificadores van en `--texto`: `007` y `7` no son iguales.

   | Salida | Significado |
   |---|---|
   | 0 | Todos los casos coinciden en las columnas indicadas |
   | 1 | Hay diferencias; el script las lista todas |
   | 2 | No se pudo comparar. **No es evidencia de paridad**, ni a favor ni en contra |

   El script avisa siempre de las columnas que no comparó: en ambos archivos, solo en el esperado y solo en el obtenido. El aviso no cambia la salida, así que léelo: si aparece una columna de resultado, añádela y repite. Las entradas del caso pueden quedar sin comparar. Incluye el aviso en el reporte.

4. **Comprueba que la comparación detecta errores.** Copia el CSV obtenido a una carpeta temporal, cambia un valor y repite. Debe salir 1. Si sale 0, la verificación no sirve.

5. **Clasifica cada diferencia**, con la línea del RPG que la explica:

   | Tipo | Qué hacer |
   |---|---|
   | Defecto de Java | Corregir Java y repetir desde el paso 2 |
   | Cambio aprobado | Citar el ADR aceptado |
   | Contradicción entre fuentes | Detenerse y preguntar |
   | Sin explicación | Detenerse y decirlo; no adivinar la causa |

6. **Enumera lo que los casos no cubren:** reglas, códigos o bordes sin ningún caso. Que todo coincida no dice nada sobre ellos.

7. **Escribe el reporte** en `reports/`, con: fecha y commit, comando ejecutado, totales, diferencias clasificadas con sus casos, relación de reglas y lo no cubierto.

## Prohibido

- Modificar los casos dorados o el RPG.
- Tratar casos concretos de forma especial en Java para que coincidan.
- Cambiar una regla para lograr paridad, o abandonar la paridad para "corregir" una regla, sin una decisión registrada.
- Presentar "N de N" como prueba de que las reglas son correctas: solo prueba que Java coincide con el legado en esos casos.
