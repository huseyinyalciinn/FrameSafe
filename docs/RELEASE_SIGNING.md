# FrameSafe Release İmzalama, R8 & Play Console Rehberi

## 1. Upload Keystore (Google Play App Signing)
- Yerelde üretilen `upload-keystore.jks` (`PKCS12`, RSA `4096-bit`, alias `framesafe-upload`) ve `keystore.properties` dosyaları `.gitignore` ile Git dışında tutulur — **asla Git'e eklenmez**.
- **Kritik Yedekleme:** `upload-keystore.jks` ve `keystore.properties` dosyalarının güvenli yedeğini çevrimdışı bir parola yöneticisi veya şifreli sürücüde saklayın.

## 2. Yerel İmzalı Release AAB Derleme
```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest testReleaseUnitTest lintRelease bundleRelease
```
Çıktılar:
- İmzalı AAB: `app\build\outputs\bundle\release\app-release.aab`
- R8 Deobfuscation Haritası: `app\build\outputs\mapping\release\mapping.txt`

## 3. GitHub Actions Otomatik İmzalama (İsteğe Bağlı)
GitHub deposunda **Settings → Secrets and variables → Actions** altına şu 4 gizli anahtar eklendiğinde CI otomatik imzalı `.aab` üretir:
- `FRAMESAFE_KEYSTORE_BASE64`: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload-keystore.jks"))`
- `FRAMESAFE_STORE_PASSWORD`
- `FRAMESAFE_KEY_ALIAS` (`framesafe-upload`)
- `FRAMESAFE_KEY_PASSWORD`

## 4. Play Console `mapping.txt` Yükleme
Google Play Console → **Release → App bundle explorer** üzerinden yüklenen `v0.2.0` `.aab` sürümünün **Assets** sekmesine `app/build/outputs/mapping/release/mapping.txt` dosyasını yükleyerek R8 çökme raporlarının okunabilir olmasını sağlayın.
