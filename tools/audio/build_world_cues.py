"""Render the remaining Canto I one-shot SFX from authored Pulse recipes."""

import argparse
from array import array
from collections.abc import Iterator
from dataclasses import dataclass, replace
from hashlib import sha256
import json
import math
from pathlib import Path
import re
import sys
import wave
from zlib import crc32

from build_intent_cues import RATE, Pulse, render


@dataclass(frozen=True)
class Cue:
    inventory: str
    path: str
    pulses: tuple[Pulse, ...]
    subject: str = ''
    event: str = ''


EXPLORATION = {
    'e02-running-armour': (Pulse(0, .09, 560, 280, .35, .7), Pulse(.072, .11, 715, 540, .55, .36)),
    'e03-item-pickup': (Pulse(0, .11, 427, 643, .18, .14),),
    'e04-dust-pickup': (Pulse(0, .14, 588, 622), Pulse(.09, .2, 880, 932, .17)),
    'e05-chest-open': (Pulse(0, .10, 375, 200, .35, 1.1), Pulse(.11, .31, 165, 80, .07, 1.8)),
    'e06-chest-forced': (Pulse(0, .09, 465, 100, .13, 3.3), Pulse(.10, .19, 155, 68, .25, 2.8)),
    'e07-door-open': (Pulse(0, .08, 293, 140, .19, .95), Pulse(.075, .44, 157, 108, .35, 1.4)),
    'e07-door-locked': (Pulse(0, .07, 516, 298, .44, 1.0), Pulse(.10, .09, 416, 218, .42, .8)),
    'e07-door-broken': (Pulse(0, .12, 151, 63, .08, 3.4), Pulse(.081, .29, 108, 48, .08, 2.5)),
    'e08-glowing-trapdoor': (Pulse(0, .24, 184, 97, .24, 1.65), Pulse(.15, .43, 389, 798, .06, .6)),
    'e09-curio-search': (Pulse(0, .17, 219, 113, .10, 2.0), Pulse(.16, .10, 312, 262, .08, 1.75)),
    'e10-trap-trigger': (Pulse(0, .07, 1000, 627, .35, .9), Pulse(.068, .16, 301, 88, .23, 2.8)),
    'e11-lantern-refuel': (Pulse(0, .30, 228, 138, .07, 2.0), Pulse(.27, .20, 309, 484, .21, 1.5)),
    'e12-light-drop': (Pulse(0, .36, 417, 139, .38, .26), Pulse(.13, .28, 171, 68, .21, .85)),
    'e14-camp-setup': (Pulse(0, .13, 132, 74, .14, 2.4), Pulse(.17, .32, 102, 60, .10, 2.3)),
    'e15-party-spotted': (Pulse(0, .15, 476, 832, .24), Pulse(.16, .19, 595, 945, .24)),
    'e16-foe-chase': (Pulse(0, .09, 135, 82, .36, 1.4), Pulse(.10, .09, 152, 79, .36, 2.0), Pulse(.196, .20, 183, 76, .34, 1.7)),
    'e17-first-strike': (Pulse(0, .17, 571, 200, .25, .55), Pulse(.125, .15, 335, 105, .17, 1.7)),
    'e18-corpse-looting': (Pulse(0, .18, 173, 103, .18, 1.9), Pulse(.205, .15, 386, 273, .27, .37)),
}

SURFACES = {
    'stone': (217, 1.2), 'wet-stone': (269, 2.1), 'wood': (136, .75), 'dirt': (107, 2.6),
}

SPECIAL = {
    's02-break-sting': (Pulse(0, .28, 237, 133, .64, .43), Pulse(.16, .46, 332, 102, .70, 1.75)),
    's03-clarity-sting': (Pulse(0, .22, 330, 347), Pulse(.12, .28, 494, 522, .07), Pulse(.24, .30, 660, 679, .09)),
    's04-interface-glitch': (Pulse(0, .072, 711, 288, .52, 2.4), Pulse(.102, .05, 1017, 300, .49, .88), Pulse(.20, .12, 536, 230, .63, 1.8)),
    's06-armour-resonance': (Pulse(0, .12, 374, 318, .21, .28), Pulse(.078, .46, 440, 447, .38), Pulse(.145, .54, 663, 660, .12)),
    's07-boss-phase-change': (Pulse(0, .33, 104, 59, .39, .91), Pulse(.21, .38, 145, 243, .68, .81)),
    's08-sealed-boss-room': (Pulse(0, .22, 155, 69, .62, 1.5), Pulse(.27, .34, 101, 89, .21, 1.35)),
    's09-extraction-warning': (Pulse(0, .14, 588, 544, .13), Pulse(.24, .14, 588, 544, .13), Pulse(.48, .20, 595, 622, .14)),
    's10-bounty-posted': (Pulse(0, .08, 339, 210, .13, 1.7), Pulse(.098, .20, 460, 548, .27)),
    's11-retreat': (Pulse(0, .21, 325, 149, .28, 1.4), Pulse(.15, .26, 190, 78, .17, 1.6)),
    's12-gear-expiring': (Pulse(0, .14, 396, 355, .31), Pulse(.25, .15, 357, 286, .39)),
    's12-gear-burned': (Pulse(0, .34, 170, 87, .06, 3.4), Pulse(.24, .39, 102, 51, .09, 3.2)),
    's13-tide-rise-tick': (Pulse(0, .08, 370, 455, .20, .43), Pulse(.06, .10, 207, 306, .12, .77)),
    's13-high-tide-surge': (Pulse(0, .86, 119, 53, .08, 3.8), Pulse(.29, .50, 233, 72, .11, 3.6)),
    's14-heart-calm': (Pulse(0, .28, 164, 164, .12), Pulse(.14, .36, 247, 247, .15)),
    's14-heart-uneasy': (Pulse(0, .16, 170, 146, .23), Pulse(.19, .27, 175, 168, .25)),
    's14-heart-distressed': (Pulse(0, .15, 178, 133, .37), Pulse(.15, .22, 194, 126, .40, .5), Pulse(.34, .16, 185, 123, .49)),
    's14-heart-fraying': (Pulse(0, .11, 191, 116, .59, .9), Pulse(.121, .12, 216, 108, .62, 1.1), Pulse(.254, .26, 235, 107, .78, 1.2)),
    's14-heart-stilled': (Pulse(0, .42, 248, 247, .18), Pulse(.17, .61, 164, 164, .14), Pulse(.34, .74, 82, 82, .10)),
    's15-root-bed-oil': (Pulse(0, .23, 180, 95, .10, 2.7), Pulse(.19, .37, 214, 406, .19, 1.6)),
    's15-oculus-bright': (Pulse(0, .19, 155, 99, .24, 2.0), Pulse(.14, .29, 368, 644, .23, .3)),
    's15-oculus-dark': (Pulse(0, .19, 155, 99, .24, 2.0), Pulse(.14, .29, 500, 188, .25, .47)),
    's15-sluice-drain': (Pulse(0, .17, 146, 75, .34, 1.6), Pulse(.16, .63, 244, 84, .17, 3.0)),
    's16-moonwatch-links': (Pulse(0, .11, 754, 418, .58, 1.5), Pulse(.18, .145, 685, 338, .60, 1.6), Pulse(.39, .20, 538, 193, .57, 2.9)),
    's17-lamp-keeper-dim': (Pulse(0, .24, 564, 224, .33, .79), Pulse(.185, .22, 231, 120, .61, .57)),
    's18-carving-crumbles': (Pulse(0, .23, 255, 119, .11, 3.6), Pulse(.25, .15, 170, 77, .13, 3.4), Pulse(.40, .36, 130, 49, .08, 3.7)),
    's19-teal-fire-ignites': (Pulse(0, .25, 101, 55, .06, 3.5), Pulse(.14, .46, 255, 433, .27, .9)),
}

KITS = {
    'awakened': 'K01', 'julian': 'K02', 'alice': 'K03', 'knight': 'K04', 'rogue': 'K05',
    'barber': 'K06', 'dustreader': 'K07', 'priestess': 'K08',
}

# The action palette follows the primary VFX listed in the approved skill specification.
SKILL_EFFECTS = {
    'amber_haze': (Pulse(0, .33, 287, 175, .31, 1.4),),
    'bleed': (Pulse(0, .10, 365, 144, .26, 1.2), Pulse(.11, .13, 184, 86, .11, 1.8)),
    'blight_crystals': (Pulse(0, .14, 330, 290, .74, .85), Pulse(.13, .29, 423, 242, .62, 1.4)),
    'dust_bolt': (Pulse(0, .15, 312, 836, .24, .66), Pulse(.135, .14, 740, 390, .21, 1.1)),
    'dust_dissolve': (Pulse(0, .44, 480, 119, .56, 2.5), Pulse(.24, .41, 301, 84, .31, 2.5)),
    'guard_ring': (Pulse(0, .14, 206, 223, .54, .26), Pulse(.12, .22, 423, 414, .25)),
    'heal_glow': (Pulse(0, .19, 328, 414, .11), Pulse(.10, .23, 495, 594, .16)),
    'impact_sparks': (Pulse(0, .11, 786, 421, .61, .49), Pulse(.06, .11, 443, 331, .51)),
    'knife_throw': (Pulse(0, .13, 250, 729, .33, .38), Pulse(.13, .13, 911, 661, .22, .61)),
    'mark_sigil': (Pulse(0, .15, 528, 361, .18), Pulse(.18, .12, 528, 364, .18)),
    'powder_scatter': (Pulse(0, .23, 406, 237, .09, 3.2), Pulse(.12, .24, 544, 804, .26, .78)),
    'prayer_halo': (Pulse(0, .28, 247, 262, .10), Pulse(.13, .30, 349, 392, .10), Pulse(.28, .32, 493, 524, .08)),
    'rally_arcs': (Pulse(0, .15, 240, 363, .37), Pulse(.14, .28, 337, 451, .31)),
    'reveal_rings': (Pulse(0, .11, 589, 631, .15), Pulse(.14, .11, 708, 759, .15), Pulse(.29, .17, 747, 819, .18)),
    'silver_seams': (Pulse(0, .19, 598, 342, .53, .75), Pulse(.15, .28, 694, 527, .45, 1.2)),
    'slash_arc': (Pulse(0, .16, 441, 164, .25, 1.15),),
    'smoke_step': (Pulse(0, .22, 169, 80, .14, 2.4), Pulse(.12, .23, 275, 98, .34, 1.8)),
    'stone_dust': (Pulse(0, .12, 218, 89, .23, 2.8), Pulse(.08, .16, 157, 62, .19, 2.1)),
    'stun_stars': (Pulse(0, .11, 880, 622, .52, .55), Pulse(.085, .24, 583, 552, .24)),
    'threads': (Pulse(0, .19, 344, 510, .14), Pulse(.14, .23, 592, 447, .14)),
    'thrust_streak': (Pulse(0, .10, 241, 685, .17, .53), Pulse(.094, .085, 645, 233, .28, .91)),
}

# Fundamental, grit and signature texture follow the enemy's authored anatomy or attack.
ENEMY_TEXTURES = {
    'repeater': (201, .55, 'slash_arc'), 'dust_root': (122, 2.2, 'blight_crystals'),
    'lamp_keeper': (246, .71, 'dust_bolt'), 'crystal_sentinel': (199, .91, 'stone_dust'),
    'ossuary_hound': (156, 1.8, 'thrust_streak'), 'root_mother': (81, 2.2, 'blight_crystals'),
    'moonwatch_beast': (94, 2.55, 'impact_sparks'), 'tide_eye': (282, 1.18, 'mark_sigil'),
    'maddened_merfolk': (186, .97, 'slash_arc'), 'shellback': (136, 2.7, 'stone_dust'),
    'tide_caller': (294, .57, 'reveal_rings'), 'dust_drowned_miner': (154, 1.65, 'silver_seams'),
    'tide_eye_matriarch': (147, 1.35, 'reveal_rings'), 'tidewarden': (66, 1.87, 'guard_ring'),
}


def load_json(root: Path, path: str) -> dict:
    return json.loads((root / path).read_text(encoding='utf-8'))


def skill_cues(root: Path) -> Iterator[Cue]:
    skill_art = load_json(root, 'game/assets/art/skills/skill_art.json')['skills']
    classes = load_json(root, 'content/cantos/canto_01/classes.json')
    kits = classes['classes'] + classes['prologue']['kits']
    content_ids = {skill['id'] for kit in kits for skill in kit['skills']}
    spec = (root / 'docs/art/specs/skills.md').read_text(encoding='utf-8')
    sections = re.findall(r'^### `(canto1:[a-z0-9_]+)`\n(.*?)(?=^##|\Z)', spec, re.M | re.S)
    if content_ids != set(skill_art) or content_ids != {skill_id for skill_id, _ in sections}:
        raise ValueError('Canto skill content, art and specification IDs differ')
    for skill_id, section in sections:
        effect = re.search(r'^\| VFX library \| `fx_([a-z_]+)', section, re.M)[1]
        owner = skill_art[skill_id]['owner']
        # Small stable per-skill variation keeps each cue distinct within the same texture family.
        variant = crc32(skill_id.encode())
        pitch = .91 + .18 * (variant % 97) / 96
        length = .92 + .16 * ((variant >> 8) % 71) / 70
        pulses = tuple(replace(pulse, length=round(pulse.length * length, 4),
                               start_hz=round(pulse.start_hz * pitch), end_hz=round(pulse.end_hz * pitch))
                       for pulse in SKILL_EFFECTS[effect])
        slug = skill_id.split(':', 1)[1].replace('_', '-')
        yield Cue(KITS[owner], f'skills/{slug}.wav', pulses, skill_id, 'use')


def enemy_cues(root: Path) -> Iterator[Cue]:
    enemies = load_json(root, 'content/cantos/canto_01/enemies.json')['enemies']
    if {enemy['id'].split(':', 1)[1] for enemy in enemies} != set(ENEMY_TEXTURES):
        raise ValueError('Enemy sound profiles do not match the Canto roster')
    for enemy in enemies:
        enemy_id = enemy['id']
        stem = enemy_id.split(':', 1)[1]
        pitch, grit, effect = ENEMY_TEXTURES[stem]
        boss = enemy['kind'] == 'boss'
        recoil = (Pulse(0, .15, pitch * 2, pitch // 2, .27, grit),)
        ending = (Pulse(0, .37, pitch, max(43, pitch // 3), .48, grit),
                  Pulse(.26, .22, pitch // 2, max(37, pitch // 4), .26, grit))
        attack = SKILL_EFFECTS[effect] + (Pulse(.058, .155, pitch * 2, pitch, .21, grit),)
        if boss:
            events = {
                'roar': (Pulse(0, .63, pitch, pitch * 2, .73, grit), Pulse(.19, .53, pitch * 3, pitch, .69, grit)),
                'signature': attack,
                'phase': (Pulse(0, .27, pitch * 2, pitch, .71, grit), Pulse(.25, .47, pitch, pitch * 2, .57, grit)),
                'death': ending,
            }
        else:
            events = {
                'vocal': (Pulse(0, .26, pitch, pitch * 2, .39, grit), Pulse(.14, .19, pitch * 2, pitch, .26, grit)),
                'attack': attack, 'hurt': recoil,
            }
            if stem == 'maddened_merfolk':
                events['retreat'] = (Pulse(0, .18, 356, 190, .03, 3.0), Pulse(.215, .48, 212, 73, .05, 3.8))
            else:
                events['death'] = ending
        for event, pulses in events.items():
            inventory = 'N02' if boss else 'N01'
            yield Cue(inventory, f'enemies/{stem.replace("_", "-")}-{event}.wav', pulses, enemy_id, event)


def candidates(root: Path) -> Iterator[Cue]:
    for surface, (pitch, grit) in SURFACES.items():
        for gait, pitch_factor, length in [('walk', 1., .14), ('run', 1.14, .195)]:
            pulses = (Pulse(0, length, round(pitch * pitch_factor), pitch // 2, .13, grit),
                      Pulse(length / 3, length / 2, pitch, pitch // 2, .28, grit + .46))
            yield Cue('E01', f'exploration/e01-{surface}-{gait}.wav', pulses)
    for stem, pulses in EXPLORATION.items():
        yield Cue(stem[:3].upper(), f'exploration/{stem}.wav', pulses)
    yield from skill_cues(root)
    yield from enemy_cues(root)
    for stem, pulses in SPECIAL.items():
        yield Cue(stem[:3].upper(), f'special/{stem}.wav', pulses)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    cues = sorted(candidates(root), key=lambda cue: cue.path)
    if len({cue.path for cue in cues}) != len(cues):
        raise ValueError('Duplicate output path in Canto SFX')
    assets = []
    inventory: dict[str, list[str]] = {}
    for cue in cues:
        target = args.output / cue.path
        target.parent.mkdir(parents=True, exist_ok=True)
        pcm = array('h', (round(value * 32767) for value in render(cue.pulses, .24)))
        peak = max(map(abs, pcm))
        rms = round(math.sqrt(sum(sample ** 2 for sample in pcm) / len(pcm)))
        if sys.byteorder != 'little':
            pcm.byteswap()
        with wave.open(str(target), 'wb') as stream:
            stream.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
            stream.writeframes(pcm.tobytes())
        row = {'path': cue.path, 'sha256': sha256(target.read_bytes()).hexdigest(),
               'ms': round(len(pcm) * 1000 / RATE), 'peak': peak, 'rms': rms}
        if cue.subject:
            row.update(subject=cue.subject, event=cue.event)
        assets.append(row)
        inventory.setdefault(cue.inventory, []).append(cue.path)
    # These events reuse existing cues rather than duplicating a source or a WAV.
    inventory['E13'] = ['combat/c14-eat.wav']
    inventory['N03'] = ['enemies/maddened-merfolk-retreat.wav']
    inventory['S19'].insert(0, 'ui/u13-guild-name.wav')
    report = {'format': 'luna-dust-canto1-sfx-qa-v1', 'inventory': dict(sorted(inventory.items())), 'assets': assets}
    report_path = args.output / 'remaining-sfx-qa.json'
    report_path.write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8', newline='\n')
    print(f'Rendered {len(cues)} candidates for {len(inventory)} inventory rows at {RATE} Hz')


if __name__ == '__main__':
    main()
