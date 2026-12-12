# Okey (Android)

Klasik okey ve 101 okey; üç bilgisayar rakibe karşı, internetsiz. Java, ek kütüphane yok, APK ~70 KB.

- **Klasik:** 14/15 taş, gösterge, okey atarak bitiş (x2), çifte gitme, 12-13-1. Herkes 20 puanla (ayarlanabilir) başlar.
- **101:** 21/22 taş, 101 ya da 5 çiftle açma, per açma, işleme, işlek taş / okey atma cezası, çiftten açanlara x2, el sayısı ayarlanabilir.
- Ekran: iki sıralı ıstaka, sürükle-bırak, Seri Diz / Çift Diz, iki kez dokunarak atma, ipuçları (Aç (puan), Bitir), puan tablosu, istatistik, ses ve titreşim.
- Botlar: tam arama yapan per çözücüyle (`game/Solver.java`) el değerlendirir; Kolay / Orta / Zor.

## Otomatik güncelleme

Uygulama her açılışta (en çok 3 saatte bir) `github.com/ToprakEsen/Okey-releases` deposunun son sürümüne bakar,
yeni APK'yı indirir, SHA256'sını doğrular ve ana menüdeyken kendisi kurar (oyun ortasında kurmaz).
Yalnızca aynı anahtarla imzalanmış APK'lar birbirini güncelleyebilir.

## Derleme ve yayın

```powershell
.\build.ps1 [-Debug] [-Test]          # dist\Okey.apk
.\release.ps1 -Version 1.1.0 -Notes "Ne değişti"
```

`release.ps1`: motor testleri → derleme → sürüm/imza kontrolü → commit + etiket → `Okey-releases`'e GitHub Release
(APK + `.sha256`). İmza anahtarı repo dışında: `%USERPROFILE%\.okey\` (okey-release.jks + keystore.properties). Kaybolursa
yüklü uygulamalar güncellenemez; asla commit'lenmez.

## Test

- `.\gradlew.bat testReleaseUnitTest`: çözücü testleri + 300'er bot-bot klasik ve 101 oyunu (106 taşın hiçbiri kaybolmuyor, botlar takılmıyor).
- Emülatörde hızlı deneme: `adb shell am start -n io.github.toprakesen.okey/.MainActivity --es demo 101` (ya da `classic`): botlar senin koltuğunu da oynar.
