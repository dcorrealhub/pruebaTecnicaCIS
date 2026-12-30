---
name: rpg-a-java
description: Reconstruye comportamiento de RPG IV y contrasta una migración Java con sus fuentes y casos dorados. Usar para ingeniería inversa, especificación o verificación de paridad.
---

# Migración RPG IV a Java

Solicita o localiza el alcance autorizado, programa, estructuras DDS u otros contratos,
representación de entradas y salidas y documentación disponible. Identifica el corpus de
referencia y la implementación evaluable, si existen. Usa solo datos sintéticos autorizados.
En este repositorio aplica las instrucciones de CLAUDE.md y la precedencia de spec/spec.md.

## Procedimiento

1. Identifica parámetros, claves, acceso a registros, inicialización, indicadores y salidas.
   Sigue solo llamadas alcanzables. Distingue estado en memoria, escritura y parámetros de retorno.
2. Numera las reglas en orden. Para cada condición registra fuente y línea, efecto, caso
   discriminante y grado de certeza. Contrasta documentos y ejecución observada.
3. Documenta posiciones decimales, signo, límites intermedios, truncamiento o redondeo por
   operación, centinelas, calendarios y representación externa. Conserva decimales exactos.
4. Diseña bordes de igualdad, ausencia, cero, negativos, fallos simultáneos y cambios de
   periodo. Etiqueta los casos derivados. No completes vacíos de plataforma por intuición.
5. Aísla los campos de entrada antes de evaluar. El ejecutor recibe únicamente entradas.
   Conserva las expectativas fuera de su alcance. Obtén primero la salida calculada y luego
   compara campo a campo según el contrato. Usa el ID solo para correlacionar la comparación.
6. Separa reconstrucción local, pruebas unitarias y ejecución contra el servicio real.
   Ejecuta únicamente etapas autorizadas. Si falta un corpus o ejecutable, registra la
   etapa pendiente y el insumo faltante. Preserva los originales y los valores esperados.
7. Ante una diferencia, registra entrada sintética, esperado, observado, fuente y efecto.
   Reproduce con el caso mínimo, clasifica la causa y detén la decisión afectada hasta
   recibir autorización. Conserva las diferencias justificadas en el total de discrepancias.

## Entrega y aceptación

Entrega una matriz regla | fuente | condición | efecto | caso | certeza, los bordes pendientes
y un informe por etapa con herramienta, comando real, ejecutados, coincidencias, diferencias,
errores y omitidos. Identifica cualquier normalización del comparador y su fundamento.
Exige trazabilidad de cada regla, conteos reconciliados y evidencia de ejecución para afirmar
paridad. Prohíbe respuestas precalculadas por ID y acceso a resultados esperados desde el evaluado.
Presenta las decisiones abiertas al responsable humano antes de cambiar la semántica.
