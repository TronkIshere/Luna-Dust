// The Quest Board offline preview (#450 R27), ported from quest_board_fixture.gd: the read contract
// (contracts/quest-board/v1.md) answered from fixed papers. No post represents a live action.
import type { BoardDetail, BoardPage, BoardSource } from './quest-board';

const PAGE_SIZE = 6;
const POSTS: readonly (readonly [string, string, string, string])[] = [
  ['well', 'expedition', 'Ossuary Well', 'Giếng Hài Cốt'],
  ['lanterns', 'event', 'Lantern night', 'Đêm đèn Hội Quán'],
  ['oath', 'bounty', 'Oathbreaker', 'Kẻ bỏ lời thề'],
  ['well_party', 'recruitment', 'Company for the Well', 'Tìm đội xuống Giếng Hài Cốt'],
  ['survey', 'expedition', 'Survey the Pillared Hall', 'Khảo sát Sảnh Cột'],
  ['yard', 'notice', 'East practice yard', 'Lối vào sân tập phía đông'],
  ['tide', 'expedition', 'Below the tide marks', 'Dấu triều dưới hang'],
  ['tide_party', 'recruitment', 'Tidecaves company', 'Tìm đội đi Hang Triều'],
  ['drill', 'event', 'Rescue drill', 'Buổi tập cứu viện'],
  ['deserter', 'bounty', "Deserter's trail", 'Dấu vết kẻ đào ngũ'],
  ['supplies', 'notice', 'Supply counter moved', 'Quầy vật tư dời chỗ'],
  ['fair', 'event', 'Sanctuary fair', 'Chợ phiên Sanctuary'],
  ['rescue', 'expedition', 'Rescue company', 'Đội cứu viện'],
  ['thief', 'bounty', 'Hallway thief', 'Kẻ cướp hành lang đá'],
  ['survey_party', 'recruitment', 'Survey with a guide', 'Khảo sát cùng người dẫn đường'],
  ['stories', 'event', 'Tidecaves tales', 'Chuyện kể từ Hang Triều'],
  ['gate', 'notice', 'South gate lanterns repaired', 'Đèn cổng nam đã sửa'],
  ['rescue_party', 'recruitment', 'Evening rescue company', 'Tổ cứu viện ca tối'],
];
const EXPEDITIONS: Readonly<Record<string, readonly [string, string, number, number, number, number, string, string]>> =
  {
    well: [
      'Hard',
      'Khó',
      60,
      75,
      42,
      3,
      'Clear two root nests before facing Root-Mother.',
      'Dọn hai ổ rễ trước khi đối đầu Root-Mother.',
    ],
    survey: ['Easy', 'Dễ', 20, 30, 12, 1, 'Record the root marks in the Pillared Hall.', 'Ghi lại dấu rễ ở Sảnh Cột.'],
    tide: [
      'Medium',
      'Vừa',
      30,
      45,
      24,
      2,
      'Read the tide marks and return via the dry passage.',
      'Đọc dấu triều rồi rút qua lối còn khô.',
    ],
    rescue: [
      'Hard',
      'Khó',
      25,
      40,
      18,
      0,
      'Open a route to the rescue camp together.',
      'Phối hợp mở đường tới trại cứu viện.',
    ],
  };

const fact = (key: string, label: string, value: string) => ({ key, label, value });

function detail(row: (typeof POSTS)[number], vi: boolean): Omit<BoardDetail, 'id' | 'kind' | 'title' | 'status'> {
  const [id, kind, en, viTitle] = row;
  const pick = (a: string, b: string) => (vi ? b : a);
  switch (kind) {
    case 'expedition': {
      const e = EXPEDITIONS[id];
      if (!e) break;
      const difficulty = pick(e[0], e[1]);
      const duration = `${String(e[2])}–${String(e[3])} ${pick('min', 'phút')}`;
      return {
        summary: `${difficulty} · ${duration}`,
        body: pick(e[6], e[7]),
        subject_id: `preview:${id}`,
        facts: [
          fact('difficulty', pick('Difficulty', 'Độ khó'), difficulty),
          fact('duration', pick('Duration', 'Thời lượng'), duration),
          fact('reward', pick('Completion reward', 'Thưởng hoàn tất'), `${String(e[4])} ${pick('gold', 'vàng')}`),
          fact(
            'partial_reward',
            pick('Partial extraction', 'Rút sớm'),
            pick('Secured loot', 'Chiến lợi phẩm đã bảo toàn'),
          ),
          fact(
            'minimum_players',
            pick('Minimum players', 'Người chơi tối thiểu'),
            e[5] > 0 ? '1 solo / 2 co-op' : '2 co-op',
          ),
          fact(
            'minimum_ready_characters',
            pick('Minimum ready characters', 'Nhân vật sẵn sàng tối thiểu'),
            e[5] > 0 ? `${String(e[5])} solo / 4 co-op` : '4 co-op',
          ),
          fact(
            'hazards',
            pick('Known hazards', 'Nguy cơ đã biết'),
            pick('Light loss, patrols', 'Hao ánh sáng, tuần tra'),
          ),
          fact(
            'survival_risk',
            pick('Survival estimate', 'Cơ hội rút sống'),
            pick('Insufficient data', 'Chưa đủ dữ liệu'),
          ),
        ],
      };
    }
    case 'event':
      return {
        summary: `20:00 · ${pick('Guild Hall', 'Hội Quán')}`,
        body: pick('Meet the other companies by the hearth.', 'Gặp các đội thám hiểm bên lò sưởi.'),
        subject_id: `preview:${id}`,
        facts: [
          fact('starts_at', pick('Server time', 'Giờ máy chủ'), '20:00'),
          fact('venue', pick('Venue', 'Địa điểm'), pick('Guild Hall', 'Hội Quán')),
          fact('capacity', pick('Capacity', 'Sức chứa'), '12'),
        ],
      };
    case 'recruitment':
      return {
        summary: pick('1 seat left · 21:00', 'Còn 1 chỗ · 21:00'),
        body: pick('One player needed to bring two characters.', 'Tìm thêm một người điều khiển hai nhân vật.'),
        subject_id: `preview:${id}`,
        facts: [
          fact('contract', pick('Contract', 'Khế ước'), pick(en, viTitle)),
          fact('open_seats', pick('Open seats', 'Chỗ trống'), '1/2'),
          fact('departure', pick('Departure', 'Giờ dự kiến'), '21:00'),
        ],
      };
    case 'bounty':
      return {
        summary: pick('18 gold reward', 'Thưởng 18 vàng'),
        body: pick('A bounty for the designated hunt area.', 'Nhận truy nã tại khu vực săn chỉ định.'),
        subject_id: `preview:${id}`,
        facts: [
          fact('target', pick('Target', 'Mục tiêu'), pick(en, viTitle)),
          fact('area', pick('Area', 'Khu vực'), 'Ancient Ruins'),
          fact('reward', pick('Reward', 'Tiền thưởng'), pick('18 gold', '18 vàng')),
          fact('deadline', pick('Deadline', 'Hạn nhận'), '22:00'),
        ],
      };
    default:
      break;
  }
  return {
    summary: pick('Guild Hall notice', 'Tin từ Hội Quán'),
    body: pick(en, viTitle),
    subject_id: `preview:${id}`,
    facts: [
      fact('publisher', pick('Publisher', 'Người đăng'), pick('Registrar', 'Thư ký')),
      fact('scope', pick('Scope', 'Phạm vi'), 'Sanctuary'),
    ],
  };
}

const summary = (row: (typeof POSTS)[number], locale: string) => ({
  id: row[0],
  kind: row[1],
  title: locale === 'vi' ? row[3] : row[2],
  summary: detail(row, locale === 'vi').summary,
  status: 'open',
});

export const fixtureBoard: BoardSource = {
  hosted: null,
  page(kind, locale, cursor): Promise<BoardPage> {
    const posts = POSTS.filter((row) => kind === 'all' || row[1] === kind).map((row) => summary(row, locale));
    const offset = Number(cursor || 0);
    const end = Math.min(offset + PAGE_SIZE, posts.length);
    return Promise.resolve({
      revision: 'preview-1',
      page: Math.floor(offset / PAGE_SIZE) + 1,
      total: posts.length,
      previous_cursor: offset > 0 ? String(offset - PAGE_SIZE) : null,
      next_cursor: end < posts.length ? String(end) : null,
      posts: posts.slice(offset, end),
    });
  },
  post(id, locale): Promise<BoardDetail | null> {
    const row = POSTS.find((r) => r[0] === id);
    return Promise.resolve(row ? { ...summary(row, locale), ...detail(row, locale === 'vi') } : null);
  },
};
