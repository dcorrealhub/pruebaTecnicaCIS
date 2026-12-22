#!/usr/bin/env python3
"""Impide commits con secretos.

- Como hook PreToolUse de Claude Code: recibe el comando por stdin y revisa todo lo
  pendiente (staged, sin stage y sin seguimiento), porque un mismo comando puede
  encadenar `git add` y `git commit`.
- Como pre-commit de git (`--staged`): revisa solo lo que entra en el commit.

Sale con 2 para bloquear. Ante un error interno también bloquea.
"""
import json
import os
import re
import subprocess
import sys

from patrones_secretos import buscar

COMMIT = re.compile(r"\bgit\b[^|;&\n]*\bcommit\b")
PROHIBIDOS = re.compile(r"(?:^|/)(?:\.env(?:\.(?!example$)[^/]+)?|id_(?:rsa|ed25519|ecdsa)|[^/]+\.(?:pem|p12|pfx|jks|key))$")
FRAGMENTO = re.compile(r"^@@ -\S+ \+(\d+)")


def git(*args):
    return subprocess.run(
        ["git", "-c", "core.quotePath=false", *args], check=True, capture_output=True
    ).stdout.decode("utf-8", "replace")


def lineas_agregadas(*opciones):
    """Produce (archivo, número, texto) por cada línea agregada en el diff."""
    archivo, numero, en_cabecera = "", 0, False
    diff = git("diff", "--no-color", "--no-ext-diff", "--no-prefix", "-U0", "--diff-filter=d", *opciones)
    for linea in diff.split("\n"):
        if linea.startswith("diff --git "):
            en_cabecera = True
        elif en_cabecera and linea.startswith("+++ "):
            archivo = linea[4:].rstrip("\t")
        elif FRAGMENTO.match(linea):
            en_cabecera = False
            numero = int(FRAGMENTO.match(linea).group(1))
        elif not en_cabecera and linea.startswith("+"):
            yield archivo, numero, linea[1:]
            numero += 1


def revisar(solo_staged):
    os.chdir(git("rev-parse", "--show-toplevel").strip())
    lineas = list(lineas_agregadas("--cached"))
    archivos = set(git("diff", "--cached", "--name-only", "--diff-filter=d", "-z").split("\0"))
    if not solo_staged:
        lineas += lineas_agregadas()
        archivos |= set(git("diff", "--name-only", "--diff-filter=d", "-z").split("\0"))
        nuevos = [n for n in git("ls-files", "--others", "--exclude-standard", "-z").split("\0") if n]
        archivos |= set(nuevos)
        for nombre in nuevos:
            if os.path.isfile(nombre) and not os.path.islink(nombre):
                with open(nombre, encoding="utf-8", errors="replace") as contenido:
                    lineas += [(nombre, i, t) for i, t in enumerate(contenido, 1)]

    hallazgos = {f"{a}: archivo de credenciales" for a in archivos if PROHIBIDOS.search(a)}
    for archivo, numero, texto in lineas:
        hallazgos |= {f"{archivo}:{numero}: {tipo}" for tipo in buscar(texto, archivo)}
    return sorted(hallazgos)


def main():
    solo_staged = "--staged" in sys.argv
    if not solo_staged:
        evento = json.load(sys.stdin)
        if not COMMIT.search(evento.get("tool_input", {}).get("command", "")):
            return 0
        os.chdir(os.environ.get("CLAUDE_PROJECT_DIR") or evento.get("cwd") or ".")
    hallazgos = revisar(solo_staged)
    if not hallazgos:
        return 0
    print("Commit bloqueado: posibles secretos.\n  " + "\n  ".join(hallazgos), file=sys.stderr)
    print("Usa variables de entorno. Si el secreto era real, revócalo: quitarlo del archivo no basta.", file=sys.stderr)
    return 2


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as error:  # Falla cerrado: sin revisión no hay commit.
        print(f"Commit bloqueado: falló la detección de secretos ({type(error).__name__}).", file=sys.stderr)
        sys.exit(2)
