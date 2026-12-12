import { expect, test } from '@playwright/test';
import { PASSWORD, loginThroughUi, registerUser, nextPerson } from '../support/api';

test.describe('R01 - account e accesso', () => {
  test("la registrazione segnala i campi non validi e il nickname gia' usato, poi apre la sessione", async ({ page }) => {
    const existing = await registerUser();
    const person = nextPerson();
    const nickname = person.nickname;
    await page.goto('/register');

    // Il nickname e' unico: l'avviso compare mentre si scrive, prima di inviare il modulo.
    await page.getByTestId('register-nickname').fill(existing.nickname.toUpperCase());
    await page.getByTestId('register-nickname').blur();
    await expect(page.getByText("Questo nickname e' gia' in uso")).toBeVisible();

    await page.getByTestId('register-email').fill('non-una-email');
    await page.getByTestId('register-nickname').fill('a b');
    await page.getByTestId('register-password').fill('corta');
    await page.getByTestId('register-confirm').fill('diversa');
    await page.getByTestId('register-submit').click();

    await expect(page.getByText('Email non valida')).toBeVisible();
    await expect(page.getByText('Le password non coincidono')).toBeVisible();
    await expect(page).toHaveURL(/\/register$/);

    await page.getByTestId('register-email').fill(person.email);
    await page.getByTestId('register-nickname').fill(nickname);
    await page.getByTestId('register-password').fill(PASSWORD);
    await page.getByTestId('register-confirm').fill(PASSWORD);
    await page.getByTestId('register-submit').click();

    await expect(page.getByTestId('nav-account')).toHaveText(nickname);
    // Il token e' in un cookie HttpOnly: JavaScript non lo vede.
    expect(await page.evaluate(() => document.cookie)).not.toContain('SQ_SESSION');

    // Profilo ed Esci stanno nel menu dell'account, che si apre al clic sul nickname.
    await expect(page.getByTestId('nav-logout')).toHaveCount(0);
    await page.getByTestId('nav-account').click();
    await page.getByTestId('nav-logout').click();
    await expect(page.getByTestId('nav-login')).toBeVisible();
  });

  test('una pagina protetta porta al login, che rifiuta la password sbagliata e poi riporta alla pagina', async ({ page }) => {
    const user = await registerUser();

    await page.goto('/me');
    await expect(page).toHaveURL(/\/login\?returnUrl=%2Fme/);

    await loginThroughUi(page, user.email, 'PasswordSbagliata1');
    await expect(page.getByRole('alert')).toHaveText('Email o password non corretti');

    await page.getByTestId('login-password').fill(user.password);
    await page.getByTestId('login-submit').click();
    await expect(page).toHaveURL(/\/me$/);
    await expect(page.getByRole('heading', { name: 'Area personale' })).toBeVisible();
  });
});
