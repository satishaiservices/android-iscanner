# iScanner

100% native, air-gapped offline Android document scanner built with Kotlin, Jetpack Compose Material 3, MVVM + Clean Architecture, and manual lazy dependency injection.

## Tech Stack & Build Standard
- **Package / App ID**: `in.satishyadav.iscanner` (`versionName = "1.0.0"`, `versionCode = 1`)
- **Gradle**: `9.3.1` (`gradle/wrapper/gradle-wrapper.properties`)
- **AGP / Kotlin**: `com.android.application` `9.1.0` (built-in Kotlin), Kotlin `2.4.20`, Compose Compiler & Serialization `2.4.20`, KSP `2.3.14`
- **Compose BOM**: `2026.09.00` (Material 3 + `material3-window-size-class`)
- **SDK Matrix**: `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 37`, Java/JVM `21`
- **Release Optimization**: R8 full minification (`isMinifyEnabled = true`) & resource shrinking (`isShrinkResources = true`)

## Air-Gapped Offline Security
- Declares **only** `android.permission.CAMERA` in `AndroidManifest.xml`
- Zero network permissions (`INTERNET` / `ACCESS_NETWORK_STATE` omitted), zero HTTP or analytics SDKs
- Uses Android Photo Picker & Storage Access Framework (`ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT`) instead of broad storage permissions
- `android:allowBackup="false"` with strict `data_extraction_rules.xml` and `backup_rules.xml`
- Private `FileProvider` (`in.satishyadav.iscanner.fileprovider`) restricted to `cache/exports/` and `files/documents/`

## 5-Family Paired Day/Night Theme Engine
Persisted via Jetpack DataStore `1.1.7` with a `06:00` / `18:00` Auto-Scheduler (`AUTO`, `DAY`, `NIGHT`), dynamic `BroadcastReceiver` (`ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, `ACTION_DATE_CHANGED`), and `WindowCompat` status/navigation bar icon polarity:

1. **Coffee (Default)**: Day *Latte* (`#FAF4EE`) / Night *Espresso* (`#18110D`)
2. **Aquatic Blue**: Day *Mist* (`#F2F5F8`) / Night *Abyss* (`#0E151B`)
3. **Lavender**: Day *Lilac* (`#F6F3FA`) / Night *Velvet* (`#16121E`)
4. **Emerald Sage**: Day *Mint* (`#F1F6F3`) / Night *Forest* (`#0F1713`)
5. **Crimson Slate**: Day *Alabaster* (`#F7F3F3`) / Night *Obsidian* (`#171112`)

## Cloud Builds
Structured for synchronized GitHub cloud builds via `.github/workflows/android-build.yml` (JDK 21 + Android SDK + Gradle `9.3.1`), without requiring any local Android SDK or IDE installation.

- **Local Persistence & User Manual**:
  - **Room SQLite (`2.7.1`, KSP, `JournalMode.WRITE_AHEAD_LOGGING`, `iscanner.db`)**: Stores `documents`, `pages` (cascading delete + `filesDir/scans/<documentId>/` cleanup), and `signatures`, with reactive `Flow` search over titles and offline OCR text.
  - **About & Offline Manual**: `AboutDialog` (accessible from the top bar, bottom bar, and Settings) includes developer attribution, one-tap contact launchers + clipboard copy, and an offline `PdfRenderer` viewer for `assets/User_Manual.pdf` with `FileProvider` Share/Open support.

## Offline Imaging, OCR, Signatures & Export Engine
- **Perspective & Dewarp (`PerspectiveWarper.kt`)**: Pure-Kotlin Sobel quadrilateral corner detector with 6% inset fallback, EXIF orientation normalization, memory-safe downsampling, and `Matrix.setPolyToPoly()` perspective warp.
- **Enhancement Filters (`DocumentFilterEngine.kt`)**: `ORIGINAL`, `PHOTO`, `DOCS` (adaptive local illumination flattening), `CLEAR` (unsharp mask + noise suppression), plus orthogonal `isBlackAndWhite` toggle.
- **ID Card & Passport Composer (`IdCardLayoutComposer.kt`)**: Sequential Front/Back capture composed onto a `2480 x 3508` white A4 canvas at 1:1 physical scale (`1011 x 638` px ID-1, `1476 x 1039` px Passport) with hairline borders.
- **Offline OCR & Signatures**: Bundled ML Kit Text Recognition (`com.google.mlkit:text-recognition:16.0.1`, network permissions stripped via `tools:node="remove"`) + smooth Bezier signature pad & page overlay codec.
- **3-Tier PDF & JPG Export (`DocumentExportEngine.kt`)**: `LOWER` (100 DPI, max 1000px, 45%), `MODERATE` (180 DPI, max 1650px, 75%), and `ACTUAL` (300 DPI, max 2480px, 95%) across PDF (optional AES-128/256 encryption via `pdfbox-android 2.0.27.0`), JPG, `MediaStore` Gallery, and ZIP.
