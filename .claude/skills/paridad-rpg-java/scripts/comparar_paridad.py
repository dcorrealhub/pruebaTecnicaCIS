#!/usr/bin/env python3
"""Compara resultados de una migración con casos dorados y clasifica cada diferencia.

Imprime un informe en Markdown. Sale con 0 si todo coincide o está documentado,
con 1 si hay diferencias sin explicar y con 2 si los archivos no son válidos.
"""
import argparse
import csv
import sys

PREFIJO = "esperado_"


def leer(ruta, llave):
    with open(ruta, newline="", encoding="utf-8") as archivo:
        lector = csv.DictReader(archivo)
        columnas = lector.fieldnames or []
        if llave not in columnas:
            raise ValueError(f"{ruta}: falta la columna {llave}")
        filas = {}
        for fila in lector:
            if fila[llave] in filas:
                raise ValueError(f"{ruta}: {fila[llave]} está repetido")
            filas[fila[llave]] = {k: (v or "").strip() for k, v in fila.items() if k}
    return columnas, filas


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dorado", required=True)
    parser.add_argument("--actual", required=True)
    parser.add_argument("--diferencias", help="CSV con las diferencias aceptadas y su decisión")
    parser.add_argument("--llave", default="caso_id")
    args = parser.parse_args()

    columnas, dorado = leer(args.dorado, args.llave)
    campos = [c[len(PREFIJO):] for c in columnas if c.startswith(PREFIJO)]
    if not campos or not dorado:
        raise ValueError(f"{args.dorado}: no tiene casos o columnas {PREFIJO}*")
    columnas_actual, actual = leer(args.actual, args.llave)
    declaradas = {}
    fuentes = [(args.actual, columnas_actual)]
    if args.diferencias:
        columnas_dif, declaradas = leer(args.diferencias, args.llave)
        fuentes.append((args.diferencias, columnas_dif))
        if "decision" not in columnas_dif:
            raise ValueError(f"{args.diferencias}: falta la columna decision")
    for ruta, presentes in fuentes:
        faltan = [c for c in campos if c not in presentes]
        if faltan:
            raise ValueError(f"{ruta}: faltan las columnas {', '.join(faltan)}")

    def valores(fila):
        return tuple(fila[c] for c in campos)

    coinciden, documentadas, fallas = 0, [], []
    for caso, fila in dorado.items():
        esperado = tuple(fila[PREFIJO + c] for c in campos)
        if caso not in actual:
            fallas.append((caso, "Sin resultado", esperado, ()))
            continue
        obtenido = valores(actual[caso])
        declarada = declaradas.get(caso)
        if obtenido == esperado:
            if declarada:
                fallas.append((caso, "Declaración obsoleta", esperado, obtenido))
            else:
                coinciden += 1
        elif declarada and declarada["decision"] and obtenido == valores(declarada):
            documentadas.append((caso, declarada["decision"], esperado, obtenido))
        else:
            fallas.append((caso, "No documentada", esperado, obtenido))
    fallas += [(c, "Sobrante", (), valores(actual[c])) for c in actual if c not in dorado]
    fallas += [(c, "Declaración sin caso dorado", (), valores(declaradas[c])) for c in declaradas if c not in dorado]

    print(f"Coinciden {coinciden} de {len(dorado)}. Documentadas: {len(documentadas)}. Fallas: {len(fallas)}.")
    for titulo, filas in (("Decisión", documentadas), ("Falla", fallas)):
        if filas:
            print(f"\n| Caso | {titulo} | Dorado | Obtenido |\n| --- | --- | --- | --- |")
            for caso, clase, esperado, obtenido in filas:
                textos = [", ".join(v or "(vacío)" for v in t) or "—" for t in (esperado, obtenido)]
                print(f"| {caso} | {clase} | {textos[0]} | {textos[1]} |")
    return 1 if fallas else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError) as error:
        print(f"Error: {error}", file=sys.stderr)
        sys.exit(2)
