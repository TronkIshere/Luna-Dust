// The state of the four regions (#519), shown on the region map and the Quest Board. Read only: Java decides it.
import type { ApiClient } from '../../shared/api';
import { h } from '../../shared/dom';
import { currentLocale } from '../../shared/i18n';
import { location } from './legacy';
import { record } from './services';

export interface Region {
  readonly route: string;
  /** 0 calm, 1 stirring, 2 rising, 3 outbreak. */
  readonly stage: number;
  readonly deadline: string | null;
  readonly recovery: string | null;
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
    const { route, stage, deadline, recovery, veins, victories } = row;
    if (typeof route !== 'string' || !count(stage) || stage > 3 || !count(veins) || !count(victories)) return undefined;
    if (deadline !== null && (typeof deadline !== 'string' || Number.isNaN(Date.parse(deadline)))) return undefined;
    if (recovery !== null && recovery !== 'grace' && recovery !== 'scar') return undefined;
    regions.push({ route, stage, deadline, recovery, veins, victories });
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
