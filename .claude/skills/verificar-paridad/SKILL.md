---
name: verificar-paridad
description: Compara la salida de un servicio migrado de RPG a Java contra los casos dorados de su programa legado y exige una causa para cada diferencia. Úsala al terminar o cambiar reglas de negocio migradas, o cuando pidan verificar o reportar paridad.
---

# Verificar paridad

Sirve para cualquier programa migrado. Los archivos y las columnas llegan por argumento.

## 1. Reúne los datos

Búscalos en `CLAUDE.md`, en la spec y en el encabezado de los CSV. Si alguno no aparece, pregunta. No lo supongas.

- **Esperado:** CSV de casos dorados.
- **Obtenido:** CSV que escribe la prueba de paridad al ejecutar el servicio real con las entradas de cada caso. Genéralo de nuevo en cada verificación.
- **Clave:** columna que identifica el caso, con el mismo nombre en ambos CSV.
- **Columnas:** todas las salidas del legado, en pares `esperada=obtenida`.
- **Aceptadas:** opcional. CSV `clave,columna,valor,causa` con las diferencias aprobadas. `columna` usa el nombre del CSV esperado y `valor` es lo que debe devolver el servicio.

## 2. Compara

```bash
java "${CLAUDE_SKILL_DIR}/Comparar.java" --esperado <csv> --obtenido <csv> \
  --clave <columna> --columnas <esperada=obtenida,...> --aceptadas <csv>
```

La comparación es de texto exacto: `100` y `100.00` son distintos. El CSV obtenido debe usar el formato del esperado.

| Salida | Significado | Qué hacer |
| --- | --- | --- |
| 0 | Todo coincide o está explicado | Reportar |
| 1 | Hay diferencias sin explicar, casos faltantes o sobrantes, o una diferencia aceptada que no ocurre | Paso 3 |
| 2 | Entrada inválida | Corregir argumentos o archivos |

## 3. Clasifica cada diferencia

Lee el código legado y la spec antes de clasificar:

- **Error de la migración:** corrige el servicio.
- **Defecto del legado:** solo se acepta si la spec o un ADR ya lo decidió. La causa cita esa decisión.
- **Ambigüedad:** detente y pregunta.

## 4. Reporta

- Total, iguales, explicados y errores, tal como los imprime el comparador.
- Cada diferencia con caso, columna, valor del legado, valor nuevo y causa.
- Códigos de resultado que ningún caso dorado cubre.

## Prohibido

- Editar los casos dorados.
- Agregar una diferencia aceptada sin decisión aprobada.
- Escribir en el servicio condiciones por identificador de caso.
- Reportar paridad sin haber ejecutado el comparador.
