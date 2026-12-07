#!/usr/bin/env python3
"""
Banda sonora épica del video de introducción de Constelia (síntesis propia,
sin muestras de terceros: libre de derechos).

Genera en app/src/main/res/raw/:
  promo_theme.ogg    (~31 s, estéreo, 44,1 kHz) música del video
  opening_sting.ogg  (~3 s) sintonía de marca del opening

Tema: navegantes y guerreros que se guiaban por las estrellas en el mar.
Re menor (modo antiguo) que termina en Re MAYOR triunfal.
Tambores tipo taiko, metales graves, cuerdas en ostinato, coro "ah/oh",
campanas de estrellas, olas, golpes de platillo y un gran crescendo.

Los tiempos están sincronizados con las escenas de ui/Promo.kt:
  0.0  logo               3.0  cielo (Orión)           7.0  tablero
 11.0  las estrellas vuelan y forman la constelación   16.0  culturas (6 x 1 s)
 22.0  reloj / reto (crescendo)                        25.0  final triunfal
Uso:  python3 tools/soundtrack.py [carpeta_de_salida]
"""
import sys
import numpy as np
import soundfile as sf
from scipy import signal

SR = 44100
BPM = 120
BEAT = 60 / BPM
DUR = 31.0
N = int(SR * DUR)
rng = np.random.default_rng(7)

L = np.zeros(N)
R = np.zeros(N)
REVSEND = np.zeros((2, N))


def midi(n):
    return 440.0 * 2 ** ((n - 69) / 12)


NOTE = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}


def nm(s):
    """'D3', 'Bb2', 'F#4' -> número MIDI"""
    base = NOTE[s[0]]
    i = 1
    if s[i] == 'b':
        base -= 1; i += 1
    elif s[i] == '#':
        base += 1; i += 1
    return base + 12 * (int(s[i:]) + 1)


def add(sig, t0, gain=1.0, pan=0.0, rev=0.25):
    i0 = int(t0 * SR)
    if i0 >= N:
        return
    sig = sig[: N - i0]
    gl = gain * np.cos((pan + 1) * np.pi / 4)
    gr = gain * np.sin((pan + 1) * np.pi / 4)
    L[i0:i0 + len(sig)] += sig * gl
    R[i0:i0 + len(sig)] += sig * gr
    REVSEND[0, i0:i0 + len(sig)] += sig * gl * rev
    REVSEND[1, i0:i0 + len(sig)] += sig * gr * rev


def env_adsr(n, a, d, s, r, sustain_len):
    """envolvente en segundos; n = muestras totales"""
    t = np.arange(n) / SR
    e = np.empty(n)
    e[:] = s
    e = np.where(t < a, t / max(a, 1e-4), e)
    m = (t >= a) & (t < a + d)
    e[m] = 1 - (1 - s) * (t[m] - a) / max(d, 1e-4)
    rel = t >= sustain_len
    e[rel] = s * np.exp(-(t[rel] - sustain_len) / max(r, 1e-4) * 4)
    return e


def additive(freq, dur, amps_fn, vib=0.0, vib_rate=5.0, detune_c=0.0, phase=None):
    n = int(dur * SR)
    t = np.arange(n) / SR
    f = freq * 2 ** (detune_c / 1200) * (1 + vib * np.sin(2 * np.pi * vib_rate * t + rng.random() * 6))
    ph = 2 * np.pi * np.cumsum(f) / SR
    out = np.zeros(n)
    k = 1
    while freq * k < 9000 and k <= 40:
        a = amps_fn(k, t)
        if np.isscalar(a) and a == 0:
            k += 1
            continue
        out += a * np.sin(k * ph + rng.random() * 6)
        k += 1
    return out


# ---------------------------------------------------------------- instrumentos

def brass(note, dur, vel=1.0, rel=0.5):
    """metal grave (trompas / trombones): sierra con brillo que crece"""
    f = midi(note)
    total = dur + rel
    n = int(total * SR)
    t = np.arange(n) / SR
    bright = 3 + 9 * vel * np.clip(t / 0.25, 0, 1) * (0.85 + 0.15 * np.sin(2 * np.pi * 0.7 * t))
    out = np.zeros(n)
    for dc in (-7, 0, 6):
        out += additive(f, total, lambda k, tt: (1 / k) * np.exp(-k / bright), vib=0.003, vib_rate=4.8, detune_c=dc)
    e = env_adsr(n, 0.09, 0.2, 0.8, rel, dur)
    return out * e / 3


def strings_note(note, dur, vel=1.0, rel=0.06):
    """cuerdas staccato (ostinato)"""
    f = midi(note)
    total = dur + rel
    n = int(total * SR)
    out = np.zeros(n)
    for dc in (-9, -2, 5, 11):
        out += additive(f, total, lambda k, tt: (1 / k) * np.exp(-k / 7), vib=0.002, detune_c=dc)
    e = env_adsr(n, 0.012, 0.08, 0.55, rel, dur) * vel
    return out * e / 4


def cello_pad(note, dur, rel=0.8):
    f = midi(note)
    total = dur + rel
    n = int(total * SR)
    out = np.zeros(n)
    for dc in (-6, 0, 7):
        out += additive(f, total, lambda k, tt: (1 / k) * np.exp(-k / 6), vib=0.004, vib_rate=5.2, detune_c=dc)
    return out * env_adsr(n, 0.35, 0.3, 0.85, rel, dur) / 3


FORMANTS = {
    'a': [(800, 80, 1.0), (1150, 90, 0.5), (2900, 120, 0.1)],
    'o': [(450, 70, 1.0), (800, 80, 0.35), (2830, 100, 0.05)],
}


def choir(note, dur, vowel='a', rel=1.0):
    """coro: pulso glotal + formantes, varias voces con vibrato"""
    f = midi(note)
    total = dur + rel
    n = int(total * SR)
    fm = FORMANTS[vowel]

    def amps(k, tt):
        h = k * f
        g = sum(a * np.exp(-((h - fc) / (bw * 2.2)) ** 2) for fc, bw, a in fm)
        return (g + 0.02) / k ** 0.6

    out = np.zeros(n)
    for dc in (-12, -4, 3, 10, 15):
        out += additive(f, total, amps, vib=0.006, vib_rate=5.0 + rng.random(), detune_c=dc)
    breath = signal.lfilter(*signal.butter(2, [600 / (SR / 2), 3000 / (SR / 2)], 'band'), rng.standard_normal(n)) * 0.04
    return (out / 5 + breath) * env_adsr(n, 0.6, 0.3, 0.9, rel, dur)


def taiko(big=False, vel=1.0):
    dur = 1.6 if big else 0.7
    n = int(dur * SR)
    t = np.arange(n) / SR
    f0, f1 = (95, 38) if big else (150, 62)
    f = f1 + (f0 - f1) * np.exp(-t * 18)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * (2.8 if big else 6))
    body += 0.35 * np.sin(2 * np.pi * np.cumsum(f * 1.6) / SR) * np.exp(-t * 9)
    body += 0.45 * np.sin(2 * np.pi * np.cumsum(f * 2.3) / SR) * np.exp(-t * 14)
    body += 0.3 * np.sin(2 * np.pi * np.cumsum(f * 3.6) / SR) * np.exp(-t * 20)
    noise = signal.lfilter(*signal.butter(2, [250 / (SR / 2), 2500 / (SR / 2)], 'band'), rng.standard_normal(n)) * np.exp(-t * 30) * 1.4
    out = np.tanh((body + noise) * 2.2) * vel
    return out


def frame_drum(vel=1.0):
    n = int(0.25 * SR)
    t = np.arange(n) / SR
    f = 210 + 120 * np.exp(-t * 40)
    s = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 18)
    nz = signal.lfilter(*signal.butter(2, [1500 / (SR / 2), 6000 / (SR / 2)], 'band'), rng.standard_normal(n)) * np.exp(-t * 50)
    return (s * 0.7 + nz * 0.6) * vel


def cymbal(dur=3.0, swell=False):
    n = int(dur * SR)
    t = np.arange(n) / SR
    nz = signal.lfilter(*signal.butter(3, 4000 / (SR / 2), 'high'), rng.standard_normal(n))
    if swell:
        e = (t / dur) ** 3
    else:
        e = np.exp(-t * 1.6) * (1 - np.exp(-t * 300))
    return nz * e * 0.35


def riser(dur=2.0):
    """viento que sube (filtro que se abre)"""
    n = int(dur * SR)
    nz = rng.standard_normal(n)
    out = np.zeros(n)
    seg = 1024
    zi = None
    for i in range(0, n, seg):
        x = i / n
        fc = 300 + 5000 * x ** 2
        b, a = signal.butter(2, [fc / (SR / 2), min(fc * 1.6, 18000) / (SR / 2)], 'band')
        if zi is None:
            zi = signal.lfilter_zi(b, a) * 0
        y, zi = signal.lfilter(b, a, nz[i:i + seg], zi=zi)
        out[i:i + seg] = y
    return out * (np.arange(n) / n) ** 2 * 0.9


def bell(note, dur=2.2):
    f = midi(note)
    n = int(dur * SR)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for ratio, a, dec in ((1, 1, 2.2), (2.76, 0.4, 4), (5.4, 0.2, 7), (2.0, 0.25, 3)):
        out += a * np.sin(2 * np.pi * f * ratio * t) * np.exp(-t * dec)
    return out * (1 - np.exp(-t * 800)) * 0.5


def waves(dur):
    """olas del mar: ruido grave que respira"""
    n = int(dur * SR)
    t = np.arange(n) / SR
    nz = signal.lfilter(*signal.butter(2, [150 / (SR / 2), 1200 / (SR / 2)], 'band'), rng.standard_normal(n))
    swell = 0.5 + 0.5 * np.sin(2 * np.pi * t / 2.0 - np.pi / 2)
    fade = np.clip(t / 0.8, 0, 1) * np.clip((dur - t) / 1.0, 0, 1)
    return nz * swell ** 2 * fade * 0.5


# ---------------------------------------------------------------- partitura

CHORDS = [  # (inicio, fin, notas)
    (0.0, 3.0, ['D2', 'A2', 'D3', 'F3']),
    (3.0, 5.0, ['D2', 'A2', 'D3', 'F3']),
    (5.0, 7.0, ['Bb1', 'F2', 'D3', 'F3']),
    (7.0, 9.0, ['D2', 'A2', 'D3', 'F3']),
    (9.0, 11.0, ['C2', 'G2', 'C3', 'E3']),
    (11.0, 13.0, ['D2', 'A2', 'D3', 'F3']),
    (13.0, 15.0, ['Bb1', 'F2', 'D3', 'F3']),
    (15.0, 16.0, ['C2', 'G2', 'C3', 'E3']),
    (16.0, 17.0, ['D2', 'A2', 'D3', 'F3']),
    (17.0, 18.0, ['F2', 'C3', 'F3', 'A3']),
    (18.0, 19.0, ['C2', 'G2', 'C3', 'E3']),
    (19.0, 20.0, ['G1', 'D2', 'Bb2', 'D3']),
    (20.0, 21.0, ['Bb1', 'F2', 'D3', 'F3']),
    (21.0, 22.0, ['A1', 'E2', 'C#3', 'E3']),
    (22.0, 23.5, ['Bb1', 'F2', 'D3', 'F3']),
    (23.5, 25.0, ['A1', 'E2', 'C#3', 'E3']),
    (25.0, 29.5, ['D2', 'A2', 'D3', 'F#3', 'A3']),   # ¡Re mayor!
]

# drone grave de todo el video
add(cello_pad(nm('D1'), 24.5, rel=0.6) * 0.5, 0.0, 0.55, 0, 0.3)
add(cello_pad(nm('D1'), 4.5, rel=2.0) * 0.5, 25.0, 0.7, 0, 0.3)

# olas al principio (el mar de los navegantes)
add(waves(10.0), 0.0, 0.7, -0.3, 0.4)

# --- Intro (logo): golpe grande, llamada de trompa
add(taiko(big=True), 0.0, 1.0, 0, 0.45)
add(brass(nm('D3'), 0.9, 0.7), 0.35, 0.55, -0.2, 0.5)
add(brass(nm('A3'), 0.6, 0.8), 1.25, 0.55, -0.2, 0.5)
add(brass(nm('D4'), 1.3, 0.9, rel=0.9), 1.85, 0.55, -0.2, 0.55)
add(choir(nm('D3'), 2.6, 'o', rel=1.0), 0.4, 0.45, 0.3, 0.5)
add(choir(nm('A3'), 2.6, 'o', rel=1.0), 0.4, 0.35, -0.3, 0.5)
add(taiko(big=True, vel=0.8), 2.0, 0.9, 0, 0.45)
add(taiko(vel=0.7), 2.5, 0.7, 0.2, 0.3)
add(taiko(vel=0.8), 2.75, 0.7, -0.2, 0.3)

# --- Pads de cuerdas graves y coro según los acordes
for (a, b, notes) in CHORDS[1:]:
    big = a >= 25
    for i, nt in enumerate(notes):
        add(cello_pad(nm(nt), b - a, rel=1.6 if big else 0.35), a, 0.17 if i < 2 else 0.12, (i - 1.5) * 0.25, 0.35)
    if a >= 7:   # metales sostienen los acordes desde el tablero
        for i, nt in enumerate(notes[1:4]):
            add(brass(nm(nt) + 12, b - a - 0.05, 0.55 + 0.1 * (a >= 16), rel=1.5 if big else 0.25), a, 0.10, (i - 1) * 0.4, 0.35)
    if a >= 16:  # el coro entra con las culturas
        for i, nt in enumerate(notes[2:]):
            add(choir(nm(nt) + 12, b - a, 'a', rel=2.0 if big else 0.3), a, 0.16, (i - 1) * 0.5, 0.5)

# --- Ostinato de cuerdas (semicorcheas) desde el cielo hasta el final
def chord_at(t):
    for a, b, notes in CHORDS:
        if a <= t < b:
            return notes
    return CHORDS[-1][2]


PAT = [0, 0, 2, 0, 3, 0, 2, 1]   # índice en (raíz, quinta, octava, tercera)
t = 3.0
step = BEAT / 2
k = 0
while t < 25.0:
    notes = chord_at(t + 0.01)
    root = nm(notes[0]) + 24
    tones = [root, root + 7, root + 12, nm(notes[-1]) + 12]
    nt = tones[PAT[k % len(PAT)]]
    vel = 0.55 + 0.25 * (k % 2 == 0) + 0.25 * min(1, max(0, (t - 3) / 19))
    add(strings_note(nt, step * 0.7, vel), t, 0.16, 0.35 if k % 2 else -0.35, 0.2)
    if t >= 11:  # octava alta para más energía
        add(strings_note(nt + 12, step * 0.6, vel * 0.7), t, 0.07, -0.5 if k % 2 else 0.5, 0.2)
    if t >= 22:  # el reto: semicorcheas dobles, más rápido
        add(strings_note(nt + 12, step * 0.3, vel * 0.6), t + step / 2, 0.08, 0, 0.2)
    t += step
    k += 1

# --- Percusión
def bar_drums(t0, intensity):
    """un compás (2 s) de taikos estilo de guerra"""
    add(taiko(big=True, vel=intensity), t0, 0.85, 0, 0.35)
    add(taiko(vel=0.7 * intensity), t0 + 0.75, 0.6, 0.3, 0.3)
    add(taiko(big=True, vel=0.8 * intensity), t0 + 1.0, 0.75, 0, 0.35)
    for i, off in enumerate((1.5, 1.625, 1.75, 1.875)):
        add(taiko(vel=(0.5 + 0.12 * i) * intensity), t0 + off, 0.55, -0.3 + 0.2 * i, 0.3)


for b0 in (3.0, 5.0):          # cielo: tambor de marco suave
    for i in range(8):
        add(frame_drum(0.6 if i % 2 else 0.9), b0 + i * 0.25, 0.25, 0.4, 0.3)
    for i in range(4):
        add(taiko(vel=0.75 if i % 2 == 0 else 0.5), b0 + i * BEAT, 0.6, 0, 0.3)
for (a, b, notes) in CHORDS[1:3]:
    for i, nt in enumerate(notes[2:]):
        add(choir(nm(nt) + 12, b - a, 'o', rel=0.4), a, 0.2, (i - 0.5) * 0.6, 0.5)
for b0, it in ((7.0, 0.75), (9.0, 0.85), (11.0, 1.0), (13.0, 0.95)):
    bar_drums(b0, it)
add(taiko(big=True), 15.0, 0.8, 0, 0.35)
add(taiko(vel=0.8), 15.5, 0.6, 0, 0.3)
for i in range(4):
    add(taiko(vel=0.5 + 0.1 * i), 15.5 + 0.125 * (i + 1), 0.55, 0, 0.3)

# culturas: un gran golpe y un acorde de metal en cada una (cada 1 s)
for i in range(6):
    t0 = 16.0 + i
    add(taiko(big=True, vel=0.95), t0, 0.85, 0, 0.35)
    add(taiko(vel=0.6), t0 + 0.5, 0.5, 0.3, 0.3)
    add(taiko(vel=0.55), t0 + 0.75, 0.5, -0.3, 0.3)
    add(frame_drum(0.7), t0 + 0.25, 0.25, 0.5, 0.3)

# reto (reloj): redoble que crece
t = 22.0
while t < 25.0:
    x = (t - 22) / 3
    add(taiko(vel=0.45 + 0.55 * x), t, 0.5, (rng.random() - 0.5) * 0.6, 0.3)
    if t >= 23.5:
        add(frame_drum(0.4 + 0.6 * x), t + 0.0625, 0.3, 0.2, 0.3)
    t += 0.25 if t < 23.5 else 0.125
add(cymbal(3.0, swell=True), 22.0, 0.9, 0, 0.4)
add(riser(3.0), 22.0, 0.35, 0, 0.3)

# final triunfal
add(taiko(big=True), 25.0, 1.1, 0, 0.5)
add(taiko(big=True), 25.0, 0.8, 0.4, 0.5)
add(cymbal(4.0), 25.0, 1.0, 0, 0.5)
for i, nt in enumerate(['D4', 'F#4', 'A4', 'D5']):
    add(brass(nm(nt), 3.0, 1.0, rel=1.5), 25.0, 0.16, (i - 1.5) * 0.3, 0.45)
add(taiko(big=True, vel=0.7), 26.0, 0.7, 0, 0.5)
add(taiko(big=True, vel=0.8), 27.0, 0.8, 0, 0.5)
add(bell(nm('D6'), 3.0), 25.05, 0.25, 0.4, 0.6)
add(bell(nm('A6'), 3.0), 25.25, 0.18, -0.4, 0.6)

# --- Melodía heroica (trompas al unísono, entra con el tablero)
MELODY = [  # (tiempo, nota, duración)
    (7.0, 'D4', 0.75), (7.75, 'A4', 0.25), (8.0, 'A4', 0.75), (8.75, 'G4', 0.25),
    (9.0, 'F4', 0.5), (9.5, 'E4', 0.5), (10.0, 'C4', 1.0),
    (11.0, 'D4', 0.5), (11.5, 'F4', 0.5), (12.0, 'A4', 0.75), (12.75, 'C5', 0.25),
    (13.0, 'D5', 1.25), (14.25, 'C5', 0.25), (14.5, 'Bb4', 0.5),
    (15.0, 'A4', 0.5), (15.5, 'G4', 0.25), (15.75, 'E4', 0.25),
    (16.0, 'D4', 0.5), (16.5, 'A4', 0.5), (17.0, 'C5', 0.5), (17.5, 'A4', 0.5),
    (18.0, 'G4', 0.5), (18.5, 'E4', 0.5), (19.0, 'D4', 0.5), (19.5, 'G4', 0.5),
    (20.0, 'F4', 0.5), (20.5, 'D5', 0.5), (21.0, 'C#5', 1.0),
    (22.0, 'D5', 0.75), (22.75, 'F5', 0.75), (23.5, 'E5', 0.75), (24.25, 'A4', 0.75),
]
for (t0, nt, d) in MELODY:
    v = 0.85 if t0 < 16 else 1.0
    add(brass(nm(nt), d * 0.95, v, rel=0.18), t0, 0.32, -0.1, 0.45)
    add(brass(nm(nt) - 12, d * 0.95, v * 0.8, rel=0.18), t0, 0.2, 0.15, 0.45)

# --- Estrellas del tablero (sobre los tiempos): campanas que suben
for i, nt in enumerate(['D5', 'F5', 'A5', 'C6', 'D6']):
    add(bell(nm(nt)), 7.5 + i * 0.5, 0.35, (i - 2) * 0.3, 0.6)
# las estrellas vuelan (10 -> 11) y forman la constelación (11)
add(riser(1.0), 10.0, 0.45, 0, 0.3)
add(cymbal(3.0), 11.0, 0.8, 0, 0.5)
for i, nt in enumerate(['D6', 'A6', 'F6', 'D7']):
    add(bell(nm(nt), 2.5), 11.0 + i * 0.12, 0.18, (i - 1.5) * 0.4, 0.7)

# ---------------------------------------------------------------- mezcla

def master(L, R, SEND, N, fade_out, thr_until):
    # Reverb: respuesta al impulso sintética (sala grande, ~2,6 s)
    irn = int(2.6 * SR)
    ti = np.arange(irn) / SR
    lp = signal.butter(2, 6000 / (SR / 2))
    irs = []
    for _ in range(2):
        ir = signal.lfilter(*lp, rng.standard_normal(irn) * np.exp(-ti * 2.6))
        ir[: int(0.02 * SR)] = 0
        irs.append(ir / np.sqrt(np.sum(ir ** 2)))
    wet_l = signal.fftconvolve(SEND[0], irs[0])[:N]
    wet_r = signal.fftconvolve(SEND[1], irs[1])[:N]
    mix = np.stack([L + wet_l * 0.9, R + wet_r * 0.9], axis=1)
    # compresor (iguala el volumen entre escenas)
    mono = np.abs(mix).max(axis=1)
    win = int(0.08 * SR)
    envv = np.sqrt(signal.fftconvolve(mono ** 2, np.ones(win) / win, mode='same').clip(1e-12))
    thr = np.percentile(envv[: int(thr_until * SR)], 60)
    gain = np.where(envv > thr, (envv / thr) ** (1 / 2.0 - 1), 1.0)
    gain = signal.fftconvolve(gain, np.ones(win) / win, mode='same')
    mix = mix * gain[:, None]
    # sin subgraves que un altavoz de móvil no reproduce
    mix = signal.lfilter(*signal.butter(2, 55 / (SR / 2), 'high'), mix, axis=0)
    # limitado suave
    mix = np.tanh(mix / np.percentile(np.abs(mix), 99.95) * 1.3)
    fi = int(0.01 * SR)
    mix[:fi] *= np.linspace(0, 1, fi)[:, None]
    fo = int(fade_out * SR)
    mix[-fo:] *= np.linspace(1, 0, fo)[:, None] ** 2
    return mix * 0.93


outdir = sys.argv[1] if len(sys.argv) > 1 else 'app/src/main/res/raw'
mix = master(L, R, REVSEND, N, 1.5, 25)
sf.write(f'{outdir}/promo_theme.ogg', mix.astype(np.float32), SR, format='OGG', subtype='VORBIS')
print('ok promo_theme', f'{DUR:.1f}s')

# =============================================================================
# Sintonía del opening (marca, ~3 s): las estrellas se juntan (campanas que
# suben y viento), golpe de tambor + acorde de metales y coro en el destello.
# Sincronizado con OpeningSplash: reunión 0.1-1.2 s, destello 1.2 s, fin 2.75 s.
# =============================================================================
DUR = 3.3
N = int(SR * DUR)
L = np.zeros(N); R = np.zeros(N); REVSEND = np.zeros((2, N))
add(riser(1.2), 0.0, 0.5, 0, 0.3)
for i, nt in enumerate(['D5', 'F5', 'A5', 'C6', 'D6']):
    add(bell(nm(nt), 1.6), 0.1 + i * 0.2, 0.3, (i - 2) * 0.35, 0.6)
add(taiko(big=True), 1.2, 1.0, 0, 0.45)
add(cymbal(2.2), 1.2, 0.8, 0, 0.5)
for i, nt in enumerate(['D3', 'A3', 'D4', 'F#4', 'A4']):
    add(brass(nm(nt), 1.0, 0.9, rel=1.0), 1.2, 0.17, (i - 2) * 0.3, 0.45)
for i, nt in enumerate(['D4', 'A4']):
    add(choir(nm(nt), 1.0, 'a', rel=1.0), 1.25, 0.22, (i - 0.5) * 0.6, 0.5)
add(cello_pad(nm('D2'), 1.0, rel=1.0), 1.2, 0.3, 0, 0.3)
add(bell(nm('D7'), 1.8), 1.3, 0.2, 0.4, 0.7)
mix = master(L, R, REVSEND, N, 1.0, DUR)
sf.write(f'{outdir}/opening_sting.ogg', mix.astype(np.float32), SR, format='OGG', subtype='VORBIS')
print('ok opening_sting', f'{DUR:.1f}s')
