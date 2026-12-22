---
name: paridad-golden
description: Compara un servicio migrado desde RPG contra sus casos dorados, cuenta coincidencias por modo y clasifica cada diferencia como intencional (con su D-xx) o como defecto. Úsala cuando pidan verificar o medir paridad, correr o revisar el golden, investigar por qué difiere un caso o actualizar reports/paridad.md, y después de cambiar reglas de dominio o calendarios. No sirve para escribir reglas nuevas ni pruebas unitarias generales.
---

# Paridad contra casos dorados

Demuestra con evidencia ejecutada si el servicio se comporta como el legado, salvo donde la spec decidió
apartarse.

Antes de empezar lee el perfil de la migración en esta carpeta (hoy: [retces01.md](retces01.md)). Ahí están
las rutas, columnas, modos, el comando y las diferencias intencionales. Para migrar otro programa se agrega
otro perfil; este procedimiento no cambia.

## Procedimiento

1. **Ubica los insumos:** golden, spec (decisiones D-xx) y prueba de paridad. Si falta alguno, detente y di
   cuál.
2. **Ejecuta la prueba** con el comando del perfil. No reimplementes las reglas en un script: compararías el
   golden contra tu copia y no contra el servicio.
3. **Valida la comparación** antes de creer el resultado: se leyeron todos los casos, corrieron todos los
   modos, cada calendario cargó fechas y el reporte es de esta ejecución. Una coincidencia total con datos
   vacíos no prueba nada.
4. **Cuenta por modo**, comparando todas las columnas esperadas de cada caso.
5. **Clasifica cada diferencia:**
   - **Intencional:** solo en el modo objetivo, si una D-xx de la spec nombra el caso **y** el valor obtenido
     es el que esa decisión predice.
   - **Defecto:** todo lo demás, incluida cualquier diferencia en modo legado y una diferencia esperada que
     no aparezca.
6. **Diagnostica los defectos:** agrúpalos por síntoma, contrástalos con las huellas del perfil e indica la
   regla RN-xx probable. Es una hipótesis hasta confirmarla en el código.
7. **Entrega el resultado** con el formato de abajo. Si el reporte versionado está desfasado, muestra el
   comando del perfil para copiarlo.

## Formato del resultado

```
Modo <nombre>: <coinciden>/<total>

| Caso | Esperado | Obtenido | Clasificación | D-xx o RN-xx |

Defectos: <cantidad>. Comparación válida: sí/no (motivo).
```

## Criterios de rechazo

El resultado no vale si se logró de alguna de estas formas:

- Editando el golden, las aserciones o la lista de diferencias intencionales para que cuadre.
- Desactivando o saltando casos o pruebas.
- Clasificando como intencional un caso que ninguna D-xx respalda. Ese caso es un defecto o una pregunta
  para el negocio.

No corrijas código de producción sin que te lo pidan; reporta primero.
