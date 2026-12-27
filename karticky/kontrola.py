#!/usr/bin/env python3
"""Ověří hotové PDF: každý QR kód se přečte a na rubu stejné kartičky je správný rok.

Použití: python3 karticky/kontrola.py [seznam.csv] [soubor.pdf]
Závislosti: pip install opencv-python-headless, příkazy pdftoppm a pdftotext (poppler)
"""
import subprocess, sys, tempfile
from pathlib import Path
import cv2
from vytvor import A4, COLS, HERE, ROWS, SIZE, X0, Y0, link, load

src = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent / "app/src/main/assets/skladby.csv"
pdf = Path(sys.argv[2]) if len(sys.argv) > 2 else HERE / "Hity-karticky.pdf"
songs = {link(s): s for s in load(src)}
DPI, seen, bad = 200, [], 0
k = DPI / 72
with tempfile.TemporaryDirectory() as tmp:
    subprocess.run(["pdftoppm", "-r", str(DPI), "-png", str(pdf), f"{tmp}/p"], check=True)
    pages = sorted(Path(tmp).glob("p*.png"))
    for n in range(0, len(pages), 2):
        img = cv2.imread(str(pages[n]))
        for row in range(ROWS):
            for col in range(COLS):
                x, y = (X0 + col * SIZE) * k, (Y0 + row * SIZE) * k
                card = img[int(y):int(y + SIZE * k), int(x):int(x + SIZE * k)]
                text = ""
                for scale in (1, 0.7, 1.5, 0.5):  # čtečka v OpenCV občas selže podle velikosti
                    text = text or cv2.QRCodeDetector().detectAndDecode(cv2.resize(card, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA))[0]
                if not text:
                    if n + 2 < len(pages) or len(seen) < len(songs):
                        bad += 1; print("nepřečteno:", n + 1, row, col)
                    continue
                seen.append(text)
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
print(f"V pořádku: {len(seen)} kartiček, {len(pages)} stran.")
