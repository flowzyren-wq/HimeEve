# HimeEve — AI Session Handoff

- **Repo:** `https://github.com/flowzyren-wq/HimeEve` (`branch: main`)
- **Latest Release:** `v3.2.0` (`versionCode = 50`) — `https://github.com/flowzyren-wq/HimeEve/releases/tag/v3.2.0`
- **Permanent Skills Host:** `https://github.com/flowzyren-wq/himeeve-skills`
  - ZIP: `https://github.com/flowzyren-wq/himeeve-skills/releases/download/v1.0.0/himeeve-all-skills.zip`

## Current Verified State
1. **UI/UX (100% Light Theme — Material 3 Expressive + LokLok-Grade Visuals):**
   - **Libraries:** `dev.chrisbanes.haze:haze:1.3.1` (frosted glassmorphism), `com.valentinilk.shimmer:compose-shimmer:1.3.2`, `androidx.palette:palette-ktx:1.0.0` (Dynamic Ambient Glow), `com.airbnb.android:lottie-compose:6.6.2`.
   - `HimeEvePoster.kt` (`HimeEveRichPosterOverlay`): Rich poster badges across Home, Catalog, Search, and Watchlist (top-left `NEW`/`Ongoing`/`Tamat`/`HD`, top-right `★ rating` + spring bookmark, bottom gradient scrim + `Ep X/Y` or `Film · YYYY` / `Toku` / `Donghua` / `Anime`).
   - `HimeEveExpressiveComponents.kt`: `LokLokSectionHeader` with status pill (`Live`, `Terbaru`, `Untukmu`, `Riwayat`) + item count pill.
   - `HomeScreen.kt`: 5 official Top Bar tabs (`Semua` | `Anime` | `Donghua` | `Film` | `Tokusatsu`), frosted page counter + Palette ambient glow on Hero Carousel & Top 10, `46.sp` stroke+gradient Top 10 rank numbers, and 3-column `HomeCategoryCatalogGrid` + sub-filters.
   - `ProfileScreen.kt`, `HimeEveAvatar.kt`, `ProfileAvatarStorage.kt`, `HimeEvePreferences.kt`: Zero `"Member HimeEve"` / `"Koleksi Saya"`; full **Edit Profil** (Gallery `PickVisualMedia` copied permanently to `filesDir/avatars/profile_avatar.jpg`, 8 anime preset avatars, Display Name + Bio persisted in `DataStore`); `HimeEveUserAvatar` synced to `DetailsScreen.kt` comments.
   - `DetailsScreen.kt`, `PlayerScreen.kt`, `LoginScreen.kt`, `SettingsScreen.kt`: Rich info chips (`Ongoing`/`Tamat`, `X Ep`, `year`, `HD`) + aligned `28.dp` metadata row; quick quality/server pill in `PlayerScreen`; zero `CircularProgressIndicator` in browse/detail/profile/list/login screens.
2. **Providers & Episode Completeness Gate:**
   - Removed `.take(30)` / `.take(40)` caps and added pagination (`PlutoVodAdapter`, `DonghubAnimekompiAdapter`, `AnirakuAdapter`, `OploverzAdapter`, `SamehadakuAdapter`), ascending episode sorting, deduplication, and `SeasonsRepository.getSeasonsStrict()` title matching.
   - Strict 4 categories (`Anime`, `Donghua`, `Tokusatsu`, `Film`), Dailymotion CDN `User-Agent: Mozilla/5.0`, zero broken posters, zero `BRTV`/IPTV.
3. **Verification Commands:**
   - Unit + UI tests: `./gradlew clean :app:testDebugUnitTest :app:assembleRelease --no-daemon`
   - Live stream probe: `./gradlew verifyLiveStreams --no-daemon`

## Copy-Paste Prompt for Next AI Session
```text
Clone/pull https://github.com/flowzyren-wq/HimeEve (branch main) and https://github.com/flowzyren-wq/himeeve-skills into .skills/.
Read HANDOFF.md in the repo root first so you have full context of v3.2.0, active/disabled providers, rich poster overlays, Edit Profile (DataStore + filesDir avatar), and complete ascending episode resolution.
Continue from this clean state without reverting any v3.2.0 fixes.
```
