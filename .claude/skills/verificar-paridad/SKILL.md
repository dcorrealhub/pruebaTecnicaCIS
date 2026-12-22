---
name: verificar-paridad
description: Compara la salida de un servicio migrado con los casos dorados del programa legado, caso por caso y campo por campo, y documenta cada diferencia. Úsala en cualquier migración RPG a Java, tras cambiar una regla o antes de cerrar una entrega.
---

# Verificar paridad contra casos dorados

## Pasos

1. **Ejecuta todos los casos dorados** contra la lógica real del servicio, desde una prueba automática. La prueba escribe lo obtenido en un CSV dentro de la carpeta de compilación, con el identificador del caso y una columna por campo comparado.
2. **Compara** con la herramienta de esta skill. Solo necesita Java 21 y sirve para cualquier programa. En este repositorio:

   ```bash
   java .claude/skills/verificar-paridad/CompararCsv.java \
     golden/casos.csv service/target/paridad/obtenidos.csv \
     caso_id esperado_codigo=codigo esperado_monto_aprobado=monto_aprobado esperado_fecha_valoracion=fecha_valoracion
   ```

   Cada par es `columna_dorada=columna_obtenida`. Sale con 0 si todo coincide, 1 si hay diferencias y 2 si los archivos no se pueden comparar.
3. **Clasifica cada diferencia:**

   | Clase | Qué hacer |
   | --- | --- |
   | Error de la migración | Corregir el servicio, con una prueba de la regla |
   | Regla mal especificada | Corregir primero la especificación |
   | Cambio aprobado por negocio | Documentarlo con la decisión que lo respalda |
   | Sin explicación | Dejarla abierta y visible |

4. **Actualiza `reports/paridad.md`**: fecha, commit, comando, total, coincidencias por campo y cada diferencia con su regla y su causa.

## Reglas

- La prueba y el comparador deben dar el mismo total. Si no, uno de los dos está mal.
- Una diferencia aprobada se acepta por la **condición** de su decisión, con el número exacto de casos esperado. Nunca por el identificador del caso.
- Se comparan todos los campos de salida, no solo el código.
- Un caso ausente o repetido cuenta como diferencia.
- Está prohibido modificar los casos dorados, excluir casos o programar una excepción para un `caso_id`.
- Un 100 % solo cubre lo que los casos ejercitan. El reporte nombra las reglas sin casos y la prueba unitaria que las cubre.
