// Local play (#444): Continue and New Game open the local save and talk to the rules Worker, as the Godot client
// talks to its bundled Java process. This screen is the plain DOM surface for the local session; the Canto and combat
// presentation replace its expedition panel in PLAY (#445).
import { h } from '../../shared/dom';
import { t } from '../../shared/i18n';
import type { Screen } from '../../shared/screen';
import { importSave, LocalGame, saveFileName } from '../../local/session';
import type { LocalManifest, OpenFailure, Reply } from '../../local/session';
import type { SaveStore, StorageProblem } from '../../local/save-store';

interface RosterEntry {
  id: string;
  role: string;
  status: string;
}

async function localManifest(signal: AbortSignal): Promise<LocalManifest> {
  const manifest = (await (await fetch('/generated/manifest.json', { signal })).json()) as {
    local?: { rules?: unknown; pack?: unknown };
    packs?: unknown;
  };
  const { rules, pack } = manifest.local ?? {};
  if (typeof rules !== 'string' || typeof pack !== 'string' || typeof manifest.packs !== 'string')
    throw new Error('manifest has no local runtime');
  return { rules: `/${rules}`, pack: `/${pack}`, packs: manifest.packs };
}

const STORAGE_TEXT: Record<StorageProblem, string> = {
  unavailable: 'web.local.storage_unavailable',
  full: 'web.local.storage_full',
  failed: 'web.local.storage_failed',
};

const FAILURE_TEXT: Record<OpenFailure['kind'], string> = {
  unsupported: 'web.local.unsupported',
  busy: 'web.local.busy',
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

const screen: Screen = async ({ root, signal, go, announce }) => {
  const manifest = await localManifest(signal);
  if (signal.aborted) return;
  const notice = h('p', { class: 'notice', id: 'local-notice', 'aria-live': 'polite' });
  // A function, so TypeScript does not treat the flag as fixed after the first check.
  const left = () => signal.aborted;
  const say = (text: string) => {
    notice.textContent = text;
    announce(text);
  };

  const opened = await LocalGame.open(manifest);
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
    } else if (failure.kind === 'busy' || failure.kind === 'runtime_failed') {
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

  // A message from before the reload (an import result) is shown once.
  const carried = sessionStorage.getItem('luna.local.notice');
  sessionStorage.removeItem('luna.local.notice');
  if (carried) say(t(carried));
  if (game.lostRun) say(t('web.local.lost_run'));
  if (game.resumed) {
    say(t('web.local.resumed'));
    drawRun(game.resumed);
  } else {
    await drawSanctuary();
  }

  async function drawSanctuary(): Promise<void> {
    const reply = await game.query({ type: 'get_sanctuary' });
    if (signal.aborted) return;
    const view = reply.view ?? {};
    const roster = (Array.isArray(view['roster']) ? view['roster'] : []) as RosterEntry[];
    const routes = (Array.isArray(view['routes']) ? view['routes'] : []) as string[];
    const settled = Array.isArray(view['settlements']) ? view['settlements'].length : 0;
    const party = roster.filter((member) => member.status === 'ready').slice(0, 4);
    const route = h('select', { id: 'route' }, ...routes.map((id) => h('option', { value: id }, id)));
    // A new save starts on the first Canto quest, as New Game does on desktop; later the last choice stays.
    const first = routes.find((id) => id.startsWith('canto1:quest'));
    if (settled === 0 && first) route.value = first;
    const start = h(
      'button',
      {
        id: 'start-run',
        click: () => void startRun(),
      },
      t('web.local.start'),
    );
    async function startRun(): Promise<void> {
      start.disabled = true;
      const run = await game.command(`run-${Date.now().toString(36)}`, {
        type: 'start_run',
        scenario_id: route.value,
        tier: 'easy',
        party_ids: party.map((member) => member.id),
      });
      if (signal.aborted) return;
      if (run.type === 'command_result') drawRun(run);
      else {
        say(t('web.local.refused', run.code ?? run.type));
        start.disabled = false;
      }
    }
    start.disabled = party.length === 0 || routes.length === 0;
    body.replaceChildren(
      h(
        'section',
        { class: 'panel form', id: 'sanctuary', 'data-dust': String(view['dust']), 'data-settled': String(settled) },
        h('h2', {}, t('ui.sanctuary.roster')),
        h(
          'p',
          {},
          `${t('ui.sanctuary.dust')}: ${String(view['dust'])} · ${t('ui.sanctuary.gold')}: ${String(view['gold'])}`,
        ),
        h('p', { id: 'settled' }, t('web.local.settled', settled)),
        h('ul', {}, ...roster.map((member) => h('li', {}, `${member.id} (${member.role}, ${member.status})`))),
        h('label', { for: 'route' }, t('web.local.route')),
        route,
        start,
      ),
    );
    start.focus();
  }

  function drawRun(reply: Reply): void {
    const session = reply.session_id ?? '';
    const view = reply.view ?? {};
    if (typeof view['ending'] === 'string') {
      const ending = view['ending'];
      say(t('web.local.ended', t(`ui.ending.${ending}`)));
      const back = h(
        'button',
        { id: 'to-sanctuary', click: () => void drawSanctuary() },
        t('web.local.back_to_sanctuary'),
      );
      body.replaceChildren(
        h(
          'section',
          { class: 'panel form', id: 'run', 'data-ending': ending },
          h('p', {}, t('web.local.ended', t(`ui.ending.${ending}`))),
          back,
        ),
      );
      back.focus();
      return;
    }
    const expedition = (view['expedition'] ?? {}) as {
      actions?: string[];
      party?: { id?: string }[];
      dust_carried?: number;
    };
    const actions = expedition.actions ?? [];
    const exits = (Array.isArray(view['exits']) ? view['exits'] : []) as string[];
    const encounters = Array.isArray(view['encounters']) ? view['encounters'] : [];
    const act = (command: Record<string, unknown>) => () => void send(command);
    const send = async (command: Record<string, unknown>) => {
      for (const button of body.querySelectorAll('button')) button.disabled = true;
      const next = await game.command(session, command);
      if (signal.aborted) return;
      if (next.type === 'command_result') drawRun(next);
      else {
        say(t('web.local.refused', next.code ?? next.type));
        drawRun(reply);
      }
    };
    const leader = expedition.party?.[0]?.id;
    const buttons = [
      ...(encounters.length === 0 && actions.includes('move')
        ? exits.map((exit) =>
            h(
              'button',
              { 'data-exit': exit, click: act({ type: 'move', exit_id: exit }) },
              t('web.local.go', t(`web.local.dir.${exit}`)),
            ),
          )
        : []),
      ...(actions.includes('avoid') && leader
        ? [h('button', { id: 'avoid', click: act({ type: 'avoid', member_id: leader }) }, t('ui.explore.action_avoid'))]
        : []),
      ...(actions.includes('use_oil')
        ? [h('button', { click: act({ type: 'use_oil' }) }, t('ui.explore.action_use_oil'))]
        : []),
      ...(actions.includes('extract')
        ? [h('button', { id: 'extract', click: act({ type: 'extract' }) }, t('ui.explore.action_extract'))]
        : []),
      ...(actions.includes('desperate_retreat')
        ? [
            h(
              'button',
              { id: 'retreat', title: t('ui.explore.retreat_tip'), click: act({ type: 'desperate_retreat' }) },
              t('ui.explore.action_retreat'),
            ),
          ]
        : []),
    ];
    const light = view['light'] as { value?: number; band?: string } | number | undefined;
    body.replaceChildren(
      h(
        'section',
        {
          class: 'panel form',
          id: 'run',
          'data-room': String(view['room_id']),
          'data-revision': String(reply.revision),
        },
        h('h2', {}, t('web.local.room', String(view['room_id']))),
        h(
          'p',
          {},
          `${t('ui.notebook.light')}: ${typeof light === 'object' ? String(light.value ?? '') : String(light ?? '')} · ${t('ui.explore.dust_carried', expedition.dust_carried ?? 0)}`,
        ),
        ...(encounters.length > 0 ? [h('p', { role: 'status' }, t('web.local.encounter'))] : []),
        h('div', { class: 'actions' }, ...buttons),
      ),
    );
    buttons[0]?.focus();
  }
};

export default screen;
