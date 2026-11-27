"""Render Luna Dust Canto I combat and UI cues as mono PCM WAV files."""

import argparse
from array import array
from dataclasses import dataclass
import math
from pathlib import Path
import random
import sys
import wave


RATE = 24_000


@dataclass(frozen=True)
class Pulse:
    offset: float
    length: float
    start_hz: int
    end_hz: int
    overtone: float = 0.0
    noise: float = 0.0


# Keep public intent signals broad. Readable skill details can select the finer cues.
CUES = {
    'attack': (Pulse(0, .14, 360, 145, .25),),
    'debuff': (Pulse(0, .12, 240, 315, .16), Pulse(.16, .18, 310, 225, .16)),
    'other': (Pulse(0, .21, 365, 365),),
    'melee': (Pulse(0, .09, 430, 245, .28), Pulse(.12, .08, 265, 180, .19)),
    'heavy': (Pulse(0, .29, 185, 85, .30),),
    'ranged': (Pulse(0, .24, 220, 660, .12),),
    'stress': (Pulse(0, .07, 205, 205, .34), Pulse(.11, .07, 219, 219, .34), Pulse(.22, .19, 190, 160, .34)),
    'heal_buff': (Pulse(0, .12, 330, 330), Pulse(.10, .13, 415, 415), Pulse(.20, .19, 495, 495)),
    'displacement': (Pulse(0, .17, 510, 175, .25), Pulse(.19, .12, 180, 310, .15)),
    'guard_taunt': (Pulse(0, .12, 215, 205, .19), Pulse(.26, .22, 215, 205, .19)),
    'summon': (Pulse(0, .35, 135, 205, .18), Pulse(.14, .30, 245, 330, .12)),
}


# Short signals for feedback and navigation. Errors fall; commits resolve upward.
UI_CUES = {
    'u01-hover': (Pulse(0, .055, 640, 730, .10),),
    'u02-confirm': (Pulse(0, .095, 440, 440), Pulse(.065, .14, 660, 660)),
    'u03-cancel': (Pulse(0, .12, 430, 325, .13),),
    'u04-tab-switch': (Pulse(0, .055, 450, 540), Pulse(.052, .07, 570, 570, .10)),
    'u05-slider-tick': (Pulse(0, .042, 500, 530, .09),),
    'u06-toggle': (Pulse(0, .095, 355, 560, .10),),
    'u07-error': (Pulse(0, .14, 260, 205, .32), Pulse(.145, .16, 205, 145, .32)),
    'u08-inventory-open': (Pulse(0, .13, 240, 410, .20),),
    'u08-inventory-close': (Pulse(0, .11, 410, 240, .20),),
    'u09-equip': (Pulse(0, .09, 500, 285, .43), Pulse(.10, .11, 370, 310, .33)),
    'u10-drag': (Pulse(0, .085, 245, 330, .23),),
    'u10-drop': (Pulse(0, .115, 315, 175, .22),),
    'u11-item-inspect': (Pulse(0, .14, 470, 585, .06),),
    'u12-journal-page': (Pulse(0, .13, 210, 390, .48), Pulse(.04, .075, 380, 163, .36)),
    'u13-guild-name': (Pulse(0, .13, 262, 262), Pulse(.09, .16, 392, 392), Pulse(.18, .175, 523, 523)),
    'u14-emblem': (Pulse(0, .13, 350, 350), Pulse(.08, .14, 470, 480)),
    'u15-loading-complete': (Pulse(0, .13, 294, 294), Pulse(.09, .15, 440, 440), Pulse(.19, .21, 587, 587)),
    'u16-countdown': (Pulse(0, .082, 425, 410, .22),),
    'u17-turn-start': (Pulse(0, .15, 280, 420, .16), Pulse(.13, .17, 535, 535, .12)),
    'u18-language-switch': (Pulse(0, .11, 330, 405), Pulse(.10, .11, 405, 490)),
}


# Outcomes use soft rolls, metallic transients or cloth-like noise as well as pitched cues.
COMBAT_CUES = {
    'c02-light-hit': (Pulse(0, .085, 285, 115, .24, .45),),
    'c03-heavy-hit': (Pulse(0, .17, 147, 53, .30, .82), Pulse(.045, .16, 84, 52, .12)),
    'c04-critical': (Pulse(0, .080, 330, 155, .48, .77), Pulse(.024, .18, 990, 837, .22)),
    'c05-miss': (Pulse(0, .20, 280, 85, 0, 2.4),),
    'c06-dodge': (Pulse(0, .075, 455, 180, .12, 1.6), Pulse(.105, .085, 186, 101, .15, .60)),
    'c07-guard-spark': (Pulse(0, .065, 1270, 990, .32, .55), Pulse(.025, .15, 672, 644, .37)),
    'c08-armour-clang': (Pulse(0, .12, 390, 224, .78, .40), Pulse(.028, .22, 518, 512, .58)),
    'c09-bleed-apply': (Pulse(0, .16, 176, 105, .12, 1.1), Pulse(.083, .09, 87, 66, .10)),
    'c09-bleed-tick': (Pulse(0, .12, 146, 79, .10, .62),),
    'c09-blight-apply': (Pulse(0, .19, 252, 103, .47, 1.4), Pulse(.14, .21, 415, 345, .43)),
    'c09-blight-tick': (Pulse(0, .17, 238, 207, .63, 1.1),),
    'c09-stun-apply': (Pulse(0, .06, 888, 524, .51), Pulse(.06, .23, 685, 650, .19)),
    'c09-stun-tick': (Pulse(0, .15, 755, 690, .14),),
    'c09-mark-apply': (Pulse(0, .09, 570, 430, .18), Pulse(.10, .15, 570, 430, .18)),
    'c09-mark-tick': (Pulse(0, .078, 570, 430, .18),),
    'c09-weaken-apply': (Pulse(0, .27, 234, 69, .24, .34),),
    'c09-weaken-tick': (Pulse(0, .14, 197, 106, .21, .26),),
    'c09-blind-apply': (Pulse(0, .20, 425, 130, .10, 2.6), Pulse(.18, .13, 192, 101, .11)),
    'c09-blind-tick': (Pulse(0, .11, 305, 113, .05, 2.5),),
    'c09-guard-apply': (Pulse(0, .16, 355, 301, .31), Pulse(.09, .17, 451, 438, .22)),
    'c09-guard-tick': (Pulse(0, .11, 449, 428, .17),),
    'c09-taunt-apply': (Pulse(0, .36, 111, 212, .59, .31),),
    'c09-taunt-tick': (Pulse(0, .12, 153, 172, .51, .22),),
    'c10-move-swap': (Pulse(0, .10, 142, 73, .12, .71), Pulse(.125, .12, 169, 79, .12, .76)),
    'c11-pass': (Pulse(0, .095, 298, 254, .03),),
    'c12-drink': (Pulse(0, .11, 330, 200, .09, .18), Pulse(.118, .115, 190, 91, .09, .47)),
    'c13-bandage': (Pulse(0, .15, 216, 157, .05, 2.95), Pulse(.14, .11, 183, 110, .07, 2.4)),
    'c14-eat': (Pulse(0, .087, 99, 65, .20, 2.16), Pulse(.105, .106, 114, 74, .12, 2.32)),
    'c15-death-fall': (Pulse(0, .27, 185, 61, .24, 1.05), Pulse(.24, .21, 103, 45, .12, .66)),
    'c16-deathblow-check': (Pulse(0, .12, 75, 48, .32), Pulse(.18, .28, 156, 85, .51, .18)),
    'c17-closeup-whoosh': (Pulse(0, .36, 435, 71, .17, 2.5),),
    'c17-closeup-impact': (Pulse(0, .094, 286, 110, .45, .68), Pulse(.03, .24, 107, 46, .15, .34)),
    's01-last-breath-heartbeat': (Pulse(.44, .15, 107, 56, .26), Pulse(.70, .16, 81, 49, .30)),
}


def render(pulses: tuple[Pulse, ...], level: float) -> list[float]:
    """Use smooth edges and fixed gain to avoid clicks or sudden level jumps."""
    duration = max(pulse.offset + pulse.length for pulse in pulses) + .04
    mix = [0.0] * math.ceil(duration * RATE)
    for pulse in pulses:
        onset = round(pulse.offset * RATE)
        count = round(pulse.length * RATE)
        noise_source = random.Random(onset + 2937) if pulse.noise else None
        noise_sample = 0.0
        for index in range(count):
            time = index / RATE
            frequency_slope = (pulse.end_hz - pulse.start_hz) / pulse.length
            phase = math.tau * (pulse.start_hz * time + frequency_slope * time * time / 2)
            fade = min(1.0, time / .012, (pulse.length - time) / .032)
            envelope = math.sin(fade * math.pi / 2) ** 2
            tone = math.sin(phase) + pulse.overtone * math.sin(phase * 2)
            if noise_source is not None:
                noise_sample += .16 * (noise_source.uniform(-1, 1) - noise_sample)
                tone += pulse.noise * noise_sample
            mix[onset + index] += envelope * tone
    peak = max(map(abs, mix))
    return [sample * level / peak for sample in mix]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    groups = {'intent': (CUES, .28), 'ui': (UI_CUES, .18), 'combat': (COMBAT_CUES, .25)}
    parser.add_argument('--group', choices=groups, default='intent')
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    cues, level = groups[args.group]
    for name, pulses in cues.items():
        pcm = array('h', (round(value * 32767) for value in render(pulses, level)))
        if sys.byteorder != 'little':
            pcm.byteswap()
        with wave.open(str(args.output / f'{name}.wav'), 'wb') as stream:
            stream.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
            stream.writeframes(pcm.tobytes())
    print(f'Rendered {len(cues)} {args.group} cues at {RATE} Hz')


if __name__ == '__main__':
    main()
