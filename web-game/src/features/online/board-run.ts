import { call, record, list, text } from './services';
import type { ApiClient } from '../../shared/api';
import type { Preparation } from '../../shared/quest-board';
import { currentLocale, t, display } from '../../shared/i18n';
import { h } from '../../shared/dom';
import type { Reply } from '../../local/session';

const history = '/sanctuary/quest-board/v1/contracts';
export async function activeWrit(api: ApiClient, signal: AbortSignal) {
  const result = await call(api, 'GET', history, signal);
  return result.ok ? list(result.value['contracts']).find((c) => c['status'] === 'active') : undefined;
}
export async function contractLine(api: ApiClient, signal: AbortSignal, session?: string) {
  const result = await call(api, 'GET', history, signal);
  const row = result.ok
    ? list(result.value['contracts']).find((c) => (session ? c['session'] === session : c['status'] === 'active'))
    : null;
  if (!row) return '';
  const vi = currentLocale() === 'vi';
  const label =
    row['status'] === 'active'
      ? vi
        ? 'Đã xuất phát · Quyền thưởng còn hiệu lực'
        : 'Departed · Reward protected'
      : row['status'] === 'paid'
        ? vi
          ? 'Đã nhận thưởng'
          : 'Paid'
        : vi
          ? 'Không hoàn thành'
          : 'Failed';
  const objective =
    row['objective'] === 'rescue' ? (vi ? 'Tìm thẻ đồng' : 'Recover the tag') : vi ? 'Lệnh săn' : 'Hunt';
  return (
    objective +
    ' / ' +
    label +
    ' / ' +
    (row['status'] === 'failed' ? '0' : text(row['reward'])) +
    (vi ? ' vàng' : ' gold')
  );
}
export function prepareSolo(
  plan: Preparation,
  roster: string[],
  signal: AbortSignal,
  launch: (tier: string, party: string[]) => void,
) {
  const vi = currentLocale() === 'vi';
  const tier = h(
    'select',
    { 'aria-label': t('ui.sanctuary.difficulty') },
    ...['easy', 'medium', 'hard', 'hell'].map((id) => h('option', { value: id }, t('ui.tier.' + id))),
  );
  const picks = roster.map((id, i) => h('input', { type: 'checkbox', value: id, checked: i < 4 }));
  const chosen = () => picks.filter((p) => p.checked).map((p) => p.value);
  const dialog = h('dialog', { id: 'board-solo', class: 'panel', keydown: (e) => e.stopPropagation() });
  const start = h(
    'button',
    {
      id: 'board-launch',
      click: () => {
        const ids = chosen();
        if (ids.length === 4) {
          dialog.close();
          launch(tier.value, ids);
        }
      },
    },
    vi ? 'Xuất phát' : 'Depart',
  );
  const update = () => {
    start.disabled = chosen().length !== 4;
  };
  dialog.append(
    h('h2', {}, plan.writ?.location ?? display(plan.route)),
    tier,
    h('p', {}, vi ? 'Chọn 4 nhân vật sẵn sàng' : 'Choose 4 ready Wayfarers'),
    ...picks.map((p) => h('label', { change: update }, p, display(p.value) + '  #' + text(p.value.split('_').pop()))),
    h('p', {}, plan.writ?.required ?? ''),
    start,
    h('button', { click: () => dialog.close() }, t('ui.common.back')),
  );
  update();
  const close = () => dialog.close();
  signal.addEventListener('abort', close, { once: true });
  dialog.onclose = () => {
    dialog.remove();
    signal.removeEventListener('abort', close);
  };
  document.body.append(dialog);
  dialog.showModal();
}

// Solo contracts use the same sequenced authority as the desktop client. Always re-read after a lost response.
export function soloTransport(api: ApiClient, signal: AbortSignal, session: string) {
  const path = '/expeditions/' + encodeURIComponent(session);
  let revision = 0;
  const base = () => ({
    request_id: crypto.randomUUID(),
    session_id: session,
    versions: { contract: 'v2', rules: 'p3', content: 'p3' },
  });
  const accept = (reply: Reply) => {
    if (reply.revision !== undefined) revision = reply.revision;
    return reply;
  };
  async function resume(): Promise<Reply> {
    const r = await call(api, 'POST', '/expeditions/queries', signal, {
      ...base(),
      type: 'query_request',
      query: { type: 'get_view' },
    });
    return r.ok && record(r.value['view'])
      ? accept({ ...r.value, type: 'command_result' })
      : { type: 'error', code: 'unavailable' };
  }
  async function send(cmd: Record<string, unknown>, paper?: string): Promise<Reply> {
    const seq = await call(api, 'GET', '/expeditions/active', signal);
    if (!seq.ok) return { type: 'error', code: 'unavailable' };
    const command = {
      ...base(),
      type: 'command_request',
      expected_revision: revision,
      idempotency_key: crypto.randomUUID(),
      command: cmd,
    };
    const result = await call(api, 'POST', path + '/commands', signal, {
      seq: Number(seq.value['last_seq']) + 1,
      command,
      ...(paper ? { quest_paper_id: paper } : {}),
    });
    if (result.ok) return accept(result.value as unknown as Reply);
    if (result.failure.kind === 'rejected') return { type: 'error', code: result.failure.code };
    return resume();
  }
  async function presentation(rev: number, skill?: string, target?: string) {
    const params = new URLSearchParams({ revision: String(rev) });
    if (skill && target) {
      params.set('skill', skill);
      params.set('target', target);
    }
    const r = await call(api, 'GET', path + '/presentation/v1?' + params.toString(), signal);
    return r.ok ? r.value : {};
  }
  return { resume, send, presentation };
}
