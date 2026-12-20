#!/usr/bin/env python3
"""Gear data for Shinobi Path: item/block models, blockstates, loot tables, recipes (vanilla and Ninja Workbench),
chakra metal ore generation, block tags and Epic Fight weapon types. Lang lives in tools/data/lang_base.json.
Usage: python3 tools/data/gen_gear.py"""
import json, os

R = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources')
NS = 'shinobipath'

def w(path, obj):
    p = os.path.join(R, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f: json.dump(obj, f, indent=2); f.write('\n')

FLAT = ['kunai', 'shuriken', 'explosive_tag', 'smoke_bomb', 'leaf_headband', 'chunin_vest', 'jonin_vest', 'shinobi_pants',
        'shinobi_sandals', 'chakra_paper', 'soldier_pill', 'food_pill', 'blood_pill', 'ichiraku_ramen', 'jutsu_scroll',
        'raw_chakra_metal', 'chakra_metal_ingot', 'chakra_metal_nugget', 'ninja_ink', 'leaf_map',
        'fuma_shuriken', 'senbon', 'flash_bomb', 'ninja_wire', 'training_weights', 'ninken_pup', 'heaven_scroll', 'earth_scroll',
        'anbu_mask', 'slashed_headband', 'toad_contract', 'snake_contract', 'ninken_contract',
        'mangekyo_feather', 'akatsuki_ring', 'akatsuki_cloak', 'clay_pouch', 'war_scroll']
HANDHELD = ['katana', 'chakra_blade', 'bo_staff', 'kubikiribocho', 'giant_fan', 'kusanagi', 'zealot_scythe', 'samehada',
            'hiramekarei', 'kiba', 'shibuki', 'nuibari', 'kabutowari', 'gunbai', 'bone_blade']
FLAT += ['rinnegan_fragment', 'kage_hat', 'mangekyo_eyes', 'kamui_scroll', 'soul_coffin']
FLAT += ['monkey_contract', 'salamander_contract', 'clam_contract', 'slug_contract', 'hawk_contract']
FLAT += ['bingo_book', 'kage_robe', 'anbu_vest', 'sand_gourd', 'messenger_hawk', 'chakra_wood', 'blood_tag', 'bijuu_fragment']
FLAT += ['sand_headband', 'mist_headband', 'cloud_headband', 'stone_headband']
FLAT += ['god_tree_seed', 'sealing_tag', 'allied_headband', 'otsutsuki_tablet', 'horn_crest', 'chakra_cartridge']
HANDHELD += ['chakra_gauntlet']
HANDHELD += ['chakra_receiver', 'ancient_fan']
CUBES = ['chakra_metal_ore', 'deepslate_chakra_metal_ore', 'chakra_metal_block']

def models():
    for n in FLAT: w(f'assets/{NS}/models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{n}'}})
    for n in HANDHELD: w(f'assets/{NS}/models/item/{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{NS}:item/{n}'}})
    for n in CUBES:
        w(f'assets/{NS}/models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{n}'}})
        w(f'assets/{NS}/blockstates/{n}.json', {'variants': {'': {'model': f'{NS}:block/{n}'}}})
        w(f'assets/{NS}/models/item/{n}.json', {'parent': f'{NS}:block/{n}'})
    wb = 'ninja_workbench'
    w(f'assets/{NS}/models/block/{wb}.json', {'parent': 'minecraft:block/cube', 'textures': {
        'particle': f'{NS}:block/{wb}_front', 'north': f'{NS}:block/{wb}_front', 'south': f'{NS}:block/{wb}_front',
        'east': f'{NS}:block/{wb}_side', 'west': f'{NS}:block/{wb}_side', 'up': f'{NS}:block/{wb}_top', 'down': 'minecraft:block/dark_oak_planks'}})
    w(f'assets/{NS}/blockstates/{wb}.json', {'variants': {'': {'model': f'{NS}:block/{wb}'}}})
    w(f'assets/{NS}/models/item/{wb}.json', {'parent': f'{NS}:block/{wb}'})

def loot():
    def self_drop(n):
        return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{n}'}],
                                                      'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}
    for n in ('chakra_metal_block', 'ninja_workbench'): w(f'data/{NS}/loot_table/blocks/{n}.json', self_drop(n))
    for n in ('chakra_metal_ore', 'deepslate_chakra_metal_ore'):
        w(f'data/{NS}/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
            'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'name': f'{NS}:{n}', 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {
                    'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
                {'type': 'minecraft:item', 'name': f'{NS}:raw_chakra_metal', 'functions': [
                    {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                    {'function': 'minecraft:explosion_decay'}]}]}]}]})

def item(i): return {'item': i if ':' in i else f'{NS}:{i}'}
def tag(t): return {'tag': t}

def shaped(name, pattern, key, result, count=1, kind='minecraft:crafting_shaped', cat='equipment'):
    w(f'data/{NS}/recipe/{name}.json', {'type': kind, 'category': cat, 'pattern': pattern,
        'key': {k: (v if isinstance(v, dict) else item(v)) for k, v in key.items()}, 'result': {'id': f'{NS}:{result}', 'count': count}})

def ninja(name, pattern, key, result, count=1, cat='equipment'):
    shaped(name, pattern, key, result, count, f'{NS}:ninja_shaped', cat)

def shapeless(name, ings, result, count=1, cat='misc'):
    w(f'data/{NS}/recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': cat,
        'ingredients': [i if isinstance(i, dict) else item(i) for i in ings], 'result': {'id': f'{NS}:{result}', 'count': count}})

def recipes():
    I, N = 'chakra_metal_ingot', 'chakra_metal_nugget'
    for kind, t, xp in (('smelting', 200, 0.8), ('blasting', 100, 0.8)):
        for src in ('raw_chakra_metal', 'chakra_metal_ore', 'deepslate_chakra_metal_ore'):
            w(f'data/{NS}/recipe/{I}_from_{kind}_{src}.json', {'type': f'minecraft:{kind}', 'category': 'misc', 'ingredient': item(src),
                                                                'result': {'id': f'{NS}:{I}'}, 'experience': xp, 'cookingtime': t})
    shaped('chakra_metal_block', ['III', 'III', 'III'], {'I': I}, 'chakra_metal_block', cat='building')
    shapeless('chakra_metal_ingot_from_block', ['chakra_metal_block'], I, 9)
    shaped('chakra_metal_ingot_from_nuggets', ['NNN', 'NNN', 'NNN'], {'N': N}, I, cat='misc')
    shapeless('chakra_metal_nugget', [I], N, 9)
    shaped('ninja_workbench', ['I', 'C'], {'I': I, 'C': 'minecraft:crafting_table'}, 'ninja_workbench', cat='misc')
    shapeless('ninja_ink', ['minecraft:ink_sac', 'minecraft:charcoal'], 'ninja_ink', 2)
    shapeless('ichiraku_ramen', ['minecraft:bowl', 'minecraft:wheat', 'minecraft:wheat', 'minecraft:cooked_porkchop', 'minecraft:egg', 'minecraft:dried_kelp'],
              'ichiraku_ramen', cat='misc')
    # Ninja Workbench only
    ninja('slashed_headband', ['F', 'H'], {'F': 'minecraft:flint', 'H': 'leaf_headband'}, 'slashed_headband')
    ninja('ninken_contract', ['B', 'P', 'I'], {'B': 'minecraft:bone', 'P': 'minecraft:paper', 'I': 'ninja_ink'}, 'ninken_contract')
    ninja('chakra_cartridge', [' M ', 'MRM', ' M '], {'M': 'chakra_metal_nugget', 'R': 'minecraft:redstone'}, 'chakra_cartridge', 2)
    ninja('chakra_gauntlet', ['MMM', 'MRM', 'LML'], {'M': 'chakra_metal_ingot', 'R': 'minecraft:redstone_block', 'L': 'minecraft:leather'}, 'chakra_gauntlet')
    ninja('sealing_tag', [' P ', 'PIP', ' P '], {'P': 'minecraft:paper', 'I': 'ninja_ink'}, 'sealing_tag', 4)
    ninja('soul_coffin', ['PBP', 'BIB', 'PBP'], {'P': 'minecraft:dark_oak_planks', 'B': 'minecraft:bone', 'I': 'ninja_ink'}, 'soul_coffin')
    ninja('kunai', ['I', 'L'], {'I': I, 'L': 'minecraft:leather'}, 'kunai', 4)
    ninja('shuriken', [' N ', 'NIN', ' N '], {'N': 'minecraft:iron_nugget', 'I': I}, 'shuriken', 8)
    ninja('explosive_tag', ['PGP', 'PIP'], {'P': 'minecraft:paper', 'G': 'minecraft:gunpowder', 'I': 'ninja_ink'}, 'explosive_tag', 3)
    ninja('fuma_shuriken', ['N N', ' I ', 'N N'], {'N': 'minecraft:iron_ingot', 'I': I}, 'fuma_shuriken')
    ninja('senbon', ['N', 'N'], {'N': 'minecraft:iron_nugget'}, 'senbon', 12)
    ninja('flash_bomb', ['G', 'C', 'P'], {'G': 'minecraft:glowstone_dust', 'C': 'minecraft:gunpowder', 'P': 'minecraft:paper'}, 'flash_bomb', 2)
    ninja('ninja_wire', ['NSN', 'S S', 'NSN'], {'N': 'minecraft:iron_nugget', 'S': 'minecraft:string'}, 'ninja_wire', 4)
    ninja('chakra_blade', [' I', 'NS'], {'I': I, 'N': N, 'S': 'minecraft:stick'}, 'chakra_blade')
    ninja('bo_staff', ['  S', ' L ', 'S  '], {'S': 'minecraft:stick', 'L': 'minecraft:leather'}, 'bo_staff')
    ninja('training_weights', ['III', 'L L', 'III'], {'I': 'minecraft:iron_ingot', 'L': 'minecraft:leather'}, 'training_weights')
    ninja('smoke_bomb', ['S', 'C', 'G'], {'S': 'minecraft:string', 'C': 'minecraft:charcoal', 'G': 'minecraft:gunpowder'}, 'smoke_bomb', 2)
    ninja('katana', ['  I', ' I ', 'L  '], {'I': I, 'L': 'minecraft:leather'}, 'katana')
    ninja('leaf_headband', ['WIW'], {'W': 'minecraft:blue_wool', 'I': I}, 'leaf_headband')
    ninja('chunin_vest', ['L L', 'GIG', 'GGG'], {'L': 'minecraft:leather', 'G': 'minecraft:green_wool', 'I': I}, 'chunin_vest')
    ninja('jonin_vest', ['IVI', ' R '], {'I': I, 'V': 'chunin_vest', 'R': 'minecraft:red_wool'}, 'jonin_vest')
    ninja('shinobi_pants', ['WWW', 'W W', 'S S'], {'W': 'minecraft:blue_wool', 'S': 'minecraft:white_wool'}, 'shinobi_pants')
    ninja('shinobi_sandals', ['W W', 'L L'], {'W': 'minecraft:blue_wool', 'L': 'minecraft:leather'}, 'shinobi_sandals')
    ninja('chakra_paper', ['PPP', 'PNP', 'PPP'], {'P': 'minecraft:paper', 'N': N}, 'chakra_paper', 8, cat='misc')
    ninja('soldier_pill', ['SNS'], {'S': 'minecraft:wheat_seeds', 'N': N}, 'soldier_pill', 2, cat='misc')
    ninja('food_pill', ['SBS'], {'S': 'minecraft:wheat_seeds', 'B': 'minecraft:bread'}, 'food_pill', 2, cat='misc')
    ninja('blood_pill', ['SMS'], {'S': 'minecraft:wheat_seeds', 'M': 'minecraft:glistering_melon_slice'}, 'blood_pill', 2, cat='misc')
    # 1.1.7 crafting resources (GDD): chakra-infused wood, blood tags from bosses, bijuu chakra fragments
    ninja('chakra_wood', ['LNL'], {'L': tag('minecraft:logs'), 'N': N}, 'chakra_wood', 3, cat='misc')
    ninja('giant_fan_crafted', ['WWW', 'WSW', ' S '], {'W': 'chakra_wood', 'S': 'minecraft:stick'}, 'giant_fan')
    ninja('bo_staff_chakra', ['  W', ' L ', 'W  '], {'W': 'chakra_wood', 'L': 'minecraft:leather'}, 'bo_staff', 1)
    ninja('chakra_receiver', ['BFB', ' I ', ' I '], {'B': 'blood_tag', 'F': 'bijuu_fragment', 'I': I}, 'chakra_receiver', 1)
    ninja('blood_explosive_tag', ['PBP', 'GIG'], {'P': 'minecraft:paper', 'B': 'blood_tag', 'G': 'minecraft:gunpowder', 'I': 'ninja_ink'}, 'explosive_tag', 12)
    ninja('blood_soldier_pill', ['SFS'], {'S': 'minecraft:wheat_seeds', 'F': 'bijuu_fragment'}, 'soldier_pill', 12, cat='misc')

def worldgen():
    w(f'data/{NS}/worldgen/configured_feature/chakra_metal_ore.json', {'type': 'minecraft:ore', 'config': {'size': 6, 'discard_chance_on_air_exposure': 0.2, 'targets': [
        {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:stone_ore_replaceables'}, 'state': {'Name': f'{NS}:chakra_metal_ore'}},
        {'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:deepslate_ore_replaceables'}, 'state': {'Name': f'{NS}:deepslate_chakra_metal_ore'}}]}})
    def placed(name, count, lo, hi, shape):
        h = {'type': f'minecraft:{shape}', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}
        w(f'data/{NS}/worldgen/placed_feature/{name}.json', {'feature': f'{NS}:chakra_metal_ore', 'placement': [
            {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': h}, {'type': 'minecraft:biome'}]})
    placed('chakra_metal_deep', 7, -64, 0, 'uniform')
    placed('chakra_metal_mountain', 12, 40, 200, 'trapezoid')
    w(f'data/{NS}/neoforge/biome_modifier/chakra_metal_deep.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld',
                                                                    'features': f'{NS}:chakra_metal_deep', 'step': 'underground_ores'})
    w(f'data/{NS}/neoforge/biome_modifier/chakra_metal_mountain.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_mountain',
                                                                        'features': f'{NS}:chakra_metal_mountain', 'step': 'underground_ores'})

def tags():
    ores = [f'{NS}:chakra_metal_ore', f'{NS}:deepslate_chakra_metal_ore']
    w('data/minecraft/tags/block/mineable/pickaxe.json', {'replace': False, 'values': ores + [f'{NS}:chakra_metal_block']})
    w('data/minecraft/tags/block/needs_iron_tool.json', {'replace': False, 'values': ores + [f'{NS}:chakra_metal_block']})
    w('data/minecraft/tags/block/mineable/axe.json', {'replace': False, 'values': [f'{NS}:ninja_workbench']})
    w('data/c/tags/block/ores.json', {'replace': False, 'values': ores})
    w('data/c/tags/item/ingots.json', {'replace': False, 'values': [f'{NS}:chakra_metal_ingot']})

def epicfight():
    w(f'data/{NS}/capabilities/weapons/katana.json', {'attributes': {'common': {'impact': 1.4, 'max_strikes': 1, 'armor_negation': 10.0}}, 'type': 'epicfight:uchigatana'})
    w(f'data/{NS}/capabilities/weapons/chakra_blade.json', {'attributes': {'common': {'impact': 0.7, 'max_strikes': 1, 'armor_negation': 15.0}}, 'type': 'epicfight:dagger'})
    w(f'data/{NS}/capabilities/weapons/bo_staff.json', {'attributes': {'common': {'impact': 1.6, 'max_strikes': 3}}, 'type': 'epicfight:spear'})
    w(f'data/{NS}/capabilities/weapons/kubikiribocho.json', {'attributes': {'common': {'impact': 2.6, 'max_strikes': 3, 'armor_negation': 10.0}}, 'type': 'epicfight:greatsword'})
    w(f'data/{NS}/capabilities/weapons/kusanagi.json', {'attributes': {'common': {'impact': 0.9, 'max_strikes': 1, 'armor_negation': 20.0}}, 'type': 'epicfight:uchigatana'})
    w(f'data/{NS}/capabilities/weapons/bone_blade.json', {'attributes': {'common': {'impact': 1.1, 'max_strikes': 2, 'armor_negation': 12.0}}, 'type': 'epicfight:sword'})
    w(f'data/{NS}/capabilities/weapons/zealot_scythe.json', {'attributes': {'common': {'impact': 2.2, 'max_strikes': 3}}, 'type': 'epicfight:spear'})
    w(f'data/{NS}/capabilities/weapons/hiramekarei.json', {'attributes': {'common': {'impact': 2.4, 'max_strikes': 3}}, 'type': 'epicfight:greatsword'})
    w(f'data/{NS}/capabilities/weapons/kiba.json', {'attributes': {'common': {'impact': 1.2, 'max_strikes': 2}}, 'type': 'epicfight:sword'})
    w(f'data/{NS}/capabilities/weapons/shibuki.json', {'attributes': {'common': {'impact': 2.6, 'max_strikes': 3}}, 'type': 'epicfight:greatsword'})
    w(f'data/{NS}/capabilities/weapons/nuibari.json', {'attributes': {'common': {'impact': 0.8, 'max_strikes': 2, 'armor_negation': 15.0}}, 'type': 'epicfight:longsword'})
    w(f'data/{NS}/capabilities/weapons/kabutowari.json', {'attributes': {'common': {'impact': 3.0, 'max_strikes': 2, 'armor_negation': 10.0}}, 'type': 'epicfight:axe'})
    w(f'data/{NS}/capabilities/weapons/ancient_fan.json', {'attributes': {'common': {'impact': 2.4, 'max_strikes': 3}}, 'type': 'epicfight:spear'})
    w(f'data/{NS}/capabilities/weapons/gunbai.json', {'attributes': {'common': {'impact': 2.0, 'max_strikes': 3}}, 'type': 'epicfight:spear'})
    w(f'data/{NS}/capabilities/weapons/samehada.json', {'attributes': {'common': {'impact': 2.8, 'max_strikes': 3, 'armor_negation': 5.0}}, 'type': 'epicfight:greatsword'})
    w(f'data/{NS}/capabilities/weapons/kunai.json', {'attributes': {'common': {'impact': 0.6, 'max_strikes': 1}}, 'type': 'epicfight:dagger'})

if __name__ == '__main__':
    models(); loot(); recipes(); worldgen(); tags(); epicfight()
    # the arsenal's 3D models and Epic Fight types replace the flat ones above
    import importlib.util, os as _os
    _sp = importlib.util.spec_from_file_location('gen_arsenal', _os.path.join(_os.path.dirname(_os.path.abspath(__file__)), '..', 'art', 'gen_arsenal.py'))
    _m = importlib.util.module_from_spec(_sp); _sp.loader.exec_module(_m); _m.main()
    print('gear data written')

def world_content():
    """Bandit camps in forests, bandits and rogue ninja in forests and on coasts, the camp chest's loot."""
    w(f'data/{NS}/worldgen/structure/bandit_camp.json', {'type': 'minecraft:jigsaw', 'biomes': '#minecraft:is_forest', 'step': 'surface_structures',
        'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': [{'type': f'{NS}:bandit', 'weight': 1, 'minCount': 1, 'maxCount': 2}]}},
        'terrain_adaptation': 'beard_thin', 'start_pool': f'{NS}:bandit_camp/start', 'size': 1, 'start_height': {'absolute': -1},
        'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 40, 'use_expansion_hack': False})
    w(f'data/{NS}/worldgen/structure_set/bandit_camp.json', {'structures': [{'structure': f'{NS}:bandit_camp', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': 28, 'separation': 10, 'salt': 1220201}})
    w(f'data/{NS}/worldgen/template_pool/bandit_camp/start.json', {'fallback': 'minecraft:empty', 'elements': [
        {'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'{NS}:camp/bandit_camp',
                                  'processors': 'minecraft:empty', 'projection': 'rigid'}}]})
    w(f'data/{NS}/neoforge/biome_modifier/forest_shinobi.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_forest', 'spawners': [
        {'type': f'{NS}:bandit', 'weight': 10, 'minCount': 2, 'maxCount': 3}, {'type': f'{NS}:rogue_ninja', 'weight': 4, 'minCount': 1, 'maxCount': 1}]})
    w(f'data/{NS}/neoforge/biome_modifier/coast_shinobi.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_beach', 'spawners': [
        {'type': f'{NS}:rogue_ninja', 'weight': 6, 'minCount': 1, 'maxCount': 2}]})
    w(f'data/{NS}/loot_table/chests/bandit_camp.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}, 'entries': [
            {'type': 'minecraft:item', 'name': f'{NS}:kunai', 'weight': 10, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 4}}]},
            {'type': 'minecraft:item', 'name': f'{NS}:shuriken', 'weight': 10, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 8}}]},
            {'type': 'minecraft:item', 'name': f'{NS}:explosive_tag', 'weight': 6, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]},
            {'type': 'minecraft:item', 'name': f'{NS}:smoke_bomb', 'weight': 5},
            {'type': 'minecraft:item', 'name': f'{NS}:soldier_pill', 'weight': 4},
            {'type': 'minecraft:item', 'name': f'{NS}:raw_chakra_metal', 'weight': 6, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]},
            {'type': 'minecraft:item', 'name': 'minecraft:bread', 'weight': 8, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 4}}]},
            {'type': 'minecraft:item', 'name': 'minecraft:gold_nugget', 'weight': 8, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 9}}]}]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:empty', 'weight': 3},
            {'type': 'minecraft:item', 'name': f'{NS}:jutsu_scroll', 'weight': 1, 'functions': [
                {'function': 'minecraft:set_components', 'components': {f'{NS}:scroll_jutsu': 'great_fireball'}}]},
            {'type': 'minecraft:item', 'name': f'{NS}:jutsu_scroll', 'weight': 1, 'functions': [
                {'function': 'minecraft:set_components', 'components': {f'{NS}:scroll_jutsu': 'great_breakthrough'}}]}]}]})

world_content()
