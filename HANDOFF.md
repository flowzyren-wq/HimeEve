# HimeEve — AI Session Handoff

- **Repo:** `https://github.com/flowzyren-wq/HimeEve` (`branch: main`)
- **Latest Release:** `v3.3.0` (`versionCode = 51`) — `https://github.com/flowzyren-wq/HimeEve/releases/tag/v3.3.0`
- **Permanent Skills Host:** `https://github.com/flowzyren-wq/himeeve-skills`
  - ZIP: `https://github.com/flowzyren-wq/himeeve-skills/releases/download/v1.0.0/himeeve-all-skills.zip`

## Current Verified State
1. **UI/UX (100% Light Theme — Material 3 Expressive + LokLok Color Discipline):**
   - **LokLok Neutral Discipline:** `#F6F7F9` canvas, `#FFFFFF` cards/sheets with `1.dp` `#E8EBF0` hairline borders (`shadowElevation = 0.dp`), `#F3F5F8` preview stage, `#FE6F01` accent reserved for primary CTAs, active tabs/pills, progress bars, and `Crystal ND`. Zero color emojis in `app/src/main/**`.
   - **Animated 60fps Avatar Borders (`AnimatedAvatarBorder.kt`):** 6 transparent PNG borders (`border_sakura_spirit`, `border_celestial_astrolabe`, `border_tacet_resonance`, `border_crimson_phoenix`, `border_imperial_sovereign`, `border_void_cataclysm`) with 3-layer 60fps native Compose motion (breathing ambient glow, specular sweep, and per-theme `Canvas` particles) synced to `ProfileScreen` header, `DetailsScreen` comments, and `Toko Border` Live Showcase.
   - **Toko Border & `Crystal ND` Economy (`ProfileScreen.kt`, `HimeEvePreferences.kt`):** Official `ic_crystal_nd.png` icon, `NumberFlowCounter`, 4 real earning sources (`+10` watch complete, `+15` new follower, `+5` comment anti-spam 1x/title, `+2` comment like), `DataStore` persistence (`ownedAvatarBorders`, `equippedAvatarBorderId`, `spentCrystalNd`, `commentCrystalNdEarned`), sliding-pill rarity filter (`Semua`, `Rare`, `Epic`, `Legend`, `Dimiliki`), and 2-column `#FFFFFF`/`#F3F5F8` shop grid.
   - **Profile Overhaul (`ProfileScreen.kt`, `ProfileAvatarStorage.kt`):** Gallery **Profile Banner** (`PickVisualMedia` copied to `filesDir/avatars/profile_banner.jpg`, Reset Default), zero PFP pencil overlay, `X Mengikuti • Y Pengikut`, duplicate utility tiles removed (`Notifikasi & Rilisan`, `Preferensi Player`, `Bersihkan Cache`, `Koleksi Saya`), replaced with `Toko Border`, `Jadwal Rilis`, `Statistik Nonton`, and `Unduhan Saya`.
   - **Home, Details, Player, Login (`HomeScreen.kt`, `DetailsScreen.kt`, `PlayerScreen.kt`, `LoginScreen.kt`):** Duplicate top-bar quality pill (`PlayerScreen`) and share icon (`DetailsScreen`) removed; `HimeEveReactionBar` & `RollingNumberText`; `LoginScreen` harsh shadows replaced with `1.dp` `#E8EBF0` hairlines.
2. **Providers, Content Filter & Episode Completeness Gate:**
   - Blocked all Blender open-movie demos (`Sprite Fright`, `Sintel`, `Cosmos Laundromat`, `Big Buck Bunny`, `Tears of Steel`) in `StreamingContentFilter`, `LastWatchedManager`, and `WatchHistoryManager`.
   - Strict 4 categories (`Anime`, `Donghua`, `Tokusatsu`, `Film`), Dailymotion CDN `User-Agent: Mozilla/5.0`, zero broken posters, zero `BRTV`/IPTV.
3. **Verification Commands:**
   - Unit + UI tests & release APK: `./gradlew clean :app:testDebugUnitTest :app:assembleRelease --no-daemon`
   - Live stream probe: `./gradlew verifyLiveStreams --no-daemon`

## Copy-Paste Prompt for Next AI Session
```text
Clone/pull https://github.com/flowzyren-wq/HimeEve (branch main) and https://github.com/flowzyren-wq/himeeve-skills into .skills/.
Read HANDOFF.md in the repo root first so you have full context of v3.3.0 (AnimatedAvatarBorder 60fps, Toko Border, Crystal ND 4-source economy, Profile Banner, Blender demo blocking, and complete ascending episode resolution).
Continue from this clean state without reverting any v3.3.0 fixes.
```
