#!/usr/bin/env python3
"""Generate Pooja Mic's original, dependency-free PCM16 devotional sound assets."""

from array import array
from pathlib import Path
import math
import random
import sys
import wave

RATE = 22_050
TAU = math.tau
OUTPUT = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res" / "raw"
random.seed(108)


def seconds(value: float) -> int:
    return int(value * RATE)


def write_sound(name: str, samples: list[float], peak: float = 0.88) -> None:
    largest = max(max(samples), -min(samples), 0.001)
    scale = peak / largest
    pcm = array("h", (int(max(-1.0, min(1.0, sample * scale)) * 32_000) for sample in samples))
    if sys.byteorder != "little":
        pcm.byteswap()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    path = OUTPUT / f"{name}.wav"
    with wave.open(str(path), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(RATE)
        output.writeframes(pcm.tobytes())
    print(f"{path.name}: {len(samples) / RATE:.1f}s, {path.stat().st_size // 1024} KiB")


def fade_edges(samples: list[float], duration: float = 0.04) -> None:
    count = min(seconds(duration), len(samples) // 2)
    for index in range(count):
        gain = math.sin((index / count) * math.pi / 2) ** 2
        samples[index] *= gain
        samples[-1 - index] *= gain


def bell_tone(frequency: float, duration: float, bright: bool = False) -> list[float]:
    count = seconds(duration)
    ratios = [1.0, 2.01, 2.74, 3.76, 5.40, 6.79]
    amplitudes = [1.0, 0.55, 0.34, 0.22, 0.12, 0.07]
    if bright:
        amplitudes = [0.75, 0.68, 0.50, 0.34, 0.20, 0.11]
    samples = [0.0] * count
    phases = [random.random() * TAU for _ in ratios]
    for index in range(count):
        t = index / RATE
        value = 0.0
        for partial, (ratio, amplitude, phase) in enumerate(zip(ratios, amplitudes, phases)):
            decay = 0.78 + partial * 0.34
            value += amplitude * math.sin(TAU * frequency * ratio * t + phase) * math.exp(-decay * t)
        value += random.uniform(-1.0, 1.0) * 0.20 * math.exp(-70.0 * t)
        samples[index] = value * (1.0 - math.exp(-450.0 * t))
    fade_edges(samples, 0.08)
    return samples


def add_looped(destination: list[float], source: list[float], offset: float, gain: float = 1.0) -> None:
    start = seconds(offset)
    size = len(destination)
    for index, value in enumerate(source):
        destination[(start + index) % size] += value * gain


def temple_bell() -> None:
    write_sound("temple_bell", bell_tone(528.0, 5.2))


def manjira() -> None:
    samples = [0.0] * seconds(3.2)
    strike_a = bell_tone(1_740.0, 0.85, bright=True)
    strike_b = bell_tone(2_060.0, 0.85, bright=True)
    for index, offset in enumerate([0.0, 0.52, 1.18, 1.72, 2.32]):
        add_looped(samples, strike_a if index % 2 == 0 else strike_b, offset, 0.72)
    fade_edges(samples)
    write_sound("manjira", samples, peak=0.76)


def aarti_bells() -> None:
    samples = [0.0] * seconds(8.0)
    low = bell_tone(672.0, 2.3)
    high = bell_tone(896.0, 2.0)
    for index in range(10):
        add_looped(samples, low if index % 2 == 0 else high, index * 0.8, 0.52)
    write_sound("aarti_bells", samples, peak=0.72)


def shankh() -> None:
    samples = [0.0] * seconds(6.0)
    breath = 0.0
    frequency = 218.0
    harmonic_weights = []
    for harmonic in range(1, 11):
        formant = 1.0 + 1.7 * math.exp(-((harmonic * frequency - 780.0) / 430.0) ** 2)
        harmonic_weights.append(formant / harmonic ** 0.92)
    for index in range(len(samples)):
        t = index / RATE
        attack = min(1.0, t / 1.1)
        release = min(1.0, (6.0 - t) / 1.25)
        envelope = math.sin(attack * math.pi / 2) ** 2 * math.sin(release * math.pi / 2) ** 2
        phase = TAU * frequency * t + 0.72 * math.sin(TAU * 4.8 * t)
        tonal = sum(
            weight * math.sin(harmonic * phase + harmonic * 0.13)
            for harmonic, weight in enumerate(harmonic_weights, start=1)
        )
        noise = random.uniform(-1.0, 1.0)
        breath = 0.965 * breath + 0.035 * noise
        samples[index] = envelope * (tonal + breath * 2.0 + noise * 0.055)
    fade_edges(samples, 0.03)
    write_sound("shankh", samples, peak=0.82)


def om_drone() -> None:
    duration = 12.0
    samples = [0.0] * seconds(duration)
    fundamental = 136.0  # Exactly 1,632 cycles in twelve seconds: a seamless loop.
    weights = [1.0, 0.46, 0.74, 0.28, 0.40, 0.19, 0.15, 0.08]
    for index in range(len(samples)):
        t = index / RATE
        phase = TAU * fundamental * t
        value = sum(
            weight * math.sin(harmonic * phase + harmonic * 0.31)
            for harmonic, weight in enumerate(weights, start=1)
        )
        value += 0.34 * math.sin(phase / 2.0)
        movement = 0.94 + 0.06 * math.sin(TAU * 0.25 * t)
        samples[index] = value * movement
    write_sound("om_drone", samples, peak=0.60)


def plucked_string(frequency: float, duration: float = 6.0) -> list[float]:
    samples = [0.0] * seconds(duration)
    for index in range(len(samples)):
        t = index / RATE
        attack = 1.0 - math.exp(-180.0 * t)
        value = 0.0
        for harmonic in range(1, 8):
            decay = 0.52 + harmonic * 0.16
            value += (
                math.sin(TAU * frequency * harmonic * t + harmonic * 0.08)
                * math.exp(-decay * t)
                / harmonic ** 0.85
            )
        # A subtle jawari-like buzz, still harmonically related to the string.
        value += 0.045 * math.sin(TAU * frequency * 11.0 * t) * math.exp(-2.4 * t)
        samples[index] = attack * value
    fade_edges(samples, 0.08)
    return samples


def tanpura() -> None:
    samples = [0.0] * seconds(16.0)
    tones = {
        136.0: plucked_string(136.0),
        204.0: plucked_string(204.0),
        272.0: plucked_string(272.0),
    }
    sequence = [136.0, 204.0, 272.0, 204.0, 136.0, 204.0, 272.0, 204.0]
    # Include tails from the preceding cycle so the file loops continuously.
    for pluck_index in range(-3, 12):
        frequency = sequence[pluck_index % len(sequence)]
        add_looped(samples, tones[frequency], pluck_index * 2.0, 0.40)
    write_sound("tanpura", samples, peak=0.64)


if __name__ == "__main__":
    temple_bell()
    shankh()
    manjira()
    aarti_bells()
    om_drone()
    tanpura()
