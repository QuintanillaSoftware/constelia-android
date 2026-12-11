"""Genera ui/SkyMapData.kt para el Mapa de viaje estelar (v1.0.0).

Usa los mismos datos que gen.py (d3-celestial, © Olaf Frohn, BSD-3):
- centro real (RA/Dec) y tamaño angular de cada constelación oficial;
- orden en que se encienden sus estrellas (de la más brillante, siguiendo las líneas);
- nombre propio de cada estrella cuando lo tiene (Betelgeuse, Rigel...);
- la ruta del viaje: de Orión a la vecina más cercana, y así hasta las 88;
- estrellas de fondo reales (magnitud <= 4,5) para el mapa.

Uso: D3C_DATA=/ruta/package/data/ python3 tools/gen_map.py
"""
import json, math, os, sys
D = os.environ.get('D3C_DATA', '/tmp/d3c/x/package/data/')  # npm pack d3-celestial
L = json.load(open(D + 'constellations.lines.json'))
N = json.load(open(D + 'starnames.json'))
S = json.load(open(D + 'stars.6.json'))
ES_NAMES = {'Sirius': 'Sirio', 'Arcturus': 'Arturo', 'Spica': 'Espiga', 'Castor': 'Cástor', 'Pollux': 'Pólux',
            'Procyon': 'Proción', 'Canopus': 'Canopo', 'Regulus': 'Régulo', 'Aldebaran': 'Aldebarán',
            'Polaris': 'Polaris', 'Rigil Kentaurus': 'Alfa Centauri'}

def lines_of(abbr):
    segs = []
    for f in L['features']:
        if f['id'] == abbr:
            for line in f['geometry']['coordinates']:
                for a, b in zip(line, line[1:]): segs.append((tuple(a), tuple(b)))
    return segs

MAG = {f['id']: f['properties']['mag'] for f in S['features']}
pos = {f['id']: f['geometry']['coordinates'] for f in S['features']}
grid = {}
for hid, (ra, de) in pos.items():
    grid.setdefault((round(ra), round(de)), []).append((ra, de, hid))

def hip_at(ra, de):
    best = None
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for r2, d2, hid in grid.get((round(ra) + dx, round(de) + dy), []):
                dd = math.hypot((r2 - ra) * math.cos(math.radians(de)), d2 - de)
                if dd < 0.08 and (best is None or dd < best[0]): best = (dd, hid)
    return best[1] if best else None

def vertices(segs):
    """Mismo orden de puntos que project() en gen.py."""
    pts = []
    def idx(p):
        for i, q in enumerate(pts):
            if abs(q[0] - p[0]) < 1e-3 and abs(q[1] - p[1]) < 1e-3: return i
        pts.append(p); return len(pts) - 1
    lines = []
    for a, b in segs:
        ia, ib = idx(a), idx(b)
        if ia != ib and (ia, ib) not in lines and (ib, ia) not in lines: lines.append((ia, ib))
    return pts, lines

def center_and_size(pts):
    vx = vy = vz = 0
    for ra, de in pts:
        r, d = math.radians(ra), math.radians(de)
        vx += math.cos(d) * math.cos(r); vy += math.cos(d) * math.sin(r); vz += math.sin(d)
    ra0 = math.atan2(vy, vx); de0 = math.atan2(vz, math.hypot(vx, vy))
    xs, ys = [], []
    for ra, de in pts:
        r, d = math.radians(ra), math.radians(de)
        c = math.sin(de0) * math.sin(d) + math.cos(de0) * math.cos(d) * math.cos(r - ra0)
        xs.append(math.cos(d) * math.sin(r - ra0) / c)
        ys.append((math.cos(de0) * math.sin(d) - math.sin(de0) * math.cos(d) * math.cos(r - ra0)) / c)
    ext = max(max(xs) - min(xs), max(ys) - min(ys))
    return (math.degrees(ra0) % 360, math.degrees(de0), math.degrees(ext))

def ang(a, b):
    r1, d1, r2, d2 = map(math.radians, (a[0], a[1], b[0], b[1]))
    return math.degrees(math.acos(max(-1, min(1, math.sin(d1) * math.sin(d2) + math.cos(d1) * math.cos(d2) * math.cos(r1 - r2)))))

def name_of(hid):
    v = N.get(str(hid), {})
    if v.get('name'): return ES_NAMES.get(v['name'], v['name'])
    return ""

cons = {}
for abbr in [f['id'] for f in L['features']]:
    if abbr in cons: continue
    pts, lines = vertices(lines_of(abbr))
    hips = [hip_at(ra, de) for ra, de in pts]
    mags = [MAG.get(h, 6.0) if h is not None else 6.0 for h in hips]
    # Orden de encendido: la más brillante primero, luego siempre la más brillante
    # conectada a una ya encendida (así cada estrella nueva suma una línea).
    adj = {i: set() for i in range(len(pts))}
    for a, b in lines: adj[a].add(b); adj[b].add(a)
    order, lit = [], set()
    while len(order) < len(pts):
        front = [i for i in range(len(pts)) if i not in lit and any(j in lit for j in adj[i])]
        if not front: front = [i for i in range(len(pts)) if i not in lit]
        nxt = min(front, key=lambda i: mags[i])
        order.append(nxt); lit.add(nxt)
    c = center_and_size(pts)
    cons[abbr] = dict(order=order, names=[name_of(h) if h is not None else "" for h in hips],
                      center=c, n=len(pts))

# Ruta del viaje: tres figuras pequeñas y famosas para empezar (la primera se
# completa en 4 cielos), luego Orión, y desde ahí salta siempre a la constelación
# más cercana que falte.
route = ["Cru", "Cas", "Lyr", "Ori"]
left = set(cons) - set(route)
while left:
    cur = cons[route[-1]]['center']
    nxt = min(left, key=lambda k: (ang(cur, cons[k]['center']), k))
    route.append(nxt); left.remove(nxt)

bg = sorted(((ra, de, m) for hid, (ra, de) in pos.items() for m in [MAG[hid]] if m <= 4.5), key=lambda s: s[2])

def q(s): return '"' + s.replace('\\', '\\\\').replace('"', '\\"').replace('$', '\\$') + '"'
out = ["package com.tuestudio.constelia.ui", "",
       "// ARCHIVO GENERADO por tools/gen_map.py: no editar a mano.",
       "// Posiciones reales (d3-celestial, © Olaf Frohn, licencia BSD-3).", "",
       "internal object SkyMapData {",
       "    /** Ruta del viaje estelar: cada cielo resuelto enciende la siguiente estrella. */",
       "    val route: Array<String> = arrayOf(" + ", ".join(q(k) for k in route) + ")",
       "    /** clave, \"ra,dec,tamaño\" (grados), orden de encendido \"i;j;...\", nombres propios \"a|b|...\" */",
       "    val cons: Array<Array<String>> = arrayOf("]
for k in route:
    c = cons[k]
    ra, de, ext = c['center']
    out.append(f"        arrayOf({q(k)}, {q(f'{ra:.2f},{de:.2f},{ext:.2f}')}, {q(';'.join(map(str, c['order'])))}, {q('|'.join(c['names']))}),")
out.append("    )")
out.append("    /** Estrellas de fondo reales hasta magnitud 4,5: \"ra,dec,mag;...\" */")
chunks = []
cur = []
for ra, de, m in bg:
    cur.append(f"{ra:.1f},{de:.1f},{m:.1f}")
    if len(cur) == 150: chunks.append(";".join(cur)); cur = []
if cur: chunks.append(";".join(cur))
out.append("    val background: Array<String> = arrayOf(")
for ch in chunks: out.append(f"        {q(ch)},")
out.append("    )")
out.append("}")
dst = os.path.join(os.path.dirname(__file__), '..', 'app/src/main/java/com/tuestudio/constelia/ui/SkyMapData.kt')
open(dst, 'w').write("\n".join(out) + "\n")
print(len(route), sum(c['n'] for c in cons.values()), len(bg), route[:12])
