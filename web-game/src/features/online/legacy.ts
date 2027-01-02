import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale, display } from '../../shared/i18n';
import { portrait } from '../../play/hud';
import { call, list, record, text, type Json } from './services';
import './legacy.css';

const tr = (vi: string, en: string) => (currentLocale() === 'vi' ? vi : en);
export const legacyLabel = (shared = false) =>
  shared ? tr('Trang đã chia sẻ', 'Shared memories') : tr('Ký ức và Tưởng niệm', 'Memories & Memorial');
const object = (v: unknown): Json => (record(v) ? v : {});
const name = (id: string) => display(id) + (id.match(/_(\d+)$/)?.[1] ? '  №' + id.slice(id.lastIndexOf('_') + 1) : '');
const routes: Record<string, [string, string]> = {
  'canto1:root_mother': ['Giếng Hài Cốt', 'Ossuary Well'],
  'canto1:moonwatch_beast': ['Đền Vọng Nguyệt', 'Moonwatch Temple'],
  'canto1:tide_eye_matriarch': ['Hang Triều Xoáy', 'Riptide Caverns'],
  'canto1:tidewarden': ['Hang sâu', 'Tidewarden’s Grotto'],
};
export function location(route: string) {
  const names = routes[route];
  return names ? tr(...names) : display(route);
}
const date = (v: unknown) => new Date(text(v)).toLocaleDateString(currentLocale());
function memory(kind: string, entry: Json) {
  const lines: Record<string, string[]> = {
    boss: [
      entry['stilled']
        ? tr('Lần đầu xoa dịu thủ lĩnh', 'First boss stilled')
        : tr('Lần đầu hạ thủ lĩnh', 'First boss slain'),
      tr('Khi tiếng gầm tắt, tôi vẫn đếm nhịp thở sau lưng.', 'When the roar died, I kept counting breaths behind me.'),
    ],
    rescue: [
      tr('Cứu đồng đội', 'A life saved'),
      tr(
        'Trên tay áo còn vết năm ngón tay. Tôi chưa giặt nó.',
        'Five fingers left their mark on my sleeve. I have yet to wash it.',
      ),
    ],
    escape: [
      tr('Thoát chết', 'A breath returned'),
      tr('Họ đã tháo thẻ tên của tôi. Tôi phải xin lại.', 'They had taken my tag. I had to ask for it back.'),
    ],
    memorial: [
      tr('Nơi nằm lại', 'Last known resting place'),
      tr('Đèn đã về tới cổng. Người cầm đèn thì chưa.', 'The lamp came back to the gate. Its bearer did not.'),
    ],
  };
  const [title, quote] = lines[kind] ?? ['', ''];
  const facts = [entry['boss'] || entry['route'], entry['place'], entry['cause']]
    .map(text)
    .filter(Boolean)
    .map(display);
  return h(
    'article',
    { 'data-memory': kind },
    h('strong', {}, title ?? ''),
    h('small', {}, [date(entry['at']), ...facts].join('  /  ')),
    h('p', {}, quote ?? ''),
  );
}

export function openLegacy(api: ApiClient, signal: AbortSignal, roster: string[], focus = '', owner = '') {
  if (signal.aborted || document.querySelector('#legacy')) return;
  const shared = !!owner;
  const book = h('div', { class: 'legacy-pages' });
  const status = h('div', { role: 'status' }, tr('Đang mở sổ…', 'Opening the ledger…'));
  const dialog = h(
    'dialog',
    { id: 'legacy', 'aria-labelledby': 'legacy-title', keydown: (e) => e.stopPropagation() },
    h(
      'header',
      {},
      h('h2', { id: 'legacy-title' }, legacyLabel(shared)),
      h('button', { class: 'close', click: () => dialog.close() }, tr('Đóng', 'Close')),
    ),
    status,
    book,
  );
  const life = new AbortController();
  const close = () => dialog.close();
  signal.addEventListener('abort', close, { once: true });
  dialog.addEventListener(
    'close',
    () => {
      signal.removeEventListener('abort', close);
      life.abort();
      dialog.remove();
    },
    { once: true },
  );
  document.body.append(dialog);
  dialog.showModal();
  const error = () => {
    status.textContent = tr('Không thể cập nhật sổ. Hãy mở lại.', 'Unable to update the ledger. Reopen to retry.');
  };
  const path = '/coop/v1/legacy';
  let busy = false;
  async function publish(id: string, kind: string, visible: boolean) {
    if (busy) return;
    busy = true;
    const result = await call(api, 'POST', path + '/share', life.signal, { member: id, kind, visible });
    busy = false;
    if (!result.ok) {
      error();
      return;
    }
    render(result.value);
  }
  function render(data: Json) {
    book.replaceChildren();
    if (shared) {
      const rows = list(data['published']);
      status.textContent = rows.length ? '' : tr('Chưa có trang công khai.', 'No shared pages.');
      const pages = h('section', {});
      for (const row of rows)
        pages.append(h('h3', {}, display(text(row['role']))), memory(text(row['kind']), object(row['entry'])));
      book.append(pages);
      return;
    }
    const lives = new Map<string, Json>(list(data['characters']).map((c) => [text(c['member']), c]));
    for (const id of [...roster, focus]) if (id && !lives.has(id)) lives.set(id, { member: id });
    status.textContent = lives.size
      ? tr(
          'Sổ riêng. Chỉ trang bạn chia sẻ mới hiện với người khác. Tên đồng đội luôn được ẩn.',
          'Private ledger. Others see only pages you share. Companion names stay hidden.',
        )
      : tr('Chưa có lữ khách.', 'No Wayfarers yet.');
    if (!lives.size) return;
    if (!lives.has(focus)) focus = Array.from(lives.keys())[0] ?? '';
    const nav = h('nav', { 'aria-label': tr('Lữ khách', 'Wayfarers') });
    for (const fallen of [false, true]) {
      const group = [...lives.entries()].filter(([, c]) => !!object(c['milestones'])['memorial'] === fallen);
      if (!group.length) continue;
      nav.append(h('h3', {}, fallen ? tr('Tưởng niệm', 'Memorial') : tr('Đoàn viễn chinh', 'Company')));
      for (const [id] of group)
        nav.append(
          h(
            'button',
            {
              'aria-pressed': String(focus === id),
              'data-life': id,
              click: () => {
                focus = id;
                render(data);
              },
            },
            portrait(id),
            name(id),
          ),
        );
    }
    const id = focus;
    const hero = lives.get(id);
    if (!hero) return;
    const stats = object(hero['stats']);
    const page = h('section', { 'data-character': id }, h('h2', {}, name(id)));
    book.append(nav, page);
    nav.querySelector('button[aria-pressed=true]')?.scrollIntoView({ block: 'nearest' });
    if (!stats['trips']) {
      page.append(
        h(
          'p',
          {},
          tr(
            'Tờ giấy còn trắng. Chuyến đi đầu tiên sẽ được ghi khi kết thúc.',
            'A blank leaf. The first entry is written when the expedition ends.',
          ),
        ),
      );
      return;
    }
    const counters = {
      trips: tr('Chuyến', 'Trips'),
      victories: tr('Trận thắng', 'Wins'),
      bosses: tr('Thủ lĩnh', 'Bosses'),
      rescues: tr('Cứu người', 'Rescues'),
      escapes: tr('Thoát chết', 'Escapes'),
    };
    page.append(
      h(
        'div',
        { class: 'legacy-stats' },
        ...Object.entries(counters).map(([key, label]) => h('span', {}, h('strong', {}, text(stats[key])), label)),
      ),
    );
    for (const [kind, entry] of Object.entries(object(hero['milestones']))) {
      const article = memory(kind, object(entry));
      const keys = hero['shared'];
      const visible = Array.isArray(keys) && keys.includes(kind);
      article.append(
        h(
          'button',
          { 'aria-pressed': String(visible), click: () => void publish(id, kind, !visible) },
          visible ? tr('Ngừng chia sẻ', 'Make private') : tr('Chia sẻ trang này', 'Share this page'),
        ),
      );
      page.append(article);
    }
    const companions = list(hero['companions']);
    if (companions.length) {
      page.append(h('h3', {}, tr('Người từng đồng hành', 'Fellow travellers')));
      if (companions.some((p) => Number(p['together']) >= 2))
        page.append(
          h(
            'p',
            {},
            tr(
              '“Nghe tiếng giày ấy là tôi biết mình còn người giữ lưng.”',
              '“I know that footfall. Someone still watches my back.”',
            ),
          ),
        );
      for (const p of companions) {
        const peer = text(p['member']);
        const trips = peer ? tr('Cùng đi ', 'Trips together  ') + text(p['trips']) + '  /  ' : '';
        page.append(
          h(
            'div',
            { class: 'legacy-line' },
            peer ? name(peer) : tr('Lữ khách ẩn danh', 'Unnamed Wayfarer'),
            h('span', {}, trips + tr('Có trận thắng chung ', 'With a shared win  ') + text(p['together'])),
          ),
        );
      }
    }
    page.append(h('h3', {}, tr('Chuyến gần đây', 'Recent expeditions')));
    for (const t of list(hero['recent'])) {
      const details = [date(t['at']), location(text(t['route'])), display(text(t['tier']))].filter(Boolean);
      const ending = t['fallen']
        ? tr('Hy sinh', 'Fallen')
        : ((currentLocale() === 'vi'
            ? (
                {
                  full_extraction: 'Hoàn tất',
                  partial_extraction: 'Rút sớm',
                  desperate_retreat: 'Rút lui',
                  party_wipe: 'Toàn đội ngã xuống',
                } as Record<string, string>
              )[text(t['ending'])]
            : undefined) ?? display(text(t['ending'])));
      page.append(
        h(
          'div',
          { class: 'legacy-line' },
          details.join('  /  '),
          h('span', {}, ending + (t['relief'] ? '   −' + text(t['relief']) + ' Stress' : '')),
        ),
      );
    }
  }
  void call(api, 'GET', shared ? path + '/' + encodeURIComponent(owner) : path, life.signal).then((result) => {
    if (!life.signal.aborted) {
      if (result.ok) render(result.value);
      else error();
    }
  });
}
