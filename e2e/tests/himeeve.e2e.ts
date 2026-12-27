import { test } from '@e2e-dev/mobile';
import { describe, expect } from 'e2e';

async function passSplashAndOnboarding(app: { open: () => Promise<void> }, screen: any) {
  await app.open();
  await screen.getByText(/Start exploring|HIMEEVE/).first().waitFor({ timeout: 15000 });
  const startBtn = screen.getByText('Start exploring');
  if (await startBtn.isVisible().catch(() => false)) {
    await startBtn.tap();
  }
}

describe('HimeEve Release APK Smoke & Navigation', () => {
  test('launches cleanly past splash and onboarding to Home', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await expect(screen.getByText('HIMEEVE')).toBeVisible();
    await expect(screen.getByText('Beranda')).toBeVisible();
    await expect(screen.getByText('Cari')).toBeVisible();
    await expect(screen.getByText('Koleksi')).toBeVisible();
    await expect(screen.getByText('Unduhan')).toBeVisible();
  });

  test('navigates to Search and finds direct-playable Open Movie', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Cari').tap();
    const searchInput = screen.getByPlaceholder('Cari film, anime, atau tokusatsu...');
    await searchInput.waitFor();
    await searchInput.fill('Tears of Steel');

    await expect(screen.getByText(/Tears of Steel/)).toBeVisible();
  });

  test('navigates across Koleksi, Unduhan, Profil, and Login screen', async ({ app, screen }) => {
    await passSplashAndOnboarding(app, screen);

    await screen.getByText('Koleksi').tap();
    await expect(screen.getByText('Your library')).toBeVisible();

    await screen.getByText('Unduhan').tap();
    await expect(screen.getByText('Belum ada unduhan')).toBeVisible();

    await screen.getByText('Beranda').tap();
    await screen.getByLabel('Profil & Komunitas').tap();
    await expect(screen.getByText('Profil & Akun')).toBeVisible();
    await expect(screen.getByText('TikTok · @ngotakfc3')).toBeVisible();

    await screen.getByRole('button', 'Masuk').tap();
    await expect(screen.getByText('Alamat email')).toBeVisible();
    await expect(screen.getByText('Kata sandi')).toBeVisible();
  });
});
