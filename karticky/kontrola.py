#!/usr/bin/env python3
"""Ověří obě hotová PDF: každý QR kód se přečte a na rubu stejné kartičky je správný rok.

Použití: python3 karticky/kontrola.py [seznam.csv] [složka s PDF]
Závislosti: pip install zxing-cpp pillow, příkazy pdftoppm a pdftotext (poppler)
"""
import subprocess, sys, tempfile
from pathlib import Path
import zxingcpp
from PIL import Image
from vytvor import A4, CODES, COLS, HERE, ROWS, SETS, SIZE, X0, Y0, link, load

src = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent / "app/src/main/assets/skladby.csv"
folder = Path(sys.argv[2]) if len(sys.argv) > 2 else HERE
DPI = 200
k = DPI / 72


def check(songs, pdf):
    seen, bad = [], 0
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(["pdftoppm", "-r", str(DPI), "-png", str(pdf), f"{tmp}/p"], check=True)
        pages = sorted(Path(tmp).glob("p*.png"))
        for n in range(0, len(pages), 2):
            img = Image.open(pages[n]).convert("L")
            for row in range(ROWS):
                for col in range(COLS):
                    x, y = (X0 + col * SIZE) * k, (Y0 + row * SIZE) * k
                    card = img.crop((int(x), int(y), int(x + SIZE * k), int(y + SIZE * k)))
                    text = "".join(c.text for c in zxingcpp.read_barcodes(card, formats=zxingcpp.BarcodeFormat.QRCode))
                    if not text:
                        if n + 2 < len(pages) or len(seen) < len(songs):
                            bad += 1; print("nepřečteno:", n + 1, row, col)
                        continue
                    seen.append(text)
                    front = subprocess.run(["pdftotext", "-f", str(n + 1), "-l", str(n + 1), "-x", str(int(X0 + col * SIZE)), "-y", str(int(Y0 + row * SIZE)),
                                        "-W", str(int(SIZE)), "-H", str(int(SIZE)), str(pdf), "-"], capture_output=True, text=True, check=True).stdout.split()
                if text in songs and front != CODES[songs[text]["puvod"]].split() + [songs[text]["cislo"]]:
                    bad += 1; print("jiné číslo:", text, front)
                # rub téže kartičky po otočení podél delší strany
                    bx = A4[0] - X0 - (col + 1) * SIZE
                    box = [str(int(v)) for v in (bx, Y0 + row * SIZE, SIZE, SIZE)]
                    t = subprocess.run(["pdftotext", "-f", str(n + 2), "-l", str(n + 2), "-x", box[0], "-y", box[1], "-W", box[2], "-H", box[3], str(pdf), "-"],
                                       capture_output=True, text=True, check=True).stdout.split()
                    s = songs.get(text)
                    want = [] if s is None else s["interpret"].split() + [s["rok"]] + s["nazev"].split()
                    if s is None or sorted(t) != sorted(want):
                        bad += 1; print("nesouhlasí:", text, t)
    assert not bad and sorted(seen) == sorted(songs), "Kontrola neprošla."
    print(f"V pořádku, {pdf.name}: {len(seen)} kartiček, {len(pages)} stran.")


for origin, name in SETS.items():
    check({link(s): s for s in load(src, origin)}, folder / name)
