#!/usr/bin/env bash
# Demuestra cada bloqueo en un repositorio temporal. No toca el repositorio real.
# Maven se simula: aquí se prueba el hook, no el servicio.
set -u

origen=$(cd "$(dirname "$0")/../.." && pwd)
temporal=$(mktemp -d)
trap 'rm -rf "$temporal"' EXIT
fallos=0

repo="$temporal/repo"
migraciones=service/src/main/resources/db/migration
mkdir -p "$repo/golden" "$repo/$migraciones" "$temporal/bin"
cp -r "$origen/.githooks" "$repo/.githooks"
mkdir -p "$repo/.claude" && cp -r "$origen/.claude/hooks" "$repo/.claude/hooks"
chmod +x "$repo/.githooks/pre-commit" "$repo/.githooks/commit-msg"
printf '#!/usr/bin/env bash\necho "[ERROR] prueba simulada"\nexit "${MVN_SIMULADO:-0}"\n' >"$temporal/bin/mvn"
chmod +x "$temporal/bin/mvn"
export PATH="$temporal/bin:$PATH" CLAUDE_PROJECT_DIR="$repo"

cd "$repo" || exit 1
git init -q -b main .
git config user.name prueba && git config user.email prueba@test.local
git config core.autocrlf false && git config commit.gpgsign false
echo base >golden/casos.csv && echo base >"$migraciones/V1__base.sql"
git add -A && git commit -q -m inicial
git config core.hooksPath .githooks
git switch -q -c feature/prueba

comprobar() { # descripción, esperado (pasa|bloquea), texto esperado en el motivo, comando...
  local descripcion=$1 esperado=$2 texto=$3 salida estado
  shift 3
  if salida=$("$@" 2>&1); then estado=pasa; else estado=bloquea; fi
  if [ "$estado" = "$esperado" ] && [[ "$salida" == *"$texto"* ]]; then
    printf 'OK     %-8s %s\n' "$estado" "$descripcion"
  else
    printf 'FALLA  %-8s %s\n%s\n' "$estado" "$descripcion" "$salida"
    fallos=$((fallos + 1))
  fi
}

intentar() { # archivo, contenido, mensaje: prepara el cambio, intenta el commit y limpia
  local estado
  mkdir -p "$(dirname "$1")" && printf '%s\n' "$2" >"$1"
  git add -f -- "$1"
  git commit -q -m "$3"
  estado=$?
  git reset -q --hard HEAD
  return $estado
}

en_main() { git switch -q main; intentar "$@"; local e=$?; git switch -q feature/prueba; return $e; }
pruebas_rojas() { MVN_SIMULADO=1 intentar "$@"; }
claude() { printf '%s' "$1" | bash .claude/hooks/proteger-repo.sh; }
sin_hooks() { git config --unset core.hooksPath; claude "$1"; local e=$?; git config core.hooksPath .githooks; return $e; }

valido='R2: docs(arnes): cambio de prueba'
# Los valores falsos se arman por partes para que ningún detector los marque en este archivo.
falso="Falsa$(printf '%s' 12345)Xy"

echo '== Hooks de Git'
comprobar 'commit correcto'                 pasa    ''                 intentar notas.md hola "$valido"
comprobar 'commit en main'                  bloquea 'main'             en_main notas.md hola2 "$valido"
comprobar 'asunto sin formato'              bloquea 'asunto debe ser'  intentar a.md hola 'cambios varios'
comprobar 'asunto de más de 50'             bloquea 'máximo es 50'     intentar a.md hola 'R2: docs(arnes): descripción demasiado larga para pasar'
comprobar 'cambio en golden'                bloquea 'solo lectura'     intentar golden/casos.csv otro "$valido"
comprobar 'migración versionada'            bloquea 'no se modifica'   intentar "$migraciones/V1__base.sql" otro "$valido"
comprobar 'migración nueva'                 pasa    ''                 intentar "$migraciones/V2__nueva.sql" 'SELECT 1;' "$valido"
comprobar 'archivo .env'                    bloquea '.env no se'       intentar .env 'A=1' "$valido"
comprobar 'contraseña en YAML'              bloquea 'posible secreto'  intentar app.yml "password: $falso" "$valido"
comprobar 'contraseña en Java'              bloquea 'posible secreto'  intentar A.java "String password = \"$falso\";" "$valido"
comprobar 'variable de entorno en YAML'     pasa    ''                 intentar app.yml 'password: ${DB_PASSWORD}' "$valido"
comprobar 'servicio con pruebas en verde'   pasa    ''                 intentar service/A.java 'class A {}' "$valido"
comprobar 'servicio con pruebas en rojo'    bloquea 'no están en verde' pruebas_rojas service/B.java 'class B {}' "$valido"

echo '== Hook de Claude Code'
comprobar 'editar golden (ruta Windows)'    bloquea 'fuente de paridad' claude '{"tool_name":"Edit","tool_input":{"file_path":"C:\\repo\\golden\\casos.csv","old_string":"a"}}'
comprobar 'editar migración versionada'     bloquea 'ya está versionada' claude "{\"tool_name\":\"Write\",\"tool_input\":{\"file_path\":\"$repo/$migraciones/V1__base.sql\",\"content\":\"x\"}}"
comprobar 'crear migración nueva'           pasa    ''                 claude "{\"tool_name\":\"Write\",\"tool_input\":{\"file_path\":\"$repo/$migraciones/V9__otra.sql\",\"content\":\"x\"}}"
comprobar 'editar código del servicio'      pasa    ''                 claude '{"tool_name":"Edit","tool_input":{"file_path":"C:\\repo\\service\\A.java"}}'
comprobar 'commit con --no-verify'          bloquea 'saltarse'         claude '{"tool_name":"Bash","tool_input":{"command":"git commit -m \"R2: docs: x\" --no-verify"}}'
comprobar 'commit con -n'                   bloquea 'saltarse'         claude '{"tool_name":"PowerShell","tool_input":{"command":"git -C repo commit -n -m \"R2: docs: x\""}}'
comprobar 'desactivar hooks con -c'         bloquea 'saltarse'         claude '{"tool_name":"Bash","tool_input":{"command":"git -c core.hooksPath=/dev/null commit -m \"R2: docs: x\""}}'
comprobar 'saltarse en varias líneas'       bloquea 'saltarse'         claude '{"tool_name":"Bash","tool_input":{"command":"cd repo\ngit commit --no-verify -m \"R2: docs: x\""}}'
comprobar 'commit seguido de log -n'        pasa    ''                 claude '{"tool_name":"Bash","tool_input":{"command":"git commit -m \"R2: docs: x\" && git log -n 3"}}'
comprobar 'commit normal'                   pasa   ''                 claude '{"tool_name":"Bash","tool_input":{"command":"git commit -m \"R2: docs: explica --no-verify\""}}'
comprobar 'commit con hooks inactivos'      bloquea 'no están activos' sin_hooks '{"tool_name":"Bash","tool_input":{"command":"git commit -m \"R2: docs: x\""}}'
comprobar 'comando sin relación'            pasa    ''                 claude '{"tool_name":"Bash","tool_input":{"command":"git log -n 5"}}'

echo
[ "$fallos" -eq 0 ] && echo 'Todos los bloqueos funcionan.' || echo "$fallos comprobaciones fallaron."
exit "$((fallos > 0))"
