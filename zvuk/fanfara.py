#!/usr/bin/env python3
"""Složí fanfáru pro vítěze z nahrávek skutečných žesťů a bicích.

Tóny nahrálo Versilian Studios (uživatel sgossner na freesound.org), licence CC0. Seznam je ve vzorky.json, soubory
<id>.ogg (náhled v plné kvalitě z freesound.org) patří do složky zadané prvním argumentem. Druhý argument je výstup.
Doby odpovídají raketám v app/src/main/java/cz/hity/app/Fanfare.kt, při změně je potřeba upravit obojí.

python3 zvuk/fanfara.py SLOZKA app/src/main/res/raw/fanfara.ogg
"""
import json, os, re, subprocess, sys
import numpy as np

R, BEAT, LONG = 44100, 0.44, 12.6
HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER, OUT = sys.argv[1], sys.argv[2]
TONES = json.load(open(os.path.join(HERE, 'vzorky.json')))
rnd = np.random.default_rng(4)
N = int(LONG * R)
dry, room = np.zeros((N + R, 2)), np.zeros((N + R, 2))  # přímý zvuk a to, co jde do sálu
cache, used = {}, set()


def load(i):
    if i not in cache:
        b = subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', f'{FOLDER}/{i}.ogg', '-f', 'f32le', '-ac', '2', '-ar', str(R), '-'], capture_output=True, check=True).stdout
        cache[i] = np.frombuffer(b, '<f4').reshape(-1, 2)
    return cache[i]


def shift(x, ratio):
    """Přeladění změnou rychlosti s kubickým dopočtem."""
    if abs(ratio - 1) < 1e-5: return x
    p = np.arange(1, (len(x) - 3) / ratio) * ratio
    i = p.astype(int); f = (p - i)[:, None]
    a, b, c, d = x[i - 1], x[i], x[i + 1], x[i + 2]
    return b + .5 * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)))


def put(x, at, gain, pan, wet):
    """Umístí zvuk do prostoru. pan 0 je vlevo, 1 vpravo."""
    a = int(at * R); x = x[:max(0, len(dry) - a)]
    mid = x.mean(1, keepdims=True); y = (mid + (x - mid) * .5) * np.array([np.cos(pan * np.pi / 2), np.sin(pan * np.pi / 2)]) * 1.41 * gain
    dry[a:a + len(y)] += y; room[a:a + len(y)] += y * wet


turn = {}


def tone(kind, beat, beats, note, gain, pan, player=0, wet=1.):
    """Jeden hráč zahraje tón. Krátké tóny jsou nahrané staccato, delší jsou zkrácené držené tóny."""
    long = beats * BEAT; short = long < .3
    pool = [t for t in TONES if t['kind'] == kind and t['short'] == short]
    best = sorted(pool, key=lambda t: abs(t['note'] - note) + 1.3 * t['soft'] + (0 if short else .01))
    near = best[0]; group = [t for t in best if abs(t['note'] - near['note']) < .5 and t['soft'] == near['soft']]
    # Druhý hráč hraje jiný nahraný tón, aby oba nezněli jako jeden.
    if player and not short and len(best) > 1: t = next((b for b in best if abs(b['note'] - near['note']) > .5 and abs(b['note'] - note) < 5), near)
    else: k = (kind, near['note']); turn[k] = turn.get(k, -1) + 1; t = group[(turn[k] + player) % len(group)]
    used.add(t['id'])
    cents = [0, 4, -4][player % 3]
    x = shift(load(t['id'])[max(0, int((t['on'] - .004) * R)):], 2 ** ((note + cents / 100 - t['note']) / 12))
    n = int((long + .12) * R) if not short else min(len(x), int(.5 * R)); x = x[:n].copy(); fade = int((.13 if not short else .2) * R); fade = min(fade, len(x))
    x[-fade:] *= (np.cos(np.linspace(0, np.pi, fade)) * .5 + .5)[:, None]
    head = min(40, len(x)); x[:head] *= np.linspace(0, 1, head)[:, None]
    if not short:  # výrazné nasazení a mírné zesílení ke konci
        s = np.arange(len(x)) / R; x *= (.80 + .30 * np.exp(-s / .12) + .15 * np.minimum(1, s / 1.6))[:, None]
    put(x, beat * BEAT + [0, .009, .015][player % 3] + rnd.random() * .004, gain * .1 / t['rms'], pan, wet)


def chord(beat, beats, loud, low, *top):
    for i, n in enumerate(top[:3]):
        for p in range(2): tone('trumpet', beat, beats, n, loud * (.62 if i == 0 else .42), .30 + .13 * i + .05 * p, p)
    for i, n in enumerate(top[:2]): tone('horn', beat, beats, n - 12, loud * .42, .16 + .1 * i, i)
    base = low + 12 if low < 40 else low
    for i, n in enumerate((base, top[-1] - 12, top[0] - 24 if top[0] - 24 > base else top[0] - 12)): tone('trombone', beat, beats, n, loud * .46, .66 + .08 * i, 0)
    tone('tuba', beat, beats, low, loud * .50, .72)


def triple(beat, loud, low, *top):
    for k in range(3): chord(beat + k / 3, .3, loud * (.86 + .07 * k), low, *top)


def hit(i, at, gain, pan=.5, wet=1., cut=None, ratio=1.):
    used.add(i); x = load(i); m = abs(x).max(1); a = int(np.argmax(m > m.max() * .12)); x = shift(x[max(0, a - 60):], ratio)
    if cut: n = min(len(x), int(cut * R)); x = x[:n].copy(); f = n // 3; x[-f:] *= np.linspace(1, 0, f)[:, None] ** 2
    put(x / m.max(), at, gain, pan, wet)


TIMP = {41: (373914, 373928), 46: (373919, 373933), 49: (373920, 373934), 52: (373921, 373935)}


def timp(beat, note, gain):
    near = min(TIMP, key=lambda k: abs(k - note)); hit(TIMP[near][int(beat * 12) % 2], beat * BEAT, gain, .58, .8, 2.2, 2 ** ((note - near) / 12))


# Skladba v B dur, dva oblouky a závěr.
triple(0, .9, 46, 70, 65, 62); chord(1, 1.4, 1, 46, 77, 74, 70); chord(2.5, .42, .9, 51, 75, 70, 67); chord(3, .95, .95, 46, 74, 70, 65)
triple(4, .9, 41, 72, 69, 65); chord(5, 1.4, 1, 39, 79, 75, 70); chord(6.5, .42, .9, 46, 77, 74, 70); chord(7, .95, .95, 41, 72, 69, 65)
triple(8, .95, 46, 74, 70, 65); chord(9, .95, 1, 46, 77, 74, 70); triple(10, .95, 42, 78, 73, 70); chord(11, .95, 1.05, 42, 82, 78, 73)
triple(12, 1, 44, 80, 75, 72); chord(13, .95, 1.08, 44, 84, 80, 75)
for k in range(6): chord(14 + k / 3, .3, .8 + .06 * k, 41, 81, 77, 72)
chord(16, 3.8, 1.15, 34, 82, 77, 74); triple(20, 1.05, 46, 82, 77, 74); chord(21, 2.3, 1.2, 34, 82, 77, 74)
tone('trumpet', 21, 2.3, 86, .34, .5)  # nejvyšší hlas jen v posledním akordu

for b, n in ((1, 46), (3, 46), (5, 39), (7, 41), (9, 46), (11, 42), (13, 44), (16, 46), (18, 41), (19, 46), (20, 41), (20.5, 41), (21, 46), (22, 41), (22.5, 46)): timp(b, n, .34)
for k in range(24): timp(14 + k / 12, 41, .07 + .010 * k)
for bar in range(14):
    if bar % 2: hit(375364, bar * BEAT, .16, .42, .7)
    else:
        for k in range(3): hit((375365, 375366, 375364)[k], (bar + k / 3) * BEAT, .10, .42, .7)
for k in range(32): hit((375370, 375371, 375366, 375365)[k % 4], (14 + k / 16) * BEAT, .035 + .0045 * k, .42, .7)
for b, g in ((1, .16), (9, .16), (16, .42), (21, .42)): hit(375496 if g > .3 else 375493, b * BEAT, g, .5, .6, 4)
hit(375527, 14 * BEAT - .25, .12, .5, .5, 1.2)
bell = {72: 373364, 84: 373365}
for k in range(24): n = (82, 86, 89, 94)[k % 4]; hit(373365 if n > 78 else 373364, (16 + k / 6) * BEAT, .035, .3 + .4 * (k % 2), 1, 1.2, 2 ** ((n - 84) / 12))

# Rány ohňostroje jsou vypočítané: krátké hluboké bouchnutí a u jiskřivých raket praskání.
kt = open(os.path.join(HERE, '../app/src/main/java/cz/hity/app/Fanfare.kt')).read()
KIND = dict(re.findall(r'val (\w) = Shell\.Kind\.(\w+)', kt)); SIDE = re.search(r'SIDE = ([\d.]+)f', kt)[1]
shells = [(float(b), float(SIDE if x == 'SIDE' else x), float(z), KIND.get(k, 'MARK')) for b, x, z, k in re.findall(r'add\(([\d.]+)f, ([\d.]+|SIDE)f?, [\d.]+f, ([\d.]+)f, ([\w.]+), \d\)', kt)]
assert len(shells) > 25
for b, x, size, kind in shells:
    n = int(.9 * R); t = np.arange(n) / R; noise = rnd.uniform(-1, 1, n)
    f = np.fft.rfft(noise); q = np.fft.rfftfreq(n, 1 / R); body = np.fft.irfft(f / (1 + (q / 170) ** 2), n); snap = np.fft.irfft(f / (1 + (q / 1500) ** 2), n)
    v = np.sin(2 * np.pi * np.cumsum(42 + 34 * np.exp(-t * 24)) / R) * np.exp(-t * 7) * .5 + body / abs(body).max() * np.exp(-t * 6) * .9 + snap / abs(snap).max() * np.exp(-t * 34) * .5
    put(np.repeat((v * np.minimum(1, t * 900))[:, None], 2, 1), b * BEAT, .07 if kind == 'MINE' else .12 + .30 * size, .15 + .7 * x, .9)
    if kind in ('CRACKLE', 'WILLOW'):
        for _ in range(46):
            m = int(.012 * R); put(np.repeat((rnd.uniform(-1, 1, m) * np.exp(-np.arange(m) / R * 420))[:, None], 2, 1), b * BEAT + .35 + 1.3 * rnd.random(), .03 + .04 * rnd.random(), min(1, max(0, x + rnd.uniform(-.2, .2))), .8)

# Sál: ozvěna z tlumeného šumu, pro každé ucho jiná, první odrazy po 18 ms.
n = int(1.9 * R); t = np.arange(n) / R; hall = np.zeros_like(room)
for c in range(2):
    ir = np.zeros(n)
    for lo, hi, rt in ((120, 500, 1.7), (500, 2000, 1.5), (2000, 7000, .9)):
        s = np.fft.rfft(rnd.standard_normal(n)); q = np.fft.rfftfreq(n, 1 / R); s[(q < lo) | (q > hi)] = 0; ir += np.fft.irfft(s, n) * 10 ** (-3 * t / rt)
    ir *= np.minimum(1, t / .03); ir /= np.sqrt((ir ** 2).sum()); size = 2 ** int(np.ceil(np.log2(len(room) + n))); d = int(.018 * R)
    y = np.fft.irfft(np.fft.rfft(room[:, c], size) * np.fft.rfft(ir, size), size)[:len(room)]; hall[d:, c] = y[:-d]
mix = (dry + .34 * hall)[:N]
q = np.fft.rfftfreq(N, 1 / R); mix = np.fft.irfft(np.fft.rfft(mix, axis=0) * (q ** 2 / (q ** 2 + 35 ** 2))[:, None], N, axis=0)
# Omezovač s krátkým předstihem ztlumí jen nejvyšší špičky, tvar vlny zůstane čistý.
mix *= .17 / np.sqrt((mix[int(.2 * R):int(9 * R)] ** 2).mean()); h = int(.004 * R); top = np.max(np.abs(mix), 1); k = N // h + 1
block = np.array([top[i * h:(i + 1) * h].max(initial=0) for i in range(k)]); want = np.minimum(1, .89 / np.maximum(block, 1e-6)); hold = np.array([want[max(0, i - 1):i + 3].min() for i in range(k)])
for i in range(1, k): hold[i] = min(hold[i], hold[i - 1] + .012)
mix *= np.interp(np.arange(N), np.arange(k) * h + h / 2, hold)[:, None]; mix = np.clip(mix, -.95, .95)
mix[-R // 2:] *= np.linspace(1, 0, R // 2)[:, None]
print('nejnizsi zeslabeni', round(float(hold.min()), 2), 'spicka', round(float(abs(mix).max()), 3), 'hlasitost po vterinach', [round(float(np.sqrt((mix[i * R:(i + 1) * R] ** 2).mean())), 3) for i in range(12)])
print('pouzite vzorky', len(used))
raw = (mix * 32767).astype('<i2').tobytes()
subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', '2', '-i', '-', *(['-c:a', 'libvorbis', '-q:a', '6'] if OUT.endswith('.ogg') else []), '-map_metadata', '-1', OUT], input=raw, check=True)
