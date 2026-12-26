# Reto 1: especificación

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 08:50:14

> Background (from the session that started this one):
> El usuario presenta una prueba técnica de 4 horas: migrar un programa RPG a Spring Boot dirigiendo agentes de IA. La carpeta parte del commit `d52eb24`, el kit original, porque el `main` remoto contiene las soluciones de otro candidato y las reglas prohíben ayuda de otra persona. No hagas pull, merge ni rebase de `main`, ni leas ramas, PR o comentarios de otros candidatos. Esta sesión empieza sin conclusiones previas a propósito: la sesión anterior leyó la spec de otro candidato, así que deriva todo de las fuentes originales y no consultes su transcripción. El repositorio es público: no escribas en él correos ni otros datos personales. Al preparar la carpeta, git no tenía `user.name` ni `user.email`, y faltaban Java 21 y Maven; el Reto 1 no necesita Java ni Maven.
>
> Task:
> Haz el Reto 1 de la prueba técnica descrita en `README.md`, en español y en la rama actual `candidato/jose-osorio`.
>
> 1. Lee completos `README.md`, `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv` y `golden/casos.csv`.
> 2. Haz ingeniería inversa del RPG y comprueba tus reglas con una simulación ejecutable contra los 200 casos dorados. Guarda ese script fuera del repositorio.
> 3. Contrasta código, documento funcional y casos dorados. Para cada contradicción da la evidencia, los casos afectados, qué fuente manda y por qué. Presenta al usuario las decisiones de negocio dudosas antes de fijarlas: la decisión es suya.
> 4. Escribe `spec/spec.md` con reglas numeradas, modelo de datos, códigos de resultado, contrato REST, casos borde, criterios de aceptación en Gherkin, paridad esperada y máximo 3 preguntas para el panel. Si aplica, agrega un ADR corto en `docs/adr/`.
> 5. Registra en `AI_LOG.md` las decisiones reales y las salidas rechazadas. No inventes entradas.
>
> Límites: no toques `service/`, `legacy/` ni `golden/`. No hagas commit ni push sin el visto bueno del usuario; los commits llevan el prefijo `R1:`.
>
> Terminado significa: la spec cubre todo lo que pide el Reto 1 del README, sus reglas se comprobaron contra los 200 casos con el resultado indicado, y el usuario la revisó.
>
> Shared notes folder for this group of sessions (outside the repo; read siblings' notes there, leave hand-over notes or large findings there instead of pasting them into messages): <ruta local>

## Claude · 08:50:17

Empiezo leyendo las fuentes originales completas.

*Herramientas: Bash 4.*

Faltan la plantilla de `AI_LOG.md` y el esqueleto, solo para que el contrato encaje. Mientras, compruebo qué lenguaje tengo para simular.

*Herramientas: Bash 3.*

- `AskUserQuestion`: pregunta a la persona

> Embargo mayor que el saldo: el RPG usa %abs y aprueba retiros sobre una deuda; el documento (§3.4) manda rechazar con R03. ¿Qué hace el servicio nuevo?
> Opciones: Rechazar con R03 (Recomendado) / Replicar el legado
> Festivos: la tabla del RPG termina en 2024, así que hoy valora solicitudes en festivos de 2025 y 2026. ¿Qué calendario usa el servicio nuevo?
> Opciones: Calendario actualizado (Recomendado) / Replicar el legado
> Redondeo del 90%: el RPG trunca los centavos; el documento (§4) dice 'peso más cercano'. ¿Cuál queda mientras responde el panel?
> Opciones: Truncar como legado (Recomendado) / Peso más cercano
> Antigüedad para vivienda: el RPG resta año y mes sin mirar el día, y aprueba hasta un mes antes; el documento (§3.1) pide 'mínimo un año'. ¿Cuál queda mientras responde el panel?
> Opciones: Meses como legado (Recomendado) / Año cumplido

**Respuesta de la persona:**

> Your questions have been answered: "Embargo mayor que el saldo: el RPG usa %abs y aprueba retiros sobre una deuda; el documento (§3.4) manda rechazar con R03. ¿Qué hace el servicio nuevo?"="Rechazar con R03 (Recomendado)", "Festivos: la tabla del RPG termina en 2024, así que hoy valora solicitudes en festivos de 2025 y 2026. ¿Qué calendario usa el servicio nuevo?"="Calendario actualizado (Recomendado)", "Redondeo del 90%: el RPG trunca los centavos; el documento (§4) dice 'peso más cercano'. ¿Cuál queda mientras responde el panel?"="Truncar como legado (Recomendado)", "Antigüedad para vivienda: el RPG resta año y mes sin mirar el día, y aprueba hasta un mes antes; el documento (§3.1) pide 'mínimo un año'. ¿Cuál queda mientras responde el panel?"="Meses como legado (Recomendado)". You can now continue with these answers in mind.

*Herramientas: Write 2.*

Ahora verifico la spec contra el simulador: cada ejemplo Gherkin, la tabla de paridad, las listas de casos y las cifras.

*Herramientas: Bash 1.*

Todo cuadra. Registro en `AI_LOG.md` solo lo que ocurrió de verdad.

*Herramientas: Bash 1, show_pane 1.*

La spec del Reto 1 está escrita y comprobada, pero falta tu revisión. No hay commit ni push.

- **Réplica literal del RPG:** coincide en 200 de los 200 casos.
- **Reglas de la spec, con tus cuatro decisiones:** coinciden en 191 de 200. Las 9 diferencias son deliberadas: 4 por embargos mayores que el saldo y 5 por festivos.
- **Ejemplos Gherkin:** los 32 con datos de solicitud dan el resultado esperado en el simulador. Los escenarios de la API (201, 400, 404 y 422) no se han ejecutado, porque el servicio aún no existe.

**Los casos dorados no lo prueban todo.** No cubren el orden de las validaciones, el umbral exacto de 12 meses, el saldo neto 0 ni la matrícula 0. La spec los marca para que el Reto 3 les haga pruebas propias.

## Qué revisar
Estas decisiones las tomé yo y no te las consulté:

1. **Rechazos de negocio:** R01 a R04 responden `201` con su código, no `400`. Con `400` se perderían 9 casos de paridad.
2. **Matrícula 0 en educación:** se conserva el legado, que responde A01 con monto 0.
3. **Saldo, embargo o matrícula negativos:** responden `400`. El legado no los valida.
4. **Año sin calendario de festivos:** responde `422` en vez de calcular mal sin avisar. Pasaría, por ejemplo, al radicar el 31 de diciembre de 2027.

## Preguntas para el panel
1. ¿El 90% se trunca al peso o se redondea al más cercano?
2. ¿"Mínimo un año" es el aniversario exacto o 12 meses calendario?
3. ¿Confirman que se corrigen los dos defectos (embargos y festivos) en vez de replicarlos?

La spec indica qué regla rige mientras responden y cuánto cambiaría la paridad.

## Antes del commit
- **Bitácora:** `AI_LOG.md` está en primera persona, en tu nombre; confirma que te representa. No menciona que la sesión anterior leyó la spec de otro candidato. Declararlo o no es decisión tuya.
- **Autor de git:** al preparar la carpeta faltaban `user.name` y `user.email`. El repositorio es público, así que conviene usar el correo `noreply` de GitHub.

Archivos:
- spec/spec.md
- docs/adr/0001-desviaciones-del-legado.md
- AI_LOG.md

El simulador y el verificador quedaron fuera del repositorio, en la carpeta de notas compartidas.
