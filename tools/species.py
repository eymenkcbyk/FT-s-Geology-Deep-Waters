"""The living things of FT's Geology: Deep Waters, as data: one place for the review page and, later, the code.

    python3 tools/species.py      writes catalog/species.html and tools/species.json
"""
import html
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.join(HERE, '..')

# Zones, by the depth they begin at, metres.
ZONES = {
    'kiyi': ('Kıyı ve resif', '0–60 m: güneşin dibe ulaştığı şelf; resifler, deniz çayırı, kayalık.'),
    'epi': ('Açık deniz yüzeyi', '0–200 m: ışıklı su; sürüler, büyük avcılar, sürüklenenler.'),
    'meso': ('Alacakaranlık', '200–1000 m: son ışık; gece yüzeye göç eden sürüler, ışık üreten canlılar.'),
    'bathy': ('Gece yarısı', '1000–4000 m: güneş ışığı yok; yalnız canlıların kendi ışığı.'),
    'abyss': ('Abisal düzlük', '4000–6000 m: çökel düzlükleri, tepeler; yavaş, seyrek yaşam.'),
    'hadal': ('Hendek', '6000 m +: dalma-batma hendekleri; dünyanın en derin canlıları.'),
    'vent': ('Baca, sızıntı, balina leşi', 'Güneşe değil kimyaya dayalı vahalar: sıcak bacalar, metan sızıntıları, batmış balina iskeletleri.'),
    'cave': ('Su altı mağaraları', 'Sualtı karst ve lav tüpü mağaraları; karanlık, dar, durgun.'),
}

ARCH = {
    'school': 'Sürü balığı',
    'pelagic': 'Açık su avcısı',
    'ambush': 'Pusu avcısı',
    'benthic': 'Dip canlısı',
    'cephalopod': 'Kafadanbacaklı',
    'drifter': 'Sürüklenen',
    'crustacean': 'Kabuklu',
    'mammal': 'Deniz memelisi',
    'reptile': 'Deniz sürüngeni',
    'filter': 'Süzerek beslenen dev',
    'sessile': 'Yerleşik',
    'scavenger': 'Leşçil',
    'boss': 'Efsanevi',
}

# id, Turkish name, scientific / English name, zone, metres from, metres to, archetype, fictional, size (S/M/L/XL),
# first batch, behaviour and role.
SPECIES = [
    # Kıyı ve açık deniz yüzeyi
    ('anchovy', 'Hamsi', 'Engraulis encrasicolus', 'epi', 0, 150, 'school', False, 'S', True,
     'Binlerce bireylik sürüler; avcı yaklaşınca dönen bir "yem topu"na sıkışır. Her avcının besini; ağla toplu avlanır.'),
    ('bluefish', 'Lüfer', 'Pomatomus saltatrix', 'epi', 0, 200, 'school', False, 'M', False,
     'Hamsi sürülerine dalan saldırgan av sürüsü; yakalanınca çırpınır, olta misinasını keser.'),
    ('bluefin_tuna', 'Mavi Yüzgeçli Orkinos', 'Thunnus thynnus', 'epi', 0, 500, 'pelagic', False, 'L', True,
     'Çok hızlı, sıcak kanlı göçmen; mevsimle göç eder. Büyük av, çok yemek; küçük teknelere yakalanınca sürükler.'),
    ('swordfish', 'Kılıç Balığı', 'Xiphias gladius', 'epi', 0, 600, 'pelagic', False, 'L', False,
     'Gece yüzeye, gündüz 600 m\'ye iner; kılıcıyla sürüyü yarar. Oltaya takılınca tekneye ve dalgıca saldırabilir.'),
    ('sailfish', 'Yelken Balığı', 'Istiophorus platypterus', 'epi', 0, 200, 'pelagic', False, 'L', False,
     'Yelken yüzgeciyle sardalya sürüsünü sıkıştırır; denizin en hızlı balığı. Sıçrayarak oltadan kurtulmaya çalışır.'),
    ('sunfish', 'Ay Balığı', 'Mola mola', 'epi', 0, 600, 'drifter', False, 'XL', False,
     'Yüzeyde yan yatıp güneşlenir, sonra soğuk suya iner. Zararsız; denizanası yer. Tekneyle çarpışabilir.'),
    ('manta_ray', 'Dev Manta Vatozu', 'Mobula birostris', 'epi', 0, 1000, 'filter', False, 'XL', False,
     'Plankton süzerek süzülür; temizlik istasyonlarını ziyaret eder. Dalgıcın yanında yüzer, ürkütülmezse kaçmaz.'),
    ('whale_shark', 'Balina Köpekbalığı', 'Rhincodon typus', 'epi', 0, 1900, 'filter', False, 'XL', False,
     'Dünyanın en büyük balığı; yavaş, uysal, kril ve hamsi sürülerini izler. Sonarda iz bırakır.'),
    ('great_white', 'Büyük Beyaz Köpekbalığı', 'Carcharodon carcharias', 'epi', 0, 1200, 'pelagic', False, 'XL', True,
     'Tepe avcısı; avına alttan pusuyla vurur. Kan ve yaralı canlılar çeker; kafes ve zıpkınla karşılanır.'),
    ('tiger_shark', 'Kaplan Köpekbalığı', 'Galeocerdo cuvier', 'epi', 0, 350, 'pelagic', False, 'L', False,
     'Her şeyi yer: yüzen eşyaları da yutar (karnından eşya düşebilir). Gece kıyıya yaklaşır.'),
    ('humpback_whale', 'Kambur Balina', 'Megaptera novaeangliae', 'epi', 0, 600, 'mammal', False, 'XL', True,
     'Uzun şarkılar söyler (hidrofonla kilometrelerce duyulur). Kabarcık ağıyla hamsi avlar; nefes almak için yüzeye çıkar.'),
    ('blue_whale', 'Mavi Balina', 'Balaenoptera musculus', 'epi', 0, 500, 'mammal', False, 'XL', False,
     'Yaşamış en büyük hayvan; nadir. Kril sürülerini izler. Ölünce dibe batar ve bir balina leşi ekosistemi kurar.'),
    ('dugong', 'Dugong', 'Dugong dugon', 'kiyi', 0, 20, 'mammal', False, 'L', False,
     'Sıcak sığlarda deniz çayırı otlar; sakin, ürkek. Otladığı çayırı seyreltir.'),
    ('loggerhead', 'İribaş Deniz Kaplumbağası (Caretta)', 'Caretta caretta', 'kiyi', 0, 200, 'reptile', False, 'M', True,
     'Kumsala yumurtlar (yuvası korunur); denizanası ve yengeç yer. Ağa ve çöpe karışırsa boğulabilir.'),
    ('leatherback', 'Deri Sırtlı Kaplumbağa', 'Dermochelys coriacea', 'epi', 0, 1200, 'reptile', False, 'L', False,
     'En büyük kaplumbağa; denizanası sürülerini izleyerek okyanusu aşar, soğuk derin suya dalar.'),
    ('barracuda', 'Barakuda', 'Sphyraena barracuda', 'kiyi', 0, 100, 'ambush', False, 'M', False,
     'Hareketsiz bekler, ani atılır. Parlak eşyalara (elde tutulan metal) saldırır.'),
    ('dusky_grouper', 'Orfoz', 'Epinephelus marginatus', 'kiyi', 0, 300, 'ambush', False, 'L', True,
     'Kaya oyuğunda yaşar; meraklıdır, dalgıcı izler. Yuvasından uzaklaşmaz; yavaş büyür, aşırı avlanırsa azalır.'),
    ('moray', 'Müren', 'Muraena helena', 'kiyi', 0, 80, 'ambush', False, 'M', True,
     'Kaya yarığından başını çıkarıp bekler; yuvasının dibine gelen eli ısırır. Gece avlanır.'),
    ('octopus', 'Ahtapot', 'Octopus vulgaris', 'kiyi', 0, 200, 'cephalopod', False, 'M', True,
     'Renk ve doku değiştirerek kaybolur; kabuklardan yuva yapar, mürekkep püskürtür. Yerdeki eşyaları alıp yuvasına taşır.'),
    ('cuttlefish', 'Mürekkep Balığı', 'Sepia officinalis', 'kiyi', 0, 200, 'cephalopod', False, 'S', True,
     'Derisinde dalga dalga renk oynatıp avını şaşırtır; mürekkep bırakır. Kemiği (sepya) düşürür.'),
    ('parrotfish', 'Papağan Balığı', 'Sparisoma viride', 'kiyi', 0, 50, 'benthic', False, 'M', True,
     'Mercanı kemirip kum olarak bırakır (resif kumu üretir). Geceleri kendi salgıladığı balçık kozasında uyur.'),
    ('lionfish', 'Aslan Balığı', 'Pterois miles', 'kiyi', 0, 175, 'ambush', False, 'S', True,
     'Zehirli dikenler: dokunanı zehirler. İstilacı: resifteki küçük balıkları azaltır; avlanması teşvik edilir.'),
    ('stonefish', 'Taş Balığı', 'Synanceia verrucosa', 'kiyi', 0, 30, 'ambush', False, 'S', False,
     'Tabanda kaya gibi görünür; üstüne basan ağır zehirlenir. Palet ve dalış botu korur.'),
    ('stingray', 'Dikenli Vatoz', 'Dasyatis pastinaca', 'kiyi', 0, 200, 'benthic', False, 'M', True,
     'Kuma gömülü yatar, yalnız gözleri görünür; üstüne gelinirse kuyruk dikeniyle sokar. Kalkınca çökel bulutu bırakır.'),
    ('electric_ray', 'Torpil Balığı', 'Torpedo marmorata', 'kiyi', 0, 370, 'benthic', False, 'M', False,
     'Kuma gömülür; dokunana ve yakındaki metal ekipmana elektrik çarpar.'),
    ('moon_jelly', 'Ay Denizanası', 'Aurelia aurita', 'epi', 0, 200, 'drifter', False, 'S', True,
     'Akıntıyla sürüklenen yoğun kümeler; hafif yakar. Kaplumbağaların ve ay balığının besini.'),
    ('man_o_war', 'Portekiz Savaş Gemisi', 'Physalia physalis', 'epi', 0, 1, 'drifter', False, 'S', True,
     'Yüzeyde gaz kesesiyle rüzgârla sürüklenir (FT\'s Weather rüzgârına uyar); metrelerce uzanan dokunaçları ağır yakar.'),
    ('box_jelly', 'Kutu Denizanası', 'Chironex fleckeri', 'kiyi', 0, 20, 'drifter', False, 'S', False,
     'Sıcak sığlarda neredeyse görünmez; yakması öldürücü olabilir. Islak elbise korur.'),
    ('lions_mane', 'Aslan Yelesi Denizanası', 'Cyanea capillata', 'epi', 0, 200, 'drifter', False, 'L', False,
     'Soğuk sularda; dokunaçları onlarca blok uzanır. Yavaş, ama alanı geniş.'),
    ('sea_snake', 'Sarı Karınlı Deniz Yılanı', 'Hydrophis platurus', 'kiyi', 0, 50, 'reptile', False, 'S', False,
     'Sıcak yüzey sularında sürüklenen döküntü hatlarında bekler; zehirli ama saldırgan değil.'),
    ('king_crab', 'Kırmızı Kral Yengeç', 'Paralithodes camtschaticus', 'epi', 0, 400, 'crustacean', False, 'M', False,
     'Soğuk sularda binlerce bireylik göç kümeleri hâlinde tabanda yürür. Değerli av; kafesle yakalanır.'),
    ('crown_of_thorns', 'Taç Dikeni Denizyıldızı', 'Acanthaster planci', 'kiyi', 0, 30, 'benthic', False, 'S', False,
     'Mercanı yer: üzerinde durduğu mercan blokları zamanla ağarır ve ölür. Zehirli dikenli; resifi korumak için toplanır.'),
    ('cleaner_shrimp', 'Temizlikçi Karides', 'Lysmata amboinensis', 'kiyi', 0, 40, 'crustacean', False, 'S', False,
     'Resifte "temizlik istasyonu" kurar; yanında bekleyen canlılara (dalgıç dahil) yavaş iyileşme verir.'),
    ('turbot', 'Kalkan', 'Scophthalmus maximus', 'kiyi', 0, 100, 'ambush', False, 'M', False,
     'Karadeniz\'in yassı balığı; iki gözü tek yanda, tabanın rengini alır. Dokunulunca çökel kaldırarak kaçar.'),
    ('red_mullet', 'Barbunya', 'Mullus barbatus', 'epi', 15, 300, 'school', False, 'S', False,
     'Bıyıklarıyla çamuru eşeleyerek beslenen küçük sürüler; geçtikleri yerde çökel bulutu kalkar.'),
    ('krill', 'Antarktik Krili', 'Euphausia superba', 'epi', 0, 200, 'school', False, 'S', False,
     'Kilometrelerce süren yoğun bulutlar (sonarda görünür); balinaların ve balina köpekbalığının besini.'),
    # Alacakaranlık
    ('lanternfish', 'Fener Balığı (Miktofid)', 'Myctophum punctatum', 'meso', 300, 1200, 'school', False, 'S', True,
     'Gündüz derinde, gece yüzeye göç eder: sonarda "derin saçılma tabakası" olarak görünür. Işık noktaları parlar.'),
    ('bristlemouth', 'Kıl Ağızlı Balık', 'Cyclothone braueri', 'meso', 200, 1500, 'school', False, 'S', False,
     'Dünyanın en kalabalık omurgalısı; küçük, sönük ışıklı. Alacakaranlık avcılarının temel besini.'),
    ('hatchetfish', 'Balta Balığı', 'Argyropelecus aculeatus', 'meso', 200, 600, 'school', False, 'S', True,
     'Karnındaki ışıkla yukarıdan gelen ışığı taklit edip gölgesini siler; ışık kaynağına göre görünmezleşir.'),
    ('barreleye', 'Namlu Gözlü Balık', 'Macropinna microstoma', 'meso', 600, 800, 'ambush', False, 'S', False,
     'Saydam kafasının içindeki gözlerini döndürerek yukarıya bakar; sifonoforlardan av çalar. Çok nadir görülür.'),
    ('vampire_squid', 'Vampir Mürekkep Balığı', 'Vampyroteuthis infernalis', 'meso', 600, 1200, 'cephalopod', False, 'S', True,
     'Oksijeni az suda süzülür; tehlikede pelerinini ters çevirir ve ışıklı mukus bulutu bırakır (görüşü bir süre bozar).'),
    ('humboldt_squid', 'Humboldt Kalamarı', 'Dosidicus gigas', 'meso', 200, 700, 'cephalopod', False, 'M', True,
     'Sürü hâlinde avlanır; gece yüzeye çıkar, kırmızı-beyaz yanıp söner. Kalabalıksa dalgıca saldırır.'),
    ('opah', 'Ay Balığı Opah', 'Lampris guttatus', 'meso', 50, 500, 'pelagic', False, 'L', False,
     'Tümüyle sıcak kanlı tek balık; soğuk alacakaranlık suyunda hızlı avlanır. Rengârenk, değerli av.'),
    ('oarfish', 'Kurdele Balığı', 'Regalecus glesne', 'meso', 200, 1000, 'drifter', False, 'XL', False,
     'Dikey dalgalanarak süzülür; çok nadir. Halk inancındaki gibi Geology depremlerinden önce yüzeye çıkar.'),
    ('sixgill_shark', 'Altı Solungaçlı Köpekbalığı', 'Hexanchus griseus', 'meso', 200, 1100, 'pelagic', False, 'L', False,
     'Yavaş, iri; gece sığa çıkar. Leşe ve ışığa gelir.'),
    ('goblin_shark', 'Goblin Köpekbalığı', 'Mitsukurina owstoni', 'meso', 270, 1300, 'ambush', False, 'L', False,
     'Çenesini sapan gibi ileri fırlatır: kısa menzilli ani ısırık. Yavaş yüzer, karanlıkta pusuya yatar.'),
    ('cookiecutter', 'Kurabiye Kesici Köpekbalığı', 'Isistius brasiliensis', 'meso', 85, 1000, 'pelagic', False, 'S', False,
     'Büyük canlılardan yuvarlak lokmalar koparır; denizaltı gövdelerine de dişler (küçük gövde hasarı).'),
    ('megamouth', 'Koca Ağızlı Köpekbalığı', 'Megachasma pelagios', 'meso', 120, 1000, 'filter', False, 'XL', False,
     'Işık saçan dudaklarıyla krill çeker; nadir, uysal.'),
    ('siphonophore', 'Dev Sifonofor', 'Praya dubia', 'meso', 700, 1000, 'drifter', False, 'XL', True,
     'Onlarca blok uzunluğunda canlı zincir; ışık saçar, temas edeni yakar. Sonarda uzun bir çizgi olarak görünür.'),
    ('atolla', 'Atolla Denizanası', 'Atolla wyvillei', 'meso', 500, 1500, 'drifter', False, 'S', False,
     '"Hırsız alarmı": dokunulunca dairesel ışık dalgalarıyla çakar, yakındaki büyük avcıları çeker.'),
    ('viperfish', 'Engerek Balığı', 'Chauliodus sloani', 'meso', 200, 1000, 'ambush', False, 'S', False,
     'Ağzına sığmayan sivri dişler; sırt yüzgecindeki ışıkla av çeker. Gece yüzeye göç eder.'),
    ('chimaera', 'Kimera (Tavşan Balığı)', 'Chimaera monstrosa', 'meso', 300, 1000, 'benthic', False, 'M', False,
     'Akdeniz\'in derin yamaç balığı; sırt dikeni zehirli. Tabana yakın süzülür.'),
    ('vomit_shrimp', 'Işık Kusan Karides', 'Acanthephyra purpurea', 'meso', 200, 1500, 'crustacean', False, 'S', False,
     'Saldırıya uğrayınca ışıklı bir bulut kusar ve karanlıkta kaybolur.'),
    # Gece yarısı
    ('anglerfish', 'Kambur Fener Balığı', 'Melanocetus johnsonii', 'bathy', 1000, 4500, 'ambush', False, 'S', True,
     'Başındaki ışıklı yemle avını çeker. Dalgıcın feneriyle karışır: ışığa gelen her şeyi yutmaya çalışır.'),
    ('pelican_eel', 'Pelikan Yılan Balığı', 'Eurypharynx pelecanoides', 'bathy', 500, 3000, 'ambush', False, 'M', False,
     'Dev ağzını ağ gibi açıp sürüyü yutar; kuyruk ucu kırmızı ışık saçar.'),
    ('black_swallower', 'Kara Yutucu', 'Chiasmodon niger', 'bathy', 700, 2700, 'ambush', False, 'S', False,
     'Kendinden büyük avı yutar; midesi şişer, bazen sindiremeyip yüzeye sürüklenir.'),
    ('fangtooth', 'Dişli Balık', 'Anoplogaster cornuta', 'bathy', 500, 5000, 'ambush', False, 'S', False,
     'Boyuna göre en büyük dişler; basınca ve soğuğa dayanıklı, geniş derinlik aralığı.'),
    ('dragonfish', 'Kara Ejder Balığı', 'Idiacanthus atlanticus', 'bathy', 500, 2000, 'ambush', False, 'S', False,
     'Kırmızı ışık saçar: başka canlıların göremediği ışıkla avlanır. Sonar ve fenerden kaçar.'),
    ('dumbo_octopus', 'Dumbo Ahtapotu', 'Grimpoteuthis', 'bathy', 1000, 7000, 'cephalopod', False, 'S', True,
     'Kulak gibi yüzgeçlerle tabana yakın süzülür; uysal. Dalgıcın ışığına yaklaşır.'),
    ('colossal_squid', 'Devasa Kalamar', 'Mesonychoteuthis hamiltoni', 'bathy', 1000, 2200, 'cephalopod', False, 'XL', False,
     'Soğuk güney sularında; döner kancalı kollar. Kaşalotların avı; denizaltı projektörüne saldırabilir.'),
    ('greenland_shark', 'Grönland Köpekbalığı', 'Somniosus microcephalus', 'bathy', 0, 2200, 'scavenger', False, 'XL', False,
     'Yüzyıllarca yaşar; çok yavaş, soğuk sularda leşçil. Eti zehirlidir (işlenmeden yenmez).'),
    ('giant_isopod', 'Dev İzopod', 'Bathynomus giganteus', 'bathy', 170, 2140, 'scavenger', False, 'M', True,
     'Tabanda leşe toplanır; aylarca aç kalabilir. Tehlikede top gibi kıvrılır.'),
    ('headless_chicken', 'Başsız Tavuk Canavarı', 'Enypniastes eximia', 'bathy', 500, 5000, 'drifter', False, 'S', False,
     'Yüzebilen deniz hıyarı; tabandan kalkıp süzülür, dokunulunca ışıklı derisini döker.'),
    ('glowing_octopus', 'Işıldayan Ahtapot', 'Stauroteuthis syrtensis', 'bathy', 700, 2500, 'cephalopod', False, 'S', False,
     'Vantuzları ışık organına dönüşmüş; mavi-yeşil parıldar.'),
    ('hagfish', 'Sümüklü Balık', 'Eptatretus deani', 'bathy', 100, 2700, 'scavenger', False, 'S', True,
     'Leşe gömülür. Saldırıya uğrayınca suyu kaplayan balçık salar: yakındakilerin hareketini ve solungacını tıkar.'),
    ('bigfin_squid', 'Uzun Kollu Kalamar', 'Magnapinna', 'bathy', 1900, 6200, 'cephalopod', False, 'L', False,
     'Dirsekli, ipince kollar onlarca blok sarkar; hareketsiz asılı durur. Çok nadir.'),
    # Abisal
    ('grenadier', 'Abisal Grenadier', 'Coryphaenoides armatus', 'abyss', 2000, 4800, 'scavenger', False, 'M', True,
     'Derin denizin en yaygın balığı; leşi kokusundan bulup toplu gelir. Yemli tuzakla yakalanır.'),
    ('tripod_fish', 'Üç Ayaklı Balık', 'Bathypterois grallator', 'abyss', 800, 4700, 'ambush', False, 'S', False,
     'Yüzgeç ışınları üstünde tabanda dikilir, akıntıya karşı bekler.'),
    ('sea_pig', 'Deniz Domuzu', 'Scotoplanes globosa', 'abyss', 1000, 6000, 'benthic', False, 'S', True,
     'Sürü hâlinde çamur üstünde yürür, çökeli yiyerek ilerler; arkasında iz bırakır.'),
    ('brisingid', 'Sepet Yıldızı', 'Brisingida', 'abyss', 1000, 6000, 'sessile', False, 'S', False,
     'Kaya ve yumrular üstüne tutunup kollarını akıntıya açar.'),
    ('brittle_star', 'Kırılgan Yıldız Kümesi', 'Ophiuroidea', 'abyss', 500, 6000, 'benthic', False, 'S', False,
     'Tabanı kaplayan sayısız kol; dokunulunca kopar ve kaçar.'),
    ('lizardfish', 'Abisal Kertenkele Balığı', 'Bathysaurus ferox', 'abyss', 600, 3500, 'ambush', False, 'M', False,
     'Derinin en yırtıcı pusu balığı; tabanda yatar, yanından geçeni kapar.'),
    ('supergiant_amphipod', 'Dev Amfipod', 'Alicella gigantea', 'abyss', 4800, 7000, 'scavenger', False, 'S', False,
     'Bir karış boyunda karides benzeri leşçil; tuzağa sürüyle gelir.'),
    # Hendek
    ('snailfish', 'Mariana Salyangoz Balığı', 'Pseudoliparis swirei', 'hadal', 6000, 8200, 'benthic', False, 'S', True,
     'Hendeklerin pembe, yarı saydam balığı; yüzeye çıkarılınca dayanamaz (canlı taşınamaz).'),
    ('cusk_eel', 'Hadal Kılçıksız Yılan Balığı', 'Abyssobrotula galatheae', 'hadal', 3000, 8370, 'benthic', False, 'M', False,
     'Bilinen en derin balık; hendek tabanında yavaşça avlanır.'),
    ('hadal_amphipod', 'Hadal Amfipod', 'Hirondellea gigas', 'hadal', 6000, 11000, 'scavenger', False, 'S', False,
     'Hendek tabanında sürüler; leşi dakikalar içinde temizler.'),
    # Baca, sızıntı, balina leşi
    ('tube_worm', 'Dev Tüp Solucanı', 'Riftia pachyptila', 'vent', 1500, 3000, 'sessile', False, 'M', True,
     'Sıcak bacaların çevresinde kümeler; dokunulunca kırmızı solungacını tüpüne çeker. Bakteri ortağıyla kimyadan beslenir.'),
    ('scaly_foot_snail', 'Pullu Ayaklı Salyangoz', 'Chrysomallon squamiferum', 'vent', 2400, 2900, 'benthic', False, 'S', False,
     'Kabuğu ve ayağı demir sülfürle kaplı; toplanınca demir sülfür pulu düşürür.'),
    ('vent_shrimp', 'Baca Karidesi', 'Rimicaris exoculata', 'vent', 1700, 4000, 'crustacean', False, 'S', False,
     'Kara bacaların sıcak akıntısında yoğun sürüler; gözsüz, sırtındaki ışığa duyarlı organla bacayı bulur.'),
    ('pompeii_worm', 'Pompeii Solucanı', 'Alvinella pompejana', 'vent', 2000, 3000, 'sessile', False, 'S', False,
     'Baca duvarındaki tüplerde, en sıcak suya dayanan hayvan.'),
    ('yeti_crab', 'Yeti Yengeci', 'Kiwa hirsuta', 'vent', 2200, 2400, 'crustacean', False, 'S', False,
     'Tüylü kollarında bakteri yetiştirir, kollarını sallayarak "tarla" sular.'),
    ('ice_worm', 'Metan Buzu Solucanı', 'Hesiocaeca methanicola', 'vent', 500, 2000, 'benthic', False, 'S', False,
     'Metan sızıntılarındaki gaz hidratın içinde yaşar; Geology\'nin metan gazıyla birlikte bulunur.'),
    ('zombie_worm', 'Kemik Yiyen Solucan', 'Osedax', 'vent', 30, 4000, 'sessile', False, 'S', False,
     'Balina leşi iskeletlerine kök salar, kemiği eritir; iskelet yıllar içinde kaybolur.'),
    # Mağara
    ('coelacanth', 'Selakant', 'Latimeria chalumnae', 'cave', 150, 700, 'benthic', False, 'L', False,
     'Yaşayan fosil; gündüz sualtı mağaralarında saklanır, gece çıkar. Çok nadir; sonar kaydı değerli.'),
    ('remipede', 'Remiped', 'Xibalbanus tulumensis', 'cave', 0, 40, 'crustacean', False, 'S', False,
     'Su dolu karst mağaralarının kör, zehirli yüzücüsü.'),
    # Kurgusal
    ('lumivore', 'Işık Yutan', 'Lumivorax', 'bathy', 800, 3500, 'ambush', True, 'L', False,
     'Işığa gelir ve onu söndürür: fener, ışık bloğu ve ışıklı canlıları yer. Karanlıkta beklemek en iyi savunma.'),
    ('barojelly', 'Basınç Medüzü', 'Barothrix', 'bathy', 1000, 5000, 'drifter', True, 'M', False,
     'Basınçla şişip söner; yüzeye çıkarılırsa patlar. Kesesinden basınç gövdesi geliştirmesinde kullanılan "baro-jel" çıkar.'),
    ('echo_shoal', 'Yankı Sürüsü', 'Echopiscis', 'meso', 200, 900, 'school', True, 'S', False,
     'Sonar sinyalini taklit eder: iskandilde sahte hedefler oluşturur. Sürü dağılınca kaybolur.'),
    ('ferric_eel', 'Demir Pullu Yılan Balığı', 'Ferroanguilla', 'abyss', 2000, 5000, 'pelagic', True, 'M', False,
     'Mıknatıslı pulları pusulayı ve sonarı yakınında şaşırtır; manganez yumrulu tabanlarda dolaşır.'),
    ('crystal_crab', 'Kristal Kabuklu Yengeç', 'Crystallocancer', 'vent', 1500, 3500, 'crustacean', True, 'M', False,
     'Kabuğunda baca minerallerinden kristal büyütür; dökülen kabuk Geology cevheri (kalkopirit, galen) verir.'),
    ('umbra_ray', 'Gölge Vatozu', 'Umbraraja', 'abyss', 3000, 6000, 'ambush', True, 'XL', False,
     'Tabanı battaniye gibi örter, kıpırdayana dek görünmez; kalkarken karartan çökel bulutu bırakır.'),
    ('watcher', 'Fener Gözcü', 'Vigilophthalmus', 'bathy', 1500, 5000, 'benthic', True, 'S', False,
     'Uzun saplı ışıklı gözüyle dalgıcı izler; zararsız ama ışığı yakındaki avcıları çeker.'),
    ('boneweaver', 'Kemik Dokumacı', 'Ossitextor', 'vent', 1000, 5000, 'crustacean', True, 'M', False,
     'Balina leşlerinde kemiklerden yuva örer; yuvadan kemik ve kemik tozu toplanır.'),
    ('trench_crawler', 'Hendek Sürüngeni', 'Fossorepens', 'hadal', 5500, 11000, 'ambush', True, 'XL', False,
     'Hendek duvarlarındaki yarıklarda yaşayan uzun, halkalı avcı (ara patron): sesle ve titreşimle uyanır.'),
    ('thermocline_wraith', 'Termoklin Hayaleti', 'Thermophasma', 'meso', 150, 400, 'drifter', True, 'XL', False,
     'Yalnız sıcak ve soğuk suyun ayrıldığı katmanda, yarı saydam dev; barışçıl. Onu izlemek sıcaklık katmanını gösterir.'),
    ('methane_beetle', 'Metan Böceği', 'Methanoporcellio', 'vent', 500, 3000, 'crustacean', True, 'S', False,
     'Sızıntılarda metan yiyen izopod; ürkünce metan kabarcıkları bırakır (Geology gazı: ateşe yakın patlar).'),
    ('amberlight_cuttle', 'Kehribar Mürekkep Balığı', 'Sepiolux', 'meso', 200, 800, 'cephalopod', True, 'S', False,
     'Mürekkebi ışıldar. Beslenirse evcilleşir ve dalgıcın yanında ışık kaynağı olarak yüzer.'),
    ('reef_warden', 'Resif Bekçisi', 'Custodiperca', 'kiyi', 0, 60, 'pelagic', True, 'L', False,
     'Resifleri korur: mercan kıran oyuncuya saldırır, resifi koruyanlara karşı sakindir.'),
    ('wreckling', 'Batık Keşişi', 'Naufragopagurus', 'epi', 0, 4000, 'crustacean', True, 'S', False,
     'Batıklardaki kask, fıçı, top namlusunu kabuk olarak taşıyan keşiş yengeci; kabuğundan eşya düşer.'),
    ('storm_eel', 'Fırtına Yılan Balığı', 'Fulguranguilla', 'epi', 0, 50, 'pelagic', True, 'M', False,
     'Yalnız fırtınada yüzeye çıkar (FT\'s Weather); şimşekten yüklenip elektrik çarpar.'),
]

BOSSES = [
    ('kraken', 'Kraken', 'Kuzey efsanesi', 'epi', 0, 2500,
     'Açık okyanusta, altında derin su olan yerlerde. Gemileri kollarıyla sarar ve batırmaya çalışır (Small Ships); kollar tek tek kesilir.'),
    ('megalodon', 'Megalodon', 'Soyu tükenmiş dev köpekbalığı', 'meso', 0, 1500,
     'Nadir; kan ve büyük gürültüyle çağrılır. Dalgıçları ve küçük denizaltıları avlar; kafesi parçalar.'),
    ('leviathan', 'Hendek Leviathanı', 'Tevrat ve İbrani efsanesi', 'hadal', 6000, 11000,
     'Hendek dibinde, yalnız denizaltıyla ulaşılan yerde. Uzun bir yılan; ışığa ve sonara gelir, gövdeyi sıkar.'),
    ('charybdis', 'Karybdis', 'Yunan efsanesi', 'epi', 0, 300,
     'Boğazlarda girdap açan canavar: teknedekileri ve yüzücüleri merkeze çeker. Girdap üç kez nefes alır, arada saldırılır.'),
    ('sea_serpent', 'Deniz Ejderi', 'Denizci efsaneleri', 'epi', 0, 200,
     'Fırtınalı gecelerde yüzeye çıkan dev deniz yılanı (FT\'s Weather); şimşekle güçlenir.'),
    ('siren', 'Derin Sireni', 'Yunan efsanesi', 'cave', 50, 800,
     'Sualtı mağaralarında; şarkısı dalgıcı derine ve mağaranın içine çeker (yön tuşları kayar). Kulak tıkacı ve hidrofon korur.'),
]


def y_of(m):
    """The block height a depth in metres lands at, by DeepWorld.blocks."""
    metres = -m
    if metres >= -300:
        y = 63 + metres / 10
    elif metres >= -4300:
        y = 33 + (metres + 300) / 12.5
    else:
        y = 33 + (-4300 + 300) / 12.5 + (metres + 4300) / 10
    knee, deepest = -480.0, -506.0
    if y < knee:
        import math
        span = knee - deepest
        y = knee - span * (1 - math.exp((y - knee) / span))
    return round(y)


def main():
    assert len({s[0] for s in SPECIES}) == len(SPECIES), 'duplicate id'
    real = [s for s in SPECIES if not s[7]]
    fictional = [s for s in SPECIES if s[7]]
    first = [s for s in SPECIES if s[9]]
    data = {'species': [dict(id=s[0], name=s[1], scientific=s[2], zone=s[3], metres=[s[4], s[5]], y=[y_of(s[4]), y_of(s[5])],
                             archetype=s[6], fictional=s[7], size=s[8], first_batch=s[9], behaviour=s[10]) for s in SPECIES],
            'bosses': [dict(id=b[0], name=b[1], origin=b[2], zone=b[3], metres=[b[4], b[5]], behaviour=b[6]) for b in BOSSES]}
    with open(os.path.join(HERE, 'species.json'), 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=1)

    e = html.escape
    rows = []
    for zone, (title, text) in ZONES.items():
        members = [s for s in SPECIES if s[3] == zone]
        if not members:
            continue
        rows.append(f'<h2>{e(title)} <small>{len(members)} tür</small></h2><p class="lead">{e(text)}</p>')
        rows.append('<table><thead><tr><th>Ad</th><th>Derinlik</th><th>Y</th><th>Tür</th><th>Boy</th><th>Davranış ve oyundaki yeri</th></tr></thead><tbody>')
        for s in members:
            tags = ''
            if s[7]:
                tags += '<span class="tag fic">kurgusal</span>'
            if s[9]:
                tags += '<span class="tag first">ilk parti</span>'
            rows.append(f'<tr><td><b>{e(s[1])}</b>{tags}<br><i>{e(s[2])}</i></td><td class="num">{s[4]}–{s[5]} m</td>'
                        f'<td class="num">{y_of(s[4])} … {y_of(s[5])}</td><td>{e(ARCH[s[6]])}</td><td class="num">{s[8]}</td><td>{e(s[10])}</td></tr>')
        rows.append('</tbody></table>')
    rows.append(f'<h2>Efsanevi canavarlar <small>{len(BOSSES)}</small></h2><p class="lead">Nadir; patron can çubuğu gösterir, '
                'yenilince meydan okuma (başarım) verir. 100 türün dışında sayılır.</p><table><thead><tr><th>Ad</th><th>Nerede</th><th>Karşılaşma</th></tr></thead><tbody>')
    for b in BOSSES:
        rows.append(f'<tr><td><b>{e(b[1])}</b><br><i>{e(b[2])}</i></td><td>{e(ZONES[b[3]][0])}<br>{b[4]}–{b[5]} m</td><td>{e(b[6])}</td></tr>')
    rows.append('</tbody></table>')

    excluded = ('Vanilla: morina, somon, tropik balık (palyaço balığı dahil), balon balığı, mürekkep balığı, ışıltılı mürekkep balığı, yunus, '
                'deniz kaplumbağası, gardiyan, yaşlı gardiyan, aksolotl. Alex\'s Mobs: orka, kaşalot, dev kalamar, taklitçi ahtapot, ıstakoz, '
                'çekiç başlı köpekbalığı, blob balığı, fırfırlı köpekbalığı, tarak denizanası, uçan balık, mantis karidesi, fok, deniz ayısı. '
                'Bunlar yeniden eklenmez; yalnız derinlik ve doğma kuralları bu listedeki bölgelere uyarlanır.')
    zones_count = ' · '.join(f'{ZONES[z][0]} {sum(1 for s in SPECIES if s[3] == z)}' for z in ZONES)
    page = f'''<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Derin Sular Türleri</title><style>
:root{{--bg:#0d1a22;--panel:#13252f;--ink:#d8e6ee;--dim:#7e97a6;--edge:#244252;--cyan:#63c7f2;--amber:#f0c24b}}
body{{margin:0;background:var(--bg);color:var(--ink);font:14px/1.5 system-ui,sans-serif;padding:24px 16px}}
main{{max-width:1180px;margin:auto}}h1{{font-size:26px;margin:0 0 6px}}h2{{margin:34px 0 4px;font-size:19px;border-bottom:1px solid var(--edge);padding-bottom:6px}}
h2 small{{color:var(--dim);font-weight:400;font-size:13px;margin-left:6px}}.lead{{color:var(--dim);margin:2px 0 12px}}
.stats{{display:flex;flex-wrap:wrap;gap:10px;margin:14px 0}}.stat{{background:var(--panel);border:1px solid var(--edge);border-radius:8px;padding:10px 14px}}
.stat b{{display:block;font-size:22px;color:var(--cyan)}}
.wrap{{overflow-x:auto}}table{{border-collapse:collapse;width:100%;background:var(--panel);border:1px solid var(--edge);border-radius:8px}}
th,td{{text-align:left;vertical-align:top;padding:7px 9px;border-bottom:1px solid var(--edge)}}th{{color:var(--dim);font-weight:500;font-size:12px;position:sticky;top:0;background:var(--panel)}}
td i{{color:var(--dim);font-size:12px}}td.num{{white-space:nowrap;font-variant-numeric:tabular-nums}}
.tag{{font-size:11px;border-radius:4px;padding:1px 6px;margin-left:6px;white-space:nowrap}}.fic{{background:#3b2a52;color:#d7bdf5}}.first{{background:#1f4a35;color:#9fe3bd}}
@media (max-width:700px){{th:nth-child(4),td:nth-child(4),th:nth-child(5),td:nth-child(5){{display:none}}}}
</style></head><body><main><h1>FT's Geology: Derin Sular — Tür Listesi</h1>
<p class="lead">Faz 3 öncesi onay için. Görsel yok; her tür onaylanınca model ve dokusu çizilip katalogda sunulacak.
Y değerleri Derin Sular dünyasındaki derinlik eşlemesiyle hesaplandı (sahanlığa kadar 10 m/blok, abisalde 12,5 m/blok).</p>
<div class="stats"><div class="stat"><b>{len(SPECIES)}</b>tür</div><div class="stat"><b>{len(real)}</b>gerçek</div>
<div class="stat"><b>{len(fictional)}</b>kurgusal</div><div class="stat"><b>{len(first)}</b>ilk partide</div><div class="stat"><b>{len(BOSSES)}</b>efsanevi canavar</div></div>
<p class="lead">{e(zones_count)}</p>
<div class="wrap">{''.join(rows)}</div>
<h2>Eklenmeyenler</h2><p class="lead">{e(excluded)}</p>
</main></body></html>'''
    os.makedirs(os.path.join(PROJ, 'catalog'), exist_ok=True)
    with open(os.path.join(PROJ, 'catalog', 'species.html'), 'w', encoding='utf-8') as f:
        f.write(page)
    print(len(SPECIES), 'species,', len(real), 'real,', len(fictional), 'fictional,', len(first), 'first batch,', len(BOSSES), 'bosses')


if __name__ == '__main__':
    main()
