"""Generates the game's short sound effects into app/src/main/res/raw (16-bit mono WAV).

All sounds are synthesised here from sine waves and a little noise: no recordings, nothing borrowed.
Run from the project folder:  python tools/make_sounds.py
"""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res" / "raw"


def tone(partials, length, decay, attack=0.004):
    """A sum of (frequency, loudness) sines under one fading envelope."""
    n = int(RATE * length)
    total = sum(a for _, a in partials)
    out = []
    for i in range(n):
        t = i / RATE
        env = min(1.0, t / attack) * math.exp(-decay * t)
        s = sum(a * math.sin(2 * math.pi * f * t) for f, a in partials)
        out.append(env * s / total)
    return out


def mix(*tracks):
    n = max(len(t) for t in tracks)
    return [sum(t[i] for t in tracks if i < len(t)) for i in range(n)]


def delay(track, seconds):
    return [0.0] * int(RATE * seconds) + track


def scaled(track, volume):
    return [volume * s for s in track]


def click(length=0.03, volume=0.5, seed=1):
    """A short dry knock: filtered noise fading fast."""
    rnd = random.Random(seed)
    n = int(RATE * length)
    out, prev = [], 0.0
    for i in range(n):
        prev = 0.6 * prev + 0.4 * rnd.uniform(-1, 1)
        out.append(volume * prev * math.exp(-i / (n / 4)))
    return out


def write(name, samples):
    OUT.mkdir(parents=True, exist_ok=True)
    peak = max(1e-9, max(abs(s) for s in samples))
    gain = min(1.0, 0.9 / peak)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s * gain)) * 32767)) for s in samples))


def main():
    # Lifting a nut: a soft rising "tick".
    lift = mix(scaled(click(0.02, 0.6, 2), 0.7), scaled(tone([(1180, 1.0), (2360, 0.3)], 0.09, 40), 0.5))
    # Putting nuts on a bolt: a metallic clink of a few inharmonic partials.
    place = mix(
        scaled(click(0.025, 0.8, 3), 0.8),
        scaled(tone([(1650, 1.0), (2710, 0.6), (4130, 0.35)], 0.22, 22), 0.55),
    )
    # A finished bolt: a small two-note bell.
    done = mix(
        scaled(tone([(988, 1.0), (1976, 0.25)], 0.5, 7), 0.6),
        delay(scaled(tone([(1319, 1.0), (2638, 0.25)], 0.6, 6), 0.6), 0.11),
    )
    # A move that is not allowed: a low, gentle double knock (not harsh).
    wrong = mix(
        scaled(tone([(220, 1.0), (330, 0.3)], 0.12, 25), 0.6),
        delay(scaled(tone([(196, 1.0), (294, 0.3)], 0.14, 25), 0.6), 0.13),
    )
    # A finished level: a rising arpeggio ending on a held chord.
    notes = [523, 659, 784, 1047]
    win = mix(*[delay(scaled(tone([(f, 1.0), (2 * f, 0.2)], 0.9, 4), 0.45), 0.12 * i) for i, f in enumerate(notes)])
    for name, track in [("lift", lift), ("place", place), ("done", done), ("wrong", wrong), ("win", win)]:
        write(name, track)
        print(f"{name}.wav: {len(track) / RATE:.2f} s")


if __name__ == "__main__":
    main()
