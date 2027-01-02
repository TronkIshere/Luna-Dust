import { h } from '../../shared/dom';
import { currentLocale, display, t } from '../../shared/i18n';
import type { ApiClient } from '../../shared/api';
import type { Plan } from './api';
import type { Cleared } from '../../play/traces';
import { call, list, record, text } from './services';

export function cantoPaper(plan: Plan, name: (id: string) => string, follow?: () => void) {
  const vi = currentLocale() === 'vi';
  const info = plan.canto;
  if (!info) return '';
  if (info.status === 'guild_required')
    return h(
      'small',
      { 'data-canto': 'locked' },
      vi
        ? 'Viễn chinh tự do. Mỗi người cần đặt tên Hội Quán để mở truyện chung.'
        : 'Free expedition. Everyone must name their guild to unlock the shared story.',
    );
  if (info.status === 'complete')
    return h(
      'small',
      { 'data-canto': 'complete' },
      vi
        ? 'Cả đội đã hoàn tất Canto I. Đánh lại chỉ nhận thưởng thường.'
        : 'Everyone completed Canto I. Replays pay regular rewards only.',
    );
  if (plan.scenario !== info.route)
    return h(
      'div',
      { 'data-canto': 'free' },
      vi ? 'Viễn chinh tự do. Không tăng tiến độ truyện.' : 'Free expedition. No story progress.',
      follow
        ? h(
            'button',
            { id: 'canto-follow', click: follow },
            (vi ? 'Theo truyện  ' : 'Follow story  ') + display(info.route),
          )
        : '',
    );
  return h(
    'section',
    { class: 'canto-paper', 'data-canto': 'story' },
    h('strong', {}, 'Canto I  /  ' + display(info.route)),
    ...Object.entries(info.roles).map(([id, role]) =>
      h(
        'div',
        { 'data-canto-account': id, 'data-role': role },
        h('span', {}, name(id)),
        h(
          'span',
          {},
          role === 'story'
            ? vi
              ? 'Cốt truyện  +50 vàng lần đầu'
              : 'Story  +50 first-clear gold'
            : vi
              ? 'Hỗ trợ  Thưởng thường'
              : 'Support  Regular loot',
        ),
      ),
    ),
    h(
      'small',
      {},
      vi
        ? 'Hạ boss, hoàn thành mục tiêu chính và rút trọn vẹn. Mỗi người giữ phần chiến lợi phẩm của mình.'
        : 'Defeat the boss, finish the main objective and fully extract. Everyone keeps their own haul.',
    ),
  );
}

// CantoJournal.ROUTES: the story order. `cleared` in the journal counts from the start of it.
const ORDER = ['root_mother', 'moonwatch_beast', 'tide_eye_matriarch', 'tidewarden'];

export function cantoJournal(api: ApiClient, signal: AbortSignal, openGuild: () => void) {
  const vi = currentLocale() === 'vi';
  const summary = h('summary', {}, vi ? 'Nhật ký Canto I' : 'Canto I journal');
  const body = h('div');
  const root = h('details', { id: 'canto-journal' }, summary, body);
  let generation = 0;
  let steps = 0;
  let stilled = false;
  async function refresh(answer?: number) {
    const token = ++generation;
    const result =
      answer === undefined
        ? await call(api, 'GET', '/coop/v1/canto', signal)
        : await call(api, 'POST', '/coop/v1/canto/choice', signal, { scene: 'dlg_merchant_settle.1', answer });
    if (signal.aborted || token !== generation) return;
    body.replaceChildren();
    if (!result.ok) {
      body.append(h('button', { click: () => void refresh() }, t('web.retry')));
      return;
    }
    const data = result.value;
    const route = text(data['route']);
    steps = Number(data['cleared'] ?? 0);
    stilled = data['stilled'] === true;
    root.dataset['route'] = route;
    if (data['status'] === 'guild_required') {
      body.append(
        h(
          'p',
          {},
          vi
            ? 'Hoàn tất phần mở đầu cá nhân và đặt tên Hội Quán để bắt đầu.'
            : 'Complete your personal opening and name your guild to begin.',
        ),
        h('button', { click: openGuild }, t('ui.quest_board.hall')),
      );
      return;
    }
    summary.textContent =
      (vi ? 'Nhật ký Canto I  /  ' : 'Canto I journal  /  ') + (route ? display(route) : vi ? 'Hoàn tất' : 'Completed');
    body.append(
      h(
        'p',
        {},
        vi
          ? 'Mốc riêng của bạn. Tổ đội đi theo mốc chung sớm nhất.'
          : 'Your personal progress. The party follows the earliest shared objective.',
      ),
    );
    const choices = record(data['choices']) ? data['choices'] : {};
    const pick = choices['dlg_merchant_settle.1'];
    const scene = h(
      'details',
      {},
      h('summary', {}, vi ? 'Sổ nợ của thương nhân' : 'The merchant’s ledger'),
      h('p', {}, t('canto1:dlg.merchant_settle.01')),
    );
    for (const [n, line] of ['02', '04'].entries()) {
      const label = t('canto1:dlg.merchant_settle.' + line);
      if (pick === undefined)
        scene.append(h('button', { 'data-answer': String(n), click: () => void refresh(n) }, label));
      else if (n === pick)
        scene.append(
          h('strong', { 'data-chosen': String(n) }, label),
          h('p', {}, t('canto1:dlg.merchant_settle.' + (n === 0 ? '03' : '05'))),
        );
    }
    body.append(scene);
    for (const row of list(data['history'])) {
      const label = row['advanced']
        ? vi
          ? 'Hoàn thành  +50 vàng'
          : 'Cleared  +50 gold'
        : row['boss_defeated']
          ? row['ending'] === 'full_extraction' && row['objective_done']
            ? vi
              ? 'Hỗ trợ thành công'
              : 'Supported'
            : vi
              ? 'Đã hạ boss, cần đi lại'
              : 'Boss defeated, retry required'
          : vi
            ? 'Chưa hạ boss'
            : 'Boss still alive';
      const calm = row['stilled'] ? (vi ? '  /  Xoa dịu, không giết' : '  /  Stilled, not slain') : '';
      body.append(
        h('p', { 'data-entry': text(row['expedition']) }, display(text(row['route'])) + '  /  ' + label + calm),
      );
    }
  }
  const cleared = (boss: string): Cleared =>
    ORDER.indexOf(boss) < 0 || ORDER.indexOf(boss) >= steps
      ? ''
      : stilled && boss === 'tidewarden'
        ? 'stilled'
        : 'defeated';
  return { root, refresh, cleared };
}
