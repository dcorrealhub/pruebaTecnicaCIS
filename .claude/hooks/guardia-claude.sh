#!/bin/sh
# PreToolUse (Bash y PowerShell): impide que Claude se salte el pre-commit.
# Recibe el JSON de la herramienta por la entrada estándar. Código 2 = bloquear.
#
# Bloquea: git commit con --no-verify o -n (también agrupados o abreviados),
# cambiar o anular core.hooksPath, y hacer commit si el pre-commit no está activo.
# Evita descuidos; no pretende frenar a quien quiera evadirlo (alias, scripts).
HOOKS=.claude/hooks/git

negar() {
  echo "BLOQUEADO por guardia-claude: $1" >&2
  exit 2
}

entrada=$(cat)
case "$entrada" in
  *[Gg][Ii][Tt]*) ;;
  *) exit 0 ;;
esac

# Separa el comando en palabras respetando comillas: así un mensaje de commit que
# menciona --no-verify no se confunde con la opción. Imprime el veredicto.
veredicto=$(printf '%s\n' "$entrada" | awk -v permitido="$HOOKS" '
  { texto = texto $0 "\n" }

  function decodificar(s,   i, c, r) {          # cadena JSON -> texto
    for (i = 1; i <= length(s); i++) {
      c = substr(s, i, 1)
      if (c == "\"") return r
      if (c != "\\") { r = r c; continue }
      c = substr(s, ++i, 1)
      if (c == "n") r = r "\n"
      else if (c == "t" || c == "r") r = r " "
      else if (c == "u") {
        c = tolower(substr(s, i + 1, 4)); i += 4
        r = r (c == "0026" ? "&" : c == "0027" ? "\047" : c == "0022" ? "\"" : c == "003b" ? ";" : c == "002d" ? "-" : "?")
      }
      else r = r c
    }
    return r
  }

  function decidir(v) { if (v == "saltar" || fin == "") fin = v; if (v == "ruta" && fin != "saltar") fin = v }

  function revisar(s,   i, c, com, pal, hay, n, p) {   # divide en órdenes y palabras
    n = 0
    for (i = 1; i <= length(s) + 1; i++) {
      c = i > length(s) ? "\n" : substr(s, i, 1)
      if (com != "") {
        if (c == com && i <= length(s)) { com = ""; continue }
        if (i > length(s)) com = ""
        else {
          if (c == escape && com == "\"") c = substr(s, ++i, 1)
          pal = pal c; continue
        }
      }
      if (c == "\"" || c == "\047") { com = c; hay = 1; continue }
      if (c == escape) { c = substr(s, ++i, 1); if (c != "\n") { pal = pal c; hay = 1 }; continue }
      if (c ~ /[ \t\n;&|()]/) {
        if (hay) { p[++n] = pal; pal = ""; hay = 0 }
        if (c !~ /[ \t]/) { orden(p, n); n = 0 }
        continue
      }
      pal = pal c; hay = 1
    }
  }

  function orden(p, n,   i, j, b, envoltura) {
    for (i = n + 1; i in p; i++) delete p[i]    # palabras sobrantes de una orden anterior
    for (i = 1; i <= n; i++) {
      b = tolower(p[i])
      if (b ~ /^(\$env:)?git_config/) decidir("ruta")
      if (b ~ /(^|[\/\\])(ba|z|da)?sh(\.exe)?$/ || b ~ /(^|[\/\\])(pwsh|powershell|cmd)(\.exe)?$/ || b ~ /^(eval|iex|invoke-expression)$/) envoltura = 1
      else if (envoltura && b ~ /[ \t]/ && b ~ /git/) revisar(p[i])
      if (b ~ /(^|[\/\\])git(\.exe)?$/) { git(p, i + 1, n); return }
    }
  }

  function git(p, i, n,   t, j, sub_, clave, valor, resto) {
    for (; i <= n; i++) {                       # opciones globales antes del subcomando
      t = p[i]
      if (t == "-c" || t == "--config-env") { if (tolower(p[i + 1]) ~ /^core\.hookspath/) decidir("ruta"); i++ }
      else if (tolower(t) ~ /^(-c|--config-env=)core\.hookspath/) decidir("ruta")
      else if (t ~ /^(-C|--git-dir|--work-tree|--namespace|--super-prefix)$/) i++
      else if (t !~ /^-/) break
    }
    sub_ = p[i]
    if (sub_ == "config") {
      for (j = i + 1; j <= n; j++) {
        t = tolower(p[j])
        if (t ~ /^(--)?(unset|remove-section|rename-section|edit)/ || t == "-e") resto = 1
        if (t ~ /^core(\.hookspath)?$/) { clave = 1; valor = p[j + 1] }
      }
      if (clave && (resto || (valor != "" && valor !~ /^-/ && valor != permitido))) decidir("ruta")
    }
    if (sub_ != "commit") return
    decidir("commit")
    for (j = i + 1; j <= n; j++) {
      t = p[j]
      if (t == "--") return
      if (t ~ /^--no-v/ && t !~ /^--no-verb/) decidir("saltar")
      else if (t ~ /^--(message|file|author|date|template|cleanup|trailer|fixup|squash|reuse-message|reedit-message|pathspec-from-file)$/) j++
      else if (t ~ /^-[a-zA-Z]/) j += cortas(substr(t, 2))
    }
  }

  function cortas(s,   k, c) {                  # -anm "x": n salta el hook; m consume el valor
    for (k = 1; k <= length(s); k++) {
      c = substr(s, k, 1)
      if (c == "n") decidir("saltar")
      if (c ~ /[mFCct]/) return k == length(s)
      if (c ~ /[Su]/) return 0
    }
    return 0
  }

  END {
    escape = texto ~ /"tool_name"[ \t]*:[ \t]*"PowerShell"/ ? "`" : "\\"
    if (!match(texto, /"tool_input"[ \t\n]*:/)) { print "ilegible"; exit }
    texto = substr(texto, RSTART)
    if (!match(texto, /"command"[ \t\n]*:[ \t\n]*"/)) { print "ilegible"; exit }
    revisar(decodificar(substr(texto, RSTART + RLENGTH)))
    print fin == "" ? "libre" : fin
  }') || negar "no se pudo analizar el comando."

case "$veredicto" in
  libre) exit 0 ;;
  saltar) negar "--no-verify y -n se saltan el pre-commit. Corrige lo que el hook señala; si de verdad hay que omitirlo, lo decide y ejecuta la persona." ;;
  ruta) negar "no se puede cambiar core.hooksPath: desactiva el pre-commit. El único valor permitido es $HOOKS." ;;
  commit) ;;
  *) negar "no se pudo analizar el comando." ;;
esac

cd "${CLAUDE_PROJECT_DIR:-.}" || negar "no se encontró el proyecto."
[ "$(git config --get core.hooksPath)" = "$HOOKS" ] ||
  negar "el pre-commit no está activo. Actívalo con: git config core.hooksPath $HOOKS"
[ -x "$HOOKS/pre-commit" ] ||
  negar "$HOOKS/pre-commit no existe o no es ejecutable; Git lo ignoraría. Corrígelo con: chmod +x $HOOKS/pre-commit"
exit 0
