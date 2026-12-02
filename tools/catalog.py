"""Builds catalog/index.html: every texture of the mod, for review. python3 tools/catalog.py"""
import base64
import io
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.join(HERE, '..')
TEX = os.path.join(PROJ, 'src', 'main', 'resources', 'assets', 'fts_deepwaters', 'textures')


def uri(img):
    b = io.BytesIO()
    img.save(b, 'PNG')
    return 'data:image/png;base64,' + base64.b64encode(b.getvalue()).decode()


def tiled(path, n=3):
    im = Image.open(path).convert('RGBA')
    out = Image.new('RGBA', (im.width * n, im.height * n))
    for a in range(n):
        for b in range(n):
            out.paste(im, (a * im.width, b * im.height))
    return out


SEDIMENTS = [
    ('terrigenous_mud', 'Karasal Çamur', 'Kıta yamacı, 150–2600 m', 'Karadan taşınan silt ve kil; yamaçlardaki kanyonlarda çakıl ile karışır.'),
    ('calcareous_ooze', 'Kalkerli Balçık', 'Abisal düzlük, ~4450 m üstü', 'Plankton kabukları. Karbonat çözünme derinliğinin (CCD) üstünde birikir.'),
    ('siliceous_ooze', 'Silisli Balçık', 'Verimli yüzey sularının altı', 'Diyatome ve radyolaryum camı; geniş kuşaklar hâlinde.'),
    ('abyssal_clay', 'Abisal Kırmızı Kil', 'CCD altı, ~4450 m +', 'Rüzgârla gelen toz; bin yılda bir milimetre.'),
    ('nodule_clay_top', 'Yumrulu Kil (üst)', 'Kırmızı kil alanlarında', 'Milyon yılda birkaç milimetre büyüyen manganez yumruları.'),
    ('nodule_clay_side', 'Yumrulu Kil (yan)', '', ''),
    ('hadal_mud', 'Hadal Çamur', 'Hendekler, 5600 m +', 'Hendek tabanına kayan koyu, yumuşak çamur.'),
    ('pillow_basalt', 'Yastık Bazalt', 'Okyanus kabuğu, dik yamaçlar', 'Denize dökülüp yuvarlak loblar hâlinde donan lav; çökel tutmayan dik yerlerde açığa çıkar.'),
]
ITEMS = [
    ('mask_and_snorkel', 'Maske ve Şnorkel', 'Su altında net görüş; yüzeyde yüzüstü nefes.'),
    ('fins', 'Palet', 'Suda ~%80 hız, karada %25 yavaşlık.'),
    ('wetsuit', 'Islak Elbise', '7 mm neopren; ısı kaybının %60\'ını tutar.'),
    ('scuba_set', 'Scuba Seti (12 L)', 'Sarı çelik tüp, regülatör, yelek. 200 bar.'),
    ('twin_scuba_set', 'Çift Tüplü Set (2×12 L)', 'Manifoldlu iki gri tüp.'),
    ('depth_gauge', 'Derinlik Ölçer', 'Derinlik, süre, su sıcaklığı.'),
    ('dive_computer', 'Dalış Bilgisayarı', 'Bühlmann ZH-L16C, GF 30/85.'),
]
GEAR = [('mask', 'Maske (model dokusu)'), ('scuba_set', 'Scuba seti + kemer'), ('twin_scuba_set', 'Çift tüp'), ('wetsuit', 'Islak elbise'), ('fins', 'Palet')]
COMPRESSOR = ['compressor_body', 'compressor_tank', 'compressor_motor', 'compressor_gauge', 'compressor_base']
MAPS = [('abyss.png', 'Abisal düzlük (~4200 m), 384×384 blok: tepeler, kalkerli balçık, kırmızı kil ve yumru lekeleri'),
        ('slope.png', 'Kıta yamacı (~1500 m), 384×384 blok: kanyon ağları, basamaklı duvarlar, karasal çamur')]


def card(img_uri, title, sub, text, size=144):
    return (f'<figure class="card"><img src="{img_uri}" width="{size}" height="{size}" alt="{title}">'
            f'<figcaption><b>{title}</b>{f"<span>{sub}</span>" if sub else ""}{f"<p>{text}</p>" if text else ""}</figcaption></figure>')


SHOTS = [
    ('01_gear_front.png', 'Tam ekipman, önden: maske, şnorkel, ıslak elbise, palet'),
    ('02_gear_back.png', 'Arkadan: sarı çelik tüp, vana, kemer'),
    ('03_compressor.png', 'Hava kompresörü: motor, kırmızı gövde, manometre'),
    ('05_shallow_side.png', '22,7 m: gösterge paneli, derinliğe göre su rengi'),
    ('06_bubbles.png', '42,7 m: soluk verirken yanaklardan çıkan kabarcıklar'),
    ('12_particles.png', 'Partiküller: deniz karı, kabarcık, çökel bulutu, plankton (soldan sağa; test için yoğun)'),
    ('08_mid.png', '152 m: ışığın çoğu gitmiş, maske çerçevesi'),
    ('09_abyss_dark.png', '4200 m abisal düzlük (önceki testten kalan gece görüşüyle): kalkerli balçık'),
    ('11_abyss_lit_wide.png', 'Abisal tepeler: balçık sırtları ve kırmızı kil vadileri'),
]
PARTICLES = [('marine_snow', 'Deniz karı'), ('regulator_bubble', 'Regülatör kabarcığı'), ('silt', 'Çökel bulutu'), ('plankton_glow', 'Plankton ışıltısı')]


def main():
    parts = []
    parts.append('<h2>0 · Oyun içi görüntüler (geliştirme istemcisi, shader yok)</h2><div class="grid maps">')
    for f, t in SHOTS:
        p = os.path.join(PROJ, 'catalog', 'shots', f)
        if os.path.exists(p):
            parts.append(card(uri(Image.open(p).convert('RGB')), t, '', '', 400))
    parts.append('</div><h2>Partikül dokuları</h2><p class="lead">Beyaz çizilir, oyun derinliğe ve tabana göre renklendirir.</p><div class="grid">')
    for name, title in PARTICLES:
        i = 0
        while os.path.exists(os.path.join(TEX, 'particle', f'{name}_{i}.png')):
            parts.append(card(uri(Image.open(os.path.join(TEX, 'particle', f'{name}_{i}.png')).resize((64, 64), Image.NEAREST)), f'{title} {i + 1}', '', '', 64))
            i += 1
    parts.append('</div>')
    parts.append('<h2>1 · Deniz tabanı</h2><p class="lead">Sondanın ürettiği üstten gölgeli haritalar: her piksel bir sütunun taban bloğunun harita rengi, kuzeybatıdan aydınlatılmış.</p><div class="grid maps">')
    for f, t in MAPS:
        p = os.path.join(PROJ, 'catalog', f)
        if os.path.exists(p):
            parts.append(card(uri(Image.open(p)), t, '', '', 384))
    parts.append('</div>')
    parts.append('<h2>2 · Çökel ve kabuk blokları</h2><p class="lead">3×3 döşenmiş hâlde: dokular kenardan kenara birleşir.</p><div class="grid">')
    for name, title, sub, text in SEDIMENTS:
        parts.append(card(uri(tiled(os.path.join(TEX, 'block', name + '.png'))), title, sub, text))
    parts.append('</div><h2>3 · Ekipman ikonları</h2><div class="grid">')
    for name, title, text in ITEMS:
        parts.append(card(uri(Image.open(os.path.join(TEX, 'item', name + '.png'))), title, '', text, 96))
    parts.append('</div><h2>4 · Giyilen ekipman dokuları</h2><p class="lead">64×64 model dokuları; oyunda maskenin çerçevesi, şnorkel, tüpler ve paletler vücuttan dışarı taşan küplerdir.</p><div class="grid">')
    for name, title in GEAR:
        parts.append(card(uri(Image.open(os.path.join(TEX, 'models', 'gear', name + '.png'))), title, '', '', 192))
    parts.append('</div><h2>5 · Kompresör dokuları</h2><div class="grid">')
    for name in COMPRESSOR:
        parts.append(card(uri(Image.open(os.path.join(TEX, 'block', name + '.png'))), name.replace('compressor_', ''), '', '', 96))
    parts.append('</div><h2>6 · Maske çerçevesi</h2><div class="grid">')
    ov = Image.open(os.path.join(TEX, 'misc', 'mask_overlay.png'))
    bg = Image.new('RGBA', ov.size, (40, 110, 140, 255))
    bg.alpha_composite(ov)
    parts.append(card(uri(bg), 'Su altında ekranın üstüne çizilir', '', '', 384))
    parts.append('</div>')
    html = f'''<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Derin Sular Kataloğu</title><style>
:root{{--bg:#0d1a22;--panel:#13252f;--ink:#d8e6ee;--dim:#7e97a6;--edge:#244252}}
body{{margin:0;background:var(--bg);color:var(--ink);font:15px/1.5 system-ui,sans-serif;padding:24px 16px}}
main{{max-width:1100px;margin:auto}}h1{{font-size:26px;margin:0 0 4px}}h2{{margin:36px 0 6px;font-size:19px;border-bottom:1px solid var(--edge);padding-bottom:6px}}
.lead{{color:var(--dim);margin:0 0 14px}}.grid{{display:flex;flex-wrap:wrap;gap:14px}}
.card{{margin:0;background:var(--panel);border:1px solid var(--edge);border-radius:8px;padding:10px;max-width:400px}}
.card img{{display:block;image-rendering:pixelated;background:#0a1419;max-width:100%;height:auto}}
figcaption{{margin-top:8px;max-width:384px}}figcaption b{{display:block}}figcaption span{{color:#63c7f2;font-size:13px}}figcaption p{{margin:4px 0 0;color:var(--dim);font-size:13px}}
</style></head><body><main><h1>FT's Geology: Derin Sular — Görsel Katalog</h1>
<p class="lead">Faz 0 düzeltmeleri, Faz 1 ve Faz 2. Onaylamadığın her şey yeniden çizilir.</p>{''.join(parts)}</main></body></html>'''
    open(os.path.join(PROJ, 'catalog', 'index.html'), 'w').write(html)
    print('ok')


main()
