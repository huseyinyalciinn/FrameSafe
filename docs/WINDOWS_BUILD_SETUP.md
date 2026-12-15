# Windows Hafif Android CLI SDK + JDK 17 Kurulum Rehberi

Bu rehber, Android Studio (5–10 GB) kurmadan yalnızca **JDK 17 + Android Command-Line Tools + Gradle 8.11.1** (~1 GB toplam) ile `FrameSafe` projesini Windows üzerinde derlemek ve test etmek içindir.

Alternatif olarak, makineye hiçbir SDK kurmadan repoyu GitHub'a gönderip `.github/workflows/android-ci.yml` üzerinden bulutta test çalıştırabilir ve hazır `app-debug.apk` çıktısını **Actions → Artifacts** sekmesinden indirebilirsiniz.

---

## Seçenek A — Bulutta Sıfır Kurulum (GitHub Actions CI)

1. Projeyi GitHub reposuna commit + push edin (`main` veya `master` dalı).
2. GitHub → **Actions** → **Android CI (Unit Tests & Debug APK)** iş akışı otomatik tetiklenir (veya **Run workflow** ile elle başlatılır).
3. İş akışı sırasıyla şunları doğrular:
   - `gradle testDebugUnitTest` (9 JVM birim test dosyası)
   - `gradle assembleDebug` (Debug APK derlemesi)
   - `gradle lintDebug` (Android Lint raporu)
4. Bittiğinde **Artifacts** bölümünden:
   - `framesafe-debug-apk` (`app-debug.apk`)
   - `android-ci-reports` (JUnit + Lint HTML raporları)
   dosyalarını indirebilirsiniz.

---

## Seçenek B — Windows Yerel En Hafif CLI Kurulumu

Aşağıdaki komutları **PowerShell** üzerinde sırayla çalıştırın:

### 1. Eclipse Temurin JDK 17 Kurulumu (`winget`)

```powershell
winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-package-agreements --accept-source-agreements
```

Kurulumdan sonra yeni bir PowerShell penceresi açıp doğrulayın:

```powershell
$jdk17 = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-17*" | Select-Object -First 1 -ExpandProperty FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk17, "User")
$env:JAVA_HOME = $jdk17
& "$env:JAVA_HOME\bin\java.exe" -version
```

### 2. Android Command-Line Tools (Yalnızca CLI SDK)

1. Google resmi sayfasından **Command line tools only (Windows)** paketini indirin:
   - https://developer.android.com/studio#command-line-tools-only
2. İndirilen ZIP içindeki `cmdline-tools` klasörünü şu yola açın (`latest` alt klasörü zorunludur):
   - `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat`
3. Ortam değişkenlerini tanımlayın ve yalnızca gerekli minimum paketleri (`platform-tools`, `platforms;android-36`, `build-tools;35.0.0`) indirin:

```powershell
$sdkRoot = "$env:LOCALAPPDATA\Android\Sdk"
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdkRoot, "User")
$env:ANDROID_HOME = $sdkRoot

$sdkManager = "$sdkRoot\cmdline-tools\latest\bin\sdkmanager.bat"
& $sdkManager --licenses
& $sdkManager "platform-tools" "platforms;android-36" "build-tools;35.0.0"
```

### 3. Gradle 8.11.1 (ve Proje Wrapper Oluşturma)

```powershell
winget install --id Gradle.Gradle -e --accept-package-agreements --accept-source-agreements
```

Yeni PowerShell penceresinde proje klasörüne girip wrapper dosyalarını (`gradlew.bat`, `gradlew`, `gradle-wrapper.jar`) tek seferlik üretin:

```powershell
cd C:\Users\husey\.gemini\antigravity\scratch\MobileGameOptimizer
gradle wrapper --gradle-version 8.11.1
```

### 4. Birim Testleri, Lint ve Debug APK Derlemesi

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat lintDebug
```

- **Debug APK çıktısı:** `app\build\outputs\apk\debug\app-debug.apk`
- **Birim test raporu:** `app\build\reports\tests\testDebugUnitTest\index.html`
- **Lint raporu:** `app\build\reports\lint-results-debug.html`

### 5. USB ile Gerçek Android Telefona Yükleme (İsteğe Bağlı)

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```
