import { expect, test } from '@playwright/test';
import { createMission, nextMissionTitle, registerUser } from '../support/api';

/** Punto di prova in mezzo all'oceano, lontano dalle missioni demo. 1 km = 1/111,195 gradi di latitudine. */
const ORIGIN = { latitude: 10, longitude: -30 };
const KM = 1 / 111.195;

test.describe('R20 - missioni vicine', () => {
  test('con la geolocalizzazione concessa le missioni sono ordinate per distanza e filtrate per raggio', async ({ browser }) => {
    const author = await registerUser();
    const near = await createMission(author, {
      title: nextMissionTitle(), location: { latitude: ORIGIN.latitude + 0.5 * KM, longitude: ORIGIN.longitude },
    });
    const middle = await createMission(author, {
      title: nextMissionTitle(), location: { latitude: ORIGIN.latitude - 2 * KM, longitude: ORIGIN.longitude },
    });
    const far = await createMission(author, {
      title: nextMissionTitle(), location: { latitude: ORIGIN.latitude + 8 * KM, longitude: ORIGIN.longitude },
    });

    const context = await browser.newContext({ permissions: ['geolocation'], geolocation: ORIGIN });
    const page = await context.newPage();
    await page.goto('/nearby');
    await page.getByTestId('nearby-locate').click();

    await expect(page.getByTestId('nearby-status')).toHaveText('Posizione rilevata dal dispositivo.');
    const results = page.getByTestId('nearby-results').locator('li');
    await expect(results).toHaveCount(2);
    await expect(results.nth(0)).toContainText(near.title);
    await expect(results.nth(0).getByTestId('nearby-distance')).toHaveText('500 m');
    await expect(results.nth(1)).toContainText(middle.title);
    await expect(results.nth(1).getByTestId('nearby-distance')).toHaveText('2,0 km');

    await page.getByTestId('nearby-radius').selectOption({ label: '10 km' });
    await expect(results).toHaveCount(3);
    await expect(results.nth(2)).toContainText(far.title);
    await context.close();
  });

  test('con il permesso negato si sceglie il punto con un clic sulla mappa', async ({ browser }) => {
    // Nessun permesso concesso: il browser rifiuta la geolocalizzazione.
    const context = await browser.newContext({ permissions: [] });
    const page = await context.newPage();
    await page.goto('/nearby');
    await page.getByTestId('nearby-locate').click();

    await expect(page.getByTestId('nearby-status')).toContainText('negato');
    await expect(page.getByTestId('nearby-status')).toContainText('clic sulla mappa');

    // La mappa parte su Napoli, dove ci sono le missioni demo: un clic al centro sceglie il punto.
    await page.getByTestId('missions-map').click();
    await expect(page.getByTestId('nearby-status')).toHaveText('Punto scelto sulla mappa.');
    await expect(page.getByTestId('nearby-results').locator('li').first()).toBeVisible();
    await context.close();
  });
});
