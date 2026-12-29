"""把所有物品圖示排成一張圖。執行：python tools/make_parts_sheet.py"""
import json, os
from PIL import Image, ImageDraw, ImageFont
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
A = os.path.join(R, 'src/main/resources/assets/yoyo-moto')
L = json.load(open(A + '/lang/zh_tw.json', encoding='utf-8'))
ROWS = [('整車和道具', 'moto moto_key fuel_can_empty fuel_can_full'), ('升級核心', 'sea_core lava_core'),
        ('基本材料', 'metal_sheet steel_tube painted_panel black_leather'), ('引擎零件', 'engine_piston cylinder crankshaft gearbox ignition gear spark_plug radiator crankcase'), ('車身零件', 'spring shock_absorber brake_disc handlebar headlight muffler'), ('大零件', 'engine frame exhaust wheel front_fork fuel_tank fairing seat')]
F = lambda n, b=True: ImageFont.truetype('C:/Windows/Fonts/msjhbd.ttc' if b else 'C:/Windows/Fonts/msjh.ttc', n)
C, H, COLS, PAD = 170, 190, 5, 40
W = PAD * 2 + C * COLS
lines = sum(-(-len(x.split()) // COLS) for _, x in ROWS)
im = Image.new('RGB', (W, PAD + len(ROWS) * 56 + lines * H + 20), '#ffffff'); d = ImageDraw.Draw(im); y = PAD
for title, names in ROWS:
    d.rectangle((PAD, y + 4, PAD + 6, y + 32), fill='#c81e1e'); d.text((PAD + 18, y), title, font=F(26), fill='#111111'); y += 56
    names = names.split()
    for i, n in enumerate(names):
        x, yy = PAD + i % COLS * C, y + i // COLS * H
        d.rectangle((x, yy, x + C - 14, yy + H - 14), fill='#8b8b8b')
        ic = Image.open(f'{A}/textures/item/{n}.png').convert('RGBA'); k = 96 // ic.width
        ic = ic.resize((ic.width * k, ic.height * k), Image.NEAREST); im.paste(ic, (x + (C - 14 - ic.width) // 2, yy + 20), ic)
        d.text((x + (C - 14) / 2, yy + 144), L['item.yoyo-moto.' + n], font=F(20), fill='#ffffff', anchor='mm')
    y += -(-len(names) // COLS) * H
im.save(R + '/docs/img/parts.png')
