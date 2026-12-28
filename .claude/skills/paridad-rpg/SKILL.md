---
name: paridad-rpg
description: Método para migrar un programa RPG (AS/400, IBM i) a Java con paridad funcional medida contra casos dorados. Úsalo al analizar un fuente RPG o DDS, extraer reglas de negocio de un programa legado, comparar una reimplementación con salidas esperadas, o cuando una prueba de paridad falle y haya que decidir si es defecto, divergencia o caso mal formado.
---

# Paridad RPG → Java

Objetivo: demostrar con datos qué hace el programa legado, qué hace el nuevo y por qué difieren cuando difieren.

**Entradas:** fuente RPG, DDS de sus archivos, casos dorados (entrada y salida real) y documentación funcional, si existe.
**Salidas:** reglas numeradas, contradicciones medidas, pruebas de paridad y reporte.

## 1. Inventariar

Localiza todo lo que influye en el resultado, no solo el programa principal:

- Archivos y sus DDS: longitud, decimales, claves y valores por defecto.
- `/COPY`, `/INCLUDE`, programas llamados, service programs y data areas.
- Tablas en el fuente (`**CTDATA`). Anota **hasta qué fecha o valor cubren**.
- Historial de cambios en los comentarios: explica parches y código desactivado.

Si falta una dependencia, pídela. No supongas lo que hace.

## 2. Extraer reglas

- Numera cada regla (`RN-01`…) y cita la línea o subrutina de origen.
- Registra el **orden de validación**: decide qué código sale cuando se incumplen varias.
- Separa el código muerto o pendiente de aprobación. Se documenta, no se migra.
- Revisa [semantica-rpg.md](semantica-rpg.md): ahí están las diferencias que más rompen la paridad.

## 3. Replicar en un script desechable

Antes de escribir Java, replica el legado en un script corto y ejecútalo contra todos los casos dorados.

- Meta: 100%. Si no se llega, aún no se entiende el programa. No avances.
- Imprime los conteos de control: casos leídos, filas de cada tabla y casos por código. Una réplica mal cargada puede dar 100% si los casos no ejercitan esa parte.

## 4. Medir las contradicciones

Por cada diferencia entre código y documento, activa **solo esa corrección** y anota:

| Dato | Para qué |
| --- | --- |
| Casos que cambian | Lista exacta, no solo el conteo |
| Impacto en la unidad del negocio (dinero, días) | Priorizar las preguntas |
| Evidencia en el código | Distinguir defecto de decisión |

Después, decide qué fuente manda con un criterio único y escrito. Si la corrección exige interpretar la regla, conserva el legado y pregunta al dueño de negocio.

## 5. Buscar lo que los casos dorados no cubren

Lista códigos, ramas y bordes sin ningún caso: límites exactos, cero, negativos, cambio de año, valores ausentes y combinaciones de rechazos. Cada uno necesita una prueba propia.

## 6. Escribir las pruebas de paridad

- Una prueba por caso dorado, que compare **todos** los campos de salida.
- Un caso que difiere a propósito verifica tres cosas: el valor nuevo, el motivo y que de verdad difiere del legado.
- Si una regla admite más de un comportamiento, prueba también el modo legado completo: debe dar 100%.
- Falla si aparece una diferencia no declarada **o si desaparece una declarada**.

## 7. Clasificar cada diferencia

```
¿El caso nuevo difiere del dorado?
   │ sí
   ▼
¿La réplica del paso 3 coincide con el dorado?
   │ no ──► Falta entender el legado: volver al paso 2
   │ sí
   ▼
¿Está declarada en la spec con su motivo?
   │ sí ──► Divergencia intencional: documentar
   │ no ──► Defecto: corregir el código nuevo
```

**Prohibido:** cambiar un valor esperado, excluir un caso o agregar tolerancia para que la prueba pase.

## 8. Reportar

Usa [plantilla-paridad.md](plantilla-paridad.md). Separa siempre los casos en paridad de las divergencias intencionales: un total en verde no equivale a paridad total.
