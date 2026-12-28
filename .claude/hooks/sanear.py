#!/usr/bin/env python3
"""Quita datos personales de una transcripción JSONL. Uso: sanear.py <origen> <destino> | --test"""
import getpass, json, re, sys
from pathlib import Path

CORREO = re.compile(r"(?<![\w.%+-])(?!noreply@anthropic\.com|cis@example\.com)[\w.%+-]+@[\w-]+(?:\.[\w-]+)*\.[A-Za-z]{2,}")
CUENTA = re.compile(r'(\\*"(?:accountUuid|organizationUuid|account)\\*"\s*:\s*\\*")[^"\\]+')
# Mismos patrones que pre-commit-guard.sh, más la comilla escapada del JSON.
SECRETO = re.compile(r"""((?:password|passwd|secret|api[_-]?key|token)\s*[:=]\s*\\*['"]?)[A-Za-z0-9/+_-]{8,}""", re.I)
CLAVE = re.compile(r"AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{30,}")
OTRO_CANDIDATO = re.compile(r"candidato/(?!alejandro-gomez)[\w-]+")

# Textos extra que ningún patrón puede adivinar (nombres, fragmentos de ids): uno por línea, sin versionar.
LOCALES = Path(__file__).with_name("sanear.local")


def sanear(texto, usuario, extra=()):
    texto = CUENTA.sub(r"\1[CUENTA]", texto)
    texto = CORREO.sub("[CORREO]", texto)
    texto = CLAVE.sub("[SECRETO]", SECRETO.sub(r"\1[SECRETO]", texto))
    texto = OTRO_CANDIDATO.sub("candidato/[OTRO]", texto)
    for termino in extra:
        texto = re.sub(re.escape(termino), "[OCULTO]", texto, flags=re.I)
    return re.sub(rf"(?<![A-Za-z0-9]){re.escape(usuario)}(?![A-Za-z0-9])", "usuario", texto, flags=re.I)


def test():
    s = sanear('{"accountUuid":"ab-1","x":"{\\"organizationUuid\\":\\"cd-2\\"}","m":"yo.a+b@mail.com noreply@anthropic.com",'
               '"p":"/home/pepe/x -home-pepe-y PEPE pepes","k":"password=changeme123 api_key: \\"example9999\\"","r":"candidato/Otra-Persona candidato/alejandro-gomez","z":"de PERENGANO"}', "pepe", ["perengano"])
    json.loads(s)
    for malo in ("ab-1", "cd-2", "yo.a", "mail.com", "/pepe/", "-pepe-", "PEPE", "Otra-Persona", "PERENGANO", "changeme123", "example9999"):
        assert malo not in s, malo
    for bueno in ("noreply@anthropic.com", "pepes", "candidato/alejandro-gomez"):
        assert bueno in s, bueno
    print("ok")


if __name__ == "__main__":
    if sys.argv[1:] == ["--test"]:
        test()
    else:
        extra = LOCALES.read_text(encoding="utf-8").split("\n") if LOCALES.exists() else []
        with open(sys.argv[1], encoding="utf-8") as f:
            limpio = sanear(f.read(), getpass.getuser(), [t.strip() for t in extra if t.strip()])
        for linea in limpio.splitlines():
            if linea.strip():
                json.loads(linea)  # si el saneo rompe el JSON, falla y no se escribe nada
        with open(sys.argv[2], "w", encoding="utf-8") as f:
            f.write(limpio)
