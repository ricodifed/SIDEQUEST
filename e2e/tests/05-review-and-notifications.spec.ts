import { expect, test } from '@playwright/test';
import { PNG, acceptMission, createMission, pageAs, registerUser, nextMissionTitle } from '../support/api';

test.describe('R05/R06 - revisione delle prove e notifiche live', () => {
  test('la foto inviata dal partecipante viene approvata dall\'autore e la missione risulta completata', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const { id } = await createMission(author, {
      objectives: [{ title: 'Foto del golfo', points: 20, mandatory: true, verificationType: 'REVIEW' }],
    });
    const playerPage = await pageAs(browser, player);

    await playerPage.goto(`/missions/${id}`);
    await playerPage.getByTestId('accept-mission').click();
    await playerPage.getByTestId('proof-text-0').fill('Scattata dal lungomare');
    await playerPage.getByTestId('proof-image-0').setInputFiles({ name: 'golfo.png', mimeType: 'image/png', buffer: PNG });
    await playerPage.getByTestId('proof-submit-0').click();
    await expect(playerPage.getByTestId('participation-objectives')).toContainText('In revisione');

    const authorPage = await pageAs(browser, author);
    await authorPage.goto('/my/reviews');
    const review = authorPage.getByTestId('review-list').locator('li', { hasText: 'Foto del golfo' });
    await expect(review).toContainText('Scattata dal lungomare');
    await expect(review.locator('img')).toHaveAttribute('src', /\/image\?v=1$/);
    await review.getByTestId('approve').click();
    await expect(authorPage.getByText('Nessuna prova in attesa.')).toBeVisible();

    // Il partecipante non ricarica: la notifica SSE aggiorna la pagina della partecipazione.
    await expect(playerPage.getByTestId('participation-status')).toHaveText('Completata');
    await expect(playerPage.getByText('Missione completata con 20 punti su 20.')).toBeVisible();
  });

  test('l\'autore riceve in tempo reale la notifica di accettazione, senza ricaricare', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const title = nextMissionTitle();
    const { id } = await createMission(author, { title });

    const authorPage = await pageAs(browser, author);
    // Quando lo stream SSE e' aperto il server manda "ready" e il client rilegge il conteggio:
    // si aspetta quella richiesta prima di generare l'evento.
    const streamReady = authorPage.waitForResponse((r) => r.url().includes('/api/notifications/unread-count'));
    await authorPage.goto('/me');
    await streamReady;
    await expect(authorPage.getByTestId('unread-count')).toHaveCount(0);

    await acceptMission(player, id);

    await expect(authorPage.getByTestId('toast')).toContainText(`${player.nickname} ha accettato la tua missione`);
    await expect(authorPage.getByTestId('unread-count')).toHaveText('1');
    await expect(authorPage.getByTestId('dashboard-notifications')).toContainText(title);
  });
});
