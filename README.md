# AUTO-AYAZ

**AUTO-AYAZ**, FermataX'in kokpit ve birleşik medya merkezi yaklaşımından ilham alınarak **sıfırdan Kotlin, Jetpack Compose, Media3 (ExoPlayer) ve AndroidX Car App Library** ile geliştirilen bağımsız bir Android & Android Auto multimedya uygulamasıdır.

- **Paket adı:** `com.autoayaz.media` (Fermata / FermataX ile yan yana kurulabilir)
- **Hedef:** Android 8.0+ (`minSdk 26`, `targetSdk 35`, `compileSdk 35`)
- **Dil:** Türkçe odaklı kokpit arayüzü

---

## Öne Çıkan Özellikler

1. **Akıllı Kokpit Paneli (Dashboard)**
   - **Hava Durumu Kartı:** Open-Meteo üzerinden anahtarsız (API key gerektirmeyen) anlık sıcaklık, hissedilen, nem, rüzgar ve Türkçe durum bilgisi.
   - **Namaz Vakitleri Kartı:** Aladhan API (`method=13`, **Diyanet İşleri Başkanlığı**) üzerinden 6 vakit ve sonraki vakte geri sayım.
   - **Türkiye İl Seçici:** 37 büyük il koordinatı hazır olarak gömülüdür.
   - **Hızlı Erişim, Favoriler & Kaldığın Yerden Devam Et.**

2. **Yerel Medya**
   - `MediaStore` tabanlı müzik ve video tarama, klasör filtreleme ve kaldığın yerden devam etme.

3. **IPTV / Xtream Codes / Stalker Portal**
   - M3U çalma listesi ayrıştırıcı (`tvg-id`, `tvg-logo`, `group-title`).
   - Xtream Codes canlı TV & film (VOD) desteği.
   - Stalker / Ministra portal MAC tabanlı kanal listesi.
   - XMLTV EPG desteği (anlık yayın bilgisi).

4. **İnternet Radyosu, Podcast & Sesli Kitap**
   - Radio Browser API üzerinden popüler Türkiye istasyonları ve canlı arama.
   - Özel RSS podcast akışı ekleme ve bölüm oynatma.
   - LibriVox açık kaynak sesli kitap kataloğu ve bölüm çözümleme.

5. **YouTube & Web Medya**
   - Yerleşik `WebView` medya tarayıcısı ve hızlı yer imleri (YouTube, YouTube Music, Tabii, Google).

6. **Ekran Yansıtma & Telefon Kumandası**
   - `MediaProjection` tabanlı ön plan ekran yansıtma servisi (Android sistem onayı ile).
   - Yerel ağda çalışan hafif HTTP kumanda sunucusu (`http://<telefon-ip>:8089`).

7. **Android Auto Entegrasyonu**
   - `AutoAyazMediaService` (`MediaLibraryService`): Android Auto medya menüsünde Favoriler, Son Oynatılanlar, Radyo, IPTV ve Yerel Müzik ağaç yapısı.
   - `AutoAyazCarAppService` (`CarAppService`): Araç ekranında Dashboard, Hava Durumu, Namaz Vakitleri, Şehir Seçici ve Hızlı Medya listeleri.

8. **Ses Motoru & Kişiselleştirme**
   - Hız kontrolü (`0.5x – 2.0x`), Bas Güçlendirme, Sanallaştırıcı ve kablosuz Android Auto ses gecikme telafisi ayarı.
   - Yatay/araç ekranında **Sol / Sağ** konumlandırılabilir `NavigationRail`.

---

## Mimari

```text
app/src/main/java/com/autoayaz/media/
├── AutoAyazApp.kt                 # AppContainer ve bildirim kanalları
├── MainActivity.kt                # Kokpit kabuğu, izinler, MediaProjection & Remote bağlama
├── car/                           # AndroidX Car App Library ekranları
├── data/
│   ├── model/                     # Medya, portal, hava durumu, namaz vakitleri, şehirler
│   ├── network/                   # OkHttp istemci
│   ├── parser/                    # M3U, XMLTV EPG, Podcast RSS ayrıştırıcıları
│   ├── prefs/                     # DataStore kalıcı ayar & favori deposu
│   └── repository/                # IPTV, Radio Browser, Local, Lifestyle, Audiobook depoları
├── media/                         # Media3 ExoPlayer & MediaLibraryService + köprü
├── mirror/                        # MediaProjection ön plan servisi
├── remote/                        # Yerel HTTP telefon kumanda sunucusu
└── ui/
    ├── AutoAyazNav.kt             # Menü tanımları ve MiniPlayerBar
    ├── theme/                     # Koyu kokpit Material 3 tema ("Ayaz" paleti)
    └── screens/                   # Panel, Medya, IPTV, Radyo/Podcast, Web, Ayarlar, Video
```

---

## Derleme (Build)

### GitHub Actions ile Otomatik APK
`.github/workflows/android-build.yml` dosyası her `push` işleminde:
1. `gradle testDebugUnitTest` birim testlerini çalıştırır.
2. `gradle assembleDebug` ile APK üretir.
3. APK'yı `auto-ayaz-debug-apk` artifact olarak yükler.

### Yerel / Android Studio ile
1. Android Studio ile repo klasörünü açın (JDK 17, Android SDK 35).
2. Gradle senkronizasyonunu bekleyin.
3. `gradle testDebugUnitTest assembleDebug` komutunu çalıştırın.

---

## Güvenlik ve Yasal Uyarı

- **AUTO-AYAZ yalnızca bir medya oynatıcıdır.** Herhangi bir TV kanalı, IPTV hesabı, çalma listesi veya telifli içerik barındırmaz ve dağıtmaz.
- Kullanıcılar ekledikleri kaynakların yasallığından sorumludur.
- Sürüş güvenliği için araç hareket halindeyken video izlemeyin ve ekranla dikkatinizi dağıtacak şekilde etkileşim kurmayın.
