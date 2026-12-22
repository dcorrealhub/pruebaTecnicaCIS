---
name: verificar-paridad-rpg
description: Verifica la paridad funcional entre un servicio Java modernizado y su programa RPG legado, ejecutando un conjunto de casos "dorados" (CSV con entradas y salidas esperadas) contra el servicio y reportando coincidencias, diferencias y su clasificación. Úsala en cualquier migración RPG → Java cuando exista un archivo de casos de referencia y se necesite demostrar paridad antes de cerrar la modernización.
---

# Verificar paridad RPG → Java

Esta skill estandariza cómo demostrar que un microservicio Java reproduce el comportamiento
de un programa RPG legado, usando un archivo de casos dorados como oráculo.

## Cuándo usarla

- Después de implementar o modificar la lógica de negocio migrada desde RPG.
- Antes de cerrar un reto/HU de modernización, para producir evidencia de paridad.
- En cualquier repositorio con una carpeta de "casos dorados" (`golden/*.csv` o equivalente)
  generada a partir de ejecuciones reales del programa legado.

## Insumos que necesitas localizar primero

1. **Programa legado** (`.rpgle`, `.dds` o equivalente) — fuente de verdad del comportamiento.
2. **CSV de casos dorados** — una fila por caso, con columnas de entrada y columnas
   `esperado_*` con la salida que produce hoy el legado.
3. **Servicio Java** — el código que debe reproducir esa salida.

Si alguna de las tres piezas no es evidente por el nombre del archivo o la estructura de
carpetas, pregunta al usuario en vez de asumir rutas.

## Procedimiento

1. **Mapear columnas → modelo de dominio.** Identifica qué columna del CSV corresponde a
   qué campo de entrada/salida del servicio. Si el CSV usa nombres distintos a las clases
   Java, documenta el mapeo explícitamente antes de escribir el test.

2. **Generar o actualizar una prueba de paridad** (no una prueba unitaria más): un único
   test parametrizado o un bucle que:
   - Lea el CSV fila por fila.
   - Invoque la lógica de dominio (no HTTP, salvo que el reto lo pida explícitamente)
     con los valores de entrada de la fila.
   - Compare cada campo de salida esperado contra el real con comparación exacta
     (sin tolerancias, salvo que el documento de negocio indique redondeo explícito).
   - Acumule resultados sin abortar en el primer fallo — todos los casos deben ejecutarse
     y reportarse, no solo el primero que falle.

3. **Clasificar cada diferencia**, nunca limitarte a decir "no coincide":
   - **Bug de implementación** — el servicio no sigue la regla documentada/observada.
   - **Caso no contemplado en la especificación** — revisar `spec/spec.md` y actualizarlo.
   - **Discrepancia entre fuentes** — el legado, el documento funcional y el CSV no
     coinciden entre sí; deja explícito cuál fuente mandó y por qué (por defecto:
     comportamiento real del legado > evidencia de casos dorados > documento funcional,
     salvo que el usuario indique lo contrario).

4. **Producir el reporte de paridad** con esta estructura mínima:
   - Totales: casos ejecutados, coincidencias, diferencias.
   - Porcentaje de paridad.
   - Tabla de diferencias: `caso_id`, campo, esperado, obtenido, clasificación, explicación.
   - Si hay 100% de paridad, decirlo explícitamente — no es necesario inventar matices.

## Criterio de éxito

Paridad del 100% **o** cada diferencia documentada con una explicación verificable
(referencia a la línea del RPG, al documento funcional o a una decisión de negocio
confirmada por el usuario). Una diferencia bien explicada vale más que forzar una
coincidencia ajustando el código hasta que "cuadre" sin entender por qué fallaba.

## Qué no hacer

- No modificar los valores esperados del CSV de casos dorados para que el test pase.
- No promediar o redondear la comparación para ocultar diferencias reales.
- No reportar solo el primer caso que falla: el valor de esta skill es la cobertura completa.
