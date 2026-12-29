#!/usr/bin/env bash
# Prueba guardia-commit.sh en un repositorio temporal, con un "mvn" simulado.
# Los secretos de ejemplo se arman por partes para que ningún analizador los confunda con reales.
set -uo pipefail

guardia="$(cd "$(dirname "$0")" && pwd)/guardia-commit.sh"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
repo="$tmp/repo"
mkdir -p "$tmp/bin" "$repo"/{legacy,golden,service,docs}
printf '#!/usr/bin/env bash\ntouch "%s/mvn-ejecutado"\n[ ! -f "%s/mvn-falla" ]\n' "$tmp" "$tmp" >"$tmp/bin/mvn"
chmod +x "$tmp/bin/mvn"
export PATH="$tmp/bin:$PATH" CLAUDE_PROJECT_DIR="$repo"

cd "$repo" || exit 1
git init -q -b main
git config user.name Prueba
git config user.email prueba@example.com
git config core.autocrlf false
echo base | tee legacy/p.rpgle golden/casos.csv service/A.java README.md >/dev/null
printf '.env\n' >.gitignore
git add -A && git commit -qm base

fallos=0
total=0
# probar <descripción> <código esperado> <texto esperado en el error> [comando]
probar() {
  local cmd=${4:-'git commit -m \"x\"'} error codigo
  error=$(printf '{"tool_name":"Bash","tool_input":{"command":"%s","description":"d"}}' "$cmd" | bash "$guardia" 2>&1 >/dev/null)
  codigo=$?
  total=$((total + 1))
  if [ "$codigo" -eq "$2" ] && [[ "$error" == *"$3"* ]]; then
    echo "OK    $1"
  else
    echo "FALLA $1 (código $codigo, esperado $2): $error"
    fallos=$((fallos + 1))
  fi
}
limpiar() {
  git reset -q --hard
  git clean -fdxq
  rm -f "$tmp/mvn-falla" "$tmp/mvn-ejecutado"
}

echo x >>README.md
probar "bloquea commits en main" 2 "protegida"
git switch -qc trabajo
probar "permite un cambio normal" 0 ""
limpiar

echo x >>legacy/p.rpgle
probar "bloquea cambios en legacy" 2 "archivos protegidos"
probar "ignora comandos que no son commit" 0 "" 'git status'
probar "ignora otros comandos de git" 0 "" 'git log --oneline'
probar "detecta git -C con ruta" 2 "archivos protegidos" 'git -C \"C:\\\\nueva carpeta\" commit -m x'
probar "detecta commit encadenado" 2 "archivos protegidos" 'git add -A && git commit -m x'
probar "detecta commit en otra línea" 2 "archivos protegidos" 'cd repo\ngit commit -m x'
limpiar
rm golden/casos.csv
probar "bloquea borrar los casos dorados" 2 "archivos protegidos"
limpiar

valor="Zx9""kLm2Qw"
printf 'password: %s\n' "$valor" >app.yml
probar "bloquea una contraseña en un archivo nuevo" 2 "credencial"
error=$(printf '{"tool_input":{"command":"git commit"}}' | bash "$guardia" 2>&1)
total=$((total + 1))
if [[ "$error" == *"$valor"* ]]; then echo "FALLA muestra el valor del secreto"; fallos=$((fallos + 1)); else echo "OK    no muestra el valor del secreto"; fi
git add app.yml && printf 'limpio: si\n' >app.yml
probar "bloquea un secreto preparado y luego borrado del disco" 2 "credencial"
limpiar
printf 'String apiKey = "%s";\n' "$valor" >B.java
probar "bloquea una credencial en Java" 2 "credencial"
limpiar
printf '%s%s\n' 'ghp''_' "$(printf 'a%.0s' {1..36})" >n.txt
probar "bloquea un token de GitHub" 2 "token"
limpiar
printf -- '-----BEGIN %s KEY-----\n' 'RSA PRIVATE' >n.txt
probar "bloquea una llave privada" 2 "llave privada"
limpiar
echo A=1 >.env && git add -f .env
probar "bloquea .env agregado a la fuerza" 2 "archivos sensibles"
limpiar
printf 'url: jdbc%s//db/x?password=%s\n' ':postgresql:' "$valor" >app.yml
probar "bloquea una contraseña en una URL de conexión" 2 "URL de conexión"
limpiar
cp "$guardia" "${guardia%/*}/probar-guardia.sh" .
probar "no se bloquea por su propio código" 0 ""
limpiar
printf 'spring:\n  password: ${DB_PASSWORD}\n  username: ${DB_USER}\n' >app.yml
probar "permite variables de entorno" 0 ""
limpiar

echo x >>service/A.java
probar "permite el servicio con pruebas verdes" 0 ""
total=$((total + 1))
if [ -f "$tmp/mvn-ejecutado" ]; then echo "OK    ejecutó las pruebas"; else echo "FALLA no ejecutó las pruebas"; fallos=$((fallos + 1)); fi
touch "$tmp/mvn-falla"
probar "bloquea el servicio con pruebas fallidas" 2 "falló"

echo "$((total - fallos)) de $total pruebas correctas"
[ "$fallos" -eq 0 ]
