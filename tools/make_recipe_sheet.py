"""把遊戲裡拍的配方頁拼成一張合成表。
先跑 tools/run_test.sh guide，再執行：python tools/make_recipe_sheet.py 截圖資料夾 [create]"""
import glob, os, sys
from PIL import Image, ImageDraw, ImageFont
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
create = len(sys.argv) > 2
shots = sorted(f for f in glob.glob(glob.escape(sys.argv[1]) + '/*recipes-*.png') if ('recipes-create-' in f) == create)
total = 32 if create else 33
assert len(shots) == -(-total // 9), shots
cells = []
for f in shots:
    im = Image.open(f).convert('RGB'); assert im.size == (1280, 720), im.size
    cells += [im.crop((c * 426, r * 240, c * 426 + 426, r * 240 + 240)) for r in range(3) for c in range(3)]
cells = cells[:total]
H = 236 if create else 214
rows = -(-total // 3); out = Image.new('RGB', (1280, 76 + rows * H), '#f2f2f2'); d = ImageDraw.Draw(out)
d.rectangle((20, 24, 27, 56), fill='#c81e1e')
d.text((40, 20), 'McMotor 合成表（用 Create 的版本，引擎要用 5x5 動力合成器）' if create else 'McMotor 合成表（不用 Create 的版本）', font=ImageFont.truetype('C:/Windows/Fonts/msjhbd.ttc', 28), fill='#111111')
for i, c in enumerate(cells): out.paste(c.crop((0, 0, 426, H)), (i % 3 * 426, 76 + i // 3 * H))
out.save(R + '/docs/img/' + ('recipes-create.png' if create else 'recipes.png'))
