# Diferencias entre RPG y Java que rompen la paridad

Consulta esta lista al extraer reglas. Confirma cada punto con los casos dorados: las opciones de compilación pueden cambiar el comportamiento.

## Números

| En RPG | Riesgo | En Java |
| --- | --- | --- |
| Asignar a un campo con menos decimales | **Trunca** sin avisar, salvo `eval(h)` o `%dech` | `setScale(n, RoundingMode.DOWN)`; `HALF_UP` si hay `(h)` |
| Asignar a un campo con menos enteros | Error en ejecución; en operaciones de formato fijo puede truncar por la izquierda | Validar el rango a la entrada |
| `packed(p:d)`, `zoned` | Decimal exacto | `BigDecimal`, nunca `double` |
| `%int` frente a `%inth`, `%dec` frente a `%dech` | Los que terminan en `h` redondean; los otros truncan | Hacer explícito el modo |
| `%abs` sobre una resta | Puede ocultar un resultado negativo | Verificar si es regla o parche |
| `%rem` | Conserva el signo del dividendo | Igual que `%`; cuidado con `Math.floorMod` |

## Texto

| En RPG | Riesgo | En Java |
| --- | --- | --- |
| `char(n)` | Se rellena con espacios a la derecha | Definir si se recorta al leer |
| Comparación de textos | Ignora los espacios finales; distingue mayúsculas | `stripTrailing()` y luego `equals` |
| Orden EBCDIC | Las letras van antes que los números | No confiar en `compareTo` |

## Fechas

| En RPG | Riesgo | En Java |
| --- | --- | --- |
| `%subdt` por partes | Comparar solo años o meses ignora el día | No sustituir por `Period` sin medir |
| `%diff(… : *months)` | Cuenta meses completos | `ChronoUnit.MONTHS.between` |
| `0001-01-01`, `*loval` | Suele significar "sin fecha" | `null` u `Optional`, documentado |
| Tablas de festivos o tasas | Vencen en silencio | Fallar si falta el periodo |

## Flujo

| En RPG | Riesgo | En Java |
| --- | --- | --- |
| Variables globales | Conservan su valor entre llamadas si no se activa `*inlr` | Clases sin estado |
| `exsr` a una subrutina con `return` | Termina el **programa**, no solo la subrutina | Retorno temprano explícito |
| `chain` sin `%found` | Deja en los campos los datos del registro anterior | Tratar la ausencia de forma explícita |
| `%lookup` | Devuelve la posición, o 0 si no existe | `Set.contains` |
| Subrutina nunca invocada | Parece una regla vigente | No migrar; documentar |
