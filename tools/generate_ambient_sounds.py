#!/usr/bin/env python3
"""
Generates three seamless 10-second loopable ambient audio WAV files in app/src/main/res/raw/:
  - sound_brown_noise.wav
  - sound_rain.wav
  - sound_warm_hum.wav

Uses only Python standard library modules (math, os, random, struct, wave).
"""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
DURATION_SECONDS = 10
NUM_SAMPLES = SAMPLE_RATE * DURATION_SECONDS
FADE_SAMPLES = SAMPLE_RATE  # 1.0-second equal-power crossfade for seamless looping
MAX_INT16 = 32767

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(SCRIPT_DIR)
RAW_DIR = os.path.join(PROJECT_ROOT, "app", "src", "main", "res", "raw")


def equal_power_loop_crossfade(samples: list[float], target_length: int, fade_len: int) -> list[float]:
    """
    Takes a buffer of length (target_length + fade_len) and crossfades the tail
    into the head using equal-power sin/cos curves so index 0 matches index target_length.
    """
    output = list(samples[:target_length])
    for i in range(fade_len):
        t = i / fade_len
        head_gain = math.sin(0.5 * math.pi * t)
        tail_gain = math.cos(0.5 * math.pi * t)
        output[i] = samples[i] * head_gain + samples[target_length + i] * tail_gain
    return output


def normalize_samples(samples: list[float], target_peak: float = 0.45) -> list[float]:
    peak = max((abs(s) for s in samples), default=0.0)
    if peak <= 1e-9:
        return samples
    scale = target_peak / peak
    return [s * scale for s in samples]


def write_mono_wav(filepath: str, samples: list[float]) -> None:
    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    pcm_bytes = bytearray(len(samples) * 2)
    for idx, sample in enumerate(samples):
        clamped = max(-1.0, min(1.0, sample))
        int_val = int(round(clamped * MAX_INT16))
        struct.pack_into("<h", pcm_bytes, idx * 2, int_val)

    with wave.open(filepath, "wb") as wav_file:
        wav_file.setnchannels(1)
        wav_file.setsampwidth(2)
        wav_file.setframerate(SAMPLE_RATE)
        wav_file.writeframes(pcm_bytes)


def generate_brown_noise(rng: random.Random) -> list[float]:
    total_len = NUM_SAMPLES + FADE_SAMPLES
    raw = [0.0] * total_len
    brown = 0.0
    lp = 0.0
    # Warm-up filter so initial state has settled
    for _ in range(4000):
        white = rng.uniform(-1.0, 1.0)
        brown = brown * 0.9965 + white * 0.035
        lp = lp * 0.88 + brown * 0.12

    for i in range(total_len):
        white = rng.uniform(-1.0, 1.0)
        brown = brown * 0.9965 + white * 0.035
        lp = lp * 0.88 + brown * 0.12
        raw[i] = lp

    looped = equal_power_loop_crossfade(raw, NUM_SAMPLES, FADE_SAMPLES)
    return normalize_samples(looped, target_peak=0.45)


def generate_rain(rng: random.Random) -> list[float]:
    total_len = NUM_SAMPLES + FADE_SAMPLES
    raw = [0.0] * total_len

    # Pink-ish noise bed via multi-band leaky integrators + subtle droplet impulses
    b0 = b1 = b2 = b3 = 0.0
    hp_prev = 0.0
    lp = 0.0
    droplet_env = 0.0
    droplet_tone = 0.0
    droplet_freq = 1200.0

    for i in range(total_len):
        white = rng.uniform(-1.0, 1.0)
        b0 = 0.997 * b0 + white * 0.029
        b1 = 0.985 * b1 + white * 0.055
        b2 = 0.940 * b2 + white * 0.110
        b3 = 0.780 * b3 + white * 0.180
        pink_bed = b0 + b1 + b2 + b3 + white * 0.08

        # Gentle high-pass to remove sub-rumble, then soft low-pass for rain softness
        hp = pink_bed - 0.96 * hp_prev
        hp_prev = pink_bed
        lp = 0.62 * lp + 0.38 * hp

        # Subtle occasional raindrop patter
        if rng.random() < 0.0022:
            droplet_env += rng.uniform(0.18, 0.45)
            droplet_freq = rng.uniform(700.0, 2100.0)
        droplet_env *= 0.992
        droplet_tone = math.sin(2.0 * math.pi * droplet_freq * (i / SAMPLE_RATE)) * droplet_env

        # Slow natural rain intensity swell (exact cycles over 10s)
        swell = 0.90 + 0.10 * math.sin(2.0 * math.pi * 0.2 * (i / SAMPLE_RATE))
        raw[i] = (lp * 0.85 + droplet_tone * 0.15) * swell

    looped = equal_power_loop_crossfade(raw, NUM_SAMPLES, FADE_SAMPLES)
    return normalize_samples(looped, target_peak=0.42)


def generate_warm_hum(rng: random.Random) -> list[float]:
    # Exact integer-cycle harmonics over 10s for mathematically phase-locked looping
    harmonics = [
        (55.0, 0.26),   # A1 sub warmth (550 cycles)
        (110.0, 0.50),  # A2 fundamental (1100 cycles)
        (165.0, 0.24),  # E3 warm fifth (1650 cycles)
        (220.0, 0.14),  # A3 octave (2200 cycles)
        (275.0, 0.06),  # C#4 soft third (2750 cycles)
        (330.0, 0.04),  # E4 airy overtone (3300 cycles)
    ]

    total_len = NUM_SAMPLES + FADE_SAMPLES
    noise_floor = [0.0] * total_len
    lp_noise = 0.0
    for i in range(total_len):
        lp_noise = 0.96 * lp_noise + 0.04 * rng.uniform(-1.0, 1.0)
        noise_floor[i] = lp_noise
    smooth_noise = equal_power_loop_crossfade(noise_floor, NUM_SAMPLES, FADE_SAMPLES)

    samples = [0.0] * NUM_SAMPLES
    for i in range(NUM_SAMPLES):
        t = i / SAMPLE_RATE
        # Gentle breathing LFOs (1 and 2 exact cycles per 10 seconds)
        lfo_slow = 0.88 + 0.12 * math.sin(2.0 * math.pi * 0.1 * t)
        lfo_mid = 0.94 + 0.06 * math.cos(2.0 * math.pi * 0.2 * t)
        tone = 0.0
        for freq, amp in harmonics:
            tone += amp * math.sin(2.0 * math.pi * freq * t)
        samples[i] = tone * lfo_slow * lfo_mid + smooth_noise[i] * 0.04

    return normalize_samples(samples, target_peak=0.40)


def main() -> None:
    rng = random.Random(42)

    generators = [
        ("sound_brown_noise.wav", generate_brown_noise),
        ("sound_rain.wav", generate_rain),
        ("sound_warm_hum.wav", generate_warm_hum),
    ]

    for filename, generator in generators:
        filepath = os.path.join(RAW_DIR, filename)
        samples = generator(rng)
        write_mono_wav(filepath, samples)
        size_kb = os.path.getsize(filepath) / 1024.0
        print(f"Generated {filepath} ({len(samples)} samples, {DURATION_SECONDS}s, {size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
