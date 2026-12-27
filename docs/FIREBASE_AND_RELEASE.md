# Panduan Konfigurasi Firebase & Rilis APK — HimeEve

> **Keamanan:** Jangan pernah meng-commit `google-services.json`, file keystore (`.jks`/`.keystore`), atau password ke repository publik. Simpan seluruhnya di **GitHub Actions Secrets**.

## 1. Setup Firebase Authentication (`com.himeeve.app`)
1. Buka **Firebase Console** → buat / pilih project.
2. Tambahkan aplikasi **Android** dengan package name:
   ```
   com.himeeve.app
   ```
3. Tambahkan **SHA-1** & **SHA-256** keystore debug dan release (wajib untuk **Phone OTP** dan **Google Sign-In**):
   ```bash
   keytool -list -v -keystore release.jks -alias himeeve
   ```
4. Buka **Authentication → Sign-in method**, aktifkan:
   - **Email/Password**
   - **Phone** (tambahkan nomor test jika ingin uji tanpa kuota SMS)
   - **Google** (isi support email)
5. Unduh `google-services.json`:
   - Untuk build lokal: simpan ke `app/google-services.json` (pastikan ada di `.gitignore`).
   - Untuk GitHub Actions: encode ke Base64 lalu simpan sebagai secret **`GOOGLE_SERVICES_JSON_B64`**:
     ```bash
     base64 -w0 app/google-services.json
     ```

## 2. Release Keystore & GitHub Actions Secrets
1. Buat keystore rilis (di komputer pribadi, jangan di repo):
   ```bash
   keytool -genkeypair -v -keystore himeeve-release.jks \
     -alias himeeve -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Simpan secret berikut di **GitHub Repo → Settings → Secrets and variables → Actions**:
   | Secret | Isi |
   | --- | --- |
   | `GOOGLE_SERVICES_JSON_B64` | Base64 dari `app/google-services.json` *(opsional)* |
   | `RELEASE_KEYSTORE_B64` | Base64 dari `himeeve-release.jks` |
   | `RELEASE_KEYSTORE_PASSWORD` | Password keystore |
   | `RELEASE_KEY_ALIAS` | Alias key (mis. `himeeve`) |
   | `RELEASE_KEY_PASSWORD` | Password key alias |

3. Push ke branch `main` atau jalankan manual lewat tab **Actions → Build HimeEve APK → Run workflow**.
4. Unduh artifact:
   - **`HimeEve-debug-apk`** (`app/build/outputs/apk/debug/*.apk`)
   - **`HimeEve-release-apk`** (`app/build/outputs/apk/release/*.apk`)

## 3. Kelola Provider Tanpa Build Ulang APK
Edit `manifest.json` di repository [`flowzyren-wq/himeeve-providers`](https://github.com/flowzyren-wq/himeeve-providers):
- **Nonaktifkan provider mati:** set `"disabled": true`
- **Ubah urutan fallback:** ubah angka `"priority"` (semakin kecil semakin utama)
- **Tambah provider baru:** tambahkan entri baru dengan `type`: `"anime"`, `"film"`, atau `"tokusatsu"`
- Workflow `provider-health.yml` berjalan otomatis tiap 12 jam dan memperbarui `health-report.json`. Aplikasi HimeEve menyinkronkan `manifest.json` & `health-report.json` otomatis setiap 6 jam.
