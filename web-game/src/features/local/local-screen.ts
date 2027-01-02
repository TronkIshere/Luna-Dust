// Single-player (#444): Continue and New Game open the account's save (#503) and talk to the rules Worker, as the Godot client
// talks to its bundled Java process. The run itself is drawn by the expedition surface (features/play, #445).
import { showLoading } from '../../render/loading';
import { audio } from '../../render/audio';
import { h } from '../../shared/dom';
import { onboardingPanel, shouldOnboard } from '../../shared/onboarding';
import { t } from '../../shared/i18n';
import type { Screen } from '../../shared/screen';
import { importSave, LocalGame, refusal, saveFileName } from '../../local/session';
import type { LocalManifest, OpenFailure, Reply } from '../../local/session';
import type { SaveStore, StorageProblem } from '../../local/save-store';
import { playExpedition } from '../../play/expedition';
import { drawHub, type Embark, type HubView } from './hub';

export async function localManifest(signal: AbortSignal): Promise<LocalManifest> {
  const manifest = (await (await fetch('/generated/manifest.json', { signal })).json()) as {
    local?: { rules?: unknown; pack?: unknown };
    packs?: unknown;
  };
  const { rules, pack } = manifest.local ?? {};
  if (typeof rules !== 'string' || typeof pack !== 'string' || typeof manifest.packs !== 'string')
    throw new Error('manifest has no local runtime');
  const query = new URLSearchParams(location.search);
  const seed = Number(query.get('seed') ?? NaN);
  const layout = Number(query.get('layout') ?? NaN);
  return {
    rules: `/${rules}`,
    pack: `/${pack}`,
    packs: manifest.packs,
    // Test options only: a fixed seed, and with it a review layout.
    ...(Number.isInteger(seed) && seed >= 0
      ? { seed, ...(Number.isInteger(layout) && layout > 0 ? { layout } : {}) }
      : {}),
  };
}

const STORAGE_TEXT: Record<StorageProblem, string> = {
  unavailable: 'web.local.storage_unavailable',
  full: 'web.local.storage_full',
  failed: 'web.local.storage_failed',
  conflict: 'web.local.storage_conflict',
};

const FAILURE_TEXT: Record<OpenFailure['kind'], string> = {
  unsupported: 'web.local.unsupported',
  busy: 'web.local.busy',
  save_unavailable: 'web.local.save_unavailable',
  newer_save: 'web.local.newer_save',
  unreadable: 'web.local.unreadable',
  runtime_failed: 'web.local.runtime_failed',
};

function download(name: string, text: string): void {
  const link = h('a', { href: URL.createObjectURL(new Blob([text], { type: 'application/json' })), download: name });
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 0);
}

/** The import control: a button that opens a hidden file input and hands over the chosen file's text. */
function pickFile(onText: (text: string) => void, signal: AbortSignal): HTMLElement {
  const input = h('input', { type: 'file', accept: 'application/json,.json', hidden: '', id: 'save-file' });
  input.addEventListener(
    'change',
    () => {
      const file = input.files?.[0];
      if (file) void file.text().then(onText);
      input.value = '';
    },
    { signal },
  );
  return h(
    'span',
    { class: 'contents' },
    h('button', { id: 'import-save', click: () => input.click() }, t('web.local.import')),
    input,
  );
}

/** A button that asks once more before it acts (no blocking dialog). */
function confirmButton(label: string, confirm: string, act: () => void): HTMLButtonElement {
  const button = h('button', {}, label);
  button.addEventListener('click', () => {
    if (button.dataset['armed']) act();
    else {
      button.dataset['armed'] = '1';
      button.textContent = confirm;
    }
  });
  return button;
}

const screen: Screen = async ({ root, signal, api, go, announce }) => {
  const loading = showLoading(root, 'sanctuary', 2);
  signal.addEventListener('abort', () => loading.done(false), { once: true });
  const manifest = await localManifest(signal);
  loading.step();
  if (signal.aborted) return;
  const notice = h('p', { class: 'notice', id: 'local-notice', 'aria-live': 'polite' });
  // A function, so TypeScript does not treat the flag as fixed after the first check.
  const left = () => signal.aborted;
  const say = (text: string) => {
    notice.textContent = text;
    announce(text);
  };

  const opened = await LocalGame.open(manifest, api);
  loading.step();
  loading.done(opened.ok);
  if (left()) {
    if (opened.ok) opened.game.close();
    return;
  }
  if (!opened.ok) {
    recovery(opened.failure, opened.store);
    return;
  }
  const game = opened.game;
  signal.addEventListener('abort', () => game.close(), { once: true });

  // Recovery when the save cannot be opened: the stored save is never overwritten here without a choice.
  function recovery(failure: OpenFailure, store: SaveStore): void {
    const panel = h(
      'section',
      { class: 'panel form', id: 'local-recovery', 'data-failure': failure.kind },
      h('h1', {}, t('web.local.title')),
      h('p', { role: 'alert' }, t(FAILURE_TEXT[failure.kind])),
      notice,
    );
    if (failure.kind === 'newer_save' || failure.kind === 'unreadable') {
      panel.append(
        h(
          'button',
          {
            click: () =>
              void store.read().then(({ raw }) => download('luna-dust-save-backup.json', JSON.stringify(raw))),
          },
          t('web.local.export'),
        ),
        h(
          'button',
          {
            click: () =>
              void store.restorePrevious().then((restored) => {
                if (restored) go('local');
                else say(t('web.local.no_previous'));
              }),
          },
          t('web.local.restore_previous'),
        ),
        confirmButton(t('web.local.reset'), t('web.local.reset_confirm'), () => {
          void store.reset().then(() => go('local'));
        }),
        pickFile((text) => void importInto(text, store, null), signal),
      );
    } else if (failure.kind === 'busy' || failure.kind === 'runtime_failed' || failure.kind === 'save_unavailable') {
      panel.append(h('button', { click: () => go('local') }, t('web.retry')));
    }
    panel.append(h('button', { click: () => go('title') }, t('ui.common.back')));
    root.replaceChildren(panel);
    panel.querySelector('button')?.focus();
  }

  async function importInto(text: string, store: SaveStore, open: LocalGame | null): Promise<void> {
    // The open game holds the save's lock and Worker; let its last write finish before the import replaces the save.
    open?.close();
    await open?.settled();
    const result = await importSave(text, manifest, store);
    if (signal.aborted) return;
    sessionStorage.setItem('luna.local.notice', result.ok ? 'web.local.imported' : `web.local.import_${result.reason}`);
    go('local');
  }

  const storage = h('p', { class: 'notice', id: 'local-storage', role: 'status' });
  const showStorage = () => {
    storage.textContent = game.storageProblem ? t(STORAGE_TEXT[game.storageProblem]) : '';
    storage.hidden = !game.storageProblem;
    storage.dataset['problem'] = game.storageProblem ?? '';
  };
  game.onStorageChange(() => {
    showStorage();
    if (!game.storageProblem) say(t('web.local.storage_ok'));
  }, signal);
  showStorage();

  const body = h('div', { id: 'local-body' });
  const saveMenu = h(
    'section',
    { class: 'panel form', 'aria-label': t('web.local.save') },
    h('h2', {}, t('web.local.save')),
    h('p', {}, t('web.local.isolated')),
    h(
      'button',
      {
        id: 'export-save',
        click: () => {
          const record = game.exportRecord();
          download(saveFileName(record), JSON.stringify(record));
        },
      },
      t('web.local.export'),
    ),
    pickFile((text) => void importInto(text, game.store, game), signal),
    confirmButton(t('web.local.reset'), t('web.local.reset_confirm'), () => {
      game.close();
      void game.settled().then(async () => {
        await game.store.reset();
        go('local');
      });
    }),
    h('button', { click: () => go('title') }, t('ui.common.back')),
  );
  root.append(h('div', { class: 'local' }, h('h1', {}, t('web.local.title')), storage, notice, body, saveMenu));

  let hubTab = 'sanctuary'; // the hub tab to show again after a hub command or a run
  // A message from before the reload (an import result) is shown once.
  const carried = sessionStorage.getItem('luna.local.notice');
  sessionStorage.removeItem('luna.local.notice');
  if (carried) say(t(carried));
  if (game.lostRun) say(t('web.local.lost_run'));
  if (game.resumed) {
    say(t('web.local.resumed'));
    drawRun(game.resumed, false);
  } else {
    await drawSanctuary();
  }

  async function drawSanctuary(): Promise<void> {
    audio().place('sanctuary');
    const reply = await game.query({ type: 'get_sanctuary' });
    if (signal.aborted) return;
    const view = (reply.view ?? {}) as unknown as HubView;
    const routes = view.routes ?? [];
    // A new save starts on the first Canto quest, as New Game does on desktop.
    const first = view.settlements.length === 0 ? (routes.find((id) => id.startsWith('canto1:quest')) ?? null) : null;
    const hub = drawHub(
      view,
      {
        act: (command) => void hubAction(command),
        embark: (choice) => void startRun(choice),
      },
      first,
      hubTab,
    );
    hub.addEventListener('click', (event) => {
      const tab = (event.target as HTMLElement).closest<HTMLElement>('[role="tab"]')?.dataset['tab'];
      if (tab) hubTab = tab;
    });
    body.replaceChildren(hub);
    // ranked_combat.gd: onboarding opens over a Sanctuary with no settled expedition yet.
    if (view.settlements.length === 0 && shouldOnboard()) {
      const tour = onboardingPanel(() => hub.querySelector<HTMLElement>('[role="tab"]')?.focus());
      body.prepend(tour);
      tour.querySelector<HTMLElement>('#onboarding-next')?.focus();
    } else hub.querySelector<HTMLElement>('[aria-selected="true"]')?.focus();
  }

  /** ranked_combat.gd _hub_action: one hub command; a refusal redraws the hub and says why. */
  async function hubAction(command: Record<string, unknown>): Promise<void> {
    say(''); // the notice answers this command, not the one before
    const reply = await game.command('sanctuary', command);
    if (signal.aborted) return;
    await drawSanctuary();
    if (reply.type !== 'command_result') say(t('ui.sanctuary.refused', refusal(reply)));
  }

  async function startRun(choice: Embark): Promise<void> {
    const run = await game.command(`run-${Date.now().toString(36)}`, { type: 'start_run', ...choice });
    if (signal.aborted) return;
    if (run.type === 'command_result') drawRun(run);
    else {
      await drawSanctuary();
      say(t('web.local.refused', refusal(run)));
    }
  }

  /** The run in progress or just ended (#445). `animate` is false for a resumed run: its events were shown before. */
  function drawRun(reply: Reply, animate = true): void {
    const session = reply.session_id ?? '';
    playExpedition(
      {
        body,
        signal,
        say,
        send: (command) => game.command(session, command),
        presentation: (revision, skill, target) => game.presentation(session, revision, skill, target),
        done: () => void drawSanctuary(),
      },
      reply,
      animate,
    );
  }
};

export default screen;
