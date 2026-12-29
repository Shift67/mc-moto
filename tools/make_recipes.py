"""產生 Create 和原版兩套配方。執行：python tools/make_recipes.py"""
import json, os, shutil
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/data/yoyo-moto/recipes')
C, M, Y = 'create:', 'minecraft:', 'yoyo-moto:'
# Create 材料換成原版材料的對照
SWAP = {C + 'iron_sheet': M + 'iron_ingot', C + 'copper_sheet': M + 'copper_ingot', C + 'golden_sheet': M + 'gold_ingot',
        C + 'shaft': M + 'iron_nugget', C + 'andesite_alloy': M + 'andesite', C + 'fluid_pipe': M + 'copper_ingot',
        C + 'fluid_tank': M + 'bucket', C + 'belt_connector': M + 'dried_kelp', C + 'cogwheel': M + 'repeater',
        C + 'large_cogwheel': M + 'piston', C + 'andesite_casing': M + 'iron_block', C + 'electron_tube': M + 'redstone_torch',
        C + 'precision_mechanism': M + 'comparator', C + 'brass_ingot': M + 'gold_ingot'}
IRON = C + 'iron_sheet'
BOTH = {  # 兩種模式擺法一樣，只換材料
    'cylinder': ([' S ', 'SPS', ' U '], {'S': IRON, 'P': Y + 'engine_piston', 'U': C + 'copper_sheet'}),
    'crankshaft': (['SAS', ' A ', ' S '], {'S': C + 'shaft', 'A': C + 'andesite_alloy'}),
    'gearbox': (['GLG', ' K '], {'G': C + 'cogwheel', 'L': C + 'large_cogwheel', 'K': C + 'andesite_casing'}),
    'ignition': (['T', 'U', 'R'], {'T': C + 'electron_tube', 'U': C + 'copper_sheet', 'R': M + 'redstone'}),
    'frame': (['IAI', 'ASA', 'IAI'], {'I': M + 'iron_ingot', 'A': C + 'andesite_alloy', 'S': C + 'shaft'}),
    'exhaust': (['SSS', 'PSS'], {'S': IRON, 'P': C + 'fluid_pipe'}),
    'wheel': (['BIB', 'ISI', 'BIB'], {'B': C + 'belt_connector', 'I': IRON, 'S': C + 'shaft'}),
    'front_fork': (['I I', 'G G'], {'I': M + 'iron_ingot', 'G': C + 'golden_sheet'}),
    'fuel_tank': (['UPU', 'UTU'], {'U': C + 'copper_sheet', 'P': C + 'fluid_pipe', 'T': C + 'fluid_tank'}),
    'fairing': (['IDI', 'ILI', 'GIG'], {'I': IRON, 'D': M + 'red_dye', 'L': M + 'redstone_lamp', 'G': M + 'glass_pane'}),
    'sea_core': (['BMB', 'DHD', 'BMB'], {'B': C + 'brass_ingot', 'M': C + 'precision_mechanism', 'D': M + 'diamond_block', 'H': M + 'dragon_head'}),
    'fuel_can_empty': ([' S ', 'S S', ' S '], {'S': IRON}),  # 菱形，避開鐵地板門和鐵靴
}
CREATE = {
    'engine_piston': (['S', 'I'], {'S': IRON, 'I': M + 'iron_ingot'}),
    'engine': (['_SIS_', 'CCBCC', 'STKMS', '_SPS_', '_OOO_'], {'S': IRON, 'I': Y + 'ignition', 'C': Y + 'cylinder', 'B': C + 'brass_casing',
        'T': Y + 'gearbox', 'K': Y + 'crankshaft', 'M': C + 'precision_mechanism', 'P': C + 'fluid_pipe', 'O': C + 'copper_sheet'}),
}
# 原版模式調難過：要去過地獄（烈焰粉），整台車 11 顆鑽石，但不用打終界龍
VANILLA = {
    'engine_piston': (['III', ' P '], {'I': M + 'iron_ingot', 'P': M + 'piston'}),
    'cylinder': (['IUI', 'IPI', 'IUI'], {'I': M + 'iron_ingot', 'U': M + 'copper_block', 'P': Y + 'engine_piston'}),
    'crankshaft': (['SAS', ' A ', ' S '], {'S': M + 'iron_ingot', 'A': M + 'iron_block'}),
    'gearbox': (['GLG', 'DKD', 'GLG'], {'G': M + 'repeater', 'L': M + 'piston', 'D': M + 'diamond', 'K': M + 'iron_block'}),
    'ignition': ([' Q ', 'BUB', 'RRR'], {'Q': M + 'lightning_rod', 'B': M + 'blaze_powder', 'U': M + 'gold_block', 'R': M + 'redstone'}),
    'engine': (['CIC', 'TBK', 'CMC'], {'C': Y + 'cylinder', 'I': Y + 'ignition', 'T': Y + 'gearbox', 'B': M + 'diamond_block', 'K': Y + 'crankshaft', 'M': M + 'comparator'}),
    'frame': (['BIB', 'IBI', 'BIB'], {'B': M + 'iron_block', 'I': M + 'iron_ingot'}),
    'exhaust': (['III', 'UHI'], {'I': M + 'iron_ingot', 'U': M + 'copper_block', 'H': M + 'hopper'}),
    'wheel': (['SIS', 'IBI', 'SIS'], {'S': M + 'slime_ball', 'I': M + 'iron_ingot', 'B': M + 'iron_block'}),
    'front_fork': (['IPI', 'G G'], {'I': M + 'iron_ingot', 'P': M + 'piston', 'G': M + 'gold_ingot'}),
    'fuel_tank': (['UBU', 'UTU', 'UUU'], {'U': M + 'copper_ingot', 'B': M + 'copper_block', 'T': M + 'cauldron'}),
}
COMMON = {
    'lava_core': (['OMO', 'BNB', 'OMO'], {'O': M + 'crying_obsidian', 'M': M + 'magma_cream', 'B': M + 'blaze_rod', 'N': M + 'netherite_ingot'}),
    'seat': (['LLL', 'WWW'], {'L': M + 'leather', 'W': M + 'black_wool'}),
    'moto': (['FTS', 'KEX', 'WRW'], {'F': Y + 'fairing', 'T': Y + 'fuel_tank', 'S': Y + 'seat', 'K': Y + 'front_fork', 'E': Y + 'engine', 'X': Y + 'exhaust', 'W': Y + 'wheel', 'R': Y + 'frame'}),
}

def write(folder, name, pattern, key, mode):
    r = {'type': 'minecraft:crafting_shaped', 'category': 'misc'}
    if len(pattern) > 3: r = {'type': 'create:mechanical_crafting', 'acceptMirrored': False}
    if mode: r = {'fabric:load_conditions': [{'condition': 'yoyo-moto:recipe_mode', 'mode': mode}], **r}
    r['pattern'] = [p.replace('_', ' ') for p in pattern]
    r['key'] = {k: {'item': v} for k, v in key.items()}
    r['result'] = {'item': Y + name}
    dump(folder, name, r)

def dump(folder, name, r):
    os.makedirs(os.path.join(root, folder), exist_ok=True)
    with open(os.path.join(root, folder, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(r, f, ensure_ascii=False, indent=2); f.write('\n')

for d in ('create', 'vanilla'): shutil.rmtree(os.path.join(root, d), ignore_errors=True)
for n, (p, k) in BOTH.items():
    write('create', n, p, k, 'create')
    if n not in VANILLA: write('vanilla', n, p, {a: SWAP.get(b, b) for a, b in k.items()}, 'vanilla')
for n, (p, k) in CREATE.items(): write('create', n, p, k, 'create')
for n, (p, k) in VANILLA.items(): write('vanilla', n, p, k, 'vanilla')
for n, (p, k) in COMMON.items(): write('.', n, p, k, None)
dump('.', 'moto_key', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': M + i} for i in ('iron_ingot', 'stick', 'redstone')], 'result': {'item': Y + 'moto_key'}})
fuel = [{'item': M + 'charcoal'}, {'item': M + 'coal'}]
dump('.', 'fuel_can_full', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': Y + 'fuel_can_empty'}] + [fuel] * 8, 'result': {'item': Y + 'fuel_can_full'}})
