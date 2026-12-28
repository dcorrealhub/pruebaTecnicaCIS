#!/usr/bin/env python3
"""Compara resultados reales contra golden. Exit 1 si hay diferencias."""
import argparse, csv, sys, os
from decimal import Decimal, InvalidOperation

def fecha(v):
    v = (v or "").strip()
    return "" if v in ("", "0001-01-01") else v

def monto(v):
    v = (v or "").strip()
    try:
        return str(Decimal(v or "0").normalize() + 0) if Decimal(v or "0") != 0 else "0"
    except InvalidOperation:
        return v

def rows(path, cols):
    with open(path, newline="", encoding="utf-8") as f:
        rd = csv.DictReader(f)
        falt = [c for c in cols if c not in (rd.fieldnames or [])]
        if falt:
            sys.exit(f"error: {path} no tiene las columnas {', '.join(falt)} (requeridas: {', '.join(cols)})")
        return {r["caso_id"]: r for r in rd}

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--golden", required=True); p.add_argument("--actual", required=True)
    p.add_argument("--out", default="reports/paridad-auto.md")
    a = p.parse_args()
    try:
        g = rows(a.golden, ("caso_id", "esperado_codigo", "esperado_monto_aprobado", "esperado_fecha_valoracion"))
        act = rows(a.actual, ("caso_id", "codigo", "monto_aprobado", "fecha_valoracion"))
    except SystemExit as e:
        print(e.code, file=sys.stderr); sys.exit(2)
    diffs = []
    for cid, r in g.items():
        o = act.get(cid)
        if o is None:
            diffs.append((cid, "caso", "presente", "ausente")); continue
        for campo, exp, got in (
            ("codigo", r["esperado_codigo"].strip(), (o.get("codigo") or "").strip()),
            ("monto_aprobado", monto(r["esperado_monto_aprobado"]), monto(o.get("monto_aprobado"))),
            ("fecha_valoracion", fecha(r["esperado_fecha_valoracion"]), fecha(o.get("fecha_valoracion"))),
        ):
            if exp != got:
                diffs.append((cid, campo, exp, got))
    ok = len(g) - len({d[0] for d in diffs})
    print(f"{ok}/{len(g)} coinciden")
    os.makedirs(os.path.dirname(a.out) or ".", exist_ok=True)
    with open(a.out, "w", encoding="utf-8") as f:
        f.write(f"# Paridad RPG-Java\n\n{ok}/{len(g)} coinciden\n\n")
        if diffs:
            f.write("| caso_id | campo | esperado | obtenido |\n|---|---|---|---|\n")
            for d in diffs:
                f.write("| " + " | ".join(x or "(vacío)" for x in d) + " |\n")
    sys.exit(1 if diffs else 0)

main()
