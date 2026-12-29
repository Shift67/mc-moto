"""產生 16x16 物品圖示。執行：python tools/make_icons.py"""
import os
import numpy as np
from PIL import Image
base = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/yoyo-moto')
P = {'.': (0, 0, 0, 0), 'k': (28, 29, 32), 'd': (58, 60, 66), 'm': (104, 108, 115), 'g': (150, 154, 160), 's': (222, 224, 228), 'r': (200, 20, 28),
     'R': (125, 12, 18), 'o': (192, 145, 54), 'O': (130, 94, 30), 'c': (201, 112, 78), 'C': (140, 70, 48), 'b': (111, 199, 232), 'B': (40, 110, 160),
     'w': (246, 251, 255), 'y': (240, 185, 15), 'f': (255, 120, 30), 'p': (92, 40, 120)}
A = {
'engine_piston': '................|....kkkkkkk.....|...ksssssggk....|...kgggggmmk....|...kkkkkkkkk....|...ksssssggk....|...kgggggmmk....|....kkmmmkk.....|.....kgmk.......|.....kgmk.......|.....kgmk.......|.....kgmk.......|....kkgmkk......|....kgkkmk......|....kkmmkk......|.....kkkk.......',
'cylinder': '................|...kkkkkkkkkk...|...kgsssssgmk...|...kkkkkkkkkk...|..kggggggggmmk..|..kkkkkkkkkkkk..|...kccccccCCk...|..kkkkkkkkkkkk..|..kggggggggmmk..|..kkkkkkkkkkkk..|...kggggggmmk...|..kkkkkkkkkkkk..|..kggggggggmmk..|..kkkkkkkkkkkk..|....kmmmmdk.....|.....kkkkk......',
'crankshaft': '................|................|....kkk..kkk....|....kgk..kgk....|....kgk..kgk....|....kgkkkkgk....|....kgksmkgk....|kkkkkgkkkkgkkkkk|ksgmkgk..kgkksgk|kkkkkgk..kgkkkkk|....kmk..kmk....|....kmk..kmk....|....kkk..kkk....|................|................|................',
'gearbox': '................|..kk.kkkk.kk....|..kgkgggGkgk....|...kggkkggk.....|.kkggkookggkk...|.kgggkookgggk...|.kkggkkkkggkkkk.|...kggggggkoook.|..kgkggggkookook|..kk.kkkkkoOkoOk|........kookkook|........kOoooOk.|.........kOkOk..|..........kkk...|................|................',
'ignition': '................|......kkk.......|......krk.......|......krk.......|.....kkkkk......|.....kwwsk......|.....kwwsk......|.....kwsgk......|....kkkkkkk.....|....kcccCCk.....|....kkkkkkk.....|......kgk.......|...y..kgk..y....|....y.kkkk......|......y.k..y....|...y..........y.',
'engine': '................|...kkkk..kkkk...|..kgssk.kgssk...|..kkkkk.kkkkk...|..kgggk.kgggk...|..kkkkk.kkkkk...|..kgmmkkkgmmk...|.kkkkkkkkkkkkk..|.kddddddddddkkk.|.kdkkkkdkkkddrk.|.kdkgskdkskddkk.|.kdkmgkdkkkddk..|.kdkkkkddddddk..|.kkddddddddkkk..|..kkkkkkkkkk....|................',
'frame': '................|............kkk.|..........kkmgk.|.kkkkkkkkkggmk..|kgggggggggmkk...|kkkkkkkkkgk.....|..kmk...kgk.....|...kmk..kgk.....|...kmk.kgk......|....kmkkgk......|....kmkgk.......|....kkmgk.......|...kgkkkk.......|..kgk...........|..kkk...........|................',
'exhaust': '................|................|..............k.|............kkgk|..........kkgmk.|.......kkkgmkk..|.....kkgsgkk....|....kgssgmk.....|...kgssgmk......|..kksgmmk.......|.kgkkmkk........|.kmmkk..........|..kkk...........|................|................|................',
'wheel': '.....kkkkkk.....|...kkddddddkk...|..kddkrrrrkddk..|.kddrkkggkkrddk.|.kdrk.kggk.krdk.|kdkk..kggk..kkdk|kdrkkkkkkkkkkrdk|kdrggkksskkggrdk|kdrggkksskkggrdk|kdrkkkkkkkkkkrdk|kdkk..kggk..kkdk|.kdrk.kggk.krdk.|.kddrkkggkkrddk.|..kddkrrrrkddk..|...kkddddddkk...|.....kkkkkk.....',
'front_fork': '................|.kkk........kkk.|.kkkkkkkkkkkkkk.|...kmmmmmmmmk...|...kkkkkkkkkk...|...koOk..koOk...|...koOk..koOk...|...koOk..koOk...|...kkkkkkkkkk...|...kgmmmmmmmk...|...kkkkkkkkkk...|....kgk..kgk....|....kgk..kgk....|....kgk..kgk....|....kmk..kmk....|....kkk..kkk....',
'fuel_tank': '................|................|.......kkkk.....|......kgssmk....|...kkkkkkkkkkk..|..krrrrrrrrrrrk.|.krrsswwsrrrrRk.|.krrrrrrrrrrrRk.|krrrrrrrrrrrRRk.|krrrrrrrrrrRRRk.|kRrrrrrrrRRRRk..|.kRRRRRRRRkkkk..|..kkkkkkkk......|................|................|................',
'fairing': '................|.......kkkk.....|.....kkbbbBk....|....kbbbbBBk....|...kbbbbBBkkk...|..kkkkkkkkkrrk..|.krrrrrrrrrrrk..|krrkkkkrrrrrrrk.|krkwwwkrrssrrRk.|krrkkkkrrrssrRk.|.krrrrrrrrrRRk..|..kRrrrrrrRRk...|...kkRRRRRkk....|.....kkkkk......|................|................',
'seat': '................|................|................|............kkk.|..........kkddk.|........kkdddk..|.kkkkkkkddddk...|kddddddddddkk...|kdmmmmmdddkkrk..|kkdddddkkkrrRk..|.kkkkkkrrrRRk...|..kRRRRRRkkk....|...kkkkkk.......|................|................|................',
'moto': '................|................|...........kk...|.kk......kbBk...|krrkk...kkkkkk..|kkkrrkkkrrrkrrk.|...kkkkrrrrrkwk.|....kgkkrrrrrk..|..kkkgkrrrrkkkk.|.kddkmkkrrkkddk.|kdkrdkmmkkkdrkdk|kdrgrkkkkkkrgrdk|kdkrdkgggkkdrkdk|.kddkkkkk..kddk.|..kk........kk..|................',
'fuel_can_empty': '................|................|...kkkk....kk...|..kg..kkkkkgk...|..kk....kkkkk...|..kkkkkkkkkkkk..|.kggggggggggmk..|.kgkggggggkgmk..|.kggkggggkggmk..|.kgggkkkkgggmk..|.kgggkkkkgggmk..|.kggkggggkggmk..|.kgkggggggkgmk..|.kgmmmmmmmmmmk..|.kkkkkkkkkkkkk..|................',
'sea_core': '.....kkkkkk.....|...kkoooookk....|..kobbbbbbook...|.kobbwwbbbbBok..|.kobwbbkkbbBok..|kobbbbkwwkbbBok.|kobbbkwbbkbbBok.|kobbkwbbbbkbBok.|kobbkbbbbbkBBok.|kobbbkbbBkbBBok.|kobbbbkkkkbBBok.|.kobbbbbbbBBok..|.koBBBBBBBBBok..|..koOBBBBBOok...|...kkooooOkk....|.....kkkkkk.....',
'lava_core': '.....kkkkkk.....|...kkppppkkk....|..kpffffffRpk...|.kpffyyffffRpk..|.kpfyffkkffRpk..|kpffffkyyfkfRpk.|kpfffkyffkffRpk.|kpffkyfffffkRpk.|kpffkffffffkRpk.|kpfffkfffRkfRpk.|kpffffkkkkfRRpk.|.kpfffffffRRpk..|.kpRRRRRRRRRpk..|..kpdRRRRRdpk...|...kkppppdkk....|.....kkkkkk.....',
}
A['fuel_can_full'] = A['fuel_can_empty'].replace('g', 'r').replace('m', 'R')
P['G'] = P['g']
for n, a in A.items():
    rows = [r.ljust(16, '.')[:16] for r in a.split('|')]
    assert len(rows) == 16, (n, len(rows))
    Image.fromarray(np.array([[(*P[c][:3], 0 if c == '.' else 255) for c in r] for r in rows], np.uint8)).save(f'{base}/textures/item/{n}.png')
    open(f'{base}/models/item/{n}.json', 'w', newline='\n').write('{ "parent": "minecraft:item/generated", "textures": { "layer0": "yoyo-moto:item/%s" } }\n' % n)
sheet = Image.new('RGBA', (16 * 9 * 6, 16 * 2 * 6), (139, 139, 139, 255))
for i, n in enumerate(A): 
    t = Image.open(f'{base}/textures/item/{n}.png').resize((96, 96), 0); sheet.paste(t, (i % 9 * 96, i // 9 * 96), t)
sheet.save(os.path.join(base, '../../../../../build/icons-preview.png'))
