import { h } from './dom';
import { currentLocale, t } from './i18n';
import type { BoardDetail } from './quest-board';
import './contract-paper.css';

export interface Writ {
  type: 'hunt' | 'rescue';
  reward: number;
  difficulty: string;
  hazard: string;
  location: string;
  required: string;
  optional: string;
  publisher: string;
  deadline: string;
}
const walls = import.meta.glob<string>(
  '../../../game/assets/art/environment/{ruins/boss_ossuary_well,ruins/boss_moonwatch,stages/boss_tide_matriarch,stages/boss_tidewarden_grotto}/combat/far_wall.png',
  { eager: true, import: 'default' },
);
const scenes: Record<string, string> = {
  'canto1:root_mother': 'boss_ossuary_well',
  'canto1:moonwatch_beast': 'boss_moonwatch',
  'canto1:tide_eye_matriarch': 'boss_tide_matriarch',
  'canto1:tidewarden': 'boss_tidewarden_grotto',
};
export function contractPaper(post: BoardDetail, w: Writ, prior?: Writ) {
  const vi = currentLocale() === 'vi';
  const row = (key: string, label: string, value: string) =>
    h('div', {}, h('dt', { 'data-fact': key }, label), h('dd', {}, value));
  const art =
    Object.entries(walls).find(([path]) =>
      path.includes('/' + (scenes[post.subject_id ?? ''] ?? 'boss_ossuary_well') + '/'),
    )?.[1] ?? '';
  const rescue = w.type === 'rescue';
  const coin = (amount: number) => String(amount) + (vi ? ' vàng' : ' gold');
  const expire = new Date(w.deadline).toLocaleString(vi ? 'vi-VN' : 'en-GB', {
    dateStyle: 'short',
    timeStyle: 'short',
  });
  return h(
    'article',
    { class: 'writ', 'data-writ': w.type },
    h(
      'div',
      { class: 'writ-head' },
      h('span', { class: 'wax', 'aria-hidden': 'true' }),
      h(
        'div',
        {},
        h(
          'div',
          { class: 'writ-type' },
          rescue ? (vi ? 'Lệnh cứu hộ' : 'Rescue writ') : vi ? 'Lệnh săn' : 'Hunt writ',
          '   /   ',
          w.publisher,
        ),
        h('h3', { title: post.title, tabindex: '0' }, post.title),
      ),
      h(
        'div',
        { class: 'writ-expiry' },
        h('strong', {}, t('ui.quest_board.' + post.status)),
        h('small', {}, vi ? 'Hạn nhận' : 'Accept by'),
        expire,
      ),
    ),
    h(
      'div',
      { class: 'writ-body' },
      h(
        'section',
        { tabindex: '0' },
        h('figure', {}, h('img', { src: art, alt: '' }), h('figcaption', {}, w.location)),
        h('p', {}, post.body),
        h('h4', {}, vi ? 'Bắt buộc' : 'Required'),
        h('p', {}, w.required),
        h('h4', {}, vi ? 'Tùy chọn' : 'Optional'),
        h('p', {}, w.optional),
      ),
      h(
        'section',
        { class: 'writ-terms', tabindex: '0' },
        h(
          'dl',
          {},
          row('difficulty', vi ? 'Độ khó' : 'Difficulty', w.difficulty),
          row('duration', vi ? 'Thời lượng' : 'Duration', vi ? 'Chưa đo' : 'Unmeasured'),
          row('minimum_players', vi ? 'Người tối thiểu' : 'Min. players', '1'),
          row(
            'minimum_ready_characters',
            vi ? 'Nhân vật sẵn sàng' : 'Ready heroes',
            vi ? '4 mỗi người' : '4 per player',
          ),
          row('survival', vi ? 'Sống sót' : 'Survival', vi ? 'Chưa đủ dữ liệu' : 'Not enough data'),
          row('reward', vi ? 'Thưởng hợp đồng' : 'Contract reward', coin(w.reward)),
        ),
        h('p', { class: 'writ-hazard' }, '◆  ', w.hazard),
      ),
    ),
    prior
      ? h(
          'div',
          { class: 'writ-change', role: 'alert' },
          h('strong', {}, vi ? 'Điều kiện đã đổi' : 'Terms changed'),
          h('s', {}, prior.hazard + ' / ' + coin(prior.reward)),
          h('span', {}, w.hazard + ' / ' + coin(w.reward)),
        )
      : null,
  );
}
