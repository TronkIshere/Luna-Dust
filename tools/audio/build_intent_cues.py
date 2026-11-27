"""Render Luna Dust Canto I combat telegraphs as mono PCM WAV files."""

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


def render(pulses: tuple[Pulse, ...]) -> list[float]:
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
    return [sample * .28 / peak for sample in mix]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    for name, pulses in CUES.items():
        pcm = array('h', (round(value * 32767) for value in render(pulses)))
        if sys.byteorder != 'little':
            pcm.byteswap()
        with wave.open(str(args.output / f'{name}.wav'), 'wb') as stream:
            stream.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
            stream.writeframes(pcm.tobytes())
    print(f'Rendered {len(CUES)} intent cues at {RATE} Hz')


if __name__ == '__main__':
    main()
