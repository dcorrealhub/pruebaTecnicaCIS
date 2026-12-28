# Arnés de agentes R2

## Herramientas y flujo

- OpenCode es el coordinador local. `AGENTS.md` es la guía común; OpenCode descubre el subagente, skill y comando bajo `.opencode/`.
- Ejecuta `opencode` desde la raíz del repo y usa `/migrate-rpg <alcance>`. El comando caracteriza primero, genera solo con alcance confirmado, valida y delega revisión de solo lectura a `parity-reviewer`.
- GitHub Copilot recibe `.github/copilot-instructions.md`. En una instalación compatible, selecciona `legacy-parity-reviewer` para una revisión independiente; compara sus hallazgos con los de OpenCode y decide una persona.
- Registra decisiones, propuestas descartadas y evidencia en `AI_LOG.md`. No commits ni push sin autorización.

## Instalar y verificar el hook local

Requisitos locales: Git, Java 21, Maven 3.9+ y Gitleaks. Desde la raíz del repositorio, configura Git para usar el hook:

```sh
git config core.hooksPath .githooks
git config --get core.hooksPath
```

El script se versiona con modo ejecutable para Linux/macOS y Git for Windows lo ejecuta mediante Bash incluido.

Al hacer un commit, `.githooks/pre-commit` bloquea si `service/` contiene cambios de trabajo que difieren del índice o fuentes sin seguimiento. Luego ejecuta `gitleaks git --staged --redact --config .gitleaks.toml` y `mvn -B -f service/pom.xml verify`. Así las pruebas se corren solo cuando el árbol de trabajo del servicio coincide con el contenido preparado. Si una herramienta falta, Gitleaks encuentra secretos o Maven falla, devuelve un estado distinto de cero y Git cancela el commit. La CI de `.github/workflows/ci.yml` usa la misma configuración para conservar las reglas adicionales en GitHub Actions.

`.gitleaks.toml` extiende las reglas predeterminadas con detección de asignaciones de contraseñas comunes (variables, YAML, Java, SQL y URL JDBC). Solo exceptúa el valor exacto `cambia-esto-localmente` en `.env.example`.

## Reglas RETCES01

Para paridad actual, usa `spec/spec.md`, el RPG y las 200 filas doradas; no cambies el oráculo ni adoptes reglas de negocio alternativas implícitamente. Toda diferencia debe quedar explicada en `reports/paridad.md`. En particular, el valor absoluto saldo/embargos, el truncamiento del 90%, la antigüedad por año-mes y el calendario embebido son comportamientos caracterizados, no decisiones de política nuevas.

## Limitaciones frente a Claude Code y estado de validación

El README de la evaluación pide explícitamente `CLAUDE.md` y `.claude/` para Claude Code. Este arnés usa formatos nativos de OpenCode (`.opencode/`) y Copilot (`.github/`); no implementa ni promete compatibilidad con los comandos, agentes o hooks de Claude Code. `AGENTS.md` comparte instrucciones, pero no sustituye los artefactos `.claude/` que exige literalmente esa rúbrica.

La detección de agentes, comando y skill de OpenCode se probó con OpenCode 2.6.7. La selección/ejecución del perfil de Copilot requiere que GitHub Copilot esté instalado y autenticado en el cliente compatible; no se debe confundir la validación del formato con una prueba de runtime. El detalle de lo ejecutado y pendiente está en `sessions/R2_validation.md`.
