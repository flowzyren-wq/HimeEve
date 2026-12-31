# HimeEve — AI Session Handoff

- **Repo:** `https://github.com/flowzyren-wq/HimeEve` (`branch: main`)
- **Latest Release:** `v3.0.0` (`versionCode = 48`) — `https://github.com/flowzyren-wq/HimeEve/releases/tag/v3.0.0`
- **Permanent Skills Host:** `https://github.com/flowzyren-wq/himeeve-skills`
  - ZIP: `https://github.com/flowzyren-wq/himeeve-skills/releases/download/v1.0.0/himeeve-all-skills.zip`

## Current Verified State
1. **UI/UX (100% Light Theme — Material 3 Expressive + LokLok-Grade Visuals):**
   - **Libraries:** `dev.chrisbanes.haze:haze:1.3.1` (frosted glassmorphism), `com.valentinilk.shimmer:compose-shimmer:1.3.2`, `androidx.palette:palette-ktx:1.0.0` (Dynamic Ambient Glow), `com.airbnb.android:lottie-compose:6.6.2`.
   - `ExpressiveEffects.kt`: `rememberPosterDominantColor` (Palette), `bounceClick` (`0.94f`, `Spring.DampingRatioMediumBouncy` + haptic), `himeEveGlass` (Haze), `himeEveShimmer` (`compose-shimmer`).
   - `HomeScreen.kt`: 5 official Top Bar tabs (`Semua` | `Anime` | `Donghua` | `Film` | `Tokusatsu`) where `Anime`/`Donghua`/`Film`/`Tokusatsu` switch via `AnimatedContent` to a full 3-column `LazyVerticalGrid(GridCells.Fixed(3))` + Sub-Filter Pills (`Terbaru`, `Populer`, `Ongoing`, `Completed`, `Genre`) + 3-column `ShimmerPosterGrid`; `Semua` shows Hero Carousel (Palette Dynamic Ambient Glow, `0.92f`/`0.65f` parallax, `0.35f->0.88f` scrim, Haze frosted `+ Koleksi`), `Top 10 Hari Ini` (`46.sp` stroke + orange-amber gradient).
   - `NavHost.kt`: `FloatingBottomNavigation` with `HazeState` frosted glassmorphism + spring bounce.
   - `DetailsScreen.kt`: No wide `Tonton Sekarang` button; `★ 0,0 HimeEve ✎` + Genre + `Sinopsis >` aligned on 1 `Row(28.dp)` with `LocalMinimumInteractiveComponentSize provides Dp.Unspecified`; `Rekomendasi Serupa` gated by `StreamingContentFilter`, `ContentDeduplicator`, and `brokenPosterIds`.
   - `ProfileScreen.kt`: `Koleksi Saya` removed (anti-duplication with Bottom Nav).
   - `SettingsScreen.kt` & `HimeEvePreferences.kt`: Jetpack `DataStore` backing Kualitas Video Default, Auto-Next Episode, Mode PiP Otomatis (`PipHelper.kt`), Ukuran Subtitle (`PlayerScreen.kt`), Wi-Fi Only, Bersihkan Cache (`0 MB`), Notifikasi Rilisan Baru, and Hapus Riwayat.
   - `LoginScreen.kt`: Light tonal `#FFFFFF` + `#FFF6EE`, `Lanjutkan dengan Google` pill button, `Masuk sebagai Tamu`.
2. **Providers & Anti-Broken Poster/Stream Gate:**
   - **Donghua Separation:** `MediaCategory.DONGHUA` (`genreId = 104`) + `StreamingContentFilter.isDonghua` cleanly separates Donghua (`DonghubAnimekompiAdapter`, *Soul Land*, *Perfect World*, *BTTH*, etc.) from `Anime`.
   - **Non-Catalog Blocked:** `IptvOrgAdapter` removed from Home/Search/Series; `StreamingContentFilter` blocks `BRTV`, `IPTV`, `Siaran TV`, `CGTN`, `CCTV`, Blender demos, and `VIETSUB`/`Tokuvn.Com`.
   - **Active (Verified HTTP 200/206 in CI):** `BackendCatalogAdapter`, `OploverzAdapter`, `SamehadakuAdapter`, `DonghubAnimekompiAdapter`, `PlutoVodAdapter`, `DailymotionAdapter`, plus `AnirakuAdapter` fallback.
   - **Disabled (429/403 or 520):** `AnoboyAdapter`, `DonghuaAdapter`, `NimegamiWinbuAdapter`, `VidPrimeAdapter`.
3. **Verification Commands:**
   - Unit + UI tests: `./gradlew :app:testDebugUnitTest --no-daemon`
   - Live stream probe: `./gradlew verifyLiveStreams --no-daemon`
   - Release APK: `./gradlew :app:assembleRelease --no-daemon`

## Copy-Paste Prompt for Next AI Session
```text
Clone/pull https://github.com/flowzyren-wq/HimeEve (branch main) and https://github.com/flowzyren-wq/himeeve-skills into .skills/.
Read HANDOFF.md in the repo root first so you have full context of v3.0.0, active/disabled providers, M3 Expressive Light Theme tokens, Haze/Palette/Shimmer/Lottie, 5-tab 3-column catalog, and DataStore preferences.
Continue from this clean state without reverting any v3.0.0 fixes.
```
