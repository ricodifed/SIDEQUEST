import { expect, test } from '@playwright/test';
import { createMission, registerUser, nextMissionTitle } from '../support/api';

test.describe('R03 - catalogo pubblico', () => {
  test('un visitatore anonimo cerca una missione e ne apre il dettaglio', async ({ page }) => {
    const author = await registerUser();
    const title = nextMissionTitle();
    const { id } = await createMission(author, { title });

    await page.goto('/');
    await page.getByTestId('explore-search').fill(title);
    await page.getByRole('button', { name: 'Cerca', exact: true }).click();

    await expect(page).toHaveURL(/[?&]q=/);
    const cards = page.getByTestId('mission-cards').locator('li');
    await expect(cards).toHaveCount(1);
    await cards.getByRole('link', { name: title }).click();

    await expect(page).toHaveURL(new RegExp(`/missions/${id}$`));
    await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible();
    await expect(page.getByText('Il vulcano')).toBeVisible();
    await expect(page.getByRole('link', { name: 'Accedi per partecipare' })).toBeVisible();
  });

  test('gli obiettivi di una missione segreta non arrivano al browser prima dell\'accettazione', async ({ page }) => {
    const author = await registerUser();
    const secretObjective = `Il portone segreto ${nextMissionTitle()}`;
    const { id } = await createMission(author, {
      mode: 'TIMED_SECRET',
      durationMinutes: 15,
      objectives: [{ title: secretObjective, points: 10, mandatory: true, verificationType: 'AUTO', expectedAnswer: 'segreto' }],
    });

    const detailResponse = page.waitForResponse((r) => r.url().endsWith(`/api/missions/${id}`));
    await page.goto(`/missions/${id}`);
    const body = await (await detailResponse).text();

    await expect(page.getByTestId('secret-notice')).toContainText('15 minuti');
    await expect(page.getByText(secretObjective)).toHaveCount(0);
    expect(body).not.toContain(secretObjective);
    expect(body).not.toContain('segreto');
    expect(body).not.toContain('expectedAnswer');
  });

  test('la mappa mostra le missioni georeferenziate con l\'attribuzione OpenStreetMap', async ({ page }) => {
    const author = await registerUser();
    const title = nextMissionTitle();
    await createMission(author, { title, location: { latitude: 40.8399, longitude: 14.2523 } });

    await page.goto(`/?q=${encodeURIComponent(title)}`);
    const map = page.getByTestId('missions-map');
    await expect(map.locator('path.leaflet-interactive')).toHaveCount(1);
    await expect(map.getByRole('link', { name: 'OpenStreetMap' })).toHaveAttribute(
      'href', 'https://www.openstreetmap.org/copyright');

    await map.locator('path.leaflet-interactive').click();
    await expect(page.locator('.leaflet-popup')).toContainText(title);
  });
});
