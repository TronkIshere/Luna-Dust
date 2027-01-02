// Which exported combat sheet draws a fighter (#445), as CharacterArt.frames and PlaceholderArt.enemy_frames.

export interface Fighter {
  readonly id: string;
  readonly side: 'party' | 'enemy';
  readonly rank: number;
  readonly boss_phase?: number;
  readonly rank_size?: number;
  readonly type_id?: string;
  readonly hp: number;
  readonly max_hp: number;
  readonly dead: boolean;
}

const RECRUITS = ['knight', 'rogue', 'barber', 'dustreader', 'priestess'];

/** The class sheet of a party member (CharacterArt._portrait_id and _recruit_id); hires from ordinal 5 alternate. */
export function fighterArt(id: string): string {
  let base = id.replace(/^canto1:/, '').replace('barber_surgeon', 'barber');
  const suffix = /_(\d+)$/.exec(base)?.[1];
  if (suffix !== undefined) base = base.slice(0, -suffix.length - 1);
  if (base === 'knight_heavy') base = 'knight';
  if (suffix !== undefined && Number(suffix) >= 5 && RECRUITS.includes(base))
    return `fighter.${base}_r${String(1 + ((Number(suffix) - 5) % 2))}`;
  return `fighter.${base}`;
}

/** The enemy sheet by type (#288), else by combat id without its ordinal. */
export function foeArt(fighter: Pick<Fighter, 'id' | 'type_id'>): string {
  return `foe.${(fighter.type_id ?? fighter.id).replace(/^canto1:/, '').replace(/_\d+$/, '')}`;
}
