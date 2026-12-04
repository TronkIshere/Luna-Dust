// The Java-backed sample screen: reads the guild, claims it (domain write), and recovers from an expired token,
// a lost reply or an unknown outcome through the shared transport (README "Example API flow").
import type { Failure } from '../../shared/api';
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { claimGuild, EMBLEMS, getAccount, getGuild, type Guild } from './api';

const CLAIM_ERRORS: Record<string, string> = {
  guild_name_length: 'ui.guild.invalid_length',
  guild_name_characters: 'ui.guild.invalid_characters',
  guild_name_filtered: 'ui.guild.filtered',
  guild_name_taken: 'ui.guild.taken',
  guild_rename_cooldown: 'ui.guild.cooldown',
  guild_emblem_invalid: 'ui.guild.invalid_emblem',
};

const screen: Screen = ({ root, signal, api, go, next, announce }) => {
  if (!api.signedIn) {
    go('sign-in', 'guild');
    return;
  }
  const current = h('p', { id: 'guild-current', 'aria-live': 'polite' }, t('web.loading'));
  const name = h('input', { id: 'guild-name', maxlength: '24', 'aria-describedby': 'guild-hint', required: true });
  const emblem = h(
    'select',
    { id: 'guild-emblem' },
    ...Object.keys(EMBLEMS).map((id) => h('option', { value: id }, t(`ui.guild.emblem_${id}`))),
  );
  const save = h('button', { type: 'submit', disabled: true }, t('ui.guild.save'));
  const notice = h('p', { class: 'notice', role: 'alert' });
  const retry = h('button', { type: 'button', hidden: true }, t('web.retry'));
  const form = h(
    'form',
    { class: 'panel form', 'aria-labelledby': 'guild-title' },
    h('h1', { id: 'guild-title' }, t('ui.guild.name')),
    current,
    h('label', { for: 'guild-name' }, t('ui.guild.name')),
    name,
    h('small', { id: 'guild-hint' }, t('ui.guild.name_hint')),
    h('label', { for: 'guild-emblem' }, t('ui.guild.emblem')),
    emblem,
    save,
    notice,
    retry,
    h('button', { type: 'button', id: 'enter-sanctuary', click: () => go('sanctuary') }, t('web.online.enter')),
    h('button', { type: 'button', click: () => go('title') }, t('ui.common.back')),
    h(
      'button',
      {
        type: 'button',
        click: () => {
          api.signOut();
          go('title');
        },
      },
      t('web.sign_out'),
    ),
  );

  function show(guild: Guild): void {
    current.textContent = guild.named
      ? t('web.guild_current', guild.name, t(`ui.guild.emblem_${guild.emblem}`))
      : t('web.guild_none');
    current.dataset['state'] = guild.named ? `${guild.name}|${guild.emblem}` : 'unnamed';
    if (guild.named && name.value === '') {
      name.value = guild.name;
      emblem.value = guild.emblem;
    }
  }

  /** Returns false when the screen must stop: it was left, or the player has to sign in again. */
  function fail(failure: Failure, unavailable: string): boolean {
    if (failure.kind === 'aborted') return false;
    if (failure.kind === 'unauthorized') {
      announce(t('web.session_expired'));
      go('sign-in', 'guild');
      return false;
    }
    notice.textContent =
      failure.kind === 'rejected'
        ? t(CLAIM_ERRORS[failure.code] ?? unavailable)
        : failure.kind === 'update_required'
          ? t('ui.error.update_required')
          : failure.kind === 'invalid_response'
            ? t('web.invalid_response')
            : t(unavailable);
    return true;
  }

  /** Reads authoritative state. Until it answers, no repeat claim is possible. */
  async function load(): Promise<void> {
    save.disabled = true;
    retry.hidden = true;
    const [guild, account] = await Promise.all([getGuild(api, signal), getAccount(api, signal)]);
    if (!guild.ok) {
      if (fail(guild.failure, 'ui.guild.unavailable')) retry.hidden = false;
      return;
    }
    if (!account.ok && !fail(account.failure, 'ui.guild.unavailable')) return;
    show(guild.value);
    save.disabled = false;
  }

  async function claim(): Promise<void> {
    save.disabled = true;
    notice.textContent = '';
    const result = await claimGuild(api, { name: name.value.trim(), emblem: emblem.value }, signal);
    if (result.ok) {
      show(result.value);
      announce(t('web.guild_saved'));
      // Named from the Canto story (T15): hand the name back to the campaign (features/local campaign-screen.ts).
      if (next === 'campaign' && result.value.named) {
        sessionStorage.setItem('luna.campaign.guild', result.value.name);
        go('campaign');
        return;
      }
      save.disabled = false;
      return;
    }
    if (result.failure.kind === 'unknown_outcome') {
      // The claim may have been stored: show the saved state before allowing another one.
      notice.textContent = t('web.checking');
      await load();
      return;
    }
    if (fail(result.failure, 'ui.guild.unavailable')) save.disabled = false;
  }

  form.addEventListener(
    'submit',
    (event) => {
      event.preventDefault();
      void claim();
    },
    { signal },
  );
  retry.addEventListener('click', () => void load(), { signal });
  onAction('ui_cancel', () => go('title'), signal);
  root.append(form);
  name.focus();
  return load();
};

export default screen;
