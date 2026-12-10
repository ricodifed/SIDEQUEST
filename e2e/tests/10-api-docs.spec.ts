import { expect, test } from '@playwright/test';

test('la documentazione delle API si apre nel browser con gli endpoint', async ({ page }) => {
  await page.goto('/api/swagger-ui.html');

  await expect(page.getByRole('heading', { name: /SideQuest API/ })).toBeVisible();
  await expect(page.getByText('/api/missions/nearby', { exact: false }).first()).toBeVisible();
});
