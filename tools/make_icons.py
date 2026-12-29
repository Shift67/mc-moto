"""產生 16x16 物品圖示，照原版的畫法：光從左上來、沒有黑外框、描邊用同色系的深色、每種材質五階顏色。
每個圖示由幾個零件疊起來，明暗自動算。執行：python tools/make_icons.py"""
import json, math, os
from PIL import Image
base = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/yoyo-moto')
RAMP = {  # 描邊、暗、中、亮、反光
    'iron': '353535 6b6b6b a2a2a2 d2d2d2 ffffff', 'steel': '1f1d22 38353c 524e57 716c77 9a95a1', 'red': '430a0a 7c1212 a91b1b d0312a f4736a',
    'gold': '56370a 96600f d1921c f7cf45 fff6b5', 'copper': '4d2013 87402a b65c40 de8260 fbbf9c', 'black': '111013 201e23 2e2b32 403c45 5f5a66',
    'glass': '17405c 2f6f95 57a2cc 92d2ec e6fbff', 'lava': '5a1504 a33208 dc5910 f98f1e ffe06a', 'obsidian': '170a27 301656 4b2484 7540bd b78af0',
    'leather': '3a1d0f 63351c 8a4c29 ab6539 cf8b59', 'spark': 'b86a08 e89a10 ffd23c fff08a ffffff'}
RAMP = {k: [tuple(bytes.fromhex(c)) + (255,) for c in v.split()] for k, v in RAMP.items()}

class Icon:
    def __init__(s): s.part, s.mat, s.fix = {}, [], {}
    def add(s, mat, test):
        s.mat.append(mat); n = len(s.mat) - 1
        for y in range(16):
            for x in range(16):
                if test(x + .5, y + .5): s.part[x, y] = n; s.fix.pop((x, y), None)
        return s
    def rect(s, m, x0, y0, x1, y1): return s.add(m, lambda x, y: x0 <= x <= x1 and y0 <= y <= y1)
    def disc(s, m, cx, cy, r, hole=0): return s.add(m, lambda x, y: hole <= math.hypot(x - cx, y - cy) <= r)
    def poly(s, m, *p):
        def inside(x, y):
            c = False
            for (ax, ay), (bx, by) in zip(p, p[1:] + p[:1]):
                if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax: c = not c
            return c
        return s.add(m, inside)
    def diag(s, m, u0, v0, u1, v1):
        """斜放的長方形：u 往右上，v 往右下，原點在正中間，像原版工具那樣。"""
        def t(x, y):
            u, v = ((x - 8) - (y - 8)) * .7071, ((x - 8) + (y - 8)) * .7071
            return u0 <= u <= u1 and v0 <= v <= v1
        return s.add(m, t)
    def dot(s, tone, *pts):
        for p in pts: s.fix[p] = tone
        return s
    def px(s, m, *pts): return s.add(m, lambda x, y: (int(x), int(y)) in pts)
    def draw(s):
        im = Image.new('RGBA', (16, 16)); g = s.part.get
        rim = {p for p in s.part if any(g((p[0] + a, p[1] + b)) is None for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
        for (x, y), n in s.part.items():
            r, b, l, t = g((x + 1, y)), g((x, y + 1)), g((x - 1, y)), g((x, y - 1))
            if r is None or b is None: k = 0
            elif l is None or t is None: k = 1
            elif r != n and r < n or b != n and b < n: k = 1
            elif l != n and l < n or t != n and t < n: k = 4
            elif (x - 1, y) in rim or (x, y - 1) in rim: k = 4 if (x - 1, y) in rim and (x, y - 1) in rim or (x + y) % 3 else 3
            elif (x + 1, y) in rim or (x, y + 1) in rim: k = 2
            else: k = 3
            im.putpixel((x, y), RAMP[s.mat[n]][s.fix.get((x, y), k)])
        return im

I = {}
def new(n): I[n] = Icon(); return I[n]

i = new('engine_piston'); i.diag('iron', -8, -1.5, 1, 1.5); i.disc('steel', 3.4, 12.6, 2.6, 1); i.diag('iron', 0, -4.4, 7.4, 4.4); i.diag('steel', 4.4, -4.4, 5.2, 4.4)
i = new('cylinder'); i.rect('steel', 4, 2, 12, 15)
for y in (3, 6, 9, 12): i.rect('iron', 2, y - 1, 14, y + 1)
i.rect('copper', 5, 1, 11, 3); i.rect('steel', 6, 13, 10, 15)
i = new('crankshaft'); i.diag('iron', -9, -1.3, 9, 1.3); i.diag('steel', -5.2, -2, -2.6, 5.4); i.diag('steel', 2.6, -2, 5.2, 5.4); i.diag('iron', -2.6, 2.4, 2.6, 5)
i = new('gearbox')
def gear(i, m, cx, cy, r, n, ph=0):
    i.add(m, lambda x, y: math.hypot(x - cx, y - cy) <= r + (1.3 if math.cos(n * math.atan2(y - cy, x - cx) + ph) > .15 else 0))
gear(i, 'iron', 6.5, 6.5, 4.4, 8); i.disc('steel', 6.5, 6.5, 1.6); gear(i, 'gold', 11.5, 11.5, 2.6, 4); i.disc('black', 11.5, 11.5, .8)
i = new('ignition'); i.diag('steel', -7, -1.2, -3, 1.2); i.diag('copper', -3.4, -2.6, -.6, 2.6); i.diag('iron', -.6, -2.2, 4, 2.2); i.diag('red', 4, -1.4, 8, 1.4)
i.px('spark', (1, 11), (2, 14), (4, 15), (0, 14), (1, 15)).dot(2, (1, 11), (4, 15)).dot(4, (1, 14))
i = new('engine'); i.poly('steel', (2, 7), (14, 7), (15, 10), (15, 15), (1, 15), (1, 10)); i.poly('iron', (2, 1), (7, 1), (8, 8), (3, 8)); i.poly('iron', (9, 1), (14, 1), (13, 8), (8, 8))
i.dot(1, (3, 3), (4, 3), (5, 3), (3, 5), (4, 5), (5, 5), (10, 3), (11, 3), (12, 3), (10, 5), (11, 5)); i.disc('iron', 5, 11.5, 2.5); i.disc('red', 11.5, 11.5, 1.6)
i = new('frame'); i.poly('iron', (0, 5), (12, 3), (12, 6), (0, 8)); i.poly('iron', (2, 7), (5, 7), (9, 13), (7, 15)); i.poly('iron', (10, 5), (13, 5), (10, 15), (7, 15)); i.poly('steel', (11, 1), (14, 1), (16, 8), (13, 8)); i.disc('steel', 8, 13.5, 2.1)
i = new('exhaust'); i.diag('iron', -9, 0, -1, 2.4); i.diag('iron', -3, -2.4, 7.4, 2.6); i.diag('steel', 5.6, -2.4, 7.8, 2.6); i.diag('copper', -3.4, -2.4, -2, 2.6)
i = new('wheel'); i.disc('black', 8, 8, 7.6); i.disc('iron', 8, 8, 5.1, 3.6); i.add('steel', lambda x, y: math.hypot(x - 8, y - 8) < 3.6); i.add('iron', lambda x, y: math.hypot(x - 8, y - 8) < 4.4 and (abs(x - 8) < 1 or abs(y - 8) < 1)); i.disc('red', 8, 8, 1.2)
i = new('front_fork'); i.diag('gold', -8.6, -4.4, 1.5, -1.6); i.diag('gold', -8.6, 1.6, 1.5, 4.4); i.diag('iron', 0, -4.4, 6.5, -1.6); i.diag('iron', 0, 1.6, 6.5, 4.4); i.diag('steel', 2.4, -5.2, 5, 5.2)
i = new('fuel_tank'); i.poly('steel', (2, 11), (13, 11), (12, 14), (3, 14)); i.poly('red', (0, 11), (2, 8), (6, 4.6), (11, 4), (15, 6), (16, 9), (14, 12), (1, 12.6)); i.rect('iron', 8, 2, 12, 5)
i.dot(4, (4, 9), (5, 9), (6, 9), (7, 8), (8, 8), (9, 8), (10, 8)).dot(1, (5, 10), (6, 10), (7, 10), (8, 9), (9, 9), (10, 9), (11, 9))
i = new('fairing'); i.poly('glass', (3, 7), (6, 2), (9, 1), (12, 7)); i.poly('red', (0, 5), (3, 6), (11, 6), (16, 10), (14, 12), (10, 12), (8, 16), (4, 16), (2, 12), (0, 9))
i.px('spark', (12, 9), (13, 9), (13, 10)).dot(4, (12, 9), (13, 9)).dot(3, (13, 10)); i.px('iron', (2, 9), (3, 9), (4, 10), (5, 10), (6, 11), (7, 11)).dot(4, (2, 9), (3, 9), (4, 10), (5, 10), (6, 11), (7, 11))
i.px('black', (5, 13), (6, 13), (5, 14))
i = new('seat'); i.poly('red', (2, 11), (12, 10), (12, 13), (4, 14)); i.poly('black', (0, 8), (2, 6.6), (7, 7.6), (10, 6), (12, 3), (15, 2), (16, 4), (14, 9), (11, 12), (3, 12), (0, 11))
i.dot(4, (3, 8), (4, 8), (5, 9), (6, 9), (8, 9), (9, 8), (11, 6), (12, 5)).dot(1, (4, 10), (6, 10), (8, 10), (10, 9), (12, 7))
i = new('moto')
for x in (3.5, 12.5): i.disc('black', x, 11.5, 3.6); i.disc('iron', x, 11.5, 1.9); i.disc('black', x, 11.5, .6)
i.poly('steel', (5.6, 8), (10, 8), (10, 13), (6.4, 13)); i.poly('gold', (10.8, 6), (12.2, 6), (13.2, 11), (12, 11)); i.poly('glass', (10, 5), (11, 1), (13, 1), (13, 5))
i.poly('red', (0, 3), (3, 5), (6, 5.6), (8, 3.4), (12, 3.6), (15, 7), (12, 8), (10, 11), (7, 9.4), (5, 7.6), (2, 7)); i.px('black', (3, 5), (4, 5), (5, 5), (6, 5), (4, 6)).dot(3, (3, 5), (4, 5)); i.px('spark', (13, 6)).dot(4, (13, 6))
i.px('iron', (8, 7), (9, 7), (10, 6)).dot(4, (8, 7), (9, 7), (10, 6))
i = new('moto_key'); i.diag('red', 0, -3.8, 8, 3.8); i.diag('iron', -9, -1.2, 2, 1.2); i.diag('iron', -7.6, 0, -5.8, 3.6); i.diag('iron', -4.4, 0, -2.8, 3.2); i.disc('steel', 12, 4, 1.2)
for n, m in (('fuel_can_empty', 'iron'), ('fuel_can_full', 'red')):
    i = new(n); i.rect('steel', 4, 1, 11, 3); i.rect('steel', 4, 1, 6, 5); i.rect('steel', 9, 1, 11, 5); i.poly(m, (2, 5), (12, 5), (14, 7), (14, 15), (2, 15)); i.rect('gold', 11, 2, 14, 6)
    i.dot(1, *[(a, a + 3) for a in range(4, 11)], *[(a, 17 - a) for a in range(4, 11)]).dot(4, *[(a - 1, a + 3) for a in range(5, 8)])
for n, shell, orb in (('sea_core', 'gold', 'glass'), ('lava_core', 'obsidian', 'lava')):
    i = new(n); i.poly(shell, (8, 0), (11, 2), (14, 2), (14, 5), (16, 8), (14, 11), (14, 14), (11, 14), (8, 16), (5, 14), (2, 14), (2, 11), (0, 8), (2, 5), (2, 2), (5, 2)); i.disc(orb, 8, 8, 4.8)
    i.dot(1, (9, 10), (10, 9), (10, 10), (8, 11), (11, 8)).dot(4, (5, 6), (6, 5), (6, 6), (5, 7))

i = new('metal_sheet'); i.poly('iron', (0, 8), (9, 2), (16, 8), (7, 14)); i.dot(4, (5, 6), (6, 5), (7, 5), (8, 4)).dot(1, (8, 11), (9, 10), (10, 10), (11, 9))
i = new('steel_tube'); i.diag('iron', -9, -2.4, 7, 2.4); i.disc('steel', 12.6, 3.4, 2.7); i.disc('black', 12.8, 3.2, 1.5)
i = new('painted_panel'); i.poly('red', (0, 8), (9, 2), (16, 8), (7, 14)); i.dot(4, (5, 6), (6, 5), (7, 5), (8, 4)).dot(1, (8, 11), (9, 10), (10, 10), (11, 9))
i = new('black_leather'); i.poly('black', (1, 2), (5, 3), (11, 3), (15, 2), (14, 6), (13, 8), (15, 13), (11, 13), (8, 15), (5, 13), (1, 13), (3, 8), (2, 6)); i.dot(4, (5, 5), (6, 5), (5, 6)).dot(1, (10, 10), (9, 11), (10, 11))
i = new('spring')
for y in (0, 4, 8): i.poly('steel', (11, y + 2), (14, y + 2), (5, y + 7), (2, y + 7))
for y in (0, 4, 8, 12): i.poly('iron', (2, y + 1.6), (13, y), (14, y + 2.4), (3, y + 4))
i = new('gear'); gear(i, 'iron', 8, 8, 5.9, 8); i.disc('steel', 8, 8, 3.2); i.disc('black', 8, 8, 1.5)
i = new('spark_plug'); i.diag('steel', -9, -1, -5.4, 1); i.diag('gold', -5.6, -1.8, -2.6, 1.8); i.diag('steel', -3, -3.4, 0, 3.4); i.diag('iron', 0, -2.2, 5.6, 2.2); i.diag('steel', 5.4, -1.2, 9, 1.2)
i.dot(1, (9, 5), (10, 6), (11, 3), (12, 4))
i = new('radiator'); i.rect('steel', 1, 2, 15, 14); i.rect('black', 3, 4, 13, 12)
for x in (3, 5, 7, 9, 11): i.rect('iron', x + .4, 4, x + 1.4, 12)
i.rect('red', 9, 0, 13, 2); i.rect('black', 2, 14, 5, 16)
i = new('crankcase'); i.poly('steel', (2, 3), (14, 3), (16, 7), (15, 14), (1, 14), (0, 7)); i.disc('iron', 5.5, 9, 3.4); i.disc('black', 5.5, 9, 1.4); i.disc('iron', 12, 9.5, 2); i.rect('iron', 3, 2, 13, 4)
i = new('shock_absorber'); i.diag('steel', -9, -1.2, 9, 1.2)
for u in (-5, -2.6, -.2, 2.2, 4.6): i.diag('red', u - .8, -3.2, u + .8, 3.2)
i.disc('iron', 2.4, 13.6, 2.2, .9); i.disc('iron', 13.6, 2.4, 2.2, .9)
i = new('brake_disc'); i.disc('iron', 8, 8, 7.5, 3.6); i.disc('gold', 8, 8, 3.7, 1.7)
i.px('black', (7, 2), (11, 3), (13, 7), (12, 11), (8, 13), (4, 12), (2, 8), (3, 4))
i = new('handlebar'); i.poly('iron', (2, 7), (6, 9), (10, 9), (14, 7), (14, 10), (10, 11.6), (6, 11.6), (2, 10)); i.rect('black', 0, 6, 4, 10); i.rect('black', 12, 6, 16, 10); i.disc('steel', 8, 6, 3.8); i.disc('iron', 8, 6, 2.4)
i.px('red', (8, 5), (9, 4)); i.rect('steel', 7, 11, 9, 15)
i = new('headlight'); i.poly('steel', (6, 2), (12, 1), (15, 5), (15, 11), (12, 15), (6, 14)); i.disc('iron', 6.5, 8, 6.4); i.disc('spark', 6.5, 8, 4.8); i.dot(4, (4, 5), (5, 5), (4, 6), (3, 7)).dot(1, (8, 11), (9, 10), (10, 9))
i = new('muffler'); i.diag('steel', -7, -4, 7, 4); i.diag('iron', -5.4, -4, 5.4, 4); i.diag('black', -9.4, -1.8, -7, 1.8); i.disc('black', 13, 3, 1.7); i.diag('red', -1, -4, .4, 4)

# 原版 item/generated 的擺法，照抄
SHOW = {'ground': ([0, 0, 0], [0, 2, 0], .5), 'head': ([0, 180, 0], [0, 13, 7], 1), 'thirdperson_righthand': ([0, 0, 0], [0, 3, 1], .55),
        'firstperson_righthand': ([0, -90, 25], [1.13, 3.2, 1.13], .68), 'fixed': ([0, 180, 0], [0, 0, 0], 1)}

def solid(n, im):
    """每個像素一個實心小方塊。原版自動產生的薄片，正面和側邊之間會有細縫；這樣做每個角都共用同一個點，不會有縫。"""
    on = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
    boxes = []
    for x, y in sorted(on):
        side = {'west': (-1, 0), 'east': (1, 0), 'up': (0, -1), 'down': (0, 1)}
        f = ['north', 'south'] + [k for k, (a, b) in side.items() if (x + a, y + b) not in on]
        boxes.append({'from': [x, 15 - y, 7.5], 'to': [x + 1, 16 - y, 8.5], 'faces': {k: {'uv': [x, y, x + 1, y + 1], 'texture': '#layer0'} for k in f}})
    t = 'yoyo-moto:item/' + n
    return {'gui_light': 'front', 'textures': {'particle': t, 'layer0': t}, 'elements': boxes,
            'display': {k: {'rotation': r, 'translation': m, 'scale': [z] * 3} for k, (r, m, z) in SHOW.items()}}

if __name__ == '__main__':
    for d in ('textures', 'models'): os.makedirs(f'{base}/{d}/item', exist_ok=True)
    for n, i in I.items():
        im = i.draw(); im.save(f'{base}/textures/item/{n}.png')
        with open(f'{base}/models/item/{n}.json', 'w', newline='\n') as f: json.dump(solid(n, im), f, separators=(',', ':')); f.write('\n')
