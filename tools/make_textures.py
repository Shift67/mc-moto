"""產生低解析度像素貼圖。執行：python tools/make_textures.py（需要 numpy、pillow）"""
import json, os
import numpy as np
from PIL import Image
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
model = json.load(open(os.path.join(root, 'yoyo-moto-model.json'), encoding='utf-8'))
out = os.path.join(root, 'src/main/resources/assets/yoyo-moto/textures')
rng = np.random.default_rng(67)
# 順序要和 MotoMesh.TILES 一樣，每種材質一格 16x16
MATS = {**model['materials'], 'sea': '#55c8ff', 'seam': '#1f4f86', 'lav': '#ff8a1e', 'obs': '#2b1a3c'}  # 後四種是升級部件
TILES = ['paint', 'paint2'] + list(MATS)
FLAT = {'lamp', 'tail', 'screen', 'white', 'glass', 'sea', 'lav'}
atlas = np.zeros((64, 128, 4), np.uint8)
for i, m in enumerate(TILES):
    c = np.array([235] * 3 if m.startswith('paint') else [int(MATS[m][k:k + 2], 16) for k in (1, 3, 5)], float)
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

print(TILES)
