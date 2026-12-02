# FT's Geology: Deep Waters — Plan

Durum: **yalnızca plan**, kod yazılmadı. Kararlar §12'de.

## 1. İncelemede bulunanlar (planın dayandığı gerçekler)

| Konu | Bulgu |
|---|---|
| Platform | Forge 1.20.1 (47.x), Java 17, official mappings. Kardeş proje `FT's Weather` ForgeGradle 6 + Mixin + `libs/` flatDir düzenini kullanıyor; aynısı kullanılacak. |
| Geology sürümü | `fts-geology-0.12.0-beta.1.jar` (libs/ftsgeology-B0121.jar); 0.11.4 S98 ile de test edildi, modId `fts_geology` |
| Dünya | `fts_geology:overworld_tall`: `min_y = -64`, `height = 960` (tavan Y=896). Üreteç `fts_geology:relief`, deniz seviyesi 63, ölçek 10 m/blok. |
| Sonuç | Okyanus tabanı şu an **en fazla Y=-64**'e inebiliyor. Y=-512 için boyut tipi ve noise ayarı değişmek zorunda. |
| Tektonik veri | Geology levha/fay verisini API'den veriyor (`FtsGeologyApi.plates`, `role`, `groundHeight`, `pressureAt`, `protectFromQuakes`). İçeride hendek (TRENCH) ve okyanus sırtı (RIDGE) alanları ve `oceanic_ridge` biyomu var. |
| Su | Geology'nin `sea_water` bloğu / `SeaWater.salty` tuzlu su mantığı ve `keeps_to_water` yapı etiketi var. |
| Gaz | Geology'de 9 gaz, gaz tankı, kompresör, boru sistemi var → dalış tüpü dolumu buna bağlanabilir. |
| Shader | Geology zaten Oculus için mixin'ler (`OculusBlockIdsMixin`, `ShaderWater`) ve DH uyumu (`compat/dh`) içeriyor; aynı yöntem izlenecek. |
| Kurulu shader'lar | Complementary Unbound (+Euphoria), BSL, Bliss, Photon, Solas, Kappa, SEUS PTGI vb. |

## 2. Kimlik

- Ad: **FT's Geology: Deep Waters**, modId `fts_deepwaters`, paket `com.jeladastudios.ftsdeepwaters`
- Zorunlu bağımlılık: `fts_geology`, `geckolib` (canlı modelleri/animasyonları), `curios` (ekipman yuvaları)
- Diller: `tr_tr` + `en_us`. Lisans: GPL-3.0 (Geology ile aynı).

## 3. Dünya oluşumu (Y=-512)

1. Yeni boyut tipi: `min_y = -512`, `height = 1408` (tavan yine 896; 16'nın katı).
2. Yeni noise ayarı: Geology'nin `relief` yoğunluk fonksiyonunu saran `fts_deepwaters:abyss` fonksiyonu.
   - Kıtalar ve kıyı **değişmez** (Y ≥ ~40 aynen geçer).
   - Deniz altı derinlik yeniden eşlenir: kıta sahanlığı (63 → ~0), kıta yamacı (0 → -150), abisal düzlük (-250 … -380), okyanus sırtı (yükselti, -120 … -200), hendek (yalnızca dalma-batma faylarında, **-512'ye kadar**).
   - Hendek/sırt konumu Geology'nin levha verisinden gelir; yani en derin nokta rastgele değil, tektonik olarak doğru yerdedir.
3. Dünya türü: Geology'nin ön ayarının yerine geçen `Deep Waters` ön ayarı (dünya oluşturma ekranında varsayılan).
4. **Yeni dünya gerekir** (min_y değişimi mevcut dünyaları bozar). Eski dünyalarda ekipman/canlı/basınç çalışır, derinlik eklenmez.
5. Su altı mağaraları: sualtı karst mağaraları, mavi delikler (blue hole), lav tüpleri (sırtlarda), hava cepli odalar, hendek duvarı yarıkları.
6. Taban dokusu: derinliğe göre çökel (kum → silt → pelajik çamur → manganez yumruları), sırtta bazalt yastık lav, hidrotermal bacalar (siyah/beyaz bacalar — Geology gazlarıyla bağlı), soğuk sızıntılar, tuzlu su havuzları.

**En büyük teknik risk burası.** Geology'nin kendi sınıflarında -64 varsayımı olabilir (ana kaya, derin karanlık sınırı `DEEP_DARK_TOP=-24`, magma gövdeleri, DH LOD üreteci, ThinAir yükseklikleri). Bu yüzden Faz 0 yalnızca bunu doğrulayan bir prototiptir.

## 4. Basınç ve dalış fizyolojisi

Derinlik = (63 − Y) × 10 m → Y=-512 ≈ 5750 m. Sunucu tarafında oyuncu başına durum (capability):

- **Basınç (ATA)**: derinlikten hesaplanır.
- **Gaz tüketimi**: derinlikle artar (10 m'de 2×, 30 m'de 4× …).
- **Azot yüklenmesi / dekompresyon**: sadeleştirilmiş çok-dokulu model; dalış bilgisayarı NDL, dekompresyon durağı ve çıkış hızını gösterir. Hızlı çıkış → vurgun (hasar, yavaşlama, bulanık görüş).
- **Azot narkozu** (~30 m+ havayla), **oksijen zehirlenmesi** (yüksek pO₂), **barotravma** (kulak eşitleme, nefes tutarak çıkış), **ezilme derinliği** (her giysinin sınırı).
- **Soğuk**: derinlikte sıcaklık düşer → Tough As Nails sıcaklığına bağlanır; giysi yalıtımı.
- **Gaz karışımları**: hava, nitroks, trimiks, helioks; yanlış karışım = yanlış derinlik.
- Yapılandırma: `gerçekçi / dengeli / basit` ön ayarları.

## 5. Ekipman (kademeli ilerleme)

| Kademe | Ekipman | Yaklaşık sınır |
|---|---|---|
| Serbest dalış | maske, şnorkel, palet, ağırlık kemeri | ~30 m (Y≈60) |
| Scuba | ıslak/kuru elbise, BCD, tüp, regülatör, dalış bilgisayarı, derinlik ölçer, pusula | ~60 m; trimiksle ~150 m |
| Rebreather | kapalı devre, soda-kireç kartuşu, kabarcıksız (canlıları ürkütmez) | ~300 m |
| Bakır başlıklı klasik dalgıç | yüzeyden hortumla hava (gemi/iskele kompresörü), kurşun botlar | ~100 m |
| Atmosferik dalgıç zırhı (ADS) | basınçtan tam korur, ağır hareket | ~700 m (Y≈-7) |
| Denizaltı araçları | çok kişilik, yükseltilebilir araçlar (bkz. §13) | ADS sınırının altı, -512'ye kadar |

Yardımcılar: sualtı feneri, su altı scooter'ı (DPV), zıpkın tüfeği, kaldırma balonu, dalış bayrağı, köpekbalığı kafesi, dekompresyon odası (blok), tüp dolum istasyonu (Geology kompresörü/gaz boruları ile).

## 6. Keşif: sonar ve yapılar

- **Cihazlar**: el tipi balık bulucu, gemiye takılan iskandil (derinlik profili), yan taramalı sonar (batık/yapı silueti), aktif ping (canlıları ürkütür/çeker), metal dedektörü, manyetometre, deniz haritası (keşfedilen batimetriyi çizer).
- **Yapılar**: farklı dönemlerden gemi enkazları (kadırga → kalyon → buharlı → modern), gömülü/batık hazine sandıkları, batık uçak ve denizaltı enkazları, batık kent kalıntıları, balina leşi ekosistemi, hendek dibi kalıntıları, terk edilmiş sualtı araştırma istasyonu.
- Yapılar Geology'nin `keeps_to_water` etiketi ve `protectFromQuakes` API'siyle korunur.

## 7. Canlılar (~100) ve davranış

Tek tek 100 ayrı yapay zekâ yerine **arketip tabanlı çerçeve**: sürü balığı, tek gezen pelajik, dip canlısı, pusu avcısı, kafadanbacaklı, denizanası/sürüklenen, kabuklu, deniz memelisi, dev/boss. Her tür veri dosyasıyla tanımlanır: derinlik aralığı, sıcaklık, biyom, gece-gündüz dikey göçü, sürü boyu, beslenme zinciri, ışığa/kabarcığa/sonara tepki.

| Bölge | Y aralığı | Örnek türler |
|---|---|---|
| Kıyı/resif (0–50 m) | 63 … 58 | palyaço balığı çeşitleri, papağan balığı, müren, vatoz, deniz atı, ahtapot, ıstakoz, deniz kaplumbağası türleri |
| Açık deniz üstü (0–200 m) | 63 … 43 | orkinos, kılıç balığı, yelken balığı, uçan balık, manta, köpekbalığı türleri, ay balığı, hamsi/sardalya sürüleri |
| Alacakaranlık (200–1000 m) | 43 … -37 | fener balığı, balta balığı, vampir mürekkep balığı, dev mürekkep balığı, namlu gözlü balık |
| Gece yarısı (1000–4000 m) | -37 … -337 | fener (angler) türleri, yutucu yılan balığı, dumbo ahtapot, dev izopod, ejder balığı |
| Abisal/hadal (4000 m+) | -337 … -512 | salyangoz balığı, amfipod sürüleri, deniz hıyarı, tüp solucanları (bacalarda), yeti yengeci |

Alex's Mobs ve Naturalist'te zaten bulunan türler (orka, balinalar, bazı köpekbalıkları vb.) **yeniden eklenmez**; bunların yalnızca derinlik/doğma kuralları uyumlanır.

**Canavarlar**: kraken (gemilere saldırır), dev sübye, megalodon benzeri dev köpekbalığı, deniz yılanı, hendek leviathanı, derin deniz sürü avcıları. Sonar/ışık/gürültü ile tetiklenme mekanikleri.

## 8. Görsellik ve shader uyumu

- Derinliğe göre ışık sönümü ve renk emilimi (önce kırmızı kaybolur), su sisi rengi/uzaklığı, termoklin bulanıklığı.
- Partiküller: deniz karı, kabarcık sütunları, regülatör kabarcıkları, çökel bulutu, plankton parıltısı, hidrotermal duman, pervane izi.
- Biyolüminesans: ışıyan doku katmanı (emissive).
- **Shader kuralları**: dünya çizimi için özel core shader **kullanılmaz**; yalnızca standart render tipleri ve partikül sayfaları. Sis/renk değişimi vanilla sis olaylarıyla yapılır; shader açıkken çakışan kısım otomatik kapanır ve shader'ın kendi su sisine bırakılır. Blok kimlikleri Oculus `block.properties` eşlemesine eklenir (su, dalgalanan bitki, ışıyan blok). HUD (dalış bilgisayarı, maske çerçevesi) GUI katmanında çizilir, shader'dan etkilenmez.
- Test edilecek paketler: Complementary Unbound, BSL, Bliss, Photon + shader'sız + Distant Horizons.
- Dokular: 16×/32× piksel sanat, Geology'nin paletine uyumlu; modeller GeckoLib.

## 9. Uyumluluk matrisi

| Mod | Yapılacak |
|---|---|
| **Small Ships** | Gemiye iskandil/sonar, dalış merdiveni, hava kompresörü+hortum, vinç (kaldırma/ROV); canavarların gemiye saldırısı; demir atma |
| Create | Bakır dalış başlığı/sırt tankı sığ su ekipmanı sayılır; hortum makarası, tüp dolumu |
| Thin Air | Hava kalitesiyle çakışmama; sualtı hava cepleri ve kapalı istasyonlar |
| Tough As Nails | Su sıcaklığı/hipotermi, giysi yalıtımı, tuzlu su susuzluğu |
| Curios | Maske, tüp, palet, bilgisayar, kemer yuvaları |
| Alex's Mobs, Naturalist | Tür çakışmasını önleme, derinlik kuralları |
| Farmer's/Ocean's Delight, Diet, Food Spoilage, Butchery | Yeni balık ve kabukluların yemek/etiket kayıtları |
| Distant Horizons, Oculus, Embeddium | -64 altı LOD, shader eşlemeleri |
| Flowing Fluids, Water Erosion | Derin okyanusun sonsuz kaynak sayılması, tabanın aşınmaması |
| C2ME, Canary, ModernFix | Çok iş parçacıklı dünya üretiminde güvenli yoğunluk fonksiyonu |
| Sound Physics, AmbientSounds | Sualtı ses boğulması, derinlik ambiyansı, balina/sonar sesleri |
| Jade, JEI | Tüp basıncı/karışım bilgisi, tarifler |
| Voice Chat / Simple Radio | Sualtında boğuk ses, kablolu dalgıç telefonu (isteğe bağlı) |
| FT's Weather ve diğer FT eklentileri | Fırtına/dalga yüzey koşulları dalışı etkiler; çakışma denetimi |
| Enhanced Visuals, ParCool, Better Combat, Carry On, PlayerRevive | Sualtı davranış çakışmalarının denetimi (zıpkın silah sınıfı vb.) |

Tüm uyumluluklar isteğe bağlı (soft dependency); mod yoksa ilgili kod yüklenmez.

## 10. Fazlar

| Faz | İçerik | Bitti sayılır |
|---|---|---|
| 0 | Proje iskeleti + **derinlik prototipi** | Yeni dünyada hendek Y≈-512'ye iniyor, Geology/DH/C2ME çökmüyor |
| 1 | Basınç, gaz, dekompresyon + serbest dalış ve scuba | Dalış bilgisayarıyla tam bir dalış yapılabiliyor |
| 2 | Sualtı görselliği, partiküller, ses, shader testleri | 4 shader paketi + shader'sız görsel doğrulama |
| 3 | Canlı çerçevesi + ilk 25 tür | Bölge/derinlik/davranış verisi çalışıyor |
| 4 | Sonar cihazları, yapılar, hazine, mağaralar | Sonarla batık bulunup yağmalanabiliyor |
| 5 | İleri ekipman, denizaltı araçları, Small Ships entegrasyonu | -512'ye araçla iniliyor |
| 6 | Canavarlar/boss'lar | Gemiye saldırı ve hendek karşılaşması |
| 7 | Kalan ~75 tür (25'lik partiler), diğer uyumluluklar, denge, wiki | Tam sürüm |

## 11. Riskler

1. **-64 altı**: Geology içindeki sabit varsayımlar mixin gerektirebilir; Geology güncellenince kırılabilir. Faz 0'da ölçülür.
2. **Performans**: dünya yüksekliği 960 → 1408 (+%47 bölüm). Okyanus sütunları çoğunlukla su olduğundan etki sınırlı beklenir, ölçülecek.
3. **100 canlının varlık yükü**: her biri model + doku + animasyon. Dokular ve modeller tarafımdan üretilecek; kalite el yapımı sanatçı işinin altında kalabilir, partiler hâlinde gözden geçirme gerekir.
4. **Shader çeşitliliği**: her paket su sisini farklı işler; hedef "bozulmama", her pakette birebir aynı görünüm değil.

## 12. Kararlar (kullanıcı onayı, 2026-11-15)

1. **Yeni dünya zorunluluğu kabul edildi.**
2. **Varsayılan ön ayar: gerçekçi.** Dekompresyon durakları zorunlu, hatalar öldürücü; `dengeli` ve `basit` yapılandırmada kalır.
3. **Derinlik kapısı:** en üst giysi (ADS) ~700 m'de (Y≈-7) biter; altı yalnızca denizaltı aracıyla. Giysiyle sınırı aşmak ezilme hasarı verir.
4. **Kurgusal türler serbest.** Mitolojik canavarlar nadir, boss can barlı, meydan okuma (advancement) kazandıran karşılaşmalardır.
5. **Tüm doku/modeller ve tür listesi bu projede üretilir.** Her parti, onay için görsel katalog olarak sunulur (tür adı, bölge, derinlik, davranış, model önizlemesi, doku).
6. **Ad:** FT's Geology: Deep Waters / `fts_deepwaters`.

## 13. Denizaltı araçları (karar 3'ün ayrıntısı)

Immersive Aircraft'ın yaklaşımı izlenir: çok koltuklu varlık, araç envanteri ve **yükseltme yuvaları**, hasar/onarım, mekanik görünümlü ahşap-bakır-pirinç tasarım dili.

| Araç | Mürettebat | Derinlik (temel → tam yükseltme) | Rol |
|---|---|---|---|
| Dalış çanı | 2 | ~100 m | Gemiden vinçle indirilir (Small Ships), erken oyun |
| Keşif denizaltısı | 2 | 300 m → 1000 m | Hızlı, çevik, sonar ve projektör |
| İşçi denizaltı | 3–4 | 1000 m → 3000 m | Robot kol, kargo, dalgıç kilidi (lock-out) |
| Batiskaf | 2–3 | 3000 m → 5750 m (Y=-512) | Yalnızca dikey iniş için, hendek aracı |
| ROV | 0 (uzaktan) | 2000 m | Kabloyla gemiden/denizaltıdan kumanda |

Yükseltme yuvaları: basınç gövdesi (derinlik sınırı), motor/pervane (hız), batarya veya yakıt, balast sistemi (iniş-çıkış hızı), sonar sınıfı, projektörler, robot kol/örnekleyici, torpido/zıpkın fırlatıcı, kargo, CO₂ temizleyici (içeride kalma süresi), acil balast atma.

Araç fiziği: yüzerlik/balast, gövde bütünlüğü (sınır aşılınca sızıntı → çökme), iç hava ve CO₂, batarya, çarpma ve canavar hasarı, havuz/iskele yanaşması.

**Immersive Aircraft varlıkları:** mod isteğe bağlı bağımlılık olur; kuruluysa parçaları (motor, pervane, gövde, kazan vb.) tariflerde kullanılır. Model/dokularının doğrudan kopyalanması lisansına bağlıdır; uygulamaya başlarken lisans dosyasını denetleyeceğim, uygun değilse aynı tarzda özgün varlık üretirim.

## 14. Katalog süreci

- Her içerik partisi (canlı, ekipman, araç, yapı) için tek sayfalık görsel katalog üretilir ve onaya sunulur.
- Onaylanan kayıtlar oyuna alınır; reddedilenler yeniden tasarlanır.
- İlk katalog Faz 3'ten önce: 100+ türün tam listesi (ad, bölge, derinlik, arketip, gerçek/kurgusal) — görsel üretiminden önce listeyi onaylaman için.

## 15. Faz 0 sonucu (2026-11-15)

Yapılanlar:
- Proje iskeleti (FT's Weather düzeni), `fts_deepwaters:deep_waters` boyut tipi (`min_y=-512`, yükseklik 1408) ve aynı adlı dünya ön ayarı.
- `ReliefGround.blocks` (Geology'nin metreyi bloğa çeviren tek noktası) derin dünyada yeniden eşleniyor: sahanlığa kadar Geology ile aynı (10 m/blok), 300–4300 m arası 12,5 m/blok (abisal düzlük ≈ Y -287), hendekler 10 m/blok, en dipte Y≈-506'ya yumuşak yaklaşma.
- Ana kaya deniz tabanını takip ediyor (tabanın 40 blok altı); kara altında Y=-64'te kalıyor. Vanilla `bedrock_floor` kuralı derin dünyada devre dışı.
- Geology'nin "dünyanın dibi"ne göre yerleştirdiği cevher, petrol, kaynak, gayzer vb. özellikleri derin dünyada Y=-64'ü taban sayıyor (mixin eklentisiyle bayt kodu düzeyinde).

Ölçümler (tohum 42, başsız sunucu sondası):
- 160 000 blok yarıçapta denizin %2'si 4300 m'den, %0,09'u 5500 m'den derin; en derin nokta 6338 m → **taban Y=-488**.
- Hendek sütunu: su 62…-488, altında kaya, en altta ana kaya. Y=-64 altında hava yok.
- Kara sütunu: Geology katmanları değişmeden, cevherler Y=-63'e kadar.
- Parça üretimi derin hendekte 9 parça ≈ 2–5 sn (komşularıyla, ilk yükleme).

Doğrulanmayanlar: istemci (dünya oluşturma ekranı, çizim, Distant Horizons, Oculus), paketteki diğer modlarla birlikte çalışma (C2ME, Create vb.), performansın kalıcı oyunda ölçümü.

Derleme notu: Gradle 8.10 sistemin Java 27'siyle ve Minecraft'ın Java 17 çalışma zamanıyla açılmıyor; `JAVA_HOME=/usr/lib/jvm/java-21-openjdk` ile çalışıyor (araç zinciri yine Java 17 hedefliyor).

## 16. Faz 0 düzeltmeleri ve Faz 1 (2026-11-15)

Faz 0 düzeltmeleri (kullanıcı geri bildirimi: taban fazla düz, yalnızca kayrak taşı; anıt sütunları 500 blok):
- `SeafloorRelief`: Geology'nin metre değerine abisal tepeler (yönlü sırtlar + fay basamakları + tümsekler), kıta yamacında kanyonlar, deniz dağları ve guyotlar eklenir. Ölçüm: 4200 m düzlükte 48×48 blokta 33 blok yükselti farkı (önce 5).
- `SeafloorPainter`: derinliğe göre çökel (karasal çamur, kalkerli/silisli balçık, kırmızı kil, yumrulu kil, hadal çamur, kanyonlarda çakıl); dik yerlerde yastık bazalt; altında okyanus kabuğu (yastık bazalt → dayk bazaltı → Geology gabrosu).
- Işıksız tabanda (Y<33) yosun, deniz çayırı, mercan, deniz hıyarı oluşmaz.
- Okyanus anıtı: yalnızca tabanı Y≥8 olan yerde kurulur; bacakları en çok 40 blok. Mevcut dünyadaki uzun sütunlar değişmez (yalnızca yeni parçalar).

Faz 1:
- Bühlmann ZH-L16C (N₂+He, 16 doku), GF 30/85; duraksız süre, durak planı, toplam çıkış süresi. Yayımlanmış değerlerle kıyas: hava 30 m 16 dk / 40 m 8 dk (GF100) ✓.
- Vurgun: M-değeri aşımı ve 10 sn ortalamalı çıkış hızı > 18 m/dk kabarcık biriktirir; 1/3/6 eşiklerinde artan belirtiler. Sınama: 40 m × 25 dk havayla doğrudan çıkış → ağır vurgun; 9 m/dk ve duraklarla çıkış → vurgun yok.
- Azot narkozu (eşdeğer narkotik derinlik 30/50/70/100 m), oksijen toksisitesi (NOAA CNS saati, pO₂>1,6 konvülsiyon), hipoksi (pO₂<0,16), su sıcaklığı ve üşüme, rakıma göre yüzey basıncı.
- Ekipman: maske+şnorkel, palet, ıslak elbise, scuba seti (12 L), çift tüp (2×12 L), derinlik ölçer, dalış bilgisayarı, FE ile çalışan hava kompresörü. Yaratıcı sekmede Hava / EAN32 / Tx 18/45 dolu tüpler.
- HUD, maske çerçevesi, maskesiz bulanık su altı görüşü, narkozda görüş salınımı. Ekipman 3B modeli (maske, şnorkel, tüpler, paletler).
- Görsel katalog: `catalog/index.html`; dokular `tools/*.py` ile üretilir.

Doğrulanmayanlar: istemcide görünüm (model, HUD, sis, maske), kompresörün FE kablolarıyla çalışması, paketteki diğer modlarla birlikte çalışma.
Ertelenen: Curios yuvaları, nitroks/trimiks karıştırma istasyonu, BCD/yüzerlik, barotravma, dekompresyon odası, Tough As Nails sıcaklık entegrasyonu.

## 17. Faz 2: sualtı görselliği ve ses (2026-11-16)

- Derinliğe göre su rengi: kırmızı ilk metrelerde, yeşil ~50 m'de, mavi ~200 m'de söner (açık okyanus zayıflama katsayıları); su turkuazdan maviye, sonra karanlığa döner. Shader paketi açıkken devre dışı (Oculus API ile algılanır), suyu paket çizer.
- Partiküller (shader paketlerinin ortak çizdiği yarı saydam tabaka): deniz karı (derinlikle yoğunlaşır), soluk verirken regülatör kabarcıkları (yükseldikçe basınçla büyür, yüzeyde patlar), çökelli tabanda hareketle kalkan çökel bulutu (tabanın renginde, paletle daha çok), gece sığ suda hareketle ışıyan plankton (kendi ışığıyla).
- Sesler: sentezlenmiş regülatör nefes alma (tıslama + valf tıkı) ve verme (kabarcık patlamaları), 3'er çeşitleme, `tools/sounds.py`. Diğer dalgıçların soluğu konumlu duyulur.
- Düzeltmeler: ıslak elbise kolları ve deri katmanının üstünde çiziliyor; gösterge paneli genişliği içeriğe göre; CNS taşması; ışınlanmada çıkış hızı cezası yok; duraksız süre bittiğinde 3 m güvenlik durağı.
- Doğrulama: geliştirme istemcisinde otomatik ekran görüntüsü düzeneği (`debug/ClientShots`, `DEEPWATERS_SHOTS`); ekipman modeli, panel, su rengi ve dört partikül türü görüldü.

Doğrulanmayanlar: shader paketleriyle görünüm (geliştirme ortamında Oculus çalışmıyor; asıl instance'ta denenmeli), Sound Physics ile ses, gerçek oynanışta çökel bulutu ve planktonun yoğunluğu.

## 18. Faz 3: canlı çerçevesi ve ilk parti (2026-11-16)

Tür listesi (100 tür, 6 efsanevi canavar) onaylandı: `catalog/species.html`, veri `tools/species.py` / `tools/species.json`.

Çerçeve:
- Her tür tek bir tanımdan üretilir (`tools/creatures.py`): GeckoLib modeli (`geo/entity/*.geo.json`, Blockbench ile açılır), Molang ile yüzme/bekleme/saldırı/çekilme animasyonları, modelin 3B biçiminden boyanan doku (sırt koyu, karın açık; desenler kesitler arasında kesintisiz), ışık organları için ışıma maskesi, davranış verisi (`fts_deepwaters/creatures.json`).
- Gövde planları: balık, köpekbalığı, balina, yılan balığı, vatoz, kaplumbağa, ahtapot, dumbo, kalamar/mürekkep balığı, denizanası, Portekiz savaş gemisi, sifonofor, deniz domuzu, izopod, tüp solucanı. Yüzgeçler kademeli üçgenler.
- Java: tek `SeaCreature` sınıfı + veri; kendi yüzme kontrolü (yol bulmadan, boyuna göre dönüş hızı); hedefler: derinlik bandına dönüş, sürü (ayrılma/hizalanma/birlik + avcıdan kaçış), gezinme, av/saldırı, pusu, leşçillik (yemle çekilir), taban yürüyüşü, nefes için yüzeye çıkma.
- Yetenekler: mürekkep, ışıklı bulut, balçık, yakma/zehir (ıslak elbise azaltır), eşya çalma, kum bırakma, balina şarkısı, ışıklı yem, merak, top olma, tüp çekme, gece göçü, basınca dayanıksızlık.
- Doğma: kendi kategorileri (deniz 12, sürü 28), biyom değiştiricileri, derinlik bandı + taban/yüzey/baca kuralları. Düşenler: balık fileto/biftek, kalamar, mürekkep; pişirme tarifleri.
- Araçlar: `tools/render.py` (modelleri oyunsuz çizer), `tools/creature_catalog.py`, `debug/CreatureProbe` (sunucuda 30 sn davranış ölçümü), `debug/ClientShots` akvaryum portreleri.

Ölçüm (sunucu, 30 sn): 27 türün tümü kendi bandında; sürüler bir arada (hamsi en yakın komşu 2,7 blok); Humboldt kalamarları fener ve balta balıklarını avladı; yuvalı ve pusucu türler yerinde.

Doğrulanmayanlar: doğal doğmanın gerçek oyunda yoğunluğu ve dağılımı, shader paketleriyle canlıların görünümü, animasyonların oyunda göze uyumu (portreler dinlenme duruşu), aynı anda çok sayıda canlıyla performans.

## 19. Faz 4: keşif — sonar, batıklar, hazine, mağaralar (2026-11-16)

Sonar:
- Balık bulucu (eldeyken, tekneden de): altındaki su sütunu kayan ekranda; taban ve balık yankıları. İstemcide hesaplanır.
- Yan taramalı sonar (kullan, 3 sn bekleme): öndeki 96×64 blok taban sunucuda gölgelendirilip görüntü olarak gelir; batık, kemik, çömlek, metal parlak; büyük canlılar leke. Ping sürüleri ürkütür, meraklıları çeker.
- Metal dedektörü: 8 blok içinde sandık, metal, gömülü buluntu; bip sıklaşır.
- Sentez sesler (ping, bip), tarifler, simgeler.

Yapılar (yordamsal, rastgele yön, yana yatma, gömülme, kırılma, döneme göre çürüme):
- Antik kadırga (şelf): amfora yükü, çevresinde fırçalanabilir antik buluntular.
- Kalyon (yamaç): kaptan köşkü + ambar sandıkları, toplar, devrik direk.
- Buharlı gemi (2500 m'ye kadar): paslı levhalar, lumbuzlar, köprü, baca, kazan.
- Balina leşi (abisal): iskelet, kararmış çamur, kalıcı leşçiller.
- Batık hazine, mavi delik (sarkıtlı, dibi oksijensiz çamur), su altı mağarası (hava cepli oda, bazen kayıp dalgıç ekipmanı).
- Ganimet tabloları: eski/antik sikkeler, haritalar, altın, zümrüt, büyülü kitap, eski dalış ekipmanı.

Sayım (yeni dünya, 1728 parça, şelf + yamaç + abis): kadırga 4, kalyon 8, buharlı gemi 5, balina leşi 8, hazine 4, mavi delik 1, mağara 12.

Düzeltme: Geology 2500 m'den derin tabana kıtasallık -1,05 veriyordu; bu vanilla'da mantar adası sınırı, abis mantar adası biyomu çıkıyordu. Derin dünyada -1,0'a çekildi: abis artık okyanus biyomu; derin canlılar ve yapılar orada doğabiliyor (önceki sürümde abiste derin canlı doğmazdı).

Doğrulanmayanlar: sonar ve yapıların shader paketleriyle görünümü, Small Ships üzerinden balık bulucu (kod tekneden çalışacak şekilde ama gemi üstünde denenmedi), ganimetlerin denge açısından değerlendirilmesi.

## 20. Faz 5: denizaltılar, dalış çanı, atmosferik zırh (2026-11-16)

- Üç denizaltı (tek varlık sınıfı, tür tablosu): keşif (2 kişi, 300→1000 m), işçi (4 kişi, 1000→3000 m, 18 yuvalı ambar, robot kol), batiskaf (3 kişi, 3000→7000 m). Tekne gibi sürülür (W/S/A/D), Boşluk yukarı / C aşağı (balast), L projektör, R kol, V sonar ping; Shift+sağ tık veya envanter tuşu parça ekranı.
- Kabin yüzey basıncında: içeridekiler basınç fizyolojisinden muaf, hava verilir; CO₂ su altında birikir (temizleyici yavaşlatır). Sınır aşılınca gövde zorlanır, %40 altında sızıntı, 0'da çöküş (mürettebat ölür, parçaların bir kısmı düşer).
- Parça yuvaları: 2 gövde (basınç plakası +600, derin plaka +2200, IA gövde takviyesi +450), tahrik (elektrikli itici; IA motoru/eko motor/pervaneler), 2 akü (akü paketi; IA çelik kazan), sonar (balık bulucu/yan tarama), projektör (önde hareketli ışık blokları, shader uyumlu), CO₂ temizleyici. IA kuruluyken tarifler IA parçalarını kullanır (koşullu tarif).
- Denizaltı rıhtımı: FE alır, 3 blok içindeki denizaltıyı şarj eder ve onarır.
- Dalış çanı: Small Ships gemisinden (gemiyle birlikte gider) ya da rıhtımdan; halat 180 m; açık altlı ıslak çan — hava verir, basınç kuralları geçerli.
- Atmosferik dalış zırhı: içeride yüzey basıncı, geri solutucu (kompresörde dolar), ağır (yavaş, batar, zıplayınca itici), 700 m'nin altında eklemler zorlanır.
- Sınama (sunucu): 300 m'lik denizaltı 1450 m'de 2 sn'de çöktü, mürettebat düştü; iki derin plakalı batiskaf aynı derinlikte sağlam; rıhtım 90 000 FE şarj etti, gövdeyi %100'e onardı. İstemci: sürüş, parça ekranı, abiste batiskaf, rıhtımdan çan, zırh görüntülendi.

Doğrulanmayanlar: Small Ships gemisine bağlı çan (geliştirme ortamında Small Ships yok), zırhın derinlik hasarı (sahte oyuncu hasar almaz; kod yolu yazıldı), IA parçalarıyla tarifler (IA geliştirme ortamında yok), çok oyunculu sürüş eşzamanlaması.
Ertelenen: ROV, nitroks/trimiks karıştırma (Geology gazlarıyla), dekompresyon odası, torpido/zıpkın (Faz 6 canavarlarıyla).

## 21. Faz 6: efsanevi canavarlar, silahlar, ganimetler (2026-11-16)

- Yedi patron (`boss/`): `BossCreature` (SeaCreature gövdesi + can çubuğu 64 blok, 3 evre, kaybolmaz, 2 dk yalnız kalınca gider, boğulma/duvar/düşme hasarı yok, gömülünce kendini iter) ve her birine `BossBrain`:
  - Kraken: tekne altından yükselir, gövde yırtar (küçük tekne kırılır, oyuncu denize), kol savurma, yakalayıp gagaya çekme (hasarla bırakır), evre geçişinde mürekkep + dalış + iyileşme.
  - Megalodon: daire → düz hücum (denizaltıya 1,6×), evreyle daireler daralır.
  - Leviathan: denizaltıya sarılıp sıkar (25 hasarla çözülür, 12 sn bekleme), atılma, kükreme (karanlık + yavaşlık); sıradan silaha %40, zıpkın/torpido/patlama tam.
  - Kharybdis: sabit girdap döngüsü — çek (tekneler, Small Ships, eşya), öğüt, püskür, açık bekle (yalnız bu evrede ×1,5; diğerlerinde ×0,25).
  - Deniz yılanı: fırtınada yüzey, su jeti (güverteden düşürür), dalıp altından fırlama, yıldırım şarjı.
  - Siren: mağarada şarkı (çekme, baş dönmesi, tekneden indirme); kulak tıkacı ve denizaltı korur; vurulunca kaçar.
  - Çukur sürüngeni (ara patron): ışık/kıpırtıyla uyanır, tabanda koşar, çeneyle yavaşlatır.
- Doğma (`BossSpawner`): 10 sn'de bir, oyuncu başına koşullar (taban derinliği, fırtına, mağara tavanı, denizaltı + ping/ışık, yaralı dalgıç) ve şans; oyuncu başına 45 dk bekleme, 256 blokta tek patron, eylem çubuğunda uğursuz işaret. Ayar: `bosses.naturalBosses`, `bossChance`, `bossCooldownMinutes`.
- Silahlar: zıpkın tüfeği + zıpkın (su direnci düşük ok), torpido (denizaltı T tuşu, 1500 FE, patlar), balmumu kulak tıkacı (Tıkalı Kulaklar etkisi, 10 dk).
- Ganimetler (destansı, ateşe dayanıklı): kraken gagası, megalodon dişi, leviathan pulu (+3000 m gövde plakası), Kharybdis incisi, fırtına pulu, siren kabuğu, sürüngen çenesi — her biri bir tarife girer.
- Başarımlar: "Burada Canavarlar Var" kökü, her patron için meydan okuma, hepsi için "Yedi Denizin Hakimi".
- Denizaltı/çan HUD'u patron çubuklarının altına iner. Siren şarkısı sentez (tools/bosses.py).
- Sınama (sunucu, sahte oyuncular): yedi patron hedefini buldu ve vurdu (kraken ve yılan tekneyi kırıp oyuncuyu suya düşürdü, leviathan batiskafı ~25 sn'de çökertti, sürüngen ışıkla uyanıp gövdeyi aşındırdı, Kharybdis çevresindeki balıkları öğüttü); hasar kapıları (Kharybdis 2,5/10, leviathan 4/10); ölümde ganimetler düştü; doğurucu yedisini de oyuncunun yanına yerleştirdi. İstemci: yedi sahnede can çubukları görüntülendi.

Doğrulanmayanlar: tekne/gemi çekimi gerçek istemcide (sunucuda oyuncu teknesi istemci tarafından sürülür; sahte oyuncuyla denenemez), Small Ships gemilerine hasar ve çekim, doğal doğma sıklığının oyunda dengesi, çok oyunculu can çubuğu, başarımların tetiklenmesi (kod/JSON yazıldı, gerçek oyuncu öldürmesiyle denenmedi), shader'larla görünüm.
Faz 7'ye kalan: kalan ~73 tür, diğer uyumluluklar, denge.

## 22. Oynanış düzeltmeleri ve inceleme (2026-11-17 … 2026-11-28)

- Çöküşler: canlı verisi önbelleği iş parçacığı güvenli; tür atanmadan sorulan hava kapasitesi güvenli.
- Dünya: Geology'nin volkanik adaları derin tabana iniyor (OceanColumn.seabed 200 → 1100 blok); okyanus tabanının altı Geology kayaç sistemi ya da okyanus kabuğu dizisi (tortul kayaç, yastık bazalt, dayk, gabro, peridotit); ince ve değişken çökel örtüsü.
- Işık: su altında derinlikle sönen alacakaranlık ışığı (1 km'de biter); sis daha yavaş kararır.
- Fizyoloji: vücut derinliği = harita derinliği × bodyDepthScale (0,2): havayla ~28 blok; dalış bilgisayarı ikisini de gösterir; oksijen uyarıları.
- Kompresör: fırın gibi ekran, yakıt ya da FE, 8 sn'de dolum; nitroks/trimiks (oksijen/helyum kartuşu, 100 bar/kartuş), boşaltma.
- Denizaltı: tüketim tam hızda ~15 dk/şarj; rıhtımda yakıt jeneratörü; birinci şahısta gövde gizli, üçüncü şahısta kamera geride.
- Sert zırh: 300 m, iki derin plakayla 700 m.
- İlerleme: Derin Sular başarım ağacı (19 adım, canavarlar altında), Dalgıç El Kitabı, derin olmayan dünya uyarısı.
- Canavarlar: gövde boyu vuruş parçaları; başarımlar savaşan herkese.
- Uyumluluk: Flowing Fluids okyanusları sonsuz (yalnız bellekte); yeni sunucu ve Dünya Oluştur ekranı varsayılan Derin Sular; Geology sürüm aralığı [0.11.4,0.13) (0.11.4 S98 ve 0.12.0-beta.1 ile test edildi).
- Diğer: sikkeler gerçek eşya ve köylü takası, kraken gagası → torpido, fırtına pulu → üç dişli büyüsü, deko varsayılanı 3, logo, altyazı.
- Açık: Faz 7 türleri, eski bölgeler, paket içi uyumluluk kontrolleri (Small Ships, IA, çok oyunculu, FF).

## 23. Faz 7: kalan türler (2026-11-28)

- 72 yeni tür (toplam 99 + 7 canavar), tools/more_species.py: yeni gövde planları yengeç, karides/amfipod, deniz yıldızı/kırılgan yıldız, salyangoz; ekler (kılıç, goblin burnu, namlu gözlü kubbe, sivri dişler, pelikan çenesi, üç ayak, bıyık).
- Yeni yetenek: elektrik (torpil balığı, fırtına yılan balığı); deniz canlıları duvara gömülünce boğulmaz, yukarı çıkar.
- Ganimet: demir parçası, ametist, kemik, kemik tozu; doğma ağırlıkları sürüler sık, devler nadir.
- Sınama: 106 tür sunucuda 30 sn: sürüler gezdi ve avlandı, pusu avcıları bekledi, yanlış derinlikte bırakılan salyangoz balıkları basınçtan öldü (beklenen).
- Açık: doğal doğma yoğunluğunun oyunda dengesi, yeni modellerin oyun içi görünümü.
