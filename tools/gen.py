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
byname['Tarazed'] = 97278  # el catálogo repite el nombre en Eta Aquilae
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
 # v1.10.0. Fuentes: Freidel, Schele y Parker, Maya Cosmos (1993); D. Tedlock (1985); B. Tedlock (1999);
 # revista Glifos del INAH (Orión = Ak Ek', Pléyades = Tzab, fogón = Alnitak, Saiph y Rigel).
 ("maya", [
   ("may-aak", "Áak Ekʼ", "La estrella tortuga · Orión", "Los mayas veían una tortuga celeste en Orión; de su caparazón renace el dios del maíz.", lines_of('Ori')),
   ("may-fogon", "Oxib Xkʼubʼ", "Las tres piedras del fogón · Orión", "Alnitak, Saiph y Rigel son las tres piedras del fogón; la nebulosa de Orión es su humo.", chain(['Alnitak', 'Saiph', 'Rigel', 'Alnitak'])),
   ("may-tzab", "Tzab", "El cascabel de la serpiente · las Pléyades", "Tzab es el cascabel de la víbora: un racimo de estrellas al final de su cola.", PLEIADES),
   ("may-sinaan", "Sinaʼan", "El alacrán · Escorpión", "Los mayas también vieron un alacrán en estas estrellas; Antares es la más brillante.", lines_of('Sco')),
 ]),
 # Fuentes: Urton, At the Crossroads of the Earth and the Sky (1981); Polo de Ondegardo (s. XVI);
 # Orlove, Chiang y Cane, Nature 403 (2000), para las Pléyades y la siembra de la papa.
 ("inca", [
   ("inc-qollqa", "Qollqa", "El granero · las Pléyades", "En junio, los agricultores andinos miran su brillo para decidir cuándo sembrar la papa.", PLEIADES),
   ("inc-urkuchillay", "Urkuchillay", "La llama de colores · Lira", "Los pastores la veneraban para que cuidara sus rebaños; lo contó un cronista del siglo XVI.", lines_of('Lyr')),
   ("inc-nawi", "Llamaq Ñawin", "Los ojos de la llama · Alfa y Beta Centauri", "Son los ojos de la gran llama oscura que los incas veían en la Vía Láctea.", chain(['Rigil Kentaurus', 'Hadar'])),
   ("inc-chakana", "Huchʼuy Chakana", "La chakana pequeña · la Cruz del Sur", "Chakana quiere decir puente o escalera: une el mundo de abajo con el de arriba.", lines_of('Cru')),
 ]),
 # Fuentes: las 28 mansiones y los asterismos clásicos (Xin = σ, α y τ Sco; Zhinü = α, ε y ζ Lyr; Hegu = β, α y γ Aql).
 ("china", [
   ("chi-beidou", "Běidǒu", "El cucharón del norte · la Osa Mayor", "Su mango gira con las estaciones: al caer la noche apunta al este en primavera.", DIPPER),
   ("chi-xin", "Xīn", "El corazón del dragón · Antares", "Es el corazón del Dragón Azul del Este, una de las 28 casas de la Luna.", chain(['Alniyat', 'Antares', 'Paikauhale'])),
   ("chi-zhinu", "Zhīnǚ", "La tejedora · Vega", "La tejedora del cielo espera al otro lado de la Vía Láctea a su amor, el pastor.", chain([('ε1', 'Lyr'), 'Vega', ('ζ1', 'Lyr')])),
   ("chi-niulang", "Niúláng", "El pastor · Altair", "Cruza la Vía Láctea una noche al año, sobre un puente de urracas, para ver a la tejedora.", chain(['Tarazed', 'Altair', 'Alshain'])),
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

# =============================================================================
# Ficha ampliada (SkyFacts.kt): historia/mito, estrellas principales, cuándo y
# desde dónde verla. Datos de estrellas: d3-celestial (nombres y magnitudes).
# =============================================================================
from myths_es import MYTH
CONS = {f['id']: f['properties'] for f in json.load(open(D + 'constellations.json'))['features']}
GREEK = {'α': 'Alfa', 'β': 'Beta', 'γ': 'Gamma', 'δ': 'Delta', 'ε': 'Épsilon', 'ζ': 'Zeta', 'η': 'Eta', 'θ': 'Theta',
         'ι': 'Iota', 'κ': 'Kappa', 'λ': 'Lambda', 'μ': 'Mu', 'ν': 'Nu', 'ξ': 'Xi', 'ο': 'Ómicron', 'π': 'Pi', 'ρ': 'Rho',
         'σ': 'Sigma', 'τ': 'Tau', 'υ': 'Ípsilon', 'φ': 'Fi', 'χ': 'Ji', 'ψ': 'Psi', 'ω': 'Omega'}
MAG = {f['id']: f['properties']['mag'] for f in S['features']}
grid = {}
for f in S['features']:
    ra, de = f['geometry']['coordinates']
    grid.setdefault((round(ra), round(de)), []).append((ra, de, f['id']))
MONTHS = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"]

def hip_at(ra, de):
    best = None
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for r2, d2, hid in grid.get((round(ra) + dx, round(de) + dy), []):
                dd = math.hypot((r2 - ra) * math.cos(math.radians(de)), d2 - de)
                if dd < 0.08 and (best is None or dd < best[0]): best = (dd, hid)
    return best[1] if best else None

ES_NAMES = {'Sirius': 'Sirio', 'Arcturus': 'Arturo', 'Spica': 'Espiga', 'Castor': 'Cástor', 'Pollux': 'Pólux',
            'Procyon': 'Proción', 'Canopus': 'Canopo', 'Regulus': 'Régulo', 'Aldebaran': 'Aldebarán',
            'Polaris': 'Polaris (la estrella Polar)', 'Rigil Kentaurus': 'Rigil Kentaurus (Alfa Centauri)'}
GEN_FIX = {'Cru': 'Crucis'}
SUP = str.maketrans('0123456789', '⁰¹²³⁴⁵⁶⁷⁸⁹')

def star_label(hid):
    v = N.get(str(hid), {})
    con = v.get('c', '')
    gen = GEN_FIX.get(con) or CONS.get(con, {}).get('gen', con)
    b = v.get('bayer') or ''
    greek = (GREEK.get(b[:1], b[:1]) + b[1:].translate(SUP)) if b else ''
    if v.get('name'):
        nm = ES_NAMES.get(v['name'], v['name'])
        return nm + (f" ({greek} {gen})" if greek else "")
    if greek: return f"{greek} {gen}"
    if v.get('flam'): return f"{v['flam']} {gen}"
    return None

def facts(key, segs):
    verts = {tuple(p) for s in segs for p in s}
    stars = []
    for ra, de in verts:
        h = hip_at(ra, de)
        if h is not None and h in MAG:
            lab = star_label(h)
            if lab: stars.append((MAG[h], lab))
    stars = sorted(set(stars))[:3]
    st = "|".join(f"{lab} · magnitud {m:.1f}".replace('.', ',').replace('-0,0', '0,0') for m, lab in stars)
    # centro (vector medio)
    vx = vy = vz = 0
    for ra, de in verts:
        r, d = math.radians(ra), math.radians(de)
        vx += math.cos(d) * math.cos(r); vy += math.cos(d) * math.sin(r); vz += math.sin(d)
    ra0 = (math.degrees(math.atan2(vy, vx)) / 15) % 24
    de0 = math.degrees(math.atan2(vz, math.hypot(vx, vy)))
    # mes en que pasa por lo más alto hacia las 9 de la noche
    k = round(((ra0 - 9) / 2) % 12)
    month = MONTHS[(2 + k) % 12] if k < 12 else MONTHS[2]
    if de0 >= 40: where = "Cielo norte: se ve muy bien desde el hemisferio norte y poco o nada desde el sur."
    elif de0 <= -40: where = "Cielo sur: se ve muy bien desde el hemisferio sur y poco o nada desde el norte."
    elif de0 >= 10: where = "Se ve desde casi todo el mundo, mejor desde el hemisferio norte."
    elif de0 <= -10: where = "Se ve desde casi todo el mundo, mejor desde el hemisferio sur."
    else: where = "Está sobre el ecuador celeste: se ve desde todo el mundo."
    when = f"Mejor época: las noches de {month}, hacia las 9 de la noche, cuando está más alta."
    return (key, MYTH[key], st, where, when, len(verts))

kt_f = []
for abbr, *_ in kt_iau: kt_f.append(facts(abbr, lines_of(abbr)))
for cid, items in CULTURES:
    for key, name, pop, note, segs in items: kt_f.append(facts(key, segs))
fo = ["package com.tuestudio.constelia.ui", "",
 "// ARCHIVO GENERADO por tools/gen.py: no editar a mano.",
 "// Ficha ampliada: historia (tools/myths_es.py), estrellas principales y visibilidad",
 "// (nombres y magnitudes de d3-celestial, © Olaf Frohn, licencia BSD-3).", "",
 "internal object SkyFactsData {",
 "    /** clave, historia, estrellas \"a|b|c\", desde dónde, cuándo, nº de estrellas de la figura */",
 "    val all: Array<Array<String>> = arrayOf("]
for key, myth, st, where, when, nv in kt_f:
    fo.append(f"        arrayOf({q(key)}, {q(myth)}, {q(st)}, {q(where)}, {q(when)}, {q(str(nv))}),")
fo += ["    )", "}"]
open(__import__('os').path.join(__import__('os').path.dirname(__file__), '..', 'app/src/main/java/com/tuestudio/constelia/ui/SkyFactsData.kt'), 'w').write("\n".join(fo) + "\n")
missing = [f[0] for f in kt_f if not f[2]]
print("fichas", len(kt_f), "sin estrellas:", missing)
for f in kt_f[:3] + [x for x in kt_f if x[0] in ('Ori', 'Cru', 'egi-sopdet', 'pol-matariki')]: print(f[0], f[2], f[4], f[3][:20])
