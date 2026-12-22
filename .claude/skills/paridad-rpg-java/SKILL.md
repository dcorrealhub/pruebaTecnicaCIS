---
name: paridad-rpg-java
description: Verifica la paridad funcional entre un programa RPG y su migración a Java contra casos dorados, y diseña las pruebas unitarias que cubren los escenarios que el dorado no tiene. Usar al migrar o modificar una regla del legado, al escribir pruebas de dominio, o cuando se pregunte si el servicio "da lo mismo" que el RPG.
---

# Paridad RPG → Java

Una migración está completa cuando cada caso dorado coincide **o** su diferencia está documentada con una decisión, y cuando las reglas sin caso dorado tienen pruebas propias.

## Principios

- El dorado es la salida del legado, **incluidos sus defectos**. No es la especificación: esa es `spec/spec.md`.
- Nunca ajustar el código, el dorado ni las diferencias declaradas solo para que la prueba pase.
- Una diferencia no documentada es un defecto hasta que una persona decida lo contrario.

## Procedimiento

### 1. Leer el RPG buscando lo que no se ve

| Construcción RPG | Riesgo al migrar | Qué hacer en Java |
| --- | --- | --- |
| Asignar a `packed(n:0)` sin `(h)` | Trunca, no redondea | `setScale(0, RoundingMode.DOWN)` |
| `eval(h)` / `%dech` | Redondea la mitad alejándose de cero | `RoundingMode.HALF_UP` |
| `%abs`, `monitor`, parches fechados | Puede ocultar un defecto como si fuera regla | Contrastar con el documento y preguntar |
| `%subdt` de año y mes | Ignora el día | No reemplazar por `ChronoUnit.MONTHS`, que sí cuenta el día |
| `%rem(%diff(...):7)` | Día de la semana según una fecha de referencia | Verificar cuál es el 0 y usar `DayOfWeek` |
| `ctdata`, tablas en el fuente | Datos vencidos | Llevarlos a un puerto y fallar si falta cobertura |
| `*blanks`, `0001-01-01` | Valores que significan "vacío" | `null` u `Optional` en la frontera |
| `exsr` con `return` | Corta el flujo y define qué código gana | Conservar el orden de validación |
| Subrutina sin `exsr` | Código muerto | No activarla; registrar la pregunta |
| Campo `packed(p:s)` | Desborda con error en el legado | Validar precisión y escala en la entrada |

### 2. Medir antes de decidir

Para cada contradicción, contar cuántos casos dorados cambian con cada interpretación. Registrar la decisión en `spec/spec.md` y los casos afectados en `spec/diferencias-paridad.csv`.

### 3. Escribir pruebas unitarias fuertes

Primero las pruebas, en rojo. Son de dominio puro: JUnit 5 y AssertJ, sin Spring ni base de datos.

Para cada regla, cubrir:

- **Partición:** un caso que cumple y uno que no.
- **Frontera:** el valor límite, uno por debajo y uno por encima. Ejemplo: 0, 1 y −1; 11, 12 y 13 meses; días 25 y 26.
- **Precedencia:** entradas que violan dos reglas a la vez. Cubrir cada par consecutivo del orden de validación.
- **Precisión:** decimales que distingan truncar de redondear (`,49`, `,50`, `,99`).
- **Calendario:** viernes, sábado, domingo, festivo, festivos seguidos, fin de mes, fin de año, 29 de febrero y año sin cobertura.
- **Huecos del dorado:** todo código de resultado con 0 casos dorados.
- **Entrada inválida:** nulos, negativos, exceso de precisión, longitud.

Criterios de calidad:

- Usar `@ParameterizedTest` para las tablas de valores y nombres en español que enuncien la regla.
- Comprobar siempre código, monto **y** fecha, no solo el código.
- Los valores esperados se escriben a mano o salen de la especificación. Nunca se calculan con la misma lógica que se prueba.
- Comparar `BigDecimal` con `isEqualByComparingTo`.
- **Prueba de mutación manual:** cambiar `<` por `<=`, `DOWN` por `HALF_UP` o quitar una regla debe romper al menos una prueba. Si no rompe ninguna, falta un caso. Restaurar el código al terminar.

### 4. Ejecutar la paridad

La prueba de paridad en Java ejecuta los 200 casos **contra el código de producción** y escribe `service/target/paridad/resultados.csv` con las columnas `caso_id,codigo,monto_aprobado,fecha_valoracion` (fecha vacía en rechazos). Luego, desde la raíz:

```bash
python3 .claude/skills/paridad-rpg-java/scripts/comparar_paridad.py \
  --dorado golden/casos.csv \
  --actual service/target/paridad/resultados.csv \
  --diferencias spec/diferencias-paridad.csv
```

| Clase | Significado | Acción |
| --- | --- | --- |
| Coincide | Igual al dorado | Ninguna |
| Documentada | Difiere y da exactamente lo declarado | Explicarla en `reports/paridad.md` |
| No documentada | Difiere sin declaración, o da otro valor | **Falla.** Corregir o escalar |
| Declaración obsoleta | Se declaró una diferencia que no ocurre | **Falla.** Corregir el código o la declaración |
| Sin resultado / sobrante | El caso falta, sobra o está repetido | **Falla.** Corregir la prueba |

Sale con 0 solo si todo coincide o está documentado.

### 5. Informar

Actualizar `reports/paridad.md` con el total, la tabla del comparador, la causa de cada diferencia y el comando para reproducirlo. Informar los números reales, aunque no sean los esperados.

## Usarla en otra migración

El comparador no conoce el dominio: compara cada columna `esperado_X` del dorado con la columna `X` del resultado, usando `caso_id` como llave (`--llave` para cambiarla).
