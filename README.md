<div align="center">
  <img src="himeeve_logo.webp" alt="HimeEve logo" width="112" />
  <h1>HimeEve</h1>
  <p>Aplikasi Android ringan untuk katalog <strong>Film, Series, Anime, dan Tokusatsu</strong> — dibangun dengan Kotlin, Jetpack Compose, Material 3, dan Media3 ExoPlayer.</p>
</div>

## Fitur Utama
- **Android & Android TV** dalam satu APK (`MainActivity` untuk HP, `TvMainActivity` untuk TV).
- **Tema Putih + Aksen Api** (`#FE6F01` Flame Orange, `#F02D2C` Crimson, `#FEB800` Amber Gold) dengan dukungan Dark Mode (`#0A0D16`).
- **Player Native Media3 (ExoPlayer)** untuk streaming MP4, HLS, dan DASH lengkap dengan subtitle eksternal dan kontrol kualitas.
- **Offline Downloads** dengan notifikasi progres dan ekspor MP4 ke `Downloads/HimeEve/`.
- **Library, Watchlist, Favorites, Custom Collections & Share Card** (ekspor ke `Pictures/HimeEve/`).
- **Pengingat Episode Baru** via WorkManager.
- **Remote Provider Registry** — `ProviderRegistry.kt` otomatis menyinkronkan `manifest.json` dari [`flowzyren-wq/himeeve-providers`](https://github.com/flowzyren-wq/himeeve-providers) setiap 6 jam tanpa rebuild APK.

## Konfigurasi Project
- **Package / Application ID:** `com.himeeve.app`
- **Deep Link:** `himeeve://details/{type}/{id}?title={title}&poster={poster}`
- **Remote Manifest:** `https://raw.githubusercontent.com/flowzyren-wq/himeeve-providers/main/manifest.json`

## Catatan
- Pastikan endpoint backend di `app/src/main/java/com/himeeve/app/repository/` sudah diarahkan ke API milikmu sendiri sebelum rilis publik.
