// Sign-in and sign-up (Godot login panel, ui.login.* strings). Playing needs an account (#503, D-71), so every play
// route comes here first and returns to the screen that asked. Sign-up asks for the player profile with the account;
// an account made before #503 completes the same profile after its first sign-in.
import type { Failure } from '../../shared/api';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { player } from '../../shared/player';
import { completeProfile, getProfile, register, signIn } from './api';

const LOGIN_ERRORS = ['invalid_credentials', 'locked_out', 'account_disabled', 'email_taken', 'invalid_request'];
const PROFILE_ERRORS = [
  'display_name_length',
  'display_name_characters',
  'display_name_filtered',
  'display_name_taken',
  'birth_date_invalid',
  'age_restricted',
  'terms_required',
  'profile_exists',
];
export const MINIMUM_AGE = 13;

function message(failure: Failure): string {
  if (failure.kind === 'rejected' && LOGIN_ERRORS.includes(failure.code)) return t(`ui.login.${failure.code}`);
  if (failure.kind === 'rejected' && PROFILE_ERRORS.includes(failure.code)) return t(`web.account.${failure.code}`);
  if (failure.kind === 'update_required') return t('ui.error.update_required');
  if (failure.kind === 'invalid_response') return t('web.invalid_response');
  return t('ui.login.unavailable');
}

/** The latest birth date old enough to play, as YYYY-MM-DD (the service checks it again). */
export function latestBirthDate(today = new Date()): string {
  const d = new Date(Date.UTC(today.getUTCFullYear() - MINIMUM_AGE, today.getUTCMonth(), today.getUTCDate()));
  return d.toISOString().slice(0, 10);
}

const field = (id: string, label: string, input: HTMLElement) =>
  h('div', { class: 'field' }, h('label', { for: id }, label), input);

const screen: Screen = ({ root, signal, api, go, next }) => {
  const notice = h('p', { class: 'notice', role: 'alert', id: 'account-notice' });
  const leave = () => go('title');
  onAction('ui_cancel', leave, signal);

  // The profile fields, shared by sign-up and profile completion.
  const displayName = h('input', {
    id: 'display-name',
    autocomplete: 'nickname',
    required: true,
    minlength: '3',
    maxlength: '24',
  });
  const birthDate = h('input', { id: 'birth-date', type: 'date', required: true, min: '1900-01-01' });
  const terms = h('input', { id: 'accept-terms', type: 'checkbox', required: true });
  const profileFields = () => [
    field('display-name', t('web.account.display_name'), displayName),
    h('p', { class: 'hint' }, t('web.account.display_name_hint')),
    field('birth-date', t('web.account.birth_date'), birthDate),
    h('p', { class: 'hint' }, t('web.account.age_hint', MINIMUM_AGE)),
    h('label', { class: 'check', for: 'accept-terms' }, terms, ' ', t('web.account.accept_terms')),
  ];
  const profile = () => ({
    displayName: displayName.value.trim(),
    birthDate: birthDate.value,
    acceptTerms: terms.checked,
  });
  // Under the minimum age is refused here as well as by the service, with the same message.
  const checkAge = () => {
    birthDate.setCustomValidity(
      birthDate.value && birthDate.value > latestBirthDate() ? t('web.account.age_restricted') : '',
    );
  };
  birthDate.addEventListener('input', checkAge, { signal });

  function busy(form: HTMLFormElement, on: boolean): void {
    for (const button of form.querySelectorAll('button')) button.disabled = on;
    if (on) notice.textContent = t('ui.login.connecting');
  }

  /** Signed in: play once the profile is complete, else ask for it. */
  async function afterSignIn(): Promise<void> {
    const got = await getProfile(api, signal);
    if (!got.ok) {
      if (got.failure.kind === 'aborted') return;
      api.signOut();
      draw('sign-in');
      notice.textContent = message(got.failure);
      return;
    }
    if (got.value.complete) {
      player.name = got.value.displayName;
      go(next ?? 'title');
    } else draw('profile');
  }

  function draw(mode: 'sign-in' | 'create' | 'profile'): void {
    const email = h('input', { id: 'email', type: 'email', autocomplete: 'username', required: true });
    const password = h('input', {
      id: 'password',
      type: 'password',
      autocomplete: mode === 'create' ? 'new-password' : 'current-password',
      required: true,
      ...(mode === 'create' ? { minlength: '12', maxlength: '128' } : {}),
    });
    const confirm = h('input', {
      id: 'password-confirm',
      type: 'password',
      autocomplete: 'new-password',
      required: true,
    });
    const checkConfirm = () =>
      confirm.setCustomValidity(confirm.value === password.value ? '' : t('web.account.password_mismatch'));
    confirm.addEventListener('input', checkConfirm, { signal });
    password.addEventListener('input', checkConfirm, { signal });
    birthDate.max = latestBirthDate();

    const title = {
      'sign-in': 'ui.login.sign_in',
      create: 'ui.login.create_account',
      profile: 'web.account.profile_title',
    }[mode];
    const form = h(
      'form',
      { class: 'panel form', id: `account-${mode}`, 'aria-labelledby': 'account-title' },
      h('h1', { id: 'account-title' }, t(title)),
    );
    // Built once per form: each call wraps the same inputs, and a second call would take them out of the first.
    const fields = profileFields();
    if (mode === 'profile') form.append(h('p', {}, t('web.account.profile_needed')), ...fields);
    if (mode === 'create') form.append(...fields.slice(0, 2));
    if (mode !== 'profile')
      form.append(field('email', t('ui.login.email'), email), field('password', t('ui.login.password'), password));
    if (mode === 'create')
      form.append(
        h('p', { class: 'hint' }, t('web.account.password_hint')),
        field('password-confirm', t('web.account.password_confirm'), confirm),
        ...fields.slice(2),
      );
    form.append(
      h('button', { type: 'submit', id: 'account-submit' }, t(mode === 'profile' ? 'web.account.save_profile' : title)),
      notice,
    );
    if (mode === 'sign-in')
      form.append(
        h('button', { type: 'button', id: 'to-create', click: () => draw('create') }, t('web.account.no_account')),
      );
    if (mode === 'create')
      form.append(
        h('button', { type: 'button', id: 'to-sign-in', click: () => draw('sign-in') }, t('web.account.have_account')),
      );
    if (mode === 'profile')
      form.append(
        h(
          'button',
          {
            type: 'button',
            click: () => {
              api.signOut();
              draw('sign-in');
            },
          },
          t('web.account.sign_out'),
        ),
      );
    else form.append(h('button', { type: 'button', click: leave }, t('ui.common.back')));

    form.addEventListener(
      'submit',
      (event) => {
        event.preventDefault();
        void submit(mode, form, { email: email.value.trim(), password: password.value });
      },
      { signal },
    );
    notice.textContent = '';
    root.replaceChildren(form);
    form.querySelector<HTMLInputElement>('input')?.focus();
  }

  async function submit(
    mode: 'sign-in' | 'create' | 'profile',
    form: HTMLFormElement,
    credentials: { email: string; password: string },
  ): Promise<void> {
    checkAge();
    if (!form.reportValidity()) return;
    busy(form, true);
    let result;
    if (mode === 'profile') result = await completeProfile(api, profile(), signal);
    else {
      const created = mode === 'create' ? await register(api, { ...credentials, ...profile() }, signal) : undefined;
      result = created && !created.ok ? created : await signIn(api, credentials, signal);
    }
    if (!result.ok && result.failure.kind === 'aborted') return; // the screen was left
    if (result.ok) {
      await afterSignIn();
      return;
    }
    notice.textContent = message(result.failure);
    busy(form, false);
  }

  draw('sign-in');
};

export default screen;
