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

## Screens (Portrait & Landscape via WindowSizeClass)
- **S1 — Home ("My Docs")**: Top bar with Home reset/scroll-to-top, `"My Docs"` title, inline OCR/title search, Day/Night/Auto toggle, About `"i"` button, and overflow settings (5-theme selector, Default Scan Quality, User Manual PDF, About); responsive document cards/grid with thumbnail, tap-to-rename, page badge, capture mode pill, size/date, quick actions, and strictly 2 bottom-bar actions (Photo Picker / SAF multi-import + Camera Scan).
- **S2 — Smart Camera Scanner (CameraX 1.7.0)**: Top bar from left to right (`Auto-Tilt`, `SensorManager` gyroscope `Leveler` HUD turning green when level, `Camera-with-Auto` steady-frame shutter, `Flash` Auto/On/Off, `Camera Settings` High/Medium/Standard resolution + grid + capture sound), full-bleed `PreviewView` with real-time green quad tracking & animated scan-line guide, Batch counter pill, and 4-mode selector (`Single`, `Batch`, `ID Card`, `Passport` with Front → Back → A4 1:1 composition).
- **S3 — Border Adjustment**: `"Border Adjustment"` canvas with translucent green scannable polygon, 4 corner handles, 4 edge midpoint handles, 2.5x circular magnifying loupe, Auto-Detect / Full-Frame toggle, `-90°` / `+90°` rotation, Confirm (`✓` -> S4), and Retake (`S2`).
- **S4 — Enhancement & Filter Studio**: Top bar with `"Original"`, `"Photo"`, `"Docs"`, `"Clear"`, and B&W/Color toggle; zoomable/pannable live preview; bottom bar with Crop (back to S3), `-90°` / `+90°` rotation, and Confirm (`✓` -> S5).
- **S5 — Document Review & Multi-Page Workspace**: Tap-to-rename title (`Document01`+), quick `"PDF"` button (-> S6), `HorizontalPager` with pinch-to-zoom, draggable/scalable E-Signature overlay, reorderable/deletable page thumbnail strip, Add Page (Camera/Gallery/SAF append), Print (`PrintManager`), offline OCR viewer/copy, and Share (`-> S6`).
- **S6 — Final Quality & Share**: Home (`S1`) + tap-to-rename top bar, `"PDF"` (with optional AES-128/256 password) / `"JPG"` format selector, 3 Quality tier cards (`Lower`, `Moderate`, `Actual`) with live estimated KB/MB sizes, `"Share File"` (`FileProvider`) + `"Save to Device"` (SAF / Gallery), and bottom bar (`"iScanner"` + `"i"` `AboutDialog`).

- **Local Persistence & User Manual**:
  - **Room SQLite (`2.7.1`, KSP, `JournalMode.WRITE_AHEAD_LOGGING`, `iscanner.db`)**: Stores `documents`, `pages` (cascading delete + `filesDir/scans/<documentId>/` cleanup), and `signatures`, with reactive `Flow` search over titles and offline OCR text.
  - **About & Offline Manual**: `AboutDialog` (accessible from the top bar, bottom bar, and Settings) includes developer attribution, one-tap contact launchers + clipboard copy, and an offline `PdfRenderer` viewer for `assets/User_Manual.pdf` with `FileProvider` Share/Open support.

## Offline Imaging, OCR, Signatures & Export Engine
- **Perspective & Dewarp (`PerspectiveWarper.kt`)**: Pure-Kotlin Sobel quadrilateral corner detector with 6% inset fallback, EXIF orientation normalization, memory-safe downsampling, and `Matrix.setPolyToPoly()` perspective warp.
- **Enhancement Filters (`DocumentFilterEngine.kt`)**: `ORIGINAL`, `PHOTO`, `DOCS` (adaptive local illumination flattening), `CLEAR` (unsharp mask + noise suppression), plus orthogonal `isBlackAndWhite` toggle.
- **ID Card & Passport Composer (`IdCardLayoutComposer.kt`)**: Sequential Front/Back capture composed onto a `2480 x 3508` white A4 canvas at 1:1 physical scale (`1011 x 638` px ID-1, `1476 x 1039` px Passport) with hairline borders.
- **Offline OCR & Signatures**: Bundled ML Kit Text Recognition (`com.google.mlkit:text-recognition:16.0.1`, network permissions stripped via `tools:node="remove"`) + smooth Bezier signature pad & page overlay codec.
- **3-Tier PDF & JPG Export (`DocumentExportEngine.kt`)**: `LOWER` (100 DPI, max 1000px, 45%), `MODERATE` (180 DPI, max 1650px, 75%), and `ACTUAL` (300 DPI, max 2480px, 95%) across PDF (optional AES-128/256 encryption via `pdfbox-android 2.0.27.0`), JPG, `MediaStore` Gallery, and ZIP.
