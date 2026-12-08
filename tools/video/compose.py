#!/usr/bin/env python3
"""Monta el video promocional de Constelia (1920x1080, 30 fps) a partir de clips
reales grabados en el emulador.  Uso: compose.py CLIPS_DIR MUSIC OUT.mp4 FONTS_DIR"""
import math, subprocess, sys, random
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

CLIPS, MUSIC, OUT, FONTS = sys.argv[1:5]
W, H, FPS = 1920, 1080, 30

NOCHE = (11, 16, 38); AZUL = (27, 36, 82); ORO = (242, 193, 78)
LINEA = (233, 196, 106); BLANCO = (243, 238, 223); NIEBLA = (142, 151, 194)

def font(name, size): return ImageFont.truetype(f"{FONTS}/{name}.ttf", size)

# ---------- Línea de tiempo ----------
# (archivo, inicio en el clip, duración, velocidad)
import json, os
TL = json.load(open(os.path.join(os.path.dirname(__file__), "timeline.json")))
SEGMENTS = TL["segments"]          # [{"clip": "02-partida", "from": 1.0, "dur": 5.0, "speed": 1.0} | {"card": "intro", "dur": 3}]
CAPTIONS = TL["captions"]          # [{"t0": 3.0, "t1": 6.0, "title": "...", "sub": "..."}]
TOTAL = sum(s["dur"] for s in SEGMENTS)
NF = int(round(TOTAL * FPS))

# ---------- Fondo: degradado nocturno + estrellas que titilan ----------
yy = np.linspace(0, 1, H)[:, None, None]
xx = np.linspace(0, 1, W)[None, :, None]
top = np.array([5, 7, 20], float); bot = np.array(AZUL, float) * 0.75
bg = top * (1 - yy) + bot * yy + np.zeros((1, W, 1))
glow = np.exp(-(((xx - 0.30) / 0.35) ** 2 + ((yy - 0.55) / 0.45) ** 2))
bg = bg + glow * np.array([30, 26, 60], float) * 0.6
rng = random.Random(7)
STARS = [(rng.randrange(W), rng.randrange(H), rng.random() ** 2.5, rng.uniform(0.3, 1.6), rng.uniform(0, 6.3)) for _ in range(420)]
sx = np.array([s[0] for s in STARS]); sy = np.array([s[1] for s in STARS])
sb = 0.25 + 0.75 * np.array([s[2] for s in STARS]); sf = np.array([s[3] for s in STARS]); sp = np.array([s[4] for s in STARS])

DITHER = [np.random.default_rng(i).uniform(-1.5, 1.5, (H, W, 1)) for i in range(4)]
def background(t):
    img = bg + DITHER[int(t * FPS) % 4]
    b = sb * (0.55 + 0.45 * np.sin(sp + t * sf * 2.2)) * 255
    for dx, dy, k in ((0, 0, 1.0), (1, 0, .35), (-1, 0, .35), (0, 1, .35), (0, -1, .35)):
        x = np.clip(sx + dx, 0, W - 1); y = np.clip(sy + dy, 0, H - 1)
        np.add.at(img, (y, x), (b * k)[:, None] * np.array([1.0, 0.97, 0.9]))
    # Estrellas grandes con destello
    return img

# ---------- Teléfono ----------
PH = 960                     # alto de la pantalla del teléfono
PW = int(round(PH * 1080 / 2320 / 2)) * 2
BEZ = 14
PX = 1130; PY = (H - PH) // 2  # esquina sup. izq. de la pantalla
def rounded_mask(w, h, r):
    m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
    return np.asarray(m, float)[:, :, None] / 255
SCREEN_MASK = rounded_mask(PW, PH, 44)
frame_img = Image.new("RGBA", (PW + 2 * BEZ + 80, PH + 2 * BEZ + 80), (0, 0, 0, 0))
d = ImageDraw.Draw(frame_img)
d.rounded_rectangle((40, 40, 40 + PW + 2 * BEZ, 40 + PH + 2 * BEZ), 58, fill=(0, 0, 0, 170))
frame_img = frame_img.filter(ImageFilter.GaussianBlur(18))
d = ImageDraw.Draw(frame_img)
d.rounded_rectangle((40, 40, 40 + PW + 2 * BEZ - 1, 40 + PH + 2 * BEZ - 1), 58, fill=(18, 20, 34, 255), outline=(70, 78, 120, 255), width=3)
FRAME = np.asarray(frame_img, float)
FX = PX - BEZ - 40; FY = PY - BEZ - 40

def paste_rgba(img, rgba, x, y, alpha=1.0):
    h, w = rgba.shape[:2]
    x0, y0 = max(x, 0), max(y, 0); x1, y1 = min(x + w, W), min(y + h, H)
    if x1 <= x0 or y1 <= y0: return
    sub = rgba[y0 - y:y1 - y, x0 - x:x1 - x]
    a = sub[:, :, 3:4] / 255 * alpha
    img[y0:y1, x0:x1] = img[y0:y1, x0:x1] * (1 - a) + sub[:, :, :3] * a

# ---------- Textos ----------
def text_layer(lines, width=900):
    """lines: [(texto, fuente, tamaño, color, espacio_antes)] -> RGBA ndarray"""
    hgt = sum(int(sz * 1.18) * len(t.split("\n")) + sp for t, _, sz, _, sp in lines) + 40
    im = Image.new("RGBA", (width, hgt), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    y = 10
    for txt, fn, sz, col, sp in lines:
        y += sp
        f = font(fn, sz)
        for ln in txt.split("\n"):
            dr.text((0, y), ln, font=f, fill=col + (255,))
            y += int(sz * 1.18)
    return np.asarray(im, float)

def centered_layer(lines, width=W):
    hgt = sum(int(sz * 1.25) + sp for _, _, sz, _, sp in lines) + 40
    im = Image.new("RGBA", (width, hgt), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    y = 10
    for txt, fn, sz, col, sp in lines:
        y += sp; f = font(fn, sz)
        tracking = sz * 0.18 if fn.startswith("cinzel") else 0
        tw = sum(dr.textlength(ch, font=f) for ch in txt) + tracking * (len(txt) - 1)
        x = (width - tw) / 2
        for ch in txt:
            dr.text((x, y), ch, font=f, fill=col + (255,)); x += dr.textlength(ch, font=f) + tracking
        y += int(sz * 1.25)
    return np.asarray(im, float)

CAP_LAYERS = []
for c in CAPTIONS:
    lines = [(c["title"], "cinzel_700", 74, ORO, 0)]
    if c.get("sub"): lines.append((c["sub"], "lexend_400", 38, BLANCO, 20))
    CAP_LAYERS.append(text_layer(lines))

BRAND = centered_layer([("CONSTELIA", "cinzel_700", 132, ORO, 0), ("Puzle de Estrellas", "lexend_400", 44, BLANCO, 10)])
END = centered_layer([("CONSTELIA", "cinzel_700", 132, ORO, 0), ("Puzle de Estrellas", "lexend_400", 44, BLANCO, 10),
                      ("Próximamente en Google Play", "lexend_600", 40, LINEA, 70),
                      ("Quintanilla Software", "lexend_400", 28, NIEBLA, 26)])
TAG = text_layer([("CONSTELIA", "cinzel_700", 34, ORO, 0)], 400)

def star_shape(cx, cy, r, img, alpha):
    """estrella de cuatro puntas dorada (destello)."""
    s = int(r * 2.4); im = Image.new("RGBA", (2 * s, 2 * s), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    pts = []
    for k in range(8):
        ang = k * math.pi / 4 - math.pi / 2; rad = r if k % 2 == 0 else r * 0.28
        pts.append((s + rad * math.cos(ang), s + rad * math.sin(ang)))
    dr.polygon(pts, fill=ORO + (255,))
    im = Image.alpha_composite(im.filter(ImageFilter.GaussianBlur(r * 0.35)), im)
    paste_rgba(img, np.asarray(im, float), int(cx - s), int(cy - s), alpha)

# ---------- Lectura de clips ----------
def clip_frames(name, start, dur, speed):
    n = int(round(dur * FPS))
    vf = f"setpts=PTS/{speed},fps={FPS},crop=1080:2320:0:80,scale={PW}:{PH}:flags=lanczos"
    cmd = ["ffmpeg", "-v", "error", "-ss", str(start), "-t", str(dur * speed + 0.5), "-i", f"{CLIPS}/{name}.mp4",
           "-vf", vf, "-f", "rawvideo", "-pix_fmt", "rgb24", "-"]
    p = subprocess.Popen(cmd, stdout=subprocess.PIPE)
    last = None
    for _ in range(n):
        buf = p.stdout.read(PW * PH * 3)
        if len(buf) == PW * PH * 3: last = np.frombuffer(buf, np.uint8).reshape(PH, PW, 3).astype(float)
        yield last
    p.stdout.close(); p.wait()

def ease(x): x = min(max(x, 0), 1); return x * x * (3 - 2 * x)

# ---------- Render ----------
enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
                        "-i", MUSIC, "-filter_complex", f"[1:a]afade=t=out:st={TOTAL - 1.5}:d=1.5[a]", "-map", "0:v", "-map", "[a]",
                        "-c:v", "libx264", "-preset", "slow", "-crf", "18", "-pix_fmt", "yuv420p", "-profile:v", "high",
                        "-c:a", "aac", "-b:a", "192k", "-t", f"{TOTAL}", "-movflags", "+faststart", OUT], stdin=subprocess.PIPE)
t = 0.0; fi = 0
phone_vis = 0.0
for seg in SEGMENTS:
    dur = seg["dur"]
    src = clip_frames(seg["clip"], seg["from"], dur, seg.get("speed", 1.0)) if "clip" in seg else None
    nseg = int(round(dur * FPS))
    for k in range(nseg):
        tt = fi / FPS; lt = k / FPS
        img = background(tt)
        if "card" in seg:
            a = ease(lt / 0.8) * (1 - ease((lt - (dur - 0.5)) / 0.5) if seg["card"] == "intro" else 1)
            lay = BRAND if seg["card"] == "intro" else END
            y = (H - lay.shape[0]) // 2 - (40 if seg["card"] == "end" else 0) + int(20 * (1 - ease(lt / 1.2)))
            paste_rgba(img, lay, 0, y, a)
            star_shape(W / 2, y - 40, 34 + 6 * math.sin(tt * 3), img, a)
        else:
            fr = next(src)
            # aparición del teléfono
            slide = 1 - ease((tt - seg.get("phone_in", -1)) / 0.7) if "phone_in" in seg else 0
            off = int(slide * 700)
            paste_rgba(img, FRAME, FX + off, FY)
            if fr is not None:
                x0 = PX + off
                if x0 < W:
                    w = min(PW, W - x0)
                    m = SCREEN_MASK[:, :w]
                    img[PY:PY + PH, x0:x0 + w] = img[PY:PY + PH, x0:x0 + w] * (1 - m) + fr[:, :w] * m
            paste_rgba(img, TAG, 120, 90, 0.9)
        for c, lay in zip(CAPTIONS, CAP_LAYERS):
            if c["t0"] - 0.1 <= tt <= c["t1"] + 0.1:
                a = ease((tt - c["t0"]) / 0.45) * (1 - ease((tt - (c["t1"] - 0.4)) / 0.4))
                dy = int(24 * (1 - ease((tt - c["t0"]) / 0.6)))
                paste_rgba(img, lay, 120, (H - lay.shape[0]) // 2 + dy, a)
        # fundido de entrada/salida general
        g = ease(tt / 0.5) * (1 - ease((tt - (TOTAL - 0.6)) / 0.6))
        img = np.clip(img * g, 0, 255).astype(np.uint8)
        enc.stdin.write(img.tobytes()); fi += 1
    t += dur
    print(f"segmento listo {seg.get('clip', seg.get('card'))} ({fi}/{NF})", flush=True)
enc.stdin.close(); enc.wait()
print("listo", OUT)
