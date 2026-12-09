import { expect, request, test } from '@playwright/test';
import { createMission, nextMissionTitle, pageAs, registerUser } from '../support/api';

test.describe('R19 - percorsi di missioni', () => {
  test('un utente compone e pubblica un percorso; chi lo segue sblocca la seconda tappa completando la prima', async ({ browser, baseURL }) => {
    const creator = await registerUser();
    const curator = await registerUser();
    const player = await registerUser();
    const first = await createMission(creator, { title: nextMissionTitle() });
    const second = await createMission(creator, { title: nextMissionTitle() });

    // Composizione dall'editor: si cercano le missioni e si aggiungono nell'ordine voluto.
    const editor = await pageAs(browser, curator);
    await editor.goto('/paths/new');
    await editor.getByTestId('path-title').fill('Due tappe in citta');
    await editor.getByTestId('path-summary').fill('Prima una missione, poi l\'altra: la seconda si sblocca dopo.');
    for (const mission of [first, second]) {
      await editor.getByTestId('path-mission-search').fill(mission.title);
      await editor.getByRole('button', { name: 'Cerca', exact: true }).click();
      await editor.getByTestId('path-mission-results').locator('li', { hasText: mission.title })
        .getByRole('button', { name: 'Aggiungi' }).click();
    }
    await expect(editor.getByTestId('path-editor-steps').locator('li')).toHaveCount(2);
    await editor.getByTestId('path-save-publish').click();
    await expect(editor).toHaveURL(/\/paths\/\d+$/);
    const pathUrl = new URL(editor.url()).pathname;

    // Chi segue il percorso: prima tappa sbloccata, seconda bloccata.
    const page = await pageAs(browser, player);
    await page.goto(pathUrl);
    await expect(page.getByTestId('path-step-0').getByTestId('step-state')).toHaveText('Sbloccata');
    await expect(page.getByTestId('path-step-1').getByTestId('step-state')).toHaveText('Bloccata');
    await expect(page.getByTestId('path-progress')).toHaveText('0 di 2 tappe completate');

    // Completa la prima tappa passando dal percorso.
    await page.getByTestId('path-step-0').getByRole('link', { name: 'Vai alla missione' }).click();
    await page.getByTestId('accept-mission').click();
    await page.getByTestId('proof-text-0').fill('Vesuvio');
    await page.getByTestId('proof-submit-0').click();
    await expect(page.getByTestId('participation-status')).toHaveText('Completata');

    await page.goto(pathUrl);
    await expect(page.getByTestId('path-step-0').getByTestId('step-state')).toHaveText('Completata');
    await expect(page.getByTestId('path-step-1').getByTestId('step-state')).toHaveText('Sbloccata');
    await expect(page.getByTestId('path-progress')).toHaveText('1 di 2 tappe completate');

    // Controllo autorizzativo: senza login non si compone un percorso.
    const anonymous = await request.newContext({ baseURL });
    const denied = await anonymous.post('/api/paths', {
      data: { title: 'Abusivo', summary: 'Senza sessione non si puo\'.', missionIds: [first.id, second.id] },
    });
    expect(denied.status()).toBe(401);
  });
});
