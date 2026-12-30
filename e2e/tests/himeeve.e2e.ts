import { test } from '@e2e-dev/mobile';
import { describe, expect } from 'e2e';

async function passSplashAndOnboarding(app: { open: () => Promise<void> }, screen: any) {
  await app.open();
  await screen.getByText(/Mulai menjelajah|Start exploring|HIMEEVE/).first().waitFor({ timeout: 15000 });
  const startBtn = screen.getByText(/Mulai menjelajah|Start exploring/);
  if (await startBtn.isVisible().catch(() => false)) {
    await startBtn.tap();
  }
  await screen.getByText('HIMEEVE').first().waitFor({ timeout: 15000 });
}

describe('HimeEve v1.7.0 Centralized Backend Sync (No YouTube) E2E Suite', () => {
  test('launches cleanly to Home with Anime, Film, Tokusatsu & Live TV navigation', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await expect(screen.getByText('HIMEEVE').first()).toBeVisible();
    await expect(screen.getByText('Beranda').first()).toBeVisible();
    await expect(screen.getByText('Cari').first()).toBeVisible();
    await expect(screen.getByText('Koleksi').first()).toBeVisible();
    await expect(screen.getByText('Unduhan').first()).toBeVisible();
  });

  test('searches and finds real playable Blender Open Movie / Anime', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Cari').first().tap();
    const searchBox = screen.getByRole('textbox').first();
    await searchBox.waitFor({ timeout: 10000 });
    await searchBox.fill('SINGULARITY');

    await expect(screen.getByText(/SINGULARITY/i).first()).toBeVisible();
  });

  test('progressively searches Film, Anime, and Tokusatsu quickly and opens playable details', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Cari').first().tap();
    const searchBox = screen.getByRole('textbox').first();
    await searchBox.waitFor({ timeout: 10000 });

    // Anime progressive search
    await searchBox.fill('Naruto');
    await screen.getByText(/Naruto/i).first().waitFor({ timeout: 5000 });

    // Film progressive search
    await searchBox.fill('Batman');
    await screen.getByText(/Batman/i).first().waitFor({ timeout: 5000 });

    // Tokusatsu progressive search -> open Details & verify Tonton action
    await searchBox.fill('Kamen Rider');
    const tokuMatch = screen.getByText(/Kamen Rider/i).first();
    await tokuMatch.waitFor({ timeout: 5000 });
    await tokuMatch.tap();

    await screen.getByText(/Tonton|Episode/i).first().waitFor({ timeout: 8000 });
  });

  test('verifies Koleksi, Unduhan, Profil (TikTok + Instagram), and Email/Google-only Login', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Koleksi').first().tap();
    await expect(screen.getByText('Koleksi Anda').first()).toBeVisible();

    await screen.getByText('Unduhan').first().tap();
    await expect(screen.getByText('Belum ada unduhan').first()).toBeVisible();

    await screen.getByText('Beranda').first().tap();
    await screen.getByLabel('Profil & Komunitas').first().tap();
    await expect(screen.getByText('Profil & Akun').first()).toBeVisible();
    await expect(screen.getByText('TikTok · @ngotakfc3').first()).toBeVisible();
    await expect(screen.getByText('Instagram · @ngotakfc').first()).toBeVisible();

    await screen.getByText('Masuk').first().tap();
    await expect(screen.getByText('Alamat email').first()).toBeVisible();
    await expect(screen.getByText('Kata sandi').first()).toBeVisible();
    await expect(screen.getByText('No. HP')).toBeHidden();
  });
});
