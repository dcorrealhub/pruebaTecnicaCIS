# ADR 0001 — Precedencia de fuentes y paridad por defecto con el legado

## Estado

Aceptado para la construcción del Reto 3, parcialmente condicionado: 3 de las 4 decisiones
quedan sujetas a confirmación del dueño de negocio (ver "Preguntas pendientes" abajo y
`spec/spec.md`, sección "Preguntas para el dueño de negocio").

## Contexto

La ingeniería inversa de `legacy/RETCES01.rpgle` (ver `spec/spec.md`) encontró 4 puntos donde
el código real, `docs/reglas-negocio.md` (2016) y `golden/casos.csv` no coinciden:

1. Saldo neto cuando los embargos superan el saldo: el código usa `%ABS(saldo − embargos)`
   (parche de `CRV 03/02/2016` contra una caída `MCH1210`); el documento funcional dice que
   debería limitarse a cero y rechazar con `R03`.
2. Redondeo del monto aprobado: el documento dice "se redondea al peso más cercano"; el código
   trunca (asignación a campo `packed(13:0)` sin `%round`).
3. Tabla de festivos: el código trae una tabla embebida que solo llega hasta el 25/12/2024; el
   repositorio incluye `docs/festivos-colombia-2025-2027.csv`, vigente y completo.
4. Motivo `CA` (calamidad doméstica): el documento lo lista "en evaluación"; el código lo
   rechaza con `R01` y la subrutina `srCalamidad` nunca se invoca (comentario `JPM 20/11/2017:
   PENDIENTE CONCEPTO JURIDICA. NO ACTIVAR.`).

Las cuatro discrepancias se verificaron programáticamente contra los 200 casos de
`golden/casos.csv`: el comportamiento real del código acierta 200/200 en los tres campos de
salida; cada lectura alternativa basada en el documento funcional falla entre 4 y 21 casos.

## Decisión

Para el Reto 3, el microservicio implementa el **comportamiento real del legado** en los 4
puntos, preservando paridad del 100% con `golden/casos.csv`:

- Saldo neto = `|saldo − embargos|` (no se limita a cero).
- El tope se **trunca**, no se redondea. Esta parte **no requiere confirmación de negocio**:
  es un hecho de implementación verificado sin ambigüedad (21/200 casos la contradicen si se
  redondea), no una decisión de política de negocio.
- La fecha de valoración solo salta fines de semana más los festivos de la tabla embebida
  (obsoleta, hasta el 25/12/2024) — `docs/festivos-colombia-2025-2027.csv` **no** se usa en el
  cálculo por defecto.
- El motivo `CA` permanece fuera de alcance; no se migra `srCalamidad`.

Esta decisión prioriza la paridad funcional demostrada (criterio explícito del Reto 3) sobre la
corrección hacia lo que el documento funcional de 2016 describe. Si el dueño de negocio
confirma un comportamiento distinto para los puntos 1, 3 o 4 (preguntas 1-3 del spec), se
actualiza el código, se documenta el cambio como una diferencia intencional en
`reports/paridad.md` (con su justificación de negocio) y se reduce la paridad bruta de forma
explicada en vez de forzarla.

## Consecuencias

- **Positivo:** el Reto 3 puede alcanzar y demostrar 100% de paridad contra `golden/casos.csv`
  sin casos especiales ni ajustes forzados.
- **Positivo:** cualquier cambio de comportamiento futuro queda trazado a una decisión de
  negocio explícita, no a una interpretación nuestra del documento desactualizado.
- **Riesgo aceptado:** si el comportamiento actual (p. ej. el uso de `%ABS` en saldo neto) es en
  realidad un defecto no intencional y no solo un parche de estabilidad, lo estaríamos
  perpetuando en el nuevo servicio hasta que negocio lo confirme o corrija explícitamente.
- Mientras no haya respuesta del panel, los 3 puntos abiertos se tratan como "paridad exacta por
  defecto", no como "pendiente de implementar" — el servicio no debe quedar a medias esperando
  la respuesta.

## Preguntas pendientes (ver `spec/spec.md`)

1. ¿Se preserva el cálculo de saldo neto con valor absoluto, o se corrige a `max(saldo −
   embargos, 0)` como dice el documento funcional?
2. ¿Se debe reconocer la tabla de festivos vigente (2025-2027) en vez de la tabla obsoleta del
   legado?
3. ¿Se implementa el motivo `CA` (calamidad doméstica) en esta modernización?
