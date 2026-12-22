# Sesión 1 — Reto 1 a Reto 4

> Transcripción curada (solo los puntos relevantes de la sesión con Claude Code), 22/12/2026.
> Rama de trabajo: `daniel-lozano`.

## Reto 1 — Especificar

- Se pidió leer el README para entender el alcance de la prueba antes de tocar nada.
- Para generar `spec/spec.md` no bastó con leer `legacy/RETCES01.rpgle`: se construyó un
  script de verificación que simuló cada regla de negocio contra las 200 filas de
  `golden/casos.csv`, probando varias hipótesis en paralelo (saldo neto con valor absoluto vs.
  limitado a cero; redondeo vs. truncamiento; tabla de festivos completa vs. la embebida y
  obsoleta del RPG). Esto permitió escribir el spec con evidencia numérica ("acierta 200/200",
  "falla en 4 casos") en vez de una lectura de código a ojo.
- Resultado: 9 reglas numeradas, 4 contradicciones documentadas entre el RPG, el documento
  funcional de 2016 y los casos dorados (cada una con el caso que la evidencia y qué fuente
  manda), 3 preguntas priorizadas para el panel de negocio, y criterios de aceptación en
  Gherkin.
- Se agregó también un ADR corto (`docs/adr/0001-...`) documentando la decisión de implementar
  por defecto el comportamiento real del legado en las 4 contradicciones, dejando claro cuáles
  de esas decisiones son hechos verificables (no requieren confirmación de negocio) y cuáles sí
  quedan condicionadas a la respuesta del panel.
- Commits: `5986d30` (spec), `bf0e606` (ADR).

## Reto 2 — Armar el arnés de agentes

- Antes de construir nada se preguntó explícitamente qué foco darle al subagente revisor, ya
  que el README permite tres (paridad, arquitectura, seguridad OWASP) y solo tiene sentido uno
  con criterio de rechazo claro. Se eligió **paridad funcional**.
- Se construyó: `CLAUDE.md` (contexto del dominio, arquitectura, convenciones), una skill
  reutilizable de verificación de paridad RPG→Java, un subagente `revisor-paridad` con
  criterios explícitos de aprobación/rechazo, un comando `/modernizar-rpg` que encadena
  especificar → generar → verificar paridad → revisar, y un hook `PreToolUse` sobre `git
  commit` que bloquea si detecta un posible secreto en el diff o si las pruebas de `service/`
  no pasan.
- Se verificó el esquema real de hooks de Claude Code (vía la skill `update-config`) en vez de
  confiar en una respuesta de un subagente de investigación que citaba blogs externos — esa
  respuesta tenía el mecanismo de bloqueo desactualizado (`decision:"block"` en vez de
  `hookSpecificOutput.permissionDecision`).
- Commit: `b4c8a56`.

## Reto 3 — Construir con paridad demostrada

- Se modeló el dominio (`domain/model`, `domain/port`) y los casos de uso CQRS
  (`application/command`, `application/query`) sin ninguna dependencia de Spring, verificado
  con grep antes de commitear. El cableado con Spring se aisló en
  `infrastructure/config/CasosDeUsoConfiguration` para no ensuciar domain/application con
  anotaciones.
- Se expuso la API REST (`POST`/`GET /api/v1/retiros-parciales/simulaciones`) con una decisión
  de diseño deliberada: el campo `motivo` solo se valida por forma (dos letras), no contra una
  lista blanca VI/ED — un motivo de negocio inválido responde `201` con código `R01`, no `400`,
  porque esa es una respuesta de negocio del legado, no un error de validación HTTP.
- Se escribió una prueba de paridad que ejecuta los 200 casos dorados contra el simulador y
  regenera `reports/paridad.md` en cada corrida: **100% de coincidencia** (200/200 en código,
  monto y fecha).
- Obstáculos de entorno resueltos en la sesión: no había `mvn` ni `java` en el PATH; se
  localizó un JDK 21 de IntelliJ (`~/.jdks/temurin-21.0.12`) y el Maven embebido del plugin de
  Maven de IntelliJ, y se corrió `mvn verify` real con ellos (BUILD SUCCESS, 29 pruebas). Se
  encontró y corrigió un bug propio: el hook de Reto 2 bloqueaba cualquier commit a `service/`
  cuando `mvn` no estaba en el PATH del proceso que ejecuta el hook, confundiendo un problema
  de entorno con pruebas realmente rotas.
- El usuario corrió el servicio real contra PostgreSQL (`mvn spring-boot:run`) y lo probó en
  vivo con `Invoke-RestMethod`: aprobación real, consulta por id, motivo inválido de negocio
  (201+R01) y motivo mal formado (400) — todo pasó.
- Commits: `2b7ab01`, `37be709`, `d97c4e4`.

## Reto 4 — Revisar el PR

- Al comparar `feature/auditoria-simulaciones` contra `origin/main` se detectó algo importante:
  el `main` remoto tiene mezclado el trabajo de **otro candidato** (Saul Echeverri, PRs #2 y
  #3) — el repositorio de GitHub es compartido entre varios candidatos. Comparar contra ese
  `main` hacía ver el PR como si borrara `spec.md` y `CLAUDE.md` propios, lo cual era falso. Se
  resolvió comparando el PR contra su verdadero punto de partida (`f0f36ee`).
- Se invocó al subagente `revisor-paridad` sobre el diff real del PR: no encontró nada en su
  mandato (correctamente — el PR no toca la lógica de simulación/paridad) y, de pasada,
  recomendó escalar a revisión de seguridad al notar la inyección SQL y las credenciales
  expuestas, sin pronunciarse sobre ellas por estar fuera de su alcance declarado.
- Revisión propia: **Request changes**. Hallazgos críticos: inyección SQL real en
  `AuditoriaJdbcRepository.buscarPorMotivo` (motivo y, sobre todo, `orden` concatenados sin
  parametrizar) y una contraseña de base de datos commiteada en texto plano en
  `application-dev.yml`. Hallazgos altos: un *query handler* (CQRS) que también escribe,
  violando una regla explícita del propio `CLAUDE.md`; uso de `double` para dinero con un test
  que prueba el bug de precisión (`0.1+0.2≠0.3`) deshabilitado en vez de corregido. Más PII en
  logs y una confusión semántica en el registro de auditoría (se guarda el usuario que consulta
  en el campo pensado para el documento del afiliado).
- Se instaló GitHub CLI (`winget install --id GitHub.cli --scope user`, el modo portable
  evitó necesitar elevación de UAC que sí bloqueaba el instalador MSI por defecto) y, tras
  autenticarse el usuario, se publicó la revisión completa en GitHub vía `gh api` (8
  comentarios anclados a su línea exacta + revisión "Changes requested").
- Commits: `38229ff`, `2ffb12a` (ajuste de formato en `AI_LOG.md`), `6015d3f`.

## Pendiente al cierre de esta sesión

- Confirmar que `.github/workflows/ci.yml` corra `mvn -B verify` (no solo `test`), para que la
  prueba de integración (`maven-failsafe-plugin`) también se ejecute en CI — bloqueado porque
  los permisos de la sesión no permiten leer archivos `.yml` de este repo.
- Decidir si/cuándo subir (`git push`) la rama `daniel-lozano` — se acordó ir acumulando
  commits localmente y subir todo junto al final.
