#!/usr/bin/env bash
# Hook PreToolUse de Claude Code. Bloquea (exit 2):
#   1. git commit cuyo mensaje no empiece con R1: a R4:
#   2. git commit con .env o una credencial reconocible en el índice
#   3. git push
# Solo necesita bash, awk, grep y git. No cubre commits hechos a mano fuera de Claude Code.
set -u

# Se ubica el repo desde el script: el comando puede ejecutarse desde cualquier carpeta.
REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PREFIJO='^R[1-4]:'
SEP=$'\001'

bloquear() {
  echo "BLOQUEADO por guardia-git: $1" >&2
  exit 2
}

# Extrae y des-escapa el campo "command" del JSON que llega por stdin.
leer_comando() {
  awk '
    { json = json $0 "\n" }
    END {
      if (!match(json, /"command"[ \t\n]*:[ \t\n]*"/)) exit
      for (i = RSTART + RLENGTH; i <= length(json); i++) {
        c = substr(json, i, 1)
        if (c == "\"") break
        if (c == "\\") {
          c = substr(json, ++i, 1)
          if (c == "n") c = "\n"; else if (c == "t") c = "\t"; else if (c == "r") c = ""
        }
        printf "%s", c
      }
    }'
}

# Parte el comando en órdenes (; & | y salto de línea fuera de comillas). El cuerpo de un heredoc no es una
# orden: se descarta y su primera línea queda anotada como HEREDOC=<línea> en la orden que lo abre.
separar_ordenes() {
  awk -v sep="$SEP" '
    { lineas[NR] = $0 }
    END {
      for (n = 1; n <= NR; n++) {
        linea = lineas[n]
        for (i = 1; i <= length(linea); i++) {
          c = substr(linea, i, 1)
          # $(cat <<EOF abre un heredoc aun estando entre comillas.
          if (substr(linea, i, 2) == "<<" && substr(linea, 1, i - 1) ~ /\$\(cat[ \t]*$/) {
            resto = substr(linea, i + 2); sub(/^-?[ \t]*["\047]?/, "", resto)
            if (match(resto, /^[A-Za-z_][A-Za-z0-9_]*/)) fin[++pendientes] = substr(resto, 1, RLENGTH)
            printf "<<"; i++; continue
          }
          if (comilla == "") {
            if (c == "\"" || c == "\047") comilla = c
            else if (c == ";" || c == "&" || c == "|") { printf "%s", sep; continue }
            else if (substr(linea, i, 2) == "<<" && substr(linea, i + 2, 1) != "<") {
              resto = substr(linea, i + 2); sub(/^-?[ \t]*["\047]?/, "", resto)
              if (match(resto, /^[A-Za-z_][A-Za-z0-9_]*/)) fin[++pendientes] = substr(resto, 1, RLENGTH)
            }
          } else if (c == comilla) comilla = ""
          printf "%s", c
        }
        for (h = 1; h <= pendientes; h++) {
          primera = ""
          while (++n <= NR) {
            cuerpo = lineas[n]; sub(/^\t+/, "", cuerpo)
            if (cuerpo == fin[h]) break
            if (primera == "") primera = lineas[n]
          }
          printf " HEREDOC=%s", primera
        }
        pendientes = 0
        if (comilla == "") printf "%s", sep; else printf " "
      }
    }'
}

# Devuelve el subcomando de una orden git (commit, push, add...), saltando variables y opciones globales.
subcomando_git() {
  local patron='^[[:space:]({]*([A-Za-z_][A-Za-z0-9_]*=[^[:space:]]*[[:space:]]+)*git(\.exe)?'
  patron+='([[:space:]]+(-[Cc][[:space:]]+("[^"]*"|'\''[^'\'']*'\''|[^[:space:]]+)|--?[A-Za-z][^[:space:]]*))*'
  patron+='[[:space:]]+([a-z][a-z-]*)'
  [[ $1 =~ $patron ]] && echo "${BASH_REMATCH[6]}"
}

primera_linea_del_mensaje() {
  local orden=$1
  local con_comillas='(^|[[:space:]])(-[a-zA-Z]*m|--message)(=|[[:space:]]*)("([^"]*)"?|'\''([^'\'']*)'\'')'
  local desde_archivo='(^|[[:space:]])(-F|--file)(=|[[:space:]]*)([^[:space:]]+)'

  if [[ $orden =~ $con_comillas ]]; then
    local mensaje="${BASH_REMATCH[5]}${BASH_REMATCH[6]}"
    if [[ $mensaje == '$(cat'* && $orden == *HEREDOC=* ]]; then mensaje="${orden#*HEREDOC=}"; fi
    echo "$mensaje"
  elif [[ $orden =~ $desde_archivo ]]; then
    local archivo="${BASH_REMATCH[4]//[\"\']/}"
    if [[ $archivo == "-" ]]; then
      [[ $orden == *HEREDOC=* ]] && echo "${orden#*HEREDOC=}"
    else
      head -n 1 "$archivo" 2>/dev/null || head -n 1 "$REPO/$archivo" 2>/dev/null
    fi
  elif [[ $orden == *--amend* && $orden == *--no-edit* ]]; then
    git -C "$REPO" log -1 --format=%s
  fi
}

revisar_indice() {
  local orden=$1
  local rango=(--cached)
  # commit -a incluye cambios que aún no están en el índice.
  [[ $orden =~ (^|[[:space:]])(-[b-zA-Z]*a[a-zA-Z]*|--all)([[:space:]=\"\']|$) ]] && rango=(HEAD)

  local env_versionado
  env_versionado=$(git -C "$REPO" diff "${rango[@]}" --name-only --diff-filter=ACMR 2>/dev/null |
    grep -E '(^|/)\.env(\.[^/]*)?$' | grep -vE '(^|/)\.env\.example$')
  [[ -n $env_versionado ]] && bloquear "hay un archivo de entorno en el índice: $env_versionado"

  # Solo líneas agregadas; se informa el archivo, nunca el valor encontrado.
  local conocidas='AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----|gh[pousr]_[A-Za-z0-9]{36}'
  conocidas+='|glpat-[A-Za-z0-9_-]{20}|xox[abpr]-[A-Za-z0-9-]{10,}|eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}\.'
  conocidas+='|://[^/:@ ]+:[^/@ $<{]{3,}@'
  local claves='(password|passwd|pwd|secret|api[_-]?key|access[_-]?key|token)[A-Za-z0-9_-]*'
  local asignada="${claves}[\"']?[[:space:]]*[:=][[:space:]]*[\"'][^\"'\$<{ ]{6,}[\"']"
  local sin_comillas="^\\+[[:space:]]*[A-Za-z0-9_.-]*${claves}[[:space:]]*[:=][[:space:]]*[^\$<{\"'[:space:]]{6,}[[:space:]]*\$"

  local archivo agregadas
  while IFS= read -r archivo; do
    agregadas=$(git -C "$REPO" diff "${rango[@]}" -U0 -- "$archivo" 2>/dev/null | grep -E '^\+' | grep -vE '^\+\+\+ ')
    if grep -qE -e "$conocidas" <<<"$agregadas" || grep -qiE -e "$asignada" <<<"$agregadas"; then
      bloquear "posible credencial en '$archivo'. Quítala y usa una variable de entorno."
    fi
    if [[ $archivo =~ (\.ya?ml|\.properties|\.env[^/]*)$ ]] && grep -qiE -e "$sin_comillas" <<<"$agregadas"; then
      bloquear "posible credencial en '$archivo'. Quítala y usa una variable de entorno."
    fi
  done < <(git -C "$REPO" diff "${rango[@]}" --name-only --diff-filter=ACMR 2>/dev/null)
}

comando=$(leer_comando)
[[ $comando == *git* ]] || exit 0

prepara_indice=""
while IFS= read -r -d "$SEP" orden || [[ -n $orden ]]; do
  case "$(subcomando_git "$orden")" in
    push)
      bloquear "git push no está permitido. La entrega la decide la persona responsable."
      ;;
    add | rm | mv)
      prepara_indice="si"
      ;;
    commit)
      # El hook corre antes del comando: un 'git add' encadenado aún no estaría en el índice que se revisa.
      [[ -n $prepara_indice ]] && bloquear "ejecuta 'git add' y 'git commit' en comandos separados."
      mensaje=$(primera_linea_del_mensaje "$orden")
      [[ $mensaje =~ $PREFIJO ]] || bloquear "el mensaje del commit debe empezar con R1:, R2:, R3: o R4:."
      revisar_indice "$orden"
      ;;
  esac
done < <(printf '%s\n' "$comando" | separar_ordenes)

exit 0
