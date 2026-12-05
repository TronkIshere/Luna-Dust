// Fills the sign-in screen (#503) for the e2e suites: signs in, or first creates the account through the sign-up
// form (in-game name, password confirmation, date of birth, terms). The caller waits for the route it expects next.
import { randomUUID } from 'node:crypto';

/** On the sign-in route: submit the sign-in form, or the sign-up form when `create`. */
export async function fillAccount(page, email, password, create = false) {
  await page.waitForFunction(
    () => document.body.dataset.route === 'sign-in' && document.querySelector('#account-submit'),
  );
  if (create) {
    await page.click('#to-create');
    await page.fill('#display-name', `Player ${randomUUID().slice(0, 8)}`);
  }
  await page.fill('#email', email);
  await page.fill('#password', password);
  if (create) {
    await page.fill('#password-confirm', password);
    await page.fill('#birth-date', '2000-01-01');
    await page.check('#accept-terms');
  }
  await page.click('#account-submit');
}

/** From the signed-out title: sign in (or sign up) and come back to the signed-in title. */
export async function signInFromTitle(page, email, password, create = false) {
  await page.waitForFunction(() => document.body.dataset.route === 'title');
  await page.click('#title-sign-in');
  await fillAccount(page, email, password, create);
  await page.waitForSelector('#signed-in', { timeout: 30000 });
}

/** A register body with a complete profile, for accounts made through the API. */
export const withProfile = (email, password) => ({
  email,
  password,
  displayName: `Api ${randomUUID().slice(0, 8)}`,
  birthDate: '2000-01-01',
  acceptTerms: true,
});
