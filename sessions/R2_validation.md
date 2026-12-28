# R2 — Registro de validación del arnés

Registro resumido de las comprobaciones realizadas en Windows, desde la raíz de `pruebaTecnicaCIS`. No contiene transcripciones de razonamiento ni valores de prueba sensibles.

## Ejecutado

- OpenCode CLI: `opencode v2.6.7`. `opencode debug agents` descubre `parity-reviewer` como `subagent`; sus permisos efectivos incluyen lectura/glob, deniegan lectura de `.env`/`.env.*`, y deniegan `grep` por completo. En una prueba con `.env` sintético, la lectura fue denegada; el agente no tuvo herramienta grep disponible. No se consultó contenido de secretos.
- `/migrate-rpg` se ejecutó previamente en alcance de solo validación y cargó `rpg-java-parity`; el subagente informó que no tenía herramientas de escritura.
- Gitleaks `8.30.1`: la versión default no detectó cinco asignaciones sintéticas de contraseña (DB, YAML, Java, SQL y JDBC); `.gitleaks.toml` ahora detecta las cinco. En una prueba de hook con un AWS key sintético y esas cinco formas en un único archivo preparado, Gitleaks reportó 6 hallazgos y el hook devolvió exit 1 antes de Maven. El archivo se retiró.
- Allowlist de Gitleaks: `cambia-esto-localmente` en `.env.example` devuelve exit 0; el mismo valor en `config.yml` devuelve exit 1.
- Diagnóstico M2: `gitleaks git --staged` con un AWS key sintético aleatorio en un archivo preparado devolvió exit 1. Un reporte JSON con una contraseña sintética staged registró `src/synthetic.yml` como ruta, sin exponer el valor. `0 commits scanned` no significa que no haya escaneado el índice; el ejemplo AWS conocido de la prueba previa era allowlisted. El hook ya no canaliza el parche a `stdin`.
- CI/A3: `gitleaks detect --config .gitleaks.toml --no-git` reportó las cinco líneas sintéticas probadas y devolvió exit 1; el placeholder en `.env.example` devolvió exit 0. `.github/workflows/ci.yml` ahora pasa `/repo/.gitleaks.toml` a `detect`; CI no se ejecutó en GitHub.
- Hook/A2, en un repositorio fixture temporal fuera del proyecto: el camino limpio pasó Gitleaks e invocó un `mvn` simulado con `-B -f service/pom.xml verify`; un cambio de servicio sin preparar y una fuente de servicio sin seguimiento fueron bloqueados antes de Maven. Un fallo Maven simulado también fue propagado como bloqueo. No se creó ningún commit en el fixture.
- Sintaxis Bash: `bash -n .githooks/pre-commit` pasó. El índice registra `.githooks/pre-commit` con modo `100755`; Git for Windows/Git Bash ejecutó `git hook run pre-commit`.
- `git diff --check` pasó. No se modificó `service/`, `legacy/`, `golden/` ni `spec/spec.md`.

## Pendiente / no ejecutado

- No se repitió Maven real: habría escrito artefactos bajo `service/`, fuera del alcance autorizado en esta corrección. La validación Maven real exitosa que se registró en la prueba R2 anterior fue 1 prueba, 0 fallos, 0 errores. En esta revisión, el flujo sano se comprobó con un stub, no con Maven real.
- No se probó con un commit real la eliminación de un secreto ya presente en HEAD; no se creó commit para construir ese escenario. El escaneo de Gitleaks ahora opera sobre el índice, no sobre todas las líneas de un diff canalizado.
- Los dos comandos Git con pathspec de exclusión `.env*` usados por `/migrate-rpg` se comprobaron sintácticamente (exit 0); no se ejecutó una delegación completa con ellos.
- No se ejecutó la delegación completa con el nuevo paso de pasar el diff ni se corrió `/migrate-rpg` con generación/revisión.
- GitHub Copilot CLI no está instalado y la extensión `GitHub Copilot` no aparece instalada en VS Code; por eso sigue pendiente probar en runtime las instrucciones y el perfil R2. Esto no niega el uso de Copilot en R1.
- No se ejecutó CI en GitHub ni se hizo commit/push. No hay transcripciones completas: este archivo es un resumen de validación.
