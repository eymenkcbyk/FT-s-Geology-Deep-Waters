"""catalog/creatures.html: the first batch, each species drawn from its game model, with what it does. python3 tools/creature_catalog.py"""
import base64
import html
import io
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from species import ZONES, ARCH  # noqa: E402

PROJ = os.path.join(HERE, '..')
ABILITY = {
    'bite': 'ısırır', 'smell_blood': 'yaralı dalgıcı sezer', 'breathes_air': 'nefes için yüzeye çıkar', 'song': 'şarkı söyler',
    'home': 'yuvasından ayrılmaz', 'ambush': 'pusuda bekler', 'ink': 'mürekkep bulutu (körlük)', 'thief': 'eşya çalar',
    'camouflage': 'kamuflaj', 'flash': 'renk çakar', 'sand': 'kum bırakır', 'venom_touch': 'dikenleri zehirli',
    'sting': 'kuyruk dikeni', 'bury': 'kuma gömülür', 'sting_touch': 'dokunanı yakar', 'drift': 'sürüklenir', 'surface': 'yüzeyde durur',
    'migrate': 'gece yüzeye göçer', 'glow': 'ışık organları', 'glow_cloud': 'ışıklı bulut', 'lure': 'ışıklı yemle av çeker',
    'curious': 'dalgıca yaklaşır', 'walker': 'tabanda yürür', 'scavenger': 'leşe ve yeme gelir', 'curl': 'top olup korunur',
    'slime': 'balçık salar (yavaşlatır)', 'pressure_fragile': 'yüzeye çıkarılınca ölür', 'sessile': 'yerleşik', 'retract': 'dokunulunca çekilir',
    'vent': 'yalnız baca kayalarında',
}
AGGRESSION = ['ürkek', 'kendini savunur', 'başka canlıları avlar', 'dalgıçlara da saldırır']


def uri(img, fmt='PNG', quality=None):
    b = io.BytesIO()
    img.save(b, fmt, **({'quality': quality} if quality else {}))
    return 'data:image/%s;base64,' % fmt.lower() + base64.b64encode(b.getvalue()).decode()


def main():
    data = json.load(open(os.path.join(PROJ, 'src', 'main', 'resources', 'fts_deepwaters', 'creatures.json'), encoding='utf-8'))
    e = html.escape
    cards = []
    for zone in ZONES:
        members = [d for d in data if d['zone'] == zone]
        if not members:
            continue
        cards.append('<h2>%s <small>%d</small></h2><div class="grid">' % (e(ZONES[zone][0]), len(members)))
        for d in members:
            img = Image.open(os.path.join(PROJ, 'catalog', 'models', d['id'] + '.png')).convert('RGB')
            abil = ', '.join(ABILITY.get(a, a) for a in d['abilities']) or '—'
            cards.append(
                '<figure class="card"><img src="%s" alt="%s"><figcaption><b>%s</b><span>%d–%d m · Y %d…%d · %s · %s</span>'
                '<p>%s; %s. Can %g, hız %g%s. %s</p></figcaption></figure>' % (
                    uri(img, 'JPEG', 88), e(d['name']), e(d['name']), d['metres'][0], d['metres'][1], d['y'][0], d['y'][1],
                    e(ARCH[d['archetype']]), 'sürü %d–%d' % tuple(d['group']) if d['group'][1] > 1 else 'yalnız',
                    AGGRESSION[d['aggression']].capitalize(), e(abil), d['health'], d['speed'],
                    ', ısırık %g' % d['damage'] if d['damage'] else '', 'Işık organları parlar.' if d['glow'] else ''))
        cards.append('</div>')
    shots = []
    for f in sorted(os.listdir(os.path.join(PROJ, 'catalog', 'creature_shots'))):
        img = Image.open(os.path.join(PROJ, 'catalog', 'creature_shots', f)).convert('RGB').resize((640, 360))
        shots.append('<img class="shot" src="%s" alt="%s">' % (uri(img, 'JPEG', 85), e(f)))
    page = '''<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Derin Sular Canlıları</title><style>
:root{--bg:#0d1a22;--panel:#13252f;--ink:#d8e6ee;--dim:#7e97a6;--edge:#244252;--cyan:#63c7f2}
body{margin:0;background:var(--bg);color:var(--ink);font:14px/1.5 system-ui,sans-serif;padding:24px 16px}main{max-width:1200px;margin:auto}
h1{font-size:26px;margin:0 0 6px}h2{margin:32px 0 10px;font-size:19px;border-bottom:1px solid var(--edge);padding-bottom:6px}h2 small{color:var(--dim);font-weight:400;font-size:13px}
.lead{color:var(--dim);margin:2px 0 12px}.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(340px,1fr));gap:14px}
.card{margin:0;background:var(--panel);border:1px solid var(--edge);border-radius:8px;overflow:hidden}.card img{display:block;width:100%;height:auto;image-rendering:pixelated}
figcaption{padding:10px 12px}figcaption b{display:block;font-size:15px}figcaption span{color:var(--cyan);font-size:12px}figcaption p{margin:6px 0 0;color:var(--dim);font-size:13px}
.shots{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:10px}.shot{width:100%;border-radius:6px;border:1px solid var(--edge)}
</style></head><body><main><h1>FT's Geology: Derin Sular — İlk Parti Canlılar</h1>
<p class="lead">27 tür. Her görsel oyunun kullandığı model ve dokudan çizildi (soldan yandan, sağdan üç çeyrek). Modeller GeckoLib biçiminde, Blockbench ile açılıp düzenlenebilir.
Onaylamadıklarını yeniden tasarlarım.</p>@CARDS@<h2>Oyun içinden</h2><p class="lead">Geliştirme istemcisinde, cam bir havuzda; shader yok.</p><div class="shots">@SHOTS@</div></main></body></html>'''
    page = page.replace('@CARDS@', ''.join(cards)).replace('@SHOTS@', ''.join(shots))
    with open(os.path.join(PROJ, 'catalog', 'creatures.html'), 'w', encoding='utf-8') as f:
        f.write(page)
    print('ok')


main()
