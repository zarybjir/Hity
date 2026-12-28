#!/usr/bin/env python3
"""Vytvoří PDF s kartičkami k oboustrannému tisku ze seznamu skladeb.

České skladby jsou v Hity-karticky.pdf, světové v Hity-karticky-svet.pdf.
Použití: python3 karticky/vytvor.py [seznam.csv] [výstupní složka]
Závislost: pip install reportlab
"""
import csv, sys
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
COLS, ROWS, SIZE = 3, 4, 65 * mm
BLEED = 1.5 * mm  # přesah jen na okraji archu, pro nepřesný řez
QR, QUIET = 27 * mm, 30.6 * mm
X0, Y0 = (A4[0] - COLS * SIZE) / 2, (A4[1] - ROWS * SIZE) / 2
INK, GREY = HexColor("#1B1F3B"), HexColor("#B9B9C4")
BLACK, WHITE = HexColor("#000000"), HexColor("#FFFFFF")
DECADES = {1950: "#D9C2A0", 1960: "#F6C445", 1970: "#F7A072", 1980: "#F799A8", 1990: "#C3A8EA", 2000: "#8CC4EC", 2010: "#7FD1B9", 2020: "#B5D777"}

for name, file in (("Year", "ArchivoBlack-Regular"), ("Text", "FiraSans-Medium"), ("Bold", "FiraSans-Bold")):
    pdfmetrics.registerFont(TTFont(name, HERE / "pisma" / f"{file}.ttf"))


PINK, BLUE, GOLD, VIOLET, ORANGE = "#F0407E", "#1E9BE9", "#F2D33C", "#8250B4", "#F47145"
# Soustředné oblouky zvenku dovnitř: barva, začátky a délky ve stupních
ARCS = [(PINK, [(100, 205), (320, 125)]), (BLUE, [(20, 150), (190, 160)]), (GOLD, [(-60, 215), (175, 95)]), (PINK, [(40, 285)]),
        (VIOLET, [(-95, 140), (65, 175)]), (ORANGE, [(150, 250), (60, 65)]), (BLUE, [(-20, 200), (200, 120)]), (GOLD, [(80, 170), (275, 130)])]
CODES = {"CZ": "HITY CZ", "SVET": "HITY SV"}
SETS = {"CZ": "Hity-karticky.pdf", "SVET": "Hity-karticky-svet.pdf"}


def load(path, origin):
    with open(path, encoding="utf-8", newline="") as f:
        return [s for s in csv.DictReader(f, delimiter=";") if s["puvod"] == origin]


def link(song):
    return "https://youtu.be/" + song["youtube"]


def marks(c):
    """Značky pro řez jen v okraji, aby na kartičkách nezůstaly linky."""
    c.setStrokeColor(GREY); c.setLineWidth(0.4)
    near, far = 2 * mm, 5 * mm
    for i in range(COLS + 1):
        x = X0 + i * SIZE
        c.line(x, Y0 - far, x, Y0 - near); c.line(x, A4[1] - Y0 + near, x, A4[1] - Y0 + far)
    for i in range(ROWS + 1):
        y = Y0 + i * SIZE
        c.line(X0 - far, y, X0 - near, y); c.line(A4[0] - X0 + near, y, A4[0] - X0 + far, y)


def area(x, y, sides):
    l, b, r, t = (BLEED if s else 0 for s in sides)
    return x - l, y - b, SIZE + l + r, SIZE + b + t


def panel(c, x, y, color, sides):
    """Plocha přesně 65 x 65 mm, na okraji archu s přesahem. sides: vlevo, dole, vpravo, nahoře."""
    c.setFillColor(color)
    c.rect(*area(x, y, sides), stroke=0, fill=1)


def rings(c):
    """Barevné oblouky kolem kódu. Střed je v počátku, kód má kolem sebe černou klidovou zónu."""
    c.setLineWidth(0.55 * mm); c.setLineCap(0)
    for i, (color, parts) in enumerate(ARCS):
        d = (30.6 - i * 1.95) * mm
        c.setStrokeColor(HexColor(color))
        for begin, extent in parts:
            c.arc(-d, -d, d, d, begin, extent)
    c.setFillColor(BLACK)
    c.rect(-QUIET / 2, -QUIET / 2, QUIET, QUIET, stroke=0, fill=1)


def front(c, x, y, song, sides):
    """Strana s kódem, bílý kód na černé. Kromě kódu a čísla jsou všechny v sadě stejné."""
    panel(c, x, y, BLACK, sides)
    cx, cy = x + SIZE / 2, y + SIZE / 2
    c.saveState(); c.translate(cx, cy); c.doForm("oblouky"); c.restoreState()
    w = QrCodeWidget(link(song), barLevel="M", barBorder=0, barWidth=QR, barHeight=QR, barFillColor=WHITE)
    d = Drawing(QR, QR); d.add(w)
    renderPDF.draw(d, c, cx - QR / 2, cy - QR / 2)
    c.setFillColor(GREY); c.setFont("Text", 6.5)
    c.drawString(x + 3 * mm, y + 3 * mm, CODES[song["puvod"]])
    c.setFont("Text", 9)
    c.drawRightString(x + SIZE - 3 * mm, y + 3 * mm, song["cislo"])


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


def back(c, x, y, song, sides):
    w = SIZE - 14 * mm
    panel(c, x, y, HexColor(DECADES[max(1950, int(song["rok"]) // 10 * 10)]), sides)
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
    songs = sorted(songs, key=lambda s: int(s["cislo"]))  # čísla jsou zamíchaná, neprozrazují rok
    c = Canvas(str(out), pagesize=A4)
    c.setTitle("Hity: kartičky"); c.setAuthor("Hity")
    c.beginForm("oblouky", -SIZE / 2, -SIZE / 2, SIZE / 2, SIZE / 2); rings(c); c.endForm()
    per = COLS * ROWS
    for i in range(0, len(songs), per):
        sheet = songs[i:i + per]
        for draw, mirror in ((front, False), (back, True)):
            for k, song in enumerate(sheet):
                row, col = divmod(k, COLS)
                if mirror:  # otočení podél delší strany
                    col = COLS - 1 - col
                draw(c, X0 + col * SIZE, Y0 + (ROWS - 1 - row) * SIZE, song, (col == 0, row == ROWS - 1, col == COLS - 1, row == 0))
            marks(c)
            c.showPage()
    c.save()


if __name__ == "__main__":
    src = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent / "app/src/main/assets/skladby.csv"
    folder = Path(sys.argv[2]) if len(sys.argv) > 2 else HERE
    for origin, name in SETS.items():
        songs = load(src, origin)
        build(songs, folder / name)
        print(f"{len(songs)} kartiček, {folder / name}")
