# HimeEve — AI Session Handoff

- **Repo:** `https://github.com/flowzyren-wq/HimeEve` (`branch: main`)
- **Latest Release:** `v3.1.0` (`versionCode = 49`) — `https://github.com/flowzyren-wq/HimeEve/releases/tag/v3.1.0`
- **Permanent Skills Host:** `https://github.com/flowzyren-wq/himeeve-skills`
  - ZIP: `https://github.com/flowzyren-wq/himeeve-skills/releases/download/v1.0.0/himeeve-all-skills.zip`

## Current Verified State (v3.1.0)
1. **UI/UX (100% Light Theme — LokLok Parity & Material 3 Expressive):**
   - `NavHost.kt`: True edge-to-edge `Box` + `SharedTransitionLayout` wrapping full-bleed `NavHost` and truly floating `FloatingBottomNavigation` pill at `Alignment.BottomCenter` (`0.dp` shadow, transparent wrapper, sliding active pill indicator via `animateDpAsState` + `Spring.DampingRatioLowBouncy`), zero solid white bar strip behind/beside pill.
   - `HomeScreen.kt`: Shadow-free collapsible `HomeHeader` using translucent glass (`Color.White.copy(alpha = 0.92f)`) + `0.5.dp` `#E6E8EC` bottom hairline divider on scroll (`0` black shadow); sliding `#FE6F01` pill indicator across `Semua (0)`, `Anime (101)`, `Donghua (104)`, `Film (103)`, `Tokusatsu (102)`; selecting `Anime`/`Donghua`/`Film`/`Tokusatsu` immediately displays a dense 3-column Catalog Grid with `animateItem()` staggered entrances; Palette-extracted dynamic radial ambient glow behind `HorizontalPager` Hero Carousel (`1.0f` vs `0.92f` scale, `20f` horizontal parallax).
   - `ProfileScreen.kt` ("Saya"): LokLok overhaul with `#FFF5EB -> #FFFFFF` gradient header card, `#FE6F01` ring avatar, member/guest badge, 3-mini-card Quick Stats (`Ditonton`, `Koleksi` -> Bottom Nav Watchlist tab, `Unduhan`), `160.dp` `16:9` Watch History strip with animated progress bar & 1-tap resume, 2×2 Quick Utility grid (`Unduhan Saya`, `Notifikasi & Rilisan`, `Preferensi Player`, real MB `Bersihkan Cache`), M3 `20.dp` menu cards (`Pengaturan Aplikasi`, `Pengingat Episode`, `Bantuan & Laporkan Masalah`, live `AppUpdateChecker` check), zero `"Koleksi Saya"` duplication.
   - `DetailsScreen.kt` & `PlayerScreen.kt`: Auto-apply `preferredQuality` for 1-tap playback, `resolvingEpisodeId` episode pulse, Season/Range synced to resume target, `autoPlay` deep resume support, 2×5 rating grid (`360dp` safe), zero `CircularProgressIndicator` in browse/detail/list screens (`ShimmerPosterGrid`, `ShimmerPosterRow`, `ShimmerEpisodeRow`, `ShimmerListCard`, `ShimmerDownloadCard`), `suspend persistHistorySnapshot` (zero `runBlocking`), system brightness baseline + synced drag seek, and progress-badged episode drawer.
   - `CatalogScreen.kt` & `SearchScreen.kt` & `WatchlistScreen.kt` & `DownloadsScreen.kt` & `InboxScreen.kt` & `RemindersScreen.kt` & `SettingsScreen.kt`: Full `Donghua` (`104`) category support, `PullToRefreshBox`, persisted recent search history, `HimeEvePoster` collages, `POST_NOTIFICATIONS` warning banner, `FlowRow` 360dp actions, and `104.dp` bottom clearance.

2. **Providers — Strict 4-Category Integrity (`Anime`, `Donghua`, `Film`, `Tokusatsu`):**
   - **Active:** `BackendCatalogAdapter`, `OploverzAdapter`, `SamehadakuAdapter`, `DonghubAnimekompiAdapter` (split `101 Anime` vs `104 Donghua` vs `102 Tokusatsu`), `PlutoVodAdapter` (`103 Film`), `DailymotionAdapter` (`102 Tokusatsu` & `104 Donghua`), plus `AnirakuAdapter` fallback.
   - **Blocked/Removed:** `CuratedCatalogAdapter` (Blender demos), `IptvOrgAdapter` & live TV (`110`, `BRTV`, `Ahsan TV`, `3ABN`, `Adult Swim`), `VidPrimeAdapter`, `PeerTubeFederatedAdapter` non-4-cat feeds.
   - `StreamingContentFilter` & `GenreRepository` strictly enforce `101 Anime`, `104 Donghua`, `103 Film`, `102 Tokusatsu` (0 `110 Live TV`).
   - `HimeEvePoster`: `showFallbackArtwork = false` across all screens.

3. **Verification Commands:**
   - Unit + UI tests: `./gradlew clean :app:testDebugUnitTest :app:assembleRelease --no-daemon`
   - Live stream probe: `./gradlew verifyLiveStreams --no-daemon`
   - CI: `Build Debug APK`, `Headless Emulator E2E`, `Build Release APK`

## Copy-Paste Prompt for Next AI Session
```text
Clone/pull https://github.com/flowzyren-wq/HimeEve (branch main) and https://github.com/flowzyren-wq/himeeve-skills into .skills/.
Read HANDOFF.md in the repo root first so you have full context of v3.1.0, active 4-category providers, M3 Expressive Light Theme tokens, and DataStore preferences.
```
