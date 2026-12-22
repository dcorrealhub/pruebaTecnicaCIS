#!/usr/bin/env python3
"""Exporta la sesión de Claude Code a sessions/<fecha>-<id>.md.

Lo ejecutan los hooks Stop y SessionEnd, que envían por stdin un JSON con
`transcript_path`. Uso manual: exportar_transcripcion.py <transcripcion.jsonl>

Regenera el archivo completo en cada ejecución. Censura secretos y datos
personales antes de recortar, para que un secreto no quede partido a la vista.
"""
import json
import os
import re
import sys
from datetime import datetime
from pathlib import Path

from patrones_secretos import CREDENCIAL_EN_URL, TOKENS, censurar_credenciales

RAIZ = Path(__file__).resolve().parents[2]
MAX_ENTRADA = 3000
MAX_SALIDA = 1500

CENSURAS = [(patron, f"[{nombre.upper()} CENSURADO]") for nombre, patron in TOKENS] + [
    (CREDENCIAL_EN_URL, r"\1[CENSURADO]@"),
    (re.compile(r"(?i)\b(bearer\s+)[\w.~+/-]{12,}=*"), r"\1[CENSURADO]"),
    (re.compile(r"(?im)^(\s*(?:export\s+)?\w*(?:PASSWORD|SECRET|TOKEN|API_KEY)\w*\s*=\s*)(?!\$)\S+"), r"\1[CENSURADO]"),
    (re.compile(r"\b[\w.+-]+@[\w-]+(?:\.[\w-]+)*\.[A-Za-z]{2,}\b"), "[CORREO CENSURADO]"),
]


def censurar(texto):
    for patron, reemplazo in CENSURAS:
        texto = patron.sub(reemplazo, texto)
    texto = censurar_credenciales(texto)
    return texto.replace(str(RAIZ), ".").replace(str(Path.home()), "~")


def recortar(texto, maximo):
    if len(texto) <= maximo:
        return texto
    return f"{texto[:maximo]}\n… [recortado: {len(texto) - maximo} caracteres más]"


def bloque(texto):
    """Bloque de código con una valla más larga que cualquiera del contenido."""
    largo = max([2] + [len(v) for v in re.findall(r"`{3,}", texto)]) + 1
    valla = "`" * max(3, largo)
    return f"{valla}text\n{texto.rstrip()}\n{valla}"


def texto_de(contenido):
    if isinstance(contenido, str):
        return contenido
    return "\n".join(
        b.get("text", "") if b.get("type") == "text" else f"[{b.get('type')}]"
        for b in contenido or []
    )


def es_privado(entrada):
    """Lecturas de la carpeta personal ~/.claude: su salida no se publica."""
    crudo = json.dumps(entrada, ensure_ascii=False)
    return "~/.claude" in crudo or f"{Path.home()}/.claude" in crudo or "$HOME/.claude" in crudo


def leer(ruta):
    with open(ruta, encoding="utf-8") as archivo:
        for linea in archivo:
            try:
                yield json.loads(linea)
            except json.JSONDecodeError:
                continue  # última línea a medio escribir


def exportar(ruta):
    partes, privados = [], set()
    inicio = None
    for evento in leer(ruta):
        if evento.get("type") not in ("user", "assistant"):
            continue
        if evento.get("isMeta") or evento.get("isSidechain"):
            continue
        fecha = datetime.fromisoformat(evento["timestamp"].replace("Z", "+00:00")).astimezone()
        inicio = inicio or fecha
        contenido = evento["message"]["content"]
        if isinstance(contenido, str):
            contenido = [{"type": "text", "text": contenido}]
        for b in contenido:
            tipo = b.get("type")
            if tipo == "text" and b["text"].strip():
                autor = "Usuario" if evento["type"] == "user" else "Claude"
                partes.append(f"## {autor} · {fecha:%H:%M:%S}\n\n{censurar(b['text']).strip()}")
            elif tipo == "tool_use":
                if es_privado(b["input"]):
                    privados.add(b["id"])
                entrada = "\n".join(
                    f"{k}: {v if isinstance(v, str) else json.dumps(v, ensure_ascii=False)}"
                    for k, v in b["input"].items()
                )
                partes.append(f"**Herramienta: {b['name']}**\n\n{bloque(recortar(censurar(entrada), MAX_ENTRADA))}")
            elif tipo == "tool_result":
                if b.get("tool_use_id") in privados:
                    salida = "[omitida: contenido de la configuración personal ~/.claude]"
                else:
                    salida = recortar(censurar(texto_de(b.get("content"))), MAX_SALIDA)
                titulo = "Resultado (error)" if b.get("is_error") else "Resultado"
                partes.append(f"<details><summary>{titulo}</summary>\n\n{bloque(salida or '(sin salida)')}\n\n</details>")
    if not partes:
        return None

    sesion = Path(ruta).stem
    destino = RAIZ / "sessions" / f"{inicio:%Y-%m-%d}-{sesion[:8]}.md"
    encabezado = (
        f"# Sesión de Claude Code {sesion[:8]}\n\n"
        f"Inicio: {inicio:%Y-%m-%d %H:%M %z}. Generada por `.claude/hooks/exportar_transcripcion.py`: "
        "no editar a mano. Se censuran secretos, correos y rutas personales; las salidas largas se recortan "
        "y no se incluye el razonamiento interno del modelo."
    )
    destino.parent.mkdir(exist_ok=True)
    temporal = destino.with_suffix(f".{os.getpid()}.tmp")
    temporal.write_text("\n\n".join([encabezado] + partes) + "\n", encoding="utf-8")
    temporal.replace(destino)
    return destino


if __name__ == "__main__":
    origen = sys.argv[1] if len(sys.argv) > 1 else json.load(sys.stdin)["transcript_path"]
    exportar(origen)
