import archive from '../../../game/assets/maps/canto_traces.json';
import regions from '../../../content/cantos/canto_01/narrative/dialogue_regions.json';
import sanctuary from '../../../content/cantos/canto_01/narrative/dialogue_sanctuary.json';
import { h } from '../shared/dom';
import { currentLocale, hasText, t } from '../shared/i18n';
import { audio } from '../render/audio';
import './traces.css';

interface Trace {
  title: string[];
  object: string[];
  inscription: string[];
  quote: string;
  art?: string;
  family?: string;
  stage?: string;
  high?: string[];
  medium?: string[];
  room?: string;
}
const traces: Record<string, Trace> = archive.traces;
const text = (words: string[]) => words[currentLocale() === 'vi' ? 1 : 0] ?? '';
const say = (en: string, vi: string) => text([en, vi]);
const entries = Object.entries(traces);
const dialogues = [...regions.dialogues, ...sanctuary.dialogues];

export function signs(template: string, room: string, encounter: boolean) {
  const place = template.replace(/^canto1:/, '');
  const family = place.split('.')[0] ?? '';
  const boss = entries.find(([, v]) => v.family === family || v.stage === place);
  if (!boss) return;
  const [key, record] = boss;
  const risk: 'low' | 'medium' | 'high' | 'certain' | null =
    room === 'b1' || record.stage === place
      ? encounter
        ? 'certain'
        : null
      : /^(?:v1|b2|x[12]|r[12]|h_return|h1_flood)$/.test(room)
        ? null
        : record.high?.includes(room)
          ? 'high'
          : record.medium?.includes(room)
            ? 'medium'
            : 'low';
  const clue = entries.find(([, v]) => v.room === family + '.' + room)?.[0];
  return { risk, clue, boss: key } as const;
}

/** How a player's own story ended for a boss. Only the Tidewarden can be stilled. */
export type Cleared = '' | 'defeated' | 'stilled';

/** #519: the boss's lead-in. A player who cleared it before gets its return line, once the team has written one. */
export function leadIn(boss: string, cleared: Cleared, written: (id: string) => boolean): string {
  const back = `canto1:boss.${boss}.return${cleared === 'stilled' ? '_stilled' : ''}`;
  return cleared && written(back) ? back : `canto1:boss.${boss}.intro`;
}

// Only presentation history lives on this device. No command, story flag or reward is derived from it.
const memory = new Set<string>();
export function fieldNotes(owner: string, signal: AbortSignal, cleared: (boss: string) => Cleared = () => '') {
  const lead = (art: string) => leadIn(art, cleared(art), hasText);
  /** A return line is read apart from the first meeting, so it still opens once for someone who saw the intro. */
  const page = (key: string) => {
    const item = traces[key];
    return item?.family && item.art && !lead(item.art).endsWith('.intro') ? key + '.return' : key;
  };
  const prefix = 'luna.traces.' + owner + '.';
  const read = (key: string) => {
    if (memory.has(prefix + key)) return true;
    try {
      return localStorage.getItem(prefix + key) === '1';
    } catch {
      return false;
    }
  };
  function remember(key: string) {
    memory.add(prefix + key);
    try {
      localStorage.setItem(prefix + key, '1');
    } catch {
      /* In-memory replay still works in private mode. */
    }
  }
  let active: HTMLDialogElement | undefined;
  const close = () => {
    active?.close();
    active?.remove();
    active = undefined;
  };
  signal.addEventListener('abort', close, { once: true });
  function show(key: string, first = false) {
    const item = traces[key];
    if (!item || signal.aborted) return;
    close();
    remember(key);
    remember(page(key));
    const art = item.art;
    const notes = h('details', {}, h('summary', {}, say('Read the full account', 'Đọc lời kể đầy đủ')));
    const original = dialogues.find((d) => d.id === 'canto1:dlg_' + key);
    for (const row of original?.lines ?? []) {
      if (!('text' in row) || !row.text) continue;
      const name = row.speaker.replace('canto1:spk_', '');
      notes.append(
        h(
          'p',
          {},
          name === 'julian'
            ? 'Julian   '
            : name === 'alice'
              ? 'Alice   '
              : name === 'awakened'
                ? say('You   ', 'Ngươi   ')
                : '',
          t(row.text),
        ),
      );
    }
    const modal = h(
      'dialog',
      { class: 'trace-scene', 'data-trace': key, 'aria-label': text(item.object) },
      h(
        'article',
        {},
        art
          ? h(
              'div',
              { class: 'trace-art', 'data-art': art },
              h('img', {
                alt: '',
                src: '/world/combat/' + art + '/' + (art === 'moonwatch_beast' ? 'base' : 'rest') + '.png',
              }),
            )
          : h('div', { class: 'trace-scores', 'aria-hidden': 'true' }, 'Ⅲ　Ⅲ'),
        h(
          'section',
          {},
          h('small', {}, text(item.title)),
          h('h2', {}, text(item.object)),
          h('p', {}, text(item.inscription)),
          h('blockquote', {}, item.family ? t(lead(String(art))) : t('canto1:dlg.' + key + '.' + item.quote)),
          notes,
          h(
            'button',
            { class: 'trace-close', click: close },
            first ? say('Skip   Esc', 'Bỏ qua   Esc') : say('Close   Esc', 'Đóng   Esc'),
          ),
        ),
      ),
    );
    modal.addEventListener('cancel', (e) => {
      e.preventDefault();
      close();
    });
    modal.addEventListener('keydown', (event) => {
      event.stopPropagation();
      if (event.key === 'Escape') {
        event.preventDefault();
        close();
      }
    });
    active = modal;
    document.body.append(modal);
    modal.showModal();
    modal.querySelector('button')?.focus({ preventScroll: true });
  }
  function link(key: string) {
    const item = traces[key];
    return item ? h('button', { 'data-read': key, click: () => show(key) }, text(item.object)) : '';
  }
  function journal() {
    const seen = Object.keys(traces).filter(read);
    return seen.length
      ? h(
          'details',
          { class: 'field-notes' },
          h('summary', {}, say('Field notes', 'Ghi chép thực địa')),
          ...seen.map(link),
        )
      : '';
  }
  function town() {
    const section = h('div', { class: 'town-stories' });
    for (const key of archive.town) {
      const item = traces[key];
      if (item) section.append(h('button', { 'data-place': key, click: () => show(key) }, text(item.title)));
    }
    return section;
  }
  return {
    read,
    unseen: (key: string) => !read(page(key)),
    show,
    link,
    journal,
    town,
    close,
    open: () => !!active?.open,
  };
}

export function roomSignals(notes: ReturnType<typeof fieldNotes>) {
  let lastShift: number | undefined,
    lastRoom = '',
    lastRisk = '',
    previousDanger = false,
    previousBand = '';
  let lastAlert = '';
  const bar = h('div', { class: 'room-signs', 'aria-live': 'polite' });
  return (
    frame: HTMLElement,
    room: string,
    data: { room_template?: string; ossuary_shift?: number; light_band?: string; feature?: string },
    bossPresent: boolean,
    avoid: boolean,
  ) => {
    const info = signs(data.room_template ?? '', room, bossPresent);
    if (!info) {
      bar.remove();
      return;
    }
    const { risk, boss, clue } = info;
    const danger = data.feature === 'trap' || data.feature === 'encounter';
    const shifted = lastShift !== undefined && data.ossuary_shift !== undefined && lastShift !== data.ossuary_shift;
    const pitch = previousBand !== '' && previousBand !== 'pitch' && data.light_band === 'pitch';
    const appeared = room === lastRoom && !previousDanger && danger;
    const alert = shifted
      ? say('Passages shifted. Check the exits.', 'Lối đi vừa đổi. Kiểm tra các cửa.')
      : appeared
        ? say('Movement in this room.', 'Có động tĩnh trong phòng.')
        : pitch
          ? say('Lantern nearly out.', 'Đèn sắp tắt.')
          : '';
    if (room !== lastRoom || (!danger && previousDanger) || previousBand !== data.light_band) lastAlert = '';
    if (alert) lastAlert = alert;
    const louder = risk !== lastRisk && (risk === 'high' || risk === 'certain');
    if (alert || louder) audio().play(shifted ? 'library/a05-surge.wav' : 'special/s15-oculus-dark.wav', -16);
    lastShift = data.ossuary_shift;
    lastRoom = room;
    lastRisk = risk ?? '';
    previousDanger = danger;
    previousBand = data.light_band ?? '';
    const labels = {
      low: say('Low', 'Thấp'),
      medium: say('Moderate', 'Vừa'),
      high: say('High', 'Cao'),
      certain: say('Certain', 'Chắc chắn'),
    };
    const line = [
      risk ? 'Boss   ' + labels[risk] : '',
      lastAlert,
      avoid ? say('Bypass available', 'Có thể đi vòng') : '',
    ]
      .filter(Boolean)
      .join('  /  ');
    const entry = clue ?? (risk === 'certain' ? boss : undefined);
    if (
      bar.dataset['risk'] !== (risk ?? '') ||
      bar.querySelector('span')?.textContent !== line ||
      bar.dataset['entry'] !== (entry ?? '')
    ) {
      bar.dataset['risk'] = risk ?? '';
      bar.dataset['entry'] = entry ?? '';
      bar.classList.toggle('danger', !!lastAlert);
      bar.replaceChildren(h('span', {}, line));
      if (entry) bar.append(notes.link(entry));
    }
    bar.hidden = !line && !entry;
    if (!bar.isConnected) frame.append(bar);
    if (risk === 'certain' && notes.unseen(boss)) notes.show(boss, true);
  };
}
