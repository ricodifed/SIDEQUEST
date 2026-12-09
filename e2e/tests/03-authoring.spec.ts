import { expect, test } from '@playwright/test';
import { pageAs, registerUser, nextMissionTitle } from '../support/api';

test.describe('R02 - creazione e pubblicazione', () => {
  test('l\'autore crea una missione segreta dall\'editor e la pubblica nel catalogo', async ({ browser }) => {
    const author = await registerUser();
    const page = await pageAs(browser, author);
    const title = nextMissionTitle();

    await page.goto('/missions/new');
    await page.getByTestId('mission-title').fill(title);
    await page.getByTestId('mission-summary').fill('Una missione creata interamente dall\'interfaccia.');
    await page.getByTestId('mode-secret').check();
    await page.getByTestId('mission-duration').fill('20');

    // Obiettivo automatico senza risposta attesa: il form non parte.
    await page.getByTestId('objective-title').first().fill('La parola chiave');
    await page.getByTestId('objective-verification').first().selectOption('AUTO');
    await page.getByTestId('save-publish').click();
    await expect(page.getByText('Indica la risposta attesa')).toBeVisible();
    await expect(page).toHaveURL(/\/missions\/new$/);

    await page.getByTestId('objective-answer').fill('Partenope');
    await page.getByTestId('save-publish').click();

    await expect(page).toHaveURL(/\/my\/missions$/);
    const row = page.getByTestId('my-missions').locator('li', { hasText: title });
    await expect(row).toContainText('Pubblicata');
    await expect(row).toContainText('Segreta a tempo');

    await page.goto(`/?q=${encodeURIComponent(title)}`);
    await expect(page.getByTestId('mission-cards').getByRole('link', { name: title })).toBeVisible();
  });
});
