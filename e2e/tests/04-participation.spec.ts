import { expect, test } from '@playwright/test';
import { createMission, pageAs, registerUser } from '../support/api';

test.describe('R04/R05 - partecipazione', () => {
  test('risposta automatica sbagliata, poi corretta, poi la missione si conclude con il punteggio', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const { id } = await createMission(author, {
      objectives: [
        { title: 'Il vulcano', points: 10, mandatory: true, verificationType: 'AUTO', expectedAnswer: 'Vesuvio' },
        { title: 'Bonus facoltativo', points: 5, mandatory: false, verificationType: 'REVIEW' },
      ],
    });
    const page = await pageAs(browser, player);

    await page.goto(`/missions/${id}`);
    await page.getByTestId('accept-mission').click();
    await expect(page).toHaveURL(/\/participations\/\d+$/);
    await expect(page.getByTestId('participation-status')).toHaveText('Accettata');

    await page.getByTestId('proof-text-0').fill('Etna');
    await page.getByTestId('proof-submit-0').click();
    await expect(page.getByTestId('participation-objectives').locator('li').first()).toContainText('Rifiutato');

    await page.getByTestId('proof-text-0').fill('  vesuvio ');
    await page.getByTestId('proof-submit-0').click();
    await expect(page.getByTestId('participation-objectives').locator('li').first()).toContainText('Verificato');

    await page.getByTestId('complete').click();
    await expect(page.getByTestId('participation-status')).toHaveText('Completata');
    await expect(page.getByText('Missione completata con 10 punti su 15.')).toBeVisible();
  });

  test('il conto alla rovescia di una missione segreta non riparte ricaricando la pagina', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const { id } = await createMission(author, { mode: 'TIMED_SECRET', durationMinutes: 30 });
    const page = await pageAs(browser, player);

    await page.goto(`/missions/${id}`);
    await page.getByTestId('accept-mission').click();
    // Conferma nella finestra dell'app: il timer parte solo da qui.
    await page.getByTestId('confirm-ok').click();
    await expect(page).toHaveURL(/\/participations\/\d+$/);
    // Gli obiettivi si svelano solo ora.
    await expect(page.getByTestId('participation-objectives')).toContainText('Il vulcano');

    const seconds = async () => {
      const text = await page.getByTestId('countdown').locator('.value').innerText();
      const [m, s] = text.split(':').map(Number);
      return m * 60 + s;
    };
    const before = await seconds();
    expect(before).toBeLessThanOrEqual(30 * 60);

    await page.waitForTimeout(2_000);
    await page.reload();
    await expect(page.getByTestId('countdown')).toBeVisible();
    const after = await seconds();

    // Dopo la ricarica il tempo e' quello del server: e' diminuito, non e' tornato a 30:00.
    expect(after).toBeLessThan(before);
    expect(after).toBeGreaterThan(before - 30);
  });

  test('il partecipante abbandona la missione', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const { id } = await createMission(author);
    const page = await pageAs(browser, player);

    await page.goto(`/missions/${id}`);
    await page.getByTestId('accept-mission').click();
    await page.getByTestId('abandon').click();
    await page.getByTestId('confirm-ok').click();

    await expect(page.getByTestId('participation-status')).toHaveText('Abbandonata');
    await expect(page.getByTestId('abandon')).toHaveCount(0);
  });
});
