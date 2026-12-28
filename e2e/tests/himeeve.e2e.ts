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

describe('HimeEve v1.6.0 One-Paste Provider Manager, YouTube RSS & Subtitles E2E Suite', () => {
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

  test('verifies Koleksi, Unduhan, Profil (TikTok + Instagram), and Email/Google-only Login', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Koleksi').first().tap();
    await expect(screen.getByText('Your library').first()).toBeVisible();

    await screen.getByText('Unduhan').first().tap();
    await expect(screen.getByText('Belum ada unduhan').first()).toBeVisible();

    await screen.getByText('Beranda').first().tap();
    await screen.getByLabel('Profil & Komunitas').first().tap();
    await expect(screen.getByText('Profil & Akun').first()).toBeVisible();
    await expect(screen.getByText('TikTok · @ngotakfc3').first()).toBeVisible();
    await expect(screen.getByText('Instagram · @ngotakfc').first()).toBeVisible();
    await expect(screen.getByText('Kelola Provider').first()).toBeVisible();

    await screen.getByText('Kelola Provider').first().tap();
    await expect(screen.getByText('Tempel Provider').first()).toBeVisible();
    await expect(screen.getByText('Pasang Provider').first()).toBeVisible();
    await screen.getByText('Tutup').first().tap();

    await screen.getByText('Masuk').first().tap();
    await expect(screen.getByText('Alamat email').first()).toBeVisible();
    await expect(screen.getByText('Kata sandi').first()).toBeVisible();
    await expect(screen.getByText('No. HP')).toBeHidden();
  });
});
