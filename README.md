# TrainerAsistantMobile — Android

AI Fitness Coach'un Android uygulaması. Kamerayla tekrar sayar, form hatası tespit
eder, Türkçe sesli koçluk verir.

Ana repo (ADR'ler, backend, dokümantasyon): `../TrainerAsistant`

Paket: `com.bitirmeprojesi.trainerasistantmobile`

---

## Ekranlar

Hacim tasarımı, `firebase` dalı: veriler Firestore'dan, giriş Firebase Auth
(e-posta ve Google), reklamlar AdMob. Görüntüler gerçek cihazdan (Samsung,
Android 14) alındı; kullanıcı adı sansürlendi.

| Bugün | Program | Antrenman |
|---|---|---|
| <img src="screenshots/firebase/01-bugun.png" width="230"> | <img src="screenshots/firebase/02-program.png" width="230"> | <img src="screenshots/firebase/03-antrenman.png" width="230"> |
| Günlük hedef, günün planı, seri, su ve uyku. İlerleme **kayıtlardan türetiliyor**, "tamamlandı" saklanmıyor. | Gün şeridi ve seçili günün planı; egzersiz seçili güne eklenir. | Egzersiz seçimi, gerekli kamera açısı ve ekipman. |

| İlerleme | Sosyal | Kurulum |
|---|---|---|
| <img src="screenshots/firebase/04-ilerleme.png" width="230"> | <img src="screenshots/firebase/05-sosyal.png" width="230"> | <img src="screenshots/firebase/06-kurulum.png" width="230"> |
| Haftalık tekrar, temiz oran, seri ve en sık form hatası. Altta AdMob banner'ı (test cihazı). | İlk girişte kullanıcı adı seçimi; sonrası akış, arkadaşlar, skor tablosu. | Kamera açılmadan önce telefonun konumu; kurulum doğrulanmadan sayım başlamaz. |

> **Kamera ekranı burada yok.** Canlı oturum (iskelet çizimi, tekrar sayacı, faz
> rozeti, form uyarısı) ancak kamera bir insanı görürken anlamlı; boş bir odanın
> görüntüsü hiçbir şey anlatmaz.

---

## Modül ayrımı

```
:app    Android'e bağlı her şey — CameraX, ML Kit, Compose, Room yok, Retrofit, TTS
  │
  └── :core   SAF JVM. Android bağımlılığı YOK.
              pose matematiği · feature · FSM · form kuralları · oturum akışı
```

**Neden ikiye ayrıldı** (ADR 0008):
analiz mantığı `:core`'da olduğu için **emülatörsüz, saniyeler içinde** test
edilebiliyor. Kayıtlı pose dizileri (`.poserec`) üzerinde tüm oturum akışı
koşturulabiliyor. `:app` yalnızca çiziyor ve bağlıyor — karar vermiyor.

### `:core` paketleri

| Paket | Sorumluluk |
|---|---|
| `pose/` | Landmark matematiği, normalization, One-Euro smoothing, rep FSM, form kuralları, setup validator |
| `ml/` | Faz sınıflandırıcı arayüzü, feature vektörü, dataset CSV, zayıf denetimli etiketleyici |
| `session/` | `WorkoutSession` — boru hattının tamamını yürüten orkestratör; pose kaydı; tekrar oynatma tamponu |
| `workout/` | Tekrar → set → oturum toplama, dinlenme durumu |
| `feedback/` | Ne zaman ne söyleneceğine karar veren motor (öncelik, cooldown) |
| `progress/` | İlerleme istatistikleri, kişisel rekorlar, uyku–antrenman ilişkisi |
| `health/` | MET tabanlı kalori tahmini, VKİ, profil |
| `perf/` | Kare bütçesi ölçümü |

### `:app` paketleri

| Paket | Sorumluluk |
|---|---|
| `camera/` | CameraX bağlama, oturum arayüzü (HUD), set özeti, tekrar oynatıcı |
| `pose/` | İskelet çizimi (`PoseOverlay`) |
| `ui/` | Compose ekranları — anasayfa, takvim, antrenmanlar, istatistik, ayarlar, giriş akışı |
| `data/` | Retrofit API'leri, repository'ler, DataStore token saklama |
| `voice/` | TextToSpeech sarmalayıcısı, cue → metin eşlemesi |
| `ml/` | TFLite faz sınıflandırıcı |
| `recording/` | Geliştirici modu `.poserec` kaydı (dataset üretimi) |
| `dataset/` | Kayıttan CSV üretimi |

---

## Kurulum

```bash
# Backend'in ayakta olması gerekiyor
cd ../TrainerAsistant/services && docker compose up -d

cd ../../TrainerAsistantMobile
./gradlew :app:installDebug
```

### Sunucu adresi

**Gerçek cihazda `localhost` çalışmaz** — telefon kendi localhost'una bakar.
Geliştirme PC'sinin LAN IP'si gerekiyor ve telefon aynı Wi-Fi ağında olmalı.

Adres **iki yerde** tanımlı ve ikisi de elle güncelleniyor:

| Dosya | Ne için |
|---|---|
| `app/build.gradle.kts` → `API_BASE_URL` | `BuildConfig.API_BASE_URL` olarak okunuyor |
| `app/src/main/res/xml/network_security_config.xml` | Android 9+ düz HTTP'yi engeller; bu adrese istisna tanır |

```kotlin
// app/build.gradle.kts
buildConfigField("String", "API_BASE_URL", "\"http://192.168.1.22:8080/\"")
```

```xml
<!-- network_security_config.xml -->
<domain includeSubdomains="false">192.168.1.22</domain>
```

Ağ değişirse ya da yönlendirici PC'ye yeni bir IP verirse **ikisi birden**
güncellenmeli. Emülatör için `10.0.2.2` zaten tanımlı.

USB alternatifi (ağdan bağımsız):

```bash
adb reverse tcp:8080 tcp:8080   # sonra adres http://127.0.0.1:8080/
```

> **Bilinen pürüz.** Adres depoya sabit kodlu giriyor: klonlayan kişi kendi ağına
> göre iki dosyayı da düzeltmek zorunda. `local.properties`'ten okunsaydı
> (gitignore'da olduğu için) makineye özel kalırdı. TLS de yok — servisler
> dağıtıldığında eklenecek.

---

## Test

```bash
./gradlew :core:test          # ~30 test dosyası, emülatör gerekmez
./gradlew :app:test
```

`:core` testleri gerçek pose kayıtları üzerinde koşuyor. Bazıları kayıt klasörü
verilmezse kendini atlar:

```bash
# Faz sınıflandırıcı parity testi (Kotlin ↔ Python aynı sonucu vermeli)
./gradlew :core:test --tests "*ParityTest*"

# Kayıtlı oturumu baştan sona oynat
./gradlew :core:test --tests "*ReplayToolTest*" -Dposerec.dir=<klasör>

# Form eşiği ölçüm aracı
./gradlew :core:test --tests "*FormThresholdMeasureTest*" -Dposerec.dir=<klasör>
```

Eşik ölçüm yöntemi ayrı bir belgede ve bu depoda değil. Özeti: `*_correct` /
`*_wrong` klasörlerindeki kayıtlar okunuyor, her eşik için aday değerler
**süpürülüyor** ve ayrım (yakalama − yanlış alarm) basılıyor. Üretim kodu
değişmiyor — analizörlerin iç ölçümlerini dışarı açmak yerine eşiğin kendisi
süpürülüyor.

---

## Analiz boru hattı

Sıra bağlayıcı — ADR 0004:

```
ham kare (ML Kit)
   ↓ One-Euro smoothing
   ↓ normalization  (kalça merkezli origin + gövde uzunluğuyla ölçekleme)
   ↓ feature çıkarımı  (egzersize özel)
   ↓ setup validator  ── uygun değilse SAYIM DURUR
   ↓ faz sinyali  (TFLite modeli, ya da kural yolunda kişisel kalibrasyon)
   ↓ rep FSM  (deterministik + histerezis)
   ↓ tekrar bitti → form kuralları → FeedbackEngine → TTS
```

### Değişmez kurallar

- **`z` kullanılmaz** — ML Kit'in `z` değeri metrik derinlik değil
- **`inFrameLikelihood < 0.5` → feature `null`** — tahmin edilmez, varsayılan atanmaz
- **Rep sayma asla ML değil** — model yalnızca *faz* söyler, sayımı FSM yapar
- **Feature matematiği Kotlin ve Python'da birebir aynı** — formüllerin ve test
  vektörlerinin tek doğruluk kaynağı ayrı bir belgede tutuluyor (bu depoda değil).
  Değişiklik iki tarafta birden yapılır; parity testi bunun otomatik kanıtı.

---

## Yeni egzersiz eklemek

Motor genel; egzersize özel her şey `ExerciseProfile` içinde toplanıyor:

```kotlin
val SQUAT = ExerciseProfile(
    exerciseId = WorkoutRecord.SQUAT,
    setupConfig = SetupConfig.SQUAT,     // kurulum kapısı
    fsmConfig = RepFsmConfig.SQUAT,      // eşikler + histerezis
    analyzer = { SquatFeatureExtractor() },
)
```

Sıra: spec yaz (`docs/computer-vision/`) → feature extractor → form analyzer →
`ExerciseProfile` → katalog migration'ı → model eğit (`trainer_ann`).

Squat eklenirken **kataloğa tek bir yeni feature girmedi** — beş sütunun beşi de
zaten vardı. Eklenen her şey konfigürasyondu. Kırıldığı tek yer arayüz oldu:
kurulum mesajı `PositionFeature`'a bakıyordu ve squat şınavla aynı kapıyı
paylaştığı için yanlış talimat verecekti; eşleme egzersiz kimliğine taşındı.

---

## Depolama

**Yerel veritabanı yok** (ADR 0009).
Tek gerçek kaynak PostgreSQL; ekranlar sunucudan okuyor. Cihazda yalnızca:

- JWT token'ları (DataStore)
- Konuşma hızı tercihi (SharedPreferences)
- Hatalı tekrarların **bellekteki** kare tamponu (~15 sn, sette değişince silinir)

**Bilinen bedel:** uygulama yükleme tamamlanmadan öldürülürse o antrenman kaybolur.
Çevrimdışı kuyruk bilinçli olarak kapsam dışı bırakıldı.

---

## Geliştirici modu

Üst bardaki süreye **uzun basınca** açılıyor. Açtığında:

- Kare süresi / FPS göstergesi
- `.poserec` kaydı — dataset üretimi için ham landmark dizisi (görüntü **yok**)
- Kayıtlar `filesDir/recordings/` altına yazılır

Bu kayıtlar `trainer_ann` eğitim akışının ve eşik ölçüm aracının girdisi.
