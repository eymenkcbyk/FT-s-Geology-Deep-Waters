"""Features of the sea floor: where they are placed and what they hold. python3 tools/worldgen_data.py"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
D = os.path.join(HERE, '..', 'src', 'main', 'resources', 'data', 'fts_deepwaters')
A = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'fts_deepwaters')

# feature, one chance in N chunks, generation step
FEATURES = [('galley_wreck', 70, 'surface_structures'), ('galleon_wreck', 90, 'surface_structures'),
            ('steamship_wreck', 110, 'surface_structures'), ('whale_fall', 55, 'surface_structures'),
            ('sunken_treasure', 140, 'surface_structures'), ('blue_hole', 110, 'local_modifications'),
            ('sea_cave', 10, 'local_modifications')]
OCEAN = {'type': 'forge:or', 'values': ['#minecraft:is_ocean', ['fts_geology:oceanic_ridge']]}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def item(name, weight=1, lo=1, hi=1, extra=None):
    e = {'type': 'minecraft:item', 'name': name, 'weight': weight}
    fns = []
    if (lo, hi) != (1, 1):
        fns.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if extra:
        fns += extra
    if fns:
        e['functions'] = fns
    return e


# Coins are the mod's own items now: villagers buy them.
COIN = None
ANCIENT_COIN = None
MAP = [{'function': 'minecraft:exploration_map', 'destination': 'minecraft:on_treasure_maps', 'decoration': 'red_x', 'zoom': 1, 'skip_existing_chunks': False}]
ENCH = [{'function': 'minecraft:enchant_randomly'}]


def table(kind, pools):
    return {'type': kind, 'pools': [{'rolls': r if isinstance(r, int) else {'type': 'minecraft:uniform', 'min': r[0], 'max': r[1]}, 'entries': e} for r, e in pools]}


LOOT = {
    'ancient_finds': table('minecraft:archaeology', [(1, [
        item('fts_deepwaters:ancient_coin', 4, 1, 3), item('minecraft:brick', 3), item('minecraft:angler_pottery_sherd', 2),
        item('minecraft:shelter_pottery_sherd', 2), item('minecraft:explorer_pottery_sherd', 2), item('minecraft:emerald', 1),
        item('minecraft:iron_nugget', 2, 1, 3), item('minecraft:copper_ingot', 1)])]),
    'galleon_captain': table('minecraft:chest', [((3, 6), [
        item('minecraft:gold_ingot', 4, 1, 4), item('fts_deepwaters:old_coin', 6, 3, 12), item('minecraft:emerald', 3, 1, 4),
        item('minecraft:map', 2, extra=MAP), item('minecraft:compass', 2), item('minecraft:spyglass', 2), item('minecraft:clock', 1),
        item('minecraft:book', 2, extra=ENCH), item('minecraft:diamond', 1)])]),
    'galleon_hold': table('minecraft:chest', [((3, 7), [
        item('minecraft:gunpowder', 4, 2, 6), item('minecraft:iron_ingot', 3, 1, 4), item('minecraft:coal', 3, 2, 8),
        item('minecraft:wheat', 2, 2, 6), item('minecraft:paper', 2, 1, 4), item('fts_deepwaters:old_coin', 3, 2, 8),
        item('minecraft:leather', 2, 1, 3), item('minecraft:rotten_flesh', 2, 1, 3)])]),
    'galleon_spill': table('minecraft:archaeology', [(1, [
        item('fts_deepwaters:old_coin', 5, 1, 2), item('minecraft:iron_nugget', 3, 1, 2), item('minecraft:bone', 2), item('minecraft:emerald', 1)])]),
    'steamship_bridge': table('minecraft:chest', [((3, 6), [
        item('minecraft:compass', 2), item('minecraft:clock', 2), item('minecraft:map', 2, extra=MAP), item('minecraft:gold_ingot', 2, 1, 3),
        item('fts_deepwaters:depth_gauge', 1), item('minecraft:spyglass', 1), item('minecraft:emerald', 2, 1, 3), item('minecraft:paper', 3, 2, 6)])]),
    'steamship_hold': table('minecraft:chest', [((4, 8), [
        item('minecraft:coal', 5, 4, 16), item('minecraft:iron_ingot', 4, 2, 6), item('minecraft:copper_ingot', 3, 2, 8),
        item('minecraft:redstone', 2, 2, 8), item('minecraft:raw_iron', 3, 2, 6), item('minecraft:chain', 2, 1, 4), item('minecraft:glass_bottle', 2, 1, 3)])]),
    'treasure': table('minecraft:chest', [((4, 8), [
        item('minecraft:gold_ingot', 5, 2, 6), item('fts_deepwaters:old_coin', 6, 4, 16), item('minecraft:diamond', 2, 1, 3),
        item('minecraft:emerald', 4, 2, 6), item('minecraft:golden_apple', 1), item('minecraft:enchanted_golden_apple', 0 + 1), item('minecraft:heart_of_the_sea', 1)])]),
    'treasure_coins': table('minecraft:archaeology', [(1, [item('fts_deepwaters:old_coin', 6, 1, 3), item('minecraft:gold_ingot', 1), item('minecraft:emerald', 1)])]),
    'lost_diver': table('minecraft:chest', [((2, 4), [
        item('fts_deepwaters:scuba_set', 2, extra=[{'function': 'minecraft:set_nbt', 'tag': '{bar:14.0d,gas:{o2:0.21d,he:0.0d}}'}]),
        item('fts_deepwaters:mask_and_snorkel', 2), item('fts_deepwaters:depth_gauge', 2), item('fts_deepwaters:fins', 1),
        item('minecraft:bone', 3, 1, 4), item('minecraft:torch', 2, 1, 3)])]),
}


def main():
    for name, chance, step in FEATURES:
        w(os.path.join(D, 'worldgen', 'configured_feature', name + '.json'), {'type': 'fts_deepwaters:' + name, 'config': {}})
        w(os.path.join(D, 'worldgen', 'placed_feature', name + '.json'), {'feature': 'fts_deepwaters:' + name, 'placement': [
            {'type': 'minecraft:rarity_filter', 'chance': chance}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}]})
        w(os.path.join(D, 'forge', 'biome_modifier', 'feature_' + name + '.json'),
          {'type': 'forge:add_features', 'biomes': OCEAN, 'features': 'fts_deepwaters:' + name, 'step': step})
    for name, t in LOOT.items():
        w(os.path.join(D, 'loot_tables', 'wreck', name + '.json'), t)
    for lang, names in (('en_us', {'old_coin': 'Old Silver Coin', 'ancient_coin': 'Ancient Coin'}), ('tr_tr', {'old_coin': 'Eski Gümüş Sikke', 'ancient_coin': 'Antik Sikke'})):
        p = os.path.join(A, 'lang', lang + '.json')
        table_ = json.load(open(p, encoding='utf-8'))
        for k, v in names.items():
            table_['item.fts_deepwaters.' + k] = v
        w(p, table_)
    print('ok')


main()
