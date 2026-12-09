"""Generate original, small offline game effects for both native apps (no voices)."""
import math
import random
import struct
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DESTINATIONS = [ROOT / 'app/src/main/res/raw', ROOT / 'ios/PrimeProFast/PrimeProFast/Resources/Sounds']
MELODIES = {
    'tap': [880], 'prime': [523, 659, 784], 'composite': [330, 262],
    'combo': [659, 784, 988, 1175], 'power': [180, 360, 720],
    'black': [392, 587, 784, 988], 'victory': [523, 659, 784, 1047, 784, 1047],
}

def generate():
    for kind, notes in MELODIES.items():
        for variant in range(1, 4):
            rng = random.Random(kind + str(variant))
            rate = 22050
            step = .055 if kind == 'tap' else .085 if kind != 'victory' else .12
            duration = len(notes) * step + .18
            samples = []
            for i in range(int(rate * duration)):
                t = i / rate
                value = 0.0
                for n, frequency in enumerate(notes):
                    age = t - n * step
                    if 0 <= age < step + .16:
                        frequency *= [1, 1.12246, 1.25992][variant - 1]
                        envelope = min(1, age / .006) * math.exp(-age * 23)
                        value += envelope * (math.sin(2 * math.pi * frequency * age) + .22 * math.sin(4 * math.pi * frequency * age))
                        if kind == 'power':
                            value += envelope * rng.uniform(-.4, .4)
                samples.append(value)
            peak = max(abs(v) for v in samples) or 1
            data = b''.join(struct.pack('<h', round(v / peak * 17000)) for v in samples)
            for folder in DESTINATIONS:
                folder.mkdir(parents=True, exist_ok=True)
                with wave.open(str(folder / f'ppf_pm_{kind}_v{variant}.wav'), 'wb') as output:
                    output.setparams((1, 2, rate, 0, 'NONE', 'not compressed'))
                    output.writeframes(data)

if __name__ == '__main__':
    generate()
