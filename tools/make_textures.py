"""產生低解析度像素貼圖。執行：python tools/make_textures.py（需要 numpy、pillow）"""
import json, os
import numpy as np
from PIL import Image
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
model = json.load(open(os.path.join(root, 'yoyo-moto-model.json'), encoding='utf-8'))
out = os.path.join(root, 'src/main/resources/assets/yoyo-moto/textures')
rng = np.random.default_rng(67)
# 順序要和 MotoMesh.TILES 一樣，每種材質一格 16x16
TILES = ['paint', 'paint2'] + list(model['materials'])
FLAT = {'lamp', 'tail', 'screen', 'white', 'glass'}
atlas = np.zeros((64, 128, 4), np.uint8)
for i, m in enumerate(TILES):
    c = np.array([235] * 3 if m.startswith('paint') else [int(model['materials'][m][k:k + 2], 16) for k in (1, 3, 5)], float)
    amp = 0.03 if m in FLAT or m.startswith('paint') else 0.09
    n = rng.choice([-1, -0.4, 0, 0, 0.4, 1], (16, 16, 1)) * amp
    t = np.clip(c * (1 + n) + n * 30, 0, 255)
    if m == 'tread': t[::3] *= 0.7
    if m == 'radiator': t[::2] *= 1.6
    x, y = i % 8 * 16, i // 8 * 16
    atlas[y:y + 16, x:x + 16, :3] = np.clip(t, 0, 255)
    atlas[y:y + 16, x:x + 16, 3] = 255
atlas[48:, 112:] = 255  # 最後一格純白，光軌用
Image.fromarray(atlas).save(os.path.join(out, 'entity/moto.png'))

rows = ['................', '..........kkkk..', '.........krrrrk.', '........krrkkrrk', '........krk..krk', '........krrkkrrk',
        '........krrrrrk.', '.......kskkkkk..', '......ksgk......', '.....ksgk.......', '....ksgk........', '...ksgk.........',
        '..ksgsk.........', '..kggksk........', '..kkk.kk........', '................']
pal = {'.': (0, 0, 0, 0), 'k': (28, 29, 32, 255), 'r': (200, 20, 28, 255), 's': (222, 224, 228, 255), 'g': (150, 154, 160, 255)}
Image.fromarray(np.array([[pal[c] for c in r] for r in rows], np.uint8)).save(os.path.join(out, 'item/moto_key.png'))
print(TILES)
