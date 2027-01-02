// The state of the four regions (#519), shown on the region map and the Quest Board. Read only: Java decides it.
import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale } from '../../shared/i18n';
import { audio } from '../../render/audio';
import { location } from './legacy';
import { record } from './services';

export interface Region {
  readonly route: string;
  /** Together these order every state of a region: a later cycle, or a later revision in the same cycle. */
  readonly cycle: number;
  readonly revision: number;
  /** 0 calm, 1 stirring, 2 rising, 3 outbreak. */
  readonly stage: number;
  readonly deadline: string | null;
  readonly recovery: string | null;
  /** The outbreak also changes the rules of runs in this region. */
  readonly effects: boolean;
  readonly veins: number;
  readonly victories: number;
}

const tr = (vi: string, en: string) => (currentLocale() === 'vi' ? vi : en);
const count = (v: unknown): v is number => typeof v === 'number' && Number.isInteger(v) && v >= 0;

/** The regions, or none while the World Director is off. Undefined for a malformed reply. */
export function parseWorld(body: unknown): readonly Region[] | undefined {
  if (!record(body) || typeof body['active'] !== 'boolean' || !Array.isArray(body['regions'])) return undefined;
  const regions: Region[] = [];
  for (const row of body['regions'] as unknown[]) {
    if (!record(row)) return undefined;
    const { route, cycle, revision, stage, deadline, recovery, veins, victories } = row;
    if (
      typeof route !== 'string' ||
      !count(cycle) ||
      !count(revision) ||
      !count(stage) ||
      stage > 3 ||
      !count(veins) ||
      !count(victories)
    )
      return undefined;
    if (deadline !== null && (typeof deadline !== 'string' || Number.isNaN(Date.parse(deadline)))) return undefined;
    if (recovery !== null && recovery !== 'grace' && recovery !== 'scar') return undefined;
    regions.push({
      route,
      cycle,
      revision,
      stage,
      deadline,
      recovery,
      effects: row['effects'] === true,
      veins,
      victories,
    });
  }
  return body['active'] ? regions : [];
}

function stageName(stage: number): string {
  if (stage === 3) return tr('Bùng phát', 'Outbreak');
  if (stage === 2) return tr('Trỗi dậy', 'Rising');
  return stage === 1 ? tr('Nảy dấu hiệu', 'Stirring') : tr('Lắng dịu', 'Calm');
}

function reasons(region: Region): string {
  const parts: string[] = [];
  if (region.stage === 3 && region.deadline !== null) {
    const end = new Date(region.deadline).toLocaleString(currentLocale(), { dateStyle: 'short', timeStyle: 'short' });
    parts.push(tr(`Kết thúc chậm nhất ${end}`, `Ends by ${end}`));
    parts.push(
      tr(
        'Hạ thủ lĩnh trong đợt và rút trọn vẹn: thêm 25 vàng, một lần',
        'Slay its boss and fully extract: 25 bonus gold, once',
      ),
    );
  }
  if (region.recovery === 'grace') parts.push(tr('Vừa được dập yên', 'Recently cleared'));
  if (region.recovery === 'scar') parts.push(tr('Đợt trước không dập được', 'The last outbreak was not cleared'));
  if (region.veins > 0)
    parts.push(
      tr(`${String(region.veins)} mạch Dust đã đào trong 24 giờ`, `Dust veins mined in 24 h: ${String(region.veins)}`),
    );
  if (region.victories > 0)
    parts.push(
      tr(
        `${String(region.victories)} lần săn và cứu hộ thành công trong 24 giờ`,
        `Hunts and rescues done in 24 h: ${String(region.victories)}`,
      ),
    );
  return parts.join(' · ');
}

/** A list that fills itself in. It stays hidden while the Director is off or the service gives no usable answer. */
export function worldStatus(api: ApiClient, signal: AbortSignal): HTMLElement {
  const list = h('ul');
  const box = h(
    'section',
    { class: 'world-status', hidden: true, 'aria-label': tr('Tình trạng các vùng', 'State of the regions') },
    list,
  );
  void api.request({ method: 'GET', path: '/sanctuary/world/v1', signal, parse: parseWorld }).then((reply) => {
    if (!reply.ok || reply.value.length === 0) return;
    list.replaceChildren(
      ...reply.value.map((region) =>
        h(
          'li',
          { 'data-stage': String(region.stage) },
          h('strong', {}, `${location(region.route)}: ${stageName(region.stage)}`),
          ' ',
          reasons(region),
        ),
      ),
    );
    box.hidden = false;
  });
  return box;
}

/** Whether `next` may replace `shown`: a late reply never winds the region back. */
export function follows(next: Region, shown: Region | undefined): boolean {
  return !shown || next.cycle > shown.cycle || (next.cycle === shown.cycle && next.revision >= shown.revision);
}

const WATCH_MS = 1500; // #521 asks for a world update within 2 s

/**
 * The region's state during a run, on one line. A new stage is announced once, in text and with a sound. It is news
 * only: the run's rules, contract, objective and layout do not change.
 */
export function watchRegion(api: ApiClient, line: HTMLElement, signal: AbortSignal): void {
  let shown: Region | undefined;
  const tick = async (): Promise<void> => {
    const reply = await api.request({ method: 'GET', path: '/sanctuary/world/v1/run', signal, parse: parseWorld });
    if (signal.aborted) return;
    const next = reply.ok ? reply.value[0] : undefined;
    if (next && follows(next, shown)) {
      if (next.stage !== shown?.stage) {
        const place = location(next.route);
        line.textContent = shown
          ? tr(`${place} chuyển sang ${stageName(next.stage)}.`, `${place} is now: ${stageName(next.stage)}.`)
          : `${place}: ${stageName(next.stage)}.`;
        if (next.effects)
          line.textContent += tr(
            ' Đèn hao thêm mỗi bước. Trừ độ Dễ, quái thường nhanh hơn từ vòng sau và có thể có tuần tra ở phòng chưa vào.',
            ' The lantern burns faster. Above Easy, ordinary foes are faster from the next round and patrols may wait in rooms you have not entered.',
          );
        line.dataset['stage'] = String(next.stage);
        document.body.dataset['unrest'] = String(next.stage);
        audio().region(next.stage);
        if (shown) audio().play('exploration/e12-light-drop.wav', -10);
      }
      shown = next;
    }
    setTimeout(() => void tick(), WATCH_MS);
  };
  void tick();
  signal.addEventListener(
    'abort',
    () => {
      line.textContent = '';
      delete line.dataset['stage'];
      delete document.body.dataset['unrest'];
      audio().region(0);
    },
    { once: true },
  );
}
