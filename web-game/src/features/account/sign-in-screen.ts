// Online sign-in (Godot login panel, ui.login.* strings). Returns to the screen that asked for it.
import type { Failure } from '../../shared/api';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { register, signIn } from './api';

const LOGIN_ERRORS = ['invalid_credentials', 'locked_out', 'account_disabled', 'email_taken', 'invalid_request'];

function message(failure: Failure): string {
  if (failure.kind === 'rejected' && LOGIN_ERRORS.includes(failure.code)) return t(`ui.login.${failure.code}`);
  if (failure.kind === 'update_required') return t('ui.error.update_required');
  if (failure.kind === 'invalid_response') return t('web.invalid_response');
  return t('ui.login.unavailable');
}

const screen: Screen = ({ root, signal, api, go, next }) => {
  const email = h('input', { id: 'email', type: 'email', autocomplete: 'username', required: true });
  const password = h('input', { id: 'password', type: 'password', autocomplete: 'current-password', required: true });
  const notice = h('p', { class: 'notice', role: 'alert' });
  const signInButton = h('button', { type: 'submit' }, t('ui.login.sign_in'));
  const createButton = h('button', { type: 'button' }, t('ui.login.create_account'));
  const form = h(
    'form',
    { class: 'panel form', 'aria-labelledby': 'sign-in-title' },
    h('h1', { id: 'sign-in-title' }, t('ui.title.online')),
    h('label', { for: 'email' }, t('ui.login.email')),
    email,
    h('label', { for: 'password' }, t('ui.login.password')),
    password,
    signInButton,
    createButton,
    notice,
    h('button', { type: 'button', click: () => go('title') }, t('ui.common.back')),
  );

  async function submit(create: boolean): Promise<void> {
    const credentials = { email: email.value.trim(), password: password.value };
    signInButton.disabled = createButton.disabled = true;
    notice.textContent = t('ui.login.connecting');
    const created = create ? await register(api, credentials, signal) : undefined;
    const result = created && !created.ok ? created : await signIn(api, credentials, signal);
    if (!result.ok && result.failure.kind === 'aborted') return; // the screen was left
    if (result.ok) {
      go(next ?? 'title');
      return;
    }
    notice.textContent = message(result.failure);
    signInButton.disabled = createButton.disabled = false;
  }

  form.addEventListener(
    'submit',
    (event) => {
      event.preventDefault();
      void submit(false);
    },
    { signal },
  );
  createButton.addEventListener(
    'click',
    () => {
      if (form.reportValidity()) void submit(true);
    },
    { signal },
  );
  onAction('ui_cancel', () => go('title'), signal);
  root.append(form);
  email.focus();
};

export default screen;
