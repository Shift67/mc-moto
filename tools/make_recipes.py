"""產生 Create 和原版兩套配方。執行：python tools/make_recipes.py

一行一個配方：物品 ×一次做幾個 | 由上到下每一列 | 代號
底線是空格，×N 不寫就是 1 個。超過 3x3 的自動變成動力合成器配方。"""
import json, os, re, shutil
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/data/yoyo-moto/recipes')

COMMON = """
black_leather ×4 | LL / LL / D_ | L=minecraft:leather, D=minecraft:black_dye
spring | NNN / _N_ / NNN | N=minecraft:iron_nugget
engine_piston | III / I_I / _T_ | I=minecraft:iron_ingot, T=yoyo-moto:steel_tube
spark_plug | L / Q / F | L=minecraft:lightning_rod, Q=minecraft:quartz, F=minecraft:flint_and_steel
radiator | BBB / BWB / BBB | B=minecraft:iron_bars, W=minecraft:water_bucket
shock_absorber | S / T / S | S=yoyo-moto:spring, T=yoyo-moto:steel_tube
wheel | KKK / KBK / KKK | K=minecraft:dried_kelp, B=minecraft:iron_block
frame | BTT / TST / _TT | B=minecraft:iron_block, T=yoyo-moto:steel_tube, S=yoyo-moto:shock_absorber
fairing | RGR / RHR / R_R | R=yoyo-moto:painted_panel, G=minecraft:black_stained_glass_pane, H=yoyo-moto:headlight
exhaust | TT_ / TTT / __M | T=yoyo-moto:steel_tube, M=yoyo-moto:muffler
moto | FTS / KEX / WRW | F=yoyo-moto:fairing, T=yoyo-moto:fuel_tank, S=yoyo-moto:seat, K=yoyo-moto:front_fork, E=yoyo-moto:engine, X=yoyo-moto:exhaust, W=yoyo-moto:wheel, R=yoyo-moto:frame
moto_key | R / W / I | R=yoyo-moto:painted_panel, W=minecraft:redstone, I=minecraft:iron_ingot
lava_core | OMO / BNB / OMO | O=minecraft:crying_obsidian, M=minecraft:magma_cream, B=minecraft:blaze_rod, N=minecraft:netherite_ingot
"""
VANILLA = """
metal_sheet ×3 | III | I=minecraft:iron_ingot
steel_tube ×3 | P / P / P | P=yoyo-moto:metal_sheet
painted_panel ×8 | PPP / PDP / PPP | P=yoyo-moto:metal_sheet, D=minecraft:red_dye
gear | _I_ / INI / _I_ | I=minecraft:iron_ingot, N=minecraft:iron_nugget
cylinder | P_P / PKP / P_P | P=yoyo-moto:metal_sheet, K=yoyo-moto:engine_piston
crankshaft | TI_ / _T_ / _IT | T=yoyo-moto:steel_tube, I=minecraft:iron_ingot
gearbox | PGP / GAG / PCP | P=yoyo-moto:metal_sheet, G=yoyo-moto:gear, A=yoyo-moto:steel_tube, C=minecraft:chain
ignition | SWS / UEU / SWS | S=yoyo-moto:spark_plug, W=minecraft:redstone, U=minecraft:copper_ingot, E=minecraft:comparator
crankcase | III / IBI / III | I=minecraft:iron_ingot, B=minecraft:iron_block
engine | CIC / GEK / CRC | C=yoyo-moto:cylinder, I=yoyo-moto:ignition, G=yoyo-moto:gearbox, E=yoyo-moto:crankcase, K=yoyo-moto:crankshaft, R=yoyo-moto:radiator
brake_disc | _P_ / PNP / _P_ | P=yoyo-moto:metal_sheet, N=minecraft:iron_nugget
handlebar | _O_ / LTL | O=minecraft:clock, L=yoyo-moto:black_leather, T=yoyo-moto:steel_tube
front_fork | GHG / S_S / TDT | G=minecraft:gold_ingot, H=yoyo-moto:handlebar, S=yoyo-moto:shock_absorber, T=yoyo-moto:steel_tube, D=yoyo-moto:brake_disc
fuel_tank | RVR / RBR / _R_ | R=yoyo-moto:painted_panel, V=minecraft:iron_trapdoor, B=minecraft:bucket
headlight | _G_ / PLP / _W_ | G=minecraft:glass_pane, P=yoyo-moto:metal_sheet, L=minecraft:redstone_lamp, W=minecraft:redstone
seat | LLL / WWW / PPE | L=yoyo-moto:black_leather, W=minecraft:white_wool, P=yoyo-moto:metal_sheet, E=minecraft:redstone_torch
muffler | PPP / WWW / PPP | P=yoyo-moto:metal_sheet, W=minecraft:white_wool
fuel_can_empty | TPP / P_P / PPP | T=yoyo-moto:steel_tube, P=yoyo-moto:metal_sheet
sea_core | BMB / DHD / BMB | B=minecraft:gold_ingot, M=minecraft:comparator, D=minecraft:diamond_block, H=minecraft:dragon_head
"""
CREATE = """
steel_tube ×3 | P / P / P | P=create:iron_sheet
painted_panel ×8 | PPP / PDP / PPP | P=create:iron_sheet, D=minecraft:red_dye
gear | _I_ / INI / _I_ | I=minecraft:iron_ingot, N=create:shaft
cylinder | P_P / PKP / P_P | P=create:iron_sheet, K=yoyo-moto:engine_piston
crankshaft | TI_ / _T_ / _IT | T=create:shaft, I=minecraft:iron_ingot
gearbox | PGP / GAG / PCP | P=create:iron_sheet, G=yoyo-moto:gear, A=create:shaft, C=minecraft:chain
ignition | SWS / UEU / SWS | S=yoyo-moto:spark_plug, W=minecraft:redstone, U=create:copper_sheet, E=create:electron_tube
crankcase | III / IBI / III | I=minecraft:iron_ingot, B=create:brass_casing
engine | _PIP_ / CCECC / PRKGP / _PMP_ / _OOO_ | P=create:iron_sheet, I=yoyo-moto:ignition, C=yoyo-moto:cylinder, E=yoyo-moto:crankcase, R=yoyo-moto:radiator, K=yoyo-moto:crankshaft, G=yoyo-moto:gearbox, M=create:precision_mechanism, O=create:copper_sheet
brake_disc | _P_ / PNP / _P_ | P=create:iron_sheet, N=minecraft:iron_nugget
handlebar | _O_ / LTL | O=create:speedometer, L=yoyo-moto:black_leather, T=yoyo-moto:steel_tube
front_fork | GHG / S_S / TDT | G=create:golden_sheet, H=yoyo-moto:handlebar, S=yoyo-moto:shock_absorber, T=yoyo-moto:steel_tube, D=yoyo-moto:brake_disc
fuel_tank | RVR / RBR / _R_ | R=yoyo-moto:painted_panel, V=create:fluid_valve, B=create:fluid_tank
headlight | _G_ / PLP / _W_ | G=minecraft:glass_pane, P=create:iron_sheet, L=minecraft:redstone_lamp, W=minecraft:redstone
seat | LLL / WWW / PPE | L=yoyo-moto:black_leather, W=minecraft:white_wool, P=create:iron_sheet, E=minecraft:redstone_torch
muffler | PPP / WWW / PPP | P=create:iron_sheet, W=minecraft:white_wool
fuel_can_empty | TPP / P_P / PPP | T=yoyo-moto:steel_tube, P=create:iron_sheet
sea_core | BMB / DHD / BMB | B=create:brass_ingot, M=create:precision_mechanism, D=minecraft:diamond_block, H=minecraft:dragon_head
"""

def parse(text):
    for line in text.strip().splitlines():
        head, rows, keys = (x.strip() for x in line.split('|'))
        name, count = re.fullmatch(r'(\w+)(?: ×(\d+))?', head).groups()
        rows = rows.split(' / '); key = dict(x.strip().split('=') for x in keys.split(','))
        assert len({len(r) for r in rows}) == 1, line
        assert set(''.join(rows)) - {'_'} == set(key), line
        yield name, int(count or 1), [r.replace('_', ' ') for r in rows], key

def write(folder, mode, text):
    for name, count, rows, key in parse(text):
        r = {'fabric:load_conditions': [{'condition': 'yoyo-moto:recipe_mode', 'mode': mode}]} if mode else {}
        if len(rows) > 3: r.update(type='create:mechanical_crafting', acceptMirrored=False)
        else: r.update(type='minecraft:crafting_shaped', category='misc')
        r['pattern'] = rows
        r['key'] = {k: {'item': v} for k, v in key.items()}
        r['result'] = {'item': 'yoyo-moto:' + name, **({'count': count} if count > 1 else {})}
        dump(folder, name, r)

def dump(folder, name, r):
    os.makedirs(os.path.join(root, folder), exist_ok=True)
    with open(os.path.join(root, folder, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(r, f, ensure_ascii=False, indent=2); f.write('\n')

if __name__ == '__main__':
    shutil.rmtree(root, ignore_errors=True)  # 全部重產，換了資料夾的舊檔才不會留著
    write('.', None, COMMON); write('vanilla', 'vanilla', VANILLA); write('create', 'create', CREATE)
    fuel = [{'item': 'minecraft:charcoal'}, {'item': 'minecraft:coal'}]
    dump('.', 'fuel_can_full', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'yoyo-moto:fuel_can_empty'}] + [fuel] * 8, 'result': {'item': 'yoyo-moto:fuel_can_full'}})
