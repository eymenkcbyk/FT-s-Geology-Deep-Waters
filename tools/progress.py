"""The way down, taught in the game: the diving advancements, the Diver's Handbook, the gas cartridges and coins,
the hard suit's upgrade, and every name and message these need.

    python3 tools/progress.py       (run after vehicles.py and bosses.py: it has the last word on the names)
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from bosses import Icon, lit, ramp, STEEL  # noqa: E402

RES = os.path.join(HERE, '..', 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'fts_deepwaters')
D = os.path.join(RES, 'data', 'fts_deepwaters')


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


def cartridge(body, band):
    i = Icon()
    i.shape(lambda x, y: 5 <= x < 11 and 4 <= y < 15, lambda x, y: ramp(body, 0.85 - (x - 5) / 7))
    i.shape(lambda x, y: 6 <= x < 10 and 1 <= y < 4, lambda x, y: ramp(STEEL, 0.7 - (x - 6) / 5))
    i.shape(lambda x, y: 5 <= x < 11 and 7 <= y < 9, lambda x, y: band)
    i.put(6, 5, '#ffffff')
    return i.image()


def coin(face, rim):
    i = Icon()
    i.shape(lambda x, y: math.hypot(x - 8, y - 8) < 5.8, lit(face, 8, 8, 6))
    i.shape(lambda x, y: 4.6 < math.hypot(x - 8, y - 8) < 5.8, lambda x, y: rim)
    for x, y in ((7, 6), (8, 6), (9, 7), (7, 9), (8, 10)):
        i.put(x, y, face[0])
    return i.image('#3a2a10')


ICONS = {
    'oxygen_cartridge': lambda: cartridge(['#1c4f7a', '#2b6fa8', '#4a92cf', '#7ab6e6'], '#ffffff'),
    'helium_cartridge': lambda: cartridge(['#6a4a12', '#9a6e1e', '#c8962a', '#e8c25a'], '#3a2a10'),
    'old_coin': lambda: coin(['#8a8f96', '#a7aeb6', '#c9ced4', '#eef0f2'], '#6e757e'),
    'ancient_coin': lambda: coin(['#8a6418', '#b8902a', '#e8c14f', '#f6dc7c'], '#7a5a16'),
}


def recipes():
    R = lambda name, r: w(os.path.join(D, 'recipes', name + '.json'), r)  # noqa: E731
    R('oxygen_cartridge', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                           'ingredients': [{'item': 'minecraft:glass_bottle'}, {'item': 'minecraft:copper_ingot'}, {'item': 'minecraft:redstone'}, {'item': 'minecraft:kelp'}],
                           'result': {'item': 'fts_deepwaters:oxygen_cartridge'}})
    R('helium_cartridge', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                           'ingredients': [{'item': 'minecraft:glass_bottle'}, {'item': 'minecraft:gold_ingot'}, {'item': 'minecraft:amethyst_shard'}, {'item': 'minecraft:glowstone_dust'}],
                           'result': {'item': 'fts_deepwaters:helium_cartridge'}})
    R('hard_suit_deep', {'type': 'minecraft:crafting_shapeless', 'category': 'equipment',
                         'ingredients': [{'item': 'fts_deepwaters:hard_suit'}, {'item': 'fts_deepwaters:deep_pressure_plate'}, {'item': 'fts_deepwaters:deep_pressure_plate'}],
                         'result': {'item': 'fts_deepwaters:hard_suit', 'nbt': '{Deep:1b}'}})


# Each says what was done and what comes next: the tree is the tutorial.
TREE = [
    # id, parent, icon, frame, criteria
    ('root', None, 'fts_deepwaters:mask_and_snorkel', 'task', {'mask': ('inventory', 'fts_deepwaters:mask_and_snorkel')}),
    ('scuba', 'root', 'fts_deepwaters:scuba_set', 'task', {'scuba': ('inventory', 'fts_deepwaters:scuba_set'), 'twin': ('inventory', 'fts_deepwaters:twin_scuba_set')}),
    ('compressor', 'scuba', 'fts_deepwaters:compressor', 'task', {'compressor': ('inventory', 'fts_deepwaters:compressor')}),
    ('computer', 'scuba', 'fts_deepwaters:dive_computer', 'task', {'computer': ('inventory', 'fts_deepwaters:dive_computer')}),
    ('first_dive', 'compressor', 'minecraft:heart_of_the_sea', 'task', {'reached': None}),
    ('narcosis', 'first_dive', 'minecraft:pufferfish', 'task', {'reached': None}),
    ('deco_stop', 'computer', 'minecraft:clock', 'task', {'reached': None}),
    ('shelf_edge', 'narcosis', 'minecraft:prismarine_crystals', 'goal', {'reached': None}),
    ('blends', 'shelf_edge', 'fts_deepwaters:oxygen_cartridge', 'task', {'oxygen': ('inventory', 'fts_deepwaters:oxygen_cartridge'), 'helium': ('inventory', 'fts_deepwaters:helium_cartridge')}),
    ('sonar', 'root', 'fts_deepwaters:side_scan_sonar', 'task', {'sonar': ('inventory', 'fts_deepwaters:side_scan_sonar'), 'finder': ('inventory', 'fts_deepwaters:fish_finder')}),
    ('coins', 'sonar', 'fts_deepwaters:old_coin', 'task', {'old': ('inventory', 'fts_deepwaters:old_coin'), 'ancient': ('inventory', 'fts_deepwaters:ancient_coin')}),
    ('hard_suit', 'shelf_edge', 'fts_deepwaters:hard_suit', 'task', {'suit': ('inventory', 'fts_deepwaters:hard_suit')}),
    ('submarine', 'shelf_edge', 'fts_deepwaters:explorer_submarine', 'task', {'sub': ('inventory', 'fts_deepwaters:explorer_submarine')}),
    ('dock', 'submarine', 'fts_deepwaters:submarine_dock', 'task', {'dock': ('inventory', 'fts_deepwaters:submarine_dock')}),
    ('twilight', 'submarine', 'minecraft:sea_lantern', 'task', {'reached': None}),
    ('midnight', 'twilight', 'minecraft:glow_ink_sac', 'goal', {'reached': None}),
    ('bathyscaphe', 'midnight', 'fts_deepwaters:bathyscaphe', 'task', {'bathy': ('inventory', 'fts_deepwaters:bathyscaphe')}),
    ('abyss', 'midnight', 'minecraft:sculk', 'challenge', {'reached': None}),
    ('hadal', 'abyss', 'minecraft:echo_shard', 'challenge', {'reached': None}),
]
ANY = {'scuba', 'sonar', 'coins', 'blends'}

TEXT = {
    'en_us': {
        'root': ('Deep Waters', 'Make a mask and snorkel. Next: fins, a wetsuit and a scuba set'),
        'scuba': ('Compressed Air', 'Make a scuba set. Fill it at a compressor before diving'),
        'compressor': ('Filling Station', 'Build a compressor: it burns furnace fuel and fills a cylinder in seconds'),
        'computer': ('Dive Computer', 'Its screen shows depth, gas, no-stop time, stops and oxygen: keep it on you'),
        'first_dive': ('First Dive', 'Breathe from a cylinder ten blocks down'),
        'narcosis': ('Rapture of the Deep', 'Fifteen blocks: narcosis starts. Go up slowly, as the computer says'),
        'deco_stop': ('Hang Time', 'Wait out a decompression stop the computer asked for'),
        'shelf_edge': ('Edge of the Shelf', 'About 28 blocks: the limit of air. Deeper needs nitrox or trimix, a hard suit or a submarine'),
        'blends': ('Mixed Gas', 'Get an oxygen or helium cartridge; the compressor blends nitrox and trimix'),
        'sonar': ('Listening to the Floor', 'Make a sonar. The side-scan sonar finds wrecks from afar'),
        'coins': ('Sunken Treasure', 'Find a coin in a wreck. Fishermen and cartographers buy them'),
        'hard_suit': ('One Atmosphere', 'Make the hard suit: 300 m without the body feeling it. Deep plates take it to 700 m'),
        'submarine': ('Submersible', 'Make an explorer submarine. Build a dock to charge it'),
        'dock': ('Home Port', 'Build a submarine dock: it burns fuel and charges and repairs submarines'),
        'twilight': ('Twilight Zone', 'Reach 200 m: the light starts to fail'),
        'midnight': ('Midnight Zone', 'Reach 1000 m: only your lights and the animals\' own'),
        'bathyscaphe': ('Bathyscaphe', 'Make a bathyscaphe: with deep plates it goes to 7000 m'),
        'abyss': ('The Abyss', 'Reach 4000 m, the abyssal plain'),
        'hadal': ('Hadal', 'Reach 6000 m, the floor of a trench'),
    },
    'tr_tr': {
        'root': ('Derin Sular', 'Maske ve şnorkel yap. Sonra palet, ıslak elbise ve scuba seti'),
        'scuba': ('Basınçlı Hava', 'Bir scuba seti yap. Dalmadan önce kompresörde doldur'),
        'compressor': ('Dolum İstasyonu', 'Kompresör kur: fırın yakıtı yakar, tüpü saniyeler içinde doldurur'),
        'computer': ('Dalış Bilgisayarı', 'Ekranı derinliği, gazı, duraksız süreyi, durakları ve oksijeni gösterir: üstünde taşı'),
        'first_dive': ('İlk Dalış', 'On blok derinde tüpten nefes al'),
        'narcosis': ('Derinlik Sarhoşluğu', 'On beş blok: narkoz başlar. Bilgisayarın dediği gibi yavaş çık'),
        'deco_stop': ('Durakta Beklemek', 'Bilgisayarın istediği dekompresyon durağını bekle'),
        'shelf_edge': ('Sahanlığın Kenarı', 'Yaklaşık 28 blok: havanın sınırı. Daha derini için nitroks/trimiks, sert zırh ya da denizaltı'),
        'blends': ('Karışım Gaz', 'Oksijen ya da helyum kartuşu edin; kompresör nitroks ve trimiks karıştırır'),
        'sonar': ('Tabanı Dinlemek', 'Bir sonar yap. Yan taramalı sonar batıkları uzaktan bulur'),
        'coins': ('Batık Hazine', 'Bir batıkta sikke bul. Balıkçılar ve kartograflar satın alır'),
        'hard_suit': ('Bir Atmosfer', 'Sert dalış zırhını yap: vücut basınç hissetmeden 300 m. Derin plakalar 700 m\'ye çıkarır'),
        'submarine': ('Denizaltı', 'Keşif denizaltısı yap. Şarj için rıhtım kur'),
        'dock': ('Ana Liman', 'Denizaltı rıhtımı kur: yakıt yakar, denizaltıları şarj eder ve onarır'),
        'twilight': ('Alacakaranlık Bölgesi', '200 m\'ye in: ışık sönmeye başlar'),
        'midnight': ('Gece Bölgesi', '1000 m\'ye in: yalnızca senin ışığın ve canlıların kendi ışığı'),
        'bathyscaphe': ('Batiskaf', 'Batiskaf yap: derin plakalarla 7000 m\'ye iner'),
        'abyss': ('Abis', '4000 m\'ye, abisal düzlüğe in'),
        'hadal': ('Hadal', '6000 m\'ye, bir hendeğin dibine in'),
    },
}


def advancements():
    base = os.path.join(D, 'advancements', 'diving')
    for ident, parent, icon, frame, crit in TREE:
        criteria = {}
        for k, v in crit.items():
            if v is None:
                criteria[k] = {'trigger': 'minecraft:impossible'}
            else:
                criteria[k] = {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [v[1]]}]}}
        adv = {'display': {'icon': {'item': icon}, 'title': {'translate': f'advancements.fts_deepwaters.diving.{ident}.title'},
                           'description': {'translate': f'advancements.fts_deepwaters.diving.{ident}.description'}, 'frame': frame},
               'criteria': criteria}
        if ident in ANY:
            adv['requirements'] = [list(criteria)]
        if parent is None:
            adv['display']['background'] = 'minecraft:textures/block/prismarine_bricks.png'
            adv['display']['show_toast'] = True
            adv['display']['announce_to_chat'] = False
        else:
            adv['parent'] = f'fts_deepwaters:diving/{parent}'
        w(os.path.join(base, ident + '.json'), adv)
    # The monsters hang off the bottom of the descent.
    p = os.path.join(D, 'advancements', 'bosses', 'root.json')
    root = json.load(open(p, encoding='utf-8'))
    root['parent'] = 'fts_deepwaters:diving/shelf_edge'
    root['display'].pop('background', None)
    root['display']['show_toast'] = True
    w(p, root)


GUIDE = {
    'en_us': {
        'guide.fts_deepwaters.title': "Diver's Handbook",
        'guide.fts_deepwaters.p1': "DIVER'S HANDBOOK\n\nThe sea here goes down kilometres. This book is the way: gear, gas, limits, machines.\n\nThe advancements tab \"Deep Waters\" shows each next step.",
        'guide.fts_deepwaters.p2': "1. GEAR\n\nMask & snorkel: see under water, breathe at the surface.\nFins: swim faster.\nWetsuit: keeps you warm, halves stings.\nScuba set: 200 bar of gas on your back.",
        'guide.fts_deepwaters.p3': "2. COMPRESSOR\n\nRight-click it. Cylinder on top, fuel below: coal, wood, a lava bucket. A 12 L cylinder fills in about 8 seconds. Keep its top in open air.",
        'guide.fts_deepwaters.p4': "3. DIVE COMPUTER\n\nCarry it. Depth is what your body feels: two metres a block. Under it, the map's own depth.\nNO-STOP: minutes you may stay.\nSTOP: wait at that depth before going up.",
        'guide.fts_deepwaters.p5': "4. LIMITS\n\nAir: about 28 blocks. Past 15, narcosis. Past 28, oxygen poisons you: the regulator falls out.\nGo up slower than 18 m a minute or you get the bends.",
        'guide.fts_deepwaters.p6': "5. MIXED GAS\n\nThe compressor's button picks the gas.\nNitrox (EAN32): oxygen cartridges, less nitrogen, shallower limit.\nTrimix 18/45: helium cartridges, about 35 blocks.\nVent a cylinder before changing gas.",
        'guide.fts_deepwaters.p7': "6. DEEPER\n\nHard suit: one atmosphere inside, 300 m; deep plates make it 700 m.\nSubmarines: explorer 1000 m, work sub 3000 m, bathyscaphe 7000 m with plates. A dock charges them on fuel.",
        'guide.fts_deepwaters.p8': "7. FINDING THINGS\n\nSide-scan sonar shows the floor ahead: wrecks show bright. Metal detector beeps near chests.\nCoins from wrecks sell to fishermen and cartographers.",
        'guide.fts_deepwaters.p9': "8. THE DEEP\n\nLight fails by 1000 m: bring lamps.\nSomething lives in the trenches, and in storms, and in sea caves.\nHarpoon guns, torpedoes, and wax earplugs help.",
    },
    'tr_tr': {
        'guide.fts_deepwaters.title': 'Dalgıç El Kitabı',
        'guide.fts_deepwaters.p1': "DALGIÇ EL KİTABI\n\nBuranın denizi kilometrelerce iner. Bu kitap yolu anlatır: ekipman, gaz, sınırlar, araçlar.\n\nBaşarımlardaki \"Derin Sular\" sekmesi her sonraki adımı gösterir.",
        'guide.fts_deepwaters.p2': "1. EKİPMAN\n\nMaske ve şnorkel: su altında gör, yüzeyde nefes al.\nPalet: daha hızlı yüz.\nIslak elbise: ısıtır, iğneleri yarıya indirir.\nScuba seti: sırtında 200 bar gaz.",
        'guide.fts_deepwaters.p3': "2. KOMPRESÖR\n\nSağ tıkla. Üste tüp, alta yakıt: kömür, odun, lav kovası. 12 L tüp yaklaşık 8 saniyede dolar. Üstü açık havada olsun.",
        'guide.fts_deepwaters.p4': "3. DALIŞ BİLGİSAYARI\n\nÜstünde taşı. Derinlik vücudunun hissettiğidir: blok başına iki metre. Altında haritanın derinliği.\nDURAKSIZ: kalabileceğin dakika.\nDURAK: çıkmadan o derinlikte bekle.",
        'guide.fts_deepwaters.p5': "4. SINIRLAR\n\nHava: yaklaşık 28 blok. 15'ten sonra narkoz. 28'den sonra oksijen zehirler: regülatör ağzından çıkar.\nDakikada 18 m'den yavaş çık, yoksa vurgun yersin.",
        'guide.fts_deepwaters.p6': "5. KARIŞIM GAZ\n\nKompresörün düğmesi gazı seçer.\nNitroks (EAN32): oksijen kartuşu, daha az azot, daha sığ sınır.\nTrimiks 18/45: helyum kartuşu, yaklaşık 35 blok.\nGaz değiştirmeden önce tüpü boşalt.",
        'guide.fts_deepwaters.p7': "6. DAHA DERİN\n\nSert zırh: içi bir atmosfer, 300 m; derin plakalarla 700 m.\nDenizaltılar: keşif 1000 m, işçi 3000 m, batiskaf plakalarla 7000 m. Rıhtım yakıtla şarj eder.",
        'guide.fts_deepwaters.p8': "7. BULMAK\n\nYan taramalı sonar öndeki tabanı gösterir: batıklar parlak görünür. Metal dedektörü sandıklara yaklaşınca öter.\nBatık sikkelerini balıkçı ve kartograf alır.",
        'guide.fts_deepwaters.p9': "8. DERİNLİK\n\nIşık 1000 m'de söner: ışık götür.\nHendeklerde, fırtınalarda ve deniz mağaralarında bir şeyler yaşar.\nZıpkın tüfeği, torpido ve balmumu kulak tıkacı işe yarar.",
    },
}

NAMES = {
    'en_us': {
        'item.fts_deepwaters.oxygen_cartridge': 'Oxygen Cartridge', 'item.fts_deepwaters.oxygen_cartridge.desc': 'In the compressor: 100 bar of nitrox (EAN32).',
        'item.fts_deepwaters.helium_cartridge': 'Helium Cartridge', 'item.fts_deepwaters.helium_cartridge.desc': 'In the compressor: 100 bar of trimix 18/45.',
        'item.fts_deepwaters.old_coin': 'Old Silver Coin', 'item.fts_deepwaters.old_coin.desc': 'From a wreck. Fishermen and cartographers buy them.',
        'item.fts_deepwaters.ancient_coin': 'Ancient Coin', 'item.fts_deepwaters.ancient_coin.desc': 'From an ancient galley. Cartographers and wandering traders pay well.',
        'item.fts_deepwaters.hard_suit.desc': 'One atmosphere inside: 300 m; with two deep pressure plates, 700 m. Refills at a compressor.',
        'item.fts_deepwaters.kraken_beak.desc': 'Hard as horn: with TNT and iron, eight torpedo casings.',
        'item.fts_deepwaters.storm_scale.desc': 'Still crackles. Crafted with a trident: Channeling and Loyalty III.',
        'gas.fts_deepwaters.air': 'Air',
        'hud.fts_deepwaters.map_depth': 'Map',
        'gui.fts_deepwaters.compressor.blend': 'Gas to fill: air, nitrox (oxygen cartridge) or trimix (helium cartridge)',
        'gui.fts_deepwaters.compressor.vent': 'Vent',
        'gui.fts_deepwaters.compressor.vent.tip': 'Empties the cylinder, to fill it with another gas',
        'gui.fts_deepwaters.compressor.other_gas': 'Other gas inside: vent it',
        'gui.fts_deepwaters.compressor.cartridge': 'Needs a cartridge',
        'message.fts_deepwaters.dock.status': 'Dock: %s / %s FE · fuel: %s%s',
        'message.fts_deepwaters.shallow_world': "FT's Deep Waters: this world's oceans are Geology's usual depth. For seas kilometres deep, abyss and trenches, make a new world of the type \"FT's Geology: Deep Waters\".",
        'subtitles.fts_deepwaters.sonar.beep': 'Metal detector beeps',
        'block.fts_deepwaters.submarine_dock.desc': 'Charges and repairs submarines nearby. Burns furnace fuel, or takes Forge Energy.',
        'block.fts_deepwaters.compressor': 'Breathing Gas Compressor',
    },
    'tr_tr': {
        'item.fts_deepwaters.oxygen_cartridge': 'Oksijen Kartuşu', 'item.fts_deepwaters.oxygen_cartridge.desc': 'Kompresörde: 100 bar nitroks (EAN32).',
        'item.fts_deepwaters.helium_cartridge': 'Helyum Kartuşu', 'item.fts_deepwaters.helium_cartridge.desc': 'Kompresörde: 100 bar trimiks 18/45.',
        'item.fts_deepwaters.old_coin': 'Eski Gümüş Sikke', 'item.fts_deepwaters.old_coin.desc': 'Bir batıktan. Balıkçılar ve kartograflar satın alır.',
        'item.fts_deepwaters.ancient_coin': 'Antik Sikke', 'item.fts_deepwaters.ancient_coin.desc': 'Antik bir kadırgadan. Kartograflar ve gezgin tüccarlar iyi öder.',
        'item.fts_deepwaters.hard_suit.desc': 'İçi bir atmosfer: 300 m; iki derin basınç plakasıyla 700 m. Kompresörde dolar.',
        'item.fts_deepwaters.kraken_beak.desc': 'Boynuz gibi sert: TNT ve demirle sekiz torpido gövdesi.',
        'item.fts_deepwaters.storm_scale.desc': 'Hâlâ çıtırdıyor. Bir üç dişliyle: Kanalize Etme ve Sadakat III.',
        'gas.fts_deepwaters.air': 'Hava',
        'hud.fts_deepwaters.map_depth': 'Harita',
        'gui.fts_deepwaters.compressor.blend': 'Doldurulacak gaz: hava, nitroks (oksijen kartuşu) ya da trimiks (helyum kartuşu)',
        'gui.fts_deepwaters.compressor.vent': 'Boşalt',
        'gui.fts_deepwaters.compressor.vent.tip': 'Tüpü boşaltır; başka bir gazla doldurmak için',
        'gui.fts_deepwaters.compressor.other_gas': 'Tüpte başka gaz var: boşalt',
        'gui.fts_deepwaters.compressor.cartridge': 'Kartuş gerekiyor',
        'message.fts_deepwaters.dock.status': 'Rıhtım: %s / %s FE · yakıt: %s%s',
        'message.fts_deepwaters.shallow_world': "FT's Deep Waters: bu dünyanın okyanusları Geology'nin olağan derinliğinde. Kilometrelerce derin denizler, abis ve hendekler için \"FT's Geology: Derin Sular\" türünde yeni bir dünya aç.",
        'subtitles.fts_deepwaters.sonar.beep': 'Metal dedektörü öter',
        'block.fts_deepwaters.submarine_dock.desc': 'Yakındaki denizaltıları şarj eder ve onarır. Fırın yakıtı yakar ya da Forge Energy alır.',
        'block.fts_deepwaters.compressor': 'Solunum Gazı Kompresörü',
    },
}


def main():
    for name, draw in ICONS.items():
        draw().save(os.path.join(A, 'textures', 'item', name + '.png'))
        w(os.path.join(A, 'models', 'item', name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'fts_deepwaters:item/' + name}})
    recipes()
    advancements()
    p = os.path.join(A, 'sounds.json')
    s = json.load(open(p))
    s['sonar.beep']['subtitle'] = 'subtitles.fts_deepwaters.sonar.beep'
    w(p, s)
    for lang in ('en_us', 'tr_tr'):
        p = os.path.join(A, 'lang', lang + '.json')
        t = json.load(open(p, encoding='utf-8'))
        t.update(NAMES[lang])
        t.update(GUIDE[lang])
        for ident, (title, desc) in TEXT[lang].items():
            t[f'advancements.fts_deepwaters.diving.{ident}.title'] = title
            t[f'advancements.fts_deepwaters.diving.{ident}.description'] = desc
        w(p, t)
    print('ok')


if __name__ == '__main__':
    main()
