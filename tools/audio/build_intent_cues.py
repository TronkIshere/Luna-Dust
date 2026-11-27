"""Render Luna Dust Canto I combat telegraphs and UI cues as mono PCM WAV files."""

import argparse
from array import array
from dataclasses import dataclass
import math
from pathlib import Path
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


def render(pulses: tuple[Pulse, ...], level: float) -> list[float]:
    """Use smooth edges and fixed gain to avoid clicks or sudden level jumps."""
    duration = max(pulse.offset + pulse.length for pulse in pulses) + .04
    mix = [0.0] * math.ceil(duration * RATE)
    for pulse in pulses:
        onset = round(pulse.offset * RATE)
        count = round(pulse.length * RATE)
        for index in range(count):
            time = index / RATE
            frequency_slope = (pulse.end_hz - pulse.start_hz) / pulse.length
            phase = math.tau * (pulse.start_hz * time + frequency_slope * time * time / 2)
            fade = min(1.0, time / .012, (pulse.length - time) / .032)
            envelope = math.sin(fade * math.pi / 2) ** 2
            mix[onset + index] += envelope * (math.sin(phase) + pulse.overtone * math.sin(phase * 2))
    peak = max(map(abs, mix))
    return [sample * level / peak for sample in mix]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    parser.add_argument('--group', choices=('intent', 'ui'), default='intent')
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    cues, level = (UI_CUES, .18) if args.group == 'ui' else (CUES, .28)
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
