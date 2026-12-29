"""用遊戲裡拍的綠幕照做模組圖示和封面。執行：python tools/make_cover.py"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
RED, INK, PAPER = '#c81e1e', '#141414', '#f2f2f2'

def cut(name):
    a = np.array(Image.open(f'{R}/docs/img/src/cover-cut-{name}.png').convert('RGB')).astype(int)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    keep = ~((g > r * 1.25) & (g > b * 1.6) & (g > 25))
    im = Image.fromarray(np.dstack([a, keep * 255]).astype(np.uint8), 'RGBA')
    return im.crop(im.getbbox())

FONT = {'M': '10001 11011 10101 10101 10001 10001 10001', 'c': '00000 00000 01110 10001 10000 10001 01110', 'o': '00000 00000 01110 10001 10001 10001 01110',
        't': '010 010 111 010 010 010 001', 'r': '0000 0000 1011 1100 1000 1000 1000'}
def title(d, text, x, y, k, fill):
    for ch in text:
        rows = FONT[ch].split()
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == '1': d.rectangle((x + i * k, y + j * k, x + i * k + k - 1, y + j * k + k - 1), fill=fill)
        x += (len(rows[0]) + 1) * k
    return x

def fit(im, w): return im.resize((w, round(im.height * w / im.width)), Image.NEAREST if w % im.width == 0 else Image.LANCZOS)

# 圖示：256x256，縮到很小也看得出是紅色機車
ic = Image.new('RGB', (256, 256), PAPER); d = ImageDraw.Draw(ic)
d.rectangle((0, 218, 256, 256), fill=RED); b = fit(cut('front'), 232); ic.paste(b, (12, 214 - b.height), b)
d.rectangle((0, 0, 255, 255), outline=INK, width=8)
ic.save(f'{R}/src/main/resources/assets/yoyo-moto/icon.png'); ic.save(f'{R}/docs/img/icon.png')

# 封面：1280x640
c = Image.new('RGB', (1280, 640), PAPER); d = ImageDraw.Draw(c)
d.polygon([(0, 0), (600, 0), (440, 640), (0, 640)], fill=INK); d.polygon([(600, 0), (640, 0), (480, 640), (440, 640)], fill=RED)
b = fit(cut('front'), 760); c.paste(b, (490, 590 - b.height), b)
F = lambda n: ImageFont.truetype('C:/Windows/Fonts/msjhbd.ttc', n)
title(d, 'McMotor', 56, 150, 11, '#ffffff')
d.text((56, 262), '隨叫隨到的紅色跑車', font=F(36), fill='#ffffff')
for i, t in enumerate(('自動爬上 10 格高牆', '騎過大海和岩漿', '氮氣加速')): d.rectangle((56, 352 + i * 48, 66, 362 + i * 48), fill=RED); d.text((82, 340 + i * 48), t, font=F(24), fill='#d0d0d0')
d.text((56, 566), 'Fabric 1.20.1    by 大鼻子哥布林', font=F(20), fill='#9a9a9a')
c.save(f'{R}/docs/img/cover.png')
