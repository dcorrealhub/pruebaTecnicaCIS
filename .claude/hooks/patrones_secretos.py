"""Patrones de secretos compartidos por el bloqueo de commits y la exportación de sesiones."""
import re

TOKENS = [
    ("clave privada", re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----.*?(?:-----END [A-Z ]*PRIVATE KEY-----|\Z)", re.S)),
    ("token de GitHub", re.compile(r"\b(?:gh[pousr]_[A-Za-z0-9]{10,}|github_pat_\w{10,})")),
    ("token de GitLab", re.compile(r"\bglpat-[\w-]{10,}")),
    ("token de Slack", re.compile(r"\bxox[a-z]-[\w-]{10,}")),
    ("clave de API", re.compile(r"\b(?:sk-[\w-]{16,}|AIza[\w-]{30,})")),
    ("clave de AWS", re.compile(r"\b(?:AKIA|ASIA)[A-Z0-9]{16}\b")),
    ("JWT", re.compile(r"\beyJ[\w-]{8,}\.[\w-]{8,}(?:\.[\w-]*)?")),
]

CREDENCIAL_EN_URL = re.compile(r"(://[^\s:/@]+:)([^\s@/]+)@")

# clave = valor, clave: valor, "clave": "valor"
ASIGNACION = re.compile(
    r"""(?i)[\w.-]*(?:password|passwd|contrasena|secret|api[_-]?key|token)["']?\s*[:=]\s*(?P<valor>"[^"]*"|'[^']*'|[^\s,;#]+)"""
)
MARCADORES = re.compile(r"(?i)cambia-|changeme|ejemplo|example|censurad|<[^>]+>|^\*+$|^x+$")
CONFIGURACION = (".yml", ".yaml", ".properties", ".env", ".toml", ".ini", ".conf", ".json", ".xml", ".sh")


def es_literal(valor, es_configuracion):
    """Indica si el valor asignado parece una credencial escrita a mano."""
    entre_comillas = valor[:1] in "\"'"
    valor = valor.strip("\"'")
    if len(valor) < 4 or valor.startswith("$") or "${" in valor or MARCADORES.search(valor):
        return False
    # En código, un valor sin comillas es una expresión (token = leer()), no un literal.
    return entre_comillas or es_configuracion


def buscar(texto, archivo=""):
    """Devuelve los tipos de secreto que hay en el texto, sin exponer su valor."""
    hallazgos = [nombre for nombre, patron in TOKENS if patron.search(texto)]
    if any(es_literal(m.group(2), True) for m in CREDENCIAL_EN_URL.finditer(texto)):
        hallazgos.append("credencial en URL")
    nombre = archivo.rsplit("/", 1)[-1]
    es_configuracion = nombre.endswith(CONFIGURACION) or nombre.startswith(".env")
    if any(es_literal(m.group("valor"), es_configuracion) for m in ASIGNACION.finditer(texto)):
        hallazgos.append("credencial literal")
    return hallazgos
