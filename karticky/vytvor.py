#!/usr/bin/env python3
"""Vytvoří PDF s kartičkami k oboustrannému tisku ze seznamu skladeb.

Použití: python3 karticky/vytvor.py [seznam.csv] [vystup.pdf]
Závislost: pip install reportlab
"""
import csv, random, sys
from pathlib import Path
from reportlab.graphics import renderPDF
from reportlab.graphics.barcode.qr import QrCodeWidget
from reportlab.graphics.shapes import Drawing
from reportlab.lib.colors import HexColor
from reportlab.lib.pagesizes import A4
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas

HERE = Path(__file__).parent
COLS, ROWS, SIZE = 3, 4, 62 * mm
X0, Y0 = (A4[0] - COLS * SIZE) / 2, (A4[1] - ROWS * SIZE) / 2
INK, GREY = HexColor("#1B1F3B"), HexColor("#B9B9C4")
DECADES = {1960: "#F6C445", 1970: "#F7A072", 1980: "#F799A8", 1990: "#C3A8EA", 2000: "#8CC4EC", 2010: "#7FD1B9", 2020: "#B5D777"}

for name, file in (("Year", "ArchivoBlack-Regular"), ("Text", "FiraSans-Medium"), ("Bold", "FiraSans-Bold")):
    pdfmetrics.registerFont(TTFont(name, HERE / "pisma" / f"{file}.ttf"))


def load(path):
    with open(path, encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f, delimiter=";"))


def link(song):
    return "https://open.spotify.com/track/" + song["spotify"]


def marks(c):
    """Značky pro řez jen v okraji, aby na kartičkách nezůstaly linky."""
    c.setStrokeColor(GREY); c.setLineWidth(0.4)
    for i in range(COLS + 1):
        x = X0 + i * SIZE
        c.line(x, Y0 - 7 * mm, x, Y0 - 2 * mm); c.line(x, A4[1] - Y0 + 2 * mm, x, A4[1] - Y0 + 7 * mm)
    for i in range(ROWS + 1):
        y = Y0 + i * SIZE
        c.line(X0 - 7 * mm, y, X0 - 2 * mm, y); c.line(A4[0] - X0 + 2 * mm, y, A4[0] - X0 + 7 * mm, y)


def front(c, x, y, song):
    """Strana s kódem. Kromě kódu jsou všechny stejné."""
    qr = 36 * mm
    w = QrCodeWidget(link(song), barLevel="M", barBorder=0, barWidth=qr, barHeight=qr, barFillColor=INK)
    d = Drawing(qr, qr); d.add(w)
    renderPDF.draw(d, c, x + (SIZE - qr) / 2, y + 19.5 * mm)
    c.setStrokeColor(INK); c.setFillColor(INK); c.setLineWidth(1.1)
    cy = y + 10.5 * mm
    c.roundRect(x + 13 * mm, cy - 4.5 * mm, 36 * mm, 9 * mm, 4.5 * mm)
    for cx in (x + 18.5 * mm, x + 43.5 * mm):
        c.circle(cx, cy, 2.6 * mm)
        c.circle(cx, cy, 0.8 * mm, stroke=0, fill=1)
    c.setFont("Year", 11); c.drawCentredString(x + SIZE / 2, cy - 1.4 * mm, "HITY")


def wrap(text, font, size, width):
    lines = [""]
    for word in text.split():
        t = (lines[-1] + " " + word).strip()
        if pdfmetrics.stringWidth(t, font, size) <= width or not lines[-1]:
            lines[-1] = t
        else:
            lines.append(word)
    return lines


def fit(text, font, size, width):
    """Největší písmo, při kterém se text vejde na dva řádky."""
    while True:
        lines = wrap(text, font, size, width)
        if len(lines) <= 2 and all(pdfmetrics.stringWidth(l, font, size) <= width for l in lines):
            return lines, size
        size -= 0.5


def back(c, x, y, song):
    m, w = 3.5 * mm, SIZE - 14 * mm
    c.setFillColor(HexColor(DECADES.get(int(song["rok"]) // 10 * 10, "#DDDDDD")))
    c.roundRect(x + m, y + m, SIZE - 2 * m, SIZE - 2 * m, 5 * mm, stroke=0, fill=1)
    c.setFillColor(INK)
    mid = x + SIZE / 2
    c.setFont("Year", 46); c.drawCentredString(mid, y + SIZE / 2 - 5.9 * mm, song["rok"])
    lines, s = fit(song["interpret"], "Bold", 13, w)
    top = y + 50 * mm + (len(lines) - 1) * s * 0.3
    for i, l in enumerate(lines):
        c.setFont("Bold", s); c.drawCentredString(mid, top - i * s * 1.15, l)
    lines, s = fit(song["nazev"], "Text", 13, w)
    top = y + 12 * mm + (len(lines) - 1) * s * 0.7
    for i, l in enumerate(lines):
        c.setFont("Text", s); c.drawCentredString(mid, top - i * s * 1.15, l)


def build(songs, out):
    songs = songs[:]
    random.Random(1).shuffle(songs)  # sousední kartičky nemají prozradit pořadí
    c = Canvas(str(out), pagesize=A4)
    c.setTitle("Hity: kartičky"); c.setAuthor("Hity")
    per = COLS * ROWS
    for i in range(0, len(songs), per):
        sheet = songs[i:i + per]
        for draw, mirror in ((front, False), (back, True)):
            marks(c)
            for k, song in enumerate(sheet):
                row, col = divmod(k, COLS)
                if mirror:  # otočení podél delší strany
                    col = COLS - 1 - col
                draw(c, X0 + col * SIZE, Y0 + (ROWS - 1 - row) * SIZE, song)
            c.showPage()
    c.save()


if __name__ == "__main__":
    src = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent / "app/src/main/assets/skladby.csv"
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else HERE / "Hity-karticky.pdf"
    songs = load(src)
    build(songs, out)
    print(f"{len(songs)} kartiček, {out}")
