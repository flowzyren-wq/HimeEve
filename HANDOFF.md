# HimeEve — AI Session Handoff

- **Repo:** `https://github.com/flowzyren-wq/HimeEve` (`branch: main`)
- **Latest Release:** `v2.0.3` (`versionCode = 48`) — `https://github.com/flowzyren-wq/HimeEve/releases/tag/v2.0.3`
- **Permanent Skills Host:** `https://github.com/flowzyren-wq/himeeve-skills`
  - ZIP: `https://github.com/flowzyren-wq/himeeve-skills/releases/download/v1.0.0/himeeve-all-skills.zip`

## Current Verified State
1. **UI/UX (100% Light Theme — Material 3 Expressive):**
   - `Theme.kt` / `Color.kt`: `#FE6F01` primary, `#F02D2C` crimson, `#FEB800` amber, `#F6F7F9` canvas, `#FFFFFF` surface, `#FFF6EE` tonal peach, `HimeEveExpressiveShapes` (`14.dp` poster, `20.dp–24.dp` cards, pill `RoundedCornerShape(50)`).
   - `MovieViewModel.kt`: Reactive `StateFlow` (`selectedCategory`, `selectedType`, `homeUiState`), `matchesCategory(...)` single source of truth, in-memory `catalogPool` + `categoryMoviesCache` for instant tab switching without blank flashes.
   - `HomeScreen.kt`: Reactive top navbar category pills (`ExpressiveFilterPill` for `Semua`, `Anime`, `Film`, `Tokusatsu`, `Populer` + spring/haptic `Film`/`Serial` toggle pill) filtering Hero Carousel, Top 10 Hari Ini, Baru ditambahkan, Rekomendasi, and category rails strictly. Collapsible Top Bar (`#FFFFFF` + `4.dp` shadow on scroll), ambient radial `#FE6F01` glow behind `HorizontalPager` (parallax + `0.94f` side scale), multi-stop scrim + frosted glass `+ Koleksi` pill, `Top 10 Hari Ini` (`44.sp` ExtraBold overlapping rank), `2:3` `14.dp` poster cards with `0.95f` spring press + haptic + inner bottom gradient scrim, `ShimmerPosterRow`.
   - `NavHost.kt`: Frosted glass `FloatingBottomNavigation` pill (`HimeEveSurface.copy(alpha = 0.90f)` + subtle white highlight border).
   - `CatalogScreen.kt`: `ShimmerPosterGrid` skeleton loading.
   - `DetailsScreen.kt`: No wide `Tonton Sekarang` button; `★ 0,0 HimeEve ✎` + Genre + `Sinopsis >` aligned on 1 `Row(28.dp)` with `LocalMinimumInteractiveComponentSize provides Dp.Unspecified`; `Rekomendasi Serupa` gated by `StreamingContentFilter`, `ContentDeduplicator`, and `brokenPosterIds`.
   - `ProfileScreen.kt`: `Koleksi Saya` removed (anti-duplication with Bottom Nav).
   - `SettingsScreen.kt` & `HimeEvePreferences.kt`: Jetpack `DataStore` backing Kualitas Video Default, Auto-Next Episode, Mode PiP Otomatis (`PipHelper.kt`), Ukuran Subtitle (`PlayerScreen.kt`), Wi-Fi Only, Bersihkan Cache (`0 MB`), Notifikasi Rilisan Baru, and Hapus Riwayat.
   - `LoginScreen.kt`: Light tonal `#FFFFFF` + `#FFF6EE`, `Lanjutkan dengan Google` pill button, `Masuk sebagai Tamu`.
2. **Providers & Anti-Broken Poster/Stream Gate:**
   - **Active (Verified HTTP 200/206 in CI):** `BackendCatalogAdapter`, `OploverzAdapter`, `SamehadakuAdapter`, `DonghubAnimekompiAdapter`, `PlutoVodAdapter`, `DailymotionAdapter`, plus `AnirakuAdapter` fallback.
   - **Disabled (429/403 or 520):** `AnoboyAdapter`, `DonghuaAdapter`, `NimegamiWinbuAdapter`, `VidPrimeAdapter`.
   - `HimeEveHttpClient.imageClient`: sends matching `Referer` (including `donghive.vip`) to avoid 403 hotlink blocks.
   - `HimeEvePoster.kt`: `showFallbackArtwork = false` by default; failed posters trigger `markPosterBroken`.
3. **Verification Commands:**
   - Unit + UI tests: `./gradlew :app:testDebugUnitTest --no-daemon`
   - Live stream probe: `./gradlew verifyLiveStreams --no-daemon`
   - Release APK: `./gradlew :app:assembleRelease --no-daemon`

## Copy-Paste Prompt for Next AI Session
```text
Clone/pull https://github.com/flowzyren-wq/HimeEve (branch main) and https://github.com/flowzyren-wq/himeeve-skills into .skills/.
Read HANDOFF.md in the repo root first so you have full context of v2.0.2, active/disabled providers, M3 Expressive Light Theme tokens, and DataStore preferences.
Continue from this clean state without reverting any v2.0.2 fixes.
```
