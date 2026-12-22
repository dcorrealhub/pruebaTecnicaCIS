# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Por defecto, implementar el comportamiento real del legado en las 4 contradicciones encontradas (saldo neto con `%ABS`, truncamiento en vez de redondeo, tabla de festivos obsoleta, motivo CA inactivo), no lo que dice `docs/reglas-negocio.md` | Verifiqué cada hipótesis simulándola contra los 200 casos dorados: la lectura del legado acierta 200/200; cada lectura "corregida" según el documento falla entre 4 y 21 casos |
| R2 | El subagente revisor se enfoca solo en paridad funcional, no en seguridad/arquitectura | Reto 3 necesitaba garantizar 100% de paridad demostrada; dejé seguridad/arquitectura para mi propio criterio en el Reto 4 |
| R3 | `domain/` y `application/` sin una sola anotación de Spring; todo el cableado vive en `infrastructure/config/CasosDeUsoConfiguration` con `@Bean` | El propio `CLAUDE.md` dice que el framework "vive solo en infraestructura" — tomé la lectura estricta en vez de la más cómoda (anotar los handlers con `@Component`) |
| R4 | Revisé el PR contra su verdadero punto de partida (`f0f36ee`), no contra `origin/main` | El `main` remoto tiene mezclado el trabajo de otro candidato (PRs de Saul Echeverri); compararlo contra eso hacía ver el PR como si borrara mi `spec.md` y `CLAUDE.md`, lo cual era falso |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R2 | Un subagente de investigación propuso bloquear el hook de commit con `decision: "block"` y exit code 2 | Esa respuesta venía de blogs externos, no de la fuente real; el propio comentario del subagente admitía no haber podido confirmar con la documentación oficial | Invoqué la skill `update-config` (que trae el schema real de `settings.json` embebido) y confirmé que el mecanismo correcto para `PreToolUse` es `hookSpecificOutput.permissionDecision` |

## Correcciones manuales al código

Ninguna. Todo el código de producción y de pruebas salió de Claude Code, incluida la
corrección de bugs propios del arnés (como el hook que bloqueaba cualquier commit a
`service/` cuando `mvn` no estaba en el PATH del proceso, confundiendo un problema de entorno
con una prueba realmente rota).

## Prompts o patrones que funcionaron

- Antes de escribir `spec/spec.md`, pedirle que *simulara numéricamente* cada hipótesis de
  regla de negocio contra los 200 casos dorados y contara coincidencias, en vez de inferir
  las reglas solo leyendo el RPG. Eso convirtió "creo que el legado hace X" en "X acierta
  200/200, Y falla en 4 casos" — evidencia, no lectura de código a ojo.
- Dejar que preguntara antes de decisiones ambiguas con impacto real (foco del subagente,
  cómo manejar un entorno sin Maven, cómo publicar la revisión del PR sin acceso a GitHub)
  en vez de que asumiera y seguramente le acertara.
