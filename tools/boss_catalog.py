"""Faz 6 catalogue page: the seven mythic creatures, their fights, weapons and trophies. Self-contained HTML.

    python3 tools/boss_catalog.py      writes catalog/bosses.html
"""
import base64
import io
import json
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
CAT = os.path.join(HERE, '..', 'catalog')
RES = os.path.join(HERE, '..', 'src', 'main', 'resources')


def img(path, width=None):
    im = Image.open(path).convert('RGB')
    if width and im.width > width:
        im = im.resize((width, round(im.height * width / im.width)), Image.LANCZOS)
    buf = io.BytesIO()
    im.save(buf, 'JPEG', quality=84)
    return 'data:image/jpeg;base64,' + base64.b64encode(buf.getvalue()).decode()


def png(path, scale=4):
    im = Image.open(path).convert('RGBA')
    im = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    buf = io.BytesIO()
    im.save(buf, 'PNG')
    return 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()


BOSSES = [
    ('kraken', 'Kraken', 'Açık okyanus, tabanı 800 m\'den derin; yüzeyde tekne ya da gemideyken.',
     'Teknenin altından yükselir. Kollarıyla gövdeyi parçalar; küçük tekneler kırılır, içindekiler denize çekilir. Her birkaç saniyede bütün kollarıyla yakındakileri savurur. Yüzen birini yakalayıp gagasına çeker — yakalanmışken ona yeterince hasar vermek bıraktırır. Canının üçte biri ve üçte ikisi gidince mürekkep bulutuyla görüşü kapatır, derine dalıp toparlanır.',
     'Mürekkep sırasında kör dövüşme; yakalanınca sert vur.', 'kraken_beak', 'Kraken Gagası — kanalcıkla birleşip üç kanalcık yapar.'),
    ('megalodon', 'Megalodon', 'Tabanı 200 m\'den derin açık su, 400 m\'den sığ; yaralı dalgıçları kokusundan bulur.',
     'Geniş daireler çizer, sonra dümdüz ve hızla üstüne gelir: yüzücüyü ısırır, denizaltı gövdesine bindirir (gövdeye 1,6 kat). Ardından açılıp tekrar döner. Yaralandıkça daireleri daralır, saldırıları sıklaşır.',
     'Hücum sırasında yana çekil; zıpkın açılırken doldur.', 'megalodon_tooth', 'Megalodon Dişi — iki zıpkınla 16 zıpkın.'),
    ('leviathan', 'Çukur Leviathan\'ı', 'Hadal çukurlar (4500 m+), yalnızca denizaltıdayken; sonar ping\'i ve projektörler onu dört kat çabuk çağırır.',
     'Denizaltıya sarılır ve gövdeyi saniyede bir sıkar; yeterli hasar sarılmayı çözer. Denizaltı dışındakilere atılır. Kükremesi 32 blok içindekileri karanlığa gömer, dışarıdakileri yavaşlatır. Pulları sıradan silahların hasarını %60 keser; zıpkın, torpido ve patlama tam işler.',
     'Torpidoyla vur; sarıldığında hızlı hasar ver; ping\'i idareli kullan.', 'leviathan_scale', 'Leviathan Pulu — gövde plakası olarak +3000 m.'),
    ('charybdis', 'Kharybdis', 'Tabanı 15–80 m olan sığ boğazlar; yüzeyde.',
     'Kıpırdamaz, nefes alır: önce denizi içine çeker (yüzücüler, tekneler, Small Ships gemileri, eşyalar girdaba kapılır), sonra boğazında tutup öğütür, sonra suyu dışarı püskürtür ve ağzı açık, yorgun kalır. Yalnızca bu açık evrede tam hasar alır (×1,5); diğer evrelerde ×0,25.',
     'Çekiş sırasında uzaklaş, püskürtmeden sonra saldır.', 'charybdis_pearl', 'Kharybdis İncisi — iki deniz kalbi.'),
    ('sea_serpent', 'Deniz Yılanı', 'Gök gürültülü fırtınada açık deniz yüzeyi.',
     'Tükürme mesafesinde kalıp su jeti fırlatır — sizi güverteden düşürebilir. Arada dalıp altınızdan fırlar. Yıldırım ona çarpar ve güçlendirir: iyileşir, saldırıları %50 sertleşir, jetleri kıvılcımlanır. Yıldırım hasarı almaz.',
     'Fırtınada yıldırımları say; şarjlıyken mesafeyi koru.', 'storm_scale', 'Fırtına Pulu — prizmarinle bir üç dişli.'),
    ('siren', 'Derinlerin Sireni', 'Deniz mağaraları — gökyüzünü görmeyen su altı boşlukları, 150 m\'den sığ.',
     'Şarkı söyler: duyanlar teknelerinden iner, ona doğru çekilir, başları döner ve zayıflar. Balmumu kulak tıkacı takan ya da denizaltının içindeki duymaz. Vurulunca kaçıp yeniden söyler; şarkı sırasında pençesi daha sert.',
     'Önce kulak tıkacı (balçık peteği + ip).', 'siren_shell', 'Siren Kabuğu — balmumuyla 16 kulak tıkacı.'),
    ('trench_crawler', 'Çukur Sürüngeni (ara patron)', 'Çukur tabanı (5000 m+), tabanın birkaç blok yakınında.',
     'Çukur duvarında çamura gömülü uyur. Işık (projektörlü denizaltı 28 blok, fener 20 blok) ya da yakında kıpırdanma onu uyandırır. Tabanda koşar, çeneleriyle tutar ve yavaşlatır, gövdeleri tırmalar.',
     'Işıkları kapalı süzül ya da kıpırdamadan bekle.', 'crawler_mandible', 'Sürüngen Çenesi — iki basınç plakasıyla 3 derin plaka.'),
]

ITEMS = [
    ('harpoon_gun', 'Zıpkın Tüfeği', 'Pnömatik; zıpkını su altında okun çok ötesine taşır (su direnci 0,97). 350 atış dayanıklılık, saniyede bir atış.'),
    ('harpoon', 'Zıpkın', 'Geri toplanabilir. Leviathan\'ın pullarını deler.'),
    ('torpedo', 'Torpido', 'Denizaltıda (pilotun çantasında ya da ambarda) taşınır, T ile baş tüpünden atılır: 6 sn düz gider, çarpınca patlar (26 + patlama). 1500 FE, 2 sn dolum.'),
    ('earplugs', 'Balmumu Kulak Tıkacı', 'Kullanınca 10 dk "Tıkalı Kulaklar": siren şarkısı işlemez.'),
]


def stats():
    data = json.load(open(os.path.join(RES, 'fts_deepwaters', 'creatures.json')))
    data = data if isinstance(data, list) else list(data.values())
    return {d['id']: d for d in data}


def main():
    st = stats()
    out = ['<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Derin Sular Canavarlar</title><style>',
           ':root{--bg:#0d1a22;--panel:#13252f;--ink:#d8e6ee;--dim:#7e97a6;--edge:#244252;--hot:#e8c14f}',
           'body{margin:0;background:var(--bg);color:var(--ink);font:14px/1.55 system-ui,sans-serif;padding:24px 16px}main{max-width:1200px;margin:auto}',
           'h1{font-size:26px;margin:0 0 6px}h2{font-size:19px;margin:30px 0 10px;border-bottom:1px solid var(--edge);padding-bottom:6px}.lead{color:var(--dim)}',
           '.boss{display:grid;grid-template-columns:minmax(0,1.1fr) minmax(0,1fr);gap:0;background:var(--panel);border:1px solid var(--edge);border-radius:8px;overflow:hidden;margin:0 0 16px}',
           '.boss img{display:block;width:100%;height:auto}.pics{display:grid;grid-template-rows:auto auto}.txt{padding:12px 16px}.txt h3{margin:0 0 4px;font-size:18px}',
           '.meta{color:var(--dim);font-size:13px;margin:0 0 8px}.meta b{color:var(--ink)}.tip{color:var(--hot)}.trophy{display:flex;gap:10px;align-items:center;margin-top:10px}',
           '.trophy img{width:48px;height:48px;image-rendering:pixelated;flex:none}.items{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px}',
           '.item{display:flex;gap:12px;background:var(--panel);border:1px solid var(--edge);border-radius:8px;padding:10px}.item img{width:64px;height:64px;image-rendering:pixelated;flex:none}',
           '.item p{margin:2px 0 0;color:var(--dim);font-size:13px}ul{color:var(--dim)}',
           '@media(max-width:760px){.boss{grid-template-columns:1fr}}',
           '</style></head><body><main><h1>FT\'s Geology: Derin Sular — Faz 6: Efsanevi Canavarlar</h1>',
           '<p class="lead">Yedi patron: her biri kendi yerinde ve koşulunda, nadiren gelir; yaklaşanlara (64 blok) can çubuğu gösterir, '
           'canı üçte bir ve üçte ikiye inince yeni evreye geçer, kaybolmaz; iki dakika kimse yaklaşmazsa çekip gider. '
           'Her birinin ganimeti ve kendine özgü bir meydan okuma başarımı var; hepsini yenmek "Yedi Denizin Hakimi".</p>',
           '<h2>Patronlar</h2>']
    for ident, name, where, fight, tip, trophy, use in BOSSES:
        d = st[ident]
        shot = os.path.join(CAT, 'shots', 'bosses', 'b_' + ident + '.png')
        out.append('<section class="boss"><div class="pics">')
        out.append(f'<img src="{img(os.path.join(CAT, "models", ident + ".png"), 760)}" alt="{name} modeli">')
        if os.path.exists(shot):
            out.append(f'<img src="{img(shot, 760)}" alt="{name} oyun içi">')
        out.append('</div><div class="txt">')
        out.append(f'<h3>{name}</h3><p class="meta"><b>{int(d["health"])}</b> can · <b>{d["damage"]:g}</b> hasar · boyu ≈ <b>{d.get("length", 0) / 16:.0f}</b> blok</p>')
        out.append(f'<p><b>Nerede:</b> {where}</p><p><b>Dövüş:</b> {fight}</p><p class="tip">İpucu: {tip}</p>')
        out.append(f'<div class="trophy"><img src="{png(os.path.join(RES, "assets", "fts_deepwaters", "textures", "item", trophy + ".png"))}" alt=""><span>{use}</span></div>')
        out.append('</div></section>')
    out.append('<h2>Silahlar ve donanım</h2><div class="items">')
    for ident, name, desc in ITEMS:
        out.append(f'<div class="item"><img src="{png(os.path.join(RES, "assets", "fts_deepwaters", "textures", "item", ident + ".png"))}" alt=""><div><b>{name}</b><p>{desc}</p></div></div>')
    out.append('</div><h2>Kurallar</h2><ul>'
               '<li>Her 10 saniyede, denizdeki her oyuncu için koşullar tartılır; bir patron gelince o oyuncu için 45 dk sessizlik (ayarlanabilir).</li>'
               '<li>256 blok içinde zaten bir patron varsa yenisi gelmez. Gelirken eylem çubuğunda bir uğursuz işaret belirir.</li>'
               '<li>Ayar (sunucu, <code>bosses</code>): <code>naturalBosses</code>, <code>bossChance</code> (çarpan), <code>bossCooldownMinutes</code>. /summon her zaman çalışır.</li>'
               '<li>Boğulma, duvar içi ve düşme hasarı almazlar; gömülürlerse kendilerini yukarı iterler.</li>'
               '<li>Denizaltı HUD\'u artık patron çubuklarının altına iner.</li></ul>')
    out.append('<p class="lead">Oyun içi görüntüler geliştirme istemcisinden, shader yok; derin sahnelerde dalgıç sert dalış zırhında ve yanında projektörlü bir denizaltı var. '
               'Dev modeller (megalodon ~16, leviathan ~24 blok) kameraya yakın olunca kadrajı doldurur.</p></main></body></html>')
    with open(os.path.join(CAT, 'bosses.html'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(out))
    print('ok', os.path.getsize(os.path.join(CAT, 'bosses.html')) // 1024, 'KB')


if __name__ == '__main__':
    main()
