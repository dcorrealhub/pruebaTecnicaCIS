---
description: Flujo spec → generación → revisión con delegación a subagentes (Opus dirige). Uso: /migrar <spec|generar|revisar|todo> <tarea>
argument-hint: <spec|generar|revisar|todo> <tarea>
---
Argumentos: $ARGUMENTS

El primer argumento es la fase (`todo` si se omite). Tú (modelo principal) solo planificas, decides y revisas; NO escribes código de `service/`: delega con la herramienta Agent indicando siempre `model`. Cada fase deja un artefacto en disco, así que puede reanudarse en otra sesión.

## Fase `spec` → `spec/spec.md`
1. Lanza en paralelo `explorador` (haiku) sobre `legacy/`, `docs/reglas-negocio.md` y `golden/casos.csv` (resumen de distribución por código/motivo y casos borde; sin pegar archivos).
2. Tú redactas/actualizas `spec/spec.md`: reglas numeradas, modelo de datos, códigos de resultado, casos borde, criterios de aceptación Gherkin, tabla de contradicciones código/doc/golden (qué fuente manda y por qué) y preguntas al negocio (máx. 3 prioritarias).
3. Para en `spec/spec.md` y pide mi OK si hay decisiones ambiguas.

## Fase `generar` → código en `service/`
1. Lee `spec/spec.md`; divide `<tarea>` en subtareas atómicas con criterios de aceptación y rutas exactas (orden: dominio → aplicación → infraestructura → web).
2. Un `implementador` (sonnet) por subtarea; en paralelo solo si no tocan los mismos archivos.
3. `verificador` (haiku) corre `mvn -B verify` y, si existe, la skill `paridad-rpg-java`. Si falla: analiza el resumen y reenvía a `implementador`. Los fallos de paridad los decides tú (¿bug de migración o bug heredado a replicar?).

## Fase `revisar` → informe de revisión
1. `revisor` (sonnet) sobre el diff (`git diff main...HEAD`).
2. Atiende los hallazgos altos/medios con `implementador` y repite hasta `APPROVE`. Revisa tú solo los diffs críticos (capas, reglas del legado).

## Cierre (siempre)
Resume: qué se hizo, resultado de verificación/paridad, diferencias pendientes y qué registrar en `AI_LOG.md` (ediciones manuales, salidas de la IA rechazadas). Los commits llevan prefijo `R1:`–`R4:`; haz `git add` en una llamada aparte del `git commit`.
