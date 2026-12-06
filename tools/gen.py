import json, math, sys
sys.path.insert(0, __import__('os').path.dirname(__file__))
from iau_es import IAU
D = __import__('os').environ.get('D3C_DATA', '/tmp/d3c/x/package/data/')  # npm pack d3-celestial
L = json.load(open(D + 'constellations.lines.json'))
N = json.load(open(D + 'starnames.json'))
S = json.load(open(D + 'stars.6.json'))
pos = {f['id']: f['geometry']['coordinates'] for f in S['features']}
byname, bybayer = {}, {}
for hid, v in N.items():
    if v.get('name'): byname.setdefault(v['name'], int(hid))
    if v.get('bayer'): bybayer.setdefault((v['bayer'], v['c']), int(hid))
def star(ref):
    if isinstance(ref, tuple):
        if ref[0] == 'radec': return [ref[1], ref[2]]
        return pos[bybayer[ref]]
    return pos[byname[ref]]

def lines_of(abbr):
    segs = []
    for f in L['features']:
        if f['id'] == abbr:
            for line in f['geometry']['coordinates']:
                for a, b in zip(line, line[1:]): segs.append((tuple(a), tuple(b)))
    return segs

def project(segs, order=None):
    """segs: lista de pares de coordenadas (ra, dec) en grados. Devuelve puntos normalizados y líneas por índice."""
    pts = []
    def idx(p):
        for i, q in enumerate(pts):
            if abs(q[0] - p[0]) < 1e-3 and abs(q[1] - p[1]) < 1e-3: return i
        pts.append(p); return len(pts) - 1
    if order:
        for p in order: idx(tuple(p))
    lines = []
    for a, b in segs:
        ia, ib = idx(a), idx(b)
        if ia != ib and (ia, ib) not in lines and (ib, ia) not in lines: lines.append((ia, ib))
    # centro: promedio de vectores
    vx = vy = vz = 0
    for ra, de in pts:
        r, d = math.radians(ra), math.radians(de)
        vx += math.cos(d) * math.cos(r); vy += math.cos(d) * math.sin(r); vz += math.sin(d)
    ra0 = math.atan2(vy, vx); de0 = math.atan2(vz, math.hypot(vx, vy))
    xy = []
    for ra, de in pts:
        r, d = math.radians(ra), math.radians(de)
        c = math.sin(de0) * math.sin(d) + math.cos(de0) * math.cos(d) * math.cos(r - ra0)
        x = math.cos(d) * math.sin(r - ra0) / c
        y = (math.cos(de0) * math.sin(d) - math.sin(de0) * math.cos(d) * math.cos(r - ra0)) / c
        xy.append((-x, -y))  # este a la izquierda (como se ve el cielo), norte arriba
    xs = [p[0] for p in xy]; ys = [p[1] for p in xy]
    w = max(xs) - min(xs); h = max(ys) - min(ys); s = max(w, h) or 1
    m = 0.07; sc = (1 - 2 * m) / s
    ox = m + ((1 - 2 * m) - w * sc) / 2; oy = m + ((1 - 2 * m) - h * sc) / 2
    out = [(round(ox + (p[0] - min(xs)) * sc, 3), round(oy + (p[1] - min(ys)) * sc, 3)) for p in xy]
    return out, lines

def chain(names):
    return [(tuple(star(a)), tuple(star(b))) for a, b in zip(names, names[1:])]

DIPPER = chain(['Alkaid', 'Mizar', 'Alioth', 'Megrez', 'Phecda', 'Merak', 'Dubhe', 'Megrez'])
PLEIADES = chain(['Taygeta', 'Maia', 'Electra', 'Merope', 'Alcyone', 'Atlas', 'Pleione']) + chain(['Maia', 'Alcyone'])
# Cinturón y espada de Orión (la espada: 42 Ori, θ1 Ori / M42 e ι Ori)
SWORD = [('radec', 83.846, -4.838), ('radec', 83.818, -5.387), ('radec', 83.858, -5.910)]
BELT_SWORD = chain(['Mintaka', 'Alnilam', 'Alnitak']) + [(tuple(star('Alnilam')), tuple(SWORD[0][1:]))] + \
    [(tuple(SWORD[i][1:]), tuple(SWORD[i + 1][1:])) for i in range(2)]

CULTURES = [
 ("azteca", [
   ("azt-tianquiztli", "Tianquiztli", "El mercado · las Pléyades", "Los mexicas vigilaban su paso por el cenit para la ceremonia del Fuego Nuevo, cada 52 años.", PLEIADES),
   ("azt-mamalhuaztli", "Mamalhuaztli", "Los palos de fuego · cinturón y espada de Orión", "Representa los palos con que se encendía el fuego nuevo; así lo registró Sahagún.", BELT_SWORD),
   ("azt-colotl", "Citlalcolotl", "El alacrán de estrellas · Escorpión", "Los mexicas también vieron un alacrán en estas estrellas, igual que los griegos.", lines_of('Sco')),
   ("azt-xonecuilli", "Citlalxonecuilli", "La estrella torcida · en forma de S", "Figura en forma de S que Sahagún describe; se suele identificar con la Osa Menor.", lines_of('UMi')),
 ]),
 ("egipcia", [
   ("egi-sah", "Sah", "Sah · el alma de Osiris (Orión)", "Los egipcios veían en Orión a Sah, ligado a Osiris y a la vida después de la muerte.", lines_of('Ori')),
   ("egi-sopdet", "Sopdet", "Sopdet · la diosa Isis (Sirio)", "Su salida al amanecer anunciaba la crecida del Nilo y el año nuevo egipcio.", lines_of('CMa')),
   ("egi-meskhetyu", "Meskhetyu", "La pata del toro · la Osa Mayor", "Estas estrellas que nunca se ponen eran la pata de un toro en los techos de los templos.", DIPPER),
 ]),
 ("arabe", [
   ("ara-banat", "Banāt Naʿsh", "Las hijas del féretro · la Osa Mayor", "El cuenco era un féretro y las tres estrellas del mango, las hijas que lo siguen.", DIPPER),
   ("ara-thurayya", "Al-Thurayyā", "Las Pléyades", "Muy citadas en la poesía árabe; su salida marcaba estaciones de lluvia.", PLEIADES),
   ("ara-aqrab", "Al-ʿAqrab", "El escorpión", "De aquí vienen nombres de estrellas como Antares (Qalb al-ʿAqrab, el corazón del escorpión).", lines_of('Sco')),
   ("ara-jabbar", "Al-Jabbār", "El gigante · Orión", "Betelgeuse viene del árabe Yad al-Jawzāʾ, la mano de Al-Jawzāʾ.", lines_of('Ori')),
 ]),
 ("hindu", [
   ("hin-saptarishi", "Saptarishi", "Los siete sabios · la Osa Mayor", "Cada estrella es uno de los siete grandes sabios (rishis) de los textos védicos.", DIPPER),
   ("hin-krittika", "Krittika", "Las Pléyades · una nakshatra", "Una de las 27 casas lunares (nakshatras); se asocia a Agni, el fuego.", PLEIADES),
   ("hin-mriga", "Mriga", "El ciervo · Orión", "Un ciervo atravesado por una flecha: las tres estrellas del cinturón.", lines_of('Ori')),
 ]),
 ("polinesia", [
   ("pol-makau", "Ka Makau Nui o Māui", "El gran anzuelo de Māui · Escorpión", "Con este anzuelo el semidiós Māui sacó islas del fondo del mar.", lines_of('Sco')),
   ("pol-matariki", "Matariki", "Las Pléyades", "Su salida marca el año nuevo maorí; en Hawái se llaman Makaliʻi.", PLEIADES),
   ("pol-nahiku", "Nā Hiku", "Los Siete · la Osa Mayor", "Los navegantes hawaianos la usan para hallar el norte en sus viajes en canoa.", DIPPER),
 ]),
 ("nordica", [
   ("nor-karlavagn", "Karlavagnen", "El carro · la Osa Mayor", "En Escandinavia se le llamó el carro de Odín y después el carro de Carlos.", DIPPER),
   ("nor-frigg", "Friggerock", "La rueca de Frigg · cinturón de Orión", "Las tres estrellas del cinturón eran la rueca con que hila la diosa Frigg.", BELT_SWORD),
 ]),
]

def enc(points, lines):
    return ";".join(f"{x},{y}" for x, y in points), ";".join(f"{a},{b}" for a, b in lines)

kt_iau, js = [], {}
for abbr in [f['id'] for f in L['features']]:
    if abbr in [e[0] for e in kt_iau]: continue
    p, l = project(lines_of(abbr))
    name, pop, note = IAU[abbr]
    kt_iau.append((abbr, name, pop, note, p, l))
    js[abbr] = {"name": name, "popular": pop, "note": note, "points": p, "lines": l}
kt_cul = []
for cid, items in CULTURES:
    for key, name, pop, note, segs in items:
        p, l = project(segs)
        kt_cul.append((cid, key, name, pop, note, p, l))
        js[key] = {"name": name, "popular": pop, "note": note, "points": p, "lines": l, "culture": cid}

def q(s): return '"' + s.replace('\\', '\\\\').replace('"', '\\"').replace('$', '\\$') + '"'
out = ["package com.tuestudio.constelia.ui", "",
 "// ARCHIVO GENERADO por tools/gen.py: no editar a mano.",
 "// Figuras: líneas de constelación de d3-celestial (© Olaf Frohn, licencia BSD-3), a partir",
 "// de posiciones reales de estrellas (RA/Dec), proyectadas con proyección gnomónica.", "",
 "internal object SkyData {",
 "    /** clave, nombre, popular, nota, puntos \"x,y;...\", líneas \"a,b;...\" */",
 "    val iau: Array<Array<String>> = arrayOf("]
for abbr, name, pop, note, p, l in kt_iau:
    pe, le = enc(p, l)
    out.append(f"        arrayOf({q(abbr)}, {q(name)}, {q(pop)}, {q(note)}, {q(pe)}, {q(le)}),")
out.append("    )")
out.append("    /** cultura, clave, nombre, popular, nota, puntos, líneas */")
out.append("    val cultures: Array<Array<String>> = arrayOf(")
for cid, key, name, pop, note, p, l in kt_cul:
    pe, le = enc(p, l)
    out.append(f"        arrayOf({q(cid)}, {q(key)}, {q(name)}, {q(pop)}, {q(note)}, {q(pe)}, {q(le)}),")
out.append("    )")
out.append("}")
open(__import__('os').path.join(__import__('os').path.dirname(__file__), '..', 'app/src/main/java/com/tuestudio/constelia/ui/SkyData.kt'), 'w').write("\n".join(out) + "\n")
json.dump(js, open(__import__('os').path.join(__import__('os').path.dirname(__file__), 'sky.json'), 'w'), ensure_ascii=False, separators=(',', ':'))
print(len(kt_iau), len(kt_cul), sorted((len(e[4]), e[0]) for e in kt_iau)[:6])
for c in kt_cul: print(c[1], len(c[5]), len(c[6]))
