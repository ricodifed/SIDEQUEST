import { expect, test } from '@playwright/test';
import { createMission, pageAs, registerUser, nextMissionTitle } from '../support/api';

test.describe('Uso da mobile', () => {
  test('su schermo stretto il menu a tendina e il passaggio elenco/mappa funzionano', async ({ browser }) => {
    const user = await registerUser();
    const title = nextMissionTitle();
    await createMission(user, { title });
    const page = await pageAs(browser, user, { viewport: { width: 375, height: 812 } });

    await page.goto(`/?q=${encodeURIComponent(title)}`);
    await expect(page.getByTestId('nav-me')).toBeHidden();
    await page.getByRole('button', { name: 'Apri o chiudi il menu' }).click();
    await expect(page.getByTestId('nav-me')).toBeVisible();
    await page.getByRole('button', { name: 'Apri o chiudi il menu' }).click();

    await expect(page.getByTestId('mission-cards').getByRole('link', { name: title })).toBeVisible();
    await expect(page.getByTestId('missions-map')).toBeHidden();
    await page.getByTestId('view-map').click();
    await expect(page.getByTestId('missions-map')).toBeVisible();
    await expect(page.getByTestId('missions-map').locator('path.leaflet-interactive')).toHaveCount(1);
    await expect(page.getByTestId('mission-cards')).toBeHidden();

    // Nessuno scorrimento orizzontale: il layout sta nei 375 px.
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    expect(overflow).toBeLessThanOrEqual(0);
  });
});
