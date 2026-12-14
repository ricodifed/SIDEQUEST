import { expect, request, test } from '@playwright/test';
import { acceptMission, createMission, demoAdmin, pageAs, registerUser } from '../support/api';

test.describe('Controlli autorizzativi (casi negativi)', () => {
  test('un utente normale non entra nell\'area admin, ne\' dall\'interfaccia ne\' dall\'API', async ({ browser, baseURL }) => {
    const user = await registerUser();
    const page = await pageAs(browser, user);

    await page.goto('/admin/users');
    await expect(page).not.toHaveURL(/\/admin\/users/);

    expect((await user.api.get('/api/admin/users')).status()).toBe(403);
    const anonymous = await request.newContext({ baseURL });
    expect((await anonymous.get('/api/admin/users')).status()).toBe(401);
    expect((await anonymous.post('/api/missions', { data: {} })).status()).toBe(401);
  });

  test('un utente non vede la partecipazione di un altro e non puo\' accettare la propria missione', async ({ browser }) => {
    const author = await registerUser();
    const player = await registerUser();
    const stranger = await registerUser();
    const { id } = await createMission(author);
    const participation = await acceptMission(player, id);

    const page = await pageAs(browser, stranger);
    await page.goto(`/participations/${participation.id}`);
    await expect(page.getByRole('alert')).toContainText('Non puoi vedere questa partecipazione');
    await expect(page.getByTestId('participation-objectives')).toHaveCount(0);

    const own = await author.api.post(`/api/missions/${id}/participations`);
    expect(own.status()).toBe(409);
    expect((await own.json()).code).toBe('OWN_MISSION');
  });

  test('l\'admin archivia la missione di un altro utente, un utente normale non vede il pulsante', async ({ browser }) => {
    const admin = await demoAdmin();
    const author = await registerUser();
    const user = await registerUser();
    const { id, title } = await createMission(author);

    const userPage = await pageAs(browser, user);
    await userPage.goto(`/missions/${id}`);
    await expect(userPage.getByRole('heading', { name: title })).toBeVisible();
    await expect(userPage.getByTestId('admin-archive-mission')).toHaveCount(0);
    expect((await user.api.post(`/api/missions/${id}/archive`)).status()).toBe(403);

    const adminPage = await pageAs(browser, admin);
    await adminPage.goto(`/missions/${id}`);
    await adminPage.getByTestId('admin-archive-mission').click();
    await adminPage.getByTestId('confirm-ok').click();
    await expect(adminPage).toHaveURL(/\/$/);

    await userPage.goto(`/?q=${encodeURIComponent(title)}`);
    await expect(userPage.getByText('Nessuna missione corrisponde ai filtri.')).toBeVisible();
  });

  test('un account disabilitato dall\'admin perde subito la sessione', async ({ browser }) => {
    const admin = await demoAdmin();
    const user = await registerUser();
    const page = await pageAs(browser, user);
    await page.goto('/me');
    await expect(page.getByTestId('nav-account')).toHaveText(user.nickname);

    const adminPage = await pageAs(browser, admin);
    await adminPage.goto('/admin/users');
    await adminPage.getByTestId('admin-search').fill(user.nickname);
    await adminPage.getByRole('button', { name: 'Cerca' }).click();
    const row = adminPage.getByTestId('admin-user-list').locator('li', { hasText: user.email });
    await row.getByRole('button', { name: 'Disabilita' }).click();
    await expect(row.getByRole('button', { name: 'Riabilita' })).toBeVisible();

    await page.reload();
    await expect(page).toHaveURL(/\/login/);
    expect((await user.api.get('/api/users/me')).status()).toBe(401);
  });
});
