#!/usr/bin/env python3
"""Compara la salida esperada del legado con la obtenida en Java, caso por caso.

Sirve para cualquier programa: los archivos, la clave y las columnas son parámetros.
Termina con 0 si todo coincide, 1 si hay diferencias y 2 si no se pudo comparar.
"""
import argparse
import csv
import sys
from decimal import Decimal, InvalidOperation


def no_comparable(motivo):
    # Se distingue de "hay diferencias": aquí el resultado no dice nada sobre la paridad.
    print(f"NO SE PUDO COMPARAR: {motivo}", file=sys.stderr)
    sys.exit(2)


def cargar(ruta, clave, columnas):
    try:
        with open(ruta, encoding="utf-8-sig", newline="") as archivo:
            lector = csv.DictReader(archivo)
            filas = list(lector)
    except (OSError, UnicodeDecodeError, csv.Error) as error:
        no_comparable(f"{ruta}: {error}")
    # Cero filas "coinciden" siempre: sería una paridad falsa.
    if not filas:
        no_comparable(f"{ruta} no tiene casos.")
    faltan = [c for c in [clave, *columnas] if c not in lector.fieldnames]
    if faltan:
        no_comparable(f"{ruta} no tiene las columnas {faltan}.")

    casos = {}
    for fila in filas:
        # Una celda ausente no es lo mismo que una vacía, que equivale a null.
        if None in fila or None in fila.values():
            no_comparable(f"{ruta}: la fila {fila[clave]!r} no tiene el número correcto de columnas.")
        # Con claves repetidas, una fila taparía a la otra y su diferencia se perdería.
        if fila[clave] in casos:
            no_comparable(f"{ruta}: la clave {fila[clave]!r} está repetida.")
        casos[fila[clave]] = fila
    sin_comparar = [c for c in lector.fieldnames if c not in [clave, *columnas]]
    return casos, sin_comparar


def avisar_sin_comparar(esperado, obtenido):
    # Es un aviso y no un error: las entradas del caso no se comparan. Pero una
    # salida olvidada debe verse. Se revisa cada archivo por separado porque la
    # misma columna puede tener nombres distintos.
    grupos = {
        "en ambos archivos": [c for c in esperado if c in obtenido],
        "solo en el esperado": [c for c in esperado if c not in obtenido],
        "solo en el obtenido": [c for c in obtenido if c not in esperado],
    }
    for lugar, columnas in grupos.items():
        print(f"AVISO, columnas sin comparar {lugar}: {', '.join(columnas) or 'ninguna'}.")


def iguales(esperado, obtenido, es_numero):
    if esperado == obtenido:
        return True
    if not es_numero:
        return False
    # 100 y 100.00 son el mismo importe. Vacío y 0, no.
    try:
        return Decimal(esperado) == Decimal(obtenido)
    except InvalidOperation:
        return False


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--esperado", required=True, help="CSV con la salida del legado")
    p.add_argument("--obtenido", required=True, help="CSV con la salida de Java")
    p.add_argument("--clave", required=True, help="columna que identifica el caso en ambos CSV")
    p.add_argument("--texto", nargs="*", default=[], metavar="ESPERADA=OBTENIDA")
    p.add_argument("--numero", nargs="*", default=[], metavar="ESPERADA=OBTENIDA")
    a = p.parse_args()

    pares = [(par.partition("="), False) for par in a.texto]
    pares += [(par.partition("="), True) for par in a.numero]
    if not pares:
        no_comparable("indica al menos una columna con --texto o --numero.")
    if any(not (e and o) for (e, _, o), _ in pares):
        no_comparable("cada columna se escribe ESPERADA=OBTENIDA.")

    esperados, sobran_e = cargar(a.esperado, a.clave, [e for (e, _, _), _ in pares])
    obtenidos, sobran_o = cargar(a.obtenido, a.clave, [o for (_, _, o), _ in pares])

    diferencias = []
    coinciden = 0
    for caso, fila in esperados.items():
        if caso not in obtenidos:
            diferencias.append((caso, "(caso)", "presente", "FALTA"))
            continue
        distintas = [(caso, e, fila[e], obtenidos[caso][o]) for (e, _, o), num in pares
                     if not iguales(fila[e], obtenidos[caso][o], num)]
        diferencias += distintas
        coinciden += not distintas
    diferencias += [(caso, "(caso)", "no existe", "SOBRA") for caso in obtenidos if caso not in esperados]

    print(f"Casos esperados: {len(esperados)}. Obtenidos: {len(obtenidos)}. Coinciden: {coinciden}.")
    avisar_sin_comparar(sobran_e, sobran_o)
    if diferencias:
        print("\n| Caso | Columna | Esperado | Obtenido |\n|---|---|---|---|")
        for caso, columna, esperado, obtenido in diferencias:
            print(f"| {caso} | {columna} | {esperado or '(vacío)'} | {obtenido or '(vacío)'} |")
    sys.exit(1 if diferencias else 0)


if __name__ == "__main__":
    main()
