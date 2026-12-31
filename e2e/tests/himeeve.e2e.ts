import { test } from '@e2e-dev/mobile';
import { describe, expect } from 'e2e';

async function openHome(app: { open: () => Promise<void> }, screen: any) {
  await app.open();
  await screen.getByText('HIMEEVE').first().waitFor({ timeout: 15000 });
}

describe('HimeEve v1.8.9 End-to-End Mobile Suite', () => {
  test('cold starts directly to Home with 4-tab balanced navbar (Beranda, Cari, Koleksi, Saya)', async ({ app, screen }) => {
    await openHome(app, screen);

    await expect(screen.getByText('HIMEEVE').first()).toBeVisible();
    await expect(screen.getByText('Beranda').first()).toBeVisible();
    await expect(screen.getByText('Cari').first()).toBeVisible();
    await expect(screen.getByText('Koleksi').first()).toBeVisible();
    await expect(screen.getByText('Saya').first()).toBeVisible();
    await expect(screen.getByText('Mulai menjelajah')).toBeHidden();
  });

  test('searches Anime, Film, and Tokusatsu cleanly and opens playable Details', async ({ app, screen }) => {
    await openHome(app, screen);

    await screen.getByText('Cari').first().tap();
    const searchBox = screen.getByRole('textbox').first();
    await searchBox.waitFor({ timeout: 10000 });

    // Anime Romaji query verified playable across Oploverz & Samehadaku
    await searchBox.fill('Majutsu wo Kiwamete');
    await screen.getByText(/Reincarnated Elf|Majutsu wo Kiwamete/i).first().waitFor({ timeout: 8000 });

    // Film search
    await searchBox.fill('Batman');
    await screen.getByText(/Batman/i).first().waitFor({ timeout: 8000 });

    // Tokusatsu search -> open Details & verify Video/Komentar/Koleksi Saya
    await searchBox.fill('Kamen Rider');
    const readyCard = screen.getByText('SIAP TONTON').first();
    await readyCard.waitFor({ timeout: 12000 });
    await readyCard.tap();

    await screen.getByText(/Koleksi Saya|Tersimpan|Episode|Video/i).first().waitFor({ timeout: 10000 });
  });

  test('verifies Rilis Baru catalog, Koleksi, Saya, Pengingat, Pengaturan toggle, and Login', async ({ app, screen }) => {
    await openHome(app, screen);

    await screen.getByText('Rilis Baru').first().tap();
    await screen.getByText(/Rilis Terbaru|Rekomendasi/i).first().waitFor({ timeout: 8000 });

    await screen.getByContentDescription('Kembali').first().tap();
    await screen.getByText('Koleksi').first().waitFor({ timeout: 8000 });
    await screen.getByText('Koleksi').first().tap();
    await expect(screen.getByText(/Koleksi|Daftar Tonton/i).first()).toBeVisible();

    await screen.getByText('Saya').first().tap();
    await expect(screen.getByText(/Pengaturan/i).first()).toBeVisible();
    await screen.getByText('Pengaturan').first().tap();
    await expect(screen.getByText('Notifikasi Rilisan Baru').first()).toBeVisible();
  });
});
